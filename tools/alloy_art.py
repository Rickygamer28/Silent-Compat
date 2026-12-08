"""Item textures for the Silent Crossroads alloy ingots.

Each alloy ingot is painted whole here, in the ingot shape (REGIONS) with our own metal shading: a bright ridge
along the front edge of the top face, the top face, a side that darkens downward and a dark outline. Its parent
metals are folded together in wavy bands like pattern-welded steel (the first parent most), and the alloy's
theme (its mods and catalyst) is drawn on top. The painting is layer 1 of the item model and covers the whole
ingot; layer 0 is the vanilla iron ingot, tinted, and only shows if a resource pack replaces our texture.

Run on its own to write the overlays:  python3 tools/alloy_art.py
With a path, it also renders a preview sheet:  python3 tools/alloy_art.py preview.png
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


# ---- helpers: the ingot's columns, and shading that follows the vanilla light ----

def column(x):
    return [y for y in range(16) if region(x, y) != "."]


def top(x):
    """The top-face pixels of column x, from the back edge to the front edge."""
    return [y for y in column(x) if region(x, y) == "t"]


def side(x):
    """The side-face pixels of column x, below the top face."""
    t = top(x)
    return [y for y in column(x) if region(x, y) == "s" and (not t or y > t[-1])]


WHITE = (255, 255, 255)


def lit(color, x, y):
    """A color as it would look at (x, y) on the ingot: a bright ridge along the front edge of the top face, a flat
    top face a little darker at the back, the side darker the lower it goes, the outline darkest. Shadows lean
    cooler and highlights warmer, the way polished metal reads."""
    r = region(x, y)
    if r == "t":
        t = top(x)
        if y == t[-1]:
            return blend(scale(color, 1.15), (255, 250, 236), 0.42)   # the front ridge catches the light
        return scale(color, 0.9 if y != t[0] else 0.78)
    if r == "s":
        sd = side(x)
        k = sd.index(y) if y in sd else 0
        return blend(scale(color, (0.66, 0.54, 0.46, 0.4)[min(k, 3)]), (18, 22, 40), 0.1 * k)
    return blend(scale(color, 0.3), (12, 10, 22), 0.3)


def paint(o, color, *pixels, shaded=True):
    for x, y in pixels:
        if 0 <= x < 16 and 0 <= y < 16:
            o[(x, y)] = lit(color, x, y) if shaded and region(x, y) != "." else color


def blend(a, b, t):
    return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3))


def sparkle(o, x, y, core=(255, 255, 255), arm=(200, 220, 255)):
    """A four-point twinkle: a bright center with dimmer arms."""
    for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        if region(x + dx, y + dy) != ".":
            o[(x + dx, y + dy)] = arm
    o[(x, y)] = core


# ---- themes: each returns {(x, y): color} for the overlay ----

def spirit_steel():
    """Malum soul stained steel folded into Ender IO dark steel: a soul vein glows along the bar, brightest in the
    middle where the two steels meet."""
    o = {}
    soul, glow = hexrgb("9A5CE0"), hexrgb("B8F4F8")
    for x in range(2, 14):
        t = top(x)
        if not t:
            continue
        y = t[len(t) // 2]
        d = abs(x - 7.5) / 6
        paint(o, blend(glow, soul, min(1, d * 1.6)), (x, y))
    for x in range(4, 12):            # the vein's faint echo on the side
        sd = side(x)
        if sd:
            paint(o, hexrgb("6A3AA8"), (x, sd[0]))
    return o


def arcane_conduit():
    """Thaumium bar with a Powah energized-steel conduit inlaid along its front edge, one redstone node lit."""
    o = {}
    gold = hexrgb("F0C848")
    for x in range(1, 15):
        sd = side(x)
        if sd:
            paint(o, gold, (x, sd[0]))
    for x in range(1, 15):
        sd = side(x)
        if len(sd) > 1:
            paint(o, hexrgb("8A6A20"), (x, sd[1]))
    paint(o, hexrgb("FF4A30"), (7, side(7)[0]), shaded=False)
    paint(o, hexrgb("FFA090"), (7, top(7)[-1]), shaded=False)
    return o


def starlit_fluix():
    """Astral Sorcery starmetal holding a night sky, its end grown over with an Applied Energistics fluix crystal."""
    o = {}
    fluix = (hexrgb("6A30C0"), hexrgb("9A60E8"), hexrgb("D8B8FF"))
    for x in range(11, 16):
        for y in column(x):
            if region(x, y) == "o":
                continue
            facet = (x + y) % 3
            paint(o, fluix[2] if facet == 0 and region(x, y) == "t" else fluix[1] if facet == 1 else fluix[0],
                  (x, y), shaded=region(x, y) == "s")
    sparkle(o, 5, 6)
    o[(9, 5)] = hexrgb("FFF0A0")
    o[(3, 8)] = hexrgb("C8D8FF")
    return o


def sanctified_gold():
    """Malum hallowed gold, a cut amethyst set in the middle of the bar, and a Forbidden Arcanus deorum band."""
    o = {}
    gem = {(7, 5): hexrgb("C898FF"), (6, 6): hexrgb("A870F0"), (7, 6): hexrgb("F0E0FF"), (8, 6): hexrgb("8A50D8"),
           (7, 7): hexrgb("6A38B0")}
    o.update(gem)
    for x, y in ((6, 5), (8, 5), (6, 7), (8, 7)):
        o[(x, y)] = hexrgb("B8902A")      # gold bezel around the stone
    for x in range(2, 14):
        sd = side(x)
        if len(sd) >= 2:
            paint(o, hexrgb("E89A3A"), (x, sd[-1]))
    return o


def frostforged_steel():
    """Twilight Forest knightmetal, Ice and Fire ice dragonsteel frosting over its left end, one icicle hanging."""
    o = {}
    frost, ice, deep = hexrgb("F0FCFF"), hexrgb("A8DCF4"), hexrgb("5A9AC8")
    for x in range(0, 7):
        reach = {0: 9, 1: 9, 2: 8, 3: 6, 4: 4, 5: 2, 6: 1}[x]   # how far down each column the frost runs
        for k, y in enumerate(column(x)):
            if k >= reach:
                break
            r = region(x, y)
            paint(o, deep if r == "o" else frost if r == "t" and k < 3 else ice, (x, y), shaded=r == "s")
    o[(2, 13)] = ice
    o[(2, 14)] = frost
    return o


def voidcursed_metal():
    """Cataclysm cursium split open by one Thaumaturge void-metal crack, glowing at its heart."""
    o = {}
    crack = [(2, 8), (3, 7), (4, 7), (5, 6), (6, 7), (7, 7), (8, 6), (9, 5), (10, 6), (11, 5), (12, 5)]
    for i, (x, y) in enumerate(crack):
        heat = 1 - abs(i - 5) / 6
        o[(x, y)] = blend(hexrgb("7A2080"), hexrgb("F08AF8"), heat)
    for x, y in ((7, 8), (7, 9), (6, 10)):        # it runs down the side
        paint(o, hexrgb("9A30A0"), (x, y))
    o[(6, 7)] = hexrgb("FFD0FF")
    return o


def draconic_matter():
    """ProjectE dark matter with a Draconic Evolution draconium core showing through the side, a breath glow on top."""
    o = {}
    for x in range(2, 14):
        sd = side(x)
        if len(sd) >= 2:
            mid = sd[len(sd) // 2]
            paint(o, blend(hexrgb("6A2AC0"), hexrgb("C070FF"), 1 - abs(x - 8) / 7), (x, mid), shaded=False)
    for x in range(4, 11):
        t = top(x)
        if t:
            paint(o, hexrgb("F088E0") if x == 7 else hexrgb("8A5AC8"), (x, t[0]))
    return o


def awakened_red_matter():
    """Red matter with a molten seam of awakened draconium along its front edge, hottest in the middle."""
    o = {}
    for x in range(1, 15):
        sd = side(x)
        if sd:
            heat = 1 - abs(x - 7.5) / 7
            paint(o, blend(hexrgb("D05A18"), hexrgb("FFE080"), heat), (x, sd[0]), shaded=False)
    sparkle(o, 4, 6, arm=(255, 200, 190))
    return o


def hellforged_steel():
    """Charred ignitium shell with Twilight Forest fiery metal glowing through its cracks, embers rising off it."""
    o = {}
    cracks = [[(3, 6), (4, 7), (4, 8), (5, 9)], [(8, 4), (8, 5), (9, 6), (9, 7), (10, 8), (10, 9)], [(12, 6), (12, 7)]]
    for crack in cracks:
        for i, (x, y) in enumerate(crack):
            o[(x, y)] = hexrgb("FFD050") if i == len(crack) // 2 else hexrgb("FF6A18")
    o[(6, 2)] = hexrgb("FF9A30")
    o[(10, 0)] = hexrgb("FFD050")
    return o


def stormcharged_steel():
    """Ice and Fire lightning dragonsteel with a Powah energized-steel bolt striking across it."""
    o = {}
    bolt = [(10, 3), (9, 4), (9, 5), (8, 6), (7, 7), (8, 7), (9, 7), (8, 8), (7, 9), (7, 10), (6, 11)]
    for x, y in bolt:
        o[(x, y)] = (255, 250, 210) if (x, y) in ((8, 6), (8, 7), (8, 8)) else hexrgb("FFD838")
    for x, y in ((10, 4), (9, 6), (6, 9)):        # a dim afterglow beside the bolt
        paint(o, hexrgb("C8A8FF"), (x, y))
    return o


def eclipsed_starmetal():
    """Just Dire Things eclipse alloy, an eclipse on its face (dark disc, bright corona), Astral starmetal stars."""
    o = {}
    for x, y in ((6, 4), (7, 4), (5, 5), (8, 5), (5, 6), (8, 6), (6, 7), (7, 7)):
        o[(x, y)] = hexrgb("FFF4D8") if y <= 5 else hexrgb("C8D0F0")
    for x, y in ((6, 5), (7, 5), (6, 6), (7, 6)):
        o[(x, y)] = hexrgb("120C24")
    o[(11, 6)] = hexrgb("A8C0FF")
    o[(3, 8)] = hexrgb("A8C0FF")
    return o


def abyssal_bedrockium():
    """Excessive Utilities bedrockium bound at both ends with Cataclysm ancient-metal bands, a crying-obsidian tear
    set between them."""
    o = {}
    for x in (3, 4, 11, 12):
        light = x in (3, 11)
        for y in column(x):
            r = region(x, y)
            if r == "o":
                o[(x, y)] = hexrgb("4A3820")
            else:
                paint(o, hexrgb("F0D090") if light else hexrgb("C8A060"), (x, y))
    for x, y in ((7, 6), (7, 7), (8, 7)):
        o[(x, y)] = hexrgb("8A40E0")
    o[(7, 6)] = hexrgb("D8B0FF")
    return o


def elvenguard_steel():
    """Twilight Forest knightmetal plate with Botania terrasteel leaf veins grown across it, one leaf bud on top."""
    o = {}
    vine = [(2, 8), (3, 8), (4, 7), (5, 7), (6, 6), (7, 6), (8, 5), (9, 5), (10, 4), (11, 4)]
    for i, (x, y) in enumerate(vine):
        if region(x, y) != ".":
            paint(o, hexrgb("7CF07C") if i % 3 == 1 else hexrgb("38A838"), (x, y))
    for x, y in ((5, 6), (9, 4)):      # leaves off the vine
        if region(x, y) != ".":
            paint(o, hexrgb("A8FF98"), (x, y))
    for x in range(3, 13):             # a knight's riveted band along the side
        sd = side(x)
        if sd and x % 3 == 0:
            paint(o, hexrgb("F4F8E0"), (x, sd[0]))
    return o


def skyborne_mithril():
    """Iron's Spells mithril with an Aether gravitite glow lifting off its top face, a pale rune at its center."""
    o = {}
    for x in range(2, 15):
        t = top(x)
        if t:
            paint(o, blend(hexrgb("F0A8F0"), hexrgb("D8ECFF"), abs(x - 8) / 7), (x, t[0]))
    for x, y in ((7, 6), (8, 6), (7, 7)):
        if region(x, y) != ".":
            o[(x, y)] = hexrgb("E8F4FF")
    for x, y in ((5, 2), (11, 1), (8, 0)):    # motes floating up
        o[(x, y)] = hexrgb("F0B8F0")
    return o


