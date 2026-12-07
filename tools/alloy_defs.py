"""Crossroads alloys: new metals made from two mods' materials, carrying both parents' signature traits.

An alloy only exists when both of its mods are installed: its ingot item is registered only then (the list is
written to assets/silentcrossroads/alloys.json for the Java side), and its recipe has mod_loaded conditions.

Balance: an alloy sits at its stronger parent's harvest tier with stats 5% above the better parent, capped just
under the top Allthemodium alloys so those stay the strongest gear. It costs two ingots of each parent plus a
catalyst for two alloy ingots. Its stage (trait levels, see trait_sets.py) is set per alloy.
"""


class Alloy:
    def __init__(self, id, name, parents, mods, catalyst, stage, colors):
        self.id = id
        self.name = name
        self.parents = parents
        self.mods = mods
        self.catalyst = catalyst
        self.stage = stage
        self.colors = colors  # two hex colors for the ingot texture and the material tint


ALLOYS = [
    Alloy("spirit_steel", "Spirit Steel", ("soul_stained_steel", "dark_steel"), ("malum", "enderio"),
          "minecraft:soul_sand", "M", ("7B4FA8", "3A3A40")),
    Alloy("arcane_conduit", "Arcane Conduit", ("thaumium", "energized_steel"), ("thaumaturge", "powah"),
          "minecraft:redstone", "M", ("5E4A8C", "E0B23A")),
    Alloy("starlit_fluix", "Starlit Fluix", ("starmetal", "fluix"), ("astralsorcery", "ae2"),
          "minecraft:glowstone_dust", "M", ("2B3F8C", "8A4FD8")),
    Alloy("sanctified_gold", "Sanctified Gold", ("hallowed_gold", "deorum"), ("malum", "forbidden_arcanus"),
          "minecraft:amethyst_shard", "M", ("F2D27A", "E8A93C")),
    Alloy("frostforged_steel", "Frostforged Steel", ("dragonsteel_ice", "knightly_ingot"),
          ("iceandfire", "twilightforest"), "minecraft:blue_ice", "L", ("9FD8F0", "6E7F5A")),
    Alloy("voidcursed_metal", "Voidcursed Metal", ("cursium", "void_metal"), ("cataclysm", "thaumaturge"),
          "minecraft:ender_eye", "L", ("2A1F33", "6B2E6E")),
    Alloy("draconic_matter", "Draconic Matter", ("draconium", "dark_matter"), ("draconicevolution", "projecte"),
          "minecraft:dragon_breath", "L", ("4B2A7A", "1E1A24")),
    Alloy("awakened_red_matter", "Awakened Red Matter", ("awakened_draconium", "red_matter"),
          ("draconicevolution", "projecte"), "minecraft:nether_star", "X", ("E0702A", "A3121A")),
    Alloy("hellforged_steel", "Hellforged Steel", ("fiery_ingot", "ignitium"), ("twilightforest", "cataclysm"),
          "minecraft:blaze_powder", "L", ("E04A1A", "3A1A14")),
    Alloy("stormcharged_steel", "Stormcharged Steel", ("dragonsteel_lightning", "energized_steel"),
          ("iceandfire", "powah"), "minecraft:lightning_rod", "L", ("8A5AE0", "E0C84A")),
    Alloy("eclipsed_starmetal", "Eclipsed Starmetal", ("eclipse_alloy", "starmetal"),
          ("justdirethings", "astralsorcery"), "minecraft:phantom_membrane", "L", ("2A2050", "6A8AE0")),
    Alloy("abyssal_bedrockium", "Abyssal Bedrockium", ("bedrockium", "ancient_metal"),
          ("excessive_utilities", "cataclysm"), "minecraft:crying_obsidian", "L", ("2A2A30", "C9A66B")),
]

BY_ID = {a.id: a for a in ALLOYS}
