"""Public video links from other sites, through yt-dlp. No login and no cookies."""
import copy, html, os, re, threading, time
from concurrent.futures import ThreadPoolExecutor
from urllib.request import Request, urlopen
from urllib.parse import parse_qs, urlparse

import yt_dlp
from yt_dlp.extractor.youtube._base import INNERTUBE_CLIENTS
from yt_dlp.utils import DownloadCancelled, determine_protocol

import direct
import ranges
import threads

TELEGRAM = ("t.me", "www.t.me", "telegram.me")
_base = {}          # yt-dlp options that depend on the phone
_recent = {}        # link -> (when, what the quality check found), so the download does not ask again
# YouTube clients that answer with ready addresses: no web page, player script or JavaScript needed
# ios_producer only has H.264, so visionos is asked at the same time for 1440p and 4K
FAST_CLIENTS = (("ios_producer", "visionos"), ("ios",), ("android",))


def setup(lib_dir, cache_dir):
    """YouTube needs a JavaScript runtime: QuickJS, shipped with the app as a native library."""
    _base["js_runtimes"] = {"quickjs": {"path": os.path.join(lib_dir, "libqjs.so")}}
    _base["cachedir"] = cache_dir
    # fewer requests to YouTube: these lists are not needed for normal videos
    _base["extractor_args"] = {"youtube": {"skip": ["hls", "dash", "translated_subs"]}}


def _is_site(url, *sites):
    host = urlparse(url).hostname or ""
    return any(host == s or host.endswith("." + s) for s in sites)


def _youtube(url):
    return _is_site(url, "youtube.com", "youtu.be")


def _keep(url, found):
    _recent[url] = time.monotonic(), found


def _take(url):
    """What was found for this link in the last 10 minutes, once. Addresses expire, so never older."""
    when, found = _recent.pop(url, (0, None))
    return found if time.monotonic() - when < 600 else None


def _ask(options, url, client):
    """One YouTube client's answer with nothing else fetched, or None."""
    args = options.get("extractor_args", {}).get("youtube", {})
    quick = {**args, "player_client": [client], "player_skip": ["webpage", "configs", "js", "initial_data"]}
    if client in ("ios", "android"):    # offered without a PO token; a refused download falls back
        quick["formats"] = ["missing_pot"]
    try:
        with yt_dlp.YoutubeDL({**options, "extractor_args": {"youtube": quick}, "logger": _Log()}) as y:
            return y.extract_info(url, download=False, process=False)
    except yt_dlp.utils.DownloadError:
        return None


def _extract(options, url, quick=True):
    """yt-dlp's unprocessed info. YouTube is first asked the quick way, then the usual way."""
    if _is_site(url, "x.com", "twitter.com"):
        # the embed address answers in one request, with no guest token first
        args = {**options.get("extractor_args", {}), "twitter": {"api": ["syndication"]}}
        try:
            with yt_dlp.YoutubeDL({**options, "extractor_args": args, "logger": _Log()}) as y:
                info = y.extract_info(url, download=False, process=False)
            if info.get("formats"):
                return info
        except yt_dlp.utils.DownloadError:
            pass                    # not offered there: ask the usual way
    if quick and _youtube(url):
        for clients in FAST_CLIENTS:
            with ThreadPoolExecutor(len(clients)) as pool:
                answers = [a for a in pool.map(lambda c: _ask(options, url, c), clients) if a]
            if not answers:
                continue
            info, formats = answers[0], list(answers[0].get("formats") or [])
            have = {f.get("format_id") for f in formats}
            for other in answers[1:]:
                formats += [f for f in other.get("formats") or [] if f.get("format_id") not in have]
            # 360p or nothing usually means this client was refused the rest
            if max(choices(formats), default=0) > 360:
                return {**info, "formats": formats}
    with yt_dlp.YoutubeDL(options) as y:
        return y.extract_info(url, download=False, process=False)


def _unmix(url):
    """A YouTube Mix (list=RD...) is made up per viewer and cannot be listed: keep only its video.
    RDCLAK lists are real playlists."""
    if not _youtube(url):
        return url
    query = parse_qs(urlparse(url).query)
    listed = query.get("list", [""])[0]
    if not listed.startswith("RD") or listed.startswith("RDCLAK"):
        return url
    # youtu.be, shorts and live links carry the video in the path
    if urlparse(url).path.rstrip("/") not in ("/playlist", "/watch"):
        return url.split("?")[0]
    video = query.get("v", [""])[0]
    if not video and len(listed) in (13, 15):       # RD<video> and RDMM<video>
        video = listed[-11:]
    return f"https://www.youtube.com/watch?v={video}" if video else url


