"""Builds Valier Magic's wiki: a static site from docs/wiki/ (page and guide sources, the dev client's data dump,
screenshots and item icons) into docs/wiki/site/, ready for GitHub Pages or an Artifact.

  python -I tools/build_wiki.py [--collect <run dir>]

--collect first copies the dev client's output (run/client: screenshots/wiki-*.png and valiermagic-wiki/) into
docs/wiki/: screenshots as WebP (tooltip cards cropped to the card), icons as PNG, dump.json and quests.json.

Sources (see the shared spec, valier-magic-wiki-spec.md):
  docs/wiki/pages/<school>/<page>.md   a page per machine, device or item group
  docs/wiki/guides/<guide>.md          how-to guides
  docs/wiki/home.md                    the front page
Each starts with a front-matter block (--- ... ---) of `key: value` lines; lists are [a, b].

Python 3 standard library, plus Pillow for --collect.
"""

import argparse
import html
import json
import re
import shutil
import sys
from pathlib import Path

REPO = Path(__file__).resolve().parent.parent
WIKI = REPO / "docs" / "wiki"
SITE = WIKI / "site"

SCHOOLS = {"embers": "Embers", "sorcery": "Sorcery", "hybrid": "Both arts", "core": "Core"}
AGES = ["steam", "lv", "mv", "hv", "ev", "iv", "luv", "zpm", "uv", "uhv", "uev", "uiv", "umv", "uxv"]
AGE_NAMES = {"steam": "Steam", "lv": "LV", "mv": "MV", "hv": "HV", "ev": "EV", "iv": "IV", "luv": "LuV", "zpm": "ZPM",
             "uv": "UV", "uhv": "UHV", "uev": "UEV", "uiv": "UIV", "umv": "UMV", "uxv": "UXV"}
SYSTEMS = {
    "ember-sources": "Ember sources", "ember-transport": "Ember transport", "ember-storage": "Ember storage",
    "metalwork": "Metalwork", "starlight": "Starlight", "constellations": "Constellations", "altars": "Altars",
    "rituals": "Rituals", "sockets": "Sockets", "runes": "Runes", "augments": "Augments", "sets": "Sets",
    "forged-tools": "Forged tools", "conversion": "Ember, starlight and EU", "eu-links": "EU links",
    "weapons": "Weapons and armour", "world": "World", "research": "Research", "quests": "Quests",
    "multiblocks": "Multiblocks", "power": "Power", "alchemy": "Alchemy", "automata": "Automata",
}


# ---------------------------------------------------------------- collecting the dev client's output

def collect(run):
    from PIL import Image  # only needed here

    shots = run / "screenshots"
    img_out = WIKI / "images"
    img_out.mkdir(parents=True, exist_ok=True)
    n = 0
    spreads = {}  # a research's Codex page spreads (<file>, <file>-2, ...): stacked into one image below
    for p in sorted(shots.glob("wiki-*.png")):
        m = re.fullmatch(r"(wiki-codex-page-.+?)(?:-(\d+))?\.png", p.name)
        if m:
            spreads.setdefault(m.group(1), []).append((int(m.group(2) or 1), p))
            continue
        im = Image.open(p).convert("RGB")
        if p.name.startswith("wiki-item-"):
            im = crop_card(im)
        elif p.name.startswith("wiki-block-"):
            im = crop_scene(im)
        im.save(img_out / (p.stem + ".webp"), "WEBP", quality=82, method=6)
        n += 1
    # one image per research, its spreads top to bottom (an Artifact holds at most 512 files)
    for stem, parts in spreads.items():
        ims = [Image.open(p).convert("RGB") for _, p in sorted(parts)]
        gap = 6
        w = max(i.width for i in ims)
        sheet = Image.new("RGB", (w, sum(i.height for i in ims) + gap * (len(ims) - 1)), (24, 22, 30))
        y = 0
        for i in ims:
            sheet.paste(i, (0, y))
            y += i.height + gap
        sheet.save(img_out / (stem + ".webp"), "WEBP", quality=80, method=6)
        n += len(ims)
    src = run / "valiermagic-wiki"
    data = WIKI / "data"
    data.mkdir(parents=True, exist_ok=True)
    for name in ("dump.json", "quests.json"):
        if (src / name).exists():
            shutil.copyfile(src / name, data / name)
    icons = WIKI / "icons"
    if (src / "icons").is_dir():
        if icons.exists():
            shutil.rmtree(icons)
        shutil.copytree(src / "icons", icons)
    print(f"collected {n} screenshots, dump and icons from {run}")


def crop_card(im):
    """A tooltip card: the item and its tooltip on a plain backdrop. Crop to what differs from the backdrop."""
    bg = im.getpixel((2, 2))
    w, h = im.size
    px = im.load()
    x0, y0, x1, y1 = w, h, 0, 0
    for y in range(0, h, 2):
        for x in range(0, w, 2):
            if px[x, y] != bg:
                x0, y0, x1, y1 = min(x0, x), min(y0, y), max(x1, x), max(y1, y)
    if x1 <= x0:
        return im
    m = 12
    return im.crop((max(0, x0 - m), max(0, y0 - m), min(w, x1 + m), min(h, y1 + m)))


