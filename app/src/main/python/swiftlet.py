"""Swiftlet: parallel, resumable Telegram downloader. Used by the Android app and as a CLI (Termux)."""
import argparse, asyncio, base64, hashlib, json, os, re, sys, time
from collections import deque
from urllib.parse import parse_qs, urlparse

from telethon import TelegramClient, functions, types, utils
from telethon.network import ConnectionTcpMTProxyRandomizedIntermediate, MTProtoSender
from telethon.tl.alltlobjects import LAYER

PART = 512 * 1024          # valid upload.getFile limit: 4 KB multiple that divides 1 MB
TIMEOUT = 120              # seconds for one part; generous for very slow links
MAX_FAILS = 30             # consecutive failures per connection before giving up


def parse_link(link):
    """Return (chat, message_id, comment_id). chat is a username, a numeric channel id or a PeerUser.
    For a bot start link, message_id is None and comment_id holds the start parameter."""
    link = link.strip()
    if "://" not in link:
        link = "https://" + link
    u = urlparse(link)
    q = {k: v[0] for k, v in parse_qs(u.query).items()}
    comment = int(q["comment"]) if q.get("comment", "").isdigit() else None
    if u.scheme == "tg":
        if u.netloc == "openmessage" and q.get("user_id", "").isdigit() and q.get("message_id", "").isdigit():
            return types.PeerUser(int(q["user_id"])), int(q["message_id"]), None
        if u.netloc == "resolve" and "domain" in q and "start" in q:
            return q["domain"], None, q["start"]
        if u.netloc == "resolve" and "domain" in q and "post" in q:
            return q["domain"], int(q["post"]), comment
        if u.netloc == "privatepost" and "channel" in q and "post" in q:
            return int(q["channel"]), int(q["post"]), comment
    elif u.netloc.lower() in ("t.me", "telegram.me", "www.t.me"):
        p = [x for x in u.path.split("/") if x]
        if p and p[0] == "s":
            p = p[1:]
        if len(p) == 1 and q.get("start"):
            return p[0], None, q["start"]
        if p and (p[0].startswith("+") or p[0] == "joinchat"):
            raise ValueError("This is an invite link. Join in the official app first, then paste the link of the message with the file.")
        if len(p) >= 3 and p[0] == "c" and p[1].isdigit() and p[-1].isdigit():
            return int(p[1]), int(p[-1]), comment
        if len(p) >= 2 and p[0] != "c" and p[-1].isdigit():
            return p[0], int(p[-1]), comment
    raise ValueError("This is not a message link. Example: https://t.me/channel/123 or https://t.me/c/1234567890/123")


def parse_proxy(link):
    """Return (host, port, secret) from a t.me/proxy or tg://proxy link."""
    link = link.strip()
    if "://" not in link:
        link = "https://" + link
    u = urlparse(link)
    q = {k: v[0] for k, v in parse_qs(u.query).items()}
    mtproto = (u.scheme == "tg" and u.netloc == "proxy") or u.path == "/proxy"
    if not (mtproto and q.get("server") and q.get("port", "").isdigit() and q.get("secret")):
        raise ValueError("This is not an MTProto proxy link. Example: https://t.me/proxy?server=...&port=...&secret=...")
    text = q["secret"].replace(" ", "+")
    try:
        if re.fullmatch(r"(?:[0-9a-fA-F]{2})+", text):
            raw = bytes.fromhex(text)
        else:
            raw = base64.urlsafe_b64decode(text.replace("+", "-").replace("/", "_") + "=" * (-len(text) % 4))
    except ValueError:
        raise ValueError("The proxy secret is invalid")
    if len(raw) > 17 and raw[0] == 0xEE:
        raise ValueError("Fake-TLS (ee) proxies are not supported. Use a proxy with a dd or plain secret.")
    if len(raw) == 17 and raw[0] == 0xDD:
        raw = raw[1:]
    if len(raw) != 16:
        raise ValueError("The proxy secret is invalid")
    return q["server"], int(q["port"]), "dd" + raw.hex()     # Telethon strips the dd again


def safe_name(name):
    name = re.sub(r'[\x00-\x1f/\\:*?"<>|]', "_", name or "").strip(" .") or "file"
    stem, ext = os.path.splitext(name)
    while len((stem + ext).encode()) > 180 and stem:
        stem = stem[:-1]
    return stem + ext


def unique_path(path):
    stem, ext = os.path.splitext(path)
    n = 1
    while os.path.exists(path):
        path = f"{stem} ({n}){ext}"
        n += 1
    return path


