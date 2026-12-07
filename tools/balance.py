"""Final balance pass over every generated material, run after traits.py (see generate_all.sh).

1. Puts every main material with full stats on the tier ladder, ported ones included, keeping each material's place
   inside its tier (rank by its current value, then spread over the tier's range).
2. Weighs each material's traits (ours and Silent Gear's, by kind and level) and trims or lifts its stats by up to
   12% / 6% against the tier's typical trait budget: a material with strong traits has weaker stats, and the other
   way round.
3. Recomputes the stats that follow from those (armor pieces, armor durability, magic armor and damage, ranged
   damage) so they stay in proportion.

Materials above netherite keep their hand-set values in add_metals.TOP, so the Allthemodium ladder stays in order.
"""
import glob
import json
import os
import statistics

HERE = os.path.dirname(__file__)
MATS = os.path.join(HERE, "..", "src", "main", "resources", "data", "silentcrossroads", "silentgear_materials")
NS = "silentcrossroads"

LADDER = {  # same ranges as add_metals.LADDER
    #            durability     attack      speed        armor        toughness
    "stone":     ((140, 220),   (1.0, 1.5), (4.0, 6.0),  (9, 12),     (0.0, 0.5)),
    "iron":      ((250, 650),   (2.0, 3.5), (6.0, 12.0), (13, 18),    (0.0, 2.0)),
    "diamond":   ((900, 1800),  (3.0, 4.5), (8.0, 13.0), (18, 22),    (4.0, 8.0)),
    "netherite": ((2000, 3700), (6.0, 8.5), (13.0, 18.0), (22, 25),   (8.0, 12.0)),
}
KEYS = ("durability", "attack_damage", "harvest_speed", "armor", "armor_toughness")
BANDS = {"wood": "stone", "stone": "stone", "iron": "iron", "ironwood": "iron", "diamond": "diamond",
         "gobber": "diamond", "knightmetal": "diamond", "steeleaf": "diamond", "netherite": "netherite",
         "fiery": "netherite", "gobber_nether": "netherite", "gobber_end": "netherite"}

ns = {"__file__": os.path.join(HERE, "traits.py"), "__name__": "balance"}
exec(open(os.path.join(HERE, "traits.py")).read(), ns)
TRAITS = ns["TRAITS"]

# How much one level of an effect is worth, roughly in "+10% damage" units.
HOOK_POWER = {
    "energy_storage": 0.3, "energy_strike": 1.0, "energy_effect": 0.6, "energy_shield": 1.5,
    "kill_effect": 0.5, "aureal_kill": 0.4, "soul_vial": 0.4, "soul_jar": 0.4, "soul_shard": 0.4,
    "blood_fill": 0.3, "emc_kill": 0.5, "xp_bonus": 0.5, "mine_streak": 0.5, "area_mine": 2.0,
    "essence_harvest": 0.3, "linked_storage": 1.0, "drops_to_inventory": 0.6, "travel_link": 0.8, "blink": 0.8,
    "aura_repair": 0.8, "emc_repair": 1.0, "aureal_regen": 0.3, "aureal_strike": 0.8, "constellation": 0.8,
    "familiar_boost": 0.4, "time_warp": 1.0, "primal_aspects": 0.8, "overcharge": 0.8, "mimic": 1.5,
}


def effect_power(e):
    t = e["type"]
    if t == f"{NS}:mod_hook":
        p = HOOK_POWER.get(e["hook"], 0.5)
        if e["hook"] == "energy_storage" and e.get("cost", 0) > 0:
            p = 1.5  # stands in for durability while charged
        return p
    if t == f"{NS}:conditional_damage":
        bonus = e["bonus_per_level"] * 10
        if e.get("per_armor_point"):
            return 0.6 * bonus
        if e.get("target_tag") or e.get("target_in_water"):
            return 0.35 * bonus
        return bonus * (1.0 if e["condition"]["kind"] == "always" else 0.5)
    if t == f"{NS}:damage_reduction":
        if e.get("dodge_chance_per_level", 0) > 0:
            return e["dodge_chance_per_level"] * 60
        return e["reduction_per_level"] * (8 if e.get("attacker_tag") else 20)
    if t == f"{NS}:conditional_repair":
        return 0.6 if e["condition"]["kind"] == "always" else 0.4
    if t == f"{NS}:conditional_wielder_effect":
        return 0.3 if e["condition"]["kind"] != "always" else 0.6
    return {
        f"{NS}:on_hit": 0.6, f"{NS}:second_wind": 2.0, f"{NS}:reveal": 0.3,
        "silentgear:attribute": 0.5, "silentgear:wielder_effect": 0.5, "silentgear:target_effect": 0.5,
        "silentgear:cancel_effects": 0.2, "silentgear:negate_damage": 0.4, "silentgear:enchantment": 0.8,
        "silentgear:durability": 0.5 if e.get("effect_scale", -1) < 0 else -0.8,
        "silentgear:number_property_modifier": 0.3, "silentgear:item_magnet": 0.3, "silentgear:fireproof": 0.2,
        "silentgear:block_mining_speed": 0.3, "silentgear:bonus_drops": 0.6,
    }.get(t, 0.4)


def trait_power(trait_id, level):
    ns_, path = trait_id.split(":")
    if ns_ == NS and path in TRAITS:
        return sum(effect_power(e) for e in TRAITS[path]["effects"]) * level
    return 0.4 * level  # Silent Gear's own and ported traits: a middle weight


def material_power(main):
    return sum(trait_power(t["trait"], t["level"]) for t in main.get("traits", []))


def band(main):
    tier = main.get("harvest_tier")
    return BANDS.get(tier.get("name")) if isinstance(tier, dict) else None


def num(v):
    return v if isinstance(v, (int, float)) else None


