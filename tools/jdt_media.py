"""Read the original JDT art, models and sounds without Windows checkout filters."""
from collections import Counter
from hashlib import sha256
from io import BytesIO
from pathlib import Path, PurePosixPath
import subprocess

REV = "596d7800b2f05662cbb7b8d199555ea1d79c03e5"
SOURCE = "src/main/resources/assets/justdirethings/"
OUTPUT = "assets/justdirethings/"
ROOT = Path(__file__).resolve().parents[1]
LOCK = ROOT / "tools/jdt-media.sha256"


def git(upstream, *args, data=None):
    return subprocess.check_output(["git", "-C", str(upstream), *args], input=data)


def upstream_files(upstream):
    if git(upstream, "rev-parse", "HEAD").decode().strip() != REV:
        raise ValueError("Wrong JDT revision. Review changes before updating the catalog.")
    files = git(upstream, "ls-tree", "-rz", "--name-only", REV, "--", SOURCE).decode().split("\0")
    media = [f for f in files if f and (PurePosixPath(f).suffix in {".png", ".mcmeta", ".ogg", ".vsh", ".fsh"}
                                        or f.startswith(SOURCE + "models/") and f.endswith(".json"))]
    # Git stores text as LF while a checkout can silently convert to CRLF. Read actual blobs.
    names = ["LICENSE.txt", *media]
    request = "".join(f"{REV}:{f}\n" for f in names).encode()
    contents = BytesIO(git(upstream, "cat-file", "--batch", data=request))
    for name in names:
        oid, kind, size = contents.readline().split()
        if kind != b"blob":
            raise ValueError(f"Missing Git blob {name}")
        raw = contents.read(int(size))
        if len(raw) != int(size) or contents.read(1) != b"\n":
            raise IOError(f"Incomplete Git blob {name}")
        if name == "LICENSE.txt":
            yield "META-INF/LICENSE-JDT.txt", raw
            continue
        rel = name.removeprefix(SOURCE)
        for modern, legacy in (("textures/block/", "textures/blocks/"), ("textures/item/", "textures/items/"),
                               ("textures/entity/equipment/", "textures/equipment/")):
            if rel.startswith(modern):
                rel = legacy + rel.removeprefix(modern)
                break
        yield OUTPUT + rel, raw
        # 1.7.10 has two separate atlases. The four tiered feeds reuse the animated live goo.
        if rel in {f"textures/blocks/gooblock_tier{t}.png{extra}" for t in range(1, 5)
                   for extra in ("", ".mcmeta")}:
            yield OUTPUT + rel.replace("textures/blocks/", "textures/items/"), raw


def as_lock(media):
    return "".join(f"{sha256(raw).hexdigest()}  {name}\n" for name, raw in sorted(media.items()))


def install(upstream, res):
    media = dict(upstream_files(upstream))
    for name, raw in media.items():
        path = res / name
        path.parent.mkdir(parents=True, exist_ok=True)
        if not path.is_file() or path.read_bytes() != raw:
            path.write_bytes(raw)
    (ROOT / "LICENSE-JDT.txt").write_bytes(media["META-INF/LICENSE-JDT.txt"])
    LOCK.write_text(as_lock(media), "utf-8", newline="\n")
    print("Original JDT files:", dict(Counter(PurePosixPath(f).suffix for f in media)))


def verify(read, upstream=None):
    text = LOCK.read_text(encoding="utf-8")
    if upstream and as_lock(dict(upstream_files(upstream))) != text:
        raise ValueError("Bundled manifest does not match pinned Git blobs")
    names = set()
    for entry in text.splitlines():
        digest, name = entry.split("  ", 1)
        if name in names or sha256(read(name)).hexdigest() != digest:
            raise ValueError(f"Changed or duplicate upstream file: {name}")
        names.add(name)
    expected = {".png": 472, ".mcmeta": 50, ".ogg": 2, ".json": 12, ".vsh": 1, ".fsh": 1, ".txt": 1}
    if Counter(PurePosixPath(n).suffix for n in names) != expected:
        raise ValueError("Incomplete JDT media set")
    return names
