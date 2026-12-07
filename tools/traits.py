"""Silent Crossroads' own traits: one definition per trait, which materials get it, and the doc table rows.

Run after port_materials.py, add_metals.py and parts.py: it writes the trait files, adds the traits to the
generated material files, writes the entity tags the traits use, and prints the doc tables (--doc).

Traits that use another mod's effects or attributes go in compat/<modid>/ so they only load with that mod
(CompatPacks.java). PLANNED lists the ideas that need the other mod's code and aren't built yet.
"""
import glob
import json
import os
import sys

ROOT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources")
NS = "silentcrossroads"
MATS = os.path.join(ROOT, f"data/{NS}/silentgear_materials")


# ---------------------------------------------------------------- effect builders (Silent Gear's own types)
def attr(attribute, values, op="add_value", key="all/any"):
    return {"type": "silentgear:attribute",
            "attribute_modifiers": {key: [{"attribute": attribute, "operation": op, "values": values}]}}


def wielder(effect, levels, gear="silentgear:armor", kind="trait_level"):
    return {"type": "silentgear:wielder_effect",
            "potion_effects": {gear: [{"type": kind, "duration": 38, "effect": effect, "levels": levels}]}}


def target(effect, seconds, amplifier=0, gear="silentgear:all", max_level=3):
    return {"type": "silentgear:target_effect", "effects_by_level": {gear: {
        str(lvl): [{"id": effect, "duration": int(seconds * lvl * 20), "amplifier": amplifier,
                    "show_icon": True}] for lvl in range(1, max_level + 1)}}}


def cancel(*effects):
    return {"type": "silentgear:cancel_effects", "cleared_effects": list(effects)}


def negate(damage_tag, scale):
    return {"type": "silentgear:negate_damage", "damage_type_tag": damage_tag, "negated_damage_scale": scale}


def durability(chance, scale=-1):
    return {"type": "silentgear:durability", "activation_chance": chance, "effect_scale": scale}


def mining(block_tag, modifier):
    return {"type": "silentgear:block_mining_speed", "block_tag": block_tag, "speed_modifier": modifier}


def enchant(enchantment, levels):
    return {"type": "silentgear:enchantment", "enchantments": {enchantment: levels}}


def magnet(strength, range_):
    return {"type": "silentgear:item_magnet", "pull_strength": strength, "effect_range": range_}


def fireproof():
    return {"type": "silentgear:fireproof"}


# ---------------------------------------------------------------- our effect types (trait package in Java)
def cond(kind, block_tag=None):
    c = {"kind": kind}
    if block_tag:
        c["block_tag"] = block_tag
    return c


def cdmg(bonus, kind="always", target_tag=None, in_water=False, per_armor=False, max_bonus=None, block_tag=None):
    e = {"type": f"{NS}:conditional_damage", "bonus_per_level": bonus, "condition": cond(kind, block_tag)}
    if target_tag:
        e["target_tag"] = target_tag
    if in_water:
        e["target_in_water"] = True
    if per_armor:
        e["per_armor_point"] = True
    if max_bonus is not None:
        e["max_bonus"] = max_bonus
    return e


def crepair(seconds, kind, block_tag=None, amount=1):
    return {"type": f"{NS}:conditional_repair", "interval_ticks": int(seconds * 20), "amount": amount,
            "condition": cond(kind, block_tag)}


def ceffect(effect, kind="always", amplifier=0, scale=False, block_tag=None):
    return {"type": f"{NS}:conditional_wielder_effect", "effect": effect, "amplifier": amplifier,
            "scale_amplifier": scale, "condition": cond(kind, block_tag)}


def reduce(per_level=0.0, dodge=0.0, attacker_tag=None, projectiles=False, melee=False):
    e = {"type": f"{NS}:damage_reduction", "reduction_per_level": per_level, "dodge_chance_per_level": dodge}
    if attacker_tag:
        e["attacker_tag"] = attacker_tag
    if projectiles:
        e["projectiles_only"] = True
    if melee:
        e["melee_only"] = True
    return e


def onhit(kind, value, when="always"):
    return {"type": f"{NS}:on_hit", "kind": kind, "value_per_level": value, "condition": cond(when)}


def second_wind(cooldown):
    return {"type": f"{NS}:second_wind", "cooldown_seconds": cooldown}


def reveal(range_per_level, kind="always"):
    return {"type": f"{NS}:reveal", "range_per_level": range_per_level, "condition": cond(kind)}


ARMOR = [{"type": "silentgear:gear_type", "gear_type": "silentgear:armor"}]
TOOL = [{"type": "silentgear:gear_type", "gear_type": "silentgear:tool"}]
HARVEST = [{"type": "silentgear:gear_type", "gear_type": "silentgear:harvest_tool"}]


# ---------------------------------------------------------------- entity tags the traits aim at
def e(*ids):
    return list(ids)


ENTITY_TAGS = {
    "ice_creatures": e("iceandfire:ice_dragon", "minecraft:stray", "twilightforest:alpha_yeti", "twilightforest:yeti",
                       "twilightforest:snow_queen", "minecraft:snow_golem"),
    "fire_creatures": e("iceandfire:fire_dragon", "minecraft:blaze", "minecraft:magma_cube", "cataclysm:ignis"),
    "dragons": e("iceandfire:fire_dragon", "iceandfire:ice_dragon", "iceandfire:lightning_dragon",
                 "minecraft:ender_dragon"),
    "crimson_cult": e(*[f"thaumaturge:{x}" for x in ("cultist_cleric", "cultist_knight", "cultist_leader",
                                                      "cultist_ranger", "cultist_ranger_captain", "eldritch_crab",
                                                      "eldritch_golem", "eldritch_guardian", "eldritch_warden")]),
    "taint": e(*[f"thaumaturge:{x}" for x in ("taint_crawler", "taint_seed", "taint_seed_prime", "taint_swarm",
                                               "taintacle", "taintacle_giant", "taintacle_small")]),
    "ignis": e("cataclysm:ignis"),
    "harbinger": e("cataclysm:the_harbinger"),
    "ancient_remnant": e("cataclysm:ancient_remnant", "cataclysm:modern_remnant"),
    "maledictus": e("cataclysm:maledictus"),
    "ender_guardian": e("cataclysm:ender_guardian"),
    "netherite_monstrosity": e("cataclysm:netherite_monstrosity"),
    "cataclysm_undead": e("cataclysm:koboleton", "cataclysm:maledictus"),
    "knight_phantoms": e("twilightforest:knight_phantom"),
    "ghasts": e("minecraft:ghast", "twilightforest:ur_ghast", "twilightforest:carminite_ghastguard",
                "twilightforest:carminite_ghastling"),
    "vengeance_spirits": e("evilcraft:vengeance_spirit"),
    "void_worm": e("alexsmobs:void_worm"),
    "piglich": e("allthemodium:piglich"),
    "chaos_guardian": e("draconicevolution:draconic_guardian", "draconicevolution:guardian_wither"),
    "end_mobs": e("minecraft:enderman", "minecraft:endermite", "minecraft:shulker", "minecraft:ender_dragon",
                  "cataclysm:ender_guardian", "alexsmobs:void_worm"),
    "nether_mobs": e("minecraft:blaze", "minecraft:ghast", "minecraft:magma_cube", "minecraft:piglin",
                     "minecraft:piglin_brute", "minecraft:hoglin", "minecraft:zoglin", "minecraft:wither_skeleton",
                     "minecraft:zombified_piglin", "minecraft:strider"),
    "fire_immune": e("minecraft:blaze", "minecraft:ghast", "minecraft:magma_cube", "minecraft:strider",
                     "minecraft:wither_skeleton", "minecraft:zombified_piglin", "cataclysm:ignis"),
}
for k in ENTITY_TAGS:
    ENTITY_TAGS[k] = ENTITY_TAGS[k]
