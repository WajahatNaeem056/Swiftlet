"""Thin layer between the Kotlin UI and swiftlet. One asyncio loop on a background thread."""
import asyncio, json, logging, os, threading, time, glob, re
from collections import defaultdict

import direct
import swiftlet
import tgrange
import web
from telethon import errors, functions
from telethon.crypto import AES, AuthKey
from telethon.network import MTProtoSender
from telethon.network.connection import ConnectionTcpFull, ConnectionTcpMTProxyRandomizedIntermediate

_loop = asyncio.new_event_loop()
threading.Thread(target=_loop.run_forever, daemon=True).start()
_base = _out = _lib = None
_client = _pool = None
_phone = _hash = None
_running = {}           # link -> {"task", "download", "stopping"}, oldest first
_queue = {}             # link -> start arguments, waiting for a free place, in the order added
_finished = []          # paths of new files, until the service has collected them
_limit = 3
_connecting = asyncio.Lock()
_resolving = asyncio.Lock()     # a bot link waits for the bot's answer, so one at a time


def _use_android_aes():
    """Telethon's pure-Python AES is far too slow; use the phone's hardware AES instead."""
    from com.wajahatnaeem.Swiftlet import AesIge

    def encrypt(plain, key, iv):
        if len(plain) % 16:
            plain += os.urandom(16 - len(plain) % 16)
        return bytes(AesIge.crypt(plain, key, iv, True))

    AES.encrypt_ige = staticmethod(encrypt)
    AES.decrypt_ige = staticmethod(lambda data, key, iv: bytes(AesIge.crypt(data, key, iv, False)))


def _run(coro, timeout=90):
    return asyncio.run_coroutine_threadsafe(coro, _loop).result(timeout)


def _read(name, default):
    try:
        with open(os.path.join(_base, name)) as f:
            return json.load(f)
    except (OSError, ValueError):
        return default


def _write(name, value):
    path = os.path.join(_base, name)
    with open(path + ".tmp", "w") as f:
        json.dump(value, f)
    os.replace(path + ".tmp", path)


def init(files_dir, download_dir, lib_dir):
    global _base, _out, _lib
    if _base is None:
        _use_android_aes()
        _base, _out, _lib = files_dir, download_dir, lib_dir
        web.setup(lib_dir, os.path.join(files_dir, "yt-dlp"))


def _active():
    """The proxies in use: one saved link per line, none when the switch is off."""
    return _read("proxy.json", "").split() if proxy_on() else []


async def _connect():
    global _client, _pool
    api = _read("api.json", None)
    if not api:
        return None
    async with _connecting:
        if _client is not None and _client.is_connected():
            return _client
        links = _active()
        for link in links or [""]:              # the first proxy that answers carries the login
            if _client is None:
                _client = swiftlet.make_client(os.path.join(_base, "account"), api["id"], api["hash"], link)
                _pool = swiftlet.Connections(_client, links)
            try:
                await asyncio.wait_for(_client.connect(), 20 if len(links) > 1 else 30)
                return _client
            except (asyncio.TimeoutError, OSError):
                await _drop()
            except BaseException:
                await _drop()
                raise
        raise ConnectionError("Could not connect to Telegram. Check your internet, VPN or proxy.")


async def _drop():
    global _client
    client, _client = _client, None
    if client:
        await client.disconnect()


def proxy():
    return _read("proxy.json", "")


def proxy_on():
    return _read("proxy_on.json", True)


def set_proxy_on(on):
    """Turn the saved proxy on or off without deleting its link."""
    async def go():
        async with _connecting:
            _write("proxy_on.json", bool(on))
            await _drop()
    pause()
    _run(go())


def set_proxy(links):
    """One proxy link per line; empty removes them all. Newly saved links are turned on."""
    links = links.split()
    for link in links:
        swiftlet.parse_proxy(link)

    async def go():
        async with _connecting:
            _write("proxy.json", "\n".join(links))
            _write("proxy_on.json", True)
            await _drop()
    pause()
    _run(go())


