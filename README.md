# Peruna

A NeoForge mod for Minecraft **1.21.8** inspired by Slavic, Greek and Egyptian myth. Smelt bronze in a Casting Pot, find Logos at hidden sacred sites, forge celestial bronze, and work your way up to god armour and the Divine Realm.

> Early development. Expect missing features and breaking changes between versions.

## Features

- **Bronze:** hold iron and copper in a Casting Pot, put it in a furnace, and make tools and armour. Iron tier.
- **Logos and celestial bronze:** find Logos in carved idols and Sacred Sites, then use them with a Forge Template at a smithing table to turn bronze into celestial bronze. Diamond tier.
- **God armour**, each made from a celestial bronze set:

  | God | Made with | Full set |
  | --- | --- | --- |
  | Poseidon | Heart of the Sea | Swims, breathes and fights better in water |
  | Svarog | Nether Star | Strong while burning, and forges gold tools that last |
  | Perun | Shard of Peruna | Lightning on every hit, and flight with an elytra |
  | Ra | Sun Disc | Grows stronger until noon |
  | Khonsu | Moon Disc | Grows stronger until midnight |
  | Loki | Mistletoe | Vanishes when hit, and staffs cast an extra random spell |

- **God weapons:** Perun's Axe, Poseidon's Trident and Svarog's Hammer.
- **Altars:** dedicate one to a god and offer raw meat for a blessing. A villager beside one becomes an **Oracle**.
- **Magic:** carve gems into a bolt, ring or ward, stack them in a staff and cast them together.
- **Helpers:** bronze golems that mine the ores you choose, and a bronze boat with an engine and autopilot.
- **Heroes:** Heracles, Ilya Muromets, Odysseus and Cú Chulainn camp in the Overworld and give quests.
- **The Divine Realm:** the World Tree, Olympus, pyramids, a library, a zen temple, the Minotaur's labyrinth, and a Colosseum where you strike the gong to fight.

Everything is in the **Peruna** creative tab.

## Installation
1. Install [NeoForge](https://neoforged.net/) **21.8.31** or newer for Minecraft 1.21.8.
2. Put the Peruna `.jar` in your `mods` folder.

## Building from source
Requires Java 21.

```bash
git clone https://github.com/Woytiuk/Peruna-Minecraft-Mod.git
cd Peruna-Minecraft-Mod
./gradlew build        # jar is written to build/libs/
./gradlew runClient    # start a dev client with the mod loaded
```

If your IDE is missing libraries, run `./gradlew --refresh-dependencies`.

## Project layout
One package per feature in `src/main/java/com/peruna/perunamod/`, each registered from `Peruna.java`. How entities look is in `client/`.

New content is mostly JSON in `src/main/resources/data/peruna/`, with no code needed:

| Folder | What it adds |
| --- | --- |
| `peruna/quest/` | Quests for the heroes |
| `peruna/element/` | Elements for magic |
| `peruna/arena_wave/` | Waves in the Colosseum |
| `tags/` | Which ores a golem digs through, which items count as each god's armour, and more |

`tools/realm/` holds the scripts that build the Divine Realm.

## Tests
`./gradlew runGameTestServer` starts a server, runs every game test and stops. GitHub does the same on every push.

## Contributing
Issues and pull requests are welcome. Please describe what you changed and test it in a dev client (`./gradlew runClient`) before opening a pull request.

## License
MIT. The NeoForge MDK template files are covered by `TEMPLATE_LICENSE.txt`.

Minecraft is a trademark of Mojang AB. This project is not affiliated with Mojang or Microsoft.