def find_url(text, unmix=True):
    """The web address to hand to yt-dlp, or None when this is a Telegram link."""
    found = re.search(r"https?://\S+", text)        # shared text often has words around the link
    url = found.group(0) if found else text.strip()
    if url.startswith("tg:"):
        return None
    if "://" not in url:
        url = "https://" + url
    return None if (urlparse(url).hostname or "") in TELEGRAM else _unmix(url) if unmix else url


MOST = 100      # items taken from one playlist
MIX = 25        # a Mix never really ends


def _row(entry):
    return {"url": entry["url"] + "#max=720", "id": entry.get("id") or "",
            "title": entry.get("title") or "", "seconds": int(entry.get("duration") or 0)}


def _rows(rows, details):
    """The rows for the selection page, or only their links."""
    return rows if details else [r["url"] for r in rows]


def expand(url, details=False):
    """The links of everything behind one link: a YouTube playlist or an Instagram post.
    A link with nothing more in it comes back alone."""
    listed = parse_qs(urlparse(url).query).get("list", [""])[0]
    options = {**_base, "quiet": True, "socket_timeout": 30, "logger": _Log()}
    video = _unmix(url)
    if video != url:            # a Mix is only listed from the page of one of its videos
        seed = parse_qs(urlparse(video).query).get("v", [""])[0] or urlparse(video).path.rsplit("/", 1)[-1]
        options.update(extract_flat="in_playlist", noplaylist=False, playlistend=MIX)
        with yt_dlp.YoutubeDL(options) as y:
            info = y.extract_info(f"https://www.youtube.com/watch?v={seed}&list={listed}", download=False)
        links = [_row(e) for e in info.get("entries") or [] if e and e.get("url")]
        return _rows(links[:MIX] or [{"url": video + "#max=720"}], details)
    if _youtube(url) and listed:
        options["extract_flat"] = "in_playlist"
        with yt_dlp.YoutubeDL(options) as y:
            info = y.extract_info("https://www.youtube.com/playlist?list=" + listed, download=False)
        links = [_row(e) for e in info.get("entries") or [] if e and e.get("url")]
        if not links:
            raise ValueError("No videos were found in this playlist.")
        return _rows(links[:MOST], details)
    if _is_site(url, "instagram.com"):
        try:
            count = len(list(_extract(options, url).get("entries") or []))
        except yt_dlp.utils.DownloadError:
            return _rows([{"url": url}], details)  # the download itself has another way to try
        if count > 1:
            return _rows([{"url": f"{url.split('#')[0]}#item={n}"} for n in range(1, count + 1)], details)
    return _rows([{"url": url}], details)


def _mark(url):
    """(plain link, item number, highest quality) from the marks expand() adds."""
    plain, _, mark = url.partition("#")
    found = re.fullmatch(r"(item|max)=(\d+)", mark)
    if not found:
        return url, 0, 0
    number = int(found[2])
    return plain, number if found[1] == "item" else 0, number if found[1] == "max" else 0


def _entry(info, url, item):
    """One video of an Instagram post with several: the asked one, else the one the link points at."""
    if info.get("_type") != "playlist" or not _is_site(url, "instagram.com"):
        return info
    entries = list(info.get("entries") or [])
    if not entries:
        return info
    at = item or int(parse_qs(urlparse(url).query).get("img_index", ["1"])[0] or 1)
    entry = entries[min(max(at, 1), len(entries)) - 1]
    return {"extractor": "Instagram", "extractor_key": "Instagram", "webpage_url": url, **entry}


def _p(f):
    """The "720p" number of a format: its shorter side, so upright videos are labelled like YouTube does."""
    sides = [x for x in (f.get("width"), f.get("height")) if x]
    return min(sides) if sides else 0


def _size(f):
    return f.get("filesize") or f.get("filesize_approx") or 0


