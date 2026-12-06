# Silent Compat

A Silent Gear add-on for **Minecraft 1.21.1 / NeoForge**.

## Gear Forge (needs Productive Metalworks)

When [Productive Metalworks](https://www.curseforge.com/minecraft/mc-mods/productive-metalworks) is installed, Silent Compat adds the **Gear Forge**, a small multiblock that connects to a Foundry through a drain and forges Silent Gear parts out of molten metal. Pour in more than one metal and the part comes out as an alloy, the same as one made in the Metal Alloyer.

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

1. Melt metals in the Foundry as usual.
2. Open the controller. The left panel lists the Foundry metals that Silent Gear can use. Click **+** to pour one ingot's worth into the basin (Shift-click pours as much as fits). Click **-** in the basin panel to pour one back (Shift-click: all of it). The gauge in the middle shows the mix; hover it to see the percentages.
3. Click **Forge**. What you get depends on the blueprint slot:
   - **No blueprint, two or more metals:** alloy ingots, the same as the Metal Alloyer makes. 2 iron + 1 copper gives 3 alloy ingots.
   - **Blueprint:** a part. One metal gives a normal part. Several metals give an alloy part, with the ratio you poured in (6 iron + 2 copper is a 3:1 iron-copper alloy). The basin must hold exactly the ingots the part needs.
   - **Blueprint, empty basin, alloy items in the left slot:** a part made from those alloy items (alloy ingot, crude alloy, super alloy, hybrid gem).

The line above your inventory always says what's missing.

With **Silent Gear Metalworks** installed, its crafting-table recipes for parts made from alloy items are turned off, so alloy parts go through the Gear Forge.

## Building the mod

GitHub Actions builds the jar on every push. Open the **Actions** tab, pick the latest run and download the `silentcompat-jar` artifact.

Locally, with Gradle 8.14 and Java 21: `gradle build`. The jar ends up in `build/libs/`.
