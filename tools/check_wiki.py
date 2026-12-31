"""Checks the built wiki (docs/wiki/site/, or the folder given): every link, anchor and picture exists, every id is used
once, and nothing private is in it.   python -I tools/check_wiki.py [folder]"""

import re
import sys
from html import unescape
from pathlib import Path
from urllib.parse import unquote

SITE = Path(sys.argv[1]) if len(sys.argv) > 1 else Path(__file__).resolve().parent.parent / "docs" / "wiki" / "site"
PRIVATE = re.compile(r"[A-Za-z]:[\\/](?:Users|Minecraft)|@gmail|\b(?:192\.168|10\.0|127\.0)\.\d|localhost", re.I)
pages = {p.relative_to(SITE).as_posix(): p.read_text(encoding="utf-8") for p in SITE.rglob("*.html")}
ids = {k: re.findall(r'\bid="([^"]+)"', v) for k, v in pages.items()}
bad, links, outside = [], 0, set()
for name, text in pages.items():
    twice = {i for i in ids[name] if ids[name].count(i) > 1}
    if twice:
        bad.append(f"{name}: id used twice: {sorted(twice)[:4]}")
    if PRIVATE.search(text):
        bad.append(f"{name}: private text: {PRIVATE.search(text).group(0)}")
    if re.search(r"§.|\\n|valiermagic\.[a-z]+\.[a-z]", re.sub(r"<code>.*?</code>", "", text)):
        bad.append(f"{name}: raw text: {re.search(r'.{0,30}(?:§.|valiermagic[.][a-z]+[.][a-z]).{0,40}', text)}")
    for url in re.findall(r'(?:href|src)="([^"]+)"', text):
        url = unescape(url)
        links += 1
        if re.match(r"https?:", url):
            outside.add(url)
            continue
        path, _, anchor = url.partition("#")
        target = name if not path else (Path(name).parent / unquote(path)).as_posix()
        parts = []
        for x in target.split("/"):
            parts = parts[:-1] if x == ".." else parts if x == "." else parts + [x]
        target = "/".join(parts)
        if not (SITE / target).is_file():
            bad.append(f"{name}: no such file: {url}")
        elif anchor and target in ids and unquote(anchor) not in ids[target]:
            bad.append(f"{name}: no such place: {url}")
print(f"{len(pages)} pages, {links} links and pictures, {len(bad)} problems, {len(outside)} outside links")
print("\n".join(sorted(set(bad))[:40]))
print("\n".join(sorted(outside)))
sys.exit(1 if bad else 0)
