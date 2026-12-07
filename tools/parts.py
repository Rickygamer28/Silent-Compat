"""Part-only materials: handles (rods), bindings and cords, grips and linings, fletchings, coatings and tips
made from other mods' items. Run after add_metals.py; it writes material files and adds their names to the lang file.

Items that Silent Gear's own materials already accept (c:leathers, c:feathers, c:bones, c:strings) are left out,
so no item matches two materials.
"""
import json
import os

ROOT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources")
NS = "silentcrossroads"


def write(path, obj):
    full = os.path.join(ROOT, path)
    os.makedirs(os.path.dirname(full), exist_ok=True)
    with open(full, "w") as f:
        json.dump(obj, f, indent=2, sort_keys=True)
        f.write("\n")


def op(kind, value):
    return {"operation": kind, "value": float(value)}


def traits(*pairs):
    return [{"conditions": [], "level": lvl, "trait": t if ":" in t else f"silentgear:{t}"} for t, lvl in pairs]


# ---- part templates
def rod(dur=0.1, atk=0.1, speed=0.0, *tr):
    p = {"durability": op("MULTIPLY_TOTAL", dur), "attack_damage": op("MULTIPLY_TOTAL", atk)}
    if speed:
        p["harvest_speed"] = op("MULTIPLY_TOTAL", speed)
    p["traits"] = traits(*tr)
    return p


def binding(repair=0.05, magic_armor=0.0, *tr):
    p = {"repair_efficiency": op("MULTIPLY_BASE", repair)}
    if magic_armor:
        p["magic_armor"] = op("ADD", magic_armor)
    p["traits"] = traits(*tr)
    return p


def cord(draw=0.1):
    return {"draw_speed": op("MULTIPLY_BASE", draw)}


def grip(atk_speed=0.15, speed=0.15, *tr):
    return {"attack_speed": op("ADD", atk_speed), "harvest_speed": op("MULTIPLY_BASE", speed),
            "repair_efficiency": op("MULTIPLY_BASE", 0.1), "traits": traits(*tr)}


def lining(magic_armor=0.0, *tr):
    p = {"traits": traits(*tr)}
    if magic_armor:
        p["magic_armor"] = op("ADD", magic_armor)
    return p


def fletching(speed, accuracy):
    return {"projectile_speed": float(speed), "projectile_accuracy": float(accuracy)}


def coating(armor_dur, toughness, rarity, *tr):
    return {"armor_durability": op("MULTIPLY_TOTAL", armor_dur), "armor_toughness": op("ADD", toughness),
            "rarity": op("ADD", rarity), "traits": traits(*tr)}


def tip(dur, atk, *tr):
    return {"durability": op("ADD", dur), "attack_damage": op("ADD", atk), "traits": traits(*tr)}


