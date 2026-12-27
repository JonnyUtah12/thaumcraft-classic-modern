# Village wizard tower / banker house — mechanism analysis and placement ruling (TC-M5-05c-fu1)

Status: **analysis only — no generator authored.** The placement question
(§6) is open and gated by the repo rule against invented thresholds.
content-mapping rows `worldgen.wizard_tower_village_house` and
`worldgen.banker_house_village_house` stay `not_started` until the ruling.
Measured against `origin/main` `68955a9d` (NeoForge 21.1.259 / MC 1.21.1,
`gradle.properties`) and `reference/decompiled` (Thaumcraft 4.2.3.5).

## 1. The original mechanism (1.7.10, measured)

Registration is one block in the mod's `init`
(`FMLInitializationEvent`),
`reference/decompiled/thaumcraft/thaumcraft/common/Thaumcraft.java:156-163`:
two manager objects are registered with Forge's `VillagerRegistry` —
`registerVillagerId` (wizard, banker), `registerVillageCreationHandler`
(both), `registerVillageTradeHandler` (both). There is no per-village-type
filter: the creation handlers are global to every village type.

Creation-handler contract (the piece side):

* `VillageWizardManager.getVillagePieceWeight` (`:45-46`) returns
  `new PieceWeight(ComponentWizardTower.class, 15, rand(i, i+1))`.
* `VillageBankerManager.getVillagePieceWeight` (`:38-39`) returns
  `new PieceWeight(ComponentBankerHome.class, 25, rand(i, i+1))`.
  The `int i` (village-type index) only bounds the random modification
  amount; the weights 15/25 are the same for every village type.
* The weights are relative to the 1.7.10 village piece-weight pool. The
  vanilla side of that pool is **not measurable from the reference tree**
  (only `thaumcraft` and `baubles` are decompiled there), so the original
  denominator — what 15 and 25 were divided against — is unrecoverable
  from the sources this repo ports from.

The pieces are procedural (no NBT template):

* `ComponentWizardTower` (`:17-117`): a 5×12×5 stone-brick tower built
  block-by-block in `onComponentGenerated`, glass-pane windows, wood-stair
  roof, one loot chest fed by the `towerChestContents`
  `WeightedRandomChestContent` table (11 entries, 4-9 items per chest,
  via the Forge `ChestGenHooks` channel). It overrides the village-piece
  villager-type hook `func_74888_b` (`:113`) to return
  `ConfigEntities.entWizardId` — the 1.7.10 hook that ties the piece to
  its villager type for village population.
* `ComponentBankerHome` (`:1-117`): same pattern, `func_74888_b` (`:114`)
  returns `entBankerId`; no chest table.

Trade handlers (`IVillageTradeHandler`, invoked when a villager of the
registered id generates its offers): the wizard adds **15**
`MerchantRecipe`s (`VillageWizardManager:19-43`), the banker **12**
(`VillageBankerManager:21-36`). Every literal (stack sizes, `random`
bounds, item metas) is in the reference files — fully portable.

## 2. The target mechanism (1.21.1, measured)

Villages are data-driven jigsaw structures. `village_plains.json`:
`type: jigsaw`, `start_pool: village/plains/town_centers`, `size: 6`,
`max_distance_from_center: 80`, step `surface_structures`; the
`villages` structure_set is `random_spread spacing 34 / separation 8 /
salt 10387312` over the five types at equal weight. House slots are
jigsaw blocks inside street/town-center templates pointing at
`village/<type>/houses`; each connection point draws **one** element
(`JigsawPlacement.java:74` → `StructureTemplatePool.getRandomTemplate`).

Template pools are a **datapack registry**:
`RegistryDataLoader.java:83` lists `Registries.TEMPLATE_POOL` with
`StructureTemplatePool.DIRECT_CODEC`. A pool is
`{fallback, elements:[{element, weight∈[1..150]}]}`; weights expand into
list copies and the draw is uniform over the expanded list
(`StructureTemplatePool.java:47-63,100`).