def choices(formats):
    """{p: (formats to fetch,)} for every quality this app can save with sound."""
    # Unprocessed formats often have no "protocol" yet, so work it out from the address
    direct = [f for f in formats if determine_protocol(f) in ("http", "https", "http_dash_segments")]
    result = {}
    # H.264 + M4A plays everywhere, so it wins; VP9 + Opus covers what is above it (1440p, 4K)
    for vext, codecs, aext, acodec in (("mp4", ("avc", "h264"), "m4a", "mp4a"),
                                       ("webm", ("vp9", "vp09"), "webm", "opus")):
        audio = [f for f in direct if f.get("vcodec") == "none" and f.get("ext") == aext
                 and str(f.get("acodec")).startswith(acodec)]
        video = [f for f in direct if f.get("acodec") == "none" and f.get("ext") == vext
                 and str(f.get("vcodec")).startswith(codecs) and _p(f)]
        if not audio:
            continue
        sound = max(audio, key=lambda f: f.get("abr") or f.get("tbr") or 0)
        for p in {_p(f) for f in video} - set(result):
            result[p] = (max((f for f in video if _p(f) == p), key=lambda f: f.get("tbr") or 0), sound)
    # A ready file needs no joining
    for f in sorted(formats, key=lambda f: f.get("tbr") or 0):
        if f.get("vcodec") != "none" and f.get("acodec") != "none" and _p(f):
            result[_p(f)] = (f,)
    return result


AUDIO = -2          # the "quality" that means sound only


def is_audio(quality):
    """-2 is the best sound; -128 and the like ask for that many kbps."""
    return quality == AUDIO or quality <= -16


def sounds(formats):
    """{kbps: the sound file to fetch}: every M4A quality, and the best Opus one."""
    direct = [f for f in formats if determine_protocol(f) in ("http", "https", "http_dash_segments")
              and f.get("vcodec") == "none"]
    found = [f for f in direct if f.get("ext") == "m4a" and str(f.get("acodec")).startswith("mp4a")]
    result = {}
    # later ones win: the original language, without volume levelling, then the higher bitrate
    for f in sorted(found, key=lambda f: (f.get("language_preference") or 0,
                                          "drc" not in str(f.get("format_id")), f.get("abr") or f.get("tbr") or 0)):
        rate = f.get("abr") or f.get("tbr") or 0
        # sites report 129.5 for what is a 128 kbps file
        kbps = next((k for k in (48, 64, 96, 128, 160, 192, 256, 320) if abs(rate - k) <= k * 0.05), round(rate))
        result[kbps] = f
    opus = [f for f in direct if f.get("ext") == "webm" and f.get("acodec") == "opus"]
    # only beside M4A files: "Audio only" on its own still means M4A
    if result and opus:
        best = max(opus, key=lambda f: (f.get("language_preference") or 0,
                                        "drc" not in str(f.get("format_id")), f.get("abr") or f.get("tbr") or 0))
        kbps = round(best.get("abr") or best.get("tbr") or 0)
        kbps = next((k for k in (160,) if abs(kbps - k) <= k * 0.07), kbps)
        while kbps in result:           # never take the place of an M4A file
            kbps += 1
        if kbps >= 16:
            result[kbps] = best
    return result


def audio_only(formats, quality=AUDIO):
    """The sound file of this quality (AUDIO: the best M4A one), or None."""
    found = sounds(formats)
    if quality == AUDIO:
        m4a = [k for k in found if found[k].get("ext") == "m4a"]
        return found[max(m4a)] if m4a else None
    return found.get(-quality)


def with_sound(formats):
    """The best ready MP4 to take the sound out of, for sites with no separate sound file, or None."""
    found = [f for f in formats if f.get("ext") == "mp4" and f.get("acodec") != "none"
             and determine_protocol(f) in ("http", "https")]
    return max(found, key=lambda f: (_p(f), f.get("tbr") or 0)) if found else None


def _pick(formats, quality):
    if is_audio(quality):
        sound = audio_only(formats, quality) or (with_sound(formats) if quality == AUDIO else None)
        return (sound,) if sound else None
    return choices(formats).get(quality)


def instagram_hd(formats, prefer_ready=True):
    """(video, audio) to join, or None to take the ready file: one download, sound included."""
    ready = [_p(f) for f in formats if f.get("vcodec") != "none" and f.get("acodec") != "none"]
    # 0 means the site did not say how big it is
    if prefer_ready and ready and (max(ready) == 0 or max(ready) >= 720):
        return None
    direct = [f for f in formats if determine_protocol(f) in ("http", "https", "http_dash_segments")]
    audio = [f for f in direct if f.get("vcodec") == "none" and f.get("ext") == "m4a"
             and str(f.get("acodec")).startswith("mp4a")]
    video = [f for f in direct if f.get("acodec") == "none" and f.get("ext") == "mp4"
             and str(f.get("vcodec")).startswith(("avc", "h264", "vp9", "vp09")) and _p(f)]
    if not audio or not video:
        return None
    best = max(video, key=lambda f: (_p(f), f.get("tbr") or 0))
    if ready and (_p(best) <= max(ready) if prefer_ready else _p(best) < max(ready)):
        return None
    return best, max(audio, key=lambda f: f.get("abr") or f.get("tbr") or 0)