# id: (name, colour, categories, items or #tag, {part: properties})
PARTS = {
    # ---- handles
    "treated_wood": ("Treated Wood", 0xFF8A5A32, ["organic", "wood", "basic"], "#c:rods/wooden",
                     {"rod": rod(0.15, 0.1, 0.0, ("flexible", 2), ("sturdy", 1))}),
    "plastic": ("Plastic", 0xFFE8E8E8, ["synthetic", "intermediate"], "#c:rods/plastic",
                {"rod": rod(0.15, 0.05, 0.1, ("flexible", 3), ("light", 1))}),
    "prismarine_rod": ("Prismarine Rod", 0xFF5AB8A8, ["gem", "intermediate"], "#c:rods/prismarine",
                       {"rod": rod(0.1, 0.1, 0.0, ("aquatic", 2))}),
    "netherite_rod": ("Netherite Rod", 0xFF4A3A3A, ["metal", "advanced"], "#c:rods/netherite",
                      {"rod": rod(0.35, 0.2, 0.1, ("fireproof", 1))}),
    "edelwood": ("Edelwood", 0xFF5A4030, ["organic", "wood", "intermediate"], ["forbidden_arcanus:edelwood_stick"],
                 {"rod": rod(0.1, 0.1, 0.0, ("lucky", 1), ("flexible", 2))}),
    "dark_stick": ("Dark Stick", 0xFF2A2030, ["organic", "wood", "intermediate"], ["evilcraft:dark_stick"],
                   {"rod": rod(0.1, 0.15, 0.0, ("cursed", 1), ("flexible", 1))}),
    "ender_dragonbone": ("Dragonbone", 0xFFE8E0D0, ["organic", "advanced"], ["pastel:dragonbone"],
                         {"rod": rod(0.3, 0.3, 0.1, ("flexible", 3), ("fireproof", 1))}),
    "koboleton_bone": ("Koboleton Bone", 0xFFD8C8A8, ["organic", "intermediate"], ["cataclysm:koboleton_bone"],
                       {"rod": rod(0.15, 0.15, 0.0, ("flexible", 2))}),
    "mithminite_handle": ("Mithminite Handle", 0xFF4FB0E8, ["metal", "endgame"], ["thaumadditions:mithminite_handle"],
                          {"rod": rod(0.4, 0.3, 0.2, ("renew", 1), ("stellar", 1))}),
    "ichorcloth_rod": ("Ichorcloth Rod", 0xFFF0C860, ["cloth", "endgame"], ["thaumaturgetinker:ichorcloth_rod"],
                       {"rod": rod(0.35, 0.2, 0.2, ("renew", 1), ("light", 1))}),
    "dielectric_rod": ("Dielectric Rod", 0xFF5A7090, ["synthetic", "intermediate"], ["powah:dielectric_rod"],
                       {"rod": rod(0.1, 0.05, 0.1, ("accelerate", 1))}),

    # ---- bindings and bow strings
    "silk": ("Silk", 0xFFF8F4EC, ["organic", "fiber", "intermediate"], ["crittersandcompanions:silk"],
             {"binding": binding(0.1, 0.0, ("flexible", 2), ("light", 1)), "cord": cord(0.15)}),
    "golden_string": ("Golden String", 0xFFF0D050, ["organic", "fiber", "intermediate"], ["evilcraft:golden_string"],
                      {"binding": binding(0.05, 0.0, ("brilliant", 1), ("flexible", 2)), "cord": cord(0.15)}),
    "enchanted_string": ("Enchanted String", 0xFFC8A0F0, ["organic", "fiber", "intermediate"],
                         ["voidinspire:enchanted_string"],
                         {"binding": binding(0.05, 1.0, ("lucky", 1), ("flexible", 2)), "cord": cord(0.2)}),
    "hemp_fiber": ("Hemp Fiber", 0xFFB8A070, ["organic", "fiber", "basic"], ["immersiveengineering:hemp_fiber"],
                   {"binding": binding(0.1, 0.0, ("flexible", 2)), "cord": cord(0.1)}),
    "soulwoven_silk": ("Soulwoven Silk", 0xFFB070E0, ["organic", "fiber", "advanced"], ["malum:soulwoven_silk"],
                       {"binding": binding(0.1, 2.0, ("holy", 1), ("flexible", 3)), "cord": cord(0.2)}),
    "taint_fibre": ("Taint Fibre", 0xFF7A3A8A, ["organic", "fiber", "intermediate"],
                    ["thaumaturge:taint_fibre", "thaumictwilight:tainted_twilight_fibre"],
                    {"binding": binding(0.05, 1.0, ("cursed", 1), ("flexible", 2)), "cord": cord(0.15)}),
    "red_thread": ("Red Thread", 0xFFC83030, ["organic", "fiber", "intermediate"], ["twilightforest:red_thread"],
                   {"binding": binding(0.1, 0.0, ("lucky", 1), ("flexible", 2)), "cord": cord(0.15)}),
    "rope": ("Rope", 0xFFA88A5A, ["organic", "fiber", "basic"],
             ["#c:ropes", "create:rope", "quark:rope"],
             {"binding": binding(0.05, 0.0, ("sturdy", 1), ("flexible", 1)), "cord": cord(0.05)}),
    "wild_vines": ("Wild Vines", 0xFF4A8A3A, ["organic", "fiber", "basic"],
                   ["quark:cut_vine", "hexerei:willow_vines", "antarchy:creepvine", "antarchy:gorevine",
                    "antarchy:molting_vines", "antarchy:spiraling_vines", "allthemodium:ancient_cavevines"],
                   {"binding": binding(0.05, 0.0, ("organic", 1), ("flexible", 1)), "cord": cord(0.05)}),

    # ---- grips and armor linings
    "troll_leather": ("Troll Leather", 0xFF6A7A5A, ["organic", "cloth", "advanced"],
                      ["iceandfire:troll_leather_forest", "iceandfire:troll_leather_frost",
                       "iceandfire:troll_leather_mountain"],
                      {"grip": grip(0.2, 0.15, ("flexible", 3), ("hard", 1)),
                       "lining": lining(0.0, ("flexible", 3), ("sturdy", 1))}),
    "hemp_fabric": ("Hemp Fabric", 0xFFC8B080, ["organic", "cloth", "basic"], ["immersiveengineering:hemp_fabric"],
                    {"grip": grip(0.1, 0.1, ("flexible", 2)), "lining": lining(0.0, ("flexible", 2), ("light", 1))}),
    "bonded_leather": ("Bonded Leather", 0xFF905A3A, ["organic", "cloth", "basic"],
                       ["quark:bonded_leather", "quark:bonded_rabbit_hide"],
                       {"grip": grip(0.15, 0.15, ("flexible", 3)), "lining": lining(0.0, ("flexible", 4))}),
    "ravager_hide": ("Ravager Hide", 0xFF5A4A40, ["organic", "cloth", "intermediate"],
                     ["quark:ravager_hide", "quark:bonded_ravager_hide"],
                     {"grip": grip(0.2, 0.2, ("heavy", 1), ("flexible", 2)),
                      "lining": lining(0.0, ("bastion", 1), ("flexible", 2))}),
    "kangaroo_hide": ("Kangaroo Hide", 0xFFB07A4A, ["organic", "cloth", "basic"], ["alexsmobs:kangaroo_hide"],
                      {"grip": grip(0.2, 0.1, ("flexible", 3)), "lining": lining(0.0, ("flexible", 3), ("light", 1))}),
    "werewolf_fur": ("Werewolf Fur", 0xFF5A4A3A, ["organic", "cloth", "intermediate"], ["evilcraft:werewolf_fur"],
                     {"grip": grip(0.15, 0.15, ("jagged", 1), ("flexible", 2)),
                      "lining": lining(0.0, ("snow_walker", 1), ("flexible", 3))}),
    "antlion_fur": ("Antlion Fur", 0xFFC8A870, ["organic", "cloth", "intermediate"], ["companions:antlion_fur"],
                    {"grip": grip(0.15, 0.1, ("heat_resistant", 1), ("flexible", 2)),
                     "lining": lining(0.0, ("flexible", 3), ("heat_resistant", 1))}),
    "zeith_fur": ("Zeith Fur", 0xFFE8E8F8, ["organic", "cloth", "advanced"], ["thaumadditions:zeith_fur"],
                  {"grip": grip(0.2, 0.15, ("snow_walker", 1), ("flexible", 3)),
                   "lining": lining(2.0, ("snow_walker", 1), ("flexible", 3))}),
    "thaumic_fabric": ("Thaumic Fabric", 0xFF8A70C8, ["cloth", "intermediate"],
                       ["thaumaturge:fabric", "hexerei:cloth", "hexerei:infused_fabric"],
                       {"grip": grip(0.1, 0.1, ("flexible", 2)), "lining": lining(2.0, ("flexible", 2))}),
    "adaminite_fabric": ("Adaminite Fabric", 0xFFD8405A, ["cloth", "endgame"], ["thaumadditions:adaminite_fabric"],
                         {"grip": grip(0.25, 0.2, ("renew", 1), ("flexible", 3)),
                          "lining": lining(4.0, ("renew", 1), ("flexible", 3))}),
    "mithminite_fabric": ("Mithminite Fabric", 0xFF4FB0E8, ["cloth", "endgame"],
                          ["thaumadditions:mithminite_fabric"],
                          {"grip": grip(0.3, 0.25, ("renew", 2), ("flexible", 3)),
                           "lining": lining(6.0, ("renew", 2), ("flexible", 3))}),
    "enchanted_fabric": ("Enchanted Fabric", 0xFF9A70E0, ["cloth", "advanced"],
                         ["voidinspire:enchanted_thaumic_fabric", "voidinspire:enchanted_void_fabric"],
                         {"grip": grip(0.2, 0.15, ("lucky", 1), ("flexible", 2)),
                          "lining": lining(3.0, ("void_ward", 1), ("flexible", 2))}),
    "ichor_cloth": ("Ichor Cloth", 0xFFF0C860, ["cloth", "endgame"],
                    ["thaumaturgetinker:ichor_cloth", "thaumaturgetinker:spell_cloth"],
                    {"grip": grip(0.3, 0.25, ("renew", 1), ("flexible", 3)),
                     "lining": lining(6.0, ("renew", 1), ("light", 1))}),
    "disjunction_cloth": ("Disjunction Cloth", 0xFF7A8AC8, ["cloth", "advanced"],
                          ["thaumaturgicwonders:disjunction_cloth"],
                          {"grip": grip(0.2, 0.15, ("cure_poison", 1), ("flexible", 2)),
                           "lining": lining(3.0, ("cure_poison", 1), ("flexible", 2))}),
    "emperors_cloth": ("Emperor's Cloth", 0xFFC8A040, ["cloth", "advanced"], ["twilightforest:emperors_cloth"],
                       {"grip": grip(0.2, 0.15, ("brilliant", 1), ("flexible", 2)),
                        "lining": lining(2.0, ("brilliant", 1), ("flexible", 2))}),

    # ---- arrow fletching (feathers already tagged c:feathers stay with Silent Gear's feather)
    "amphithere_feather": ("Amphithere Feather", 0xFF60C890, ["organic", "advanced"], ["iceandfire:amphithere_feather"],
                           {"fletching": fletching(1.2, 1.1)}),
    "stymphalian_feather": ("Stymphalian Feather", 0xFFA8A090, ["organic", "advanced"],
                            ["iceandfire:stymphalian_bird_feather"], {"fletching": fletching(1.1, 1.2)}),

    # ---- coatings: scales over armor and tools
    "arcane_dragon_scale": ("Arcane Dragon Scale", 0xFF7A4AB0, ["organic", "advanced"],
                            ["forbidden_arcanus:dragon_scale", "forbidden_arcanus:golden_dragon_scale",
                             "forbidden_arcanus:silver_dragon_scale", "forbidden_arcanus:aquatic_dragon_scale"],
                            {"coating": coating(0.25, 2.0, 15, ("fireproof", 1), ("brilliant", 1))}),
    "ender_dragon_scale": ("Ender Dragon Scale", 0xFF3A2A50, ["organic", "endgame"], ["quark:dragon_scale"],
                           {"coating": coating(0.35, 3.0, 25, ("void_ward", 1), ("fireproof", 1))}),
    "sea_serpent_scale": ("Sea Serpent Scale", 0xFF3A8AB0, ["organic", "advanced"],
                          [f"iceandfire:sea_serpent_scales_{c}" for c in
                           ("blue", "bronze", "deepblue", "green", "purple", "red", "teal")],
                          {"coating": coating(0.2, 2.0, 15, ("aquatic", 2), ("swift_swim", 1))}),
    "shiny_scale": ("Shiny Scale", 0xFFE0E8F0, ["organic", "intermediate"], ["iceandfire:shiny_scales"],
                    {"coating": coating(0.1, 1.0, 10, ("lustrous", 1))}),
    "great_naga_scale": ("Great Naga Scale", 0xFF3A7A3A, ["organic", "advanced"], ["thaumictwilight:great_naga_scale"],
                         {"coating": coating(0.25, 2.5, 15, ("sturdy", 2))}),
    "lizzy_scale": ("Lizzy Scale", 0xFF7AA05A, ["organic", "intermediate"], ["knightquest:lizzy_scale"],
                    {"coating": coating(0.15, 1.0, 10, ("flexible", 1))}),
    "monarch_scale": ("Monarch Scale", 0xFF8A3A3A, ["organic", "endgame"],
                      ["antarchy:king_scale", "antarchy:queen_scale"],
                      {"coating": coating(0.3, 3.0, 20, ("bastion", 1), ("hard", 1))}),
    "nightmare_scale": ("Nightmare Scale", 0xFF2A1A3A, ["organic", "endgame"], ["antarchy:nightmare_scale"],
                        {"coating": coating(0.3, 3.0, 20, ("cursed", 1), ("void_ward", 1))}),
    "elderscale": ("Elderscale", 0xFF5A7A8A, ["organic", "advanced"], ["starcatcher:elderscale"],
                   {"coating": coating(0.2, 2.0, 15, ("aquatic", 1), ("sturdy", 1))}),
    "soulscale": ("Soulscale", 0xFF5AD0E0, ["organic", "advanced"], ["tide:soulscale"],
                  {"coating": coating(0.2, 1.5, 15, ("holy", 1), ("light", 1))}),

    # ---- Draconic Evolution's chaos shard, the ingredient of Draconic Additions' Chaos Heart
    "chaos_shard": ("Chaos Shard", 0xFF5A0A18, ["gem", "endgame"], ["draconicevolution:chaos_shard"],
                    {"tip": tip(400, 3.0, ("mighty", 1)),
                     "coating": coating(0.4, 4.0, 30, ("void_ward", 1), ("mighty", 1))}),

    # ---- tips: teeth, claws and fangs
    "thrasher_tooth": ("Thrasher Tooth", 0xFFE8E0D0, ["organic", "intermediate"], ["upgrade_aquatic:thrasher_tooth"],
                      {"tip": tip(60, 1.0, ("jagged", 1))}),
    "karkinos_claw": ("Karkinos Claw", 0xFFC84A3A, ["organic", "advanced"], ["hybrid_aquatic:karkinos_claw"],
                      {"tip": tip(120, 1.5, ("crushing", 1))}),
    "lava_crab_claw": ("Lava Crab Claw", 0xFFE0602A, ["organic", "intermediate"], ["starcatcher:lava_crab_claw"],
                       {"tip": tip(80, 1.0, ("fiery", 1))}),
    "basilisk_fang": ("Basilisk Fang", 0xFF4A8A3A, ["organic", "advanced"], ["antarchy:basilisk_fang"],
                      {"tip": tip(100, 1.5, ("venom", 2))}),
    "mantis_claw": ("Mantis Claw", 0xFF6AB04A, ["organic", "advanced"], ["antarchy:mantis_claw"],
                    {"tip": tip(100, 2.0, ("jagged", 2))}),
    "kraken_tooth": ("Kraken Tooth", 0xFF3A6A8A, ["organic", "endgame"], ["antarchy:kraken_tooth"],
                     {"tip": tip(160, 2.5, ("aquatic", 1), ("jagged", 1))}),
    "worm_tooth": ("Worm Tooth", 0xFFC8B090, ["organic", "intermediate"], ["antarchy:worm_tooth"],
                   {"tip": tip(70, 1.0, ("chipping", 1))}),
    "naga_fang": ("Naga Fang", 0xFF4AB07A, ["organic", "advanced"], ["mowziesmobs:naga_fang"],
                  {"tip": tip(100, 1.5, ("venom", 1))}),
}


