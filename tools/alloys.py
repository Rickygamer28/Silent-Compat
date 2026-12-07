"""Generates the Crossroads alloys from alloy_defs.py: material files, item tags, recipes, models, textures, lang and
the alloys.json list the mod reads to register the ingots. Run after add_metals.py and parts.py, before traits.py.
"""
import copy
import json
import os
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(__file__))
from alloy_defs import ALLOYS  # noqa: E402

ROOT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources")
NS = "silentcrossroads"
MATS = os.path.join(ROOT, f"data/{NS}/silentgear_materials")
TOP = "unobtainium_vibranium_alloy"  # the strongest material; alloys stay just under it

SCALED = ("durability", "attack_damage", "harvest_speed", "armor", "armor_toughness", "armor_durability",
          "magic_damage", "magic_armor", "ranged_damage")
STAGE_ORDER = "EMLX"


def load(mid):
    return json.load(open(os.path.join(MATS, f"{mid}.json")))


def write(path, obj):
    full = os.path.join(ROOT, path)
    os.makedirs(os.path.dirname(full), exist_ok=True)
    with open(full, "w") as f:
        json.dump(obj, f, indent=2, sort_keys=True)
        f.write("\n")


def tier_rank(mat):
    tier = mat["properties"].get("silentgear:main", {}).get("harvest_tier", {})
    return int(tier.get("level_hint", 0)) if isinstance(tier, dict) else 0


def num(v):
    return v if isinstance(v, (int, float)) and not isinstance(v, bool) else None


def alloy_material(alloy):
    a, b = (load(p) for p in alloy.parents)
    top = load(TOP)["properties"]["silentgear:main"]
    strong, weak = (a, b) if tier_rank(a) >= tier_rank(b) else (b, a)
    mat = copy.deepcopy(strong)
    main = mat["properties"]["silentgear:main"]
    sm, wm = strong["properties"]["silentgear:main"], weak["properties"].get("silentgear:main", {})
    old_armor = num(main.get("armor")) or 0
    for key in SCALED:
        x, y = num(sm.get(key)), num(wm.get(key))
        if x is None:
            continue
        best = max(x, y if y is not None else x) * 1.05
        cap = num(top.get(key))
        if cap:
            best = min(best, cap * 0.97)
        main[key] = float(round(best)) if key in ("durability", "armor", "armor_durability", "magic_armor") \
            else round(best * 2) / 2
    main["enchantment_value"] = max(num(sm.get("enchantment_value")) or 0, num(wm.get("enchantment_value")) or 0)
    main["rarity"] = float((num(sm.get("rarity")) or 0) + 5)
    pieces = [k for k in ("armor/helmet", "armor/chestplate", "armor/leggings", "armor/boots") if k in main]
    if pieces and old_armor:
        total = sum(main[k] for k in pieces) or 1
        scaled = {k: main[k] * main["armor"] / total for k in pieces}
        rounded = {k: max(1, round(v)) for k, v in scaled.items()}
        diff = int(main["armor"] - sum(rounded.values()))
        for k in sorted(pieces, key=lambda k: -(scaled[k] % 1))[:abs(diff)]:
            rounded[k] += 1 if diff > 0 else -1
        for k in pieces:
            main[k] = float(rounded[k])
    for prop in mat["properties"].values():
        prop.pop("traits", None)
    mat["crafting"]["ingredient"] = {"tag": f"c:ingots/{alloy.id}"}
    mat["crafting"]["categories"] = sorted(set(mat["crafting"].get("categories", [])) - {"casting"} | {"metal"})
    mat["display"]["color"] = "#FF" + alloy.colors[0].upper()
    mat["display"]["name"] = {"translate": f"material.{NS}.{alloy.id}"}
    return mat, a, b


