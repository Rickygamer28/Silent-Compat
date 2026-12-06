"""Generates the Foundry data for Silent Crossroads' molten metals: fluid tags, common item tags,
melting and casting recipes, and Productive Metalworks unit map entries.
Run: python3 tools/gen_molten.py
"""
import json
import os

ROOT = os.path.join(os.path.dirname(__file__), "..", "src/main/resources")
NS = "silentcrossroads"
PMW = "productivemetalworks"

# name: (mod, ingot item, block item, raw tag or None, raw mB, melt temperature, English name)
METALS = {
    "fiery": ("twilightforest", "twilightforest:fiery_ingot", "twilightforest:fiery_block", None, 0, 1300, "Molten Fiery Metal"),
    "ironwood": ("twilightforest", "twilightforest:ironwood_ingot", "twilightforest:ironwood_block", "c:raw_materials/ironwood", 180, 900, "Molten Ironwood"),
    "knightmetal": ("twilightforest", "twilightforest:knightmetal_ingot", "twilightforest:knightmetal_block", "c:raw_materials/knightmetal", 90, 1100, "Molten Knightmetal"),
    "steeleaf": ("twilightforest", "twilightforest:steeleaf_ingot", "twilightforest:steeleaf_block", None, 0, 700, "Molten Steeleaf"),
    "ignitium": ("cataclysm", "cataclysm:ignitium_ingot", "cataclysm:ignitium_block", None, 0, 1500, "Molten Ignitium"),
    "witherite": ("cataclysm", "cataclysm:witherite_ingot", "cataclysm:witherite_block", None, 0, 1400, "Molten Witherite"),
}
INGOT, BLOCK = 90, 810


def write(path, obj):
    path = os.path.join(ROOT, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w") as f:
        json.dump(obj, f, indent=2)
        f.write("\n")


def loaded(*mods):
    return [{"type": "neoforge:mod_loaded", "modid": m} for m in mods]


def tag_not_empty(tag):
    return {"type": "neoforge:not", "value": {"type": "neoforge:tag_empty", "tag": tag}}


def melting(name, tag, amount, temp, mod):
    return {
        "neoforge:conditions": loaded(PMW, mod) + [tag_not_empty(tag)],
        "type": f"{PMW}:item_melting",
        "ingredient": {"tag": tag},
        "maximum_temperature": 0,
        "minimum_temperature": temp,
        "result": [{"amount": amount, "id": f"{NS}:molten_{name}"}],
    }


units = {}
lang = {}
for name, (mod, ingot, block, raw_tag, raw_mb, temp, english) in METALS.items():
    fluid = f"{NS}:molten_{name}"
    fluid_tag = f"c:molten_{name}"
    ingot_tag, block_tag = f"c:ingots/{name}", f"c:storage_blocks/{name}"

    # Common tags, so other mods (and unification) can use them; optional entries never break loading
    write(f"data/c/tags/fluid/molten_{name}.json", {"replace": False, "values": [{"id": fluid, "required": False}]})
    write(f"data/c/tags/item/ingots/{name}.json", {"replace": False, "values": [{"id": ingot, "required": False}]})
    write(f"data/c/tags/item/storage_blocks/{name}.json", {"replace": False, "values": [{"id": block, "required": False}]})

    # Melting
    write(f"data/{NS}/recipe/melting/{name}_ingot.json", melting(name, ingot_tag, INGOT, temp, mod))
    write(f"data/{NS}/recipe/melting/{name}_block.json", melting(name, block_tag, BLOCK, temp, mod))
    if raw_tag:
        write(f"data/{NS}/recipe/melting/{name}_raw.json", melting(name, raw_tag, raw_mb, temp, mod))

    # Casting: ingot on a casting table, block in a casting basin
    write(f"data/{NS}/recipe/casting/{name}_ingot.json", {
        "neoforge:conditions": loaded(PMW, mod),
        "type": f"{PMW}:item_casting",
        "cast": {"item": f"{PMW}:ingot_cast"},
        "consume_cast": False,
        "fluid": {"amount": INGOT, "tag": fluid_tag},
        "result": {"count": 1, "id": ingot},
    })
    write(f"data/{NS}/recipe/casting/{name}_block.json", {
        "neoforge:conditions": loaded(PMW, mod),
        "type": f"{PMW}:block_casting",
        "cast": [],
        "consume_cast": False,
        "fluid": {"amount": BLOCK, "tag": fluid_tag},
        "result": {"count": 1, "id": block},
    })

    units[fluid] = {"neoforge:conditions": loaded(PMW),
                    "units": [{"amount": 10, "unit": "nugget"}, {"amount": INGOT, "unit": "ingot"}, {"amount": BLOCK, "unit": "block"}]}
    lang[f"fluid_type.{NS}.molten_{name}"] = english

# Unit map: keep the molten alloy entry
path = f"data/{PMW}/data_maps/fluid/unit_map.json"
existing = json.load(open(os.path.join(ROOT, path)))
existing["values"].update(units)
write(path, existing)

lang_path = f"assets/{NS}/lang/en_us.json"
d = json.load(open(os.path.join(ROOT, lang_path)))
d.update(lang)
write(lang_path, d)
print(f"generated data for {len(METALS)} molten metals")
