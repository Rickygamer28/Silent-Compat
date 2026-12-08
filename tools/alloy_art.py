"""Item textures for the Silent Crossroads alloy ingots.

Each alloy ingot is the vanilla iron ingot, recolored in game (the item model uses minecraft:item/iron_ingot as
layer 0 and Silent Crossroads tints it, so the mod ships no copy of the vanilla texture), with a themed overlay as
layer 1. The overlays are drawn here: small details that show the other parent metal, its mod and the catalyst,
placed on the vanilla ingot's top face and side.

Run on its own to write the overlays:  python3 tools/alloy_art.py
With a preview path and a luminance dump of the vanilla ingot (16 rows of 16 "LLAA" hex cells, "...." for
transparent), it also renders a preview sheet:  python3 tools/alloy_art.py preview.png iron_lum.txt
"""
import os
import sys

from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources")

# Where the vanilla ingot's parts are, so the details land on the bar: o outline, t top face, s side.
REGIONS = [
    "................",
    "................",
    "..........oo....",
    ".......ooosss...",
    "....ooosttttss..",
    ".ooosttttttttss.",
    "otttttttttttttts",
    "ostttttttttttsso",
    "osstttttttssssso",
    "ossstttsssssssso",
    "ossstssssssssoo.",
    ".osstsssssooo...",
    "..ossssooo......",
    "...oooo.........",
    "................",
    "................",
]


def region(x, y):
    return REGIONS[y][x] if 0 <= x < 16 and 0 <= y < 16 else "."


def hexrgb(h):
    h = h.lstrip("#")[-6:]
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def scale(c, f):
    return tuple(max(0, min(255, round(v * f))) for v in c)


# ---- themes: each returns {(x, y): color} for the overlay ----

def spirit_steel():
    """Malum soul stained steel folded into Ender IO dark steel: violet soul wisps curl along the bar."""
    o = {}
    for p in ((2, 7), (3, 6), (4, 6), (5, 7), (6, 8), (8, 6), (9, 5), (10, 5), (11, 6), (9, 9), (10, 10)):
        o[p] = hexrgb("B57CF0")
    for p in ((6, 6), (12, 6)):
        o[p] = hexrgb("7FF0F0")
    return o


def arcane_conduit():
    """Thaumium bar with a Powah energized-steel channel along its edge, redstone nodes set in it."""
    o = {}
    for p in ((5, 10), (6, 10), (7, 9), (8, 9), (9, 9), (10, 8), (11, 8), (12, 8), (13, 7)):
        o[p] = hexrgb("E8BC40")
    for p in ((6, 10), (9, 9), (12, 8)):
        o[p] = hexrgb("FF3A2A")
    return o


def starlit_fluix():
    """Astral Sorcery starmetal with stars on it, and an Applied Energistics fluix crystal at the end."""
    o = {(11, 4): hexrgb("D0A8FF"), (12, 4): hexrgb("8A4FD8"), (12, 5): hexrgb("D0A8FF"), (13, 5): hexrgb("8A4FD8"),
         (13, 6): hexrgb("6A30B8"), (14, 6): hexrgb("8A4FD8"), (12, 7): hexrgb("6A30B8")}
    for p in ((3, 7), (7, 5), (9, 8)):
        o[p] = (255, 255, 255)
    for p in ((5, 6), (4, 10)):
        o[p] = hexrgb("FFF090")
    return o


def sanctified_gold():
    """Malum hallowed gold over Forbidden Arcanus deorum, an amethyst rune set in the middle."""
    o = {(7, 5): hexrgb("B078F0"), (6, 6): hexrgb("B078F0"), (8, 6): hexrgb("B078F0"), (7, 7): hexrgb("9058D8"),
         (7, 6): hexrgb("E8D0FF")}
    for p in ((8, 10), (9, 10), (10, 9), (11, 9), (12, 9)):
        o[p] = hexrgb("D8923A")
    return o