async def _handshake(link):
    """Reach Telegram without api_id: only the MTProto key exchange, through the proxy if one is given."""
    loggers = defaultdict(logging.getLogger)
    extra = {"proxy": swiftlet.parse_proxy(link)} if link else {}
    kind = ConnectionTcpMTProxyRandomizedIntermediate if link else ConnectionTcpFull
    sender = MTProtoSender(AuthKey(None), loggers=loggers, retries=1, auto_reconnect=False, connect_timeout=10)
    try:
        await sender.connect(kind("149.154.167.51", 443, 2, loggers=loggers, **extra))
    finally:
        await sender.disconnect()


def check():
    """Try to reach Telegram through each proxy (or directly) and report every one."""
    async def one(link):
        start = time.monotonic()
        try:
            await asyncio.wait_for(_handshake(link), 30)
        except Exception:
            return None
        return f"Connected · {int((time.monotonic() - start) * 1000)} ms"

    async def go():
        links = _active()
        results = await asyncio.gather(*(one(link) for link in links or [""]))
        if results[0] is None and not _busy():
            async with _connecting:
                await _drop()                    # reconnect, possibly through another proxy
        if not any(results):
            raise ConnectionError("No response from Telegram")
        if len(results) == 1:
            return results[0]
        return "\n".join(f"{n}: {r or 'Not working'}" for n, r in enumerate(results, 1))
    return _run(go())


def signed_in():
    async def go():
        c = await _connect()
        return bool(c and await c.is_user_authorized())
    return _run(go())


def send_code(api_id, api_hash, phone):
    async def go():
        global _client, _phone, _hash
        if _client:
            await _client.disconnect()
            _client = None
        _write("api.json", {"id": int(api_id), "hash": api_hash.strip()})
        c = await _connect()
        sent = await c.send_code_request(phone.strip())
        _phone, _hash = phone.strip(), sent.phone_code_hash
    _run(go())


def sign_in(code, password):
    """Returns "ok" or "password" (account has two-step verification). The password is never stored."""
    async def go():
        c = await _connect()
        try:
            if password:
                await c.sign_in(password=password)
            else:
                await c.sign_in(_phone, code.strip(), phone_code_hash=_hash)
        except errors.SessionPasswordNeededError:
            return "password"
        return "ok"
    return _run(go())


def logout():
    async def go():
        global _client
        c = await _connect()
        if c and not await c.log_out():
            raise RuntimeError("Logout failed, try again")
        _client = None
    pause()
    _run(go())


def _remember(link, status, **extra):
    items = _read("history.json", [])
    # keep what is already known: a retry that cannot connect must not erase name and size
    old = next((h for h in items if h["link"] == link), {})
    now = int(time.time())
    added = old.get("added", 0) if old else now
    me = _running.get(link)
    if me:                              # time spent downloading, pauses not counted
        extra["spent"] = _spent(me)
    entry = {"link": link, "name": link, "size": 0, **old, **extra, "status": status, "time": now, "added": added}
    if old and status != "queued":       # a link started again goes back to the top
        items[items.index(old)] = entry
    else:
        if old:
            items.remove(old)
        items.insert(0, entry)
    _write("history.json", items[:100])


def _spent(me):
    return round(me["base"] + time.monotonic() - me["since"])


def _resumable(h):
    if "part" in h:
        return bool(h["part"]) and os.path.exists(h["part"])
    # entries saved by older versions have no part path
    return h.get("size", 0) > 0 and h["status"] in ("paused", "failed", "downloading", "queued")


def _delete_partial(h):
    """Delete what an unfinished download left behind. Finished files are never touched."""
    part = h.get("part", "")
    if h["status"] not in ("paused", "failed", "downloading", "queued") or not part or not os.path.exists(part):
        return
    files = [part]
    if os.path.isdir(part):                         # a range: finished files stay, partial ones go
        files = glob.glob(os.path.join(glob.escape(part), "*.part*"))
    elif part.endswith(".aria2"):                     # aria2: the unfinished file sits next to it
        files.append(part[:-len(".aria2")])
    elif part.endswith(".part"):
        files += [part + ".json", part + ".json.tmp", part[:-len(".part")] + ".ytdl"]
        pair = re.match(r"(.*)\.f[^.]+\.[^.]+\.part$", part)
        if pair:                                    # video and audio are downloaded as two files
            files += glob.glob(glob.escape(pair[1]) + ".f*")
    for path in files:
        if os.path.isfile(path):
            os.remove(path)