T_ = lambda name: f"{NS}:{name}"  # noqa: E731


# ---------------------------------------------------------------- the traits
TRAITS = {}


def trait(tid, name, desc, effects, max_level=3, mod=None, conditions=None):
    TRAITS[tid] = dict(name=name, desc=desc, effects=effects, max_level=max_level, mod=mod,
                       conditions=conditions or [])


# Magic mods
trait("source_attuned", "Source Attuned", "More maximum mana and mana regeneration (Ars Nouveau)",
      [attr("ars_nouveau:ars_nouveau.perk.max_mana", [10.0, 20.0, 30.0]),
       attr("ars_nouveau:ars_nouveau.perk.mana_regen", [1.0, 2.0, 3.0])], mod="ars_nouveau")
trait("mana_weave", "Mana Weave", "More mana regeneration while worn (Ars Nouveau)",
      [attr("ars_nouveau:ars_nouveau.perk.mana_regen", [1.0, 2.0, 3.0])], mod="ars_nouveau")
trait("spirit_reaper", "Spirit Reaper", "Mobs drop more Malum spirits (Spirit Spoils)",
      [attr("malum:spirit_spoils", [1.0, 2.0, 3.0])], mod="malum")
trait("soul_ward_halo", "Soul Ward Halo", "More Malum Soul Ward capacity",
      [attr("malum:soul_ward_capacity", [2.0, 4.0, 6.0])], mod="malum")
trait("malignant_conversion", "Malignant Conversion", "Malum's Malignant Conversion, like malignant armor",
      [attr("malum:malignant_conversion", [0.05, 0.1, 0.15])], mod="malum")
trait("earthen_resonance", "Earthen Resonance", "More Malum Arcane Resonance",
      [attr("malum:arcane_resonance", [0.05, 0.1, 0.15], op="add_multiplied_base")], mod="malum")
trait("soul_weave", "Soul Weave", "Malum Soul Ward recovers faster",
      [attr("malum:soul_ward_recovery_rate", [0.1, 0.2, 0.3], op="add_multiplied_base")], mod="malum")
trait("unyielding", "Unyielding", "Less explosion damage",
      [negate("minecraft:is_explosion", 0.05)], conditions=ARMOR)
trait("arcane_grain", "Arcane Grain", "More luck while held", [attr("minecraft:generic.luck", [1.0, 2.0, 3.0])])
trait("dragonhide", "Dragonhide", "Less fire and explosion damage",
      [negate("minecraft:is_fire", 0.05), negate("minecraft:is_explosion", 0.05)], conditions=ARMOR)
trait("ordo_seal", "Ordo Seal", "Immune to Thaumaturge's Flux Taint and Vis Exhaust",
      [cancel("thaumaturge:flux_taint", "thaumaturge:vis_exhaust")], mod="thaumaturge")
trait("tainted", "Tainted", "Hits give the target Thaumaturge's Flux Taint",
      [target("thaumaturge:flux_taint", 2)], mod="thaumaturge", conditions=TOOL)
trait("vis_weave", "Vis Weave", "Wands and foci cost less vis (Thaumaturge vis discount)",
      [attr("thaumaturge:vis_discount", [0.03, 0.06, 0.09], key="armor/armor")], mod="thaumaturge")
trait("adamant_will", "Adamant Will", "Immune to Weakness and Mining Fatigue; Thaumaturge's Warp Ward",
      [cancel("minecraft:weakness", "minecraft:mining_fatigue"), ceffect("thaumaturge:warp_ward")],
      mod="thaumaturge")
trait("primal_surge", "Primal Surge", "More damage", [cdmg(0.1)], conditions=TOOL)
trait("frostproof", "Frostproof", "Immune to freezing", [negate("minecraft:is_freezing", 0.34)])
trait("silver_bane", "Silver Bane", "More damage to undead", [cdmg(0.2, target_tag="minecraft:undead")])
trait("verdant", "Verdant", "Repairs near leaves", [crepair(15, "near_block", "minecraft:leaves")])
trait("crimson_rite", "Crimson Rite", "More damage to crimson cultists and eldritch mobs",
      [cdmg(0.2, target_tag=T_("crimson_cult"))])
trait("lucid", "Lucid", "Immune to Darkness and Blindness; night vision on helmets",
      [cancel("minecraft:darkness", "minecraft:blindness"), wielder("minecraft:night_vision", [1], "silentgear:helmet")])
trait("aer_cap", "Aer Cap", "Faster movement and less fall damage",
      [attr("minecraft:generic.movement_speed", [0.05, 0.1, 0.15], op="add_multiplied_base"),
       negate("minecraft:is_fall", 0.1)])
trait("salis_mundus", "Salis Mundus", "Chance to not use durability", [durability(0.1)])
trait("disjunction", "Disjunction", "Immune to poison, hunger and nausea",
      [cancel("minecraft:poison", "minecraft:hunger", "minecraft:nausea")])
trait("tainted_coils", "Tainted Coils", "Knockback resistance; immune to Flux Taint",
      [attr("minecraft:generic.knockback_resistance", [0.1, 0.2, 0.3], key="armor/armor"),
       cancel("thaumaturge:flux_taint")], mod="thaumaturge")
trait("otherworld_sight", "Otherworld Sight", "Occultism's Third Eye while held: see otherworld ores",
      [ceffect("occultism:third_eye")], mod="occultism")
trait("chant_ward", "Chant Ward", "Less magic damage", [negate("minecraft:witch_resistant_to", 0.05)],
      conditions=ARMOR)
