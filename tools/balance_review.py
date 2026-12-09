"""Balance review: every material's current stats next to the proposed ones, with the evidence behind them.

Changes nothing in the mod. It writes a JSON report (and a CSV) for the review page:

    python3 -I tools/balance_review.py report.json path/to/mods [more/mods ...]

For each material with a main part (tools and armor):
  - materials with their own gear in their mod (native_gear.NATIVE): that gear converted to Silent Gear's scale
    for the material's tier, kept within 5% of the tier's band (how far it sat outside is reported);
  - endgame materials (add_metals.TOP): unchanged, they already use their mods' own numbers;
  - the rest: unchanged, but checked against the recipe graph from the mod jars: a material crafted from other
    materials should not be weaker than the strongest of them.
Armor and toughness follow the material's place in its tier the same way as its tools.
Every material gets a test-gear score (sword damage, pickaxe speed, durability) compared with its neighbors.
"""
import csv
import glob
import json
import math
import os
import re
import sys
import zipfile

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
MATS = os.path.join(HERE, "..", "src", "main", "resources", "data", "silentcrossroads", "silentgear_materials")
TAGS = os.path.join(HERE, "..", "src", "main", "resources", "data")

import add_metals  # noqa: E402
import native_gear  # noqa: E402

STATS = ("durability", "harvest_speed", "attack_damage", "armor", "armor_toughness")
SHORT = {"durability": "dur", "harvest_speed": "speed", "attack_damage": "atk"}


def load_materials():
    out = {}
    for f in sorted(glob.glob(os.path.join(MATS, "*.json"))):
        d = json.load(open(f))
        main = d["properties"].get("silentgear:main")
        if not main or "harvest_tier" not in main:
            continue
        mid = os.path.basename(f)[:-5]
        out[mid] = {"ingredient": d["crafting"]["ingredient"], "tier": main["harvest_tier"]["name"],
                    **{k: main.get(k) if not isinstance(main.get(k), dict) else main[k].get("value") for k in STATS}}
    return out


def tag_items(tag, jar_tags, seen=None):
    seen = seen or set()
    if tag in seen:
        return set()
    seen.add(tag)
    ns, path = tag.split(":", 1)
    items = set()
    f = os.path.join(TAGS, ns, "tags", "item", path + ".json")
    values = json.load(open(f))["values"] if os.path.exists(f) else []
    values = values + jar_tags.get(tag, [])
    for v in values:
        v = v["id"] if isinstance(v, dict) else v
        items |= tag_items(v[1:], jar_tags, seen) if v.startswith("#") else {v}
    return items


def read_jars(folders):
    """Item tags and recipes from every jar: (tag -> values, [(result item, [ingredient items/tags])])."""
    jar_tags, recipes = {}, []
    for folder in folders:
        for jar in glob.glob(os.path.join(folder, "*.jar")):
            try:
                z = zipfile.ZipFile(jar)
            except zipfile.BadZipFile:
                continue
            for name in z.namelist():
                m = re.match(r"data/([^/]+)/tags/items?/(.+)\.json$", name)
                if m:
                    try:
                        vals = json.loads(z.read(name))["values"]
                        jar_tags.setdefault(f"{m.group(1)}:{m.group(2)}", []).extend(vals)
                    except Exception:
                        pass
                    continue
                if re.match(r"data/[^/]+/recipes?/.+\.json$", name):
                    try:
                        r = json.loads(z.read(name))
                    except Exception:
                        continue
                    res = r.get("result") or r.get("output") or r.get("results")
                    if isinstance(res, list):
                        res = res[0] if res else None
                    rid = None
                    if isinstance(res, dict):
                        rid = res.get("id") or res.get("item")
                    elif isinstance(res, str):
                        rid = res
                    if not isinstance(rid, str) or not rid:
                        continue
                    body = {k: v for k, v in r.items() if k not in ("result", "output", "results")}
                    ins = set(re.findall(r'"(?:item|id)"\s*:\s*"([a-z0-9_.-]+:[a-z0-9_/.-]+)"', json.dumps(body)))
                    ins |= {"#" + t for t in re.findall(r'"tag"\s*:\s*"([a-z0-9_.-]+:[a-z0-9_/.-]+)"', json.dumps(body))}
                    recipes.append((rid, ins))
    return jar_tags, recipes


def score(s):
    """Test gear: a sword's damage, a pickaxe's speed and durability, one number to compare materials by."""
    return (s["attack_damage"] or 0) + 4 + 0.5 * (s["harvest_speed"] or 0) + math.log2(max(1, s["durability"] or 1))


