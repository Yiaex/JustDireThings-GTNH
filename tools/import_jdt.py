"""Refresh the bundled MIT assets and data from an unmodified JDT checkout.

Usage: python tools/import_jdt.py <path to source checkout>
This is a release-maintenance tool. Ordinary builds use the checked-in resources.
"""
from collections import Counter
import json
import re
from pathlib import Path
import sys

from import_guide import build_book
from jdt_media import install, REV, git

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "src/main/resources"
ASSETS = RES / "assets/justdirethings"


def read(path):
    return json.loads(path.read_text("utf-8-sig"))


def import_registry(upstream):
    path = "src/main/java/com/direwolf20/justdirethings/setup/JDTRegistration.java"
    source = git(upstream, "show", REV + ":" + path).decode("utf-8")
    source = re.sub(r"//[^\n]*|/\*.*?\*/", "", source, flags=re.S)
    registrations = re.findall(r'\b([A-Z_]+)\.register\w*\(\s*"([^"]+)"', source)
    blocks = {n for group, n in registrations if group in {"BLOCKS", "SIDEDBLOCKS", "FLUID_BLOCKS"}}
    items = {n for group, n in registrations if group in {"ITEMS", "BOWS", "ARMORS", "TOOLS", "UPGRADES", "BUCKET_ITEMS"}}
    if (len(blocks), len(items), len(blocks | items)) != (68, 186, 199):
        raise ValueError("Unexpected upstream registry")

    def field(key, ids):
        body = ",\n".join(f'        "{n}"' for n in sorted(ids))
        return f"    static final String[] {key} = {{\n{body}\n    }};\n"

    code = ("package dev.jdtprobe;\n\n"
            "// Generated from JDTRegistration.java (" + REV + ").\n"
            "final class RegistryFromJdt {\n" + field("BLOCKS", blocks) + field("ITEMS", items) + "}\n")
    output = ROOT / "src/qa/java/dev/jdtprobe/RegistryFromJdt.java"
    output.parent.mkdir(parents=True, exist_ok=True)
    output.write_text(code, "utf-8", newline="\n")


def import_files(upstream):
    install(upstream, RES)
    import_registry(upstream)
    main = upstream / "src/main/resources/assets/justdirethings"
    gen = upstream / "src/generated/resources"
    for locale, path in [("zh_CN", main), ("en_US", gen / "assets/justdirethings")]:
        strings = read(path / "lang" / (locale.lower() + ".json"))
        lines = []
        for key, text in strings.items():
            if key.startswith(("justdirethings.ability.", "justdirethings.fillmode")) or key.endswith(".detailtext"):
                lines.append(key + "=" + text.replace("\n", " "))
            for modern, legacy in [("block", "tile"), ("item", "item"), ("fluid", "fluid")]:
                if key.startswith(modern + ".justdirethings."):
                    label = text.replace("\n", " ")
                    lines.append(legacy + key[len(modern):] + ".name=" + label)
        lang = ASSETS / "lang" / (locale + ".lang")
        lang.parent.mkdir(parents=True, exist_ok=True)
        if lang.exists():
            custom = lang.read_text("utf-8").split("# GTNH\n", 1)[-1]
        else:
            custom = ""
        lang.write_text("\n".join(sorted(lines)) + "\n# GTNH\n" + custom, "utf-8", newline="\n")

    # One row per source file. A key with two repeated ingredients must survive
    # conversion intact (notably the duplicate upgrade-template recipes).
    rows, counts = [], Counter()
    for f in sorted((gen / "data").glob("*/recipe/**/*.json")):
        obj = read(f)
        kind = obj["type"].split(":")[-1]
        counts[kind] += 1
        obj["type"] = kind
        obj["name"] = f.stem
        obj.pop("group", None)
        obj.pop("category", None)
        rows.append(json.dumps(obj, ensure_ascii=False, separators=(",", ":")))
    assert counts == {"ability": 151, "smithing_transform": 31, "crafting_shaped": 142,
                      "crafting_shapeless": 39, "paxel": 2, "fluiddrop": 6,
                      "goospread": 15, "smelting": 3, "blasting": 3}, counts
    (ASSETS / "recipes.json").write_text("[\n" + ",\n".join(rows) + "\n]\n", "utf-8", newline="\n")
    build_book(main, ASSETS)
    print("Bundled", len(rows), "generated recipes at", REV)


if __name__ == "__main__":
    import_files(Path(sys.argv[1]).resolve())