def frostforged_steel():
    """Twilight Forest knightmetal, Ice and Fire ice dragonsteel frosting over its left end, with icicles."""
    o = {}
    for p in ((1, 6), (2, 6), (3, 6), (2, 7), (4, 5), (5, 5), (3, 8), (1, 7)):
        o[p] = hexrgb("E8FAFF")
    for p in ((1, 8), (2, 9), (1, 9), (3, 10), (2, 10), (4, 7), (6, 6)):
        o[p] = hexrgb("9FD8F0")
    for p in ((0, 7), (0, 8), (0, 9), (1, 11), (2, 12)):
        o[p] = hexrgb("4A8AB0")
    o[(2, 13)] = hexrgb("9FD8F0")    # icicles under the frozen end
    o[(4, 14)] = hexrgb("9FD8F0")
    o[(4, 15)] = hexrgb("E8FAFF")
    return o


def voidcursed_metal():
    """Cataclysm cursium split by Thaumaturge void metal cracks, an ender-eye glint in the dark."""
    o = {}
    for p in ((2, 7), (3, 8), (4, 7), (5, 6), (6, 7), (7, 8), (8, 7), (9, 6), (10, 7), (11, 6), (12, 5),
              (7, 9), (6, 10)):
        o[p] = hexrgb("B03AB8")
    o[(8, 7)] = hexrgb("E070E8")
    o[(10, 6)] = hexrgb("5AE8A0")
    return o


def draconic_matter():
    """ProjectE dark matter run through with Draconic Evolution draconium veins and a dragon's breath glow."""
    o = {}
    for p in ((2, 8), (3, 7), (4, 6), (7, 7), (8, 6), (9, 5), (11, 8), (12, 7), (13, 6), (6, 10), (7, 10)):
        o[p] = hexrgb("8A4FE0")
    for p in ((5, 7), (10, 6)):
        o[p] = hexrgb("F07AD8")
    return o


def awakened_red_matter():
    """Red matter with a seam of awakened draconium glowing orange along its edge, and a star glint."""
    o = {}
    for p in ((2, 10), (3, 10), (4, 10), (5, 10), (6, 10), (7, 9), (8, 9), (9, 9), (10, 8), (11, 8), (12, 8),
              (13, 7)):
        o[p] = hexrgb("F08A30")
    for p in ((4, 10), (8, 9), (12, 8)):
        o[p] = hexrgb("FFD070")
    o[(4, 6)] = (255, 255, 255)
    return o


def hellforged_steel():
    """Charred ignitium shell, Twilight Forest fiery metal glowing through lava cracks, embers rising off it."""
    o = {}
    for p in ((2, 8), (3, 9), (4, 8), (5, 9), (6, 9), (7, 10), (8, 6), (9, 7), (10, 8), (11, 9), (12, 9),
              (10, 5), (11, 6)):
        o[p] = hexrgb("FF6A10")
    for p in ((4, 8), (6, 9), (10, 8), (11, 6)):
        o[p] = hexrgb("FFD040")
    for p in ((5, 3), (8, 1), (12, 1)):          # embers above the bar
        o[p] = hexrgb("FFB020")
    return o


def stormcharged_steel():
    """Ice and Fire lightning dragonsteel with a Powah energized-steel bolt striking across it."""
    o = {}
    for p in ((10, 3), (10, 4), (9, 5), (8, 6), (7, 7), (8, 7), (9, 7), (8, 8), (7, 9), (6, 10), (5, 11)):
        o[p] = hexrgb("FFE04A")
    for p in ((9, 5), (8, 7)):
        o[p] = (255, 255, 230)
    return o