def main():
    files = sorted(glob.glob(os.path.join(MATS, "*.json")))
    mats = {}
    for f in files:
        mat = json.load(open(f))
        main_part = mat["properties"].get("silentgear:main")
        if not main_part:
            continue
        b = band(main_part)
        if b and all(num(main_part.get(k)) is not None for k in KEYS) and main_part["durability"] > 0:
            mats[f] = (mat, b)

    by_band = {}
    for f, (mat, b) in mats.items():
        by_band.setdefault(b, []).append(f)

    report = []
    for b, fs in by_band.items():
        powers = {f: material_power(mats[f][0]["properties"]["silentgear:main"]) for f in fs}
        typical = statistics.median(powers.values())
        new = {f: {} for f in fs}
        for i, key in enumerate(KEYS):
            lo, hi = LADDER[b][i]
            ordered = sorted(fs, key=lambda f: (mats[f][0]["properties"]["silentgear:main"][key], f))
            n = len(ordered)
            values = [mats[f][0]["properties"]["silentgear:main"][key] for f in ordered]
            for f in ordered:
                v = mats[f][0]["properties"]["silentgear:main"][key]
                first = values.index(v)
                frac = first / (n - 1) if n > 1 else 0.5
                new[f][key] = lo + (hi - lo) * frac
        for f in fs:
            factor = max(0.88, min(1.06, 1 - 0.03 * (powers[f] - typical)))
            m = mats[f][0]["properties"]["silentgear:main"]
            old = {k: m[k] for k in KEYS}
            for key in KEYS:
                v = new[f][key] * (factor if key != "armor_toughness" or new[f][key] > 0 else 1)
                m[key] = float(round(v)) if key in ("durability", "armor") else round(v * 2) / 2
            rescale_derived(m, old)
            report.append((b, os.path.basename(f)[:-5], round(powers[f], 1), round(factor, 3),
                           int(old["durability"]), int(m["durability"]), old["attack_damage"], m["attack_damage"]))

    for f, (mat, _) in mats.items():
        with open(f, "w") as out:
            json.dump(mat, out, indent=2, sort_keys=True)
            out.write("\n")
    return report


# Part stat limits: a few ported materials had values far outside every other material's (a coating that tripled
# armor durability or doubled attack damage). (part, stat, operation) -> (lowest, highest).
PART_LIMITS = {
    ("silentgear:coating", "armor_durability", "MULTIPLY_TOTAL"): (0.0, 0.7),
    ("silentgear:coating", "durability", "MULTIPLY_TOTAL"): (0.0, 0.7),
    ("silentgear:coating", "attack_damage", "MULTIPLY_TOTAL"): (0.0, 0.6),
    ("silentgear:coating", "magic_damage", "MULTIPLY_TOTAL"): (0.0, 0.6),
    ("silentgear:coating", "knockback_resistance", "ADD"): (0.0, 2.0),
    ("silentgear:coating", "rarity", "ADD"): (0.0, 40.0),
    ("silentgear:lining", "armor_durability", "ADD"): (0.0, 20.0),
    ("silentgear:grip", "durability", "ADD"): (-150.0, 100.0),
}


def limit_parts():
    changed = []
    for f in sorted(glob.glob(os.path.join(MATS, "*.json"))):
        mat = json.load(open(f))
        dirty = False
        for part, stats in mat["properties"].items():
            for stat, mod in stats.items():
                if not isinstance(mod, dict) or "value" not in mod:
                    continue
                lim = PART_LIMITS.get((part, stat, mod.get("operation")))
                if lim and not lim[0] <= mod["value"] <= lim[1]:
                    new = max(lim[0], min(lim[1], mod["value"]))
                    changed.append((os.path.basename(f)[:-5], part.split(":")[1], stat, mod["value"], new))
                    mod["value"] = float(new)
                    dirty = True
        if dirty:
            with open(f, "w") as out:
                json.dump(mat, out, indent=2, sort_keys=True)
                out.write("\n")
    return changed


def rescale_derived(m, old):
    def ratio(key):
        return m[key] / old[key] if old[key] else 1.0

    if num(m.get("armor_durability")) is not None:
        m["armor_durability"] = float(max(1, round(m["armor_durability"] * ratio("durability"))))
    if num(m.get("magic_damage")) is not None:
        m["magic_damage"] = round(m["magic_damage"] * ratio("attack_damage") * 2) / 2
    if num(m.get("ranged_damage")) is not None:
        m["ranged_damage"] = round(m["ranged_damage"] * ratio("attack_damage"), 1)
    if num(m.get("magic_armor")) is not None:
        m["magic_armor"] = float(round(m["magic_armor"] * ratio("armor")))
    pieces = [k for k in ("armor/helmet", "armor/chestplate", "armor/leggings", "armor/boots") if k in m]
    if pieces:
        total_old = sum(m[k] for k in pieces) or 1
        target = m["armor"]
        scaled = {k: m[k] * target / total_old for k in pieces}
        rounded = {k: max(1, round(v)) for k, v in scaled.items()}
        # keep the pieces adding up to the armor value
        diff = int(target - sum(rounded.values()))
        for k in sorted(pieces, key=lambda k: -(scaled[k] - int(scaled[k])))[:abs(diff)]:
            rounded[k] += 1 if diff > 0 else -1
        for k in pieces:
            m[k] = float(rounded[k]) if isinstance(m[k], float) else rounded[k]


if __name__ == "__main__":
    import sys
    rows = main()
    limited = limit_parts()
    if "--report" in sys.argv:
        for r in limited:
            print("limited %s %s %s: %s -> %s" % r)
        for r in sorted(rows):
            print("%-9s %-32s power %5s  x%-5s  dur %5d -> %5d  atk %4s -> %4s" % r)
    print(len(rows), "materials balanced")
