"""Installs Valier Magic's built quest line into a server's BetterQuesting DefaultQuests.

  python -I tools/install_quests.py <server folder> [--dry-run] [--live] [--build <build/quests>]

Run tools/build_quests.py first. Then this:
  1. backs up <server>/config/betterquesting/DefaultQuests to DefaultQuests.backup-<timestamp> (a full copy);
  2. replaces our own line folders in QuestLines/ and Quests/ (found by our line's id suffix; nothing else is touched)
     with the built ones;
  3. puts our line into QuestLinesOrder.txt after "Adept Thaumaturgy", once (BetterQuesting only loads the lines
     listed there);
  4. prints the next step: /bq_admin default load (in game as an op, or in the server console).

Running it again is safe: the order line is never added twice. After a GTNH pack update (which replaces
DefaultQuests) run it again before /bq_admin default load. It refuses a path containing GTNH_Instance (the live
server) unless --live is given; the live install is done by hand, with a world backup first.
"""

import argparse
import datetime
import json
import os
import shutil
import sys
from pathlib import Path

REPO = Path(__file__).resolve().parent.parent
BUILD = REPO / "build" / "quests"
LIVE_MARK = "gtnh_instance"


def ext(p):
    """The path in Windows' extended-length form (\\\\?\\C:\\...), so file operations work past 260 characters: a
    backup copy's quest files are long (DefaultQuests.backup-<stamp>\\Quests\\<line>\\<quest>.json)."""
    if os.name != "nt":
        return p
    s = str(Path(p).resolve())
    if s.startswith("\\\\?\\"):
        return Path(s)
    return Path("\\\\?\\UNC\\" + s[2:] if s.startswith("\\\\") else "\\\\?\\" + s)


def count(folder):
    return sum(1 for _ in ext(folder).iterdir())


def main():
    try:
        sys.stdout.reconfigure(errors="replace")
    except AttributeError:
        pass
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    ap.add_argument("server", help="the server folder (the one holding config/)")
    ap.add_argument("--dry-run", action="store_true", help="print what would be done, change nothing")
    ap.add_argument("--live", action="store_true", help="allow a path containing GTNH_Instance (the live server)")
    ap.add_argument("--build", default=str(BUILD), help="build_quests.py's output (default build/quests)")
    args = ap.parse_args()
    dry = args.dry_run
    say = (lambda msg: print("[dry run] would " + msg)) if dry else (lambda msg: print(msg))

    server = Path(args.server).resolve()
    if LIVE_MARK in str(server).lower() and not args.live:
        print(f"REFUSED: {server} looks like the live server (GTNH_Instance). Back up the world, then pass --live.")
        return 2
    dq = server / "config" / "betterquesting" / "DefaultQuests"
    order_file = dq / "QuestLinesOrder.txt"
    if not order_file.is_file():
        print(f"ERROR: {order_file} not found: is {server} a GTNH server folder?")
        return 1
    build = Path(args.build)
    manifest_file = build / "manifest.json"
    if not manifest_file.is_file():
        print(f"ERROR: {manifest_file} not found: run tools/build_quests.py first")
        return 1
    manifest = json.loads(manifest_file.read_text(encoding="utf-8"))
    for ln in manifest["lines"]:
        for part in ("QuestLines", "Quests"):
            if not (build / "DefaultQuests" / part / ln["folder"]).is_dir():
                print(f"ERROR: built folder {part}/{ln['folder']} is missing: run tools/build_quests.py again")
                return 1

    # 1. backup
    stamp = datetime.datetime.now().strftime("%Y%m%d-%H%M%S")
    backup = dq.with_name(f"DefaultQuests.backup-{stamp}")
    n = 1
    while backup.exists():
        n += 1
        backup = dq.with_name(f"DefaultQuests.backup-{stamp}-{n}")
    say(f"back up {dq} -> {backup}")
    if not dry:
        shutil.copytree(ext(dq), ext(backup))
        print(f"  {sum(1 for _ in ext(backup).rglob('*.json'))} files backed up")

    # 2. our line folders
    for ln in manifest["lines"]:
        suffix = "-" + ln["id"]
        for part in ("QuestLines", "Quests"):
            target_root = dq / part
            for old in sorted(ext(target_root).iterdir()) if target_root.is_dir() else []:
                if old.is_dir() and old.name.endswith(suffix):
                    say(f"remove our old {part}/{old.name} ({count(old)} files)")
                    if not dry:
                        shutil.rmtree(old)
            src = build / "DefaultQuests" / part / ln["folder"]
            say(f"copy {part}/{ln['folder']} ({count(src)} files)")
            if not dry:
                shutil.copytree(ext(src), ext(target_root / ln["folder"]))
        # a quest of ours anywhere else (another line, MultipleQuestLine) would load twice: report it
        ours = set(ln["quests"])
        for f in ext(dq / "Quests").rglob("*.json"):
            if f.parent.name != ln["folder"] and f.stem[-24:] in ours:
                print(f"WARNING: {f.parent.name}/{f.name} has one of our quest ids outside our folder; check it by hand")

    # 3. QuestLinesOrder.txt
    raw = order_file.read_bytes().decode("utf-8")
    newline = "\r\n" if "\r\n" in raw else "\n"
    rows = raw.splitlines()
    changed = False
    for ln in manifest["lines"]:
        want = ln["order_line"]
        at = [i for i, r in enumerate(rows) if r.split(":", 1)[0].strip() == ln["id"]]
        if at:
            for i in at[1:]:
                say(f"drop a duplicate order line {rows[i]!r}")
            for i in reversed(at[1:]):
                del rows[i]
                changed = True
            if rows[at[0]] != want:
                say(f"rename order line {rows[at[0]]!r} -> {want!r}")
                rows[at[0]] = want
                changed = True
            else:
                print(f"order: {want!r} already there (line {at[0] + 1})")
            continue
        after = [i for i, r in enumerate(rows) if r.split(":", 1)[-1].strip() == ln["after"]]
        if after:
            say(f"insert {want!r} after {rows[after[0]]!r} (line {after[0] + 1})")
            rows.insert(after[0] + 1, want)
        else:
            print(f"WARNING: no {ln['after']!r} line in QuestLinesOrder.txt; adding ours at the end")
            say(f"append {want!r}")
            rows.append(want)
        changed = True
    if changed and not dry:
        order_file.write_bytes((newline.join(rows) + newline).encode("utf-8"))

    print()
    if dry:
        print("Dry run: nothing was changed.")
    else:
        print(f"Installed {sum(len(ln['quests']) for ln in manifest['lines'])} quests in "
              f"{len(manifest['lines'])} line(s) into {dq}. Backup: {backup.name}")
    print("Next: run /bq_admin default load (in game as an op, or in the server console) to load the quests into the "
          "world. Progress is kept per quest id.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