def main(path, folders):
    mats = load_materials()
    jar_tags, recipes = read_jars(folders)
    item_mat = {}
    for mid, m in mats.items():
        ing = m["ingredient"]
        items = {ing["item"]} if "item" in ing else tag_items(ing["tag"], jar_tags) if "tag" in ing else set()
        for it in items:
            item_mat.setdefault(it, mid)

    def ing_mats(ins):
        out = set()
        for i in ins:
            items = tag_items(i[1:], jar_tags) if i.startswith("#") else {i}
            out |= {item_mat[x] for x in items if x in item_mat}
        return out

    made_from = {}
    for rid, ins in recipes:
        if rid in item_mat:
            mid = item_mat[rid]
            parents = ing_mats(ins) - {mid}
            if parents:
                made_from.setdefault(mid, set()).update(parents)

    rows = []
    for mid, m in sorted(mats.items()):
        cur = {k: m[k] for k in STATS}
        prop = dict(cur)
        why, flags = [], []
        band = native_gear.band_of(m["tier"])
        if mid in add_metals.TOP:
            why.append("endgame: already uses its mod's own gear numbers (unchanged)")
        elif mid in native_gear.NATIVE and band:
            raw, lim, _ = native_gear.to_silent_gear(mid, m["tier"])
            src = native_gear.NATIVE[mid][3]
            n = native_gear.NATIVE[mid]
            why.append(f"{src}: {n[0] or 'no'} durability, speed {n[1]}, +{n[2]} attack, on Silent Gear's {band} scale")
            for k, key in (("dur", "durability"), ("speed", "harvest_speed"), ("atk", "attack_damage")):
                if k in lim:
                    prop[key] = round(lim[k]) if k == "dur" else round(lim[k] * 2) / 2
                    if raw[k] > 0 and abs(lim[k] - raw[k]) / raw[k] > 0.15:
                        flags.append(f"its own gear's {k} ({raw[k]:.0f}) is {'above' if raw[k] > lim[k] else 'below'} "
                                     f"Silent Gear's {band} tier; held at {prop[key]}")
            # armor follows its place in the tier, like its tools
            lo_hi = add_metals.LADDER[band]
            d_lo, d_hi = lo_hi[0]
            f = min(1.0, max(0.0, (prop["durability"] - d_lo) / (d_hi - d_lo)))
            a_lo, a_hi = lo_hi[3]
            t_lo, t_hi = lo_hi[4]
            prop["armor"] = round(a_lo + (a_hi - a_lo) * f)
            prop["armor_toughness"] = round((t_lo + (t_hi - t_lo) * f) * 2) / 2
        else:
            why.append("no gear of its own: keeps its place in its tier")
        parents = sorted(made_from.get(mid, set()) & set(mats))
        rows.append({"id": mid, "tier": m["tier"], "band": band or "endgame", "current": cur, "proposed": prop,
                     "made_from": parents, "why": why, "flags": flags})

    by_id = {r["id"]: r for r in rows}
    for r in rows:
        r["score_current"] = round(score(r["current"]), 2)
        r["score_proposed"] = round(score(r["proposed"]), 2)
    for r in rows:
        for p in r["made_from"]:
            if by_id[p]["band"] != "endgame" or r["band"] == "endgame":
                if r["score_proposed"] < by_id[p]["score_proposed"] * 0.95:
                    r["flags"].append(f"made from {p} but weaker than it "
                                      f"({r['score_proposed']} vs {by_id[p]['score_proposed']})")
    # outliers inside a band: test gear more than 15% from the band's median (metals only: endgame materials and
    # parts that only carry a main part for armor or bows are left out)
    def compared(r):
        return r["band"] != "endgame" and r["id"] not in add_metals.TOP and (r["current"]["durability"] or 0) > 50
    bands = {}
    for r in rows:
        if compared(r):
            bands.setdefault(r["band"], []).append(r["score_proposed"])
    order = ["stone", "iron", "diamond", "netherite"]
    for r in rows:
        r["suggest"] = ""
        # its own gear is far beyond its tier: it likely belongs one tier up
        if r["id"] in native_gear.NATIVE and r["band"] in order[:-1]:
            raw = native_gear.to_silent_gear(r["id"], r["tier"])[0]
            hi = add_metals.LADDER[r["band"]][0][1]
            if raw.get("dur", 0) > hi * 1.5 and (raw.get("atk", 0) > add_metals.LADDER[r["band"]][1][1] or
                                                    raw.get("dur", 0) > hi * 2.5):
                nxt = order[order.index(r["band"]) + 1]
                r["suggest"] = f"move up to the {nxt} tier (its own gear is that strong)"
        if not compared(r):
            continue
        vals = sorted(bands[r["band"]])
        med = vals[len(vals) // 2]
        if abs(r["score_proposed"] - med) / med > 0.15:
            r["flags"].append(f"test gear {r['score_proposed']} is {'above' if r['score_proposed'] > med else 'below'} "
                              f"its tier's middle ({med}) by more than 15%")
    json.dump(rows, open(path, "w"), indent=1)
    with open(path[:-5] + ".csv", "w", newline="") as f:
        w = csv.writer(f)
        w.writerow(["material", "tier", "dur now", "dur new", "speed now", "speed new", "atk now", "atk new",
                    "armor now", "armor new", "tough now", "tough new", "made from", "why", "flags", "suggestion"])
        for r in rows:
            c, p = r["current"], r["proposed"]
            w.writerow([r["id"], r["tier"], c["durability"], p["durability"], c["harvest_speed"], p["harvest_speed"],
                        c["attack_damage"], p["attack_damage"], c["armor"], p["armor"], c["armor_toughness"],
                        p["armor_toughness"], " ".join(r["made_from"]), "; ".join(r["why"]), "; ".join(r["flags"]),
                        r["suggest"]])
    changed = sum(1 for r in rows if r["current"] != r["proposed"])
    flagged = sum(1 for r in rows if r["flags"])
    print(f"{len(rows)} materials, {changed} would change, {flagged} flagged, {len(made_from)} with recipe parents")


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2:])