trait("shade", "Shade", "Invisible while sneaking", [ceffect("minecraft:invisibility", "sneaking")])
trait("starlit", "Starlit", "Haste at night under the open sky", [ceffect("minecraft:haste", "open_sky_night", scale=True)])
trait("starlight_lens", "Starlight Lens", "Haste in daylight under the open sky", [ceffect("minecraft:haste", "sunlight")])
trait("lunar", "Lunar", "Stronger the fuller the moon; regeneration at full moon",
      [cdmg(0.1, "moonlight"), ceffect("minecraft:regeneration", "full_moon")])
trait("overgrown", "Overgrown", "Repairs in sunlight", [crepair(30, "sunlight")])
trait("vengeance_bane", "Vengeance Bane", "More damage to EvilCraft's vengeance spirits",
      [cdmg(0.3, target_tag=T_("vengeance_spirits"))])
trait("lunar_fury", "Lunar Fury", "More damage at full moon", [cdmg(0.1, "full_moon")])
trait("gilded", "Gilded", "A little luck", [attr("minecraft:generic.luck", [0.5, 1.0, 1.5])])
trait("topaz_glow", "Topaz Glow", "Night vision on helmets", [wielder("minecraft:night_vision", [1], "silentgear:helmet")])
trait("citrine_luck", "Citrine Luck", "More luck", [attr("minecraft:generic.luck", [1.0, 2.0, 3.0])])
trait("onyx_guard", "Onyx Guard", "More armor toughness",
      [attr("minecraft:generic.armor_toughness", [0.5, 1.0, 1.5], key="armor/armor")])
trait("moonlit", "Moonlit", "Slow falling while sneaking", [ceffect("minecraft:slow_falling", "sneaking")])
trait("weightless", "Weightless", "Pastel's Lightweight effect while worn", [ceffect("pastel:lightweight")], mod="pastel")
trait("gravity_well", "Gravity Well", "Pastel's Density effect while worn: heavier, harder to knock back",
      [ceffect("pastel:density")], mod="pastel")
trait("ancient_bone", "Ancient Bone", "Chance to not use durability", [durability(0.05)])

# Tech mods
trait("conductive", "Conductive", "Faster mining on stone",
      [mining("minecraft:base_stone_overworld", 0.1)], conditions=HARVEST)
trait("ender_lock", "Ender Lock", "Less damage from endermen and End mobs", [reduce(0.05, attacker_tag=T_("end_mobs"))],
      conditions=ARMOR)
trait("enticing", "Enticing", "Looting on weapons", [enchant("minecraft:looting", [1, 2, 3])])
trait("stormborn", "Stormborn", "More damage while it rains", [cdmg(0.1, "raining")])
trait("foresight", "Foresight", "Chance to dodge a melee hit", [reduce(dodge=0.025, melee=True)], conditions=ARMOR)
trait("chaos_splinter", "Chaos Splinter", "Less damage from the Chaos Guardian; more damage to it",
      [reduce(0.05, attacker_tag=T_("chaos_guardian")), cdmg(0.2, target_tag=T_("chaos_guardian"))])
trait("chaotic_overload", "Chaotic Overload", "More damage; costs extra durability",
      [cdmg(0.1), durability(0.2, 1)], conditions=TOOL)
trait("thermocouple", "Thermocouple", "Haste in the Nether; immune to freezing",
      [ceffect("minecraft:haste", "in_nether"), negate("minecraft:is_freezing", 0.34)])
trait("insulated", "Insulated", "Less lightning damage", [negate("minecraft:is_lightning", 0.34)])
trait("hardy", "Hardy", "Chance to not use durability", [durability(0.05)])
trait("polished", "Polished", "Chance to not use durability", [durability(0.1)])
trait("tied_fast", "Tied Fast", "Chance to not use durability", [durability(0.05)])
trait("budding_growth", "Budding Growth", "Extra drops from amethyst and quartz clusters",
      [{"type": "silentgear:bonus_drops", "base_chance": 0.5, "bonus_multiplier": 1.0,
        "ingredient": {"tag": "c:gems"}, "matched_items_text_for_wiki": "gems"}], conditions=HARVEST)
trait("static_shock", "Static Shock", "Chance to slow a target", [target("minecraft:slowness", 1, amplifier=1)],
      conditions=TOOL)
trait("dark_edge", "Dark Edge", "More damage to Nether mobs", [cdmg(0.1, target_tag=T_("nether_mobs"))])
trait("restonia", "Restonia", "Haste while held", [ceffect("minecraft:haste")], conditions=TOOL)
trait("palis", "Palis", "Luck while held", [attr("minecraft:generic.luck", [1.0, 2.0, 3.0])])
trait("diamatine", "Diamatine", "Chance to not use durability", [durability(0.1)])
trait("void_edge", "Void Edge", "More damage in darkness", [cdmg(0.1, "dark")])
trait("emeradic", "Emeradic", "Looting on weapons", [enchant("minecraft:looting", [1, 2, 3])])
trait("enori", "Enori", "More armor", [attr("minecraft:generic.armor", [1.0, 2.0, 3.0], key="armor/armor")])
trait("infernal", "Infernal", "Fire resistance while worn", [wielder("minecraft:fire_resistance", [1])])
trait("wicked", "Wicked", "More damage at night; withers targets", [cdmg(0.15, "night"), target("minecraft:wither", 2)],
      conditions=TOOL)
trait("temporal_guard", "Temporal Guard", "Less damage from projectiles", [reduce(0.025, projectiles=True)],
      conditions=ARMOR)
trait("artron_spark", "Artron Spark", "Faster attacks", [attr("minecraft:generic.attack_speed", [0.1, 0.2, 0.3], op="add_multiplied_base")])
trait("collapsing_star", "Collapsing Star", "Hits pull nearby mobs toward you", [onhit("gravity_well", 0.3)],
      conditions=TOOL)
trait("ferric_pull", "Ferric Pull", "Pulls nearby items to you", [magnet(0.04, 4.0)])
trait("sky_walker", "Sky Walker", "Slow falling while sneaking", [ceffect("minecraft:slow_falling", "sneaking")])
trait("eclipse", "Eclipse", "Night vision on helmets; more damage at night",
      [wielder("minecraft:night_vision", [1], "silentgear:helmet"), cdmg(0.1, "night")])
trait("prosperous", "Prosperous", "Fortune on tools", [enchant("minecraft:fortune", [1, 2, 3])], conditions=HARVEST)
trait("hazmat_grip", "Hazmat Grip", "Less poison and wither", [cancel("minecraft:poison")])

# Adventure and boss mods
trait("dragonfire", "Dragonfire", "More damage to ice creatures and dragons", [cdmg(0.2, target_tag=T_("ice_creatures"))])
trait("frostbite", "Frostbite", "Freezes targets in place (Ice and Fire); more damage to fire creatures",
      [target("iceandfire:frozen", 1), cdmg(0.2, target_tag=T_("fire_creatures"))], mod="iceandfire")