def main():
    lang_path = os.path.join(ROOT, f"assets/{NS}/lang/en_us.json")
    lang = json.load(open(lang_path))
    for mid, (name, color, cats, source, parts) in PARTS.items():
        if isinstance(source, str):
            ingredient = {"tag": source[1:]}
        else:
            tag = f"{NS}:materials/{mid}"
            write(f"data/{NS}/tags/item/materials/{mid}.json",
                  {"replace": False, "values": [{"id": i, "required": False} for i in source]})
            ingredient = {"tag": tag}
        write(f"data/{NS}/silentgear_materials/{mid}.json", {
            "type": "silentgear:simple",
            "parent": "silentgear:empty",
            "crafting": {"can_salvage": True, "categories": cats, "gear_type_blacklist": [],
                         "ingredient": ingredient, "part_substitutes": {}},
            "display": {"color": "#%08X" % color,
                        "main_texture_type": "HIGH_CONTRAST" if "metal" in cats else "LOW_CONTRAST",
                        "name": {"translate": f"material.{NS}.{mid}"}, "name_prefix": ""},
            "properties": {f"silentgear:{p}": v for p, v in parts.items()},
        })
        lang[f"material.{NS}.{mid}"] = name
    write(f"assets/{NS}/lang/en_us.json", lang)
    print(len(PARTS), "part materials")


main()
