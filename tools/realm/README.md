# The Divine Realm's generator

The realm's land and its places are written by these scripts, because they are too big to type as JSON.

- `terrain.py`: the island, the mountain and the far islands.
- `sites.py`: the places, block by block.
- `python3 emit.py`: writes both into `src/main/resources`. It stops if a block or property does not exist in 1.21.8.
- `python3 view.py olympus hut_in`: draws pictures into `cache/` without starting the game.

Needs Python 3 with `numpy` and `pillow`, `curl`, and `gcc` for the pictures. Everything here is for building the mod's files; none of it ships in the jar.