# Addresses that may be photos, for which yt-dlp fails without saying "no video"
PHOTO_LINK = re.compile(r"tiktok\.com/@[^/\s]*/photo/|facebook\.com/(photo(\.php)?[/?]|share/p/)")


def _is_photo_post(url, error):
    text = f"{url} {error}"             # a short link's real address is only in the error
    return "no video" in str(error).lower() or bool(PHOTO_LINK.search(text))


def instagram_page(url):
    """The video from a post's public page, for when yt-dlp fails, or None."""
    post = re.search(r"instagram\.com/(?:[\w.]+/)?(?:p|reel|reels|tv)/([\w-]+)", url)
    if not post:
        return None
    agent = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/135.0.0.0 Safari/537.36"
    for end in ("embed/captioned/", ""):
        try:
            page = Request(f"https://www.instagram.com/p/{post[1]}/{end}", headers={"User-Agent": agent})
            with urlopen(page, timeout=30) as r:
                text = r.read().decode("utf-8", "replace")
        except OSError:
            continue
        video = _page_video(text)
        if video:
            return {"id": post[1], "title": "Instagram video", "extractor": "Instagram", "extractor_key": "Instagram",
                    "webpage_url": url, "formats": [{"format_id": "page", "url": video, "ext": "mp4", "protocol": "https"}]}
    return None


def _page_video(text):
    # the address sits in JSON that may be escaped more than once
    text = re.sub(r"\\+u0026", "&", text)
    text = re.sub(r'\\+(?=[/"])', "", text)
    found = (re.search(r'"video_url":"(https://[^"]+)"', text)
             or re.search(r'"video_versions":\[\{[^\]]*?"url":"(https://[^"]+)"', text))
    if not found:
        return None
    video = html.unescape(found[1])
    host = urlparse(video).hostname or ""
    return video if host.endswith((".cdninstagram.com", ".fbcdn.net")) else None


def _get(url):
    # Sites show their link-preview picture to preview bots even without a login
    with urlopen(Request(url, headers={"User-Agent": "facebookexternalhit/1.1"}), timeout=30) as r:
        return r.read(), r.headers.get_content_type()


def photo(url):
    """(title, picture address) from a post's page, or None."""
    page = _get(url)[0].decode("utf-8", "replace")
    tags = {}
    for tag in re.findall(r"<meta\s[^>]*>", page):
        a = dict(re.findall(r'([\w:-]+)="([^"]*)"', tag))
        tags[a.get("property")] = html.unescape(a.get("content", ""))
    # a failed video must not turn into its cover picture
    if not tags.get("og:image") or tags.get("og:video") or tags.get("og:type", "").startswith("video"):
        return None
    return tags.get("og:title") or "Photo", tags["og:image"]


class _Log:
    """Keeps what yt-dlp complains about, so the app can say why qualities are missing."""
    def __init__(self):
        self.lines = []

    def debug(self, message):
        pass

    info = debug

    def warning(self, message):
        self.lines.append(message)

    error = warning