def ingot_texture(colors, path):
    """A 16x16 ingot in the usual shape, shaded from the first color to the second."""
    shape = [
        "................",
        "................",
        "................",
        "................",
        "......#######...",
        ".....#hhhhhhh#..",
        "....#hlllllll##.",
        "...#hlllllll#d#.",
        "..#hmmmmmmm#dd#.",
        "..#mmmmmmmm#d#..",
        "..#mmmmmmmm##...",
        "..##########....",
        "................",
        "................",
        "................",
        "................",
    ]
    c1 = tuple(int(colors[0][i:i + 2], 16) for i in (0, 2, 4))
    c2 = tuple(int(colors[1][i:i + 2], 16) for i in (0, 2, 4))

    def mix(t, light):
        base = tuple(round(c1[i] * (1 - t) + c2[i] * t) for i in range(3))
        return tuple(max(0, min(255, round(v * light))) for v in base) + (255,)

    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(shape):
        for x, ch in enumerate(row):
            t = x / 15
            color = {"#": mix(t, 0.45), "h": mix(t, 1.35), "l": mix(t, 1.1), "m": mix(t, 0.9),
                     "d": mix(t, 0.65)}.get(ch)
            if color:
                img.putpixel((x, y), color)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)


def molten_of(ingredient):
    """The Foundry fluid tag a parent melts into, from the melting recipes add_metals.py wrote."""
    tag = ingredient.get("tag")
    for f in sorted(os.listdir(os.path.join(ROOT, f"data/{NS}/recipe/melting"))):
        r = json.load(open(os.path.join(ROOT, f"data/{NS}/recipe/melting", f)))
        if r["ingredient"].get("tag") == tag:
            return "c:" + r["result"][0]["id"].split(":", 1)[1]  # its common fluid tag, c:molten_<metal>
    raise SystemExit(f"no molten metal for {tag}")


def main():
    lang_path = os.path.join(ROOT, f"assets/{NS}/lang/en_us.json")
    lang = json.load(open(lang_path))
    listing = []
    for alloy in ALLOYS:
        mat, a, b = alloy_material(alloy)
        write(f"data/{NS}/silentgear_materials/{alloy.id}.json", mat)
        item = f"{NS}:{alloy.id}_ingot"
        write(f"data/c/tags/item/ingots/{alloy.id}.json", {"replace": False, "values": [{"id": item, "required": False}]})
        conditions = [{"type": "neoforge:mod_loaded", "modid": m} for m in alloy.mods]
        # with Productive Metalworks the Gear Forge makes it instead (add_metals.py writes those recipes)
        conditions.append({"type": "neoforge:not", "value": {"type": "neoforge:mod_loaded", "modid": "productivemetalworks"}})
        ing_a, ing_b = a["crafting"]["ingredient"], b["crafting"]["ingredient"]
        write(f"data/{NS}/recipe/alloy/{alloy.id}.json", {
            "neoforge:conditions": conditions, "type": "minecraft:crafting_shapeless", "category": "misc",
            "ingredients": [ing_a, ing_a, ing_b, ing_b, {"item": alloy.catalyst}],
            "result": {"id": item, "count": 2}})
        write(f"assets/{NS}/models/item/{alloy.id}_ingot.json",
              {"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:item/{alloy.id}_ingot"}})
        ingot_texture(alloy.colors, os.path.join(ROOT, f"assets/{NS}/textures/item/{alloy.id}_ingot.png"))
        lang[f"material.{NS}.{alloy.id}"] = alloy.name
        lang[f"item.{NS}.{alloy.id}_ingot"] = f"{alloy.name} Ingot"
        listing.append({"id": alloy.id, "mods": list(alloy.mods), "catalyst": alloy.catalyst,
                        "inputs": [molten_of(ing_a), molten_of(ing_b)], "output": f"{NS}:molten_{alloy.id}"})
    write(f"assets/{NS}/lang/en_us.json", lang)
    write(f"assets/{NS}/alloys.json", listing)
    print(len(ALLOYS), "alloys")


if __name__ == "__main__":
    main()
