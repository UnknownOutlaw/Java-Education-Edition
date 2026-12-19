<p align="center"><img src="https://raw.githubusercontent.com/UnknownOutlaw/Java-Education-Edition/main/icon.png" alt="Education Edition" width="128"></p>

# Education Edition

**Minecraft Education's chemistry and classroom features, on Java Edition.**

The chemistry and classroom content from Minecraft Education is some of the coolest stuff Minecraft has ever had, but it's been stuck on Bedrock, or behind a school login. This mod brings it over to Java on Fabric, NeoForge and Forge, kept as close to the original as possible.

Version **2.2.3** runs on **Minecraft 26.1.2, 26.3 and 1.21.1** on **Fabric, NeoForge and Forge**, and on **Minecraft 1.20.1** on **Fabric and Forge**: the same mod on every loader. There's also a **Forge port for Minecraft 1.12.2**.

---

## Features

### The Agent
Your own robot helper, just like in Education. Place it with the **Agent Spawn Egg** (it faces away from you) or use `/agent create`. Every player gets their own Agent, and right-clicking it opens its 27-slot inventory.

- Control it with `/agent` commands: **move, turn, destroy, place, till, attack, collect, drop, dropall** and **transfer**. Ask it about the world with **detect, detectredstone, inspect, getitemcount, getitemdetail** and **getposition**.
- It presses pressure plates, sets off tripwires and travels through nether portals, end portals and end gateways. `/agent tp` brings it back from anywhere, even another dimension.
- It keeps the area around it loaded while its owner is online, so it keeps working even far away.

### Code Builder
Press **C** to open **MakeCode for Minecraft** in your web browser, connected to your world. Code with blocks, JavaScript or Python, press Run, and watch it happen in game.

- Programs can move and use the Agent, place and fill blocks, summon mobs, give items, teleport, and change the time, weather and game rules.
- They can react to chat commands, blocks broken or placed, mobs killed, arrows shot, pictures taken and more.
- The world's host and World Builders can use operator commands from Code Builder, even in a world without cheats, like in Education.
- Code Builder needs an internet connection. Your projects are saved in your browser.

### Chemistry
- **Element Constructor:** build any of the 118 elements by setting protons, neutrons and electrons. Change the neutrons to make isotopes.
- **Compound Creator:** combine elements into compounds. The recipe book shows every compound you've unlocked and can fill the grid for you.
- **Lab Table:** react elements and compounds together to make new items. Anything that isn't a real reaction fizzles out into Garbage.
- **Material Reducer:** break blocks and compounds back down into their elements.

The Element Constructor, Compound Creator and Lab Table can all be crafted. The Material Reducer can't, so get it from the Creative inventory or buy one from a Master Chemist.

### Products
Everything you make with chemistry: balloons, glow sticks, sparklers, colored torches, underwater torches, underwater TNT, ice bombs, super fertilizer, hardened glass, bleach and more.

- **Balloons** float, sway on their own, and tie to mobs, boats or fences with a real lead. Tie one to a mob and it lifts it off the ground. Hit the balloon and it drags the mob along. If it pops up high, whatever was tied to it falls back down.
- **Medicines** (Antidote, Elixir, Eye Drops and Tonic) are brewed in a regular brewing stand.

### Classroom tools
- **Chalkboards:** Slates, Posters and Boards to write on, on a wall or standing on legs. The text looks like it does in Education. World Builders can lock a board so only they can edit it, and boards a World Builder places can only be broken by World Builders.
- **Camera and Portfolio:** take pictures in game, or set the camera up on its tripod for a selfie. The pictures go into your portfolio, where you can caption them, export them all as a PDF, or turn them into photo items. A photo is held like a map and fills an item frame the way a map does.
- **NPCs:** place characters with names, dialogue and buttons that run commands. They turn to watch you when you get close, and they press pressure plates, set off tripwires and go through portals like mobs do.
- **Allow, Deny and Border blocks:** control where people can build and where they can go.

### Chemist villager
A villager without a job who finds a Lab Table becomes a **Chemist**. Chemists wear a lab coat and goggles and trade elements, salt, bleach, glow sticks, sparklers, balloons, medicines and more. Master Chemists sell the Material Reducer.

Villages can generate a **Chemist's lab**, with its own design for each village type: plains, desert, savanna, snowy and taiga. Each lab comes with a Lab Table, a loot chest of chemistry supplies and a villager to move in.