def clear_history():
    """Remove finished and failed entries, with the failed ones' unfinished files. Paused and active ones stay."""
    async def go():
        kept = []
        for h in _read("history.json", []):
            active = h["link"] in _running or h["link"] in _queue
            if active or (h["status"] in ("paused", "downloading", "queued") and _resumable(h)):
                kept.append(h)
            elif h["status"] == "failed":
                _delete_partial(h)
        _write("history.json", kept)
    _run(go())


def delete(link):
    """Remove one entry and its unfinished file. A running download is left alone."""
    async def go():
        if link in _running:
            return
        _queue.pop(link, None)
        items = _read("history.json", [])
        for h in items:
            if h["link"] == link:
                _delete_partial(h)
        _write("history.json", [h for h in items if h["link"] != link])
    _run(go())


async def _web_job(me, link, url, quality, connections, split=1):
    meta = {}
    job = me["download"] = web.Download(url, _out, quality)
    worker = None
    reserved = ""

    def keep(status, **extra):
        if job.name != url:
            meta.update(name=job.name, size=job.size, part=job.part_path, quality=quality, received=job.received)
        _remember(link, status, **meta, **extra)

    try:
        os.makedirs(_out, exist_ok=True)
        old = next((h.get("part", "") for h in _read("history.json", []) if h["link"] == link), "")
        keep("downloading", note="")
        loop = asyncio.get_running_loop()
        found = None if quality else await loop.run_in_executor(None, direct.probe, url)
        if found:
            job = me["download"] = direct.Download(found, _out, connections, _lib, _base, old, split)
            reserved = job.path
            if job.resume is not None:
                meta["resume"] = job.resume
            keep("downloading")
        worker = loop.run_in_executor(None, job.run)
        path = await asyncio.shield(worker)
        keep("done", path=path)
        _finished.append(path)
    except asyncio.CancelledError:
        job.stop.set()          # the worker thread ends at its next progress report
        if worker:              # wait for it, so nothing is written after pause() returns
            await asyncio.wait([worker], timeout=60)
            if worker.done():
                worker.exception()      # expected after stop; mark it as seen
        keep("paused")
    except Exception as e:
        keep("failed", note=str(e) or type(e).__name__)
    finally:
        direct.release(reserved)


async def _range_job(me, link, connections, verify):
    meta = {}
    job = None

    def keep(status, **extra):
        if job and job.folder:
            meta.update(name=job.name, size=job.size, part=job.folder, received=job.received,
                        count=job.progress()["count"])
        _remember(link, status, **meta, **extra)

    try:
        keep("downloading", note="", resume=True)
        async with _resolving:
            c = await _connect()
        job = me["download"] = tgrange.Range(c, link, _out, _pool.open, connections, verify)
        result = await job.run(lambda: keep("downloading"))
        keep("done", path=result["path"], note=result["note"])
        _finished.extend(result["files"])
    except asyncio.CancelledError:
        keep("paused")
    except Exception as e:
        keep("failed", note=str(e) or type(e).__name__)


async def _job(me, link, connections, verify, sha):
    meta = {}

    def received():
        if me["download"]:
            meta["received"] = me["download"].progress()["received"]

    try:
        _remember(link, "downloading", note="")
        async with _resolving:
            c = await _connect()
            info = await swiftlet.resolve(c, link)
        meta = {"name": info.name, "size": info.size, "resume": True}
        _remember(link, "downloading", **meta)
        download = swiftlet.Download(info, _out, _pool.open, connections, verify, sha)
        # two links to one file would write into the same partial file
        if any(getattr(j["download"], "part_path", "") == download.part_path for j in _running.values()):
            raise ValueError("This file is already downloading from another link.")
        me["download"] = download
        meta["part"] = download.part_path
        _remember(link, "downloading", **meta)
        result = await download.run()
        check = "Telegram hash OK" if result["server_verified"] else "size OK"
        meta["part"] = ""
        more = f"The bot sent {info.more} more file(s); only the first one was downloaded" if info.more else ""
        _remember(link, check, path=result["path"], sha256=result["sha256"], note=more, **meta)
        _finished.append(result["path"])
    except asyncio.CancelledError:
        received()
        _remember(link, "paused", **meta)
    except Exception as e:
        received()
        _remember(link, "failed", note=str(e) or type(e).__name__, **meta)