def eclipsed_starmetal():
    """Just Dire Things eclipse alloy, an eclipse ring on its face, and Astral starmetal stars."""
    o = {}
    for p in ((6, 5), (7, 5), (5, 6), (8, 6), (5, 7), (8, 7), (6, 8), (7, 8)):
        o[p] = hexrgb("D8E0FF")
    for p in ((6, 6), (7, 6), (6, 7), (7, 7)):
        o[p] = hexrgb("140E28")
    for p in ((2, 7), (11, 6), (11, 9)):
        o[p] = hexrgb("8AA8F0")
    return o


def abyssal_bedrockium():
    """Excessive Utilities bedrockium, speckled like bedrock, banded with Cataclysm ancient metal at both ends
    and marked by a crying-obsidian tear."""
    o = {}
    for x in (3, 4, 11, 12):
        for y in range(16):
            r = region(x, y)
            if r == "t":
                o[(x, y)] = hexrgb("E0C088") if x in (3, 11) else hexrgb("C9A66B")
            elif r == "s":
                o[(x, y)] = hexrgb("9A7A48") if x in (3, 11) else hexrgb("7E6238")
    for p in ((6, 6), (9, 8), (13, 6), (8, 10), (2, 9)):
        o.setdefault(p, hexrgb("2A2A30"))
    for p in ((7, 7), (6, 9), (10, 6)):
        o.setdefault(p, hexrgb("D8D8E0"))
    o[(8, 7)] = hexrgb("A04AF0")
    return o


# tint for the vanilla ingot (its brightest pixel becomes this color), and the overlay
ART = {
    "spirit_steel": ("8E84A6", spirit_steel),
    "arcane_conduit": ("A88EE8", arcane_conduit),
    "starlit_fluix": ("5A7CE0", starlit_fluix),
    "sanctified_gold": ("FFE070", sanctified_gold),
    "frostforged_steel": ("C4C486", frostforged_steel),
    "voidcursed_metal": ("6E4C80", voidcursed_metal),
    "draconic_matter": ("5C4C74", draconic_matter),
    "awakened_red_matter": ("FF5A48", awakened_red_matter),
    "hellforged_steel": ("8A5444", hellforged_steel),
    "stormcharged_steel": ("B08AF8", stormcharged_steel),
    "eclipsed_starmetal": ("6A5CB0", eclipsed_starmetal),
    "abyssal_bedrockium": ("8E8E9A", abyssal_bedrockium),
}


def tint(alloy_id):
    return ART[alloy_id][0]


def overlay(alloy_id):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for (x, y), c in ART[alloy_id][1]().items():
        img.putpixel((x, y), tuple(c) + (255,))
    return img


def write_all(ns="silentcrossroads"):
    out = os.path.join(ROOT, f"assets/{ns}/textures/item/alloy")
    os.makedirs(out, exist_ok=True)
    for alloy_id in ART:
        overlay(alloy_id).save(os.path.join(out, f"{alloy_id}.png"))


def preview(path, lum_path, scale_=10):
    """What the game shows: the vanilla ingot multiplied by the tint, with the overlay on top."""
    cells = [line.split() for line in open(lum_path) if line.strip()]
    ids = list(ART)
    cols = 6
    sheet = Image.new("RGBA", (cols * 18 * scale_, ((len(ids) + cols - 1) // cols) * 18 * scale_), (139, 139, 139, 255))
    for n, alloy_id in enumerate(ids):
        t = hexrgb(ART[alloy_id][0])
        img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        for y in range(16):
            for x in range(16):
                c = cells[y][x]
                if c != "....":
                    img.putpixel((x, y), scale(t, int(c[:2], 16) / 255) + (int(c[2:], 16),))
        img.alpha_composite(overlay(alloy_id))
        sheet.alpha_composite(img.resize((16 * scale_, 16 * scale_), Image.NEAREST),
                              ((n % cols) * 18 * scale_ + scale_, (n // cols) * 18 * scale_ + scale_))
    sheet.save(path)


if __name__ == "__main__":
    write_all()
    if len(sys.argv) > 2:
        preview(sys.argv[1], sys.argv[2])
