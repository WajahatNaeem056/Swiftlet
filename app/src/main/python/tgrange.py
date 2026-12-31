"""Download everything between two messages of a chat: every file, photo and video, plus the text."""
import asyncio, os, time
from urllib.parse import parse_qs, urlparse

from telethon import types

import swiftlet

MOST = 5000     # messages in one range


def end(link):
    """The last message number of a range link (…/8?to=1008), or None for an ordinary link."""
    to = parse_qs(urlparse(link).query).get("to", [""])[0]
    return int(to) if to.isdigit() else None


def _media(msg):
    """(file id, data centre, size, file name, location maker) of the file in a message, or None."""
    doc = msg.document
    if doc:
        name = msg.file.name or f"{doc.id}{msg.file.ext or ''}"
        return doc.id, doc.dc_id, doc.size, name, lambda m: types.InputDocumentFileLocation(
            m.document.id, m.document.access_hash, m.document.file_reference, thumb_size="")
    photo = msg.photo
    if not photo:
        return None
    sizes = [(max(s.sizes) if isinstance(s, types.PhotoSizeProgressive) else s.size, s.type)
             for s in photo.sizes if isinstance(s, (types.PhotoSize, types.PhotoSizeProgressive))]
    if not sizes:
        return None
    size, kind = max(sizes)
    return photo.id, photo.dc_id, size, f"{photo.id}.jpg", lambda m: types.InputPhotoFileLocation(
        m.photo.id, m.photo.access_hash, m.photo.file_reference, thumb_size=kind)


class Range:
    """Behaves like swiftlet.Download for the app: progress(), received, run()."""
    part_path = ""      # each file has its own partial file

    def __init__(self, client, link, out_dir, open_sender, connections=4, verify=True):
        self.client, self.open_sender = client, open_sender
        self.connections, self.verify = connections, verify
        chat, first, comment = swiftlet.parse_link(link)
        last = end(link)
        if first is None or comment or last is None:
            raise ValueError("A range needs two message links of the same chat.")
        self.chat, self.first, self.last = chat, min(first, last), max(first, last)
        if self.last - self.first >= MOST:
            raise ValueError(f"A range can have at most {MOST} messages.")
        self.out, self.name, self.folder = out_dir, f"{chat} {self.first} – {self.last}", ""
        self.size = self.before = self.files = self.ready = 0
        self.current, self.phase, self.note = None, "reading", ""

    @property
    def received(self):
        return self.before + (self.current.received if self.current else 0)

    def progress(self):
        inner = self.current.progress() if self.current else {}
        return {"phase": "downloading" if inner else self.phase, "name": self.name, "size": self.size,
                "received": self.received, "speed": inner.get("speed", 0), "note": inner.get("note", self.note),
                "count": f"{self.ready} of {self.files} files" if self.files else ""}

    async def _entity(self):
        if isinstance(self.chat, str):
            return await self.client.get_entity(self.chat)
        peer = types.PeerChannel(self.chat) if isinstance(self.chat, int) else self.chat
        try:
            return await self.client.get_entity(peer)
        except ValueError:
            await self.client.get_dialogs()      # fills the access-hash cache
            return await self.client.get_entity(peer)

    async def scan(self):
        """Read the whole range first, so that the total size is known."""
        entity = await self._entity()
        if getattr(entity, "noforwards", False):
            raise ValueError("Saving content is restricted in this chat, so it will not be downloaded.")
        title = getattr(entity, "username", None) or getattr(entity, "title", None) or str(self.chat)
        self.name = f"{title} {self.first} – {self.last}"
        found, texts, restricted = [], [], 0
        for low in range(self.first, self.last + 1, 100):
            ids = list(range(low, min(low + 100, self.last + 1)))
            for msg in await self.client.get_messages(entity, ids=ids):
                if msg is None:
                    continue
                if msg.noforwards:
                    restricted += 1
                    continue
                if msg.message:
                    texts.append(f"[{msg.id}] {msg.date:%Y-%m-%d %H:%M}\n{msg.message}\n")
                media = _media(msg)
                if media:
                    found.append((msg.id, *media))
        if not found and not texts:
            raise ValueError("Nothing to download in this range.")
        self.files = len(found)
        self.size = sum(item[3] for item in found)
        self.skipped = restricted
        self.folder = os.path.join(self.out, swiftlet.safe_name(self.name))
        return entity, found, texts

    async def run(self, ready=lambda: None):
        entity, found, texts = await self.scan()
        os.makedirs(self.folder, exist_ok=True)
        ready()         # name, size and folder are known now
        if texts:
            with open(os.path.join(self.folder, "messages.txt"), "w", encoding="utf-8") as f:
                f.write("\n".join(texts))
        saved, failed, error = [], 0, ""
        for msg_id, file_id, dc_id, size, name, locate in found:
            # the message number keeps equal names apart and lets a resume skip finished files
            name = swiftlet.safe_name(f"{msg_id}_{name}")
            path = os.path.join(self.folder, name)
            if not (os.path.isfile(path) and os.path.getsize(path) == size):
                try:
                    async def refresh(msg_id=msg_id, file_id=file_id, locate=locate):
                        msg = await self.client.get_messages(entity, ids=msg_id)
                        media = msg and _media(msg)
                        if not media or media[0] != file_id:
                            raise ValueError("The file in this message has changed.")
                        return locate(msg)
                    msg = await self.client.get_messages(entity, ids=msg_id)     # fresh file reference
                    info = swiftlet.FileInfo(locate(msg), dc_id, size, name, file_id, refresh)
                    self.current = swiftlet.Download(info, self.folder, self.open_sender,
                                                     self.connections, self.verify)
                    path = (await self.current.run())["path"]
                    saved.append(path)
                except asyncio.CancelledError:
                    raise               # keeps self.current, so the received bytes stay counted
                except Exception as e:
                    failed, error = failed + 1, str(e) or type(e).__name__
                    self.current = None
                    continue
            self.current = None
            self.before += size
            self.ready += 1
        if texts:
            saved.append(os.path.join(self.folder, "messages.txt"))
        if failed:
            raise IOError(f"{failed} of {self.files} files failed. Resume to try them again. Last: {error}")
        return {"path": self.folder, "files": saved,
                "note": f"{self.skipped} restricted message(s) skipped" if self.skipped else ""}
