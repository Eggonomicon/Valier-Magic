"""Draws the forged tools' and parts' sprites (original art, made by this script), in the layered, material-tinted
style the user asked for: each part is a grey sprite with a dark outline and shading across it (light where it faces
the top left, dark toward the bottom right), so the game's tint by the part's material colour shades it. Overlays (a
white shine on the head, sockets, Reinforced bands, a core spark, starlit sparks) are drawn in their own colours and
not tinted, except the starlit sparks, which take the trait's colour.

The tools' parts are built in the tool's own axes: u = x - y runs along the handle (bottom left to top right) and
v = x + y across it (15/16 is the handle's middle). The tint is ForgedMaterials.renderColour: the GregTech colour
lifted toward full brightness (tint_lift below mirrors it for the preview).

  python -I tools/gen_forged_sprites.py [--preview <png>] [--no-write]

Writes src/main/resources/assets/valiermagic/textures/items/embers/forged/{tool_*,part_*,overlay_*}.png (16 x 16).
Pillow only.
"""

import argparse
import colorsys
import sys
from pathlib import Path

from PIL import Image

REPO = Path(__file__).resolve().parent.parent
OUT = REPO / "src" / "main" / "resources" / "assets" / "valiermagic" / "textures" / "items" / "embers" / "forged"

# shades of grey the tint multiplies: outline, dark, mid, light, highlight
OUTLINE, DARK, MID, LIGHT, HIGH = 34, 132, 196, 232, 255
SHINE = (255, 255, 255, 255)


def grid(rows):
    rows = [r.ljust(16, ".")[:16] for r in rows] + ["." * 16] * (16 - len(rows))
    return rows[:16]


def mask(pred):
    """16 rows from a predicate of (x, y, u, v)."""
    return ["".join("#" if pred(x, y, x - y, x + y) else "." for x in range(16)) for y in range(16)]


def cells(rows):
    return {(x, y) for y, r in enumerate(grid(rows)) for x, c in enumerate(r) if c in "#+-"}