trait("stormcaller", "Stormcaller", "More damage while it storms; immune to lightning",
      [cdmg(0.2, "storming"), negate("minecraft:is_lightning", 0.34)])
trait("phasing", "Phasing", "Extra damage against armored targets",
      [cdmg(0.01, per_armor=True, max_bonus=0.2)], conditions=TOOL)
trait("troll_hide", "Troll Hide", "Regeneration in darkness; knockback resistance",
      [ceffect("minecraft:regeneration", "dark"),
       attr("minecraft:generic.knockback_resistance", [0.1, 0.2, 0.3], key="armor/armor")])
trait("serpent_skin", "Serpent Skin", "Water breathing; more damage in water",
      [wielder("minecraft:water_breathing", [1]), cdmg(0.1, "in_water")])
trait("siren_ward", "Siren Ward", "Immune to the siren charm (Ice and Fire)", [cancel("iceandfire:siren_charm")],
      mod="iceandfire")
trait("inferno_shell", "Inferno Shell", "Fire resistance; immune to Ignis' Blazing Brand; less damage from Ignis",
      [wielder("minecraft:fire_resistance", [1]), cancel("cataclysm:blazing_brand"),
       reduce(0.05, attacker_tag=T_("ignis"))], mod="cataclysm")
trait("harbingers_bane", "Harbinger's Bane", "Immune to wither; less damage from the Harbinger",
      [cancel("minecraft:wither"), reduce(0.05, attacker_tag=T_("harbinger"))])
trait("ancient_guard", "Ancient Guard", "Knockback resistance; immune to the Curse of the Desert; less damage from the Ancient Remnant",
      [attr("minecraft:generic.knockback_resistance", [0.1, 0.2, 0.3], key="armor/armor"),
       cancel("cataclysm:curse_of_desert"), reduce(0.05, attacker_tag=T_("ancient_remnant"))], mod="cataclysm")
trait("heavy_blow", "Heavy Blow", "More knockback; slows targets",
      [attr("minecraft:generic.attack_knockback", [0.5, 1.0, 1.5]), target("minecraft:slowness", 1)],
      conditions=TOOL)
trait("second_wind", "Second Wind", "Survive one lethal hit every 10 minutes; immune to Ghost Sickness",
      [second_wind(600), cancel("cataclysm:ghost_sickness")], mod="cataclysm", max_level=1)
trait("void_rift", "Void Rift", "Chance to dodge hits; less damage from the Ender Guardian",
      [reduce(dodge=0.02), reduce(0.05, attacker_tag=T_("ender_guardian"))], conditions=ARMOR)
trait("monstrous_charge", "Monstrous Charge", "Sprint hits knock back hard; less damage from the Netherite Monstrosity",
      [attr("minecraft:generic.attack_knockback", [1.0, 2.0, 3.0]), reduce(0.05, attacker_tag=T_("netherite_monstrosity"))])
trait("cataclysm_bone", "Ancient Bone", "More damage to Cataclysm's undead", [cdmg(0.1, target_tag=T_("cataclysm_undead"))])
trait("rooted", "Rooted", "Repairs on grass or dirt; immune to hunger",
      [crepair(10, "on_block", "minecraft:dirt"), cancel("minecraft:hunger")])
trait("photosynthesis", "Photosynthesis", "Repairs in sunlight", [crepair(10, "sunlight")])
trait("armor_breaker", "Armor Breaker", "More damage the more armor the target has; more to Knight Phantoms",
      [cdmg(0.01, per_armor=True, max_bonus=0.25), cdmg(0.2, target_tag=T_("knight_phantoms"))], conditions=TOOL)
trait("fiery_forge", "Fiery Forge", "Immune to burning (fire resistance)", [wielder("minecraft:fire_resistance", [1])])
trait("ghast_bane", "Ghast Bane", "More damage to ghasts", [cdmg(0.2, target_tag=T_("ghasts"))])
trait("serpent_coil", "Serpent Coil", "Knockback resistance",
      [attr("minecraft:generic.knockback_resistance", [0.1, 0.2, 0.3], key="armor/armor")])
trait("insulated_fur", "Insulated", "Immune to freezing and Twilight Forest's Frosted",
      [negate("minecraft:is_freezing", 0.34), cancel("twilightforest:frosted")], mod="twilightforest")
trait("yeti_hide", "Yeti Hide", "Immune to freezing and Frosted; less damage from ice creatures",
      [negate("minecraft:is_freezing", 0.34), cancel("twilightforest:frosted"),
       reduce(0.05, attacker_tag=T_("ice_creatures"))], mod="twilightforest")
trait("forged", "Forged", "More armor", [attr("minecraft:generic.armor", [1.0, 2.0, 3.0], key="armor/armor")])
trait("regal", "Regal", "Luck", [attr("minecraft:generic.luck", [1.0, 2.0, 3.0])])
trait("naga_venom", "Naga Venom", "Poisons targets", [target("minecraft:poison", 2)])
trait("tidal", "Tidal", "Water breathing", [wielder("minecraft:water_breathing", [1])])
trait("magma_heart", "Magma Heart", "Fire resistance", [wielder("minecraft:fire_resistance", [1])])
trait("void_heart", "Void Heart", "Less magic damage", [negate("minecraft:witch_resistant_to", 0.05)], conditions=ARMOR)
trait("royal_guard", "Royal Guard", "More armor toughness",
      [attr("minecraft:generic.armor_toughness", [1.0, 2.0, 3.0], key="armor/armor")])
trait("dread", "Dread", "Hits blind the target", [target("minecraft:blindness", 2)])
trait("petrify", "Petrify", "Hits slow the target a lot", [target("minecraft:slowness", 1, amplifier=1)])
trait("mantis_strike", "Mantis Strike", "More damage while falling (critical hits)", [cdmg(0.1, "falling")])
trait("kraken_grip", "Kraken Grip", "Pulls targets toward you", [onhit("pull", 0.3)], conditions=TOOL)
trait("burrower", "Burrower", "Faster mining on dirt and sand", [mining("minecraft:mineable/shovel", 0.1)],
      conditions=HARVEST)
trait("scaled", "Scaled", "More armor", [attr("minecraft:generic.armor", [0.5, 1.0, 1.5], key="armor/armor")])

# Ore mods
trait("soul_forged", "Soul Forged", "Fire resistance with a full set", [wielder("minecraft:fire_resistance", [1], kind="full_set_only")])
trait("kinetic_absorb", "Kinetic Absorb", "Knockback resistance and less fall damage",
      [attr("minecraft:generic.knockback_resistance", [0.1, 0.2, 0.3], key="armor/armor"), negate("minecraft:is_fall", 0.1)])
trait("overreach", "Overreach", "More block reach",
      [attr("minecraft:player.block_interaction_range", [1.0, 2.0, 3.0])])
