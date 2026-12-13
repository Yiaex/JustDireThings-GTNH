"""Check a reobfuscated Forge build and package the mod and a clean, rebuildable source zip."""
import argparse
from collections import Counter
from hashlib import sha256
import json
from pathlib import Path
import re
from shutil import copyfile
import zipfile

from jdt_media import ROOT, verify

VERSION = re.search(r"^modVersion=(.+)$", (ROOT / "gradle.properties").read_text("utf-8"), re.M).group(1).strip()
BASE = "justdirethings-gtnh-" + VERSION
JAR = ROOT / "build/libs" / (BASE + ".jar")
RES = ROOT / "src/main/resources"
DIST = ROOT / "dist"


def digest(path):
    return sha256(path.read_bytes()).hexdigest()


def check_guide(jar, files, language):
    prefix = "assets/justdirethings/guidenh/_" + language.lower() + "/"
    book = {name[len(prefix):]: jar.read(name).decode("utf-8")
            for name in files if name.startswith(prefix) and name.endswith(".md")}
    if len(book) != 167 or "index.md" not in book:
        raise ValueError(f"Incomplete {language} handbook")
    links = {}
    for page, text in book.items():
        links[page] = set(re.findall(r"\]\(([^)#]+\.md)(?:#[^)]*)?\)", text))
        parent = re.search(r"(?m)^  parent: (.+)$", text)
        if parent and parent[1] not in book:
            raise ValueError(f"Missing parent of {page}: {parent[1]}")
        if links[page] - book.keys():
            raise ValueError(f"Broken links in {page}: {links[page] - book.keys()}")
    visited, pending = set(), {"index.md"}
    while pending:
        page = pending.pop()
        visited.add(page)
        pending.update(links[page] - visited)
    if visited != book.keys():
        raise ValueError(f"Unreachable {language} pages: {book.keys() - visited}")
    print(f"Verified {len(visited)} reachable GuideNH pages in {language}.")
    return book.keys()


def check_jar(upstream=None):
    with zipfile.ZipFile(JAR) as jar:
        files = [e for e in jar.namelist() if not e.endswith("/")]
        if len(files) != len(set(files)) or jar.testzip():
            raise ValueError("Invalid JAR")
        meta, = json.loads(jar.read("mcmod.info").decode("utf-8"))
        if (meta["modid"], meta["version"], meta["mcversion"]) != ("justdirethings", VERSION, "1.7.10"):
            raise ValueError("Unexpected Forge metadata")
        expected = {"META-INF/MANIFEST.MF", "META-INF/LICENSE-JDT.txt", "pack.mcmeta", "mcmod.info"}
        configs = ("mixins.justdirethings.gt.json", "mixins.justdirethings.equipment.json")
        expected.update(configs)
        for notice in ("LICENSE", "LICENSE-GTNH-template.txt", "NOTICE.md"):
            entry = "META-INF/" + notice
            if jar.read(entry) != (ROOT / notice).read_bytes():
                raise ValueError("Outdated JAR license: " + entry)
            expected.add(entry)
        if meta["license"] != "GPL-3.0-only" or "GNU GENERAL PUBLIC LICENSE" not in (ROOT / "LICENSE").read_text("utf-8"):
            raise ValueError("Expected the complete GPL version 3 license")
        for config in configs:
            if jar.read(config) != (RES / config).read_bytes():
                raise ValueError("Missing or obsolete mixin config: " + config)
        manifest = jar.read("META-INF/MANIFEST.MF").decode("utf-8").splitlines()
        if ("FMLCorePlugin: dev.jdtgtnh.asm.EquipmentHooks" not in manifest
                or "FMLCorePluginContainsFMLMod: true" not in manifest):
            raise ValueError("Forge cannot find equipment hooks")
        for hook in ("asm/EquipmentHooks", "early/LegacyTargetMixin", "early/DirectTargetMixin",
                     "early/MovementMixin", "integration/CropsNH", "integration/IguanaTools", "goo/SoilBlock$Plot"):
            if f"dev/jdtgtnh/{hook}.class" not in files:
                raise ValueError("Missing integration class: " + hook)
        if "dev/jdtgtnh/GregTechMixins.class" not in files or "dev/jdtgtnh/mixin/BasicMachineMixin.class" not in files:
            raise ValueError("Missing GregTech time wand hooks")
        seen = set()
        classes = 0
        for name in files:
            if name.endswith(".class"):
                data = jar.read(name)
                if not name.startswith("dev/jdtgtnh/") or data[:8] != bytes.fromhex("CAFEBABE00000034"):
                    raise ValueError(f"Unexpected class or Java version: {name}")
                if b"dev/jdtprobe" in data or b"jdt.qa" in data:
                    raise ValueError(f"QA reference in product: {name}")
                classes += 1
            elif name not in expected and not name.startswith("assets/justdirethings/"):
                raise ValueError(f"Unrelated file: {name}")
            elif name.endswith(".json"):
                json.loads(jar.read(name).decode("utf-8-sig"))
            if name.startswith("assets/") or name == "META-INF/LICENSE-JDT.txt":
                if jar.read(name) != (RES / name).read_bytes():
                    raise ValueError(f"Stale resource: {name}")
                seen.add(name)
        if not expected.issubset(files) or b"func_145845_h" not in jar.read("dev/jdtgtnh/goo/GooTile.class"):
            raise ValueError("Missing required files or running a development build")
        for name in ("JustDireThings", "client/NEIJustDireThingsConfig"):
            if VERSION.encode() not in jar.read(f"dev/jdtgtnh/{name}.class"):
                raise ValueError(f"{name} version differs from modVersion")
        for asset in (RES / "assets").rglob("*"):
            if asset.is_file() and asset.relative_to(RES).as_posix() not in seen:
                raise ValueError(f"Missing resource: {asset}")
        media = verify(jar.read, upstream)
        for name in files:
            if name.startswith("assets/") and name.endswith((".png", ".ogg", ".vsh", ".fsh", ".mcmeta")) and name not in media:
                raise ValueError(f"Untracked media file: {name}")
        if check_guide(jar, files, "en_US") != check_guide(jar, files, "zh_CN"):
            raise ValueError("English and Chinese GuideNH page sets differ")
        for language in ("en_US", "zh_CN"):
            translations = jar.read(f"assets/justdirethings/lang/{language}.lang").decode("utf-8").splitlines()
            feed = [line.split("=", 1)[1] for line in translations
                    if re.match(r"item\.justdirethings\.goo_feed\.[1-4]\.name=", line)]
            if len(set(feed)) != 4 or any(re.search(r"\b(?:LV|MV|HV|EV)\b", name) for name in feed):
                raise ValueError(f"Invalid {language} feed names")
            keys = Counter(row.split("=", 1)[0] for row in translations if "=" in row and not row.startswith("#"))
            repeats = [key for key, count in keys.items() if count > 1]
            if repeats:
                raise ValueError(f"Repeated {language} language keys: {repeats}")
        rows = json.loads(jar.read("assets/justdirethings/recipes.json"))
        if len(rows) != 392 or Counter(r["type"] for r in rows)["ability"] != 151:
            raise ValueError("Unexpected upstream recipe set")
        print(f"Verified {classes} Java 8 classes, {len(media)} upstream entries and {len(rows)} generated recipe records.")
        print(f"{digest(JAR)}  {JAR.name}")


