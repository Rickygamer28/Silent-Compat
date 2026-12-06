"""Generates Silent Compat's own textures (block overlays and the Gear Forge GUI).

Block textures are overlays drawn on top of Productive Metalworks' black fire bricks
(referenced by the models, not copied), so the Gear Forge matches the Foundry.
Run: python3 tools/make_textures.py
"""
import math
import os
from PIL import Image, ImageDraw

ROOT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "silentcompat", "textures")
BLOCK = os.path.join(ROOT, "block")
GUI = os.path.join(ROOT, "gui")
os.makedirs(BLOCK, exist_ok=True)
os.makedirs(GUI, exist_ok=True)

CLEAR = (0, 0, 0, 0)
IRON_HI = (178, 178, 178, 255)
IRON = (138, 138, 138, 255)
IRON_LO = (88, 88, 88, 255)
IRON_DK = (52, 52, 52, 255)


def frame(img):
    """Iron corner brackets with a rivet each, so the forge reads as reinforced fire bricks."""
    p = img.load()
    hi, mid, lo = (128, 128, 130, 255), (96, 96, 98, 255), (62, 62, 64, 255)
    for (cx, cy, sx, sy) in ((0, 0, 1, 1), (15, 0, -1, 1), (0, 15, 1, -1), (15, 15, -1, -1)):
        for i in range(5):
            p[cx + sx * i, cy] = hi if sy > 0 else lo
            p[cx, cy + sy * i] = hi if sx > 0 else lo
        p[cx + sx, cy + sy] = mid
        p[cx + sx * 2, cy + sy * 2] = hi
        p[cx + sx * 3, cy + sy * 2] = lo
        p[cx + sx * 2, cy + sy * 3] = lo


def bricks_overlay():
    img = Image.new("RGBA", (16, 16), CLEAR)
    frame(img)
    img.save(os.path.join(BLOCK, "gear_forge_bricks_overlay.png"))


def link_overlay():
    img = Image.new("RGBA", (16, 16), CLEAR)
    frame(img)
    p = img.load()
    cx = cy = 7.5
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - cx, y - cy)
            if d <= 2.3:
                p[x, y] = (22, 18, 16, 255)  # pipe opening
            elif d <= 3.4:
                p[x, y] = (122, 70, 40, 255)  # inner lip
            elif d <= 4.6:
                # copper ring, lit from the top left
                light = (cx - x) + (cy - y)
                if light > 2:
                    p[x, y] = (231, 150, 98, 255)
                elif light > -2:
                    p[x, y] = (192, 108, 62, 255)
                else:
                    p[x, y] = (140, 78, 44, 255)
            elif d <= 5.3:
                p[x, y] = (70, 40, 24, 255)  # ring outline
    img.save(os.path.join(BLOCK, "gear_forge_link_overlay.png"))


def cog(p, cx, cy, body, hole, tooth, inner_fill=None):
    for y in range(16):
        for x in range(16):
            dx, dy = x - cx, y - cy
            d = math.hypot(dx, dy)
            a = math.atan2(dy, dx)
            on_tooth = (math.cos(a * 8) > 0.35)
            if d <= 1.6:
                if inner_fill:
                    p[x, y] = inner_fill
                continue
            if d <= 3.6 or (on_tooth and d <= 5.0):
                p[x, y] = body if d <= 3.6 else tooth


def controller_front(on):
    img = Image.new("RGBA", (16, 16), CLEAR)
    p = img.load()
    # metal plate window, like a Foundry controller front
    for y in range(2, 14):
        for x in range(2, 14):
            p[x, y] = IRON
    for i in range(2, 14):
        p[i, 2] = IRON_HI
        p[2, i] = IRON_HI
        p[i, 13] = IRON_LO
        p[13, i] = IRON_LO
    for y in range(4, 12):
        for x in range(4, 12):
            p[x, y] = (56, 30, 18, 255) if on else (40, 40, 42, 255)
    if on:
        # molten glow behind the cog
        for y in range(4, 12):
            for x in range(4, 12):
                d = math.hypot(x - 7.5, y - 7.5)
                p[x, y] = (250, 196, 60, 255) if d < 2.2 else (236, 120, 32, 255) if d < 3.6 else (176, 52, 20, 255)
        cog(p, 7.5, 7.5, (255, 214, 120, 255), None, (232, 140, 40, 255), inner_fill=(255, 244, 190, 255))
    else:
        cog(p, 7.5, 7.5, (150, 150, 150, 255), None, (110, 110, 110, 255), inner_fill=(30, 30, 30, 255))
    img.save(os.path.join(BLOCK, "gear_forge_controller_front_on.png" if on else "gear_forge_controller_front_off.png"))


