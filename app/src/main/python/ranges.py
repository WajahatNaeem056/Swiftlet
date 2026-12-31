"""Downloads one file as 1 MB pieces, four at a time. YouTube slows a single long request down."""
import json, os, threading
from http.client import HTTPConnection, HTTPException, HTTPSConnection
from urllib.parse import urljoin, urlsplit

PIECE = 1 << 20
WORKERS = 4


class Refused(OSError):
    """The server no longer accepts this address."""


def _request(box, url, headers, first, last):
    """(total size, bytes first..last). box keeps one connection open between pieces."""
    for _ in range(5):                                  # redirects
        parts = urlsplit(url)
        key = parts.scheme, parts.netloc
        if box.get("key") != key:
            _close(box)
            kind = HTTPSConnection if parts.scheme == "https" else HTTPConnection
            box.update(key=key, connection=kind(parts.netloc, timeout=20))
        connection = box["connection"]
        connection.request("GET", parts.path + ("?" + parts.query if parts.query else ""),
                           headers={**headers, "Range": f"bytes={first}-{last}"})
        response = connection.getresponse()
        data = response.read()
        if response.status in (301, 302, 303, 307, 308):
            url = urljoin(url, response.getheader("Location"))
            continue
        if response.status in (403, 404, 410):
            raise Refused(f"HTTP {response.status}")
        if response.status != 206:
            raise OSError(f"HTTP {response.status}")
        total = int(response.getheader("Content-Range").rsplit("/", 1)[1])
        if len(data) != min(last, total - 1) - first + 1:
            raise OSError("The connection closed early")
        return total, data
    raise OSError("Too many redirects")


def _close(box):
    if "connection" in box:
        box.pop("connection").close()
    box.pop("key", None)


def _piece(box, url, headers, number, stop):
    for attempt in range(4):
        try:
            return _request(box, url, headers, number * PIECE, (number + 1) * PIECE - 1)
        except Refused:
            raise
        except (OSError, HTTPException):
            _close(box)
            if attempt == 3 or stop.wait(attempt + 1):
                raise


def fetch(url, headers, path, stop, progress):
    """Save url as path, resuming an earlier try. progress(received, size) is called often.
    False when stopped."""
    part, state = path + ".part", path + ".part.json"
    box = {}
    try:
        size, first = _piece(box, url, headers, 0, stop)
    finally:
        _close(box)
    done = {0}
    try:
        with open(state) as f:
            old = json.load(f)
        if old["size"] == size and old["piece"] == PIECE and os.path.exists(part):
            done |= set(old["done"])
    except (OSError, ValueError, KeyError):
        pass
    count = (size + PIECE - 1) // PIECE
    waiting = [n for n in range(count - 1, 0, -1) if n not in done]
    lock = threading.Lock()
    failed = []
    halt = threading.Event()

    def received():
        return sum(min(PIECE, size - n * PIECE) for n in done)

    def save():
        with open(state + ".tmp", "w") as f:
            json.dump({"size": size, "piece": PIECE, "done": sorted(done)}, f)
        os.replace(state + ".tmp", state)

    out = os.open(part, os.O_WRONLY | os.O_CREAT, 0o644)
    try:
        os.ftruncate(out, size)
        os.pwrite(out, first, 0)
        save()
        progress(received(), size)

        def work():
            box = {}
            try:
                while not (stop.is_set() or halt.is_set()):
                    with lock:
                        if not waiting:
                            return
                        number = waiting.pop()
                    data = _piece(box, url, headers, number, stop)[1]
                    os.pwrite(out, data, number * PIECE)
                    with lock:
                        done.add(number)
                        save()
                        progress(received(), size)
            except Exception as e:
                failed.append(e)
                halt.set()
            finally:
                _close(box)

        workers = [threading.Thread(target=work, daemon=True) for _ in range(WORKERS)]
        for worker in workers:
            worker.start()
        for worker in workers:
            worker.join()
    finally:
        os.close(out)
    if stop.is_set():
        return False
    if failed:
        raise failed[0]
    os.replace(part, path)
    os.remove(state)
    return True