def crop_scene(im, aspect=16 / 9, grow=1.8, least=360):
    """A block placed on the flat dev world: crop a 16:9 box round what is neither grass nor sky (the block and what it
    built), so a single block isn't a speck in a field. The horizon band (top third) is ignored: far mobs stand there."""
    w, h = im.size
    px = im.load()
    xs, ys = [], []
    for y in range(h // 3, h, 2):
        for x in range(0, w, 2):
            r, g, b = px[x, y]
            grass = g >= r and g > b and r < 150 and g < 170
            sky = b > r + 15 and b >= g
            if not grass and not sky:
                xs.append(x)
                ys.append(y)
    if len(xs) < 20:
        return im
    xs.sort()
    ys.sort()
    k = len(xs) // 100  # drop the outer 1% each side: stray pixels, the hotbar's edge
    x0, x1, y0, y1 = xs[k], xs[-1 - k], ys[k], ys[-1 - k]
    cw = max((x1 - x0) * grow, (y1 - y0) * grow * aspect, least * aspect)
    cw = min(cw, w)
    ch = min(cw / aspect, h)
    cw = ch * aspect
    cx, cy = (x0 + x1) / 2, (y0 + y1) / 2
    left = min(max(0, cx - cw / 2), w - cw)
    top = min(max(0, cy - ch / 2), h - ch)
    return im.crop((int(left), int(top), int(left + cw), int(top + ch)))


# ---------------------------------------------------------------- sources

def read_source(path):
    text = path.read_text(encoding="utf-8")
    meta = {}
    m = re.match(r"---\n(.*?)\n---\n", text, re.S)
    if m:
        for line in m.group(1).splitlines():
            line = line.split("#", 1)[0].rstrip() if not line.strip().startswith("title") else line.rstrip()
            if ":" not in line:
                continue
            k, v = line.split(":", 1)
            v = v.strip()
            if v.startswith("[") and v.endswith("]"):
                v = [x.strip() for x in v[1:-1].split(",") if x.strip()]
            meta[k.strip()] = v
        text = text[m.end():]
    return meta, text


def as_list(v):
    if v is None or v == "":
        return []
    return v if isinstance(v, list) else [v]


# ---------------------------------------------------------------- Markdown (the subset the pages use)

def md_link(u):
    """A source link to another page's .md file (page-relative, as some pages write them) points at its built .html."""
    if u.startswith(("http://", "https://", "mailto:")):
        return u
    return re.sub(r"\.md(?=$|#)", ".html", u)


def inline(s, link):
    out = html.escape(s, quote=False)
    out = re.sub(r"`([^`]+)`", lambda m: "<code>" + m.group(1) + "</code>", out)
    out = re.sub(r"!\[([^\]]*)\]\(([^)]+)\)", lambda m: f'<img src="{link(m.group(2))}" alt="{m.group(1)}">', out)
    out = re.sub(r"\[([^\]]+)\]\(([^)]+)\)", lambda m: f'<a href="{link(md_link(m.group(2)))}">{m.group(1)}</a>', out)
    out = re.sub(r"\*\*([^*]+)\*\*", r"<strong>\1</strong>", out)
    out = re.sub(r"(?<![\w*])\*([^*\n]+)\*(?![\w*])", r"<em>\1</em>", out)
    return out


def markdown(text, link=lambda u: u):
    lines = text.split("\n")
    out, i = [], 0
    while i < len(lines):
        line = lines[i]
        if not line.strip():
            i += 1
            continue
        m = re.match(r"(#{1,4})\s+(.*)", line)
        if m:
            level = len(m.group(1)) + 1  # the page title is the h1
            anchor = re.sub(r"[^a-z0-9]+", "-", m.group(2).lower()).strip("-")
            out.append(f'<h{level} id="{anchor}">{inline(m.group(2), link)}</h{level}>')
            i += 1
            continue
        if line.startswith("```"):
            j = i + 1
            while j < len(lines) and not lines[j].startswith("```"):
                j += 1
            out.append("<pre><code>" + html.escape("\n".join(lines[i + 1:j])) + "</code></pre>")
            i = j + 1
            continue
        if line.startswith("|") and i + 1 < len(lines) and re.match(r"\|[\s:|-]+\|", lines[i + 1]):
            head = [c.strip() for c in line.strip().strip("|").split("|")]
            rows, j = [], i + 2
            while j < len(lines) and lines[j].startswith("|"):
                rows.append([c.strip() for c in lines[j].strip().strip("|").split("|")])
                j += 1
            t = ["<table><thead><tr>" + "".join(f"<th>{inline(c, link)}</th>" for c in head) + "</tr></thead><tbody>"]
            for r in rows:
                t.append("<tr>" + "".join(f"<td>{inline(c, link)}</td>" for c in r) + "</tr>")
            out.append("".join(t) + "</tbody></table>")
            i = j
            continue
        if re.match(r"\s*([-*]|\d+\.)\s+", line):
            ordered = bool(re.match(r"\s*\d+\.", line))
            items, j = [], i
            while j < len(lines) and (re.match(r"\s*([-*]|\d+\.)\s+", lines[j]) or
                                      (lines[j].startswith("  ") and lines[j].strip() and items)):
                if re.match(r"\s*([-*]|\d+\.)\s+", lines[j]):
                    items.append(re.sub(r"\s*([-*]|\d+\.)\s+", "", lines[j], count=1))
                else:
                    items[-1] += " " + lines[j].strip()
                j += 1
            tag = "ol" if ordered else "ul"
            out.append(f"<{tag}>" + "".join(f"<li>{inline(x, link)}</li>" for x in items) + f"</{tag}>")
            i = j
            continue
        if line.startswith(">"):
            j, quote = i, []
            while j < len(lines) and lines[j].startswith(">"):
                quote.append(lines[j][1:].strip())
                j += 1
            out.append("<blockquote>" + inline(" ".join(quote), link) + "</blockquote>")
            i = j
            continue
        para, j = [], i
        while j < len(lines) and lines[j].strip() and not re.match(r"(#{1,4}\s|```|\||>|\s*([-*]|\d+\.)\s)", lines[j]):
            para.append(lines[j].strip())
            j += 1
        out.append("<p>" + inline(" ".join(para), link) + "</p>")
        i = j
    return "\n".join(out)


# ---------------------------------------------------------------- the data dump

class Data:
    def __init__(self):
        dump = WIKI / "data" / "dump.json"
        self.dump = json.loads(dump.read_text(encoding="utf-8")) if dump.exists() else {}
        quests = WIKI / "data" / "quests.json"
        self.quests = json.loads(quests.read_text(encoding="utf-8")) if quests.exists() else {}
        self.items = {}
        for it in self.dump.get("items", []):
            self.items.setdefault(it["id"], []).append(it)
        self.research = {r["id"]: r for r in self.dump.get("research", [])}
        self.recipes = self.dump.get("recipes", {})

    def name(self, ref):
        if isinstance(ref, dict):
            return ref.get("name") or ref.get("id") or ref.get("fluid", "?")
        if isinstance(ref, str) and ref.startswith("ore:"):
            return ref[4:]
        return str(ref)

    def made(self, item_id):
        out = []
        for kind, recipes in self.recipes.items():
            for r in recipes:
                outs = r.get("out")
                outs = outs if isinstance(outs, list) else [outs]
                if any(isinstance(o, dict) and o.get("id") == item_id for o in outs):
                    out.append((kind, r))
        return out

    def used(self, item_id):
        out = []
        for kind, recipes in self.recipes.items():
            for r in recipes:
                if any(isinstance(i, dict) and i.get("id") == item_id for i in flat(r.get("in", []))):
                    out.append((kind, r))
        return out


def flat(xs):
    for x in xs:
        if isinstance(x, list):
            yield from flat(x)
        else:
            yield x


# ---------------------------------------------------------------- page assembly

CSS = """
:root{--bg:#15141a;--panel:#1f1d27;--ink:#e8e4d8;--dim:#a39e92;--ember:#ff8a3d;--star:#7fb2ff;--line:#34303f}
@media (prefers-color-scheme: light){:root{--bg:#f6f3ec;--panel:#fffdf7;--ink:#24211c;--dim:#6b665c;--line:#ddd6c8}}
*{box-sizing:border-box}body{margin:0;background:var(--bg);color:var(--ink);font:16px/1.55 system-ui,sans-serif}
a{color:var(--star)}header{display:flex;gap:16px;align-items:center;padding:10px 20px;border-bottom:1px solid var(--line);
background:var(--panel);position:sticky;top:0;z-index:2}header .brand{font-weight:700;color:var(--ember);text-decoration:none}
header nav a{margin-right:12px;text-decoration:none;color:var(--ink)}#q{margin-left:auto;padding:6px 10px;border-radius:6px;
border:1px solid var(--line);background:var(--bg);color:var(--ink);width:240px}#hits{position:absolute;right:20px;top:52px;
background:var(--panel);border:1px solid var(--line);border-radius:8px;max-width:420px;display:none}
#hits a{display:block;padding:6px 12px;text-decoration:none}#hits a:hover{background:var(--bg)}
main{max-width:1040px;margin:0 auto;padding:24px 20px 80px}h1{margin-top:0}.tags span{display:inline-block;margin:0 6px 6px 0;
padding:2px 8px;border-radius:12px;background:var(--panel);border:1px solid var(--line);font-size:13px;color:var(--dim)}
img{max-width:100%;border-radius:6px}.shots{display:grid;grid-template-columns:repeat(auto-fill,minmax(300px,1fr));gap:12px}
.shots figure{margin:0}.card{background:var(--panel);border:1px solid var(--line);border-radius:10px;padding:14px 16px;margin:14px 0}
.item{display:flex;gap:14px;align-items:flex-start}.item img.icon{width:48px;height:48px;image-rendering:pixelated}
.tip{color:var(--dim);font-size:14px;white-space:pre-line}table{border-collapse:collapse;width:100%;margin:10px 0}
td,th{border:1px solid var(--line);padding:6px 8px;text-align:left;vertical-align:top}th{background:var(--panel)}
.grid{display:inline-grid;grid-template-columns:repeat(3,40px);gap:2px;margin-right:16px;vertical-align:middle}
.grid div{width:40px;height:40px;background:var(--bg);border:1px solid var(--line);display:flex;align-items:center;
justify-content:center}.grid img{width:32px;height:32px;image-rendering:pixelated}.ing img{width:24px;height:24px;
vertical-align:middle;image-rendering:pixelated}.list{columns:2}.list li{break-inside:avoid}.research{list-style:none;padding:0;columns:1}.research li{margin:6px 0}.research summary{cursor:pointer;font-weight:600}.research .shots{margin:8px 0 14px}code{background:var(--panel);
padding:1px 4px;border-radius:4px}blockquote{border-left:3px solid var(--ember);margin:0;padding:4px 14px;color:var(--dim)}
footer{color:var(--dim);font-size:13px;text-align:center;padding:30px}
"""

JS = """
(function(){var q=document.getElementById('q'),hits=document.getElementById('hits');if(!q)return;
q.addEventListener('input',function(){var s=q.value.toLowerCase().trim();hits.innerHTML='';
if(s.length<2){hits.style.display='none';return}var n=0;
for(var i=0;i<SEARCH.length&&n<12;i++){var e=SEARCH[i];if(e.t.toLowerCase().indexOf(s)>=0||e.k.indexOf(s)>=0){
var a=document.createElement('a');a.href=ROOT+e.u;a.textContent=e.t+(e.g?' \\u2014 '+e.g:'');hits.appendChild(a);n++}}
hits.style.display=n?'block':'none'});})();
"""


def page_html(title, body, root, active=""):
    nav = [("index.html", "Home"), ("guides.html", "Guides"), ("schools.html", "By school"), ("ages.html", "By age"),
           ("systems.html", "By system"), ("items.html", "All items"), ("research.html", "Research"),
           ("quests.html", "Quests")]
    links = "".join(f'<a href="{root}{u}"{" style=font-weight:700" if u == active else ""}>{t}</a>' for u, t in nav)
    return f"""<!doctype html><html lang="en"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1"><title>{html.escape(title)} — Valier Magic</title>
<link rel="stylesheet" href="{root}style.css"></head><body>
<header><a class="brand" href="{root}index.html">Valier Magic</a><nav>{links}</nav>
<input id="q" placeholder="Search" aria-label="Search"><div id="hits"></div></header>
<main><h1>{html.escape(title)}</h1>
{body}</main><footer>Valier Magic for GT New Horizons 2.9.2. Embers art from Embers Rekindled (MIT); Astral Sorcery
art and code under GPLv3.</footer>
<script>var ROOT="{root}";</script><script src="{root}search.js"></script><script src="{root}app.js"></script></body></html>
"""


class Site:
    def __init__(self):
        self.data = Data()
        self.pages = []   # dicts: kind, path, meta, body, url
        self.search = []

    def load(self):
        for p in sorted((WIKI / "pages").glob("*/*.md")):
            meta, body = read_source(p)
            meta.setdefault("school", p.parent.name)
            self.pages.append({"kind": "page", "src": p, "meta": meta, "body": body,
                               "url": f"pages/{p.parent.name}/{p.stem}.html"})
        for p in sorted((WIKI / "guides").glob("*.md")):
            meta, body = read_source(p)
            self.pages.append({"kind": "guide", "src": p, "meta": meta, "body": body, "url": f"guides/{p.stem}.html"})

    # ---- rendering pieces

    def icon(self, ref, root, size=32):
        if not isinstance(ref, dict) or not ref.get("id", "").startswith("valiermagic:"):
            return ""
        icon = f"icons/{ref['id'][12:]}_{ref.get('damage', 0)}.png"
        if (WIKI / icon).exists():
            return f'<img class="icon" src="{root}{icon}" alt="" width="{size}" height="{size}">'
        return ""

    def ing(self, ref, root):
        if ref is None:
            return ""
        if isinstance(ref, list):
            return " or ".join(self.ing(r, root) for r in ref[:3])
        count = f"{ref['count']} × " if isinstance(ref, dict) and ref.get("count", 1) != 1 else ""
        mb = f"{ref['mB']} mB " if isinstance(ref, dict) and "mB" in ref else ""
        return f'<span class="ing">{self.icon(ref, root)} {count}{mb}{html.escape(self.data.name(ref))}</span>'

    def recipe_html(self, kind, r, root):
        if kind == "crafting":
            ins = r.get("in", [])
            width = r.get("width", 3) or 3
            cells = []
            for k in range(9):
                row, col = divmod(k, 3)
                idx = row * width + col if col < width else None
                ref = ins[idx] if r.get("kind") == "shaped" and idx is not None and idx < len(ins) else (
                    ins[k] if r.get("kind") == "shapeless" and k < len(ins) else None)
                if isinstance(ref, list):
                    ref = ref[0] if ref else None
                title = html.escape(self.data.name(ref)) if ref is not None else ""
                pic = self.icon(ref, root) if isinstance(ref, dict) else ""
                label = "" if pic or ref is None else f'<small>{title[:6]}</small>'
                cells.append(f'<div title="{title}">{pic}{label}</div>')
            return (f'<div class="card"><div class="grid">{"".join(cells)}</div> → {self.ing(r.get("out"), root)}'
                    f' <small>({r.get("kind")} crafting)</small></div>')
        if kind == "gregtech":
            ins = ", ".join(self.ing(i, root) for i in r.get("in", []))
            outs = ", ".join(self.ing(o, root) for o in r.get("out", []))
            return (f'<div class="card"><strong>{html.escape(r.get("machine") or r.get("map", ""))}</strong> '
                    f'({r.get("tier")}, {r.get("eut")} EU/t, {r.get("seconds")} s)<br>{ins} → {outs}</div>')
        ins = ", ".join(self.ing(i, root) for i in flat(r.get("in", [])))
        outs = r.get("out")
        outs = ", ".join(self.ing(o, root) for o in (outs if isinstance(outs, list) else [outs]))
        extra = ", ".join(f"{k} {v}" for k, v in r.items() if k not in ("in", "out") and not isinstance(v, (list, dict)))
        return f'<div class="card"><strong>{html.escape(kind)}</strong> {html.escape(extra)}<br>{ins} → {outs}</div>'

    def items_html(self, ids, root):
        out = []
        for item_id in ids:
            for it in self.data.items.get(item_id, [])[:4]:
                tip = "\n".join(it.get("tooltip", [])[1:8])
                out.append(f'<div class="card item">{self.icon(it, root, 48)}<div><strong>{html.escape(it["name"])}</strong>'
                           f' <small><code>{html.escape(it["id"])}:{it["damage"]}</code></small>'
                           f'<div class="tip">{html.escape(tip)}</div></div></div>')
            made = self.data.made(item_id)
            if made:
                out.append("<h3>Recipes</h3>" + "".join(self.recipe_html(k, r, root) for k, r in made[:8]))
            used = self.data.used(item_id)
            if used:
                out.append(f"<details><summary>Used in {len(used)} recipes</summary>" +
                           "".join(self.recipe_html(k, r, root) for k, r in used[:12]) + "</details>")
        return "\n".join(out)

    def research_html(self, rid, root):
        r = self.data.research.get(rid)
        if not r:
            return ""
        text = " ".join(p.get("text", "") for p in r.get("pages", []) if p.get("kind") == "text")
        return (f'<div class="card"><strong>Codex: {html.escape(r["title"])}</strong> <small>({html.escape(r["tabTitle"])}'
                f' tab)</small><p>{html.escape(text[:900])}</p></div>')

    def quest_html(self, keys, root):
        out = []
        for key in keys:
            q = self.quest_by_key(key)
            if q:
                out.append(f'<li><a href="{root}quests.html#{key}">{html.escape(q["name"])}</a></li>')
        return "<h2>Quests</h2><ul>" + "".join(out) + "</ul>" if out else ""

    def quest_by_key(self, key):
        import uuid as _uuid
        u = _uuid.uuid5(_uuid.NAMESPACE_URL, "valiermagic:quest:" + key)
        for q in self.data.quests.get("quests", []):
            hi, lo = q["questIDHigh:4"], q["questIDLow:4"]
            if _uuid.UUID(int=((hi & (2 ** 64 - 1)) << 64) | (lo & (2 ** 64 - 1))) == u:
                props = q["properties:10"]["betterquesting:10"]
                return {"name": strip(props["name:8"]), "desc": strip(props["desc:8"]), "id": str(u)}
        return None

    def shots_html(self, shots, root):
        figs = []
        for s in shots:
            webp = Path(s).stem + ".webp"
            if (WIKI / "images" / webp).exists():
                figs.append(f'<figure><a href="{root}images/{webp}"><img src="{root}images/{webp}" alt="" loading="lazy">'
                            f'</a></figure>')
        return '<div class="shots">' + "".join(figs) + "</div>" if figs else ""

    # ---- writing

    def write(self, rel, title, body, active=""):
        depth = rel.count("/")
        root = "../" * depth
        out = SITE / rel
        out.parent.mkdir(parents=True, exist_ok=True)
        out.write_text(page_html(title, body(root) if callable(body) else body, root, active), encoding="utf-8")

    def tags(self, meta, root):
        t = []
        if meta.get("school") in SCHOOLS:
            t.append(f'<a href="{root}schools.html#{meta["school"]}"><span>{SCHOOLS[meta["school"]]}</span></a>')
        for a in as_list(meta.get("ages")):
            t.append(f'<a href="{root}ages.html#{a}"><span>{AGE_NAMES.get(a, a)}</span></a>')
        for s in as_list(meta.get("systems")):
            t.append(f'<a href="{root}systems.html#{s}"><span>{SYSTEMS.get(s, s)}</span></a>')
        return '<div class="tags">' + "".join(t) + "</div>"

    def build(self):
        if SITE.exists():
            shutil.rmtree(SITE)
        SITE.mkdir(parents=True)
        for sub in ("images", "icons"):
            if (WIKI / sub).is_dir():
                shutil.copytree(WIKI / sub, SITE / sub)
        (SITE / "style.css").write_text(CSS, encoding="utf-8")
        (SITE / "app.js").write_text(JS, encoding="utf-8")
        for pg in self.pages:
            meta, url = pg["meta"], pg["url"]
            title = meta.get("title", pg["src"].stem)

            def body(root, pg=pg, meta=meta):
                link = lambda u: (root + u[1:]) if u.startswith("/") else u
                parts = [self.tags(meta, root), markdown(pg["body"], link)]
                parts.append(self.shots_html(as_list(meta.get("shots")), root))
                items = as_list(meta.get("items"))
                if items:
                    parts.append("<h2>Items and recipes</h2>" + self.items_html(items, root))
                if meta.get("codex"):
                    parts.append(self.research_html(meta["codex"], root))
                parts.append(self.quest_html(as_list(meta.get("quests")), root))
                return "\n".join(p for p in parts if p)

            self.write(url, title, body)
            text = re.sub(r"\s+", " ", pg["body"])[:400].lower()
            self.search.append({"t": title, "u": url, "g": "Guide" if pg["kind"] == "guide" else SCHOOLS.get(
                meta.get("school"), ""), "k": text})
        self.index_pages()
        (SITE / "search.js").write_text("var SEARCH=" + json.dumps(self.search, ensure_ascii=False) + ";",
                                        encoding="utf-8")
        print(f"site: {len(self.pages)} pages and guides, {len(self.data.items)} items, "
              f"{len(self.data.research)} research, written to {SITE}")

    def listing(self, pages, root):
        return '<ul class="list">' + "".join(
            f'<li><a href="{root}{p["url"]}">{html.escape(p["meta"].get("title", p["src"].stem))}</a></li>'
            for p in pages) + "</ul>"

    def index_pages(self):
        pages = [p for p in self.pages if p["kind"] == "page"]
        guides = [p for p in self.pages if p["kind"] == "guide"]
        home_src = WIKI / "home.md"
        home_meta, home_body = read_source(home_src) if home_src.exists() else ({}, "")
        self.write("index.html", home_meta.get("title", "Valier Magic"), lambda root: markdown(
            home_body, lambda u: (root + u[1:]) if u.startswith("/") else u) + "<h2>Guides</h2>" + self.listing(
            guides, root), "index.html")
        self.write("guides.html", "Guides", lambda root: self.listing(guides, root), "guides.html")
        self.write("schools.html", "By school", lambda root: "".join(
            f'<h2 id="{k}">{v}</h2>' + self.listing([p for p in pages if p["meta"].get("school") == k], root)
            for k, v in SCHOOLS.items()), "schools.html")
        self.write("ages.html", "By GregTech age", lambda root: "".join(
            f'<h2 id="{a}">{AGE_NAMES[a]}</h2>' + self.listing(
                [p for p in self.pages if a in as_list(p["meta"].get("ages"))], root) for a in AGES), "ages.html")
        self.write("systems.html", "By system", lambda root: "".join(
            f'<h2 id="{k}">{v}</h2>' + self.listing(
                [p for p in self.pages if k in as_list(p["meta"].get("systems"))], root)
            for k, v in SYSTEMS.items() if any(k in as_list(p["meta"].get("systems")) for p in self.pages)),
            "systems.html")
        self.write("items.html", "All items", self.all_items, "items.html")
        self.write("research.html", "Research (the Confluence Codex)", self.all_research, "research.html")
        self.write("quests.html", "The Valier Magic quest line", self.all_quests, "quests.html")
        for it_list in self.data.items.values():
            for it in it_list[:1]:
                self.search.append({"t": it["name"], "u": f"items.html#{it['id'][12:]}", "g": "Item",
                                    "k": " ".join(it.get("tooltip", []))[:200].lower()})

    def page_for(self, item_id):
        for p in self.pages:
            if item_id in as_list(p["meta"].get("items")):
                return p
        return None

    def all_items(self, root):
        rows = []
        for item_id, its in sorted(self.data.items.items(), key=lambda kv: kv[1][0]["name"].lower()):
            it = its[0]
            page = self.page_for(item_id)
            name = html.escape(it["name"]) + (f" (+{len(its) - 1} kinds)" if len(its) > 1 else "")
            link = f'<a href="{root}{page["url"]}">{name}</a>' if page else name
            tip = html.escape(" · ".join(it.get("tooltip", [])[1:3]))
            rows.append(f'<tr id="{item_id[12:]}"><td>{self.icon(it, root)}</td><td>{link}</td><td class="tip">{tip}'
                        f'</td></tr>')
        return "<table><thead><tr><th></th><th>Item</th><th>Notes</th></tr></thead><tbody>" + "".join(rows) + \
            "</tbody></table>"

    def all_research(self, root):
        out, tabs = [], {}
        for r in self.data.research.values():
            tabs.setdefault(r["tabTitle"], []).append(r)
        for tab, rs in tabs.items():
            shot = f'images/wiki-codex-tab-{rs[0]["tab"]}.webp'
            out.append(f"<h2>{html.escape(tab)}</h2>")
            if (WIKI / shot).exists():
                out.append(f'<p><img src="{root}{shot}" alt="" loading="lazy"></p>')
            items = []
            for r in rs:
                figs = self.research_spreads(r["id"], root)
                title = html.escape(r["title"])
                items.append(f'<li id="{r["id"]}"><details><summary>{title}</summary>{figs}</details></li>' if figs
                             else f'<li id="{r["id"]}">{title}</li>')
            out.append("<ul class=research>" + "".join(items) + "</ul>")
        return "".join(out)

    def research_spreads(self, rid, root):
        """Every spread of a research's Codex page, as the dev client shot them (<file>, <file>-2, ...)."""
        first = WIKI / "images" / f"wiki-codex-page-{rid}.webp"
        if not first.exists():
            return ""
        files = [first.name]
        n = 2
        while (WIKI / "images" / f"wiki-codex-page-{rid}-{n}.webp").exists():
            files.append(f"wiki-codex-page-{rid}-{n}.webp")
            n += 1
        return '<div class="shots">' + "".join(
            f'<figure><img src="{root}images/{f}" alt="" loading="lazy"></figure>' for f in files) + "</div>"

    def all_quests(self, root):
        out = []
        shot = "images/wiki-quest-line.webp"
        if (WIKI / shot).exists():
            out.append(f'<p><img src="{root}{shot}" alt="The Valier Magic chapter"></p>')
        for q in self.data.quests.get("quests", []):
            import uuid as _uuid
            hi, lo = q["questIDHigh:4"], q["questIDLow:4"]
            u = _uuid.UUID(int=((hi & (2 ** 64 - 1)) << 64) | (lo & (2 ** 64 - 1)))
            props = q["properties:10"]["betterquesting:10"]
            img = f"images/wiki-quest-{u}.webp"
            pic = f'<p><img src="{root}{img}" alt="" loading="lazy"></p>' if (WIKI / img).exists() else ""
            desc = html.escape(strip(props["desc:8"])).replace("\n", "<br>")
            out.append(f'<div class="card" id="{u}"><h3>{html.escape(strip(props["name:8"]))}</h3><p>{desc}</p>{pic}'
                       f'</div>')
        return "".join(out)


# ---------------------------------------------------------------- one page (for an Artifact): every page a #route

SPA_CSS = """
:root{--bg:#f4f1ea;--panel:#fffdf8;--ink:#23201b;--dim:#6b655a;--line:#ddd5c6;--ember:#b4521c;--star:#2f5cb8;--brass:#8a6a22;
--font:'Inter',system-ui,sans-serif;--head:'Space Grotesk','Inter',system-ui,sans-serif}
@media (prefers-color-scheme: dark){:root:not([data-theme="light"]){--bg:#16151b;--panel:#1f1d27;--ink:#e9e4d8;--dim:#a8a294;
--line:#34303f;--ember:#ff8a3d;--star:#86b6ff;--brass:#d8b45a;color-scheme:dark}}
:root[data-theme="dark"]{--bg:#16151b;--panel:#1f1d27;--ink:#e9e4d8;--dim:#a8a294;--line:#34303f;--ember:#ff8a3d;
--star:#86b6ff;--brass:#d8b45a;color-scheme:dark}
*{box-sizing:border-box}body{margin:0;background:var(--bg);color:var(--ink);font:16px/1.55 var(--font)}
a{color:var(--star)}h1,h2,h3{font-family:var(--head);text-wrap:balance}
header{position:sticky;top:env(safe-area-inset-top,0px);z-index:5;background:var(--panel);border-bottom:1px solid var(--line);
padding-block:10px;padding-left:max(16px,env(safe-area-inset-left,0px));padding-right:max(16px,env(safe-area-inset-right,0px));
display:flex;flex-wrap:wrap;gap:8px 16px;align-items:center}
body::before{content:"";position:fixed;inset:0 0 auto;height:env(safe-area-inset-top,0px);z-index:10;background:var(--panel)}
header .brand{font-family:var(--head);font-weight:700;color:var(--ember);text-decoration:none}
header nav{display:flex;flex-wrap:wrap;gap:4px 12px}header nav a{text-decoration:none;color:var(--ink);font-size:15px}
.search{position:relative;margin-left:auto;min-width:0}#q{padding:6px 10px;border-radius:6px;border:1px solid var(--line);
background:var(--bg);color:var(--ink);width:min(260px,70vw)}#hits{position:absolute;right:0;top:36px;background:var(--panel);
border:1px solid var(--line);border-radius:8px;width:min(420px,90vw);max-height:60vh;overflow:auto}
#hits a{display:block;padding:6px 12px;text-decoration:none}#hits a:hover,#hits a:focus{background:var(--bg)}
main{max-width:1040px;margin:0 auto;padding-block:24px 80px;padding-left:max(16px,env(safe-area-inset-left,0px));
padding-right:max(16px,env(safe-area-inset-right,0px))}
.tags{display:flex;flex-wrap:wrap;gap:6px}.tags span{padding:2px 8px;border-radius:12px;background:var(--panel);
border:1px solid var(--line);font-size:13px;color:var(--dim)}img{max-width:100%;border-radius:6px;height:auto}
.shots{display:grid;grid-template-columns:repeat(auto-fill,minmax(260px,1fr));gap:12px}.shots figure{margin:0}
.card{background:var(--panel);border:1px solid var(--line);border-radius:10px;padding:12px 14px;margin:12px 0;min-width:0}
.item{display:flex;gap:14px;align-items:flex-start}.item img.icon{width:48px;height:48px;image-rendering:pixelated}
.tip{color:var(--dim);font-size:14px;white-space:pre-line}.scroll{overflow-x:auto}
table{border-collapse:collapse;width:100%;margin:10px 0;font-variant-numeric:tabular-nums}
td,th{border:1px solid var(--line);padding:6px 8px;text-align:left;vertical-align:top}th{background:var(--panel)}
.grid{display:inline-grid;grid-template-columns:repeat(3,40px);gap:2px;margin-right:12px;vertical-align:middle}
.grid div{width:40px;height:40px;background:var(--bg);border:1px solid var(--line);display:flex;align-items:center;
justify-content:center;overflow:hidden}.grid img{width:32px;height:32px;image-rendering:pixelated}
.ing img{width:24px;height:24px;vertical-align:middle;image-rendering:pixelated}.list{columns:2;column-gap:28px}
@media (max-width:640px){.list{columns:1}}.list li{break-inside:avoid}.research{list-style:none;padding:0;columns:1}.research li{margin:6px 0}.research summary{cursor:pointer;font-weight:600}.research .shots{margin:8px 0 14px}code{background:var(--panel);padding:1px 4px;border-radius:4px}
blockquote{border-left:3px solid var(--ember);margin:0;padding:4px 14px;color:var(--dim)}
footer{color:var(--dim);font-size:13px;text-align:center;padding:30px 16px}a:focus-visible,input:focus-visible{outline:2px solid var(--ember);outline-offset:2px}
"""

SPA_JS = """
(function(){
var secs=document.querySelectorAll('main > section');
function show(){var id=(location.hash||'#home').slice(1);var el=document.getElementById(id);if(!el||el.tagName!=='SECTION'){el=document.getElementById('home');}
for(var i=0;i<secs.length;i++)secs[i].hidden=secs[i]!==el;window.scrollTo(0,0);document.title=(el.dataset.title||'Valier Magic')+' \\u2014 Valier Magic Wiki';}
window.addEventListener('hashchange',show);show();
var q=document.getElementById('q'),hits=document.getElementById('hits');
q.addEventListener('input',function(){var s=q.value.toLowerCase().trim();hits.innerHTML='';
if(s.length<2){hits.hidden=true;return}var n=0;
for(var i=0;i<SEARCH.length&&n<14;i++){var e=SEARCH[i];if(e.t.toLowerCase().indexOf(s)>=0||e.k.indexOf(s)>=0){
var a=document.createElement('a');a.href=e.u;a.textContent=e.t+(e.g?' \\u2014 '+e.g:'');a.addEventListener('click',function(){hits.hidden=true;q.value='';});hits.appendChild(a);n++}}
hits.hidden=!n});})();
"""


def spa_route(u):
    """A site link as a hash route, or None for an outside link."""
    m = re.match(r"(?:\.\./)*/?pages/([a-z]+)/([^/.#]+)\.html", u)
    if m:
        return "#" + m.group(1) + "-" + m.group(2)
    m = re.match(r"(?:\.\./)*/?guides/([^/.#]+)\.html", u)
    if m:
        return "#guide-" + m.group(1)
    m = re.match(r"(?:\.\./)*/?(index|guides|schools|ages|systems|items|research|quests)\.html(#.*)?$", u)
    if m:
        return "#" + ("home" if m.group(1) == "index" else m.group(1))
    return None


class Spa(Site):
    def build_spa(self, out):
        out = Path(out)
        if out.exists():
            shutil.rmtree(out)
        out.mkdir(parents=True)
        sections = []

        def section(sid, title, body):
            sections.append((sid, title, body))

        link = lambda u: spa_route(u) or u
        for pg in self.pages:
            meta = pg["meta"]
            title = meta.get("title", pg["src"].stem)
            sid = ("guide-" + pg["src"].stem) if pg["kind"] == "guide" else (pg["url"].split("/")[1] + "-" + pg["src"].stem)
            parts = [self.tags(meta, ""), markdown(pg["body"], link), self.shots_html(as_list(meta.get("shots")), "")]
            items = as_list(meta.get("items"))
            if items:
                parts.append("<h2>Items and recipes</h2>" + self.items_html(items, ""))
            if meta.get("codex"):
                parts.append(self.research_html(meta["codex"], ""))
            parts.append(self.quest_html(as_list(meta.get("quests")), ""))
            section(sid, title, "\n".join(p for p in parts if p))
            self.search.append({"t": title, "u": "#" + sid, "g": "Guide" if pg["kind"] == "guide" else SCHOOLS.get(
                meta.get("school"), ""), "k": re.sub(r"\s+", " ", pg["body"])[:400].lower()})
        pages = [p for p in self.pages if p["kind"] == "page"]
        guides = [p for p in self.pages if p["kind"] == "guide"]
        home_src = WIKI / "home.md"
        home_meta, home_body = read_source(home_src) if home_src.exists() else ({}, "")
        section("home", home_meta.get("title", "Valier Magic"),
                markdown(home_body, link) + "<h2>Guides</h2>" + self.listing(guides, ""))
        section("guides", "Guides", self.listing(guides, ""))
        section("schools", "By school", "".join(
            f'<h2 id="s-{k}">{v}</h2>' + self.listing([p for p in pages if p["meta"].get("school") == k], "")
            for k, v in SCHOOLS.items()))
        section("ages", "By GregTech age", "".join(
            f'<h2>{AGE_NAMES[a]}</h2>' + self.listing([p for p in self.pages if a in as_list(p["meta"].get("ages"))], "")
            for a in AGES))
        section("systems", "By system", "".join(
            f'<h2>{v}</h2>' + self.listing([p for p in self.pages if k in as_list(p["meta"].get("systems"))], "")
            for k, v in SYSTEMS.items() if any(k in as_list(p["meta"].get("systems")) for p in self.pages)))
        section("items", "All items", '<div class="scroll">' + self.all_items("") + "</div>")
        section("research", "Research: the Confluence Codex", self.all_research(""))
        section("quests", "The Valier Magic quest line", self.all_quests(""))
        for it_list in self.data.items.values():
            it = it_list[0]
            self.search.append({"t": it["name"], "u": "#items", "g": "Item", "k": " ".join(it.get("tooltip", []))[:200].lower()})
        # links between pages become routes; only the images and icons the pages use are copied
        used = set()

        def fix(body):
            body = re.sub(r'href="([^"]+)"', lambda m: 'href="' + (spa_route(m.group(1)) or m.group(1)) + '"', body)
            for m in re.finditer(r'src="((?:images|icons)/[^"]+)"', body):
                used.add(m.group(1))
            body = re.sub(r'<table>', '<div class="scroll"><table>', body).replace('</table>', '</table></div>')
            return body

        html_sections = "\n".join(
            f'<section id="{sid}" data-title="{html.escape(t)}"><h1>{html.escape(t)}</h1>\n{fix(b)}</section>'
            for sid, t, b in sections)
        nav = [("#home", "Home"), ("#guides", "Guides"), ("#schools", "By school"), ("#ages", "By age"),
               ("#systems", "By system"), ("#items", "All items"), ("#research", "Research"), ("#quests", "Quests")]
        page = f"""<title>Valier Magic Wiki</title>
<meta name="claude:viewport-fit-sides" content="cover">
<link rel="stylesheet" href="https://fonts.googleapis.com/css2?family=Inter:wght@400;600&family=Space+Grotesk:wght@500;700&display=swap">
<style>{SPA_CSS}</style>
<header><a class="brand" href="#home">Valier Magic</a><nav>{"".join(f'<a href="{u}">{t}</a>' for u, t in nav)}</nav>
<div class="search"><input id="q" type="search" placeholder="Search the wiki" aria-label="Search the wiki"><div id="hits" hidden></div></div></header>
<main>
{html_sections}
</main>
<footer>Valier Magic for GT New Horizons 2.9.2 (Minecraft 1.7.10). Embers art from Embers Rekindled (MIT); Astral Sorcery
art and code under GPLv3. Screenshots from the game.</footer>
<script>var SEARCH={json.dumps(self.search, ensure_ascii=False)};</script>
<script>{SPA_JS}</script>
"""
        # the item icons (small PNGs) go into the page as data: URIs, so the Artifact carries hundreds fewer files
        import base64
        inlined = set()
        for rel in sorted(r for r in used if r.startswith("icons/")):
            src = WIKI / rel
            if src.exists() and f'"{rel}"' in page:
                uri = "data:image/png;base64," + base64.b64encode(src.read_bytes()).decode("ascii")
                page = page.replace(f'"{rel}"', f'"{uri}"')
                inlined.add(rel)
        (out / "index.html").write_text(page, encoding="utf-8")
        for rel in sorted(used - inlined):
            src = WIKI / rel
            if src.exists():
                (out / rel).parent.mkdir(parents=True, exist_ok=True)
                shutil.copyfile(src, out / rel)
        print(f"one-page site: {len(sections)} sections, {len(used) - len(inlined)} images as files and "
              f"{len(inlined)} icons in the page, written to {out}")
        return used


def strip(s):
    return re.sub(r"§.", "", s or "")


def main():
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    ap.add_argument("--collect", help="the dev client's run folder (run/client) to copy screenshots and data from")
    ap.add_argument("--spa", help="also write the one-page build (for an Artifact) to this folder")
    args = ap.parse_args()
    if args.collect:
        collect(Path(args.collect))
    site = Site()
    site.load()
    site.build()
    if args.spa:
        spa = Spa()
        spa.load()
        spa.build_spa(args.spa)
    return 0


if __name__ == "__main__":
    sys.exit(main())