def qualities(url):
    """{title, thumbs, list: [{p, size}] from the best down}. The list is empty when the site does not say."""
    if threads.matches(url):
        post = threads.post(url)
        _keep(url, post)
        return {"title": post["title"], "thumbs": [post["cover"]] if post["cover"] else [], "list": [],
                "why": "", "photo": post["kind"] == "photo"}
    log = _Log()
    try:
        info = _extract({**_base, "noplaylist": True, "quiet": True, "logger": log, "socket_timeout": 30}, url)
    except yt_dlp.utils.DownloadError as e:
        info = instagram_page(url)
        if not info:
            # Only for posts without a video: a failed video must not turn into its cover picture
            post = _is_photo_post(url, e) and photo(url)
            if not post:
                raise
            return {"title": post[0], "thumbs": [post[1]], "list": [], "why": "", "photo": True}
    # Other sites may tie their file addresses to the session that found them, so only these are reused
    if (_youtube(url) or _is_site(url, "instagram.com", "x.com", "twitter.com", "facebook.com", "fb.watch")) and isinstance(info.get("formats"), list):
        _keep(url, copy.deepcopy(info))
    found = choices(info.get("formats") or [])
    # yt-dlp lists thumbnails worst first, and the best ones do not always exist
    thumbs = [t["url"] for t in reversed(info.get("thumbnails") or []) if t.get("url")]
    if info.get("thumbnail"):
        thumbs.insert(0, info["thumbnail"])
    why = ""
    if found and max(found) <= 360:
        seen = " ".join(f"{f.get('format_id')}:{_p(f)}:{f.get('protocol')}" for f in info.get("formats") or []
                        if f.get("vcodec") != "none" and _p(f))
        why = "\n".join([f"Formats: {seen}", *dict.fromkeys(log.lines)])[:900]
    sound = audio_only(info.get("formats") or [])
    # without a separate sound file the video is fetched first, so its size says nothing
    rates = sounds(info.get("formats") or [])
    audio = {"size": _size(sound), "list": [{"kbps": k, "ext": rates[k].get("ext"), "size": _size(rates[k])}
                                            for k in sorted(rates, reverse=True) if k]} if sound else {"size": 0} if with_sound(info.get("formats") or []) else None
    return {"title": info.get("title") or url, "thumbs": thumbs[:8], "why": why,
            "audio": audio,
            "list": [{"p": p, "size": sum(map(_size, found[p])) if all(map(_size, found[p])) else 0}
                     for p in sorted(found, reverse=True)]}


def _ask_size(f):
    """The size of a format the site did not state, or 0."""
    box = {}
    try:
        return ranges._request(box, f["url"], {"User-Agent": direct.AGENT, **(f.get("http_headers") or {})}, 0, 0)[0]
    except Exception:
        return 0                    # only the progress bar depends on it
    finally:
        ranges._close(box)


def _only(picked):
    return lambda ctx: [f for f in ctx["formats"] if any(f is p for p in picked)]


def join(video, audio, out):
    from com.wajahatnaeem.Swiftlet import Muxer
    Muxer.join(video, audio, out)