trait("worldbreaker", "Worldbreaker", "More damage to the Piglich; faster mining",
      [cdmg(0.2, target_tag=T_("piglich")), mining("minecraft:mineable/pickaxe", 0.1)])
trait("dense", "Dense", "Knockback resistance and armor toughness",
      [attr("minecraft:generic.knockback_resistance", [0.1, 0.2, 0.3], key="armor/armor"),
       attr("minecraft:generic.armor_toughness", [0.5, 1.0, 1.5], key="armor/armor")])
trait("quicksilver", "Quicksilver", "Poisons targets; faster attacks",
      [target("minecraft:poison", 2), attr("minecraft:generic.attack_speed", [0.1, 0.2, 0.3], op="add_multiplied_base")])
trait("fluorescent", "Fluorescent", "Mobs you hit glow", [target("minecraft:glowing", 5)])
trait("gobber_glide", "Gobber Glide", "Less fall damage", [negate("minecraft:is_fall", 0.15)])
trait("lava_wader", "Lava Wader", "Fire resistance", [wielder("minecraft:fire_resistance", [1])])
trait("ender_step", "Ender Step", "Less damage from endermen and End mobs", [reduce(0.05, attacker_tag=T_("end_mobs"))],
      conditions=ARMOR)

# Creatures, nature and vanilla
trait("fleet_footed", "Fleet Footed", "Alex's Mobs' Fleet Footed while worn", [ceffect("alexsmobs:fleet_footed")], mod="alexsmobs")
trait("debilitating_sting", "Debilitating Sting", "Hits give Alex's Mobs' Debilitating Sting",
      [target("alexsmobs:debilitating_sting", 2)], mod="alexsmobs", conditions=TOOL)
trait("survivor", "Survivor", "Chance to ignore a hit; Bug Pheromones keep arthropods neutral",
      [reduce(dodge=0.0125), ceffect("alexsmobs:bug_pheromones")], mod="alexsmobs")
trait("bloodletting", "Bloodletting", "Alex's Mobs' Soulsteal while held: life steal",
      [ceffect("alexsmobs:soulsteal")], mod="alexsmobs")
trait("antivenom", "Antivenom", "Alex's Mobs' Poison Resistance while worn", [ceffect("alexsmobs:poison_resistance")],
      mod="alexsmobs")
trait("void_ripper", "Void Ripper", "More damage in the End and to the Void Worm",
      [cdmg(0.15, "in_end"), cdmg(0.2, target_tag=T_("void_worm"))])
trait("lava_strider", "Lava Strider", "Alex's Mobs' Lava Vision in lava; fire resistance",
      [ceffect("alexsmobs:lava_vision", "in_lava"), ceffect("minecraft:fire_resistance", "in_lava")], mod="alexsmobs")
trait("echolocation", "Echolocation", "Mobs near you glow while you're underwater", [reveal(6, "in_water")])
trait("frenzy", "Frenzy", "Faster attacks", [attr("minecraft:generic.attack_speed", [0.05, 0.1, 0.15], op="add_multiplied_base")])
trait("serrated", "Serrated", "Targets bleed (wither)", [target("minecraft:wither", 1)], conditions=TOOL)
trait("venomous", "Venomous", "Poisons targets", [target("minecraft:poison", 2)], conditions=TOOL)
trait("death_roll", "Death Roll", "More damage to targets in water", [cdmg(0.15, in_water=True)])
trait("ambush", "Ambush", "More damage while falling onto a target", [cdmg(0.2, "falling")])
trait("elastic", "Elastic", "Faster bow draw", [attr("minecraft:generic.attack_speed", [0.05, 0.1, 0.15], op="add_multiplied_base")])
trait("dodge", "Dodge", "Chance to dodge arrows", [reduce(dodge=0.025, projectiles=True)], conditions=ARMOR)
trait("farsight", "Farsight", "Sneak to make nearby mobs glow", [reveal(8, "sneaking")])
trait("angler", "Angler", "Luck of the Sea on fishing rods", [enchant("minecraft:luck_of_the_sea", [1, 2, 3])])
trait("frost_gore", "Frost Gore", "Hits slow the target", [target("minecraft:slowness", 2)], conditions=TOOL)
trait("bounding", "Bounding", "Jump Boost while worn", [wielder("minecraft:jump_boost", [1, 1, 2])])
trait("septic_bite", "Septic Bite", "Hits stop the target healing (wither)", [target("minecraft:wither", 1, amplifier=0)])
trait("grasp", "Grasp", "More block and entity reach",
      [attr("minecraft:player.block_interaction_range", [0.5, 1.0, 1.5]),
       attr("minecraft:player.entity_interaction_range", [0.5, 1.0, 1.5])])
trait("rut", "Rut", "More knockback", [attr("minecraft:generic.attack_knockback", [0.5, 1.0, 1.5])])
trait("bandit", "Bandit", "Looting on weapons", [enchant("minecraft:looting", [1, 1, 2])])
trait("shell_up", "Shell Up", "Resistance while sneaking", [ceffect("minecraft:resistance", "sneaking")])
trait("magma_bite", "Magma Bite", "More damage to fire-immune mobs", [cdmg(0.15, target_tag=T_("fire_immune"))])
trait("spiked", "Spiked", "Thorns on armor", [enchant("minecraft:thorns", [1, 2, 3])], conditions=ARMOR)
trait("hibernate", "Hibernate", "Regeneration while sneaking", [ceffect("minecraft:regeneration", "sneaking")])
trait("stampede", "Stampede", "Faster sprinting", [ceffect("minecraft:speed", "sprinting")])
trait("myalite", "Myalite", "More block reach", [attr("minecraft:player.block_interaction_range", [0.5, 1.0, 1.5])])
trait("supple", "Supple", "Faster attacks", [attr("minecraft:generic.attack_speed", [0.05, 0.1, 0.15], op="add_multiplied_base")])
trait("ravager", "Ravager", "More knockback and knockback resistance",
      [attr("minecraft:generic.attack_knockback", [0.5, 1.0, 1.5]),
       attr("minecraft:generic.knockback_resistance", [0.05, 0.1, 0.15], key="armor/armor")])
trait("ender_scale", "Ender Scale", "Less magic damage, including dragon's breath",
      [negate("minecraft:witch_resistant_to", 0.1)], conditions=ARMOR)
trait("silken", "Silken", "Chance to not use durability", [durability(0.05)])
trait("sand_runner", "Sand Runner", "Faster on sand", [ceffect("minecraft:speed", "on_block", block_tag="minecraft:sand")])
trait("thrasher_bite", "Thrasher Bite", "More damage to targets in water", [cdmg(0.1, in_water=True)])
trait("crushing_claw", "Crushing Claw", "More damage against armored targets",
      [cdmg(0.01, per_armor=True, max_bonus=0.15)])