def _busy():
    return bool(_running or _queue)


def qualities(link):
    """JSON with the title, thumbnails and qualities of a video link. Blocks while the site is asked."""
    return json.dumps(web.qualities(web.find_url(link)))


def expand(link):
    """JSON list of the links behind a playlist or a post with several videos."""
    return json.dumps(web.expand(web.find_url(link, unmix=False)))


def expand_details(link):
    """The same, with each video's title and length for the selection page."""
    return json.dumps(web.expand(web.find_url(link, unmix=False), details=True))


def _going():
    """Running links that have not been told to stop, oldest first."""
    return [link for link, me in _running.items() if not me["stopping"]]


def _stop(link):
    """Tell one running download to stop. Asking twice must not interrupt its clean-up."""
    me = _running[link]
    if not me["stopping"]:
        me["stopping"] = True
        me["task"].cancel()


def _pump():
    """Start whatever is waiting and can start now."""
    for link in list(_queue):
        if link in _running or len(_going()) >= _limit:
            continue
        connections, verify, sha, quality, split = _queue.pop(link)
        old = next((h for h in _read("history.json", []) if h["link"] == link), {})
        me = {"download": None, "stopping": False, "base": old.get("spent", 0), "since": time.monotonic()}
        url = web.find_url(link)
        if url:
            job = _web_job(me, link, url, quality, connections, split)
        elif tgrange.end(link) is not None:
            job = _range_job(me, link, connections, verify)
        else:
            job = _job(me, link, connections, verify, sha)
        _running[link] = me
        me["task"] = asyncio.ensure_future(job)
        me["task"].add_done_callback(lambda _, link=link: (_running.pop(link, None), _pump()))


def set_limit(limit):
    """How many downloads run at once."""
    async def go():
        global _limit
        _limit = max(1, min(int(limit), 4))
        _pump()
    _run(go())


def start(link, connections, verify, sha, quality=0, split=1, limit=3):
    link = link.strip()
    set_limit(limit)

    async def go():
        if link in _queue or link in _going():
            return
        _queue[link] = (connections, verify, sha, quality, split)
        old = next((h for h in _read("history.json", []) if h["link"] == link), {})
        again = old.get("status") not in ("paused", "failed", "downloading", "queued")
        _remember(link, "queued", quality=quality, **({"spent": 0} if again else {}))
        _pump()
    _run(go())


def pause(link=None):
    """Pause one download, or with no link all of them."""
    async def go():
        tasks = []
        for one in [link] if link else [*_queue, *_running]:
            if _queue.pop(one, None) is not None:
                _remember(one, "paused")
            if one in _running:
                _stop(one)
                tasks.append(_running[one]["task"])
        if tasks:
            await asyncio.wait(tasks)
    _run(go())


def cancel(link):
    """Stop this download if it is running or waiting, then remove it and its unfinished file."""
    pause(link)
    delete(link)


def status():
    async def go():
        jobs = {link: {**(me["download"].progress() if me["download"] else {"phase": "connecting"}),
                       "spent": _spent(me)}
                for link, me in _running.items() if not me["stopping"]}
        return json.dumps({"busy": _busy(), "jobs": jobs, "queued": list(_queue)})
    return _run(go())


def finished():
    """Paths of the files completed since the last call."""
    async def go():
        paths = list(_finished)
        _finished.clear()
        return json.dumps(paths)
    return _run(go())


def history():
    return json.dumps(_read("history.json", []))
