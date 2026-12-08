"""Item textures for the Silent Crossroads alloy ingots: iridescent fusions of their parent metals.

An alloy ingot is painted whole in the ingot shape (REGIONS). Its color flows smoothly along the bar through each
of its parent metals in turn, with no seams, mixed like paint (in OKLab) so the hues stay vivid where they meet.
Every pixel is shaded with the parents' own color ramps (alloy_palettes.py, sampled from their item textures:
only the colors), so the alloy keeps the hue shifts of the metals it came from: darkest on the outline, darker
down the side, a bright ridge along the front edge of the top face. Where a parent's own texture has a signature
detail, the alloy shows it where it sits on that metal's own ingot: Fiery metal's and Red Matter's glowing outline, ignitium's
flame stripes, an ice dragonsteel crystal, lightning dragonsteel's horns, enderite's veins, starmetal's stars. The painting is layer 1 of the item model and
covers the whole ingot; layer 0 is the vanilla iron ingot, tinted, which only shows if a resource pack removes it.

Run on its own to write the textures:  python3 tools/alloy_art.py
With a path, it also renders a preview sheet:  python3 tools/alloy_art.py preview.png
"""
import math
import os
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from alloy_palettes import PARENTS  # noqa: E402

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


def blend(a, b, t):
    return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3))


def lum(c):
    return 0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2]


WHITE, NIGHT = (255, 255, 255), (8, 6, 18)
CELLS = [(x, y) for y in range(16) for x in range(16) if region(x, y) != "."]


def column(x):
    return [y for y in range(16) if region(x, y) != "."]


def top(x):
    """The top-face pixels of column x, from the back edge to the front edge."""
    return [y for y in column(x) if region(x, y) == "t"]


def side(x):
    """The side-face pixels of column x, below the top face."""
    t = top(x)
    return [y for y in column(x) if region(x, y) == "s" and (not t or y > t[-1])]



# ---- mixing colors like paint, in OKLab, keeping them as vivid as their parents ----

def _lin(c):
    c = c / 255
    return c / 12.92 if c <= 0.04045 else ((c + 0.055) / 1.055) ** 2.4


def _srgb(c):
    c = max(0.0, min(1.0, c))
    return round(255 * (12.92 * c if c <= 0.0031308 else 1.055 * c ** (1 / 2.4) - 0.055))


def to_lab(rgb):
    r, g, b = (_lin(v) for v in rgb)
    l_ = (0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b) ** (1 / 3)
    m_ = (0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b) ** (1 / 3)
    s_ = (0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b) ** (1 / 3)
    return (0.2104542553 * l_ + 0.7936177850 * m_ - 0.0040720468 * s_,
            1.9779984951 * l_ - 2.4285922050 * m_ + 0.4505937099 * s_,
            0.0259040371 * l_ + 0.7827717662 * m_ - 0.8086757660 * s_)


def from_lab(lab):
    L, a, b = lab
    l_ = (L + 0.3963377774 * a + 0.2158037573 * b) ** 3
    m_ = (L - 0.1055613458 * a - 0.0638541728 * b) ** 3
    s_ = (L - 0.0894841775 * a - 1.2914855480 * b) ** 3
    return (_srgb(4.0767416621 * l_ - 3.3077115913 * m_ + 0.2309699292 * s_),
            _srgb(-1.2684380046 * l_ + 2.6097574011 * m_ - 0.3413193965 * s_),
            _srgb(-0.0041960863 * l_ - 0.7034186147 * m_ + 1.7076147010 * s_))


def mix(colors, weights):
    """A weighted mix that keeps the chroma: averaging opposite hues would go gray, so the result gets the parents'
    average saturation back."""
    labs = [to_lab(c) for c in colors]
    tot = sum(weights)
    L = sum(w * l[0] for w, l in zip(weights, labs)) / tot
    a = sum(w * l[1] for w, l in zip(weights, labs)) / tot
    b = sum(w * l[2] for w, l in zip(weights, labs)) / tot
    chroma = sum(w * math.hypot(l[1], l[2]) for w, l in zip(weights, labs)) / tot
    have = math.hypot(a, b)
    if have > 1e-6:
        k = min(chroma / have, 1.6)
        a, b = a * k, b * k
    return from_lab((L, a, b))


# ---- the parents' ramps ----

