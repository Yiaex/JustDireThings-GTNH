"""Extract only the mod-specific evidence from the two completed, isolated test sessions."""
from argparse import ArgumentParser
from pathlib import Path
from shutil import copyfile
import re

from release import ROOT, JAR, digest

DOCS = ROOT / "docs"
IMAGES = {
    "voltage": (16, 12), "scene": (3, 24), "clicker": (1, 24), "equipment": (2, 24), "goo": (4, 8), "reactions": (5, 8),
    "mining": (6, 8), "feed": (7, 8), "fuel": (8, 12), "potion": (9, 12), "generator": (10, 12),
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
        if line.startswith(("Registry ", "PASS ", "POWER ", "NEI ", "BENCH ", "Client DIM ", "FINISHED ")):
            line = re.sub(r"@[\da-f]{6,}\b", "", line)
            line = re.sub(r"§[a-z\d]", "", line)
            if re.search(r"[a-zA-Z]:[\\/]|https?://|[\da-f]{8}-[\da-f]{4}-", line):
                raise ValueError("Unexpected personal or machine-specific data in test output")
            evidence.append(line.rstrip())
    print(name, expected)
    return "\n".join(evidence)


def collect(game, name, reload_name, product):
    if not (game / "jdt-qa-sandbox").is_file() or digest(product) != digest(JAR):
        raise ValueError("Expected an isolated test directory and an identical release jar")
    logs = [report(game, n) for n in (name, reload_name)]
    captures = {}
    for label, (phase, frame) in IMAGES.items():
        screenshot = game / "screenshots" / f"{name}-{phase}-{frame}.png"
        # Some client windows close after server acknowledgement, before the later frame.
        if not screenshot.is_file() and phase in (1, 2, 3, 12, 13):
            early = 8 if phase <= 3 else 12
            screenshot = game / "screenshots" / f"{name}-{phase}-{early}.png"
        if not screenshot.is_file():
            raise FileNotFoundError(screenshot)
        captures[label] = screenshot
    (DOCS / "images").mkdir(exist_ok=True, parents=True)
    for label, path in captures.items():
        copyfile(path, DOCS / "images" / (label + ".png"))
    text = f"{digest(JAR)}  {JAR.name}\n\n[New world]\n{logs[0]}\n\n[Second process]\n{logs[1]}\n"
    (DOCS / "qa-results.txt").write_text(text, "utf-8", newline="\n")


if __name__ == "__main__":
    parser = ArgumentParser(description=__doc__)
    parser.add_argument("game", type=Path)
    parser.add_argument("first")
    parser.add_argument("reload")
    parser.add_argument("--tested", type=Path, required=True)
    args = parser.parse_args()
    collect(args.game, args.first, args.reload, args.tested)
