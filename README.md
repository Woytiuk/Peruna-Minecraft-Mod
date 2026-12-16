# Peruna

A NeoForge mod for Minecraft **1.21.8** inspired by Slavic, Greek and Egyptian myth. Smelt bronze in a Casting Pot, find Logos at hidden sacred sites, forge celestial bronze, and work your way up to god armour and the Divine Realm.

> Early development. Expect missing features and breaking changes between versions.

## Features

### Available now
- **Bronze:** ingot, nugget and block, with a full tool set (sword, pickaxe, axe, shovel, hoe) and armour set. Mines at iron tier.
- **Celestial Bronze:** ingot, tool set and armour set. Mines at diamond tier.
- **Ambrosia** and **Divine Ambrosia:** foods. Divine Ambrosia grants Saturation, Regeneration, Health Boost and Haste.
- All items are in the **Peruna** creative tab.
- Bronze ingots use the common `c:ingots/bronze` tag, so other mods can use them.

### Planned
| Feature | What it does |
| --- | --- |
| Casting Pot | A bundle-like pot that holds iron and copper. Put it in a furnace to cast bronze. |
| Sacred sites | Small floating spheres with three trees and an altar holding Logos. They spawn rarely and can be anywhere. |
| Celestial Bronze Compass | Points to the nearest sacred site. |
| Mythic Forge | Upgrades bronze to celestial bronze, and celestial armour to god armour. |
| God armour | Perun, Svarog and Poseidon sets with per-piece and full-set abilities. |
| Oracle villager and Altar | A new villager that trades rare materials. |
| Divine Realm | A dimension with Mount Olympus, the Colosseum, the Minotaur Labyrinth and the Forest of Zutibor. |
| Bronze golems, better boats, heroes | Mining golems, autopilot boats and quest givers. |
| Magic and alchemy | Staffs with carved elemental gems. |

## Installation
1. Install [NeoForge](https://neoforged.net/) **21.8.31** or newer for Minecraft 1.21.8.
2. Put the Peruna `.jar` in your `mods` folder.

## Building from source
Requires Java 21.

```bash
git clone https://github.com/Woytiuk/peruna-template-1.21.8.git
cd peruna-template-1.21.8
./gradlew build        # jar is written to build/libs/
./gradlew runClient    # start a dev client with the mod loaded
```

If your IDE is missing libraries, run `./gradlew --refresh-dependencies`.

## Project layout
```
src/main/java/com/peruna/perunamod/
  Peruna.java        mod entry point, registers everything
  block/             blocks (bronze block)
  item/              items, tools, armour, foods, creative tab
  util/              tags
src/main/resources/
  assets/peruna/     models, textures, lang, equipment
  data/peruna/       recipes, loot tables, tags
  data/c/            common tags shared with other mods
```

## Contributing
Issues and pull requests are welcome. Please describe what you changed and test it in a dev client (`./gradlew runClient`) before opening a pull request.

## License
MIT. The NeoForge MDK template files are covered by `TEMPLATE_LICENSE.txt`.

Minecraft is a trademark of Mojang AB. This project is not affiliated with Mojang or Microsoft.
