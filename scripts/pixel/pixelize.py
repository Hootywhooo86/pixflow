#!/usr/bin/env python3
"""Give Flow's screens the Pixflow look by swapping library imports for pixel drop-ins.

Safe to run any number of times. Run it after every merge from Flow, so new screens turn pixel too.
`--check` changes nothing and exits 1 if a file still needs it.
"""
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SOURCES = ROOT / "app/src/main/java"
SKIP = "io/github/aedev/flow/ui/pixel/"
IMPORT = re.compile(r"^import [^\n]+$", re.M)


def load():
    rows = (ROOT / "scripts/pixel/imports.txt").read_text().splitlines()
    return dict(r.split() for r in rows if r.strip() and not r.startswith("#"))


def ktlint_order(line):
    """Plain ASCII, then java, javax and kotlin (not kotlinx), then aliased imports."""
    root = line[len("import "):].split(".")[0]
    group = ("java", "javax", "kotlin").index(root) + 1 if root in ("java", "javax", "kotlin") else 0
    return " as " in line, 0 if " as " in line else group, line


def convert(text, swaps):
    first = IMPORT.search(text)
    if not first:
        return text
    imports = IMPORT.findall(text)
    end = [m.end() for m in IMPORT.finditer(text)][-1]
    body = text[end:]
    out = set()
    for line in imports:
        name = line[len("import "):].strip()
        out.add(f"import {swaps.get(name, name)}")
    # A star import can't be swapped; an explicit import wins over it.
    for old, new in swaps.items():
        package, simple = old.rsplit(".", 1)
        if f"import {package}.*" in imports and re.search(rf"\b{simple}\b", body):
            out.add(f"import {new}")
    if out == set(imports):
        return text
    ordered = sorted(out, key=ktlint_order)
    return text[: first.start()] + "\n".join(ordered) + body


def main():
    check = "--check" in sys.argv
    swaps, changed = load(), []
    for path in sorted(SOURCES.rglob("*.kt")):
        if SKIP in path.as_posix():
            continue
        text = path.read_text()
        new = convert(text, swaps)
        if new != text:
            changed.append(path.relative_to(ROOT))
            if not check:
                path.write_text(new)
    print(f"{len(changed)} file(s) {'need pixelizing' if check else 'pixelized'}")
    if check and changed:
        print(*changed, sep="\n")
        sys.exit(1)


if __name__ == "__main__":
    main()