trait("elder_guard", "Elder Guard", "Immune to Mining Fatigue", [cancel("minecraft:mining_fatigue")])
trait("searing", "Searing", "Fire resistance in lava", [ceffect("minecraft:fire_resistance", "in_lava")])
trait("soul_ward", "Soul Ward", "Less damage from undead", [reduce(0.05, attacker_tag="minecraft:undead")],
      conditions=ARMOR)
trait("binding", "Binding", "Hits pull mobs toward you", [onhit("pull", 0.2)], conditions=TOOL)
trait("sculk_silence", "Sculk Silence", "Immune to Darkness", [cancel("minecraft:darkness")])
trait("starborn", "Starborn", "Immune to wither; repairs slowly", [cancel("minecraft:wither"), crepair(10, "always")])
trait("conduit", "Conduit", "Water breathing and Conduit Power", [wielder("minecraft:water_breathing", [1]),
                                                                  ceffect("minecraft:conduit_power", "in_water")])
trait("tidecaller", "Tidecaller", "Conduit Power in water", [ceffect("minecraft:conduit_power", "in_water")])
trait("fireproof_core", "Fireproof Core", "The item can't burn", [fireproof()])
trait("warp_strike", "Warp Strike", "More damage while sprinting", [cdmg(0.1, "sprinting")])
trait("wind_rider", "Wind Rider", "Faster movement while held", [attr("minecraft:generic.movement_speed", [0.03, 0.06, 0.09], op="add_multiplied_base")])
trait("flock_strike", "Flock Strike", "More knockback", [attr("minecraft:generic.attack_knockback", [0.5, 1.0, 1.5])])
trait("hungering", "Hungering", "Hits make the target hungry", [target("minecraft:hunger", 3)], conditions=TOOL)
trait("kinetic", "Kinetic", "Faster mining while sprinting", [ceffect("minecraft:haste", "sprinting")])

# Silent Gear traits reused where they are exactly the idea
SG = {"magmatic": "silentgear:magmatic", "fiery": "silentgear:fiery"}

# ---------------------------------------------------------------- who gets what: material -> [(trait, level, part)]
ASSIGN = {}


def give(trait_id, level, *materials, part=None):
    for m in materials:
        ASSIGN.setdefault(m, []).append((trait_id, level, part))