def sha256_file(path):
    h = hashlib.sha256()
    with open(path, "rb") as f:
        for block in iter(lambda: f.read(1 << 20), b""):
            h.update(block)
    return h.hexdigest()


class FileInfo:
    def __init__(self, location, dc_id, size, name, file_id, refresh=None):
        self.location, self.dc_id, self.size = location, dc_id, size
        self.name, self.file_id, self.refresh = name, file_id, refresh
        self.more = 0       # other files a bot sent along with this one


async def start_bot(client, bot, param, wait=30):
    """Press Start on a bot and return (first file message id, number of further files)."""
    if not getattr(bot, "bot", False):
        raise ValueError("This link does not point to a bot.")
    last = await client.get_messages(bot, limit=1)
    after = last[0].id if last else 0
    await client(functions.messages.StartBotRequest(bot=bot, peer=bot, start_param=param))
    reply = ""
    for _ in range(wait // 2):
        await asyncio.sleep(2)
        new = [m for m in await client.get_messages(bot, min_id=after, limit=50) if not m.out]
        files = sorted(m.id for m in new if m.document)
        if files:
            return files[0], len(files) - 1
        reply = next((m.message for m in new if m.message), reply)
    said = f" It said: {reply[:200]}" if reply else ""
    raise ValueError(f"The bot did not send a file. Open it in Telegram, finish its steps, then try again.{said}")


async def resolve(client, link):
    """Find the file behind a message link, using only what this account can already see."""
    chat, msg_id, comment = parse_link(link)
    more = 0

    async def fetch():
        nonlocal msg_id, comment, more
        if isinstance(chat, str):
            entity = await client.get_entity(chat)
        else:
            peer = types.PeerChannel(chat) if isinstance(chat, int) else chat
            try:
                entity = await client.get_entity(peer)
            except ValueError:
                await client.get_dialogs()      # fills the access-hash cache
                entity = await client.get_entity(peer)
        if msg_id is None:                      # bot link: press Start once, then reuse the message
            msg_id, more = await start_bot(client, entity, comment)
            comment = None
        wanted = msg_id
        if comment:
            full = await client(functions.channels.GetFullChannelRequest(entity))
            linked = full.full_chat.linked_chat_id
            if not linked:
                raise ValueError("This channel has no comments group.")
            entity = next(c for c in full.chats if c.id == linked)
            wanted = comment
        msg = await client.get_messages(entity, ids=wanted)
        if msg is None:
            raise ValueError("Message not found, or this account has no access to it.")
        if msg.noforwards or getattr(entity, "noforwards", False):
            raise ValueError("Saving content is restricted in this chat, so it will not be downloaded.")
        if not msg.document:
            raise ValueError("This message has no file (a document, video or audio is needed).")
        return msg

    def location(doc):
        return types.InputDocumentFileLocation(doc.id, doc.access_hash, doc.file_reference, thumb_size="")

    msg = await fetch()
    doc = msg.document
    name = msg.file.name or f"telegram_{doc.id}{msg.file.ext or ''}"

    async def refresh():
        new = (await fetch()).document
        if new.id != doc.id:
            raise ValueError("The file in this message has changed.")
        return location(new)

    info = FileInfo(location(doc), doc.dc_id, doc.size, safe_name(name), doc.id, refresh)
    info.more = more
    return info


class Connections:
    """Extra MTProto connections to the file's data centre (same login, no new session).
    With several proxies, new connections are dealt to them in turn so all of them work at once."""

    def __init__(self, client, proxies=()):
        self.client, self.keys, self.lock = client, {}, asyncio.Lock()
        self.proxies = [parse_proxy(p) for p in proxies]
        self.turn, self.bad = 0, {}                # proxy number -> time of its last failure

    def _order(self):
        """Proxy numbers to try for the next connection; recently failed ones go last."""
        n = len(self.proxies)
        order = [(self.turn + k) % n for k in range(n)]
        self.turn += 1
        return sorted(order, key=lambda i: time.monotonic() - self.bad.get(i, -1e9) < 60)

    async def open(self, dc_id):
        c = self.client
        async with self.lock:                     # _init_request is shared, so one at a time
            if dc_id not in self.keys:
                if dc_id == c.session.dc_id:
                    self.keys[dc_id] = c.session.auth_key
                else:
                    sender = await c._create_exported_sender(dc_id)
                    self.keys[dc_id] = sender.auth_key
                    sender.proxy_number = self.proxies.index(c._proxy) if c._proxy in self.proxies else None
                    return sender
            dc = await c._get_dc(dc_id)
            if not self.proxies:
                return await self._open(dc, None)
            error = None
            for i in self._order():
                try:
                    sender = await self._open(dc, i)
                    self.bad.pop(i, None)
                    return sender
                except Exception as e:
                    error, self.bad[i] = e, time.monotonic()
            raise error

    async def _open(self, dc, number):
        c = self.client
        proxy, extra = c._proxy, {}
        if number is not None:
            proxy = self.proxies[number]
            c._init_request.proxy = types.InputClientProxy(proxy[0], proxy[1])
            extra = {"retries": 1, "connect_timeout": 10}       # a dead proxy must not hold up the others
        sender = MTProtoSender(self.keys[dc.id], loggers=c._log, **{"retries": 2, **extra})
        try:
            await asyncio.wait_for(sender.connect(c._connection(
                dc.ip_address, dc.port, dc.id, loggers=c._log, proxy=proxy, local_addr=c._local_addr)), 30)
            c._init_request.query = functions.help.GetConfigRequest()
            await asyncio.wait_for(sender.send(
                functions.InvokeWithLayerRequest(LAYER, c._init_request)), 30 if number is not None else TIMEOUT)
        except BaseException:
            await sender.disconnect()
            raise
        sender.proxy_number = number
        if number is not None:      # lets a download say that this proxy stopped answering
            sender.mark_bad = lambda: self.bad.__setitem__(number, time.monotonic())
        return sender


class Download:
    def __init__(self, info, out_dir, open_sender, connections=4, verify=True, expected_sha256=None):
        self.info, self.out_dir, self.open_sender = info, out_dir, open_sender
        self.n = max(1, min(int(connections), 16))
        self.verify, self.expected = verify, (expected_sha256 or "").strip().lower()
        self.part_path = os.path.join(out_dir, f"{info.name}.{info.file_id}.part")
        self.state_path = self.part_path + ".json"
        self.parts = (info.size + PART - 1) // PART
        self.done = set()
        self.phase, self.floods, self.retries, self.note = "connecting", 0, 0, ""
        self.via = {}       # proxy number -> bytes it has delivered
        self.samples = deque()
        self.generation, self.ref_lock = 0, asyncio.Lock()
        self.last_save = 0

    def length(self, i):
        return min(PART, self.info.size - i * PART)

    @property
    def received(self):
        return sum(self.length(i) for i in self.done)

    def progress(self):
        got, now = self.received, time.monotonic()
        self.samples.append((now, got))
        while len(self.samples) > 2 and now - self.samples[0][0] > 15:
            self.samples.popleft()
        t0, b0 = self.samples[0]
        speed = max(0, got - b0) / (now - t0) if now > t0 else 0
        return {"phase": self.phase, "name": self.info.name, "size": self.info.size, "received": got,
                "speed": speed, "eta": (self.info.size - got) / speed if speed else None,
                "dc": self.info.dc_id, "connections": self.n, "floods": self.floods,
                "retries": self.retries, "note": self.note,
                "via": " · ".join(f"Proxy {i + 1}: {b / 1048576:.1f} MB" for i, b in sorted(self.via.items()))}

    def load(self):
        try:
            with open(self.state_path) as f:
                s = json.load(f)
            if s["size"] == self.info.size and s["part"] == PART and os.path.getsize(self.part_path) == self.info.size:
                self.done = {i for i in s["done"] if 0 <= i < self.parts}
        except (OSError, ValueError, KeyError):
            self.done = set()

    def save(self, fd):
        os.fsync(fd)        # data must be on disk before the state says it is
        with open(self.state_path + ".tmp", "w") as f:
            json.dump({"size": self.info.size, "part": PART, "done": sorted(self.done)}, f)
        os.replace(self.state_path + ".tmp", self.state_path)
        self.last_save = time.monotonic()

    async def call(self, box, make_request):
        """Send one request on the connection held in box, surviving floods, drops and expired references."""
        fails = 0
        while True:
            generation = self.generation
            try:
                if box[0] is None:
                    box[0] = await self.open_sender(self.info.dc_id)
                return await asyncio.wait_for(box[0].send(make_request()), TIMEOUT)
            except asyncio.CancelledError:
                raise
            except Exception as e:
                kind, seconds = type(e).__name__, getattr(e, "seconds", None)
                if "Flood" in kind and seconds is not None:
                    self.floods += 1
                    self.note = f"Telegram rate limit ({seconds}s wait)"
                    await asyncio.sleep(seconds + 0.5)
                    continue
                fails += 1
                self.retries += 1
                self.note = f"Retry: {kind}"
                if fails >= MAX_FAILS:
                    raise
                if kind.startswith("FileReference"):
                    async with self.ref_lock:
                        if generation == self.generation:
                            self.info.location = await self.info.refresh()
                            self.generation += 1
                    continue
                if kind == "FileMigrateError":
                    self.info.dc_id = e.new_dc
                elif getattr(e, "code", None) in (400, 401, 403, 406):
                    raise                           # permanent: no access, logged out, bad request
                if isinstance(e, (OSError, asyncio.TimeoutError)):
                    getattr(box[0], "mark_bad", lambda: None)()   # reconnect through another proxy
                await self.close(box)
                await asyncio.sleep(min(2 ** min(fails, 5), 30))

    @staticmethod
    async def close(box):
        sender, box[0] = box[0], None
        if sender is not None:
            try:
                await sender.disconnect()
            except Exception:
                pass

    async def worker(self, fd, queue):
        box = [None]
        try:
            while queue:
                i = queue.popleft()
                for attempt in range(5):
                    result = await self.call(box, lambda: functions.upload.GetFileRequest(
                        self.info.location, offset=i * PART, limit=PART))
                    data = getattr(result, "bytes", None)
                    if data is not None and len(data) == self.length(i):
                        break
                    self.retries += 1
                else:
                    raise IOError(f"Server sent the wrong size for part {i}")
                os.pwrite(fd, data, i * PART)
                self.done.add(i)
                number = getattr(box[0], "proxy_number", None)
                if number is not None:
                    self.via[number] = self.via.get(number, 0) + len(data)
                self.note = ""
                if time.monotonic() - self.last_save > 2:
                    self.save(fd)
        finally:
            await self.close(box)

    async def fetch_missing(self, fd):
        queue = deque(i for i in range(self.parts) if i not in self.done)
        self.phase = "downloading"
        self.samples.clear()
        tasks = [asyncio.ensure_future(self.worker(fd, queue)) for _ in range(min(self.n, len(queue)))]
        try:
            await asyncio.gather(*tasks)
        finally:
            for t in tasks:
                t.cancel()
            await asyncio.gather(*tasks, return_exceptions=True)

    async def bad_parts(self, fd):
        """Compare with Telegram's own SHA-256 chunk hashes. Returns (bad part numbers, bytes checked)."""
        self.phase = "verifying"
        box, offset, bad = [None], 0, set()
        try:
            while offset < self.info.size:
                hashes = await self.call(box, lambda: functions.upload.GetFileHashesRequest(
                    self.info.location, offset))
                if not hashes or hashes[-1].offset + hashes[-1].limit <= offset:
                    break
                for h in hashes:
                    if h.offset != offset:
                        continue
                    if hashlib.sha256(os.pread(fd, h.limit, h.offset)).digest() != h.hash:
                        bad.update(range(h.offset // PART, (min(h.offset + h.limit, self.info.size) - 1) // PART + 1))
                    offset = h.offset + h.limit
        except asyncio.CancelledError:
            raise
        except Exception as e:
            self.note = f"Hash check could not run: {type(e).__name__}"
        finally:
            await self.close(box)
        return bad, min(offset, self.info.size)

    async def run(self):
        os.makedirs(self.out_dir, exist_ok=True)
        self.load()
        if not self.done:
            free = os.statvfs(self.out_dir)
            if free.f_bavail * free.f_frsize < self.info.size:
                raise IOError("Not enough storage space")
        fd = os.open(self.part_path, os.O_RDWR | os.O_CREAT, 0o600)
        checked = 0
        try:
            os.ftruncate(fd, self.info.size)
            await self.fetch_missing(fd)
            if self.verify:
                bad, checked = await self.bad_parts(fd)
                if bad:
                    self.done -= bad
                    await self.fetch_missing(fd)
                    bad, checked = await self.bad_parts(fd)
                    if bad:
                        self.done -= bad
                        raise IOError("Hash mismatch. Run again to fetch only the bad parts.")
        finally:
            try:
                self.save(fd)
            finally:
                os.close(fd)
        if len(self.done) != self.parts or os.path.getsize(self.part_path) != self.info.size:
            raise IOError("The file is incomplete")
        self.phase = "hashing"
        digest = await asyncio.get_running_loop().run_in_executor(None, sha256_file, self.part_path)
        final = unique_path(os.path.join(self.out_dir, self.info.name))
        os.replace(self.part_path, final)
        os.remove(self.state_path)
        if self.expected and digest != self.expected:
            self.phase = "failed"
            raise IOError(f"SHA-256 mismatch. Got: {digest}. File: {final}")
        self.phase = "done"
        return {"path": final, "sha256": digest, "size": self.info.size,
                "server_verified": bool(self.verify and checked >= self.info.size)}


async def benchmark(info, open_sender, counts=(1, 4, 8), sample=8 * 1024 * 1024, report=print):
    """Time the first `sample` bytes with different connection counts. Nothing is written to storage."""
    results = []
    for n in counts:
        d = Download(info, ".", open_sender, n)
        total = min(sample, info.size)
        queue = deque(range((total + PART - 1) // PART))

        async def one(box):
            while queue:
                i = queue.popleft()
                await d.call(box, lambda: functions.upload.GetFileRequest(info.location, offset=i * PART, limit=PART))

        boxes = [[None] for _ in range(n)]
        try:
            for box in boxes:                       # connect first, so setup time is not counted
                box[0] = await open_sender(info.dc_id)
            start = time.monotonic()
            await asyncio.gather(*(one(b) for b in boxes))
            seconds = time.monotonic() - start
        finally:
            for box in boxes:
                await d.close(box)
        results.append({"connections": n, "speed": total / max(seconds, 1e-6), "floods": d.floods})
        report(f"{n} connection: {results[-1]['speed'] / 1024:.0f} KB/s (limit warnings: {d.floods})")
    return results


def make_client(session, api_id, api_hash, proxy=""):
    extra = {}
    if proxy:
        extra = {"connection": ConnectionTcpMTProxyRandomizedIntermediate, "proxy": parse_proxy(proxy)}
    return TelegramClient(session, int(api_id), api_hash, receive_updates=False, flood_sleep_threshold=60, **extra)


# ---------------------------------------------------------------- command line (Termux / PC)
async def cli(args):
    base = os.path.expanduser("~/.swiftlet")
    os.makedirs(base, mode=0o700, exist_ok=True)
    os.chmod(base, 0o700)
    conf = os.path.join(base, "api.json")
    if os.path.exists(conf):
        with open(conf) as f:
            api = json.load(f)
    else:
        print("Get api_id and api_hash from my.telegram.org -> API development tools")
        api = {"id": int(input("api_id: ")), "hash": input("api_hash: ").strip()}
        with open(os.open(conf, os.O_WRONLY | os.O_CREAT, 0o600), "w") as f:
            json.dump(api, f)
    client = make_client(os.path.join(base, "account"), api["id"], api["hash"])
    await client.start()          # asks phone, code and (only if enabled) 2FA password
    try:
        if args.command == "logout":
            await client.log_out()
            return
        info = await resolve(client, args.link)
        print(f"{info.name}  {info.size / 1048576:.1f} MB  DC {info.dc_id}")
        pool = Connections(client)
        if args.command == "bench":
            await benchmark(info, pool.open, sample=args.mb * 1048576)
            return
        d = Download(info, args.out, pool.open, args.connections, not args.no_verify, args.sha256)
        task = asyncio.ensure_future(d.run())
        while not task.done():
            await asyncio.wait([task], timeout=1)
            p = d.progress()
            eta = "?" if p["eta"] is None else time.strftime("%H:%M:%S", time.gmtime(p["eta"]))
            print(f"\r{p['phase']} {p['received'] * 100 / max(p['size'], 1):5.1f}%  {p['speed'] / 1024:7.0f} KB/s"
                  f"  ETA {eta}  {p['note'][:40]:40}", end="", flush=True)
        result = task.result()
        print(f"\nSaved: {result['path']}\nSHA-256: {result['sha256']}"
              f"\nTelegram hash check: {'PASS' if result['server_verified'] else 'not done (size checked only)'}")
    finally:
        await client.disconnect()


def main():
    ap = argparse.ArgumentParser(prog="swiftlet")
    sub = ap.add_subparsers(dest="command", required=True)
    g = sub.add_parser("get")
    g.add_argument("link")
    g.add_argument("-c", "--connections", type=int, default=4)
    g.add_argument("-o", "--out", default=".")
    g.add_argument("--sha256")
    g.add_argument("--no-verify", action="store_true")
    b = sub.add_parser("bench")
    b.add_argument("link")
    b.add_argument("--mb", type=int, default=8)
    sub.add_parser("logout")
    try:
        asyncio.run(cli(ap.parse_args()))
    except KeyboardInterrupt:
        print("\nPaused. Run the same command again to resume.")
    except (ValueError, IOError) as e:
        sys.exit(f"\nError: {e}")


if __name__ == "__main__":
    main()
