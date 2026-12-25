# TC-M5-05b — surface structures (totems, shrine mounds, eldritch rings, hilltop stones)

Design record for the structure pass salvaged from the shared-tree WIP
(landed `d4acdb3d`; re-verified against `origin/main` and the reference tree
by TC-M5-05b-rem `t_a7d3e7d3`, which corrected this doc — the branch-era text
described the WIP's own files and constants, not the landed port).
Original sources: `reference/decompiled/thaumcraft/thaumcraft/common/lib/world/`
`WorldGenMound.java`, `WorldGenEldritchRing.java`, `WorldGenHilltopStones.java`,
and `ThaumcraftWorldGenerator.java` (`generateSurface` structure block
:445-487, `generateTotem` :112-183, `generateNether` :577-586).
Landed files: `worldgen/{StructureChunkGen,StructureGen,StructureHooks,TotemGen,
WorldGenMoundGen,WorldGenEldritchRingGen,WorldGenHilltopStonesGen,MoundStructure}.java`,
the `AuraNodeChunkGen` hook wiring, and `scripts/extract_mound_structure.py`.

## Why this rides MagicChunkHooks instead of data-driven worldgen features

The TC-M5-05 ore machinery (data-driven `thaumcraft:tc_ore` feature + biome
modifier) was not reusable here. The original's four structures are one
per-chunk sequence with shared state that placed-feature rarity filters cannot
express without changing the frequencies this card must pin:

1. a chained else-if roll — 1/150 shrine mound, else 1/66 eldritch ring, else
   1/40 hilltop stones. Mutually exclusive and conditional: a mound attempt
   that fails (rock plateau) still consumes the roll and never falls through to
   the ring branch.
2. the totem's `!auraGen` suppression — a chunk that already produced an aura
   node or structure node gets no totem.

Structures also call `NodeGeneration` (they can create aura nodes), which needs
a `ServerLevel` and writes `WorldMagicData` — impossible from a
`worldgen.FeatureInstance` callback. docs/architecture/worldgen.md (TC-M5-01)
already maps the original's per-chunk entry points onto
`MagicChunkHooks`/`WorldMagicData`; this pass is exactly that deferred slot.

Hook order is pinned in code, not by class-load luck: `AuraNodeChunkGen`'s
static initializer registers the node pass and then touches
`StructureChunkGen.ensureHookRegistered()`, whose own static initializer
registers the structure hook second. The totem gate here reads the aura nodes
the earlier pass wrote for the same chunk. (The WIP had the touch inverted; it
also carried an `@EventBusSubscriber` annotation on `StructureChunkGen`, which
fml rejects for a class with no `@SubscribeEvent` method; the tick driver
already lives in `AuraNodeChunkGen`, so there is no behavioural deviation here.)

## Fidelity decisions

* **Gate order is verbatim** from `generateSurface`: overworld only (`field_76574_g
  == 0`; the nether totem call site is dead code — `generateNether` calls
  `generateTotem`, but the method's dimension gate is literally `== 0 || == 1`
  and the nether's dimension type is `-1`, so the call can never pass),
  dimension blacklist (`== -1`), `World_Generation.generate_structures`
  (`Config.genStructure`), the generator-name `startsWith("flat")` guard (not
  reproduced — see BD-175), `newGen` (always true in the modern once-per-chunk
  pipeline — worldgen.md note 7), then the roll chain.
* **Chained else-if roll**: one draw per chunk decides the branch; a failing
  mound does not fall through. `StructureParityTest.rollsMatchOriginalDrawSequence`
  replays the original's raw draw sequence for a seed and asserts the same branch.
* **Per-chunk geometry** (from the original, pinned by `StructureParityTest`):
  `randPosX/Z = chunk*16 + rand(16)`, `randPosY = WORLD_SURFACE − 9`; the roll
  chain 1/150 → else 1/66 → else 1/40; a placed mound creates its node at
  `(+9, +8, +9)` after the original's discarded `nextInt(200) + 400` draw; the
  ring sits at `randPosY + 8` with `w = h = 11 + rand(0..5)*2`, creates its node
  at `+2`, and kicks the maze (`MazeThread` → `StructureHooks.startMaze`) with
  `nextLong()`; the hilltop sits at `randPosY + 9` and creates its node at `+5`;
  the totem rolls `nextInt(nodeRarity * 10) == 0` and is suppressed by
  `auraGen || placed`.
* **Mound** (`WorldGenMoundGen` + `MoundStructure`): five spawn-site validations
  at the corners and centre of the 19×19 footprint at the `j+9` level
  (`groundValidSpawn`), then the 19×16×19 block table — a mechanical
  transcription of the original's sequential `setBlock` calls
  (`scripts/extract_mound_structure.py` parses both `func_147449_b` and
  `func_147465_d` — 2441 calls, last write per cell wins). Every table entry is
  a vanilla block (air, dirt, grass, cobblestone, mossy cobble, stonebrick
  metas 0..3, iron bars, ladders, cobblestone stairs metas 0..7, tallgrass,
  fern); the stairs/ladder metadata mapping (1.7.10 enumFacing → modern
  FACING/HALF) is transcribed at the call sites. The only TC content in the
  original mound is the tile/loot tail — the loot crate/urn pair
  (`ConfigBlocks.blockLootCrate`/`Urn`), the chest or trapped-chest+TNT trap,
  and the two mob spawners — hand-ported in `WorldGenMoundGen`: two containers
  (meta 2 at 10%, meta 1 at 23%, else 0; crate-vs-urn on a 30% coin), a
  trapped chest + TNT under it on 1-in-3 else a chest (modern dungeon loot, a
  second fill on 1-in-5), and a skeleton + a zombie spawner. The original
  fetches the `pyramidJungleChest` and `strongholdLibrary` `ChestGenHooks` but
  never uses them (dead code, not ported); chests fill from the modern dungeon
  loot table (BD-88 posture: no Thaumcraft rows enter world chests).
* **Eldritch ring** (`WorldGenEldritchRingGen`): five spawn-site validations at
  the ±3 box (`ringValidSpawn`) plus the maze-overlap refusal
  (`StructureHooks.mazesInRange` — inert `false` default reproduces the
  original's observable behavior while no Outer Lands dimension is loaded; the
  caller's `w = h = 11 + rand(0..5)*2` feeds only this guard and the maze
  kickoff). The body is a 7×7 sweep with a `q = −4..+4` column pass: each cell
  at or below ground, and each replaceable/non-solid cell above it (the
  original's `!hasBlockCollision` → `StructureGen.notSolid`, see Deviations),
  gets the obsidian tile meta 1 or plain obsidian on a 1-in-4 roll; cells above
  ground are then cleared — the original's place-then-clear quirk, the roll
  still consumes the stream. The centre: tile, eldritch altar (meta 0) at `+1`,
  obelisk meta 1 at `+3` and meta 2 at `+4..+7`, and a 10-sided die that on
  1..4 places four inward-facing banners (blockWoodenDevice meta 8, the
  original's minus-sign facing quirk transcribed as-is; the banner facing
  rides a reflective soft link to TC-M6-04d's `TileBanner`, inert until that
  tile lands). Eldritch stone pillars (meta 3) stand on the odd-offset
  edge-midpoint ring cells.
* **Hilltop stones** (`WorldGenHilltopStonesGen`): five spawn-site validations
  (the original's `LocationIsValidSpawn` including its `y >= 85` floor), the 7×7
  obsidian-tile ring (per-cell coin: tile meta 1 or plain obsidian), stone-tile
  pillars (meta 0) on the edge midpoints rising 1..4 with the `y >= 2` coin stop,
  vines on rolled sides in non-snowy biomes, the ground fill under the ring, and
  the centre: chest double-filled from the modern dungeon loot table over a
  spawner set to the literal `thaumcraft:wisp` (the entity landed with
  TC-M6-06-s, so the literal resolves; `StructureGen.setSpawnerEntity` leaves
  an unknown id inert). The original's `biome.topBlock` is taken as the actual
  ground block at the validated centre cell (modern biomes expose no topBlock)
  and `!biome.getEnableSnow()` maps to `precipitation != SNOW`.
* **Totem** (`TotemGen`): the reference's `generateTotem` carried verbatim —
  ground set {grass, sand, dirt, stone, netherrack} (netherrack kept for
  fidelity although the dead nether call site makes it unreachable), the
  leaf-canopy descent, the snow/tallgrass step-down, the ≥2-air clearance gate,
  the obsidian-tile base (meta 1), the totem column (meta 0) to height 4, and
  the charged totem (meta 8) + eerie aura node at the 25% chance after height 2
  or forced at height 5. The branch-era doc described `TileEntityTotem`
  semantics (3×3 footprint, shaft, per-cell wisp spawn); no Totem tile exists
  in the reference tree and none was ported — that text described the WIP's own
  invention and was removed.
* **Structure nodes**: structure-generated aura nodes are written into
  `WorldMagicData` through `NodeGeneration.createRandomNodeAt` (same storage as
  TC-M5-01/02's node runtime). The suppression the original expressed with its
  `auraGen` flag is `!data.getNodes(pos).isEmpty()` at pass entry plus
  `auraGen || placed` into `TotemGen` — a chunk that got a node from the node
  pass or a structure this pass gets no totem.

## Deviations introduced here

* **BD-175** — the original's generator-name `startsWith("flat")` guard is not
  reproduced; the `generate_structures` config gate is the user-facing
  substitute (recorded in `docs/BEHAVIORAL_DEVIATIONS.md`).
* **Spawner carrier (corrected by TC-M5-05b-rem `t_a7d3e7d3`)** — the salvaged
  pass placed `minecraft:trial_spawner` for the mound's skeleton/zombie
  spawners and the hilltop's wisp spawner. The original places a 1.7.10 mob
  spawner (`TileEntityMobSpawner`); the 1.21.1 twin is `minecraft:spawner`
  (`Blocks.SPAWNER` + `SpawnerBlockEntity`) — the same carrier the Outer Lands
  `Gen*` family uses (`GenCommon.applySpawnerId`) — and the structures now place
  it. The trial spawner is a different block with different mechanics; keeping
  it would have made the hilltop's wisp spawner and the mound's mob spawners
  inert.
* Porting seams documented at the call sites, not deviations: `StructureGen.tcBlockState`
  resolves TC blocks through the registry at generation time and returns null
  when a catalog card has not landed its block yet (skip the placement, keep the
  RNG stream identical — the original's `ConfigBlocks` statics were always
  non-null); `StructureGen.notSolid` is the equivalence mapping of the
  original's `!hasBlockCollision` (air + leaves + the replaceable/foliage the
  call site already tests); the mound's crate-vs-urn coin reads
  `level.getRandom()` where the original read `world.rand`, keeping the chunk
  random stream untouched; chest fills ride the modern dungeon loot table with
  the loot source's own random (the original consumed the chunk stream —
  structure frequencies and placement rules are unaffected).

## Test evidence

`src/test/java/com/jonnyutah12/thaumcraftclassic/worldgen/StructureParityTest.java`
(4 tests: mound-table equality against a replay of the original source, and
branch-selection/draw-sequence parity for the chained roll) and
`MazeGeneratorTest.java` (1 test; added with the Outer Lands maze, TC-M6-04f).
The first test is skipped by `Assumptions.assumeTrue` when
`reference/decompiled/` is not checked out — the fixture is a porting artifact,
not shipped content. The three roll tests always run and pin the mutual
exclusivity, the chained frequencies (300k-trial bands), and the per-seed branch
selection against the original's raw draw sequence.