def source_files():
    files = set()
    for name in (".editorconfig", ".gitattributes", ".gitignore", "gradlew", "gradlew.bat", "gradle.properties",
                 "build.gradle.kts", "settings.gradle.kts", "LICENSE-JDT.txt", "LICENSE-GTNH-template.txt",
                 "LICENSE", "NOTICE.md", "JDT-GTNH-平衡方案.md", "README.md"):
        files.add(ROOT / name)
    for folder, extensions in {
        "gradle": (".properties", ".jar"),
        "src/main": (".java", ".lang", ".json", ".txt", ".png", ".mcmeta", ".md", ".fsh", ".vsh", ".ogg", ".info"),
        "src/test": (".java",),
        "src/qa": (".java",),
        "tools": (".py", ".sha256"),
        "docs": (".md", ".png", ".txt", ".tsv", ".xlsx"),
    }.items():
        for p in (ROOT / folder).rglob("*"):
            if p.is_file() and p.suffix in extensions:
                files.add(p)
    for path in sorted(files, key=lambda p: p.as_posix()):
        rel = path.relative_to(ROOT).as_posix()
        if path.is_symlink() or not path.resolve().is_relative_to(ROOT) or not path.is_file():
            raise ValueError(f"Invalid, missing or linked file: {rel}")
        if rel.endswith(".jar") and rel != "gradle/wrapper/gradle-wrapper.jar":
            raise ValueError(f"Embedded dependency: {rel}")
        yield path, rel


def release():
    DIST.mkdir(exist_ok=True)
    target = DIST / JAR.name
    src = DIST / (BASE + "-source.zip")
    with zipfile.ZipFile(src, "w") as z:
        for path, rel in source_files():
            entry = zipfile.ZipInfo(BASE + "/" + rel, (1980, 1, 1, 0, 0, 0))
            entry.create_system = 3
            entry.external_attr = (0o100755 if rel == "gradlew" else 0o100644) << 16
            z.writestr(entry, path.read_bytes(), compress_type=zipfile.ZIP_DEFLATED, compresslevel=9)
    with zipfile.ZipFile(src) as z:
        if z.testzip():
            raise ValueError("Unreadable ZIP")
        for path, rel in source_files():
            if z.read(BASE + "/" + rel) != path.read_bytes():
                raise ValueError(f"Source mismatch: {rel}")
        print(f"{len(z.namelist())} source files")
    copyfile(JAR, target)
    checks = "".join(f"{digest(path)}  {path.name}\n" for path in (target, src))
    (DIST / "SHA256SUMS.txt").write_text(checks, "ascii", newline="\n")
    print(checks, end="")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--upstream", type=Path, help="Compare with original Git blobs at the pinned JDT revision")
    parser.add_argument("--tested", type=Path, help="Require byte identity with the JAR in a test instance")
    parser.add_argument("--check", action="store_true", help="Verify without writing release files")
    args = parser.parse_args()
    check_jar(args.upstream)
    if args.tested and digest(args.tested) != digest(JAR):
        raise ValueError("Different from the copy tested in game")
    if not args.check:
        release()