**The decisive load-semantics measurement.** `RegistryDataLoader`
populates the registry via `loadContentsFromManager` (`:220-241`), which
iterates `FileToIdConverter.listMatchingResources` (`:231`) — that is
`ResourceManager.listResources`, which yields **one resource per
location, top-most pack wins** (`FileToIdConverter.java:30-31`) — and
registers each id exactly once (`:213`). Consequence, and the answer to
the question this card was opened with: a mod built-in datapack **cannot
append** to `minecraft:village/<type>/houses`. A file at that path
*replaces the vanilla pool entry wholesale* (same-id override); the old
"merge unless `replace:true`" behavior does not exist on this code path.
There is also no runtime hook: NeoForge 21.1.259 has no
`ModifyDatapackRegistryObjectsEvent` (0 hits in the sources jar),
`DataPackRegistriesHooks` only exposes custom-registry plumbing, and
`JigsawPlacement` carries no NeoForge patch markers. BD-70 already
records the removal of the village API surface; this is its concrete
consequence for village pieces.

Vanilla houses pools measured from the shipped datapack
(`stripClient` resources, `worldgen/template_pool/village/`):

| pool | elements | weight-sum |
|---|---|---|
| plains/houses | 37 | 87 |
| desert/houses | 29 | 72 |
| savanna/houses | 32 | 81 |
| snowy/houses | 31 | 68 |
| taiga/houses | 28 | 76 |
| 5 × zombie/houses | 27-36 | 65-83 |

Villager population is also template-side: `village/<type>/villagers`
pools hold templates with embedded villager entities (plains: nitwit w1,
baby w1, unemployed w10). The modern equivalent of the original's
`func_74888_b` villager-type hook is an embedded entity with the wanted
profession inside the house template.

Professions/trades platform: `VillagerProfession` is a **built-in code
registry** (`BuiltInRegistries.java:169`), not a datapack registry;
`NITWIT` (job site `PoiType.NONE`) proves a workstation-less profession
is legal, which matches the original (wizard/banker had no workstation
block). NeoForge exposes `VillagerTradesEvent`
(`event/village/VillagerTradesEvent.java`) — the direct successor of
`IVillageTradeHandler` and the landing spot for the 15/12 trade lists.

## 3. Why there is no faithful 1:1 port of the hook

The 1.7.10 village was a procedural piece system with a weighted
creation-handler pool that mods joined by code. The 1.21.1 village is a
fully data-driven jigsaw assembly decided at world-gen time with no code
join point at all (§2). The original's two numbers (15, 25) lived in a
code-side pool whose denominator this repo cannot measure; the target's
equivalent knob is a data-side per-pool element weight against a
denominator of 65-87 per village type. The mechanisms are not
isomorphic, so "port the hook" has no target.

## 4. The frequency problem (why a ruling is required)

Any placement route must pick a frequency number:

* **Pool weight transplant.** Putting literal 15/25 into the houses
  pools makes the wizard tower ≈ 15/(87+15) ≈ 14.7 % of plains house
  slots (banker ≈ 22 %) — a per-slot probability, a different semantic
  from the original's piece-pool weight, against a denominator the
  original never had. The literals are the original's, but their meaning
  is new.
* **Equivalent-probability mapping.** Unsolvable: the original
  denominator is unmeasurable (§1).