# Magic
give("source_attuned", 1, "source_gem")
give("mana_weave", 1, "magebloom_fiber")
give("spirit_reaper", 2, "soul_stained_steel")
give("soul_ward_halo", 1, "hallowed_gold")
give("malignant_conversion", 2, "malignant_pewter")
give("earthen_resonance", 2, "cthonic_gold")
give("soul_weave", 1, "soulwoven_silk", part="binding")
give("unyielding", 2, "obsidiansteel")
give("arcane_grain", 1, "edelwood", part="rod")
give("dragonhide", 1, "arcane_dragon_scale", part="coating")
give("ordo_seal", 1, "amber")
give("tainted", 1, "taint_fibre", part="binding")
give("vis_weave", 1, "thaumic_fabric", part="lining")
give("adamant_will", 2, "adaminite")
give("primal_surge", 2, "mithminite")
give("frostproof", 1, "zeith_fur", part="lining")
give("silver_bane", 1, "arcane_silver")
give("verdant", 1, "silverleaf")
give("crimson_rite", 2, "crimson_alloy")
give("lucid", 2, "dream_metal")
give(SG["fiery"], 1, "crimson_metal")
give("aer_cap", 1, "fibric")
give("salis_mundus", 1, "salis")
give("disjunction", 1, "disjunction_cloth", part="lining")
give("tainted_coils", 1, "great_naga_scale", part="coating")
give("otherworld_sight", 1, "iesnium")
give("chant_ward", 1, "pewter")
give("shade", 1, "shadow_gem")
give("starlit", 2, "starmetal")
give("starlight_lens", 1, "rock_crystal")
give("lunar", 1, "selenite")
give("overgrown", 1, "wild_vines", part="binding")
give("vengeance_bane", 1, "dark_stick", part="rod")
give("lunar_fury", 1, "werewolf_fur", part="grip")
give("gilded", 1, "golden_string", part="binding")
give("topaz_glow", 1, "topaz_shard")
give("citrine_luck", 1, "citrine_shard")
give("onyx_guard", 1, "onyx_shard")
give("moonlit", 1, "moonstone_shard")
give("weightless", 1, "paltaeria")
give("gravity_well", 1, "stratine")
give("ancient_bone", 1, "ender_dragonbone", part="rod")
# Tech
give("conductive", 1, "conductive_alloy", "quartz_enriched_copper")
give("ender_lock", 2, "end_steel")
give("enticing", 1, "enticing_crystal")
give("stormborn", 1, "weather_crystal")
give("foresight", 2, "prescient_crystal")
give("chaotic_overload", 2, "chaos_heart")
give("chaos_splinter", 1, "chaos_shard", part="coating")
give("thermocouple", 1, "constantan")
give("insulated", 1, "treated_wood", "dielectric_rod", part="rod")
give("hardy", 1, "hemp_fiber", part="binding")
give("hardy", 1, "hemp_fabric", part="grip")
give("polished", 1, "chrome")
give(SG["magmatic"], 1, "nichrome", "blazegold", "fiery_ingot")
give("tied_fast", 1, "rope", part="binding")
give("budding_growth", 1, "certus_quartz")
give("static_shock", 1, "charged_certus_quartz")
give("dark_edge", 1, "black_quartz")
give("restonia", 1, "restonia_crystal")
give("palis", 1, "palis_crystal")
give("diamatine", 1, "diamatine_crystal")
give("void_edge", 1, "void_crystal")
give("emeradic", 1, "emeradic_crystal")
give("enori", 1, "enori_crystal")
give("infernal", 1, "demon_metal")
give("wicked", 1, "evil_infused_iron")
give("temporal_guard", 2, "zeiton_steel")
give("artron_spark", 1, "artronic_gold")
give("collapsing_star", 2, "dwarf_star_alloy")
give("ferric_pull", 1, "ferricore")
give("sky_walker", 1, "celestigem")
give("eclipse", 2, "eclipse_alloy")
give("prosperous", 1, "prosperity")
give("hazmat_grip", 1, "plastic", part="rod")
give("kinetic", 1, "andesite_alloy")
give("wind_rider", 1, "amphithere_feather", part="fletching")
give("flock_strike", 1, "stymphalian_feather", part="fletching")
give("hungering", 1, "rotten_flesh")
# Adventure
give("dragonfire", 2, "dragonsteel_fire")
give("frostbite", 2, "dragonsteel_ice")
give("stormcaller", 2, "dragonsteel_lightning")
give("phasing", 2, "ghost_ingot")
give("troll_hide", 1, "troll_leather", part="lining")
give("serpent_skin", 1, "sea_serpent_scale", part="coating")
give("siren_ward", 1, "shiny_scale", part="coating")
give("inferno_shell", 2, "ignitium", part="coating")
give("harbingers_bane", 2, "witherite", part="coating")
give("ancient_guard", 2, "ancient_metal")
give("heavy_blow", 1, "black_steel")
give("second_wind", 1, "cursium")
give("void_rift", 2, "enderite")
give("monstrous_charge", 2, "monsterous_horn")
give("cataclysm_bone", 1, "koboleton_bone", part="rod")
give("rooted", 1, "ironwood_ingot")
give("photosynthesis", 1, "steeleaf_ingot")
give("armor_breaker", 2, "knightly_ingot")
give("fiery_forge", 1, "fiery_ingot")
give("ghast_bane", 1, "carminite")
give("serpent_coil", 1, "naga_scale")
give("insulated_fur", 1, "arctic_fur")
give("yeti_hide", 2, "alpha_yeti_fur")
give("forged", 1, "wrought_iron")
give("gilded", 1, "red_thread", part="binding")
give("regal", 1, "emperors_cloth", part="lining")
give("naga_venom", 1, "naga_fang", part="tip")
give("tidal", 1, "blue_geode")
give("magma_heart", 1, "red_geode")
give("void_heart", 2, "purple_geode")
give("royal_guard", 1, "monarch_scale", part="coating")
give("dread", 1, "nightmare_scale", part="coating")
give("petrify", 1, "basilisk_fang", part="tip")
give("mantis_strike", 1, "mantis_claw", part="tip")
give("kraken_grip", 1, "kraken_tooth", part="tip")
give("burrower", 1, "worm_tooth", part="tip")
give("scaled", 1, "lizzy_scale", part="coating")
# Ores
give("soul_forged", 1, "allthemodium", "unobtainium_allthemodium_alloy")
give("kinetic_absorb", 2, "vibranium")
give("overreach", 1, "vibranium_allthemodium_alloy")
give("overreach", 2, "unobtainium_allthemodium_alloy")
give("worldbreaker", 2, "unobtainium_vibranium_alloy", "unobtainium")
give("dense", 1, "iridium")
give("quicksilver", 1, "cinnabar")
give("fluorescent", 1, "fluorite")
give("gobber_glide", 1, "gobber")
give("lava_wader", 1, "gobber_nether")
give("ender_step", 2, "gobber_end")
# Creatures and vanilla
give("fleet_footed", 1, "roadrunner_feather")
give("debilitating_sting", 1, "tarantula_hawk_wing")
give("survivor", 1, "cockroach_wing")
give("bloodletting", 1, "blood_sac")
give("antivenom", 1, "hemolymph_sac")
give("void_ripper", 2, "void_worm")
give("lava_strider", 1, "straddlite")
give("echolocation", 1, "whale_tooth")
give("frenzy", 1, "shark_tooth")
give("serrated", 1, "serrated_shark_tooth")
give("venomous", 1, "centipede_leg")
give("death_roll", 1, "crocodile")
give("ambush", 1, "dropbear_claw")
give("elastic", 1, "elastic_tendon")
give("dodge", 1, "emu_feather")
give("farsight", 1, "farseer_arm")
give("angler", 1, "fish_bones")
give("frost_gore", 1, "froststalker_horn")
give("bounding", 1, "gazelle_horn")
give("septic_bite", 1, "komodo_spit")
give("grasp", 1, "lost_tentacle")
give("rut", 1, "moose_antler")
give("bandit", 1, "racoon_tail")
give("shell_up", 1, "rocky_shell")
give("magma_bite", 1, "serpent_tooth")
give("spiked", 1, "spiked_scute")
give("hibernate", 1, "bear_fur")
give("stampede", 1, "bison_fur")
give("bounding", 1, "kangaroo_hide", part="lining")
give("myalite", 1, "myalite_crystal")
give("supple", 1, "bonded_leather", part="grip")
give("ravager", 1, "ravager_hide", part="grip")
give("ender_scale", 2, "ender_dragon_scale", part="coating")
give("silken", 1, "silk", part="binding")
give("sand_runner", 1, "antlion_fur", part="lining")
give("thrasher_bite", 1, "thrasher_tooth", part="tip")
give("crushing_claw", 1, "karkinos_claw", part="tip")
give("elder_guard", 1, "elderscale", part="coating")
give("searing", 1, "lava_crab_claw", part="tip")
give("soul_ward", 1, "soulscale", part="coating")
give("binding", 1, "chains")
give("warp_strike", 1, "ender_pearl")
give("sculk_silence", 1, "echo_shard")
give("starborn", 2, "nether_star")
give("conduit", 1, "heart_of_the_sea")
give("tidecaller", 1, "prismarine_rod", part="rod")
give("fireproof_core", 1, "netherite_rod", part="rod")

