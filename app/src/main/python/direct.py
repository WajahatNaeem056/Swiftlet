"""Any direct file link, Google Drive included, downloaded with the bundled aria2c."""
import os, re, signal, subprocess, threading
from urllib.parse import unquote, urlparse
from urllib.request import Request, urlopen

AGENT = "Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36 Chrome/130.0 Mobile Safari/537.36"
CERTS = ("/apex/com.android.conscrypt/cacerts", "/system/etc/security/cacerts")
# Page links that are never files themselves: asking them first only adds a wait
VIDEO_SITES = ("youtube.com", "youtu.be", "instagram.com", "facebook.com", "fb.watch", "tiktok.com",
               "twitter.com", "x.com", "reddit.com", "threads.com", "threads.net")
PAGES = ("text/html", "application/xhtml+xml", "application/vnd.apple.mpegurl",
         "application/x-mpegurl", "audio/mpegurl", "application/dash+xml")
UNITS = {"": 1, "Ki": 1 << 10, "Mi": 1 << 20, "Gi": 1 << 30, "Ti": 1 << 40}
PROGRESS = re.compile(r"\[#\w+ ([\d.]+)([KMGT]i)?B/([\d.]+)([KMGT]i)?B.*?CN:(\d+)(?: DL:([\d.]+)([KMGT]i)?B)?")


_taken = set()                  # target paths of the running downloads
_names = threading.Lock()


_headers = {}                   # link -> what the built-in browser would send
_wanted = {}                    # link -> file name typed in the download popup


def set_headers(url, cookie, referer, agent):
    sent = {"Cookie": cookie, "Referer": referer, "User-Agent": agent}
    _headers[url] = {k: v for k, v in sent.items() if v}


def set_name(url, name):
    _wanted[url] = name


def release(path):
    _taken.discard(path)


def _drive(url):
    """The download address of a shared Drive file, or None when this is not a Drive link."""
    parts = urlparse(url)
    if parts.hostname not in ("drive.google.com", "docs.google.com", "drive.usercontent.google.com"):
        return None
    if "/folders/" in parts.path:
        raise ValueError("Drive folder links are not supported. Share a single file.")
    found = re.search(r"/file/(?:u/\d+/)?d/([\w-]+)", parts.path) or (
        re.search(r"(?:^|&)id=([\w-]+)", parts.query))
    if not found:
        return None
    key = re.search(r"(?:^|&)resourcekey=([\w-]+)", parts.query)
    return (f"https://drive.usercontent.google.com/download?id={found.group(1)}&export=download&confirm=t"
            + (f"&resourcekey={key.group(1)}" if key else ""))


def _clean(name):
    name = re.sub(r'[\x00-\x1f<>:"/\\|?*]+', "_", name).strip(" .")
    stem, ext = os.path.splitext(name)
    ext = ext[:20]
    while len((stem + ext).encode()) > 180:
        stem = stem[:-1]
    return stem + ext or "download"


def _moved(url, address, final):
    """A redirect to another host must not receive this site's cookie. Returns the address to download."""
    if urlparse(final).hostname == urlparse(address).hostname:
        return address
    _headers[final] = {k: v for k, v in _headers.get(url, {}).items() if k != "Cookie"}
    return final


# link -> whether the server answered the one-byte request with 206, so a stopped file can go on
_ranged = {}


def probe(url):
    """(address, name, size) when the link is a file, None when it is a page for yt-dlp."""
    host = urlparse(url).hostname or ""
    if any(host == s or host.endswith("." + s) for s in VIDEO_SITES):
        return None
    drive = _drive(url)
    address = drive or url
    try:
        with urlopen(Request(address, headers={"User-Agent": AGENT, **_headers.get(url, {}), "Range": "bytes=0-0"}), timeout=30) as r:
            headers, final, partial = r.headers, r.geturl(), r.status == 206
    except OSError:
        if drive:
            raise ValueError("Google Drive refused this file. Check that it is shared with anyone with the link.")
        return None
    name = headers.get_filename()
    if headers.get_content_type() in PAGES and "attachment" not in headers.get("Content-Disposition", ""):
        if drive:
            raise ValueError("Google Drive gave a web page: the file is private or its download limit is used up.")
        return None
    if name:
        try:
            name = name.encode("latin-1").decode("utf-8")
        except UnicodeError:
            pass
    else:
        name = unquote(urlparse(final).path.rsplit("/", 1)[-1])
    total = headers.get("Content-Range", "").rsplit("/", 1)[-1] if partial else headers.get("Content-Length", "")
    size = int(total) if total.isdigit() else 0
    moved = _moved(url, address, final)
    _ranged[moved] = partial
    return moved, _clean(_wanted.get(url) or name), size