def ramp(parent):
    """Six shades, dark to light, spread out enough to shade an ingot even when the metal itself is flat."""
    shades = [hexrgb(c) for c in PARENTS[parent][0]]
    out = [shades[0]]
    for c in shades[1:]:
        prev = out[-1]
        if lum(c) < lum(prev) + 14:                  # too close to the shade below: lift it
            c = blend(c, WHITE, min(0.5, (lum(prev) + 14 - lum(c)) / 255 + 0.06))
        out.append(c)
    if lum(out[0]) > 70:                             # an outline needs to be dark
        out[0] = blend(out[0], NIGHT, 0.55)
    return out


def accent(parent):
    return hexrgb(PARENTS[parent][1])


# ---- along the bar ----

_T = {}


def along(x, y):
    """0 at the bar's left end, 1 at its right end (the bar runs up and to the right)."""
    if not _T:
        raw = {(cx, cy): cx - 0.4 * cy for cx, cy in CELLS}
        lo, hi = min(raw.values()), max(raw.values())
        _T.update({k: (v - lo) / (hi - lo) for k, v in raw.items()})
    return _T[(x, y)]


def shade_index(x, y):
    """Which shade of the ramp a pixel takes, from its place on the ingot (0 darkest .. 5 lightest): a bright ridge
    along the front edge of the top face, the top face a little darker toward the back, the side darker the lower it
    goes, the outline darkest."""
    r = region(x, y)
    if r == "o":
        return 0.35 if y < 8 else 0.0
    if r == "t":
        t = top(x)
        if y == t[-1]:
            return 4.7
        return 3.0 if y == t[0] else 3.5
    sd = side(x)
    k = sd.index(y) if y in sd else 0
    return (2.4, 1.7, 1.2, 0.9)[min(k, 3)]


def shade(rmp, i):
    lo = min(int(i), 5)
    hi = min(lo + 1, 5)
    return blend(rmp[lo], rmp[hi], i - lo)


# ---- the ingot ----

def paint(alloy):
    """The color at each point of the bar flows from one parent to the next (smoothstep between neighbors)."""
    ramps = [ramp(p) for p in alloy.parents]
    n = len(ramps)
    o = {}
    for x, y in CELLS:
        i = shade_index(x, y)
        if n == 1:
            o[(x, y)] = shade(ramps[0], i)
            continue
        t = along(x, y) * (n - 1)
        k = min(int(t), n - 2)
        f = t - k
        f = f * f * (3 - 2 * f)
        o[(x, y)] = mix([shade(ramps[k], i), shade(ramps[k + 1], i)], [1 - f, f])
    details(o, alloy)
    return o


# ---- each parent's signature detail, drawn where it sits on that metal's own ingot ----
# Drawn by hand for this ingot shape (no pixels taken from the other mods): Fiery metal's glow runs round the whole
# outline, the ice dragonsteel crystal grows over the right end, enderite's crack runs the length of the bar, ...

TOP_EDGE = {x: min(column(x)) for x in range(16) if column(x)}
UNDER = {(x, y) for x, y in CELLS if region(x, y) == "o" and y >= 9} | {(15, 7), (15, 8), (15, 9)}


def _put(o, c, color):
    if 0 <= c[0] < 16 and 0 <= c[1] < 16:
        o[c] = color


def rim(o, rmp, acc):
    """The whole outline glows, brightest at the lit corners (top right, left end, middle of the underside)."""
    hot = {(10, 2), (11, 2), (0, 6), (0, 7), (4, 13), (5, 13)}
    for x, y in CELLS:
        if region(x, y) == "o":
            if (x, y) in hot:
                o[(x, y)] = blend(acc, WHITE, 0.6)
            elif y < 8 or x <= 1:
                o[(x, y)] = blend(acc, WHITE, 0.15)
            else:
                o[(x, y)] = blend(acc, rmp[1], 0.25)


def underglow(o, rmp, acc):
    for x, y in UNDER:
        o[(x, y)] = blend(acc, rmp[0], 0.2)
    for x in range(16):
        sd = side(x)
        if sd and x >= 3:
            o[(x, sd[-1])] = blend(o[(x, sd[-1])], acc, 0.55)


def flame_bands(o, rmp, acc):
    """A few bands of flame along the top face, following the bar's length."""
    for x, y in CELLS:
        if region(x, y) != "t":
            continue
        v = y + 0.4 * x
        if round(v) % 3 == 0 and y != top(x)[-1]:
            o[(x, y)] = blend(acc, WHITE, 0.35)


