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

SCHOOLS = {"embers": "Embers", "sorcery": "Sorcery", "hybrid": "Both arts", "fae": "Fairies", "core": "Core"}
VERSION = "1.11.0"  # the live version this site describes
TWEAKS = "https://eggonomicon.github.io/GTNH_Mods/"  # the server's other wiki, which has the same theme button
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
    "fairies": "Fairies", "flight": "Flight", "materials": "Alloys and materials", "fluids": "Fluids",
    "resources": "Natural resources", "travel": "Travel", "codex": "The Codex",
}


# ---------------------------------------------------------------- collecting the dev client's output

# scenes with one machine in the open: cropped as a block's picture is
ONE_MACHINE = {f"wiki-sorcery-{s}" for s in ("astral-nexus", "celestial-array", "ember-lens", "firmament-ward", "gate-of-worlds",
                                             "generator-mk4", "observatory", "relay", "throne-of-stars", "celestial-altar-scene")}


def collect(run, data_too=True):
    from PIL import Image  # only needed here

    shots = run / "screenshots"
    img_out = WIKI / "images"
    img_out.mkdir(parents=True, exist_ok=True)
    n = 0
    for p in sorted(shots.glob("wiki-*.png")):
        if p.name.startswith(("wiki-codex-page-", "wiki-quest-")):
            continue  # their texts are on the site
        im = Image.open(p).convert("RGB")
        if p.name.startswith("wiki-item-"):
            continue  # the site shows the item's icon and tooltip itself
        if p.name.startswith("wiki-block-") or p.stem in ONE_MACHINE:
            im = crop_scene(im)
        im.save(img_out / (p.stem + ".webp"), "WEBP", quality=82, method=6)
        n += 1
    if not data_too:
        print(f"collected {n} screenshots from {run}")
        return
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
    mx, my = sorted(xs)[len(xs) // 2], sorted(ys)[len(ys) // 2]  # what stands far from the block (a passing mob) doesn't count
    near = [(x, y) for x, y in zip(xs, ys) if abs(x - mx) < w * .22 and abs(y - my) < h * .3]
    xs, ys = sorted(x for x, _ in near), sorted(y for _, y in near)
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


QUEST_GROUPS = {"embers": "Embers", "starlight": "Starlight", "confluence": "Confluence Circles", "alchemy": "Alchemy",
                "automata": "Automata of ember", "automata_sorcery": "Automata of starlight", "gear": "Combined gear",
                "realm": "The Confluence Realm", "realm_sorcery": "The realm's sky", "forgecraft": "Forgecraft",
                "regalia": "Regalia", "fae": "Fairies", "fieldwork": "Fieldwork"}


# ---------------------------------------------------------------- the data dump

CAPTIONS = json.loads((WIKI / "captions.json").read_text(encoding="utf-8"))  # what a picture shows
CIRCUITS = {"Primitive": "ULV", "Basic": "LV", "Good": "MV", "Advanced": "HV", "Data": "EV", "Elite": "IV", "Master": "LuV",
            "Ultimate": "ZPM", "Superconductor": "UV", "Infinite": "UHV", "Bio": "UEV", "Optical": "UIV", "Exotic": "UMV",
            "Cosmic": "UXV"}
FORMS = {"plate": "Plate", "ingot": "Ingot", "nugget": "Nugget", "dust": "Dust", "stick": "Rod", "stickLong": "Long * Rod",
         "screw": "Screw", "bolt": "Bolt", "ring": "Ring", "gem": "", "gearGt": "Gear", "gearGtSmall": "Small * Gear",
         "block": "Block", "pipeSmall": "Small * Pipe", "pipeMedium": "Pipe", "cableGt01": "Cable", "dye": "Dye",
         "toolHeadHammer": "Hammer Head", "toolHeadSaw": "Saw Blade", "toolHeadWrench": "Wrench Tip",
         "craftingToolHard": "", "craftingTool": ""}
ORES = {"plankWood": "Planks", "logWood": "Log", "stickWood": "Stick", "paneGlass": "Glass Pane", "blockGlass": "Glass",
        "blockWool": "Wool", "blockMarbleBricks": "Marble Bricks", "crystalRock": "Rock Crystal", "enderpearl": "Ender Pearl"}


def ore_name(ore):
    """An ore dictionary name as a person would say it: plateBronze is Bronze Plate, circuitGood an MV Circuit."""
    if ore in ORES:
        return ORES[ore]
    if ore.startswith("circuit") and ore[7:] in CIRCUITS:
        return f"{CIRCUITS[ore[7:]]} Circuit"
    words = lambda s: (" ".join(re.findall(r"[A-Z]+(?![a-z])|[A-Z][a-z0-9]*", s)).replace("Space Time", "SpaceTime")
                       .replace("Tungsten Steel", "Tungstensteel").replace("HSSG", "HSS-G"))
    for form in sorted(FORMS, key=len, reverse=True):
        if ore.startswith(form) and ore[len(form):len(form) + 1].isupper():
            before, _, after = FORMS[form].rpartition("*")
            return " ".join(f"{before} {words(ore[len(form):])} {after}".split())
    return re.sub(r"(?<=[a-z0-9])(?=[A-Z])", " ", ore).capitalize()


class Data:
    def __init__(self):
        dump = WIKI / "data" / "dump.json"
        self.dump = json.loads(dump.read_text(encoding="utf-8")) if dump.exists() else {}
        quests = WIKI / "data" / "quests.json"
        self.quests = json.loads(quests.read_text(encoding="utf-8")) if quests.exists() else {}
        self.items = {}
        self.icon_of, self.icon_named = {}, {}  # kinds that differ by more than damage (fairies) have their own icon
        for it in self.dump.get("items", []):
            if it.get("icon"):
                self.icon_of.setdefault((it["id"], it["name"]), it["icon"])
                self.icon_named.setdefault(it["name"], it["icon"])
        for it in self.dump.get("items", []):
            self.items.setdefault(it["id"], []).append(it)
        self.research = {r["id"]: r for r in self.dump.get("research", []) if not r["title"].startswith("valiermagic.")}
        self.recipes = self.dump.get("recipes", {})
        self.lines = json.loads((REPO / "quests" / "lines.json").read_text(encoding="utf-8"))["lines"]
        self.chapter, self.lessons = {}, {}  # quest key -> its file; file -> (line, its quests), as quests/ has them
        for p in sorted((REPO / "quests").glob("*.json")):
            d = json.loads(p.read_text(encoding="utf-8"))
            if "quests" in d:
                self.lessons[p.stem] = (d["quests"][0].get("line", d["line"]), d["quests"])  # 1.11: three groups have a page of their own
                for q in d["quests"]:
                    self.chapter[q["key"]] = p.stem

    def name(self, ref):
        if isinstance(ref, dict):
            return ref.get("name") or ref.get("id") or ref.get("fluid", "?")
        if isinstance(ref, str) and ref.startswith("ore:"):
            return ore_name(ref[4:])
        return str(ref)

    def made(self, item_id, damages=None):
        out = []
        for kind, recipes in self.recipes.items():
            for r in recipes:
                outs = r.get("out")
                outs = outs if isinstance(outs, list) else [outs]
                if any(isinstance(o, dict) and o.get("id") == item_id
                       and (damages is None or o.get("damage", 0) in damages) for o in outs):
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

THEME = WIKI / "theme"
MENU = [("Start here", [("index.html", "Home"), ("guides.html", "Guides"), ("quests.html", "Quests")]),
        ("Pages", [("schools.html", "By school"), ("ages.html", "By age"), ("systems.html", "By system")]),
        ("Look it up", [("items.html", "All items"), ("research.html", "The Codex")])]


def page_html(title, body, root, active="", crumb="", text=""):
    menu = "".join(f"<h4>{h}</h4><ul>" + "".join(
        f'<li><a href="{root}{u}"{" class=on" if u == active else ""}>{t}</a></li>' for u, t in links) + "</ul>"
        for h, links in MENU)
    menu += f'<h4>Elsewhere</h4><ul><li><a href="{TWEAKS}">Machines and pipes</a></li></ul>'
    body = re.sub(r"<table>.*?</table>", lambda m: f'<div class="wide">{m.group(0)}</div>', body, flags=re.S)
    text = html.escape(re.sub(r"\s+", " ", text)[:150], quote=True)
    return f"""<!doctype html><html lang="en"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1"><title>{html.escape(title)} · Valier Magic Wiki</title>
<meta name="description" content="{text}"><link rel="icon" href="{root}icons/{BRAND}">
<script>try{{var t=localStorage.getItem("valier-theme");if(t)document.documentElement.dataset.theme=t}}catch(e){{}}</script>
<link rel="stylesheet" href="{root}style.css"></head><body>
<header><a class="brand" href="{root}index.html"><img src="{root}icons/{BRAND}" width="30" height="30" alt="">Valier Magic</a>
<div class="search"><input id="q" type="search" placeholder="Search machines, items, quests" aria-label="Search" autocomplete="off">
<div id="hits" hidden></div></div><button id="theme" type="button" hidden></button></header>
<div class="cols"><details class="side" id="side"><summary>Menu</summary><nav>{menu}</nav></details>
<main>{f'<div class="crumb">{crumb}</div>' if crumb else ""}<h1>{html.escape(title)}</h1>
{body}</main></div><footer>Valier Magic {VERSION} for GT New Horizons 2.9.2. Embers art from Embers Rekindled (MIT); Astral Sorcery art and
code under GPLv3. Not an official GTNH or Mojang page.</footer>
<script>var ROOT="{root}";</script><script src="{root}search.js"></script><script src="{root}app.js"></script></body></html>
"""


BRAND = "crystal_ember_0.png"


class Site:
    def __init__(self):
        self.data = Data()
        self.pages = []   # dicts: kind, path, meta, body, url
        self.home_of = {}  # an item's page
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
        icon = ref.get("icon") or self.data.icon_of.get((ref["id"], ref.get("name"))) or \
            f"icons/{ref['id'][12:]}_{ref.get('damage', 0)}.png"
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
        name = html.escape(self.data.name(ref))
        to = self.where(ref)
        name = f'<a href="{root}{to}">{name}</a>' if to else name
        return f'<span class="ing">{self.icon(ref, root)} {count}{mb}{name}</span>'

    def where(self, ref):
        """The page of one of our own items (its row in the item list when it has no page), or None."""
        item_id = ref.get("id", "") if isinstance(ref, dict) else ""
        if item_id not in self.data.items:
            return None
        page = self.page_for(item_id)
        return page["url"] if page else f"items.html#{item_id[12:]}"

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
                title = html.escape(self.data.name(ref), quote=True) if ref is not None else ""
                pic = self.icon(ref, root) if isinstance(ref, dict) else ""
                inner = pic or (f"<small>{title}</small>" if title else "")
                to = self.where(ref)
                cells.append(f'<a href="{root}{to}" title="{title}">{inner}</a>' if to else
                             f'<div title="{title}">{inner}</div>')
            need = {}
            for ref in ins:
                ref = (ref[0] if ref else None) if isinstance(ref, list) else ref
                if ref is not None:
                    n = self.data.name(ref)
                    need[n] = [need.get(n, [0])[0] + 1, ref]
            words = ", ".join((f"{n} × " if n > 1 else "") + self.ing({**r2, "count": 1} if isinstance(r2, dict) else r2,
                                                                       root) for n, r2 in need.values())
            return (f'<div class="card craft"><div class="grid">{"".join(cells)}</div><div>'
                    f'<strong>{self.ing(r.get("out"), root)}</strong><p class="how">{words}</p>'
                    f'<small class="dim">{r.get("kind")} crafting</small></div></div>')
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
            item_id, _, span = item_id.partition("@")  # "id@4-17": only those kinds of it, all of them
            damages = range(int(span.split("-")[0]), int(span.split("-")[1]) + 1) if span else None
            kinds = self.data.items.get(item_id, [])
            for it in kinds[:4] if damages is None else [k for k in kinds if k["damage"] in damages]:
                tip = "\n".join(it.get("tooltip", [])[1:8])
                out.append(f'<div class="card item">{self.icon(it, root, 48)}<div><strong>{html.escape(it["name"])}</strong>'
                           f' <small><code>{html.escape(it["id"])}:{it["damage"]}</code></small>'
                           f'<div class="tip">{html.escape(tip)}</div></div></div>')
            made = self.data.made(item_id, damages)
            if made:
                out.append("<h3>Recipes</h3>" + "".join(
                    self.recipe_html(k, r, root) for k, r in (made[:8] if damages is None else made)))
            used = self.data.used(item_id)
            if used:
                out.append(f"<details><summary>Used in {len(used)} recipes</summary>" +
                           "".join(self.recipe_html(k, r, root) for k, r in used[:12]) + "</details>")
        return "\n".join(out)

    def researches(self, page):
        """The Codex entries of a page: the one it names, then those shown by an item of the page."""
        named = [r for r in as_list(page["meta"].get("codex")) if r in self.data.research]
        return named + [r["id"] for r in self.data.research.values() if r["id"] not in named
                        and self.page_for((r.get("icon") or {}).get("id")) is page][:5]

    def quests_of(self, page):
        """The quests of a page: those it names, then those shown by an item of the page."""
        named = as_list(page["meta"].get("quests"))
        return named + [q["key"] for f, (_, qs) in self.data.lessons.items() if f != "fieldwork" for q in qs
                        if q["key"] not in named and self.page_for((q.get("icon") or {}).get("id")) is page]

    def research_html(self, rids, root):
        cards = "".join(self.research_card(self.data.research[r]) for r in rids)
        return f'<h2 id="codex">In the Codex</h2>{cards}' if cards else ""

    def research_card(self, r):
        return (f'<div class="card"><strong>{html.escape(r["title"])}</strong> '
                f'<small class="dim">{html.escape(r["tabTitle"])} tab</small>{self.research_text(r)}</div>')

    def research_text(self, r):
        """A research's own words, as the book has them (its recipe spreads are the recipes of this site)."""
        out = []
        for p in r.get("pages", []):
            for part in strip(p.get("text") or "").replace("\\n", "\n").split("\n"):
                part = part.strip()
                if part.startswith("valiermagic."):
                    continue  # a page the game has no text for
                if part.startswith("## "):
                    out.append(f"<h4>{html.escape(part[3:])}</h4>")
                elif part:
                    out.append(f"<p>{html.escape(part)}</p>")
        return "".join(out)

    def quest_html(self, keys, root):
        out = []
        for key in keys:
            q = self.quest_by_key(key)
            if q:
                out.append(f'<li><a href="{root}{self.quest_url(key)}">{html.escape(q["name"])}</a></li>')
        return "<h2>Quests</h2><ul>" + "".join(out) + "</ul>" if out else ""

    def quest_url(self, key):
        return f"quests/{self.data.chapter[key]}.html#{key}" if key in self.data.chapter else "quests.html"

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
            stem = Path(s).stem
            if (WIKI / "images" / f"{stem}.webp").exists():
                words = CAPTIONS.get(stem)
                alt = html.escape(words or re.sub(r"^wiki-[a-z]+-|\d+-", "", stem).replace("_", " ").replace("-", " ").capitalize())
                figs.append(f'<figure><a href="{root}images/{stem}.webp"><img src="{root}images/{stem}.webp" alt="{alt}" '
                            f'loading="lazy"></a>' + (f"<figcaption>{alt}</figcaption>" if words else "") + "</figure>")
        return '<div class="shots">' + "".join(figs) + "</div>" if figs else ""

    # ---- writing

    def write(self, rel, title, body, active="", crumb="", text=""):
        depth = rel.count("/")
        root = "../" * depth
        out = SITE / rel
        out.parent.mkdir(parents=True, exist_ok=True)
        out.write_text(page_html(title, body(root) if callable(body) else body, root, active, crumb.replace("@", root), text),
                       encoding="utf-8", newline="\n")

    def tags(self, meta, root):
        t = []
        if meta.get("school") in SCHOOLS:
            t.append(f'<a href="{root}schools.html#{meta["school"]}">{SCHOOLS[meta["school"]]}</a>')
        for a in as_list(meta.get("ages")):
            t.append(f'<a href="{root}ages.html#{a}">{AGE_NAMES.get(a, a)}</a>')
        for s in as_list(meta.get("systems")):
            t.append(f'<a href="{root}systems.html#{s}">{SYSTEMS.get(s, s)}</a>')
        return '<div class="tags">' + "".join(t) + "</div>"

    def build(self):
        if SITE.exists():
            shutil.rmtree(SITE)
        SITE.mkdir(parents=True)
        for sub in ("images", "icons"):
            if (WIKI / sub).is_dir():
                shutil.copytree(WIKI / sub, SITE / sub)
        for name in ("style.css", "app.js"):
            shutil.copyfile(THEME / name, SITE / name)
        for pg in self.pages:
            meta, url = pg["meta"], pg["url"]
            title = meta.get("title", pg["src"].stem)

            def body(root, pg=pg, meta=meta):
                link = lambda u: (root + u[1:]) if u.startswith("/") else u
                text = markdown(pg["body"], link)
                text = re.sub(r"\{\{([^}]+)\}\}", lambda m: f'<img class="icon" src="{root}{self.data.icon_named[m.group(1)]}" '
                              f'alt="" width="32" height="32">', text)  # {{Item Name}}: that item's icon
                parts = [self.tags(meta, root), self.shots_html(as_list(meta.get("shots"))[:1], root), text]
                parts.append(self.shots_html(as_list(meta.get("shots"))[1:], root))
                items = as_list(meta.get("items"))
                if items:
                    parts.append("<h2>Items and recipes</h2>" + self.items_html(items, root))
                parts.append(self.research_html(self.researches(pg), root))
                parts.append(self.quest_html(self.quests_of(pg), root))
                return "\n".join(p for p in parts if p)

            guide = pg["kind"] == "guide"
            crumb = ('<a href="@index.html">Home</a> › ' + (
                '<a href="@guides.html">Guides</a>' if guide else
                f'<a href="@schools.html#{meta["school"]}">{SCHOOLS[meta["school"]]}</a>'))
            self.write(url, title, body, "guides.html" if guide else "schools.html", crumb,
                       re.sub(r"\[([^\]]+)\]\([^)]+\)|[*`#]", r"\1", pg["body"].strip()))
            # every word of the page, once, so a name that only stands in its text is found too
            keys = " ".join(dict.fromkeys(re.findall(r"[a-z][a-z'-]{2,}", re.sub(r"\]\([^)]*\)", " ", pg["body"]).lower())))
            self.search.append({"t": title, "u": url, "g": "Guide" if pg["kind"] == "guide" else SCHOOLS.get(
                meta.get("school"), ""), "k": keys})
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
        self.quest_pages()
        for it_list in self.data.items.values():
            for it in it_list[:1]:
                self.search.append({"t": it["name"], "u": f"items.html#{it['id'][12:]}", "g": "Item",
                                    "k": " ".join(it.get("tooltip", []))[:200].lower()})

    def quest_pages(self):
        """The quest book: an index, and a page for each group of a chapter with every quest's own text."""
        def index(root):
            out = []
            for line in self.data.lines:
                groups = [(f, qs) for f, (key, qs) in self.data.lessons.items() if key == line["key"]]
                if not groups:
                    continue
                out.append(f'<h2 id="{line["key"]}">{html.escape(line["name"])}</h2><p>{html.escape(strip(line["desc"]))}</p>')
                for f, qs in sorted(groups, key=lambda g: list(QUEST_GROUPS).index(g[0])):
                    out.append(f'<h3><a href="{root}quests/{f}.html">{QUEST_GROUPS[f]}</a> <small class="dim">{len(qs)} '
                               f'quests</small></h3><ul class="list">' + "".join(
                                   f'<li><a href="{root}quests/{f}.html#{q["key"]}">{html.escape(strip(q["name"]))}</a></li>'
                                   for q in qs) + "</ul>")
            return "".join(out)

        self.write("quests.html", "The quest book", index, "quests.html", '<a href="@index.html">Home</a>')
        names = {q["key"]: strip(q["name"]) for _, qs in self.data.lessons.values() for q in qs}
        for f, (key, qs) in self.data.lessons.items():
            def body(root, f=f, qs=qs):
                out = [f'<p>{len(qs)} quests. New to the book? See <a href="{root}guides/quests.html">The quest line</a>.</p>']
                for q in qs:
                    out.append(f'<section class="quest" id="{q["key"]}"><h3>{html.escape(names[q["key"]])}</h3>'
                               + self.quest_text(q["desc"]))
                    after = [r if isinstance(r, str) else r.get("key", "") for r in q.get("requires", [])]
                    after = [f'<a href="{root}{self.quest_url(r)}">{html.escape(names[r])}</a>' for r in after if r in names]
                    if after:
                        out.append('<p class="how">After ' + ", ".join(after) + "</p>")
                    out.append("</section>")
                return "".join(out)
            line = next(x["name"] for x in self.data.lines if x["key"] == key)
            self.write(f"quests/{f}.html", QUEST_GROUPS[f], body, "quests.html",
                       f'<a href="@index.html">Home</a> › <a href="@quests.html#{key}">{html.escape(line)}</a>')
            for q in qs:
                self.search.append({"t": names[q["key"]], "u": f'quests/{f}.html#{q["key"]}', "g": "Quest", "k": ""})

    @staticmethod
    def quest_text(desc):
        """A quest's text: paragraphs, its numbered steps as a list, and its yellow labels in bold."""
        lines = [x.strip() for x in desc.replace("\\n", "\n").split("\n")]
        out, steps = [], []
        for x in lines + [""]:
            m = re.match(r"(?:§.)*(\d+)\.(?:§.)*\s*(.*)", x)
            if m:
                steps.append(html.escape(strip(m.group(2))))
                continue
            if steps:
                out.append("<ol>" + "".join(f"<li>{s}</li>" for s in steps) + "</ol>")
                steps = []
            if x:
                m = re.match(r"((?:§[0-9a-fl])+)([^§]{1,40})§r\s*(.*)", x)
                out.append(f"<p><strong>{html.escape(m.group(2))}</strong> {html.escape(strip(m.group(3)))}</p>" if m
                           else f"<p>{html.escape(strip(x))}</p>")
        return "".join(out)

    def page_for(self, item_id):
        if not self.home_of:
            for p in self.pages:
                # "covers": more items this page is about, linked to it but without a card of their own
                for i in as_list(p["meta"].get("items")) + as_list(p["meta"].get("covers")):
                    self.home_of.setdefault(i.partition("@")[0], p)
        return self.home_of.get(item_id)

    def all_items(self, root):
        rows = []
        for item_id, its in sorted(self.data.items.items(), key=lambda kv: kv[1][0]["name"].lower()):
            if re.search(r"_edge$|_double_slab$", item_id):
                continue  # the outer blocks of a big machine: the machine places them itself
            it = its[0]
            page = self.page_for(item_id)
            name = html.escape(it["name"]) + (f" (+{len(its) - 1} kinds)" if len(its) > 1 else "")
            link = f'<a href="{root}{page["url"]}">{name}</a>' if page else name
            tip = html.escape(" · ".join(it.get("tooltip", [])[1:3]))
            rows.append(f'<tr id="{item_id[12:]}"><td>{self.icon(it, root)}</td><td>{link}</td><td class="tip">{tip}'
                        f'</td></tr>')
        return '<input class="filter" type="search" placeholder="Filter the list" aria-label="Filter the list">' \
            '<div id="items"><table><thead><tr><th></th><th>Item</th><th>Notes</th></tr></thead><tbody>' + "".join(rows) + \
            "</tbody></table></div>"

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
                figs = self.research_text(r)
                title = html.escape(r["title"])
                items.append(f'<li id="{r["id"]}"><details><summary>{title}</summary>{figs}</details></li>' if figs
                             else f'<li id="{r["id"]}">{title}</li>')
            out.append("<ul class=research>" + "".join(items) + "</ul>")
        return "".join(out)


def strip(s):
    return re.sub(r"§.", "", s or "")


def main():
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    ap.add_argument("--collect", help="the dev client's run folder (run/client) to copy screenshots and data from")
    ap.add_argument("--shots", action="append", default=[], help="a run folder to copy screenshots alone from")
    args = ap.parse_args()
    if args.collect:
        collect(Path(args.collect))
    for run in args.shots:
        collect(Path(run), data_too=False)
    site = Site()
    site.load()
    site.build()
    return 0


if __name__ == "__main__":
    sys.exit(main())