# Ideas that need the other mod's code; listed in the doc, not built yet
PLANNED = {
    "deorum": ("Aureal Gilding", "Forbidden Arcanus Aureal", "Kills restore Aureal; +15% XP"),
    "arcane_crystal": ("Aureal Focus", "Forbidden Arcanus Aureal", "Faster Aureal regeneration"),
    "corrupted_arcane_crystal": ("Corruption Feed", "Forbidden Arcanus Corruption", "More damage the higher your Corruption"),
    "thaumium": ("Vis Attuned", "Thaumaturge vis aura", "Repairs by drawing vis from the aura"),
    "void_metal": ("Void Hunger", "Thaumaturge vis aura and flux", "Fast self-repair that releases flux"),
    "mithrillium": ("Aura Mend", "Thaumaturge vis aura", "Repairs from the aura"),
    "primordial_pearl": ("Primal Aspects", "Thaumaturge aspects", "A random primal aspect effect on each hit"),
    "charged_void_metal": ("Overcharge", "—", "Every 5th hit deals +50% damage"),
    "rifting": ("Alienis Cap", "—", "Sneak-jump blinks a few blocks"),
    "spirit_attuned_gem": ("Spirit Bond", "Occultism familiars", "Familiars and summoned spirits are stronger"),
    "arcane_gold": ("Soul Reaping", "Eidolon soul shards", "Undead drop soul shards"),
    "celestial_crystal": ("Constellation", "Astral Sorcery attunement", "Effect follows your attuned constellation"),
    "dark_gem": ("Blood Thirst", "EvilCraft blood", "Kills fill blood containers you carry"),
    "energetic_alloy": ("Empowered", "Forge Energy", "Holds energy and spends it before durability"),
    "vibrant_alloy": ("Empowered", "Forge Energy", "Holds energy and spends it before durability"),
    "dark_steel": ("Dark Steel Core", "Forge Energy", "Holds energy and spends it before durability"),
    "pulsating_alloy": ("Travel Link", "Ender IO Travel Anchors", "Teleport to a Travel Anchor you look at"),
    "soularium": ("Soul Binding", "Ender IO Soul Vials", "Kills fill an empty Soul Vial"),
    "pulsating_crystal": ("Pulse", "Forge Energy", "Recharges energy slowly"),
    "vibrant_crystal": ("XP Resonance", "Ender IO liquid XP", "More XP, sent to an XP tank you carry"),
    "ender_crystal": ("Ender Pocket", "—", "Drops go straight into your inventory"),
    "energized_steel": ("Static Charge", "Powah energy", "Spends energy for extra damage"),
    "blazing_crystal": ("Blazing Charge", "Powah energy", "Spends energy to set targets on fire"),
    "niotic_crystal": ("Niotic Charge", "Powah energy", "Spends energy instead of durability"),
    "spirited_crystal": ("Spirited", "Powah energy", "Jump Boost and speed while charged"),
    "nitro_crystal": ("Nitro", "Powah energy", "Haste after kills while charged"),
    "draconium": ("Energy Core", "Draconic Evolution energy", "Holds energy like a Wyvern tool"),
    "awakened_draconium": ("Shield Capacitor", "Draconic Evolution shield", "A small energy shield absorbs hits"),
    "fluix": ("ME Link", "AE2 network", "Mined blocks go into your ME network"),
    "quartz_enriched_iron": ("RS Link", "Refined Storage network", "Mined blocks go into your RS network"),
    "dark_matter": ("Matter Charge", "ProjectE charge key and EMC", "Charge modes; repairs from Klein Stars"),
    "red_matter": ("Matter Collapse", "ProjectE charge key and EMC", "Charge modes up to 3x3; repairs from Klein Stars"),
    "ianthium": ("EMC Condensing", "ProjectE EMC", "Kills add EMC"),
    "zeiton": ("Temporal", "Time Vortex energy", "Haste after mining a run of blocks"),
    "artron_crystal": ("Chronal", "Time Vortex artron", "Haste after each kill"),
    "time_crystal": ("Time Warp", "Just Dire Things time fluid", "Speed up a crop or machine"),
    "inferium": ("Essence Harvest", "Mystical Agriculture crops", "Extra essence from MA crops of its tier"),
    "prudentium": ("Essence Harvest", "Mystical Agriculture crops", "Extra essence from MA crops of its tier"),
    "tertium": ("Essence Harvest", "Mystical Agriculture crops", "Extra essence from MA crops of its tier"),
    "imperium": ("Essence Harvest", "Mystical Agriculture crops", "Extra essence from MA crops of its tier"),
    "supremium": ("Essence Harvest", "Mystical Agriculture crops", "Extra essence from MA crops of its tier"),
    "awakened_supremium": ("Awakened Harvest", "Mystical Agriculture crops", "Essence Harvest 2"),
    "insanium": ("Insane Harvest", "Mystical Agradditions crops", "Essence Harvest 3"),
    "soulium": ("Soul Siphon", "Mystical Agriculture Soul Jars", "Kills fill Soul Jars you carry"),
    "mithminite_handle": ("Primal Weave", "Thaumaturge vis aura", "Repairs from the aura"),
    "mithminite_fabric": ("Primal Weave", "Thaumaturge vis aura", "Repairs from the aura"),
    "adaminite_fabric": ("Primal Weave", "Thaumaturge vis aura", "Repairs from the aura"),
    "ichor_cloth": ("Ichor Flow", "Thaumaturge vis aura", "Repairs from the aura"),
    "ichorcloth_rod": ("Ichor Flow", "Thaumaturge vis aura", "Repairs from the aura"),
    "enchanted_string": ("Enchanted Weave", "—", "More enchantability"),
    "enchanted_fabric": ("Enchanted Weave", "—", "More enchantability"),
    "enchanted_metal": ("Enchanted Weave", "\u2014", "More enchantability"),
    "mimicream": ("Mimic", "—", "Copies a trait from the other main material"),
}


def write(path, obj):
    full = os.path.join(ROOT, path)
    os.makedirs(os.path.dirname(full), exist_ok=True)
    with open(full, "w") as f:
        json.dump(obj, f, indent=2, sort_keys=True)
        f.write("\n")


def main():
    # traits
    lang_path = os.path.join(ROOT, f"assets/{NS}/lang/en_us.json")
    lang = json.load(open(lang_path))
    mods = set()
    for tid, t in TRAITS.items():
        base = f"compat/{t['mod']}/" if t["mod"] else ""
        if t["mod"]:
            mods.add(t["mod"])
        write(f"{base}data/{NS}/silentgear_traits/{tid}.json", {
            "conditions": t["conditions"], "effects": t["effects"], "max_level": t["max_level"],
            "name": {"translate": f"trait.{NS}.{tid}"}, "description": {"translate": f"trait.{NS}.{tid}.desc"},
        })
        lang[f"trait.{NS}.{tid}"] = t["name"]
        lang[f"trait.{NS}.{tid}.desc"] = t["desc"]
    write(f"assets/{NS}/lang/en_us.json", lang)
    # entity tags
    for name, ids in ENTITY_TAGS.items():
        write(f"data/{NS}/tags/entity_type/{name}.json",
              {"replace": False, "values": [{"id": i, "required": False} for i in ids]})
    for mod in mods:
        mcmeta = os.path.join(ROOT, f"compat/{mod}/pack.mcmeta")
        if not os.path.exists(mcmeta):
            write(f"compat/{mod}/pack.mcmeta",
                  {"pack": {"description": f"Silent Crossroads: {mod} compatibility", "pack_format": 34}})
    # give traits to materials
    missing = []
    for mid, entries in ASSIGN.items():
        path = os.path.join(MATS, f"{mid}.json")
        if not os.path.exists(path):
            missing.append(mid)
            continue
        mat = json.load(open(path))
        props = mat["properties"]
        for tid, level, part in entries:
            parts = [f"silentgear:{part}"] if part else (["silentgear:main"] if "silentgear:main" in props
                                                          else [next(iter(props))])
            full = tid if ":" in tid else f"{NS}:{tid}"
            for p in parts:
                if p not in props:
                    missing.append(f"{mid}/{p}")
                    continue
                lst = props[p].setdefault("traits", [])
                lst[:] = [x for x in lst if x["trait"] != full]
                lst.append({"conditions": [], "level": level, "trait": full})
        with open(path, "w") as f:
            json.dump(mat, f, indent=2, sort_keys=True)
            f.write("\n")
    if missing:
        sys.exit(f"missing materials or parts: {missing}")
    print(len(TRAITS), "traits,", sum(len(v) for v in ASSIGN.values()), "assignments; compat mods:", sorted(mods))
    return sorted(mods)


if __name__ == "__main__":
    main()
