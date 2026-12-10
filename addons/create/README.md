# Education Edition: Create

An addon that lets [Create](https://modrinth.com/mod/create) do Education Edition's chemistry, so you can build factories that make compounds, run lab reactions and break things down into elements. It adds two machines of its own, and recipes for Create's Mechanical Mixer and Crushing Wheels.

It runs on **Minecraft 1.21.1** with **NeoForge**, the only Education Edition version Create is out for. You need **Education Edition 2.2.2 or newer** (the 1.21.1 NeoForge jar) and **Create 6**.

## The machines

The Mechanical Reducer is an andesite casing with a glass wall at the front, a funnel intake on each end and a toothed crushing drum turning inside. The Mechanical Compounder is a copper frame with a glass mixing chamber, a whisk turning inside and a molecule on its lid. Both run like Create's Millstone: turn them with a shaft from below or a cogwheel beside them (they use 4 stress units per RPM, like the Millstone, and work faster the faster they turn). Take what they make out with funnels, chutes or a hopper underneath, from any side. Right-click one with an empty hand to take its outputs (or its inputs, if it hasn't made anything yet).

- **Feeding the Reducer:** things go in only through its two funnel intakes, the ends either side of the glass, from a funnel, belt or hopper there. It won't take anything from the top, the back or through the glass. Place it with the glass toward you. Behind the glass you can watch the item it's breaking down sitting on the blades, turning with them, shaking and shrinking away as the crumbs fly off.
- **Feeding the Compounder:** funnels, chutes, belts or hoppers on any side, or items dropped on top.

| Machine | Does the job of | What it does |
| --- | --- | --- |
| **Mechanical Reducer** | Material Reducer | Breaks blocks, items and compounds down into all their elements, exactly as the Material Reducer does: up to nine stacks, and anything the Material Reducer takes, cobblestone and ores included. |
| **Mechanical Compounder** | Compound Creator | Put the compound you want in the filter slot on top. It takes in only the elements that compound needs, each in a slot of its own, and makes one every time it has a full recipe's worth: always the compound you set, never a different one that happens to fit. Works with charcoal, ink sacs and sugar too. |

Crafting them:

- **Mechanical Reducer:** a Millstone between two Andesite Casings, with an Iron element above it.
- **Mechanical Compounder:** a Compound Creator between two Andesite Casings, with a Cogwheel above it.

They're in Create's creative tab.

## Recipes for Create's machines

| Machine | Does the job of | What it does |
| --- | --- | --- |
| **Mechanical Mixer** over a Basin | Compound Creator | Mixes elements into compounds: 2 Hydrogen and 1 Oxygen make Water. Every Compound Creator recipe works, and so do charcoal, ink sacs and sugar. |
| **Mechanical Mixer** over a Basin on a lit **Blaze Burner** | Lab Table | Runs the Lab Table's reactions: Bleach, Heat Block, Ice Bomb, Super Fertilizer and Magnesium Salts. |
| **Crushing Wheels** | Material Reducer | Breaks blocks, items and compounds back down into their elements. |

All the recipes show up in JEI under Create's own categories.

Things to know:

- **The mixer makes the biggest recipe that fits.** Like any Create mixer, it doesn't need exact amounts the way the Compound Creator does. With 2 Hydrogen and 2 Oxygen in the basin it makes Hydrogen Peroxide, not Water. Feed it the right amounts, or use the Mechanical Compounder, which only makes what it's set to.
- **Create's own crushing comes first.** Things Create already crushes or mills keep doing what they do in Create, so ore processing isn't broken: ores, cobblestone, gravel, sand, sandstone, andesite, diorite, granite, clay, terracotta, coal, charcoal, netherrack, end stone, obsidian, glowstone, ice, ink sacs and lapis. Use the Mechanical Reducer for those.
- **Crushing gives at most 7 outputs.** That's Create's limit, and the Material Reducer gives up to 9, so a few things lose their smallest elements (the Mechanical Reducer gives all of them): cobblestone slabs, stairs and walls, mossy cobblestone (and its slab, stairs and wall), dirt, magma blocks and lava buckets.
- **Medicines** come from a brewing stand, which hoppers and funnels already automate, so the addon doesn't add them to the mixer. The Element Constructor has no items going in, so it has nothing to automate.

## Installing

