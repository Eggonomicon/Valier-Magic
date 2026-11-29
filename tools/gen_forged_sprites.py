"""Draws the forged tools' and parts' sprites (original art, made by this script), in the layered, material-tinted
style the user asked for: each part is a grey sprite with an outline and a bevel (light top-left, dark bottom-right),
so the game's tint by the part's material colour gives it shading. Overlays (sockets, Reinforced bands, a core spark,
a starlit glint, a broken head) are drawn in their own colours and not tinted.

  python -I tools/gen_forged_sprites.py [--preview <png>]

Writes src/main/resources/assets/valiermagic/textures/items/embers/forged/{tool_*,part_*,overlay_*}.png (16 x 16).
Pillow only.
"""

import argparse
import sys
from pathlib import Path

from PIL import Image

REPO = Path(__file__).resolve().parent.parent
OUT = REPO / "src" / "main" / "resources" / "assets" / "valiermagic" / "textures" / "items" / "embers" / "forged"

# shades of grey the tint multiplies: outline, dark, mid, light, highlight
OUTLINE, DARK, MID, LIGHT, HIGH = 40, 112, 168, 210, 245


def grid(rows):
    rows = [r.ljust(16, ".")[:16] for r in rows] + ["." * 16] * (16 - len(rows))
    return rows[:16]