def bevel(rows, outline=True):
    """A grey RGBA sprite from a mask ('#' body, '+' forced highlight, '-' forced dark, '.' empty): shaded along the
    light's diagonal (top left to bottom right), its lit edges light, its far edges dark, with a dark outline."""
    rows = grid(rows)
    body = cells(rows)
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for (x, y) in body:
        a = 0
        while (x - a - 1, y - a - 1) in body:
            a += 1
        b = 0
        while (x + b + 1, y + b + 1) in body:
            b += 1
        g = DARK + (LIGHT - DARK) * (b + 0.5) / (a + b + 1.0)
        up, left = (x, y - 1) in body, (x - 1, y) in body
        down, right = (x, y + 1) in body, (x + 1, y) in body
        if not up and not left:
            g = HIGH
        elif not up or not left:
            g = max(g, LIGHT)
        elif not down and not right:
            g = min(g, DARK - 14)
        elif not down or not right:
            g = min(g, DARK)
        c = rows[y][x]
        if c == "+":
            g = HIGH
        elif c == "-":
            g = DARK
        g = int(round(g))
        im.putpixel((x, y), (g, g, g, 255))
    if outline:
        for y in range(16):
            for x in range(16):
                if (x, y) not in body and any((x + dx, y + dy) in body for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                    im.putpixel((x, y), (OUTLINE, OUTLINE, OUTLINE, 255))
    return im


# ---- the tool's parts (handle bottom left, head top right, as Minecraft draws tools)

def _handle(x, y, u, v):
    return v in (15, 16) and -13 <= u <= 4


def _binding(x, y, u, v):
    return 14 <= v <= 17 and 2 <= u <= 4


def _pickaxe(x, y, u, v):
    # a crescent across the handle's top, its arms bending back toward the handle
    d = v - 15.5
    if abs(d) > 11:
        return False
    mid = 8.6 - 0.055 * d * d
    return mid - 1.6 <= u <= mid + 1.6


def _axe(x, y, u, v):
    # a wedge square to the handle: the poll by the handle's top, widening to the edge on the upper left
    d = v - 15.5
    if d > 2.5 or d < -7.5:
        return False
    a = max(0.0, -d)
    half = 2.4 + 0.22 * a
    if d < -6.5:  # the edge row, a touch shorter: a curved edge
        half -= 0.8
    return abs(u - 7.5) <= half


def _shovel(x, y, u, v):
    # a spade: straight sides, a point at the top
    d = abs(v - 15.5)
    if u < 3 or u > 13.4:
        return False
    if u < 5:
        return d <= 1.6  # the neck
    w = 4.0 if u <= 9.5 else 4.0 * (13.4 - u) / 3.9
    return d <= w


def _hammer(x, y, u, v):
    d = abs(v - 15.5)
    if not (4 <= u <= 10 and d <= 7.5):
        return False
    return not (d > 6.5 and u in (4, 10))


def _excavator(x, y, u, v):
    return ((u - 8.5) / 5.0) ** 2 + ((v - 15.5) / 5.4) ** 2 <= 1.0 and u >= 4


def _blade(x, y, u, v):
    return (14 <= v <= 17 and -5 <= u <= 11) or (15 <= v <= 16 and u == 12) or (v == 15 and u == 13)


def _guard(x, y, u, v):
    return u in (-7, -6) and 10 <= v <= 21


def _grip(x, y, u, v):
    return (v in (15, 16) and -11 <= u <= -8) or (-14 <= u <= -12 and 14 <= v <= 17)


HANDLE = mask(_handle)
BINDING = mask(_binding)
HEADS = {"pickaxe": mask(_pickaxe), "axe": mask(_axe), "shovel": mask(_shovel), "hammer": mask(_hammer),
         "excavator": mask(_excavator)}
SWORD_BLADE = mask(_blade)
SWORD_GUARD = mask(_guard)
SWORD_GRIP = mask(_grip)


def broken(head):
    """The head with its outer third knocked out (farthest from the handle's top)."""
    rows = [list(r) for r in grid(head)]
    body = sorted(cells(head), key=lambda p: -((p[0] - 9) ** 2 + (p[1] - 6) ** 2))
    for (x, y) in body[: max(1, len(body) // 3)]:
        rows[y][x] = "."
    return ["".join(r) for r in rows]


# ---- overlays, in their own colours

def overlay(pixels):
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for (x, y), c in pixels.items():
        if 0 <= x < 16 and 0 <= y < 16:
            im.putpixel((x, y), c)
    return im


def uv(u, v):
    """The pixel at u, v (they must have the same parity)."""
    return (u + v) // 2, (v - u) // 2


def shine(rows, n=3):
    """A white shine on the head: up to n of its cells facing the light (nothing above or left), nearest its middle."""
    body = cells(rows)
    if not body:
        return overlay({})
    cx = sum(x for x, _ in body) / len(body)
    cy = sum(y for _, y in body) / len(body)
    lit = [(x, y) for (x, y) in body if (x, y - 1) not in body and (x - 1, y) not in body]
    lit.sort(key=lambda p: ((p[0] - cx) ** 2 + (p[1] - cy) ** 2, p))
    return overlay({p: SHINE for p in lit[:n]})


SPARKS = [(220, 235, 255, 255), (180, 210, 255, 230), (230, 240, 255, 200), (160, 200, 255, 180)]


def starlit(rows):
    """Four cold sparks spread over the head (white; the game tints them by the trait's colour)."""
    import math
    body = sorted(cells(rows))
    if not body:
        return overlay({})
    cx = sum(x for x, _ in body) / len(body)
    cy = sum(y for _, y in body) / len(body)
    far = max(math.hypot(x - cx, y - cy) for x, y in body)
    ring = [p for p in body if math.hypot(p[0] - cx, p[1] - cy) >= far * 0.45]
    ring.sort(key=lambda p: math.atan2(p[1] - cy, p[0] - cx))
    picks = [ring[int(i * len(ring) / 4)] for i in range(4)] if len(ring) >= 4 else ring
    return overlay({p: SPARKS[i % 4] for i, p in enumerate(picks)})


STEEL, STEEL_D = (205, 210, 220, 255), (90, 95, 110, 255)
GOLD, GOLD_L = (255, 205, 80, 255), (255, 230, 140, 255)


def band(u0):
    """A steel band across the handle (or blade) at u0 and u0 + 1."""
    px = {}
    for u in (u0, u0 + 1):
        for v in range(14, 18):
            if (u + v) % 2 == 0:
                px[uv(u, v)] = STEEL if v <= 15 else STEEL_D
    return px


def reinforced(level, sword=False):
    """One band per Reinforced level: round the handle below the binding, or across a sword's blade by its guard."""
    px = {}
    starts = (-5, -3, -1) if sword else (0, -3, -6)
    for i in range(level):
        px.update(band(starts[i]))
    return overlay(px)


TOOL_PIPS = [(4, 11), (3, 12), (2, 13), (1, 14), (4, 12), (3, 13), (2, 14), (0, 15)]
SWORD_PIPS = [(3, 12), (2, 13), (1, 14), (4, 12), (3, 13), (2, 14), (1, 13), (2, 15)]


def sockets(n, sword=False):
    """Gold pips down the handle (a sword's grip and pommel): one per socketed gem or augment."""
    spots = SWORD_PIPS if sword else TOOL_PIPS
    return overlay({spots[i]: (GOLD if i % 2 == 0 else GOLD_L) for i in range(min(n, len(spots)))})


def core_spark(sword=False):
    """A glowing ember at the binding (a sword's guard): the tool carries a core."""
    if sword:
        return overlay({(4, 11): (255, 220, 120, 255), (5, 11): (255, 150, 40, 255), (4, 10): (255, 190, 80, 220),
                        (5, 12): (200, 80, 20, 220)})
    return overlay({(9, 6): (255, 220, 120, 255), (10, 6): (255, 150, 40, 255), (9, 5): (255, 190, 80, 220),
                    (10, 7): (200, 80, 20, 220)})


def starlit_generic():
    """The parts' starlit sparks (a part sprite fills the middle of the icon)."""
    return overlay({(4, 2): (220, 235, 255, 255), (12, 4): (180, 210, 255, 230), (11, 11): (230, 240, 255, 200),
                    (6, 9): (160, 200, 255, 180)})


def blank():
    return overlay({})


# ---- part items: bigger, centred

PART_HEADS = {
    "pickaxe": [
        "................",
        "....######......",
        "..##++++++###...",
        ".##.......####..",
        ".#..........###.",
        "............###.",
        ".............##.",
        ".............##.",
        "..............#.",
    ],
    "axe": [
        "................",
        ".....####.......",
        "....##+++##.....",
        "...##+######....",
        "...#########....",
        "....########....",
        ".....######.....",
        "......####......",
        ".......##.......",
    ],
    "shovel": [
        "................",
        "......####......",
        ".....#++###.....",
        "....#+######....",
        "....########....",
        "....########....",
        ".....######.....",
        "......####......",
        ".......##.......",
    ],
    "sword": [
        ".............##.",
        "............#+##",
        "...........#+##.",
        "..........#+##..",
        ".........#+##...",
        "........#+##....",
        ".......#+##.....",
        "......#+##......",
        ".....#+##.......",
        "....#+##........",
        "...####.........",
        "..##-...........",
        "..#-............",
    ],
    "hammer": [
        "................",
        "...##########...",
        "..##++++++++##..",
        "..#+#########-..",
        "..############..",
        "...##########...",
        "................",
    ],
    "excavator": [
        "................",
        "....########....",
        "...##++++#####..",
        "..##+#########..",
        "..############..",
        "..############..",
        "...##########...",
        "....########....",
        "......####......",
    ],
}

PART_BINDING = [
    "................",
    "................",
    "................",
    "................",
    ".....######.....",
    "....##++++##....",
    "...##......##...",
    "...#........#...",
    "...##......##...",
    "....##----##....",
    ".....######.....",
]

PART_HANDLE = [
    "..............#.",
    ".............#+#",
    "............#+#.",
    "...........#+#..",
    "..........#+#...",
    ".........#+#....",
    "........#+#.....",
    ".......#+#......",
    "......#+#.......",
    ".....#+#........",
    "....#+#.........",
    "...#+#..........",
    "..#+#...........",
    ".###............",
    ".##.............",
]


def build():
    out = {}
    out["tool_handle"] = bevel(HANDLE)
    out["tool_binding"] = bevel(BINDING)
    heads = dict(HEADS)
    heads["sword"] = SWORD_BLADE
    for k, rows in heads.items():
        name = "tool_sword_blade" if k == "sword" else f"tool_{k}_head"
        out[name] = bevel(rows)
        out[name + "_broken"] = bevel(broken(rows))
        out[f"overlay_shine_{k}"] = shine(rows)
        out[f"overlay_shine_{k}_broken"] = shine(broken(rows))
        out[f"overlay_starlit_{k}"] = starlit(rows)
    out["tool_sword_guard"] = bevel(SWORD_GUARD)
    out["tool_sword_grip"] = bevel(SWORD_GRIP)
    for sword, pre in ((False, "overlay_"), (True, "overlay_sword_")):
        for lv in (1, 2, 3):
            out[f"{pre}reinforced_{lv}"] = reinforced(lv, sword)
        for n in range(1, 9):
            out[f"{pre}sockets_{n}"] = sockets(n, sword)
        out[f"{pre}core"] = core_spark(sword)
    out["overlay_starlit"] = starlit_generic()
    out["overlay_blank"] = blank()
    for k, rows in PART_HEADS.items():
        out[f"part_head_{k}"] = bevel(rows)
    out["part_binding"] = bevel(PART_BINDING)
    out["part_handle"] = bevel(PART_HANDLE)
    return out


# ---- the preview: tinted as the game tints them

def tint_lift(rgb, target=235, most=1.4, sat=1.12):
    """Mirrors ForgedMaterials.renderColour: a dark colour brought toward `target` (at most x`most`), its hue kept,
    a coloured metal a little more saturated."""
    r, g, b = rgb
    m = max(r, g, b, 1)
    f = min(most, max(1.0, target / m))
    r, g, b = min(255, r * f), min(255, g * f), min(255, b * f)
    h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
    if s > 0.12:
        s = min(1.0, s * sat)
    r, g, b = colorsys.hsv_to_rgb(h, s, v)
    return int(round(r * 255)), int(round(g * 255)), int(round(b * 255))


def tint(im, rgb):
    r, g, b = rgb
    t = Image.new("RGBA", im.size)
    for y in range(16):
        for x in range(16):
            p = im.getpixel((x, y))
            if p[3]:
                t.putpixel((x, y), (p[0] * r // 255, p[1] * g // 255, p[2] * b // 255, p[3]))
    return t


# GregTech's colours (Materials.mRGBa; Dawnstone and Sunsteel from MagicMaterial); wood as ForgedMaterials paints it
GT = {"Bronze": (255, 128, 0), "Iron": (200, 200, 200), "Steel": (128, 128, 128), "Dawnstone": (166, 120, 60),
      "StainlessSteel": (200, 200, 220), "Titanium": (220, 160, 240), "TungstenSteel": (100, 100, 160),
      "Sunsteel": (255, 196, 92)}
WOOD = (150, 108, 62)


def tool(sprites, kind, mat, dressed=False, broke=False):
    """A tool composed as ItemForgedTool draws it."""
    rgb = tint_lift(GT[mat])
    sword = kind == "sword"
    if sword:
        layers = [tint(sprites["tool_sword_grip"], WOOD), tint(sprites["tool_sword_guard"], rgb),
                  tint(sprites["tool_sword_blade" + ("_broken" if broke else "")], rgb)]
    else:
        layers = [tint(sprites["tool_handle"], WOOD), tint(sprites["tool_binding"], rgb),
                  tint(sprites[f"tool_{kind}_head" + ("_broken" if broke else "")], rgb)]
    layers.append(sprites[f"overlay_shine_{kind}" + ("_broken" if broke else "")])
    if dressed:
        pre = "overlay_sword_" if sword else "overlay_"
        layers += [sprites[pre + "core"], sprites[pre + "reinforced_3"], sprites[pre + "sockets_3"],
                   sprites[f"overlay_starlit_{kind}"]]
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for layer in layers:
        im.alpha_composite(layer)
    return im


def preview(sprites, path):
    """A sheet on the inventory's grey: each tool kind in eight metals, broken, dressed (Reinforced III, 3 sockets,
    a core, starlit); then the Dawnstone parts."""
    kinds = ["pickaxe", "axe", "shovel", "sword", "hammer", "excavator"]
    mats = list(GT)
    cell = 16 * 4 + 8
    sheet = Image.new("RGBA", (cell * (len(mats) + 2), cell * (len(kinds) + 1)), (139, 139, 139, 255))
    for r, k in enumerate(kinds):
        row = [tool(sprites, k, m) for m in mats]
        row += [tool(sprites, k, "Dawnstone", broke=True), tool(sprites, k, "Dawnstone", dressed=True)]
        for c, im in enumerate(row):
            sheet.alpha_composite(im.resize((64, 64), Image.NEAREST), (c * cell + 4, r * cell + 4))
    parts = ["part_head_pickaxe", "part_head_axe", "part_head_shovel", "part_head_sword", "part_head_hammer",
             "part_head_excavator", "part_binding", "part_handle"]
    for i, p in enumerate(parts):
        im = tint(sprites[p], tint_lift(GT["Dawnstone"]))
        sheet.alpha_composite(im.resize((64, 64), Image.NEAREST), (i * cell + 4, len(kinds) * cell + 4))
    sheet.save(path)
    print("preview", path)


def main():
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    ap.add_argument("--preview", help="also write a preview sheet here")
    ap.add_argument("--no-write", action="store_true", help="only the preview")
    args = ap.parse_args()
    sprites = build()
    if not args.no_write:
        OUT.mkdir(parents=True, exist_ok=True)
        for name, im in sprites.items():
            im.save(OUT / f"{name}.png")
        print(f"wrote {len(sprites)} sprites to {OUT}")
    if args.preview:
        preview(sprites, args.preview)
    return 0


if __name__ == "__main__":
    sys.exit(main())