def sunforged_pyrium():
    """Embers dawnstone bar with a pyrium sun on its face, rays reaching toward both ends."""
    o = {}
    for x, y in ((7, 6), (8, 6), (7, 7), (8, 7)):
        o[(x, y)] = hexrgb("FFF0A0")
    for x, y in ((6, 5), (9, 5), (6, 8), (9, 8)):
        o[(x, y)] = hexrgb("FF8A2A")
    for x, y in ((4, 7), (11, 6), (5, 9), (10, 4)):    # rays
        if region(x, y) != ".":
            paint(o, hexrgb("FFB040"), (x, y))
    for x in range(2, 14):
        sd = side(x)
        if sd:
            paint(o, hexrgb("C83A14"), (x, sd[-1]))
    return o


def manaforged_draconium():
    """Draconic Evolution draconium with a Botania mana stream running through it, a mana pearl at its heart."""
    o = {}
    for x in range(1, 15):
        t = top(x)
        if len(t) > 1:
            y = t[(x // 2) % len(t)]
            paint(o, hexrgb("6AC8FF") if x % 4 else hexrgb("B8ECFF"), (x, y))
    for x, y in ((8, 6), (8, 7)):
        if region(x, y) != ".":
            o[(x, y)] = hexrgb("E0F8FF")
    sparkle(o, 4, 8, core=(200, 240, 255), arm=(110, 150, 230))
    return o


def overcharged_allthemodium():
    """Allthemodium bar humming with Oritech fluxite charge: a cyan arc along the top edge and a spark on each end."""
    o = {}
    for x in range(1, 15):
        t = top(x)
        if t:
            paint(o, hexrgb("5AF8E8") if x % 2 else hexrgb("2AB8B0"), (x, t[-1]))
    for x, y in ((6, 5), (7, 6), (8, 5), (9, 6)):       # the arc's zigzag across the face
        if region(x, y) != ".":
            o[(x, y)] = hexrgb("C8FFF8")
    sparkle(o, 2, 9, core=(220, 255, 250), arm=(70, 220, 210))
    sparkle(o, 13, 5, core=(220, 255, 250), arm=(70, 220, 210))
    return o


def ironclad_composite():
    """Twilight wrought iron, Just Dire Things ferricore and Refined Storage quartz iron riveted into one plate: a
    copper strap across the middle (the catalyst) held by rivets."""
    o = {}
    for x in (7, 8):
        for y in column(x):
            if region(x, y) != "o":
                paint(o, hexrgb("D8803A") if x == 7 else hexrgb("B0602A"), (x, y))
    for x in (3, 12):
        t = top(x)
        if len(t) > 1:
            o[(x, t[1])] = hexrgb("F0F0F8")
            o[(x + 1, t[1])] = hexrgb("707078")
    return o


def wraithbound_iesnium():
    """Occultism iesnium haunted by a Malum soul: a teal wraith wisp curling over the top face, two hollow eyes."""
    o = {}
    wisp = [(3, 7), (4, 6), (5, 6), (6, 5), (7, 5), (8, 5), (9, 6), (10, 6), (11, 5), (12, 5)]
    for i, (x, y) in enumerate(wisp):
        if region(x, y) == "t":
            o[(x, y)] = blend(hexrgb("A8FFF0"), hexrgb("3AC8B0"), i / len(wisp))
    for x, y in ((7, 7), (9, 7)):
        o[(x, y)] = hexrgb("1A0F24")
    return o


def dreamstar_zeiton():
    """Astral starmetal and Void Inspire dream metal around a Time Vortex zeiton clock face: a ring with one hand
    and a star at its heart."""
    o = {}
    ring = [(6, 5), (7, 5), (8, 5), (9, 6), (9, 7), (8, 8), (7, 8), (6, 8), (5, 7), (5, 6)]
    for x, y in ring:
        if region(x, y) != ".":
            o[(x, y)] = hexrgb("7AE8F0")
    o[(7, 6)] = hexrgb("FFF8D0")
    o[(8, 7)] = hexrgb("C8F0FF")
    sparkle(o, 12, 6, core=(255, 240, 255), arm=(200, 150, 240))
    o[(3, 8)] = hexrgb("E0C0FF")
    return o


def resonant_conductium():
    """Four energy metals (Powah, Oritech, Ender IO, Applied Energistics) wired together: circuit traces in their
    colors meeting at a lit redstone node."""
    o = {}
    node = (8, 6)
    traces = {"E0C84A": [(2, 7), (3, 7), (4, 7), (5, 7), (6, 6), (7, 6)],
              "3FD8C8": [(9, 6), (10, 6), (11, 5), (12, 5)],
              "8AE04A": [(8, 7), (8, 8)],
              "B07AF8": [(8, 5), (9, 4)]}
    for color, path in traces.items():
        for x, y in path:
            if region(x, y) != ".":
                paint(o, hexrgb(color), (x, y))
    o[node] = hexrgb("FF5040")
    for x in range(2, 14):
        sd = side(x)
        if sd and x % 2 == 0:
            paint(o, hexrgb("2A2A34"), (x, sd[0]))
    return o


def endbound_alloy():
    """End Gobber, End Steel and Cataclysm enderite: an end-portal window set in the bar, chorus veins around it."""
    o = {}
    for x, y in ((6, 6), (7, 6), (8, 6), (9, 6), (6, 7), (7, 7), (8, 7), (9, 7)):
        if region(x, y) == "t":
            o[(x, y)] = hexrgb("0C1420")
    for x, y in ((6, 6), (9, 7), (8, 6)):
        if region(x, y) == "t":
            o[(x, y)] = hexrgb("6AF0D8") if x != 8 else hexrgb("C8F8A8")
    for x, y in ((3, 7), (4, 8), (11, 5), (12, 6), (10, 8)):
        if region(x, y) != ".":
            paint(o, hexrgb("C878F0"), (x, y))
    return o


def sovereign_alloy():
    """Mystical Agradditions insanium, awakened draconium and vibranium crowned: three gems in a gold setting."""
    o = {}
    for x in range(2, 14):            # the gold band along the top face
        t = top(x)
        if len(t) > 2:
            paint(o, hexrgb("F0C848"), (x, t[len(t) // 2]))
    for (x, y), color in (((4, 7), "C84AF0"), ((7, 6), "FF8A2A"), ((10, 5), "4AF08A")):
        if region(x, y) == "t":
            o[(x, y)] = hexrgb(color)
            if region(x, y - 1) == "t":
                o[(x, y - 1)] = blend(hexrgb(color), WHITE, 0.55)
    return o


# tint for the vanilla ingot (its brightest pixel becomes this color), and the overlay
ART = {
    "spirit_steel": ("8A8498", spirit_steel),
    "arcane_conduit": ("A88EE8", arcane_conduit),
    "starlit_fluix": ("5A7CE0", starlit_fluix),
    "sanctified_gold": ("FFE070", sanctified_gold),
    "frostforged_steel": ("C4C486", frostforged_steel),
    "voidcursed_metal": ("6E4C80", voidcursed_metal),
    "draconic_matter": ("4A4258", draconic_matter),
    "awakened_red_matter": ("FF5A48", awakened_red_matter),
    "hellforged_steel": ("6E4038", hellforged_steel),
    "stormcharged_steel": ("B08AF8", stormcharged_steel),
    "eclipsed_starmetal": ("6A5CB0", eclipsed_starmetal),
    "abyssal_bedrockium": ("6E6E78", abyssal_bedrockium),
    "elvenguard_steel": ("A8C890", elvenguard_steel),
    "skyborne_mithril": ("B8B0E8", skyborne_mithril),
    "sunforged_pyrium": ("F0A040", sunforged_pyrium),
    "manaforged_draconium": ("7A6AD8", manaforged_draconium),
    "overcharged_allthemodium": ("F0B848", overcharged_allthemodium),
    "ironclad_composite": ("A8A8B0", ironclad_composite),
    "wraithbound_iesnium": ("6AB8B0", wraithbound_iesnium),
    "dreamstar_zeiton": ("6A7AD8", dreamstar_zeiton),
    "resonant_conductium": ("C8B84A", resonant_conductium),
    "endbound_alloy": ("A86AD0", endbound_alloy),
    "sovereign_alloy": ("9A5AD8", sovereign_alloy),
}


def tint(alloy_id):
    return ART[alloy_id][0]


def parent_colors(alloy_id):
    from alloy_defs import BY_ID
    return [hexrgb(c) for c in BY_ID[alloy_id].colors]


def base(alloy_id):
    """The ingot itself: the parent metals folded into soft bands across the bar (pattern-welded), shaded."""
    import math
    cols = parent_colors(alloy_id)
    # the first parent takes two bands of every cycle, each other parent one
    cycle = [0, 0] + list(range(1, len(cols)))
    seed = sum(map(ord, alloy_id)) % 7
    o = {}
    for y in range(16):
        for x in range(16):
            if region(x, y) == ".":
                continue
            # along the bar's length (it runs up and to the right), with a gentle wobble across it
            u = (x * 0.9 - y * 0.45) + 0.8 * math.sin(y * 1.1 + x * 0.25 + seed) + seed
            pos = u / 2.3
            band = cycle[int(math.floor(pos)) % len(cycle)]
            frac = pos % 1
            edge = min(frac, 1 - frac) < 0.22
            strength = {2: 0.8, 3: 0.7, 4: 0.6}[len(cols)]   # the more metals, the softer each fold
            c = blend(cols[0], cols[band], strength * (0.55 if edge else 1)) if band else cols[0]
            o[(x, y)] = lit(c, x, y)
    # a glint at the right end of the ridge
    for x in range(15, -1, -1):
        t = top(x)
        if t:
            o[(x, t[-1])] = blend(lit(cols[0], x, t[-1]), WHITE, 0.55)
            break
    return o


def overlay(alloy_id):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    pixels = base(alloy_id)
    pixels.update(ART[alloy_id][1]())
    for (x, y), c in pixels.items():
        img.putpixel((x, y), tuple(c) + (255,))
    return img


def write_all(ns="silentcrossroads"):
    out = os.path.join(ROOT, f"assets/{ns}/textures/item/alloy")
    os.makedirs(out, exist_ok=True)
    for alloy_id in ART:
        overlay(alloy_id).save(os.path.join(out, f"{alloy_id}.png"))


def preview(path, ids=None, scale_=10, cols=6):
    """A sheet of the ingots as they look in game, enlarged, on the inventory gray."""
    ids = ids or list(ART)
    cols = min(cols, len(ids))
    sheet = Image.new("RGBA", (cols * 18 * scale_, ((len(ids) + cols - 1) // cols) * 18 * scale_), (139, 139, 139, 255))
    for n, alloy_id in enumerate(ids):
        sheet.alpha_composite(overlay(alloy_id).resize((16 * scale_, 16 * scale_), Image.NEAREST),
                              ((n % cols) * 18 * scale_ + scale_, (n // cols) * 18 * scale_ + scale_))
    sheet.save(path)


if __name__ == "__main__":
    write_all()
    if len(sys.argv) > 1:
        preview(sys.argv[1])