def bevel(rows, outline=True, highlight=None):
    """A grey RGBA sprite from a mask ('#' body, '+' forced highlight, '-' forced dark, '.' empty)."""
    rows = grid(rows)
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    body = {(x, y) for y, r in enumerate(rows) for x, c in enumerate(r) if c in "#+-"}

    def inside(x, y):
        return (x, y) in body

    for (x, y) in body:
        c = rows[y][x]
        up, left = inside(x, y - 1), inside(x - 1, y)
        down, right = inside(x, y + 1), inside(x + 1, y)
        if c == "+":
            g = HIGH
        elif c == "-":
            g = DARK
        elif not up or not left:
            g = LIGHT
        elif not down or not right:
            g = DARK
        else:
            g = MID
        im.putpixel((x, y), (g, g, g, 255))
    if outline:
        for y in range(16):
            for x in range(16):
                if (x, y) in body:
                    continue
                if any((x + dx, y + dy) in body for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                    im.putpixel((x, y), (OUTLINE, OUTLINE, OUTLINE, 255))
    return im


# ---- the tool's layers (head top right, handle bottom left, as Minecraft draws tools)

HANDLE = [
    "................",
    "................",
    "................",
    "................",
    "................",
    "................",
    "................",
    "........##......",
    ".......##.......",
    "......#+#.......",
    ".....#+#........",
    "....#+#.........",
    "...#+#..........",
    "..#+#...........",
    ".##-............",
    ".#-.............",
]

BINDING = [
    "................",
    "................",
    "................",
    "................",
    "................",
    "........#.......",
    ".......###......",
    "......##+##.....",
    ".......###......",
    "........#.......",
]

HEADS = {
    "pickaxe": [
        "...####.........",
        "..##+++##.......",
        ".##.....###.....",
        ".#.......###....",
        "..........##....",
        "...........##...",
        "...........##...",
        "............##..",
        "............#...",
        "................",
    ],
    "axe": [
        ".....##.........",
        "....#++#........",
        "...#+####.......",
        "...#+#####......",
        "...#+######.....",
        "....#+#####.....",
        ".....##.###.....",
        "........##......",
    ],
    "shovel": [
        "...........###..",
        "..........#++##.",
        ".........#+####.",
        "........#+####..",
        "........#####...",
        ".........##.....",
    ],
    "hammer": [
        "......##........",
        ".....#++#.......",
        ".....#+###......",
        "......#####.....",
        ".......#####....",
        "........#####...",
        ".........#####..",
        "..........###-..",
        "...........##...",
    ],
    "excavator": [
        "..........####..",
        ".........#++###.",
        "........#+#####.",
        ".......#+######.",
        ".......#######..",
        "........#####...",
        ".........##.....",
    ],
}

SWORD_BLADE = [
    ".............##.",
    "............#+#.",
    "...........#+#..",
    "..........#+#...",
    ".........#+#....",
    "........#+#.....",
    ".......#+#......",
    "......#+#.......",
    ".....#+#........",
]

SWORD_GUARD = [
    "................",
    "................",
    "................",
    "................",
    "................",
    "................",
    "........#.......",
    ".......##.......",
    "...#..##........",
    "....###.........",
    "....##..........",
    "...#.#..........",
]

SWORD_GRIP = [
    "................",
    "................",
    "................",
    "................",
    "................",
    "................",
    "................",
    "................",
    "................",
    "................",
    "................",
    "...#............",
    "..#+#...........",
    ".#+#............",
    ".##.............",
    "................",
]


def broken(head):
    """The head with a notch knocked out of it and a crack."""
    rows = [list(r) for r in grid(head)]
    cells = [(x, y) for y, r in enumerate(rows) for x, c in enumerate(r) if c != "."]
    # knock out the outer third (farthest from the handle's end at about (9, 6))
    cells.sort(key=lambda p: -((p[0] - 9) ** 2 + (p[1] - 6) ** 2))
    for (x, y) in cells[: max(1, len(cells) // 3)]:
        rows[y][x] = "."
    return ["".join(r) for r in rows]


# ---- overlays, in their own colours

def overlay(pixels):
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for (x, y), c in pixels.items():
        im.putpixel((x, y), c)
    return im


STEEL, STEEL_D = (205, 210, 220, 255), (90, 95, 110, 255)
GOLD, GOLD_D = (255, 205, 80, 255), (150, 95, 20, 255)


def reinforced(level):
    """Bands round the handle below the binding: one per Reinforced level."""
    px = {}
    for i in range(level):
        x, y = 7 - i * 2, 9 + i * 2
        px[(x, y)] = STEEL
        px[(x + 1, y)] = STEEL_D
        px[(x - 1, y + 1)] = STEEL_D if i else STEEL
    return overlay(px)


def sockets(n):
    """Gold pips down the handle: one per socketed gem or augment."""
    spots = [(3, 12), (4, 11), (5, 10), (2, 13), (6, 9), (1, 14), (7, 8), (0, 15)]
    return overlay({spots[i]: (GOLD if i % 2 == 0 else (255, 230, 140, 255)) for i in range(min(n, len(spots)))})


def core_spark():
    """A glowing ember at the binding: the tool carries a core."""
    return overlay({(8, 7): (255, 150, 40, 255), (9, 7): (255, 220, 120, 255), (8, 6): (255, 190, 80, 200),
                    (9, 8): (200, 80, 20, 200)})


def starlit():
    """A few cold sparks on the head: starlight-infused parts."""
    return overlay({(4, 1): (220, 235, 255, 255), (12, 4): (180, 210, 255, 230), (13, 8): (230, 240, 255, 200),
                    (9, 2): (160, 200, 255, 180)})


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
    for k, rows in HEADS.items():
        out[f"tool_{k}_head"] = bevel(rows)
        out[f"tool_{k}_head_broken"] = bevel(broken(rows))
    out["tool_sword_blade"] = bevel(SWORD_BLADE)
    out["tool_sword_blade_broken"] = bevel(broken(SWORD_BLADE))
    out["tool_sword_guard"] = bevel(SWORD_GUARD)
    out["tool_sword_grip"] = bevel(SWORD_GRIP)
    for lv in (1, 2, 3):
        out[f"overlay_reinforced_{lv}"] = reinforced(lv)
    for n in range(1, 9):
        out[f"overlay_sockets_{n}"] = sockets(n)
    out["overlay_core"] = core_spark()
    out["overlay_starlit"] = starlit()
    out["overlay_blank"] = blank()
    for k, rows in PART_HEADS.items():
        out[f"part_head_{k}"] = bevel(rows)
    out["part_binding"] = bevel(PART_BINDING)
    out["part_handle"] = bevel(PART_HANDLE)
    return out


def tint(im, rgb):
    r, g, b = rgb
    t = Image.new("RGBA", im.size)
    for y in range(16):
        for x in range(16):
            p = im.getpixel((x, y))
            if p[3]:
                t.putpixel((x, y), (p[0] * r // 255, p[1] * g // 255, p[2] * b // 255, p[3]))
    return t


def preview(sprites, path):
    """A sheet: each tool kind assembled in four materials, broken and with overlays, then the parts."""
    mats = {"iron": (200, 200, 205), "copper": (255, 140, 70), "dawnstone": (245, 175, 70), "gold": (255, 225, 60),
            "titanium": (220, 160, 240), "starmetal": (60, 90, 200)}
    kinds = ["pickaxe", "axe", "shovel", "hammer", "excavator"]
    cell = 16 * 6
    rows = len(kinds) + 2
    sheet = Image.new("RGBA", (cell * (len(mats) + 2), cell * rows), (48, 46, 56, 255))
    for r, k in enumerate(kinds + ["sword"]):
        for c, (m, rgb) in enumerate(list(mats.items()) + [("broken", (200, 200, 205)), ("dressed", (245, 175, 70))]):
            layers = []
            if k == "sword":
                layers = [tint(sprites["tool_sword_grip"], (140, 90, 50)), tint(sprites["tool_sword_guard"], rgb),
                          tint(sprites["tool_sword_blade_broken" if m == "broken" else "tool_sword_blade"], rgb)]
            else:
                head = sprites[f"tool_{k}_head_broken" if m == "broken" else f"tool_{k}_head"]
                layers = [tint(sprites["tool_handle"], (140, 90, 50)), tint(sprites["tool_binding"], rgb),
                          tint(head, rgb)]
            if m == "dressed":
                layers += [sprites["overlay_reinforced_3"], sprites["overlay_sockets_3"], sprites["overlay_core"],
                           sprites["overlay_starlit"]]
            im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
            for layer in layers:
                im.alpha_composite(layer)
            if m == "broken":
                im = Image.blend(im, Image.new("RGBA", (16, 16), (0, 0, 0, 0)), 0.0)
            sheet.alpha_composite(im.resize((cell - 8, cell - 8), Image.NEAREST), (c * cell + 4, r * cell + 4))
    parts = ["part_head_pickaxe", "part_head_axe", "part_head_shovel", "part_head_sword", "part_head_hammer",
             "part_head_excavator", "part_binding", "part_handle"]
    for i, p in enumerate(parts):
        im = tint(sprites[p], (245, 175, 70))
        sheet.alpha_composite(im.resize((cell - 8, cell - 8), Image.NEAREST), (i * cell + 4, (rows - 1) * cell + 4))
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
