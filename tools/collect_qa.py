"""Extract only the mod-specific evidence from completed, isolated test sessions."""
from argparse import ArgumentParser
from pathlib import Path
from shutil import copyfile
import re

from release import ROOT, JAR, digest

DOCS = ROOT / "docs"
IMAGES = {
    "voltage": (16, 12), "scene": (3, 24), "clicker": (1, 24), "equipment": (2, 24), "goo": (4, 8), "reactions": (5, 8),
    "mining": (6, 8), "feed": (7, 8), "fuel": (8, 12), "potion": (9, 12), "generator": (10, 12),
    "feeding-guide": (17, 35), "time-wand": (18, 35), "automation": (19, 35), "crystals": (20, 35),
    "equipment-guide": (21, 35), "upgrades": (22, 35), "wand-top": (23, 12),
    "machine-guide": (24, 35), "redstone": (25, 35), "filters": (26, 35), "help": (27, 35),
    "time-fluid": (28, 35), "feed-tooltip": (7, 35),
    "soil-guide": (29, 35), "collector-guide": (30, 35), "mind-fog": (31, 35),
    "noai-guide": (32, 35), "stupefy": (33, 35),
    "farm": (40, 35), "collector": (41, 35), "helmet": (42, 35),
    "bow": (11, 12), "guide": (12, 35), "ev-guide": (13, 35), "ev": (14, 12), "waila": (15, 12),
}


def report(game, name):
    if not re.fullmatch(r"JDT_[a-zA-Z0-9_]+", name):
        raise ValueError("Expected a JDT test name")
    lines = (game / (name + ".txt")).read_text("utf-8").splitlines()
    count = sum(s.startswith("PASS ") for s in lines)
    expected = f"FINISHED passed={count} failed=0"
    if (count == 0 or expected not in lines or lines[-1] != "Exit" or any(s.startswith("FAIL ") for s in lines)
            or not any(s.startswith("Registry ") and "unresolved []" in s for s in lines)):
        raise ValueError(f"Not a clean, complete test: {name}")
    evidence = []
    for line in lines:
        if line.startswith(("Registry ", "PASS ", "Sound sources ", "POWER ", "NEI ", "BENCH ", "Client DIM ", "FINISHED ")):
            line = re.sub(r"@[\da-f]{6,}\b", "", line)
            line = re.sub(r"§[a-z\d]", "", line)
            if re.search(r"[a-zA-Z]:[\\/]|https?://|[\da-f]{8}-[\da-f]{4}-", line):
                raise ValueError("Unexpected personal or machine-specific data in test output")
            evidence.append(line.rstrip())
    print(name, expected)
    return "\n".join(evidence)


def collect(game, name, reload_name, product, english=None, upgrade=None, extra_equipment=None, farm_from="first"):
    if not (game / "jdt-qa-sandbox").is_file() or digest(product) != digest(JAR):
        raise ValueError("Expected an isolated test directory and an identical release jar")
    logs = [report(game, n) for n in (name, reload_name)]
    translated = ""
    if english:
        translated = report(game, english)
        if "PASS NEI feed tooltip Primogel Feed" not in translated or "PASS GuideNH compiled 167" not in translated:
            raise ValueError("Expected an en_US GuideNH and NEI test")
    migrated = report(game, upgrade) if upgrade else ""
    extended = report(game, extra_equipment) if extra_equipment else ""
    if extended and "PASS Lingering cloud affects a different mob after 20 live ticks" not in extended:
        raise ValueError("Expected a complete extra equipment run")
    farm = {"first": name, "english": english, "equipment": extra_equipment}[farm_from]
    if not farm:
        raise ValueError("The farm screenshot must come from a verified full or equipment run")
    captures = {}
    for label, (phase, frame) in IMAGES.items():
        shot_name = farm if label == "farm" else name
        screenshot = game / "screenshots" / f"{shot_name}-{phase}-{frame}.png"
        # Some client windows close after server acknowledgement, before the later frame.
        if not screenshot.is_file() and (phase in (1, 2, 3) or frame == 35 and phase != 7):
            early = 8 if phase <= 3 else 12
            screenshot = game / "screenshots" / f"{shot_name}-{phase}-{early}.png"
        if not screenshot.is_file():
            raise FileNotFoundError(screenshot)
        captures[label] = screenshot
    (DOCS / "images").mkdir(exist_ok=True, parents=True)
    for label, path in captures.items():
        copyfile(path, DOCS / "images" / (label + ".png"))
    text = f"{digest(JAR)}  {JAR.name}\n\n[New world]\n{logs[0]}\n\n[Second process]\n{logs[1]}\n"
    if translated:
        lines = [row for row in translated.splitlines() if row.startswith(
            ("PASS Feed ", "PASS NEI feed tooltip", "PASS Guide", "PASS Modern sound", "PASS NOAI retained on",
             "Sound sources ", "FINISHED "))]
        text += "\n[English client, interface extracts and full run total]\n" + "\n".join(lines) + "\n"
    if migrated:
        if "PASS GT reloaded exactly one 2x field and furnace" not in migrated:
            raise ValueError("Missing saved field in the version upgrade run")
        if "PASS old soil drops released exactly once: 27 wheat" not in migrated:
            raise ValueError("Missing soil inventory migration check")
        if "PASS all migrated drops stay on the original elevated plot" not in migrated:
            raise ValueError("Missing elevated plot migration check")
        text += "\n[Load a fixture created by 0.1.0-alpha.3]\n" + migrated + "\n"
    if extended:
        text += "\n[Extra equipment, including farm and field checks]\n" + extended + "\n"
    if farm_from != "first":
        text += f"\n[Farm screenshot from the {farm_from} run, HUD hidden]\n"
    (DOCS / "qa-results.txt").write_text(text, "utf-8", newline="\n")


if __name__ == "__main__":
    parser = ArgumentParser(description=__doc__)
    parser.add_argument("game", type=Path)
    parser.add_argument("first")
    parser.add_argument("reload")
    parser.add_argument("--tested", type=Path, required=True)
    parser.add_argument("--english", help="Additional clean en_US run with the same JAR")
    parser.add_argument("--upgrade", help="Load test on an untouched 0.1.0-alpha.3 fixture")
    parser.add_argument("--extra-equipment", help="Field-only run with additional world-tick tests")
    parser.add_argument("--farm-from", choices=("first", "english", "equipment"), default="first",
                        help="Select a verified farm view if the renderer was still meshing the first world")
    args = parser.parse_args()
    collect(args.game, args.first, args.reload, args.tested, args.english, args.upgrade, args.extra_equipment,
            args.farm_from)