* **Chunk-pipeline or structure_set placement.** Spacing/separation or
  per-village chance would be pure invention — the repo rule forbids
  invented thresholds outright (this card's body says the same).

So the numbers are a decision, not a measurement. This card therefore
does not author generators; it files the decision (§6) and the one
prerequisite that is fully specified (§5).

## 5. Prerequisite that ships independently of the ruling: the professions

The wizard/banker **professions** (villager types + trades) are fully
specified by the reference and ride platform-native channels with no
invented numbers:

* profession registration in code (built-in registry; nitwit-style
  `PoiType.NONE` job site — the original had no workstation);
* the 15 wizard / 12 banker trades via `VillagerTradesEvent`, literals
  from `VillageWizardManager:19-43` / `VillageBankerManager:21-36`;
* villager textures + lang names (asset lane supplies the clothing
  texture).

The 1.7.10 config rows `thaumcraft_villager_id` / `thaumcraft_banker_id`
(content-mapping `:954-955`) are numeric-villager-id relics with no
modern equivalent — 1.21.1 professions are named registry entries; the
config lane should retire or repurpose them, not port them.

The professions lane is filed as board card **t_3def0a49**
(TC-M5-05c-fu3, a sibling of this card — it is independent of the ruling
and authorable now).

## 6. Placement options and the ruling requested

| option | mechanism | invented numbers | cost |
|---|---|---|---|
| **A. same-id houses-pool override** | mod datapack replaces each `village/<type>/houses` (+ zombie) pool, re-declaring all vanilla entries + wizard/banker elements; new `thaumcraft:village/...` pools + `.nbt` templates | the element weights (§4) | forks 10 vanilla pool files (27-37 entries each); last-wins vs any other pack touching the same pools; `neoforge:conditions` can gate |
| **B. standalone structure + structure_set** | new ids, pure append, no fork | spacing/separation | not village-relative — vanilla placement cannot express "near a village" |
| **C. chunk-pipeline near-village placement** | rides the `StructureChunkGen` lane (TC-M5-05b precedent) | per-village chance | same ordering hazard the ore/structure lane documents; village may not exist yet when the chunk pass runs |
| **D. defer placement; ship professions now** | §5 | none | the pieces stay unported until a ruling |

Recommendation: **D now** (professions card filed; nothing waits on the
ruling), and if the orchestrator wants the pieces to ride villages,
**A with the literal weights 15/25** and an explicit BD row recording
the semantic shift (per-slot probability vs the original piece-pool
weight) — A is the only option that keeps the pieces *in villages* the
way the original had them, and the literal transplant at least avoids
inventing a fresh number. B and C each require the human to supply the
frequency number; the repo cannot derive one.

Open sub-questions for the ruling: zombie villages (the original
registered globally — do the pieces ride the zombie pools too?);
village-type coverage (original: all types); the wizard tower's
`towerChestContents` chest table → a 1.21.1 loot table (loot lane);
template authoring path — replay the procedural build into `.nbt`
templates, precedent `scripts/extract_mound_structure.py` (TC-M5-05b).

## 7. Testing

Docs-only card: no probes. The analysis facts are pinned by their
citations (reference files, `RegistryDataLoader`/`JigsawPlacement`/
`StructureTemplatePool`/`BuiltInRegistries` line numbers, the measured
vanilla pool table). The follow-up lanes (professions, placement) carry
their own gates.

## 8. Landed (fu1-impl, t_eba4ae68)

ROUTE A shipped. The ten `houses` pool forks are generated by
`scripts/fork_village_house_pools.py` (re-asserts the §2 measured counts
against the shipped datapack on every run) into
`data/minecraft/worldgen/template_pool/village/<type>[/zombie]/houses.json`,
each appending `thaumcraft:village/wizard_tower` w15 and
`thaumcraft:village/banker_home` w25. The templates are generated by
`scripts/extract_village_house_templates.py` (parse + cited hand-ported
tail, mound-script precedent) into
`data/thaumcraft/structure/village/{wizard_tower,banker_home}.nbt`;
`towerChestContents` ships as `data/thaumcraft/loot_table/chests/
wizard_tower.json` (ten entries — §2's "11" miscounted the reference
array; the shipped table is the reference verbatim). Semantic shift and
the canonical-roll choices are ledgered as BD-176; content-mapping rows
`worldgen.wizard_tower_village_house` / `worldgen.banker_house_village_
house` flipped done,tested.

Live-harness API facts (measured on this build, not in §2): structure
`size`/`pos`/`blockPos` tags are LIST-of-Int (and LIST-of-Double for
entity `pos`) — `StructureTemplate.load` reads `getList(key, 3)`, an
IntArrayTag parses to a silent empty template; loot tables resolve via
`MinecraftServer.reloadableRegistries().getLootTable(key)`, not the
level's `registryAccess()`; `SinglePoolElement.getTemplate` is private,
so pool-element identity is pinned by template size + jigsaw signature.
Probes: `VillageWizardBankerPiecesGameTest` (pool completeness + 15/25
occurrence weights, template census, embedded professions, loot
literals).
