"""Makes the addon's Create recipes from Education Edition's own chemistry tables.

Run it from anywhere after the chemistry data changes:

    python addons/create/generate_recipes.py

It reads ChemData.java from the 1.21.1 sources (the only Minecraft version Create runs on with NeoForge) and
rewrites the mixing and crushing folders in src/main/resources/data/edu_create/recipe. Don't edit those JSON files by
hand. (The crafting folder next to them holds the machines' own recipes, which are written by hand.)

What it makes:
  mixing/compound/<id>.json    Mechanical Mixer: elements -> compound          (the Compound Creator)
  mixing/natural/<id>.json     Mechanical Mixer: elements -> charcoal, ink sac or sugar
  mixing/lab/<id>.json         Heated Mechanical Mixer: Lab Table reactions    (the Lab Table)
  crushing/<id>.json           Crushing Wheels: item or compound -> elements   (the Material Reducer)
"""

import json
import re
import shutil
from pathlib import Path

ADDON = Path(__file__).resolve().parent
REPO = ADDON.parent.parent
CHEM_DATA = REPO / "versions/1.21.1/src/main/java/edu/chemistry/data/ChemData.java"
OUT = ADDON / "src/main/resources/data/edu_create/recipe"

# Create caps: crushing takes 1 item and gives at most 7 outputs; basin mixing takes at most 64 items.
CRUSHING_MAX_OUTPUTS = 7
MIXING_MAX_INPUTS = 64
CRUSHING_TIME = 150  # the same processing time Create gives its ore crushing

# Items Create 6 already crushes or mills (Crushing Wheels run millstone recipes too). Two recipes for one input
# make the wheels pick one at random, which would break Create's ore and gravel processing, so these stay with the
# Material Reducer only. From Create 6.0.11's data/create/recipe/{crushing,milling}, tags included.
CREATE_ALREADY_CRUSHES = {
    "minecraft:andesite", "minecraft:charcoal", "minecraft:clay", "minecraft:coal", "minecraft:coal_ore",
    "minecraft:cobblestone", "minecraft:diamond_ore", "minecraft:diorite", "minecraft:emerald_ore",
    "minecraft:end_stone", "minecraft:glowstone", "minecraft:gold_ore", "minecraft:granite", "minecraft:gravel",
    "minecraft:ice", "minecraft:ink_sac", "minecraft:iron_ore", "minecraft:lapis_lazuli", "minecraft:lapis_ore",
    "minecraft:nether_quartz_ore", "minecraft:netherrack", "minecraft:obsidian", "minecraft:redstone_ore",
    "minecraft:sand", "minecraft:sandstone", "minecraft:terracotta",
}

# The Lab Table's reactions (LabReactions.java), as (name, [(item, count)], result). The medicines are left out:
# they need an awkward potion, and they're brewed in a brewing stand anyway, which hoppers and funnels already
# automate. Elephant toothpaste is left out too, because all it makes is Garbage.
LAB_REACTIONS = [
    ("bleach", [("edu:water", 3), ("edu:sodium_hypochlorite", 3)], "edu:bleach"),
    ("heat_block", [("edu:element_26", 1), ("edu:water", 1), ("minecraft:charcoal", 1), ("edu:salt", 1)],
     "edu:heat_block"),
    ("ice_bomb", [("edu:sodium_acetate", 4)], "edu:ice_bomb"),
    ("super_fertilizer", [("edu:ammonia", 1), ("edu:element_15", 1)], "edu:super_fertilizer"),
    ("magnesium_salts", [("edu:element_12", 1), ("edu:salt", 1)], "edu:magnesium_salts"),
]


def java_table(src, name):
    body = re.search(name + r" = \{(.*?)\n    \};", src, re.S).group(1)
    return [(ints(nums), comment) for nums, comment in re.findall(r"\{([^}]*)\},\s*//\s*(\w+)", body)]


def ints(text):
    return [int(x) for x in text.split(",")] if text.strip() else []


def java_strings(src, name):
    return re.findall(r'"([^"]*)"', re.search(name + r" = \{([^}]*)\};", src).group(1))


def pairs(flat):
    return [(flat[i], flat[i + 1]) for i in range(0, len(flat), 2)]


def element(z):
    return "edu:element_%d" % z