# ---------------------------------------------------------------- GUI

BG = (198, 198, 198, 255)
WHITE = (255, 255, 255, 255)
SHADOW = (85, 85, 85, 255)
BLACK = (0, 0, 0, 255)
SLOT = (139, 139, 139, 255)
SLOT_DK = (55, 55, 55, 255)


def window(d, w, h):
    d.rectangle((3, 3, w - 4, h - 4), fill=BG)
    d.line((2, 0, w - 4, 0), fill=BLACK)
    d.line((0, 2, 0, h - 4), fill=BLACK)
    d.line((w - 1, 3, w - 1, h - 3), fill=BLACK)
    d.line((3, h - 1, w - 3, h - 1), fill=BLACK)
    d.point([(1, 1), (w - 3, 1), (w - 2, 2), (1, h - 3), (2, h - 2), (w - 2, h - 2)], fill=BLACK)
    d.rectangle((2, 1, w - 4, 2), fill=WHITE)
    d.rectangle((1, 2, 2, h - 4), fill=WHITE)
    d.point([(3, 3)], fill=WHITE)
    d.rectangle((w - 3, 3, w - 2, h - 3), fill=SHADOW)
    d.rectangle((3, h - 3, w - 3, h - 2), fill=SHADOW)
    d.point([(w - 4, h - 4)], fill=SHADOW)
    d.point([(w - 3, 2), (2, h - 3)], fill=BG)


def inset(d, x, y, w, h, fill=SLOT):
    d.rectangle((x, y, x + w - 1, y + h - 1), fill=fill)
    d.line((x, y, x + w - 2, y), fill=SLOT_DK)
    d.line((x, y, x, y + h - 2), fill=SLOT_DK)
    d.line((x + 1, y + h - 1, x + w - 1, y + h - 1), fill=WHITE)
    d.line((x + w - 1, y + 1, x + w - 1, y + h - 1), fill=WHITE)


def gui():
    img = Image.new("RGBA", (256, 256), CLEAR)
    d = ImageDraw.Draw(img)
    W, H = 176, 222
    window(d, W, H)

    # Foundry list, basin gauge, basin list
    inset(d, 7, 17, 88, 86)
    inset(d, 99, 17, 20, 86, fill=(60, 60, 60, 255))
    inset(d, 123, 17, 46, 86)

    # machine slots: alloy input, blueprint, output (output gets a bigger frame)
    inset(d, 7, 105, 18, 18)
    inset(d, 29, 105, 18, 18)
    inset(d, 75, 101, 26, 26)
    inset(d, 79, 105, 18, 18)

    # arrow
    arrow = [(51, 110), (63, 110), (63, 106), (71, 114), (63, 122), (63, 118), (51, 118)]
    d.polygon(arrow, fill=SLOT)

    # player inventory
    for row in range(3):
        for col in range(9):
            inset(d, 7 + col * 18, 139 + row * 18, 18, 18)
    for col in range(9):
        inset(d, 7 + col * 18, 197, 18, 18)

    # gauge tick overlay sprite at (180, 0): 18x84, drawn over the basin fluid
    for i in range(1, 8):
        y = i * 84 // 8
        d.line((180, y, 183, y), fill=(255, 255, 255, 150))
        d.line((194, y, 197, y), fill=(255, 255, 255, 150))
    # filled arrow sprite at (180, 90): 21x17
    d.polygon([(x - 51 + 180, y - 106 + 90) for (x, y) in arrow], fill=(255, 255, 255, 255))

    img.save(os.path.join(GUI, "gear_forge.png"))


bricks_overlay()
link_overlay()
controller_front(False)
controller_front(True)
gui()
print("textures written to", ROOT)