Put these in your `mods` folder: NeoForge for 1.21.1, `education-edition-<version>+1.21.1-neoforge.jar`, Create 6 for 1.21.1, and `education-edition-create-<version>+1.21.1.jar`.

## How it's made

| Path | What's there |
| --- | --- |
| `src/main/java/edu/chemistry/create/machine` | The two machines. They're Create kinetic blocks built like the Millstone, and they use Education Edition's own chemistry code (`Chemistry.reduce` and `ChemData`'s recipes), so they always agree with the Material Reducer and Compound Creator. |
| `src/main/java/edu/chemistry/create/client` | Drawing each machine's turning rotor (through Flywheel when it's on) and the Compounder's filter |
| `blockbench` | The machines' Blockbench projects: the frame (`<machine>.bbmodel`), the turning rotor (`<machine>_rotor.bbmodel`) and the two together for the item (`<machine>_item.bbmodel`) |
| `src/main/resources/assets/edu_create` | The models exported from those projects, the textures of the addon's own (the drum, blades, whisk and the Compounder's lid) and the English names. Casings, the shaft and the glass come from Create and Minecraft rather than being copied. |
| `src/main/resources/data/edu_create/recipe/crafting` | The machines' crafting recipes |
| `src/main/resources/data/edu_create/recipe/mixing`, `crushing` | The recipes for Create's machines, made by `generate_recipes.py` |

`generate_recipes.py` makes the mixing and crushing recipes from Education Edition's own chemistry tables (`versions/1.21.1/.../data/ChemData.java`) and its list of Lab Table reactions. Don't edit those JSON files by hand; change the tables or the script and run it again:

```sh
python addons/create/generate_recipes.py
```

## Changing the models

Open the `.bbmodel` in [Blockbench](https://www.blockbench.net/) (the textures are inside the project) and export it with **File > Export > Export Block/Item Model** over its model:

| Project | Exports to `src/main/resources/assets/edu_create/models/` |
| --- | --- |
| `mechanical_reducer.bbmodel`, `mechanical_compounder.bbmodel` | `block/<machine>.json` |
| `mechanical_reducer_rotor.bbmodel`, `mechanical_compounder_rotor.bbmodel` | `block/<machine>/rotor.json` |
| `mechanical_reducer_item.bbmodel`, `mechanical_compounder_item.bbmodel` | `item/<machine>.json` |

Keep the rotor centred on the block, since it spins around the middle. The Compounder's cog teeth reach the block's sides; the Reducer's stay inside its casing, and the item being broken down is drawn above its blades (in `ChemistryMachineRenderer`), so keep them below 7 pixels up. The Reducer's frame is drawn facing north (glass on the north side, intakes west and east), and its blockstate turns it. The frame and item models have see-through parts (the grate and the glass), so after exporting them add `"render_type": "minecraft:cutout",` back under `"parent"`: Blockbench doesn't write it.

## Building and testing

This is its own Gradle project (ModDevGradle), separate from the main one. You need JDK 21. It compiles against Create and the Education Edition 1.21.1 NeoForge jar.

```sh
cd addons/create
./gradlew build             # the jar goes to build/libs
./gradlew runGameTestServer # loads Create, Education Edition and the addon, and runs the tests
./gradlew runClient         # plays it
```

The build uses the Education Edition jar in `baseline/2.2.2/` (set `edu_jar` in `gradle.properties` to use another one). The GameTests in `src/gametest` aren't part of the jar. They check that:

- every recipe loads, crushing dirt gives its elements, and gravel still does only what Create makes it do;
- a real Mechanical Mixer turns Hydrogen and Oxygen into Water, and a heated one turns Sodium Acetate into an Ice Bomb (plus Create's own Andesite Alloy, to show the test rig itself works);
- the Mechanical Reducer takes cobblestone only through its funnel intakes (not from the top, the bottom, the back or through the glass), breaks it into all 8 of its elements and lets them be taken out;
- the Mechanical Compounder, set to Water, takes Hydrogen and Oxygen but not Carbon, and makes exactly 2 Water from 64 Hydrogen and 2 Oxygen.

If your system sets `_JAVA_OPTIONS` to a small heap such as `-Xmx512M`, clear it for the first build: setting up NeoForge decompiles Minecraft, which needs more memory than that.