### Control tips
Education's on-screen control tips, using your own key bindings:
- **Right side:** what your buttons do right now (Place, Mine, Attack, Trade, Eat, Drop and so on). The list follows what you're looking at and holding, and moves up out of the way of closed captions.
- **Left side:** press **H** to open a panel of the movement and menu keys, including the Code Builder key, and number every hotbar slot with its key. Press **H** again to hide it.

Control tips can be switched off with the **Control Tips** toggle in **Options → Controls → Key Binds**. The H and C keys can be rebound there, under **Miscellaneous**.

### Chemistry Guide
Craft the guide book with a **book** and a **glass bottle**. It's an in-game book with every recipe in the mod, with pictures, and explains how the stations, classroom tools, the Agent and Code Builder work. Bookmarks on the side jump to each chapter.

---

## Turning it on
Everything in the mod is tied to a world setting, like Bedrock's Education Edition toggle. **It's off by default.**

- **New worlds:** switch on **Education Edition** in the **Game** tab of the world creation screen.
- **Existing worlds:** run `/gamerule edu:education_features true`.

While it's off, the Education Edition creative tab is hidden, labs don't generate in villages, and control tips, the Agent and Code Builder don't work.

## World Builder
| Command | What it does |
| --- | --- |
| `/wb` | Turns World Builder on or off for yourself |
| `/wb <players>` | Turns it on or off for those players |
| `/wb <players> true/false` | Sets it for those players |

`/worldbuilder` works the same way. World Builders can build anywhere, edit NPCs and locked chalkboards, and ignore the permission blocks.

Only the world's host can use World Builder commands, or owner-level operators on a dedicated server. Players who join your world can't give it to themselves. The commands also work in command blocks, functions and the server console.

### Game rules
| Rule | Default | What it does |
| --- | --- | --- |
| `edu:education_features` | `false` | Switches all of the mod's content on or off |
| `edu:immutable_world` | `false` | Only World Builders can build, except above Allow blocks |

---

## Installation
1. Install a mod loader: [Fabric Loader](https://fabricmc.net/use/) with [Fabric API](https://www.curseforge.com/minecraft/mc-mods/fabric-api), [NeoForge](https://neoforged.net/) or [Forge](https://files.minecraftforge.net/).
2. Download the file for your Minecraft version and loader from the **Files** tab and put it in your `mods` folder. Install only one Education Edition jar.

[JEI](https://www.curseforge.com/minecraft/mc-mods/jei) is optional. With it installed, JEI shows the element, compound and Lab Table recipes, and the medicines in its brewing tab.

## Requirements
| | Minecraft 26.1.2 | Minecraft 26.3 | Minecraft 1.21.1 | Minecraft 1.20.1 |
| --- | --- | --- | --- | --- |
| Fabric | Loader 0.19.3+ and Fabric API | Loader 0.19.3+ and Fabric API | Loader 0.16.0+ and Fabric API | Loader 0.14.21+ and Fabric API |
| NeoForge | 26.1.2+ | 26.3+ | 21.1+ | — |
| Forge | 64+ | 66+ | 52+ | 47+ |
| Java | 25 | 25 | 21 | 17 |
| JEI | optional | optional | optional (a recent JEI 19) | optional (JEI 15) |

**Minecraft 1.12.2** runs on **Forge 14.23.5.2847 or newer** with **Java 8**; JEI 4.16 is optional. Items that came to Minecraft after 1.12 are swapped for the nearest 1.12 ones in recipes and the village labs, and 1.12 has no snowy villages, so there's no snowy lab.

On 1.21.1 and 1.20.1, blocks and mobs added to Minecraft after that version can't be used from Code Builder, because they don't exist there.

---

## Coming soon
- **Create addon:** an addon that connects Education Edition with Create is in the works.

Keep an eye on this page for updates.

---

## Bugs and suggestions
Found a bug or something that doesn't match Education? Open an [issue on GitHub](https://github.com/UnknownOutlaw/Java-Education-Edition/issues). The mod is still being worked on.

Source code: [GitHub](https://github.com/UnknownOutlaw/Java-Education-Edition) (MIT License)

*This is a fan port and isn't affiliated with Mojang or Microsoft. The original Minecraft textures, sounds and other assets belong to Mojang and aren't covered by the MIT license. Code Builder opens Microsoft's MakeCode for Minecraft website, which isn't part of the mod.*
