#!/usr/bin/env python3
"""Settle Kotlin merge conflicts that only exist because Pixflow swaps imports.

Used by sync-flow.sh while a merge is in progress. For each conflicted .kt file it pixelizes the
common ancestor and Flow's version too, so the import swap stops looking like an edit, merges the
imports as a set, then merges the rest with git. A file is staged only when nothing is left to
decide; otherwise it stays conflicted, with markers around just the real differences.
"""
import re
import subprocess
import sys
import tempfile
from pathlib import Path

from pixelize import IMPORT, ROOT, convert, load

MARK = "import pixflow.merge.placeholder"


def git(*args, check=True):
    return subprocess.run(["git", "-C", str(ROOT), *args], check=check, capture_output=True, text=True).stdout


def split(text):
    """(text with the import block replaced by one line, set of imports), or None if it isn't plain."""
    found = list(IMPORT.finditer(text))
    if not found:
        return None
    start, end = found[0].start(), found[-1].end()
    lines = [line for line in text[start:end].split("\n") if line.strip()]
    if not all(line.startswith("import ") for line in lines):
        return None
    return text[:start] + MARK + text[end:], {line.rstrip() for line in lines}


def merge(base, ours, theirs):
    """(merged text, True when no conflict is left), or None when the files can't be split."""
    parts = [split(t) for t in (base, ours, theirs)]
    if None in parts:
        return None
    (b, bi), (o, oi), (t, ti) = parts
    imports = (oi & ti) | (oi - bi) | (ti - bi)
    with tempfile.TemporaryDirectory() as tmp:
        names = []
        for name, text in (("pixflow", o), ("base", b), ("flow", t)):
            path = Path(tmp, name)
            path.write_text(text)
            names.append(str(path))
        run = subprocess.run(
            ["git", "merge-file", "-p", "-L", "pixflow", "-L", "base", "-L", "flow", *names],
            capture_output=True, text=True,
        )
    # Exit status: number of conflicts (at most 127), or 255 on error.
    if run.returncode > 127 or run.stdout.count(MARK) != 1:
        return None
    block = "\n".join(sorted(imports, key=lambda i: (" as " in i, i)))
    return run.stdout.replace(MARK, block), run.returncode == 0


def main():
    swaps = load()
    stages = {}
    for row in git("ls-files", "-u", "-z").split("\0"):
        if row:
            meta, path = row.split("\t", 1)
            stages.setdefault(path, set()).add(meta.split()[2])
    for path, have in sorted(stages.items()):
        if not path.endswith(".kt") or have != {"1", "2", "3"}:
            continue
        texts = [convert(git("show", f":{n}:{path}"), swaps) for n in "123"]
        result = merge(*texts)
        if result is None:
            continue
        text, clean = result
        (ROOT / path).write_text(text)
        if clean:
            git("add", "--", path)
            print(f"settled {path}")


if __name__ == "__main__":
    sys.exit(main())
