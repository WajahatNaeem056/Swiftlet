"""Public Threads posts: the media addresses are read from the post's own page. No login."""
import html, json, re
from urllib.request import Request, urlopen
from urllib.parse import urlparse

HEADERS = {
    "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
                  "(KHTML, like Gecko) Chrome/135.0.0.0 Safari/537.36",
    "Accept": "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8",
    "Accept-Language": "en-US,en;q=0.9",
    "Sec-Fetch-Dest": "document", "Sec-Fetch-Mode": "navigate", "Sec-Fetch-Site": "none",
}
POST = re.compile(r"/(?:post|t)/([\w-]+)")
SCRIPT = re.compile(r'<script[^>]*type="application/json"[^>]*>(.*?)</script>', re.S)


def matches(url):
    host = urlparse(url).hostname or ""
    return any(host == s or host.endswith("." + s) for s in ("threads.com", "threads.net"))


def _code(address, page):
    """The post's id. A share link may only name it inside the page."""
    found = POST.search(urlparse(address).path)
    if found:
        return found[1]
    for tag in re.findall(r"<(?:meta|link)\s[^>]*>", page):
        if "og:url" in tag or "canonical" in tag:
            found = POST.search(html.unescape(tag))
            if found:
                return found[1]
    return None


def _walk(node):
    if isinstance(node, dict):
        yield node
        node = node.values()
    elif not isinstance(node, list):
        return
    for child in node:
        yield from _walk(child)


def _media(item):
    """(kind, address, cover) of one photo or video, or None."""
    images = (item.get("image_versions2") or {}).get("candidates") or []
    best = max(images, key=lambda i: (i.get("width") or 0) * (i.get("height") or 0), default={})
    cover = best.get("url", "")
    videos = item.get("video_versions") or []
    if videos:
        return "video", videos[0]["url"], cover
    return ("photo", cover, cover) if cover else None


def parse(address, page):
    code = _code(address, page)
    if not code:
        raise ValueError("This Threads link did not lead to a post.")
    for block in SCRIPT.findall(page):
        if code not in block:
            continue
        try:
            data = json.loads(block)
        except ValueError:
            continue
        for post in _walk(data):
            if post.get("code") != code:
                continue
            # a carousel: its first item, as this app saves one file per link
            found = next(filter(None, map(_media, post.get("carousel_media") or [post])), None)
            if found:
                caption = (post.get("caption") or {}).get("text") or ""
                user = (post.get("user") or {}).get("username") or "Threads"
                kind, media, cover = found
                return {"id": code, "title": " ".join(caption.split()) or user,
                        "kind": kind, "url": media, "cover": cover}
    raise ValueError("No photo or video was found. The post may be private or text only.")


def post(url):
    with urlopen(Request(url, headers=HEADERS), timeout=30) as r:
        address, page = r.geturl(), r.read().decode("utf-8", "replace")
    return parse(address, page)
