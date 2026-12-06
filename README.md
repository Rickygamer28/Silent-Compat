# Silent Crossroads

A Silent Gear add-on for **Minecraft 1.21.1 / NeoForge**: where Silent Gear meets other mods.

## Materials from other mods

Silent Crossroads adds Silent Gear materials for items from other mods. Each one can only be used when its mod is installed; nothing breaks if the mod is missing.

| Mod | Materials |
|---|---|
| Twilight Forest | Fiery, Ironwood, Knightmetal, Steeleaf, Carminite, Naga Scale, Arctic Fur, Alpha Yeti Fur |
| Alex's Mobs | 29 mob drops (furs, scutes, teeth, horns, feathers, wings…) |
| Ars Nouveau | Source Gem, Magebloom Fiber |
| L_Ender's Cataclysm | Ignitium, Witherite, Monstrous Horn |
| Create | Andesite Alloy |
| Vanilla | Chains, Ender Pearl, Nether Star, Echo Shard, Heart of the Sea, Nautilus Shell and more |

### More metals

| Mod | Metals |
|---|---|
| Allthemodium | Allthemodium, Vibranium, Unobtainium (with Allthemodium's own mining tiers) |
| All The Ores / Immersive Engineering | Iridium, Constantan |
| Ice and Fire | Fire, Ice and Lightning Dragonsteel |
| Malum | Soul Stained Steel, Hallowed Gold |
| Forbidden Arcanus | Deorum |
| Draconic Evolution | Draconium, Awakened Draconium |
| Gobber | Gobber, Nether Gobber, End Gobber |
| Just Dire Things | Ferricore, Blazegold |
| Powah | Energized Steel |
| Ender IO | Conductive, Energetic, Vibrant and Pulsating Alloy, Dark Steel, End Steel, Soularium (Redstone Alloy is already in Silent Gear) |

Their stats sit on a ladder against Silent Gear's own metals: iron-tier metals near iron, diamond-tier near diamond, the endgame ones above tyrian steel, up to Unobtainium at the top. Made with `tools/add_metals.py`.

### In the Foundry (with Productive Metalworks)

Every metal above, plus Fiery, Ironwood, Knightmetal, Steeleaf, Ignitium, Witherite and Ender IO's Redstone Alloy, melts in the Foundry and casts back into ingots, nuggets (where the mod has them) and blocks. With Silent Gear Metalworks installed, their parts are cast like Silent Gear's own metals, and all of them can be mixed into alloys in the Gear Forge. Gem and mob-drop materials stay on the crafting table.

Most melt with lava (1500). Dragonsteel (2000) and Awakened Draconium (2500) need a hotter Foundry: Allthemodium's soul lava or high-powered heating coils (3000).

New traits: Mana Regen, Mana Boost, Spell Damage (Ars Nouveau), Swiftness, Knockback, Swift Sneak, Thorny, Withering, Weakening.

Most of these materials are ported from [SilentCompat](https://github.com/dragoni7/Silent-Compat) by dragoni7 (MIT), converted to Silent Gear 1.21 and rebalanced. See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

## Gear Forge (optional, needs Productive Metalworks)

When [Productive Metalworks](https://www.curseforge.com/minecraft/mc-mods/productive-metalworks) is installed, Silent Crossroads adds the **Gear Forge**, a small multiblock that connects to a Foundry through a drain and mixes molten metals into **molten alloy**, which goes back into the Foundry to be cast into Silent Gear parts and alloy ingots.

### Building it

A 3×3 structure, two layers high:

```
bottom layer      top layer
  B B B            B B B
  B B B            B . B     . = leave empty (the basin)
  B B B            B C B     C = Gear Forge Controller (front facing out)
```

- `B` = Gear Forge Bricks. At least one brick on the **top ring** has to be a **Gear Forge Link**.
- Each Link must touch a **Foundry Drain** of a formed Productive Metalworks Foundry.

### Using it

The Gear Forge is an alloy mixer. It only ever makes molten alloy; ingots and parts are cast on a casting table.

1. Melt metals in the Foundry as usual.
2. Open the controller. The left panel lists the Foundry metals that Silent Gear can use. Click **+** to pour one ingot's worth into the basin (Shift-click: as much as fits, up to 32 ingots). Click **-** in the basin panel to pour one back (Shift-click: all of it). The gauge in the middle shows the mix; hover it to see the percentages.
3. Click **Mix into molten alloy**. The metals become **molten alloy** and go back into the Foundry, e.g. 2 iron + 1 copper gives 3 ingots of Molten Iron-Copper Alloy. The mix is stored on the fluid, so different alloys stay separate in the Foundry, and the same ratio always joins the same alloy.

The line at the bottom says what happened, or why it didn't.

### Melting alloy ingots

Silent Gear alloy ingots (from the Metal Alloyer, or cast earlier) melt in the Foundry into molten alloy of the same mix, 90 mB each, as long as every metal in them can melt on its own. They need the hottest of their metals' melting temperatures. The same mix always ends up as the same fluid, whatever made it.

### Grading and starcharging

With Silent Gear Metalworks installed, Silent Gear lets the Material Grader and Starlight Charger work on parts, so grade and charge the cast part. Graded or starcharged ingots get a red tooltip warning: melting them in a Foundry loses the grade and charge.

### Casting molten alloy

Molten alloy sits in the Foundry like any other metal, so you can tap it onto a casting table:

- **Ingot cast:** one Silent Gear alloy ingot (90 mB).
- **Silent Gear Metalworks part cast:** that part, made of the alloy.
- **Silent Gear blueprint used as the cast:** that part too. Blueprints are kept, templates are used up.

The line above your inventory always says what's missing.

With **Silent Gear Metalworks** installed, its crafting-table recipes for parts made from alloy items are turned off, so alloy parts are cast from molten alloy.

## Building the mod

GitHub Actions builds the jar on every push. Open the **Actions** tab, pick the latest run and download the `silentcrossroads-jar` artifact.

Locally, with Gradle 8.14 and Java 21: `gradle build`. The jar ends up in `build/libs/`.
