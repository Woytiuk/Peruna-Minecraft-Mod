# The Divine Realm's generator

The realm's land and its places are written by these scripts, because they are too big to type as JSON.

- `terrain.py`: the shape of the land and which region is where. Move a place, a river or a road here.
- `sites.py`: the places, block by block. What is in a chest goes in `DATA`, and mobs that live there in `MOBS`.
- `statues.py`: the statues. Describe a body and a pose; it picks the stair, slab or block that fits each spot.
- `land.py`: what joins them: water, bridges, roads, the aqueduct, the Roman wall, fields and trees.
- `python3 walk.py`: checks that a player can walk from the arrival point into every place.
- `python3 emit.py`: writes it all into `src/main/resources`. It stops if a block or property does not exist in 1.21.8.
- `python3 view.py olympus hut_in`: draws pictures into `cache/` without starting the game.

Needs Python 3 with `numpy` and `pillow`, `curl`, and `gcc` for the pictures. Everything here is for building the mod's files; none of it ships in the jar.