def mixing(ingredients, result, heated=False):
    """ingredients: [(item id, count)]. Create counts an ingredient once per entry, so it's repeated."""
    entries = [{"item": item} for item, count in ingredients for _ in range(count)]
    if len(entries) > MIXING_MAX_INPUTS:
        raise ValueError("%s needs %d items, more than a basin recipe takes" % (result, len(entries)))
    recipe = {"type": "create:mixing"}
    if heated:
        recipe["heat_requirement"] = "heated"
    recipe["ingredients"] = entries
    recipe["results"] = [{"id": result}]
    return recipe


def reducer_stacks(element_pairs, extra):
    """What the Material Reducer gives for one item (Chemistry.reduce): stacks of at most 64, at most 9 of them."""
    stacks = []
    for z, count in element_pairs:
        while count > 0 and len(stacks) < 9:
            n = min(count, 64)
            stacks.append((element(z), n))
            count -= n
    if extra and len(stacks) < 9:
        stacks.append((extra, 1))
    return stacks


def crushing(item, stacks):
    trimmed = len(stacks) > CRUSHING_MAX_OUTPUTS
    if trimmed:
        # keep the biggest outputs, in the reducer's order
        keep = sorted(range(len(stacks)), key=lambda i: -stacks[i][1])[:CRUSHING_MAX_OUTPUTS]
        stacks = [stacks[i] for i in sorted(keep)]
    results = []
    for out, count in stacks:
        entry = {"id": out}
        if count > 1:
            entry["count"] = count
        results.append(entry)
    return {"type": "create:crushing", "ingredients": [{"item": item}], "processing_time": CRUSHING_TIME,
            "results": results}, trimmed


def write(path, recipe):
    path = OUT / path
    if path.exists():
        raise ValueError("two recipes would be written to " + str(path))
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(recipe, indent=2) + "\n", encoding="utf-8", newline="\n")


def main():
    src = CHEM_DATA.read_text(encoding="utf-8")
    for folder in ("mixing", "crushing"):
        if (OUT / folder).exists():
            shutil.rmtree(OUT / folder)
    made = {"mixing": 0, "lab": 0, "crushing": 0}
    trimmed = []

    # Compound Creator -> Mechanical Mixer
    for flat, compound in java_table(src, "COMPOUND_RECIPES"):
        if flat:
            write("mixing/compound/%s.json" % compound, mixing([(element(z), n) for z, n in pairs(flat)],
                                                              "edu:" + compound))
            made["mixing"] += 1
    natural_items = java_strings(src, "NATURAL_ITEMS")
    natural_recipes = re.search(r"NATURAL_RECIPES = \{(.*)\};", src).group(1)
    for item, flat in zip(natural_items, re.findall(r"\{([^{}]*)\}", natural_recipes)):
        write("mixing/natural/%s.json" % item.split(":")[1],
              mixing([(element(z), n) for z, n in pairs(ints(flat))], item))
        made["mixing"] += 1

    # Lab Table -> heated Mechanical Mixer
    for name, ingredients, result in LAB_REACTIONS:
        write("mixing/lab/%s.json" % name, mixing(ingredients, result, heated=True))
        made["lab"] += 1

    # Material Reducer -> Crushing Wheels
    extras = dict(re.findall(r'REDUCTION_EXTRAS\.put\("([^"]+)", "([^"]+)"\);', src))
    inputs = [(item, ints(flat), extras.get(item))
              for item, flat in re.findall(r'REDUCTIONS\.put\("([^"]+)", new int\[\] \{([^}]*)\}\);', src)]
    inputs += [("edu:" + compound, flat, None) for flat, compound in java_table(src, "COMPOUND_MAKEUP")]
    for item, flat, extra in inputs:
        if not flat or item in CREATE_ALREADY_CRUSHES:
            continue
        recipe, cut = crushing(item, reducer_stacks(pairs(flat), extra))
        write("crushing/%s.json" % item.split(":")[1], recipe)
        made["crushing"] += 1
        if cut:
            trimmed.append(item)

    print("mixing: %(mixing)d compound recipes, %(lab)d lab reactions; crushing: %(crushing)d" % made)
    print("skipped (Create already crushes them): %d" % len(CREATE_ALREADY_CRUSHES))
    print("crushing trimmed to %d outputs: %s" % (CRUSHING_MAX_OUTPUTS, ", ".join(trimmed) or "none"))


if __name__ == "__main__":
    main()