def _bytes(number, unit):
    return int(float(number) * UNITS[unit or ""])


class Download:
    def __init__(self, found, out_dir, connections, lib_dir, cache_dir, old_part="", split=1):
        self.split = max(1, int(split))
        self.url, self.name, self.size = found
        self.resume = _ranged.get(self.url)
        self.out_dir, self.lib_dir, self.cache_dir = out_dir, lib_dir, cache_dir
        self.n = max(1, min(int(connections), 16))
        self.path = self._target(old_part)
        self.name = os.path.basename(self.path)
        self.part_path = self.path + ".aria2"
        self.stop = threading.Event()
        self.thumb = ""
        self.received = self.speed = self.active = 0

    def _target(self, old_part):
        """Resume this link's own partial file; never write over any other file."""
        with _names:
            if old_part.endswith(".aria2") and os.path.exists(old_part) and old_part[:-6] not in _taken:
                path = old_part[:-len(".aria2")]
            else:
                stem, ext = os.path.splitext(os.path.join(self.out_dir, self.name))
                path, i = stem + ext, 1
                while path in _taken or os.path.exists(path) or os.path.exists(path + ".aria2"):
                    path, i = f"{stem} ({i}){ext}", i + 1
            _taken.add(path)
            return path

    def progress(self):
        eta = (self.size - self.received) / self.speed if self.speed and self.size else None
        return {"phase": "downloading", "name": self.name, "size": self.size, "received": self.received,
                "speed": self.speed, "eta": eta, "thumb": self.thumb, "connections": self.active}

    def _certificates(self):
        for folder in CERTS:
            if os.path.isdir(folder) and os.listdir(folder):
                bundle = os.path.join(self.cache_dir, "cacerts.pem")
                temp = f"{bundle}.{threading.get_ident()}"      # another download may be reading the bundle
                with open(temp, "wb") as out:
                    for name in os.listdir(folder):
                        with open(os.path.join(folder, name), "rb") as f:
                            out.write(f.read() + b"\n")
                os.replace(temp, bundle)
                return ["--ca-certificate=" + bundle]
        return []

    def run(self):
        command = [
            os.path.join(self.lib_dir, "libaria2c.so"),
            "--dir=" + self.out_dir, "--out=" + self.name, "--user-agent=" + _headers.get(self.url, {}).get("User-Agent", AGENT),
            "--continue=true", "--auto-file-renaming=false", "--file-allocation=none",
            "--async-dns=false",                # Android has no resolv.conf
            f"--split={self.n}", f"--max-connection-per-server={self.n}", f"--min-split-size={self.split}M",
            "--max-tries=10", "--retry-wait=5", "--auto-save-interval=1", "--summary-interval=1",
            "--show-console-readout=false", "--enable-color=false", "--console-log-level=warn",
            *self._certificates(),
            *[f"--header={k}: {v}" for k, v in _headers.get(self.url, {}).items() if k != "User-Agent"],
            "--", self.url,
        ]
        process = subprocess.Popen(command, stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
                                   text=True, errors="replace")
        finished = threading.Event()

        def watch():
            while not finished.is_set():
                if self.stop.wait(0.2):
                    process.send_signal(signal.SIGINT)      # lets aria2 save its resume file
                    return

        threading.Thread(target=watch, daemon=True).start()
        errors = []
        try:
            for line in process.stdout:
                found = PROGRESS.search(line)
                if found:
                    self.received = _bytes(found[1], found[2])
                    self.size = self.size or _bytes(found[3], found[4])
                    self.active = int(found[5])
                    self.speed = _bytes(found[6], found[7]) if found[6] else 0
                elif "[ERROR]" in line or "errorCode=" in line:
                    errors = [*errors, line.strip()[-200:]][-3:]
            code = process.wait()
        finally:
            finished.set()
        if code:
            raise ValueError("\n".join([f"Download failed (aria2 code {code}).", *errors]))
        self.size = self.received = os.path.getsize(self.path)
        self.speed = self.active = 0
        self.part_path = ""
        return self.path