class Download:
    def __init__(self, url, out_dir, quality=0):
        self.url, self.out_dir, self.quality = url, out_dir, quality
        self.stop = threading.Event()
        self.name, self.part_path, self.path = url, "", ""
        self.thumb = ""
        self.size = self.received = 0
        self.speed, self.eta = 0, None
        self.files, self.expected = {}, 0       # bytes per file; size of both files together
        self.parts = []                         # files being fetched in pieces

    def progress(self):
        return {"phase": "downloading", "name": self.name, "size": self.size, "received": self.received,
                "speed": self.speed, "eta": self.eta, "thumb": self.thumb}

    def _hook(self, d):
        if self.stop.is_set():
            raise DownloadCancelled()
        info = d.get("info_dict", {})
        self.name = info.get("title") or self.name
        if not self.quality:                    # YouTube picks a quality and keeps the plain card
            self.thumb = info.get("thumbnail") or self.thumb
        self.part_path = d.get("tmpfilename") or self.part_path
        self.path = d.get("filename") or self.path
        got = d.get("downloaded_bytes") or d.get("total_bytes")
        if got:
            self.files[d.get("filename")] = got
        self.received = sum(self.files.values())
        total = self.expected or d.get("total_bytes") or d.get("total_bytes_estimate")
        if total:
            self.size = max(int(total), self.received)
        self.speed, self.eta = d.get("speed") or 0, d.get("eta")

    def _options(self, chosen, name):
        return {
            **_base, "format": chosen, "outtmpl": self.out_dir + "/" + name,
            "noplaylist": True, "quiet": True, "no_warnings": True, "noprogress": True, "updatetime": False,
            "socket_timeout": 30, "progress_hooks": [self._hook],
        }

    def _run_photo(self):
        post = photo(self.url)
        if not post:
            raise ValueError("No photo was found at this link.")
        data, kind = _get(post[1])
        ext = {"image/jpeg": "jpg", "image/png": "png", "image/webp": "webp"}.get(kind)
        if not ext:
            raise ValueError("The link did not give a picture.")
        post_id = re.sub(r"\W+", "_", urlparse(self.url).path).strip("_")[-40:]
        self.name = post[0][:60]
        self.thumb = post[1]
        self.path = os.path.join(self.out_dir, f"photo_{post_id}.{ext}")
        with open(self.path, "wb") as f:
            f.write(data)
        self.size = self.received = len(data)
        return self.path

    def _run_threads(self):
        post = _take(self.url) or threads.post(self.url)
        ext = "mp4"
        if post["kind"] == "photo":
            ext = os.path.splitext(urlparse(post["url"]).path)[1].lstrip(".").lower()
            ext = ext if ext in ("jpg", "png", "webp") else "jpg"
        self.thumb = post["cover"]
        info = {"id": post["id"], "title": post["title"], "url": post["url"], "ext": ext}
        with yt_dlp.YoutubeDL(self._options("best", "%(title).80B [%(id)s].%(ext)s")) as y:
            y.process_ie_result(info, download=True)
        if not self.path:
            raise ValueError("The Threads file could not be downloaded.")
        return self.path

    def run(self):
        if threads.matches(self.url):
            return self._run_threads()
        if self.quality == -1:
            return self._run_photo()
        self.url, item, most = _mark(self.url)
        stem = "%(title).80B [%(id)s]"
        single = "best[vcodec!=none][acodec!=none]/best"
        host = urlparse(self.url).hostname or ""
        reddit = host.endswith(("reddit.com", "redd.it"))
        options = self._options(single, stem + ".%(ext)s")
        info = None if item else _take(self.url)
        if not info:
            try:
                info = _extract(options, self.url, quick=self.quality != 0 or most > 0)
            except yt_dlp.utils.DownloadError as e:
                info = None if item else instagram_page(self.url)
                if not info:
                    if not _is_photo_post(self.url, e):
                        raise
                    return self._run_photo()      # a photo post has nothing for yt-dlp
        with yt_dlp.YoutubeDL(options) as y:
            for _ in range(3):                    # Reddit share links only point at the real post
                if not reddit or info.get("_type") not in ("url", "url_transparent"):
                    break
                info = y.extract_info(info["url"], download=False, process=False)
        info = _entry(info, self.url, item)
        if most and not is_audio(self.quality):      # from a playlist: the best quality up to this one
            found = choices(info.get("formats") or [])
            if found:
                self.quality = max((p for p in found if p <= most), default=min(found))
        picked = None
        if self.quality:
            picked = _pick(info.get("formats") or [], self.quality)
            if not picked:
                raise ValueError(self._gone())
            if not is_audio(self.quality):
                stem += f" {self.quality}p"
            elif self.quality != AUDIO:
                stem += f" {-self.quality}kbps"
        # Reddit keeps video and sound apart, so they are fetched separately and joined
        if not self.quality and (reddit or host == "instagram.com" or host.endswith(".instagram.com")):
            picked = instagram_hd(info.get("formats") or [], prefer_ready=not reddit)    # Reddit: always join
        if picked and _youtube(self.url):
            try:
                path = self._run_ranges(info, picked, stem)
                return self._to_opus() if is_audio(self.quality) and path.endswith(".webm") else path
            except ranges.Refused:
                # the quick answer's addresses were refused: ask the usual way and let yt-dlp download
                self._drop_parts()
                info = _extract(options, self.url, quick=False)
                picked = _pick(info.get("formats") or [], self.quality)
                if not picked:
                    raise ValueError(self._gone())
                self.path, self.files, self.expected = "", {}, 0
        if is_audio(self.quality) and picked[0].get("vcodec") != "none":
            return self._run_extract(dict(info), picked, stem)
        if picked and len(picked) == 2:
            self._run_pair(dict(info), picked, stem)
        if not self.path:                       # also when Instagram's two files could not be joined
            chosen = _only(picked) if picked and len(picked) == 1 else single
            with yt_dlp.YoutubeDL(self._options(chosen, stem + ".%(ext)s")) as y:
                y.process_ie_result(info, download=True)
        if not self.path:
            raise ValueError("No downloadable video was found at this link.")
        if is_audio(self.quality) and self.path.endswith(".webm"):
            return self._to_opus()
        return self.path

    def _run_extract(self, info, picked, stem):
        """No separate sound file: fetch the video, keep its sound, drop the video."""
        # its own name, so an earlier video download of this post is never touched
        with yt_dlp.YoutubeDL(self._options(_only(picked), stem + ".sound.%(ext)s")) as y:
            done = y.process_ie_result(info, download=True)
            video = y.prepare_filename({**done, **picked[0]})
        final = video.rsplit(".sound.", 1)[0] + ".m4a"
        try:
            from com.wajahatnaeem.Swiftlet import Muxer
            Muxer.extract(video, final)
        finally:
            if os.path.isfile(video):
                os.remove(video)
        self.path = final
        self.size = self.received = os.path.getsize(final)
        return final

    def _to_opus(self):
        """Opus arrives in a WebM file, which players take for a video, so it moves into an Ogg one."""
        from com.wajahatnaeem.Swiftlet import Muxer
        webm = self.path
        final = webm[:-len(".webm")] + ".opus"
        Muxer.extract(webm, final)
        os.remove(webm)
        self.path = final
        self.size = self.received = os.path.getsize(final)
        return final

    def _gone(self):
        what = ("Audio only" if self.quality == AUDIO else f"{-self.quality} kbps audio" if is_audio(self.quality)
                else f"{self.quality}p")
        return f"{what} is no longer offered. Tap Download to choose again."

    def _drop_parts(self):
        """Pieces are written out of order, so yt-dlp must never continue one of these files."""
        for path in self.parts:
            for name in (path + ".part", path + ".part.json"):
                if os.path.isfile(name):
                    os.remove(name)
        self.parts = []

    def _run_ranges(self, info, picked, stem):
        """YouTube: each file in parallel pieces, then video and sound joined."""
        pair = len(picked) == 2
        name = stem + (".f%(format_id)s.%(ext)s" if pair else ".%(ext)s")
        with yt_dlp.YoutubeDL(self._options(_only(picked), name)) as y:
            done = y.process_ie_result(dict(info), download=False)
            paths = [y.prepare_filename({**done, **f}) for f in picked]
        final = paths[0].rsplit(".f", 1)[0] + "." + picked[0]["ext"] if pair else paths[0]
        self.name, self.path = done.get("title") or self.name, final
        sizes = [_size(f) for f in picked]
        self.size = sum(sizes) if all(sizes) else 0
        os.makedirs(self.out_dir, exist_ok=True)
        if os.path.isfile(final):
            self.size = self.received = os.path.getsize(final)
            return final
        before = 0
        for f, path in zip(picked, paths):
            self.parts.append(path)
            if not os.path.isfile(path):
                client = parse_qs(urlparse(f["url"]).query).get("c", [""])[0].lower()
                headers = dict(f.get("http_headers") or {})
                agent = INNERTUBE_CLIENTS.get(client, {}).get("INNERTUBE_CONTEXT", {}).get("client", {}).get("userAgent")
                if agent:
                    headers["User-Agent"] = agent
                self.part_path = path + ".part"
                start = [time.monotonic(), None]

                def progress(received, size, before=before):
                    now = time.monotonic()
                    if start[1] is None:
                        start[1] = received
                    self.received = before + received
                    self.size = max(self.size, self.received)
                    self.speed = (received - start[1]) / max(now - start[0], 0.001)
                    self.eta = int((self.size - self.received) / self.speed) if self.speed else None

                if not ranges.fetch(f["url"], headers, path, self.stop, progress):
                    raise DownloadCancelled()
            before += os.path.getsize(path)
        if pair:
            join(paths[0], paths[1], final)
            for path in paths:
                os.remove(path)
        self.size = self.received = os.path.getsize(final)
        self.parts = []
        return final

    def _run_pair(self, info, pair, stem):
        sizes = [_size(f) or _ask_size(f) for f in pair]     # one progress bar for both files
        self.expected = sum(sizes) if all(sizes) else 0
        with yt_dlp.YoutubeDL(self._options(_only(pair), stem + ".f%(format_id)s.%(ext)s")) as y:
            done = y.process_ie_result(info, download=True)
            paths = [y.prepare_filename({**done, **f}) for f in pair]
        final = paths[0].rsplit(".f", 1)[0] + "." + pair[0]["ext"]
        try:
            if not all(map(os.path.isfile, paths)):
                raise ValueError("The video or audio part was not downloaded.")
            join(paths[0], paths[1], final)
        except Exception:
            if self.quality:
                raise
            final = ""                          # Instagram: fall back to the ready file
            self.files, self.expected = {}, 0
        for path in paths:
            if os.path.isfile(path):
                os.remove(path)
        self.path = final