def ice_crystal(o, rmp, acc):
    """An ice crystal cluster grown over the bar's right end, rising above it."""
    light, mid, deep = blend(acc, WHITE, 0.65), blend(acc, WHITE, 0.25), blend(acc, (10, 40, 60), 0.45)
    for x, y in CELLS:                                   # frost over the right end
        if x >= 10:
            if region(x, y) == "t":
                o[(x, y)] = blend(o[(x, y)], light, 0.55)
            elif region(x, y) == "s":
                o[(x, y)] = blend(o[(x, y)], mid, 0.45)
            else:
                o[(x, y)] = deep
    for c, col in (((11, 1), mid), ((11, 0), light), ((12, 1), deep), ((10, 1), deep),          # tall shard
                   ((13, 3), light), ((13, 2), light), ((13, 1), WHITE), ((14, 3), deep), ((12, 2), mid),
                   ((14, 4), mid), ((9, 2), mid), ((9, 1), light)):
        _put(o, c, col)


def horns(o, rmp, acc):
    """Two horns off the top edge, with the bolt's color running down the bar under them."""
    bright, tip = blend(acc, WHITE, 0.3), blend(acc, WHITE, 0.8)
    for x, (dx1, dx2) in ((5, (0, 1)), (11, (0, 1))):
        y0 = TOP_EDGE[x]
        _put(o, (x, y0 - 1), bright)
        _put(o, (x, y0 - 2), bright)
        _put(o, (x + dx2, y0 - 3), tip)
        for y in top(x):
            o[(x, y)] = blend(o[(x, y)], acc, 0.6)
        for y in side(x)[:2]:
            o[(x, y)] = blend(o[(x, y)], acc, 0.45)


def veins(o, rmp, acc):
    """A glowing crack running the length of the bar, forking twice."""
    path = [(2, 8), (3, 8), (4, 7), (5, 7), (6, 8), (7, 8), (8, 7), (9, 7), (10, 6), (11, 6), (12, 5), (13, 6)]
    forks = [(6, 9), (6, 10), (10, 7), (10, 8), (11, 9)]
    for i, c in enumerate(path):
        if c in o and region(*c) != "o":
            o[c] = blend(acc, WHITE, 0.45) if i in (4, 9) else acc
    for c in forks:
        if c in o and region(*c) != "o":
            o[c] = blend(acc, rmp[1], 0.3)


def stars(o, rmp, acc):
    for i, c in enumerate(((3, 7), (6, 6), (9, 5), (12, 6), (8, 9), (4, 10))):
        if c in o and region(*c) != "o":
            o[c] = blend(rmp[5], WHITE, 0.6) if i % 2 == 0 else blend(acc, WHITE, 0.35)


def sheen(o, rmp, acc):
    for x, y in CELLS:
        if region(x, y) == "t" and (x - y) % 5 == 0:
            o[(x, y)] = blend(o[(x, y)], WHITE, 0.35)


def grain(o, rmp, acc):
    for x, y in CELLS:
        if region(x, y) != "o" and (x * 5 + y * 3) % 7 == 0:
            o[(x, y)] = blend(o[(x, y)], rmp[1] if (x + y) % 2 else rmp[4], 0.55)


DETAILS = {"rim": rim, "underglow": underglow, "stripes": flame_bands, "ice_crystal": ice_crystal, "horns": horns,
           "veins": veins, "stars": stars, "sheen": sheen, "grain": grain}
# drawn in this order, so outlines and crystals go on top of patterns on the face
ORDER = ["grain", "sheen", "stripes", "stars", "veins", "horns", "underglow", "rim", "ice_crystal"]


def details(o, alloy):
    found = [(PARENTS[p][2], p) for p in alloy.parents if PARENTS[p][2]]
    for kind, parent in sorted(found, key=lambda f: ORDER.index(f[0])):
        DETAILS[kind](o, ramp(parent), accent(parent))


def alloys():
    from alloy_defs import ALLOYS
    return {a.id: a for a in ALLOYS}


def tint(alloy_id):
    """The color layer 0 (the vanilla ingot, only seen if our texture is missing) is tinted: its parents' top faces."""
    ramps = [ramp(p) for p in alloys()[alloy_id].parents]
    return "%02X%02X%02X" % mix([r[3] for r in ramps], [1] * len(ramps))


def overlay(alloy_id):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for (x, y), c in paint(alloys()[alloy_id]).items():
        img.putpixel((x, y), tuple(c) + (255,))
    return img


def write_all(ns="silentcrossroads"):
    out = os.path.join(ROOT, f"assets/{ns}/textures/item/alloy")
    os.makedirs(out, exist_ok=True)
    for alloy_id in alloys():
        overlay(alloy_id).save(os.path.join(out, f"{alloy_id}.png"))


def preview(path, ids=None, scale_=10, cols=6):
    """A sheet of the ingots as they look in game, enlarged, on the inventory gray."""
    ids = ids or list(alloys())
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
