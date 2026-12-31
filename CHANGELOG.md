# Changelog

All notable changes to Thaumcraft Classic (Unofficial) are documented here.
Format: Keep a Changelog; versioning: Semantic Versioning (see
`docs/release-process.md`). Project versions are independent of the pinned
Minecraft 1.21.1 / NeoForge 21.1.259 targets.

## [0.1.0-alpha.11] - 2026-12-31

### Release summary — 0.1.0-alpha.11

The alpha.10 playtest-repair release. All four defects reported from testing
the video-verification jar are fixed, landed and receipt-verified: the
black-box aura nodes, the unobtainable basic wand (the playtest's recipe
attempt was CORRECT — the port had never shipped the original's two plain
crafting-table rows), the obelisk "missing texture" that measured as a
light-input defect, and the Thaumonomicon's missing basic-wand pages. Each
fix landed with tree-verified receipts, green branch + main CI, and probes
that redden on the pre-fix tree.

### Fixed

- **The eldritch structures self-light again — the obelisk's head cap and the
  capstone shells render textured, not black (`t_0f4912d4`).** The alpha.10
  playtest still saw "the top of the obelisk missing textures": the r9 shells
  render faithfully but their LIT passes (the obelisk's side quads and both
  cap draws, sampled at `y + 5`; the cap/altar shells, riding their own cell)
  rendered untextured-black against the full-bright tunnel planes. Root cause
  measured, not guessed: the original's `BlockEldritch.getLightValue`
  (`BlockEldritch.java:111-120`) self-lights the structures — metas 0..3 glow
  8, 4/5/7 glow 12, 6/8 glow 5, 9 glows 4 — and the Outer Lands ships no
  skylight (`dimension_type/outerlands.json`, `has_skylight = false`), so that
  table is the ONLY light the structures have. The port had pinned the table
  in `EldritchRealmValues.light` but never wired it into the block's
  `Properties.lightLevel` (an earlier note deferred it to "the blockstate
  JSONs", which cannot express light in 1.21.1), so every lit BER pass sampled
  lightmap 0 = black. The wiring is one line
  (`.lightLevel(state -> EldritchRealmValues.light(state.getValue(VARIANT)))`);
  pinned by `EldritchRealmValuesParityTest.perMetaLightMatchesTheOriginal`
  (the eleven metas against the original's literals) and
  `EldritchBlockLightGameTest` (all eleven placed variants carry the original's
  emission on the live blockstate; the faithful column self-lights its own
  cell at 8, the cell the obelisk BER samples at 7, and the capstone cell at
  8 through the live light engine). The r9 renderer code itself measured
  faithful line-for-line (baked `CAP_TRIANGLES` diffed byte-exact against
  `obelisk_cap.obj`'s `Cap` group; tilts, bob, light-sample seam all match the
  decompile) — the defect was the light input, not the draw.

- **Aura nodes are no longer black boxes — and neither are the nitor,
  warding-fence or energized blockairy variants (`t_cf01315d`, main
  `13334f94`).** The alpha.10 playtest saw "the nodes are just a black box".
  The node BER art was innocent: `blockairy_airy.json` is a `cube_all` over
  the fully transparent overlay sprite `thaumcraft:block/blank`, and with NO
  `render_type` it landed in 1.21.1's SOLID layer, whose
  `rendertype_solid.fsh` (extracted from the client jar) has no alpha discard
  — every transparent pixel wrote its RGB (0,0,0), painting a black cube over
  every blockairy cell, vis node included. The original 1.7.10 discarded those
  pixels with the global `glAlphaFunc(GL_GREATER, 0.1F)` terrain test
  (`TileNodeRenderer` restores it at L154/L168). Fix: `"render_type":
  "cutout"` — the same 0.1 bound. Pinned by `NodeBlockModelRenderLayerTest`
  (blockstate routing, cutout layer over blank, blank sprite fully transparent
  as decoded from the alpha.10 jar; RED on the pre-fix tree naming the
  symptom, GREEN after). The sheet, mcmeta and UV math were measured identical
  to the original and were never the defect.
- **The basic wand is craftable again — the original's two plain
  crafting-table rows had never been ported (`t_6d7f6f5e`, main `c7898d89`).**
  The alpha.10 playtest reported "can't craft a wand with caps and a stick":
  the attempt was CORRECT — the original registers `WandBasic` (two iron caps
  + stickWood on the diagonal → basic wand) and `WandCapIron` (five nuggetIron
  → iron cap) via `oreDictRecipe` straight to the CraftingManager
  (`ConfigRecipes.java:3857-3858`), never research-gated, and the workbench
  `ArcaneWandRecipe` explicitly REFUSES iron+wood — so the crafting table was
  the ONLY path to the basic wand, and the port shipped neither row. Fix:
  `recipe.wandcapiron.crafting_shaped.json` + `recipe.wandbasic.crafting_shaped.json`
  with meta-precise `wand_component` cap ingredients, stickwood/nuggetIron
  oredict tags and meta-0 outputs per the original. Proven by 2 new
  `WandGameTest` probes (live rows, grid + mirror match, gold-cap refusal,
  2500 centi-vis) + `BasicWandRecipeDataTest`. The arcane workbench matrix
  (107 wand + 108 sceptre rows) was already complete and faithful.
- **The Thaumonomicon draws the basic-wand crafting pages (`t_7a6bfb74`,
  main `71303830`).** The discoverability half of the same playtest report:
  with the rows restored, the book still didn't show them — the
  `ResearchRecipeLinks` join was single-valued per research entry, so the
  BASICTHAUMATURGY pair (WandCapIron page 3 / WandBasic page 4) never drew
  its shipped grids. Fix: multi-valued join + the screen/model seams;
  `ThaumonomiconRecipePageGameTest` +185 lines and the unit suite pin both
  pages' grids, KnowFrag link unregressed.

### Known issues (tracked)

- Nothing newly tracked from this repair release: the four alpha.10
  playtest defects are all resolved above. The standing crystal-audit
  finding (the port registers no `TileEldritchCrystal`, so the original's
  crystal renderer has no host to attach to) remains recorded in
  `docs/original-asset-inventory.md`; per the audit's scope, no card filed.

## [0.1.0-alpha.10] - 2026-12-30

- **The eldritch totems are no longer invisible: the altar, obelisk, capstone and crab-spawner shells land** (`t_4b74e109`, branch `wt/t_4b74e109`, base main `e8726805`): the playtest report was that placed eldritch blocks showed as empty cubes on the totems. Variants 0-3 of `blockeldritch` ship the air blockstate on purpose — the original's `BlockEldritchRenderer.renderWorldBlock` returns true WITHOUT drawing for metas 0-3 (TC-M7-01-r4 measured it) — and their whole look came from tile renderers the port had never ported. This lands them: `EldritchCapBlockEntityRenderer` registered on BOTH the altar and the capstone with the original's per-tile sheet (`obelisk_cap_altar.png` / `obelisk_cap.png`), the `obelisk_cap.obj` `Cap` part tilted 90 about X, the outer-dimension `_2` swap and the altar's eye items above `getEyes() > 0`; `EldritchObeliskBlockEntityRenderer` with the bob `sin((ticks + partialTick) / 10) * 0.1 + 0.1` at `y + 1 + bob`, the four tunnel + side planes, the cap OBJ at the column's foot and head, the original's 512 in-range gate and the `y + 5` light sample; and `EldritchCrabSpawnerBlockEntityRenderer`, the `crabvent.obj` vent rotated by the tile's facing on top of the faithful crust cube. All four register on the MOD bus + Dist.CLIENT in `EldritchBlockEntityRenderers` beside the r7b lock/nothing/portal trio. Headless gates cannot see a client render pass, so the pin is a plan-and-registration pair: `EldritchShellRenderersTest` (the registrar seam reads the real subscriber source; the four tiles and their textures are asserted from the original's `ClientProxy.java:480-483` literals) and `EldritchShellWorldArtTest` (bob formula, column constants, cap rotations, the eye transform and its strictly-positive threshold, the crab facing table, the baked OBJ triangle extents and the texture bindings). The crystal audit found nothing to port: the port registers no `TileEldritchCrystal`, so variant 7 hosts no tile and the original's `TileEldritchCrystalRenderer` has no host — recorded in `docs/original-asset-inventory.md`. Variant 2 (the obelisk top) stays air: the original gives that meta no tile and draws nothing.

### Release summary — 0.1.0-alpha.10

The video-verification release. Every fidelity gap the "Thaumcraft 4 Getting Started
Part 1" verification pass surfaced is now ported, pinned and landed — five
tree-verified merges since alpha.9 (`e8726805`), each with green branch CI before
landing. The core loop the Part-1 video describes — see a node, tap it with the
wand, gain Vis — runs in the port for the first time; the research table's passive
bonus-aspect generation matches the decompiled original branch-for-branch; the
eldritch totem art reported invisible in playtest renders again; and the obelisk
buffs the right mobs with the right potions.

### Added

- **Aura nodes are visible (reveal-gated) and wand-tappable (TC-M5-02-fu,
  `t_cce8a182`, main `d68e96d9`).** `TileNode` ships the node-presence behaviour,
  `NodeWorldArt` + the registration seam draw the reveal-gated shell, and
  `NodeBlockBridge`/`NodeTickDriver` wire `NodeWandTap` into `WandVis` — the
  Part-1 video's tap-a-node-gain-vis loop. Its first-ever gametest execution
  caught four real defects (a content-mapping CSV field-split, missing BD-180..182
  status tokens, a tile that was never created, one contract probe's scope); all
  were fixed in-lane before landing. Gates: 1851 unit tests, 740/740 gametests on
  both the plain and noCurios arms.
- **The research table's passive bonus-aspect generation (TC-M3-fu, `t_e483f1b3`,
  main `2271411f`).** `recalculateBonus()` transcribed branch-for-branch from the
  decompiled original (:188-303): dark-sky ENTROPY at 1/20, altitude AIR at 1/20,
  the ±8 crystal/ore scan (fire crystal → FIRE at 1/10 and the other crystal/ore
  metas at their verbatim odds, material guards transcribed exactly), and the
  bookshelf branch the video describes — bookshelf 1/300 + jar-md-1 1/200 → one
  uniformly random registry aspect (:294-300), settling the video-claim question
  as REAL, not an artifact. All 21 branches are pinned by
  `ResearchTableBonusTranscriptionTest` (3/3 incl. the reference arm);
  `ResearchTableBonusGameTest` proves a fire-crystal cluster feeds FIRE within a
  bounded 300-roll budget (P(never)≈2e-14) plus the 602-tick cadence. This
  supersedes the old BD-63 note-card deferral of `recalculateBonus`.
- **Paving Stone of Travel fidelity probes (TC-M4-fu, `t_cce98bb5`, main
  `4a17d664`).** The meta-2 contact effect was measured already ported and
  faithful — the gap was zero probe coverage. `PavingStoneOfTravelGameTest` pins
  the exact pair (Speed II + Jump I, 40t; SRG decode `field_76424_c`=moveSpeed,
  `field_76430_j`=jump — the video's "nausea" hint was a misattribution, the
  confusion field is never referenced), the 15-variant absence, a real
  Entity#move→stepOn walk, per-meta explosion resistance (999/20/base) and
  spawn suppression (metas 2/3/13). A mutation sweep reddens all 5 probes.

### Fixed

- **The eldritch obelisk buffs the right mobs (`t_8b84dcbf`, main `2a78ab75`).**
  The obelisk lane's javadoc mis-decoded two SRG fields, so the port applied
  slowness+weakness — a debuff — to nearby entities, where the original
  `TileEldritchObelisk.func_145845_h` applies damageBoost (Strength) +
  regeneration, 40t amp 0 ambient, to every `IEldritchMob` within 6.0 that does
  not already carry regeneration (MCP CSV decode: `field_76420_g`=damageBoost,
  `field_76428_l`=regeneration). Flipped verbatim; the gate becomes
  `!hasEffect(REGENERATION)` per the original; `EldritchObeliskGameTest` pins the
  buff pair, the skip-when-regened rule and non-eldritch exclusion. Found during
  the paving-stone SRG decode, self-filed by that worker, fixed in one lane.

### Known issues (tracked)

- alpha.9's tracked issue — eldritch variants 0-3 (altar/obelisk/cap) rendering
  invisible — is FIXED by this release (the lead entry above): the tile-driven
  shell renderers are ported and registration-pinned.
- The crystal audit recorded no port host for `TileEldritchCrystal` (variant 7
  hosts no tile, so the original's `TileEldritchCrystalRenderer` has nothing to
  attach to in the port) — finding recorded in `docs/original-asset-inventory.md`;
  per the audit's scope, no card was filed.

## [0.1.0-alpha.9] - 2026-12-28

### Release summary — 0.1.0-alpha.9

Hotfix release on top of alpha.8: fixes the client crash when placing the
cultist portal spawn egg (crash-2026-12-28_10.14.31), reported from
playtesting. The invisible altar/obelisk/cap eldritch variants reported in the
same playtest bundle are a missing-art gap, not a crash: the tile-driven shell
renderers were never ported, and a dedicated card (TC-M7-01-r9, t_4b74e109)
now owns that port.

### Fixed

- **Cultist portal / eldritch portal render crash.** `RenderType.beaconBeam`
  on MC 1.21.1 / NeoForge 21.1.259 is created with `DefaultVertexFormat.BLOCK`
  (Position, Color, UV0, UV2, Normal + padding — bytecode-verified), and
  `BufferBuilder` rejects a vertex missing the Normal
  (`IllegalStateException: Missing elements in vertex: Normal`). Vanilla's own
  beacon-beam writer (`BeaconRenderer.addVertex`) sets position, color, uv,
  light and `setNormal(pose, 0, 1, 0)`; the port's two beacon-beam renderers
  (`RenderCultistPortal` entity — the reported crash — and
  `EldritchPortalBlockEntityRenderer`, the same latent crash) omitted it.
  New shared `BeaconQuadVertex.write` carries the vanilla chain verbatim (the
  beacon-beam shader is unlit and never reads the normal). Headless game tests
  cannot see client render passes — which is why both reached the playtest
  jars. Regression pin: `BeaconQuadVertexTest` drives the chain against a real
  BLOCK-format `BufferBuilder`; mutation proof: dropping the `setNormal` line
  reddened the test with the crash report's own exception.

### Known issues (tracked)

- Eldritch variants 0-3 (altar/obelisk/cap) render invisible: faithful to the
  original's ISMR (which draws nothing for those metas — the blockstate air is
  r4's recorded decision), but the original's tile-driven shell art
  (`TileEldritchCapRenderer` ×2 textures, `TileEldritchObeliskRenderer`,
  `TileEldritchCrabSpawnerRenderer`) was never ported. Card TC-M7-01-r9
  (t_4b74e109) owns the port.
## [0.1.0-alpha.8] - 2026-12-28

### Release summary — 0.1.0-alpha.8

Hotfix release on top of alpha.7: fixes the client crash when placing a
bucket of liquid death (or pure fluid), reported from playtesting
(`crash-2026-12-28_09.15.07-client.txt`). The two earlier Dec-27 crash
reports in the same bundle (`entityrenderer is null`) were an alpha.6-era
gap — that session ran alpha.6 (released 2026-12-07), whose entity-renderer
roster predated the renderer lanes; main now covers all 35 registered
entity types, and the alpha.7 session showed no recurrence.

### Fixed

- **Fluid rendering crash (liquid death / pure fluid).** On NeoForge
  21.1.259 the default `IClientFluidTypeExtensions` answers
  `getStillTexture()`/`getFlowingTexture()` with a NULL identifier, and
  `FluidSpriteCache.getFluidSprites` feeds those straight into the block
  atlas lookup — any fluid block whose type never registered client
  extensions crashed the client while building chunk meshes (Sodium's
  fluid renderer is the usual reach path; headless tests cannot see it).
  Vanilla fluid types override `FluidType.initializeClient`; the port's
  `fluidpure`/`fluiddeath` types were bare `FluidType` instances and
  silently inherited the null-returning default. New `ThaumcraftFluidType`
  registers the vanilla-pattern extension, resolving both sprites to the
  original's single animated texture per fluid (`thaumcraft:block/fluiddeath`,
  `thaumcraft:block/fluidpure` — D-004 overlay-only; code-only jars resolve
  to the missing-texture placeholder per established policy, still and
  flowing are the same sprite exactly as 4.2.3.5 rendered one texture).
  Regression pins: `FluidTypeClientExtensionsTest` (unit — captured
  extension non-null, exact ids) and
  `RegistrationGameTest.fluidTypesRegisterClientTextureExtensions` (live
  registry — both types are `ThaumcraftFluidType` and pass the same
  contract `ClientExtensionsManager.earlyInit` runs).

### Verification at this tag

- Branch CI (run 52122806404) at `cc777111`: build, runServer,
  game-test-no-curios — all success; landed --no-ff as `ab729f07`
  (tree(merge)==tree(branch), empty diff, ancestry verified).
- Unit suite: 1817 tests, 0 failures (1814 prior + 3 new in
  FluidTypeClientExtensionsTest).
- Game-test battery (runGameTestServer) green at the branch tip, including
  the new RegistrationGameTest.fluidTypesRegisterClientTextureExtensions.
## [0.1.0-alpha.7] - 2026-12-27

### Release summary — 0.1.0-alpha.7

The backlog-drain release. Since alpha.6 (2026-12-06, tree `1f60851`) the
campaign landed the entire remaining parity backlog — focal manipulators,
the model/texture residual lanes, the worldgen families, the villager
professions, and the measured defect fixes — under the 2-worker custody
discipline (383 board cards done; every landing tree-equality + ancestry +
CI verified before the receipt was believed).

- **The focal manipulator stack is complete**: the tile + 37-slot container
  contract, the full 494-line GUI port (sparkle streams, upgrade minigame,
  confirm-bar gating), the device FX halves, and the renderer model pass
  (ModelArcaneWorkbench table + spinning slot-0 focus).
- **The model/texture campaign closed**: 580 authored model docs; the r1–r8
  slice lanes shipped the tube/taint/custom-plant/eldritch/fluid blockstate
  families, the BD-58 dynamic/lit states, armor-layer wiring, the cosmetic
  variety backlog (the 46 warded-glass glyphs closed BD-17), reservoir
  shell/fill/stress tile art, the eldritch-trio and tube-family BERs,
  taint-fibre overlays, worktable quill + crucible full-bright, banner
  emblem + tab listing, void-jar FX, and the build-time atlas copy so the
  cloth sheet and mirror portal draw the original texels.
- **The worldgen lane closed**: structure-generator scope, essentia
  reservoir + golem `findJarWithRoom` transport arms, the magical-forest/
  taint biome decoration lane (big-magic tree, mana pods), the magical-wood
  generators, and the village wizard-tower + banker-house via the ROUTE A
  same-id houses-pool override (original literal weights 15/25, all ten
  pools incl. zombie variants, procedural-replay templates, the
  towerChestContents loot table, BD row for the semantic shift).
- **Villager professions shipped**: `thaumcraft:wizard` + `thaumcraft:banker`
  registered as built-in professions (the workstation-less NITWIT shape),
  the original's 15 wizard + 12 banker trade lists transcribed row-for-row
  onto `VillagerTradesEvent`, skins at the profession-layer paths + lang.
- **Measured defect fixes**: creative-tab `item_meta` placement fallback
  (mega-family stacks place their own variant; coloured banners no longer
  place as meta-0 Arcane Bellows), the banner colour read moved before
  placement (single-count stacks keep their colour), the Scribe3 inkwell
  row proven to be the original's wildcard durability repair (the 16-colour
  inkwell family disproven, BD-66 closed), the `taintDecorationFibresAndPaint`
  flake root-caused (pad-relative vs chunk-corner coordinate space), and the
  stone alchemical furnace producer tile + lit-state wiring (the BD-58/BD-62
  lit pair is now consumed).
- Gates on the release tree: `build --rerun-tasks` **1814 units / 0
  failures**, `runGameTestServer` **721 required tests** on both arms (with
  Curios and `-Ptc.noCurios`), docs checks green (0 stale cites, bd_ledger
  0 FAIL), main CI all-3-jobs green on the tagged commit.

- **The stone alchemical furnace producer tile + lit-state wiring lands** (`t_b60333c9`, branch `wt/t_b60333c9`, base main `d84e5d4e`): the r6-fu deferral's re-filed card ships the `TileAlchemyFurnace` on blockstonedevice v0 — the smelt cycle with fuel slot 1 and bellows-accelerated `smeltTime = vs*10*(1-0.125*bellows)`, the TWO independent lit gates from `BlockStoneDevice.java:152-176` (top face answers `al_furnace_top_filled` on `vis > 0`, horizontal faces answer `al_furnace_front_on` on `isBurning()`), light 12 while burning, and the burn smoke+flame display tick (`:195-226`). `AlchemyFurnaceGameTest` (293 lines) + the BlockStateCoverage/CatalogDevices updates pin the wiring and the BURNING/FILLED blockstate props; the lit model variants ride `al_furnace_front_on`/`al_furnace_top_filled`. Gates on the landing tree: 1814 units / 0 failures / 0 errors / 2 skipped, `runGameTestServer` All 721 required tests passed ×2 (the same 721 on `-Ptc.noCurios`); BD-58/BD-62 clauses flipped, the two asset-mapping notes resolved, FEATURE_MATRIX/feature-tracking rows flipped. Closes the r6-fu deferral.

- **The stone alchemical furnace deferral is measured and re-filed** (`t_c1f27ce2`, branch `wt/t_c1f27ce2`, base main `9c87b348`): the r6 follow-up for the lit stone-furnace pair (`al_furnace_front_on`/`al_furnace_top_filled`) took the documented-deferred exit after measurement: the board's open set held no card owning the `TileAlchemyFurnace` producer tile, `CatalogDevices` registers no `DeviceTileFactory` supplier for `BLOCK_STONE_DEVICE` (any variant), `BlockStateCoverageGameTest` still expects no tile at v0, and `content-mapping.csv` records `thaumcraft:tilealchemyfurnace` as `not_started,not_tested` — there is no burn state to publish, so the lit pair stays published-but-unconsumed. The producer tile + lit wiring are re-filed as card `t_b60333c9`, whose body carries the re-verified original lines: `BlockStoneDevice.java:74-78` (the `iconFurnace` array), `:152-176` — **two independent gates**: the top face answers `al_furnace_top_filled` on `TileAlchemyFurnace.vis > 0` and the horizontal faces answer `al_furnace_front_on` on `isBurning()`, so the port must publish two booleans, not one ACTIVE bit — `:195-212` (burn smoke+flame), `:214-226` (light 12 while burning), and `TileAlchemyFurnace.java` (smelt cycle, fuel slot 1, bellows-accelerated `smeltTime = vs*10*(1-0.125*bellows)`). The BD-58/BD-62 clauses, the two `asset-mapping.csv` notes, the FEATURE_MATRIX/feature-tracking cells and the regenerated `feature-matrix.csv` now name the new card. Docs-only flip: no product change, no new BD id, no lang keys, no content-mapping flip. Gates on this tree: `build --rerun-tasks` exit 0 — **1810 unit tests / 0 failures / 0 errors / 2 skipped** over 197 XMLs (main parity; the card adds no unit) with both asset-path contracts green — and `runGameTestServer` **All 714 required tests passed** with the same 714 on `-Ptc.noCurios` (built-in-fallback marker 0/1 per leg). Docs: `check_docs_cites` 159 cites / 0 stale / 0 legacy, `bd_ledger check` 179 rows / 179 ids / 0 FAIL, probe census unchanged (714 = main's).

- **The atlas build-time copy lands: the cloth sheet and the mirror portal draw the original texels in the overlay build** (`t_d340ad1d`, branch `wt/t_atlas-slice4`, base main `fe7af485`): BD-58 slice-4's open pixel gap closes. The cloth sheet (`models/table`) and the portal pair (`misc/tunnel`, `misc/particlefield`) are block-atlas sprites in the port, but 1.21.1 bakes sprites only from the atlas source folders, so the overlay build drew missingno there (the mirror BER skipped the portal behind its `isMissing` guard). The new build step `copyOriginalAtlasSprites` (build.gradle) publishes the three originals byte-for-byte under `textures/block/` (+ the paired `.mcmeta`) — the whole-file copy precedent of the beam/model-frame slicers, deterministic, fixture-input, and the failure message states the UV contract (the CI fixture now carries the cloth sheet at its real 64x32 size, the same trap the 1x1 particle sheet once sprang on the slicer). `docs/asset-mapping.csv` gains three copy rows (the code-only gate accepts the absent refs, the overlay gate demands the published targets; `OriginalTextureOverlayTest` validates copy rows against a dedicated map so the file census keeps counting files, not rows). Measured correction: the landed `blocktable_cloth.json` UVs were raw pixel numbers in the baker's 16-unit grid and sampled empty sheet regions (the cloth top read a fully transparent 16x16); re-derived from the ModelTable boxes' canonical 1.7.10 ModelRenderer rectangles divided into baker space (x/4, y/2 of the 64x32 sheet, FaceBakery maps model UV [0,16] onto the whole sprite cell), validated against the sheet's own art, with the wrapped reads documented in the model's `__comment`. `MirrorWorldArt`/`TableWorldArt` now address the published `block/` ids; the code-only jar ships no bytes and keeps the documented flat stand-ins (D-004) and the BER's `isMissing` skip is unchanged. Evidence: `AtlasSpriteCopyTest` 3 units (the committed model names the copied sprite and every face UV stays inside [0,16]; the published copies are byte-identical to their sources; the sheet meets the 64x32 contract — the last two assumption-skip without the overlay tree) + `WorldArtFollowsTileDataGameTest` 6 -> 7 (`atlasSpritesShipRealBytesWhenTheOverlayIsInstalled`: overlay mode demands the three sprites as real PNG bytes, code-only mode demands none present). Gates on this tree: `build --rerun-tasks` exit 0 — **1810 unit tests / 0 failures / 0 errors / 2 skipped** over 197 XMLs (main's 1807 + the 3 new units) — and `runGameTestServer` **All 714 required tests passed** with the same 714 on `-Ptc.noCurios`. No new BD id, no lang keys, no content-mapping flip; the BD-58 narrowed clause + the FEATURE_MATRIX/compatibility-matrix missingno clauses flipped in this commit.

- **Creative-tab mega-family stacks place their own variant; the item_meta placement fallback lands** (`t_c177123a`, branch `wt/t_c177123a`, base main `bc5b6135`): the creative tab's per-meta enumeration (`ModCreativeTabs` `tabMetas` loop; `BlockWoodenDeviceItem.extraTabStacks` for the 16 banner colours) ships stacks carrying only `thaumcraft:item_meta`, but placement resolved the variant solely from the vanilla `minecraft:block_state` component (`VariantStateItems.applyVariant`; the mega-family blocks carry no `getStateForPlacement`) — so every tab entry of a multi-variant family placed variant 0, and the 16 coloured banner entries placed as the meta-0 Arcane Bellows, silently dropping the colour. The original's tab stacks carried damage=meta and placed their own meta; the fix is the faithful twin: `applyVariant` keeps `block_state` as the winning carrier (drops, pick-block, recipe results unchanged) and falls back to `variantOf` — the same `item_meta` read the per-variant display names already use — through `BlockItemStateProperties.apply`, which skips an unknown or out-of-range `variant`, so a family without the property still places the plain state. One lever, all twelve mega families; the two blocks whose `getStateForPlacement` derives the variant from context (`BlockTable` facing, `BlockMirror` face) ship no ITEM_META-only stacks. `CreativeTabGameTest` 3 -> 4 (`creativeTabStacksPlaceTheirOwnVariant`, `empty_24`): the tab's own built contents are placed via `useOn` — the meta-5 Arcane Bore stack places variant 5, a second family (blockStoneDevice meta 1) proves the lever is shared, the coloured banner tab stack places meta 8 AND lands its `thaumcraft:banner_color` on the tile, and a bare no-component stack still places variant 0 (the original's damage-0 default). RED first: "the meta-5 Arcane Bore tab stack must place its own variant (the original's damage=meta placement), got variant 0"; mutation tooth: restoring the pre-fix `VariantStateItems` from the base reddens the leg naming that probe, restore hash-verified. Gates on this tree: `build --rerun-tasks` exit 0 — **1807 unit tests / 0 failures / 0 errors / 2 skipped** over 196 XMLs (main parity; the card adds no unit) — and `runGameTestServer` **All 713 required tests passed** ×2 with the same 713 on `-Ptc.noCurios` (built-in-fallback marker per leg). No new BD id, no lang keys, no content-mapping flip.

- **The banner tile's colour read at placement is pinned, and its single-count loss is fixed** (`t_0aaaeb64`, branch `wt/t_banner-colour`, base main `5b74dae1`): the furniture row's NI clause "the banner tile's colour read at placement TC-M6-04d NI" went stale when TC-M7-01-r7e (`60dfcfb5`) landed the read — but the probe this card adds caught that the landed read lost the colour on a single-count stack: `BlockWoodenDeviceItem.useOn` read `thaumcraft:banner_color` AFTER `super.useOn` had placed and consumed the stack, and `ItemStack#get` answers null for a consumed count-0 stack (`getComponents` is EMPTY when `isEmpty`, `ItemStack.java:228-229`), so a count-1 banner — the workbench recolor rows' exact output shape — placed colourless. The read now runs before placement. `CatalogFurnitureGameTest` 6 -> 7 (`bannerPlacementCopiesTheStackColourOntoTheTile`, `empty_24`: the 1×1×1 `empty` template leaves scripted cells in the packed grid's neighbour slots, and the wall placement needs its target cell genuinely empty): a colour-5 stack clicked against a wall's NORTH face lands colour 5 with `wall=true` facing 8 (the original's side map, `BlockWoodenDeviceItem.java:103-113`); the placement-time state travels in the tile's update tag and update packet and reads back through `loadWithComponents` — the packet's client landing path, the original's `writeCustomNBT`/`readCustomNBT` twin; a pole placement at yaw 90 carries its own colour 3 with facing 12 (the original's `floor((yaw+180)*16/360+0.5)&15`, `:97-101`); and a bare meta-8 stack keeps the original's `-1` default (the colour is set only when the stack carries `"color"`, `:118-126`). The read is the tooth: mutating `tile.setColor(colour.byteValue())` to a constant `-1` reddens the wall arm naming the colour assert — and the probe's first RED was the consumed-stack defect itself. Gates on this tree: `build --rerun-tasks` exit 0 — **1807 unit tests / 0 failures / 0 errors / 2 skipped** over 196 XMLs (main parity; the card adds no unit) — and `runGameTestServer` **All 712 required tests passed** ×2 with the same 712 on `-Ptc.noCurios` (fallback marker 0/0/1 per leg, 0 allowlist uses). Docs: the compatibility-matrix and FEATURE_MATRIX NI clauses flipped, feature-matrix.csv regenerated. No new BD id, no lang keys.

- **The Scribing Tools can be restored: the Scribe3 row lands and the inkwell colour-family deferral is disproven** (`t_8ebbf21d`, branch `wt/t_scribe3`, base main `2aec5f9c`): the scribing clause deferred "the Scribe3 recolor with the inkwell colour family" on the belief the row recolors a 16-colour meta family. Measured against the reference the row never was a colour change: the original's third tier (`ConfigRecipes.java:3977-3981`) is `shapelessOreDictRecipe(new ItemStack(ConfigItems.itemInkwell), {new ItemStack(ConfigItems.itemInkwell, 1, 32767), "dyeBlack"})` - the input carries the wildcard damage 32767 (ANY inkwell damage) and the output is a fresh stack, so the row is the original's DURABILITY repair (the ink spends as durability, `ResearchManager.java:204-217`; the port's twin is `ResearchManager.useScribeInk`). And the colour family does not exist: `ItemInkwell.java:28` is `setHasSubtypes(false)`, `:31-39` registers and returns ONE icon (`thaumcraft:inkwell`) for every meta, the reference assets carry exactly one inkwell sprite, and no colour handler in the decompiled tree names the inkwell - so per D-004 (authored data, no invented content) no family was invented; the disproof is pinned in code. The row ships as `recipe.scribe3.crafting_shapeless.json`: the wildcard transcribes as the BARE `thaumcraft:iteminkwell` ingredient (a vanilla 1.21.1 ingredient matches by item and ignores data components, so any damage crafts - fresh or used, faithful to the wildcard), the dye reads the same `thaumcraft:oredict.dyeblack` tag (black_dye + ink_sac), the component-free result is the fresh full-durability output, and the row is `neoforge:item_exists`-gated and never research-gated (the original registers all three rows unconditionally at mod load, `ConfigRecipes.java:4091-4095`; the ConfigResearch key only names the Thaumonomicon page, and the shipped graph already carries the `normal_crafting Scribe3` page). Evidence: `InkwellRecipeDataTest` 6 -> 7 (the deferral pin replaced by `theScribe3RowIsTheOriginalsWildcardRepair` - original wildcard re-read from the decompile, shipped row's bare ingredient + component-free fresh output, exactly one shipped row may name the inkwell as an ingredient - plus `theOriginalInkwellShipsNoColourFamily`, the executable disproof re-reading `ItemInkwell.java`; the shape/fidelity tests now cover Scribe3 field-for-field) and `InkwellRecipeGameTest` 4 -> 5 (`theUsedInkwellRowCraftsAFreshInkwell`: damaged + fresh grids, black dye AND ink sac, fresh full-durability output, 0 leftovers; the precision probe grew the inkwell+blue-dye and inkwell-alone refusals; the decode gate asserts the row live). Gates on this tree: `build --rerun-tasks` exit 0 - **1807 unit tests / 0 failures / 0 errors / 2 skipped** over 196 XMLs (main's 1806 + the 1 new unit) - and `runGameTestServer` **All 711 required tests passed** x2 with the same 711 on `-Ptc.noCurios` (fallback marker 0/0/1 per leg, 0 allowlist uses). Docs: BD-66 flipped to RESOLVED (the original-cell claim corrected, rejected-option (b) superseded by measurement), the deferral clause above amended, FEATURE_MATRIX / feature-tracking / compatibility-matrix clauses flipped, the content-mapping ItemInkwell note records the row, feature-matrix.csv regenerated (1 row). No new BD id, no lang keys, no new sprites or models.

- **Focal manipulator device renderer model pass** (t_5de4f4f3, branch `wt/t_5de4f4f3`, rebased onto main `e04bbf30` — the FX tip `b07e1623` landed as `af1c6ad5`): the original `TileFocalManipulatorRenderer`'s model pass (TileFocalManipulatorRenderer.java:24-50) — the draw the FX card scoped out and BD-156's row named — lands on the device's `FocalManipulatorBlockEntityRenderer`. The `ModelArcaneWorkbench` table rides the port's baked y-up element boxes (`models/item/tilearcaneworkbench.json` — t_3b8cd6dd's ModelArcaneWorkbench unwrap over the 128x64 sheet, the TER's translate-y+1.0 + 180-about-X placement already folded in; the turn is orientation-neutral on the arrangement — the legs sit at all four corners, both slabs full-footprint) over the original's own `textures/models/wandtable.png` binding (:26 — NOT the workbench's worktable; the two sheets differ in the table-top pixels, measured 1090/8192), via the direct-path entity render type (`RenderType.entityCutout`; the jar label + crystal shard mechanism — no stock atlas scans `textures/models/`; asset-mapping row 1075, ARR-overlay D-004). The slot-0 focus (gated `instanceof ItemFocus`, the original's :32 `ItemFocusBasic` check) rides `ItemRenderer.renderStatic` in the FIXED context (RenderGolemBase's world-space item precedent) at the table-top anchor with the original's `ticks % 360` Y-spin (:34) and `sin(ticks/14)*0.2+0.2` bob (:36) — the EntityItem `hoverStart` (field_70290_d, MCP "the EntityItem's random initial float height") read as a height above the table top (its 1.7.10 float-phase carrier has no BER counterpart), the spin clock riding the level's game time + partial tick (the original read the render-view entity's age; the phase origin is unobservable; the CrystalTer clock precedent). All the math + geometry is world-free in the new `render/art/FocalManipulatorWorldArt` (the JarWorldArt/CrystalWorldArt plan contract). Evidence: 5 unit (`FocalManipulatorWorldArtTest` — the spin's 360-tick modulus, the bob's sin formula + [0.0, 0.4] range + 2π·14 period, the game-time + partial-tick clock, the six table boxes re-derived from the baked JSON element-by-element, the wandtable binding + its published asset-mapping row) + 4 source-text arms (`FocalManipulatorBlockEntityRenderersTest` — the model-pass wiring, replacing the FX card's negative "no model pass" assertion); rendered pixels not provable in CI (dedicated-server harness). BD-156's remaining draw CLOSED (the row records the draw + the hoverStart reading + the clock substitution); BD-158's trailing sentence + the FEATURE_MATRIX/feature-tracking rows updated; no new BD id, no lang keys, no content-mapping rows.

- **Focal manipulator device FX + GUI sparkle streams** (`TC-M7-04-m3-d` FX card / t_672932c2, branch `wt/t_672932c2`, rebased onto main `1025d137` = the focal tile+GUI stack landing): both deferred FX halves land. The GUI's two sparkle streams (GuiFocalManipulator.java:166-173/:200-216/:285-305/:372-394) port verbatim: the drain stream emits from the progress bar's leading edge at 1/66 per aspect per frame, flying the applied-icon row in nine steps in the aspect's own colour; the idle stream runs above the rank-th applied icon every `size > 0 ? 10 : 500` + rand(200) ms in the bluish-white roll, motionless; every sparkle walks 9 frames of the v=0.4375 sheet row at 50 ms a frame and is removed at frame 9; the screen keeps the original's time-keyed map (same-millisecond overwrite included). All the math is world-free in the new `client/FocalSparkles` (10 unit pins). The draw rides the new `ScreenPanel.drawSprite` bytes gate: the overlay build blits the sliced `sparkle_<frame>.png` cell (cells 112..120 — the same strip the tile's stream indexes) at the original's colour and 0.9 alpha, the code-only jar (no particle-sheet bytes, D-004) stands the ±4 px quad in with a brighter tint (35% toward white) at reduced alpha (0.65) — the original's `glBlendFunc(770, 1)` additive has no 1.21.1 GUI path (the BD-54 family), so the stand-in is a brighter tint at reduced alpha, not a blend-mode change (BD-158 CLOSED). The device particle stream (TileFocalManipulator.java:107-129) rides the new `FocalManipulatorBlockEntityRenderer`'s per-frame hook driving `TileFocalManipulator#clientTick` (size > 0, self-gated to the original's 20/s on a 50 ms wall clock) over `TcFxPlans#focalManipulatorStream` — the original's 11-draw order pinned by a scripted RandomSource; 1.21.1's client has no block-entity ticker (measured), which BD-159 records. `getRenderBoundingBox` (:52-57) rides the renderer's override over the tile's pure static `focalRenderBoundingBox` = (x, y-1, z)-(x+1, y+1, z+1) (`AABB.encapsulatingFullBlocks(pos.below(), pos)`, the BannerRenderer two-block form). The client tile only learns the craft state over the tile's new `getUpdateTag`/`getUpdatePacket` overrides — the platform's default empty update tag (BlockEntity.java:213-219, measured) had left every client tile permanently idle, so the stream could never have started without them. The renderer registration follows the mirror precedent (MOD bus, Dist.CLIENT); the original renderer's table model + spinning focus stay out of scope (t_5de4f4f3, open). Evidence: 2 game probes (focalDeviceStreamPlanIsTheOriginalsGenericSparkle — geometry + draw order + determinism; theClientTileSyncCarriesTheCraftState — the update tag/packet + the client apply route) + 14 unit (FocalSparklesTest 10 + FocalManipulatorBlockEntityRenderersTest 4); rendered pixels not provable in CI (dedicated-server harness). BD-156/BD-158 CLOSED for their FX halves; BD-159 minted. Id note: the seam row was minted BD-155 on the lane; the landing merge (t_f81e3adf) renumbered the focal band to BD-156..BD-158 (main's measured max), so this row takes the first free id above it — BD-159; no bd-id-map row (the lane's declared posture).

- **Focal manipulator GUI** (`TC-M7-04-m3-d` / t_8225c22f, branch `wt/t_8225c22f`, base `358c2b79` = the tile card's contract): `client/FocalManipulatorScreen` replaces the thin shell with the full port of the original's largest GUI — the 494-line `GuiFocalManipulator`: the 192x233 `gui_wandtable.png` sheet through the `drawSheet` overlay gate (the code-only jar draws the sampled stand-ins — the confirm-bar green and highlight wash measured off the reference sheet — plus framed slots, since the sheet bakes its slot rectangles in; BD-37), the selection highlight, the confirm bar gated `size==0 && selected>=0 && rank*8<=level`, the vis-to-xp arrow, the draining progress segments (the aspect's own colour at 0.9 over the sheet's grey strip), the xp readout (red-while-short, `16151160`/`10092429`), the 0.5-scaled aspect list with the `amount/100.0` glyph under `DecimalFormat("#######.#")`, both icon rows (the overlay's `textures/foci/<tag>.png` sprites, framed stand-ins), every tooltip (the dark-purple underlined upgrade cards at the FIXED (156,24) position + the three `wandtable.text1/2/3` lines) and both click arms — the confirm sends the selected upgrade id through the menu-button seam (`ContainerFocalManipulator.java:30-38`), the icon click toggles the selection and previews `200 * 2^(rank-1)` reduced to primals (`:329-347`), both playing `cameraclack` at 0.4. The minigame's rank/applied/offered lists recompute per frame from the synced focus stack (BD-156's flag-free refresh), `selected` re-asserts on the size 0-to-positive transition and clears on the positive-to-zero transition, the focus emptying, or the focus stack's contents changing (the reset flag's three triggers). A measured defect in the tile card's channel is repaired with it: the BD-157 `ContainerData.set` was a no-op, and `DataSlot.forContainer` delegates `set` to `ContainerData.set` (measured on 21.1.259's `DataSlot$1` bytecode), so every broadcast value was dropped client-side — the write-back now lands on the client tile (DeconstructionTableMenu's pattern), primal slots REPLACE (a draining ledger re-syncs 200 -> 100 -> 0; `AspectList#add` would double-count) and a drained aspect keeps its zero entry exactly as `AspectList#reduce` leaves it. The hellbat rule's VAMPBAT flag reads the synced `PLAYER_KNOWLEDGE` attachment (the original's `canApplyUpgrade(stack, player, ...)` read the player directly; data slot 3 carries FOCALMANIPULATION, not VAMPBAT — flagged on the card, slot untouched). 45 lang keys ship verbatim from `en_US.lang:590-633/:665-667` (3 wandtable tooltips + 21 upgrades' name/text card; the two literal `20%`/`10%` adapt to "percent" — `valuesCarryNoLegacyMarkup` rejects any non-placeholder `%`), in `CODE_AUTHORED_KEYS` + `LEGACY_KEYS` in both audit lists. Evidence: 10 unit (`ContainerLayoutTest` focal block — the panel/sheet/hitbox/colour/rank/amount/progress/format/stand-in pins) + 2 game probes (`theConfirmButtonSeamCarriesTheUpgradeIdToStartCraft`: the refusal + the funded press + the preview pricing the 800 ledger; `theDataChannelWriteBackSeamCarriesClientSyncValues`: the write-back landing + the replace-not-accumulate re-sync + the surviving zero entry); gates `build` 1390 unit / 0 failures / 2 pre-existing skips (147 XMLs), `runGameTestServer` **All 628 required tests passed** (626 + 2) and the same 628 on `-Ptc.noCurios` (fallback marker active). BD-158 defers the two sparkle streams (additive blend has no 1.21.1 GUI path; the particle sheet is overlay-only) to **t_672932c2** (open), which also picks up BD-156's deferred tile particle stream + `getRenderBoundingBox`. Content-mapping row `Thaumcraft:GUI_FOCAL_MANUPULATOR` flipped `done,tested`; `MenuTypeScreenCoverageTest` stays at 13 screens (the shell's pairing is kept).

- **Focal manipulator tile + container contract** (`TC-M6-05-tile` / t_0d5e85b6, branch `wt/t_0d5e85b6`): `TileFocalManipulator` binds to blockStoneDevice variant 13 (BlockStoneDevice.java:254) and the gui_id-20 window registers as `gui_focal_manupulator` (the original's container-key misspelling, D-001). The 37-slot container contract — the focus slot at (88,60) behind a focus-only gate (ContainerFocalManipulator.java:17, SlotLimitedByClass), the 27-slot player grid at (16+18j, 151+18i) and the hotbar at (16+18i, 209) (:19-27), the shift-click ranges (:44-80) and the button-channel craft trigger (:30-38) — ports verbatim, and the craft rules are pinned end-to-end by 5 game probes: the rank scan one past the last filled slot, the `rank * 8` XP-LEVELS price gated and deducted on `field_71068_ca` = experienceLevel (TileFocalManipulator.java:150-151, :187-189; reference/mcp-mappings/fields_1.7.10_mcp_stable_11.csv), the `200 * 2^(rank-1)` aspect cost reduced to primals (:172-185), the %5-tick 100-per-aspect vis drain (:81-96) and the wand-sound completion (:99-104). The tile NBT persists under the original's keys — `ItemsSynced` flat entries (TileThaumcraftInventory.java:87-117), `Aspects`, `size`/`upgrade`/`rank` (TileFocalManipulator.java:32-50). The thin `FocalManipulatorScreen` shell keeps `MenuTypeScreenCoverageTest` at 13 screens; its drawing (the 192x233 sheet, the upgrade minigame, the craft-button hitboxes) rides t_8225c22f, and the device particle stream + render bounding box the TC-M7 renderer lane. BD-156/BD-157 record the client-refresh and state-channel seams; the one-mutation sweep proves the probe teeth.

- **BOOK-3b: the 4 authored research display keys + the 1.7.10 page-markup mapping land** (cards t_cf05544b @ `130c54c0` + t_77554687 @ `95e73a1f` + deviation rows t_2510437e @ `75fe21de`, serialized onto the BOOK-3a landing and landed on main `4f7b005f` by t_73724f82): the four graph-referenced keys the original 4.2.3.5 lang never defined — `tc.research_name/text.CAP_iron` ("Iron Wand Caps") and `tc.research_name/text.ROD_wood` ("Wooden Wand Rod"), the two entries `ConfigResearch.java:212`/`:276` registered as bare `setAutoUnlock()` stubs with no name, text or pages — are authored port-side and committed in `en_us.json` (536 keys), registered in both localization audits (the in-game dead-key audit caught them red first — `nodeadlangentries`); `ResearchAuthoredKeysTest` (3 unit arms, RED-proved both ways) and `ResearchNoteItemGameTest.stubWandComponentNotesNameTheirResearch` pin them, so the research-note tooltip surface no longer leaks raw keys for these two entries. The page-markup mapping (`research/book/PageMarkup`, a plain class per D-019 rule 2) maps every formatting code the 309 converted page values carry — measured inventory `docs/research-page-formatting-inventory.json` (t_aa83fa15): 19 distinct codes / 990 occurrences, 370 `§`-codes over 86 pages + 620 angle-tag occurrences; the brief's `#l`/`$#`/`&`-codes measure zero and are not mapped — to their 1.21.1 equivalents: `§`-pairs -> legacy styles with 1.21.1's own `Style.applyLegacyFormat` semantics, `<BR>`/`<BR/>` -> a hard break, `<LINE>`/`<LINE/>` -> a 96 px centred filled rule (the original's own rule width), `<IMG>...</IMG>` -> the payload carried verbatim in the original's seven-field grammar with a dim `[image: <file>]` placeholder. Three codes have **no faithful 1.21.1 equivalent** (the research textures are ARR, D-004, and no 1.21.1 component embeds an arbitrary texture): recorded as **BD-153** (`<IMG>`), **BD-154** (`</IMG>`) and **BD-155** (`<LINE>`) — minted BD-152/153/154 on the lane, renumbered at the landing because main's hover harness took BD-152 mid-flight (3 `bd-id-map.csv` rows). With BOOK-3a's generation half, an overlay build now defines **712 of 712** graph display keys — 707 converted + 1 inline (`focus.upgrade.vampirebats.text`, the graph's own page `textEnUs`) + 4 authored; a **code-only build still renders raw keys** on the converted surface (generation is gated on the player's own extracted assets). Gates on the landed tree: `build --rerun-tasks` exit 0 with `checkGeneratedResearchLang` OK ("707 generated = 707 graph-referenced lang keys", 4 authored exempt), **1415 unit tests / 0 failures / 0 errors / 2 skipped**, `runGameTestServer` + `-Ptc.noCurios runGameTestServer` both "All 631 required tests passed :)".
- **D-016 option 2, generation half (BOOK-3a): the original research display strings are generated at build time instead of committed.** (card t_5a784296, branch wt/book3a @ caa72932, landed by t_922bfede on main 4ab5787d): The shipped research graph references **711** `tc.*` lang keys — 201 `tc.research_name.*` + 201 `tc.research_text.*` + 309 `tc.research_page.<ENTRY>.<n>` — derived from `data/thaumcraft/research_graph/entries.json` at build time, never a hardcoded list. A new build step (`generateOriginalResearchLang`, on the Gradle-free class `com.jonnyutah12.thaumcraftclassic.tools.ResearchOriginalLang`) converts the **707** of them that exist in the player's own extracted `../reference/assets/thaumcraft/lang/en_US.lang` into `assets/thaumcraft/lang/research_original.json` (sorted keys, 2-space indent, UTF-8, values verbatim). The **4** the original 4.2.3.5 lang never defined — `tc.research_name/text.CAP_iron` and `tc.research_name/text.ROD_wood`, the same two entries whose graph rows carry no `nameEnUs`/`textEnUs` — are authored in **BOOK-3b**. A **code-only** build generates nothing and carries **0 of the 711**, so it renders raw `tc.research_*` keys: that is the policy-aligned D-016 outcome, and the committed `en_us.json` (344 keys) is unchanged, with **0** overlap against the 711 pinned by a unit probe. Also in this commit: the new `checkGeneratedResearchLang` gate (reads the generated file out of the overlay jar and prints the measured counts; wired into `check` and CI), a deterministic 25-key `thaumcraft/lang/en_US.lang` in the CI fixture (`scripts/make_asset_overlay_fixture.py`, fixture 911 → 912 files), 9 unit probes, and **BD-59** recording that the 1.7.10 page markup rides through verbatim (`<BR>` ×541 over 256 page keys, `§`-colour codes ×370 over 86 page keys, `&` ×1; `#l`/`$#` measured 0 — they do not exist in the file).
- **The slice-4 world art is driven by tile data** (BD-58 slice 4, D-024; cards t_cf6613be jar/crystal + t_9a611ffb table/mirror, probes t_9b8c0c39, landed by t_f8616fa1, branch wt/t_f8616fa1 on main f14b0376): the jar fluid+aspect-label, crystal shard cluster and mirror pane/portal are drawn by BlockEntityRenderers registered on the MOD bus + Dist.CLIENT via EntityRenderersEvent.RegisterRenderers#registerBlockEntityRenderer (the jar's two tile types share one renderer, as the original served every TileJarFillable through TileJarRenderer; t_9a611ffb first wired the mirror tile factories — placed mirrors spawned no tile before); the table cloth is a published blockstate variant over a port-authored cloth model (no TER), the spa is platform fluid rendering (no renderer) and the armourer's stand is declined (no block in the port). A measured latent defect is fixed with it: TileSpa.isBathSalts matched an EMPTY slot against the AIR-resolved unregistered itembathsalts lookup, opening the mix-ON gate — a !stack.isEmpty guard keeps it CLOSED while the item is unregistered. 6 WorldArtFollowsTileDataGameTest probes (one per D-024 scene, mutation-proof: 5 one-line reverts → 5 named reds) + 44 unit probes; build exit 0 (1380 unit / 0 failures / 0 errors / 2 pre-existing skips), runGameTestServer exit 0 (All 621 required tests passed), -Ptc.noCurios exit 0 (All 621, built-in fallback active). The cloth sheet + portal sprites draw missingno until an atlas build-time copy lands (follow-up card); BD-58 is narrowed accordingly.

- **BD-17 closed out on the integrated tree** (`t_881b000b`, branch `wt/t_881b000b`): the BD-17 fix lanes (t_4822af29 RED gate, t_af3c986a per-meta sprite+tint families, t_acdb5314 jar/thaumometer dynamic models, t_3b8cd6dd trunkspawner/tilearcaneworkbench baked element models, t_d9ff8c69 per-meta names+tabs) integrate onto main in one tree; the BD-17 ledger row flips to **PARTIAL** with the residual scope named (BD-58's dynamic per-tile block look, the warded-glass 47-frame client selection, the recorded client residuals), the content-mapping notes carry the shipped mechanisms, and D-026 records the override-mirror mechanism + the object-form predicate finding. Closeout fix-forward: `generate_itemmeta_models.py --check` now treats a committed itemmeta model named by a base model's overrides array as owned by that mechanism (the sibling dynamic lanes pin theirs from there) instead of reddening on it. Gates on the integrated tree: `./gradlew build` exit 0 (1336 unit tests / 0 failures / 2 skipped, XML census), `runGameTestServer` exit 0 (All 615 required tests passed) and `-Ptc.noCurios runGameTestServer` exit 0 (All 615 required tests passed) — exact quotes in the commit message.
- **The Traveling Trunk spawner and the Arcane Workbench render as the models the original drew** (`t_3b8cd6dd`, BD-17 follow-up, branch `wt/t_3b8cd6dd`): SPINE-3's flat-sprite stopgap (D-018 clause 3) is replaced by the ported renderer geometry as baked element models — `models/item/trunkspawner.json` carries the `ItemTrunkSpawnerRenderer` chest (body 14x10x14 + lid 14x5x14 with the original's 1-unit rim overlap + knob 2x4x1, `ModelTrunk.java:15-33` = the vanilla `ModelChest` boxes) over `thaumcraft:models/trunk`, and `models/item/tilearcaneworkbench.json` carries the `TileArcaneWorkbenchRenderer` table (top 16x8x16 + base 16x4x16 + four 4x4x4 corner legs, `ModelArcaneWorkbench.java:14-53`) over `thaumcraft:models/worktable`. Every UV is the 1.7.10 `ModelBox` unwrap on the original texture sizes (trunk 64x64, worktable 128x64) in the 1.21.1 uv convention; both sprites are published `asset-mapping.csv` rows (1044/1079) — the card's blocker check, verified before any code. Both models parent `minecraft:block/block`: a model rooted at `minecraft:item/generated` is re-baked by `ItemModelGenerator` from layer0..layer4 ONLY and drops declared elements (the prior-art branch shipped exactly that bake-invisible shape; D-025 rule 2). No client item renderer is registered (the port ships none; D-018's model/tint mechanism stays the only appearance route), no registered id changes, no new PNG ships (D-004). `PortedRendererItemModelsTest` (3 arms) pins the geometry, the UV pins and the published-sprite contract; RED 2/3 against the flat models, GREEN after; mutations (flat-art revert, one 0.5 uv shift) each redden by name and restore sha256-identical. Gates: `build` exit 0 (1327 units / 0 failures / 2 skipped), `runGameTestServer` + `-Ptc.noCurios` exit 0 at All 608 required tests, overlay sprite resolution 120 refs / 0 unresolved. Decision recorded as D-025.
- Dynamic item appearance slice (t_acdb5314, branch `wt/t_acdb5314`, based on `main` @ `e156c4a7`): the two items 4.2.3.5 drew with a live renderer - the filled jar and the thaumometer - now derive their appearance from the stack's own state instead of flat art, with no new registered ids and no live item renderer (the lane's baked-model + color-handler route). **The jar** (`blockjarfilleditem`): the original's `ItemJarFilledRenderer` (`client/renderers/tile/ItemJarFilledRenderer.java:31-63`) fed the stack's single aspect + amount (`aspects.getAspects()[0]`, `:43-46`) into a fake `TileJarFillable` and drew the jar block plus its liquid through the tile renderer, switching to `TileJarFillableVoid` on metadata 3 (`:38-41`); the liquid is `TileJarRenderer.renderLiquid:103-133` - level = `amount / maxAmount * 0.625` blocks (maxAmount 64, `TileJarFillable.java:16`), box x/z [0.25,0.75] and y [0.0625, 0.0625+level], tinted with `te.aspect.getColor()` (`:114-116`) and drawn with the `animatedglow` icon (`BlockJar.java:59`). `ItemJarFilledAppearance.mirror` writes a `minecraft:custom_model_data` key `(isVoid?8:0)+fillBucket` wherever a jar item is created (`stack`) or refilled (`dropFor`); `models/item/blockjarfilleditem.json` keeps its SPINE-3 `blockjar_v0` parent chain and gains 10 overrides to `models/itemmeta/blockjarfilleditem_<key>.json`, each variant the jar's own block elements (warded or void, the original's metadata split) plus the liquid box at the bucket's height - the original's continuous level quantized to quarters of capacity, bucket `b` topping at `1+2.5b` px (the original's own full-jar top of 11 px) - its six faces on tintindex 1; `client/ItemAppearanceClient` tints them with the carried aspect's color, the original's tint read off the stack. **The thaumometer** (`itemthaumometer`): the original's `ItemThaumometerRenderer` bound `scanner.png`, rendered the `scanner.obj` device and drew an animated `scanscreen.png` screen quad with a first-person reading branch that re-ran `doScan` (`:125-150`); SPINE-3 shipped a flat `minecraft:item/compass_00` stand-in. The client-side scan loop (`ItemThaumometer.onUseTick`) now writes the validated target's primary aspect tag as a new `thaumcraft:scan_reading` component - the card's component clause: the jar's contents already rode on `essentia_container`, the dial's reading did not - mirrors variant 0/1, and `releaseUsing`/completion clears it; `models/item/itemthaumometer.json` retires the compass chain for the scanner device (a box-approximated body + the screen) and overrides to `models/itemmeta/itemthaumometer_reading.json` (screen faces on tintindex 1) on key 1, the handler tinting the display with the reading's aspect color. **Finding - override predicate form**: 1.21.1's `ItemOverride.Deserializer` reads `predicate` through `GsonHelper.getAsJsonObject`, so an override predicate must be a JSON **object** (`{"predicate": {"custom_model_data": N}}`); the flat form (`"predicate": "custom_model_data", "value": N`) the prior-art branch `wt/t_f04c44fb` ships throws at load in a real client (its own probe's hand-rolled resolver accepts both forms, so it stays green there - flagged to the fix-card lane). Every override here is object-form and `DynamicItemAppearanceTest` pins it. Gates on this tree: `./gradlew build` exit 0 - **1329 unit tests / 0 failures / 0 errors / 2 skipped** (the 2 skips are the tree's pre-existing reference assumptions; 1329 minus the 5 new = the 1324 baseline, nothing regressed) - and `runGameTestServer` **All 610 required tests passed** on both the Curios arm and `-Ptc.noCurios` (608 + the 2 new `DynamicItemAppearanceGameTest` arms; `ItemModelCoverageGameTest` and `EssentiaStorageGameTest.theFilledJarDropCarriesItsEssentia` stay green). New: 2 game arms + 5 unit cases; no new registered item/block ids; no new PNGs - all 8 sprites named (`jar_bottom`, `jar_top`, `jar_side`, `jar_top_void`, `jar_side_void`, `animatedglow`, `scanner`, `scanscreen`) are published `docs/asset-mapping.csv` rows, verified by the unit arm and the asset-path contract gate (383 models walked, 0 unresolved). Recorded deviations: the fill level is quantized to quarters (the original's was continuous); the scanner's hexagonal plate is approximated by a box (a baked model cannot express the OBJ's hexagonal prism without stepping it); the reading is expressed as the screen taking the reading's hue (the original drew per-aspect tag icons over a flickering additive screen); the jar's `AspectFilter` label icon is not drawn on the item (deferred with the label work).
- Monster roster slice c6b - **units leg** (TC-M6-06-s-c6b, land card `t_55822ab5`, branch `wt/t_55822ab5-b`): the mob roster's eggs get the teeth the c6b landing did not ship. The chain landed the 15 spawner eggs and the 5 `mob_spawn` biome lists with **no unit cases** (its own CHANGELOG line: "this card adds no unit cases"), so the colour pair, the dotted id, the model parent, the lang key, the ledger `egg_colors=` notes and the spawn figures rode only the game arms. `src/test/java/com/jonnyutah12/thaumcraftclassic/registration/SpawnerEggParityTest` mints **8 unit arms** that pin them against the decompile's literals: the 15 roster eggs + the `EldritchGolem` control register the `ItemSpawnerEgg.addMapping("<Name>", bg, fg)` pair of `ConfigEntities.java:96-126` in the `SpawnEggItem#getColor(0)` / `getColor(1)` layer order and resolve their type through their own mob's holder; every registered id IS the ledger's dotted `new_id` (BD-40) and the ledger's egg inventory equals the registration surface (no egg ships without a row, no row ships unregistered); every egg model is exactly `parent: minecraft:item/template_spawn_egg` with no own textures; every `item.thaumcraft.spawnegg.<path>` lang key ships and reads "<name> Spawn Egg"; every ledger row's `egg_colors=<hex>/<hex>` is the same pair formatted; the **7** shipped `data/thaumcraft/neoforge/biome_modifier/` files ARE the original's **5** `addSpawn` calls (`ConfigEntities.java:161-187`) - each file carries exactly ONE holder set (BD-148), the Angry Zombie and Halloween Firebat pairs union to `#minecraft:is_overworld` + `#minecraft:is_nether`, the figures are 10/1-1, 10/1-1, 10/1-2, 5/1-2 and 5/1-1, and both Halloween halves ride the port's own `thaumcraft:halloween_spawns` type (BD-147); the 5 `mob_spawn` ledger rows carry those figures (figure-prefix pinned - the landed rows carry the figure first, then the provenance prose); and `thePinnedTableIsTheDecompiledOriginal` re-reads every pinned literal **and line number** from the `reference/` decompile, resolved by walking UP from `tc.repoRootDir` so it RUNS in a `.worktrees/<task>` checkout (the bare `../reference` idiom of `worldgen/StructureParityTest` skips silently there) and `Assumptions.assumeTrue(Files.exists(...))`-skips on a code-only tree. Gates: `test --tests '*SpawnerEggParityTest*'` **8 tests / 0 failures / 0 errors / 0 skipped** (the reference arm RAN on this tree) and full `test --rerun-tasks` **1254 unit tests / 0 failures / 0 errors / 2 skipped** over 129 XML - main's 1246 + the 8 arms, the 2 skips the tree's pre-existing StructureParity/TaintRules reference assumptions - all on `origin/main` @ `8e2704a0`. **0 content rows flipped, 0 BD ids minted, the game suite is unchanged at 559**: no probe is touched, and the game arms run on CI for the pushed tip (run ids on the land card and in the merge commit).
- Monster roster slice c6b (TC-M6-06-s-c6b): the mob family's last two kinds land - the **15 spawner eggs** and the **5 `mob_spawn` biome lists** - closing the TC-M6-06-s-c1..c6 chain. 1.21.1 registers one egg item per mob, so the original's single meta-indexed `ItemSpawnerEgg` (one static `spawnList` of `EntityEggStuff`, filled by `addMapping(name, primary, secondary)` at `ConfigEntities.java:96-124`, registered at `ConfigItems.java:465-466`) becomes 15 `DeferredSpawnEggItem`s, each in the catalog holder that owns its mob, under the ledger's dotted ids verbatim (`thaumcraft:spawnegg.brainyzombie` .. `.inhabitedzombie`, BD-40), at the original's colour pairs read back in `ItemSpawnerEgg#func_82790_a`'s layer order (`getColor(0)` = the first colour, `getColor(1)` the second), each with a `minecraft:item/template_spawn_egg` model and one lang key. The five `EntityRegistry.addSpawn` calls of `ConfigEntities.initEntitySpawns` (`:157-187`) ship as data: 7 files under `data/thaumcraft/neoforge/biome_modifier/` - the Angry Zombie and the Halloween Firebat each as an overworld + Nether **pair** (`Biome.LIST_CODEC` is `RegistryCodecs.homogeneousList`: ONE holder set per file, and the measured decode of a JSON list of tag strings is `IllegalStateException: Not a JSON object: "#minecraft:is_nether"` - a registry-load failure that aborts server boot, BD-148), the port's own `thaumcraft:halloween_spawns` type carrying the 10-31 `MonthDay` calendar gate on both halves (evaluated once at registration, BD-147), the Pech's MAGICAL entry selecting the `#neoforge:is_magical` tag that carries no biome on this tree (BD-146), and the original's four per-spawn config toggles shipping **unenforced** because a biome modifier is a datapack element with no config carrier (BD-145). 5 new probes - 3 `MonsterSpawnListGameTest` (the entries carry 10/1-1, 10/1-1, 10/1-2, 5/1-2 and 5/1-1 with the monster category of their own type, the biome sets measured per file with the End out of both halves, the Halloween gate pinned on the `MonthDay` pair) + 2 `SpawnEggGameTest` (all 15 dotted ids resolve to registered eggs that target their own mob; all 15 carry the `addMapping` pair) - and the egg lang keys/models ride `LocalizationGameTest`/`ItemModelCoverageGameTest`. gates on the landing tip: **1246 unit tests / 0 failures / 0 errors / 2 skipped** (main's 1246 - this card adds no unit cases) and **All 559 required tests passed** in the Curios arm (2 legs, `--rerun-tasks`) and on `-Ptc.noCurios` (1 leg), the suite moving 554 -> 559 (+3 `MonsterSpawnListGameTest`, +2 `SpawnEggGameTest`); exit 0 on every leg, 0 re-legs, 0 allowlist uses, 0 disclosed-sibling reds measured on this tree (main's `EldritchMobGameTest#theGuardianArmedOneChunkOffThePadCornerStillTicks`, t_f9fe6e81, ran green in all 3 legs). Deviations BD-145..BD-148. Two repairs this landing had to make because the eggs SHIPPED: `EldritchCrabGameTest#thepairisregisteredwiththeoriginalboxesandtracking` reddened deterministically on `no egg row means no invented egg item` (the crab's egg row `:122` is landed now), so `CatalogEldritchCrab`/`CatalogEldritchGuardian.HAS_SPAWN_EGG_ROW` answer true with the rows cited, both probes assert the egg exists and spawns the mob of its own row, and `EldritchCrabAiLogicTest.theCrabHasNoEggRow` became `theCrabEggRowShippedWithTheEggSlice`. 20 rows flip `done,tested` (15 eggs + 5 spawn lists, byte-level); the egg rows the c4b-2/c5-1/c5-2/c5-3/c5-4 slices deferred to c6 (`eldritchguardian`, `inhabitedzombie`, `cultistleader`, `cultistportal`, `eldritchgolem`, `eldritchwarden`, `eldritchcrab`) are landed, closing those clauses. Out: the 14 taint egg rows (`t_335be90b`), the mob renderers (TC-M7-03), the ARR egg sprites (TC-M7-01/03), and the four toggles (BD-145).

- Boss family slice c5-2 (TC-M6-06-s-c5-2): the Crimson Portal summoner (`thaumcraft:cultistportal`, the family's reference row 328 = csv line 294, `Crimson Portal`) ships as the boss band's statue - `EntityCultistPortal` (the 313-line reference) as a plain 1.21.1 `Monster` (the reference header is `extends EntityMob`, so the c5-1 `EntityThaumcraftBoss` base is NOT used: that base installs five goals, a rage rule and a health scale the reference never has) with the Level-free `CultistPortalAiLogic` carrying the whole 200-tick stage machine: the banner wall at the single countdown 160 in stage 0 (four `blockwoodendevice` meta-8 banners with facings 8 / 0 / 12 / 4 six blocks out on the `(int)`-cast origin), the loot crate on every 13th countdown inside (20, 150) in the 9 x 9 field off the statue's own column, the +1 self-heal below stage 12, the no-player re-arm at 30 + nextInt(30) with no stage advance, the 32.0 `EntityCultist` scan with `getTiming()` = scan size x 20 (the c5-1 Praetor is not admitted), the knight/cleric pick at `nextFloat() > 0.33` dropped ±1 jittered and 0.25 above the feet, homed on the `(int)`-cast centre at 32. The registration is the `ConfigEntities.java:117` triple 64 / 20 / false (the 1.5 x 3.0 box, the 0.0 eye, fire immunity, 500.0 / 0.0 / 1.0 / armour 5, xp 30, air 540, unpushable, collidable, an empty `travel`, an empty goal set because the override never calls `super.registerGoals`); the `:31` `IBossDisplayData` marker ships as a `ServerBossEvent` fed by the health fraction. 6 `BossMobGameTest` probes + 23 `CultistPortalAiLogicTest` cases; gates on the landing tree `7413157e` (t_2f9c86c8 + the t_d8415ff0 landing handoff): **1209 unit tests / 0 failures / 0 errors / 2 skipped** and **All 539 required tests passed** in the Curios arm and on `-Ptc.noCurios` (1 disclosed-sibling red in 6 with-Curios legs = 16.7 %, inside the disclosed ~18 % band t_44055375, re-leg slot green 5/5, 0 card-owned re-legs, 0 portal-probe reds across 8 game arms), CI 43938161386 SUCCESS 3/3 on `main`. Deviation BD-134: the upkeep past stage 12 fires the original's own drown, and 1.21.1's drown type is fire-family, which the statue's own fire immunity answers, so the refused hurt lands 0.0 on the port. Landed `7413157e` (merge `9cf9329c`); the `Thaumcraft:spawnegg.CultistPortal` row stays c6's (`t_87539644`) and the renderer is the TC-M7-03 lane (`EntityRendererCoverageTest`, roster 31).

- Boss family slice c5-4 (TC-M6-06-s-c5-4): the Eldritch Warden (`thaumcraft:eldritchwarden`, content-mapping row 324) lands as the family's last row - `EntityEldritchWarden` (692 lines) on the shared `EntityThaumcraftBoss` base with `WardenAiLogic` carrying the original ten-goal table at the original slots, the `AILongRangeAttack` quintuple (3.0, 1.0, 20, 40, 24.0F), the eldritch-party rules, the 150-tick spawn phase, the death-to-frenzy swap with its latch and ring, the teleport-home search, the 80/20 `EntityEldritchOrb` / sonic-blast seam and the title draw; the registration is 64/3/true (`ConfigEntities.java:109`) with the 1.5x3.5 box, the 3.1F eye, 200.0/0.33/10.0 over +4 armour and 500 XP, and the lang row is the original `%s the %d`. 6 `BossMobGameTest` probes + 15 `WardenAiLogicTest` cases; gates **1246 unit tests / 0 failures / 0 errors / 2 skipped** (the tree's baseline 1231 + 15 `WardenAiLogicTest` cases) and **All 554 required tests passed** in the Curios arm and All 554 required tests passed in the -Ptc.noCurios arm (green legs recorded on the final tip; the disclosed sibling below reddens a share of legs in that arm only) (exit 0, 0 allowlist uses; 1 disclosed sibling (main's EldritchMobGameTest#theGuardianArmedOneChunkOffThePadCornerStillTicks, t_f9fe6e81) measured at 2 reds in 7 real -Ptc.noCurios legs (5 green / 2 red - the with-Curios legs and CI green) on this tree, 1 green leg at All 554 recorded, the probe green in the Curios arm and on CI at the merge base 9315e039; 548 baseline + 6 warden probes). Deviations BD-140..BD-144. The warden's renderer is the TC-M7-03 lane (roster 30 -> 31, declared gap) and the egg rows 355/358/359 stay c6's (`t_87539644`); the D-012 c5 family chain is complete (rows 324/327/328/329).

- Boss family slice c5-3 (TC-M6-06-s-c5-3): the Eldritch Golem's registration stub is replaced by the real boss on the SAME id - `entities/monster/boss/EntityEldritchGolem` (370-line reference: `extends EntityThaumcraftBoss implements IEldritchMob, RangedAttackMob`) + the Level-free `EldritchGolemAiLogic`, the single registration at `CatalogGolems.java:147-152` REPOINTED at the boss class (the stub class is deleted; no second type exists for the id), the follow-range parity fix 16.0 -> 40.0, the original eight-goal constructor table at slots 0/3/6/7/8/8/1/2, the headless phase rule (a hit above the mob's own max health, once: headless byte, 100-tick spawn-timer restart, 2.0F blast, consumed hit) installing the slot-2 `AILongRangeAttack(3.0,1.0,5,5,24.0F)`, the 0..150 charge machine with the per-tick status 19, the BLUE `EntityGolemOrb` spend (15 + nextInt(5)) and the two block legs (the hardness window [0.0, 0.15] crush and the `floor(posY - 0.2F - height)` loot row). 8 `BossMobGameTest` probes + 22 `EldritchGolemAiLogicTest` cases; deviations BD-135..BD-139, and BD-39's golem deferral clause is closed. The 1.75x3.5 box, the spawn-egg link and `GolemMenuGameTest:254` survive the repoint unchanged.

- Boss family slice c5-1 (TC-M6-06-s-c5-1): the shared `EntityThaumcraftBoss` base (unregistered, abstract — knockback 0.95, follow 40, spawn-in materialisation, the 224.0 chase-cut, the aggro/retarget scan, the 200-tick rage with the 35.0F damage clamp) and the Crimson Praetor `thaumcraft:cultistleader` (mod_index 29: the 0.75 x 2.25 box, the nine-row goal table at the original slots with the ported `AILongRangeAttack`, the 15-title roster + NBT byte, the faction pair, the 8-block haste aura, the red GolemOrb firing seam) join the tree with 12 game probes + 29 unit cases; gates 1186 unit / 0 failures / 2 skipped and All 527 required tests passed in both game-test arms. Deviations BD-124..BD-133; renderers TC-M7-03, spawn egg c6.

- **An idle golem survives a world save** (`t_83e5a20d`, product-side serialization fix, branch `wt/t_83e5a20d`): the golem's carried-item and carried-bucket writes in `addAdditionalSaveData` sat behind 1.7.10's `!= null` guard (`reference/decompiled/thaumcraft/thaumcraft/common/entities/golems/EntityGolemBase.java:588-594` item, `:580-581` bucket), where 1.7.10's idle sentinel really **is** `null` — the read at `:643-644` is `ItemStack.func_77949_a(nbt.func_74775_l("ItemCarried"))` and `loadItemStackFromNBT` answers null for the empty compound. On 1.21.1 the empty stack is `ItemStack.EMPTY`, **non-null**, and `ItemStack#save` refuses to encode it (`ItemStack.java:419-421`, `IllegalStateException: Cannot encode empty ItemStack`) while `parseOptional` hands that EMPTY back for the original's own bytes (`:299-301`: `tag.isEmpty() ? EMPTY : …`). So a golem that has never carried an item — placed, saved, loaded — threw on its **second** save, and NeoForge's patched `EntityStorage.storeEntities` catches that per entity (`An Entity type entity.thaumcraft.golem has thrown an exception trying to write state. It will not persist`) and never puts the tag in the chunk's `Entities` list: **the whole golem was deleted by a world save**, and every game leg stayed green because the harness prints `All N required tests passed` while the signature rides the shutdown save. The bucket arm (core 5 / Decanting) is the same habit under the same catch (`FluidStack.java:283-285` throws `Cannot encode empty FluidStack`; the read is `FluidStack.parseOptional` `:196` of the decompiled `:629` no-key write). The fix keeps 1.7.10's **bytes** and gates the **encode**: the write reads through the original's own sentinel getters (`getCarried()` keeps the original's `getCount() <= 0` test — `ItemStack.isEmpty()` also matches an `Items.AIR` stack that 1.7.10's reader kept, `ItemStack.java:303-305` — and heals the field) and encodes through `saveOptional` (`:428-430`, the same gate-then-empty-compound shape vanilla uses for its own hand items, `Mob.java:394-401`), so an idle golem writes the empty compound the original wrote and an empty bucket writes no key, while a burdened golem keeps its stack's id/count bytes and a filled bucket keeps its 1000 mB; `setCarried`/`setFluidCarried` and the read normalise the platform's empty stack back onto the null sentinel, so every `!= null` guard in the class keeps the original's answer. Four `GolemRuntimeGameTest` probes: **`anIdleGolemSurvivesASecondSaveCycle`** (save → load → **save**, asserting the entity that parses back carries owner/core/core-task/material/advanced/decoration/toggle-byte/upgrade-derived strength-range-carry-limit/upgrade slots/home-facing-restrict-centre/markers/inventory/health/**goal install** and the original's `getCarrySpace()` null branch), **`theChunkSaveFrameKeepsTheIdleAndTheBurdenedGolem`** (the `Entity#save`/`saveAsPassenger` frame `storeEntities` calls, in-frame: idle = empty `ItemCarried` compound, burdened = `id`+`count` bytes plus a payload round-trip), **`anEmptyCarriedStackIsNeverEncoded`** (the codec arms pinned on the platform: `save` throws, `saveOptional` writes the empty compound, `parseOptional` answers a NON-NULL EMPTY, the golem's idle bytes are the empty compound, its filled bucket round-trips) and **`aBucketGolemSurvivesASecondSaveCycle`** (the core-5 arm, same two cycles, plus the 1000 mB payload). The second cycle is the whole point: the pre-existing one-cycle probe `golemStateSurvivesSaveAndReload` is green over a total loss, and so is any assert on the live field — the original's `getCarried()` heals an emptied field as a side effect (decompiled `:804-810`), which is exactly why this card's first leg passed with an assert on that getter sitting before the save. Gate on the shipped tip: **20 game-test legs (10 per arm) print 0 `An Entity type … It will not persist` lines** — 10 legs 5-per-arm on the code tip `48bc9ea4` and 8 legs 4-per-arm on `de744b89`, every one at `All 521 required tests passed` (517 + the 4 new probes), plus the 1-per-arm pair after the docs-only commits; the no-Curios built-in-fallback marker line prints on every no-Curios leg — against the **same-session base control on `origin/main` `bccc2312`: 14 signature lines over 6/6 measured legs (2-4 per leg), the item-entity line in 6/6 legs and the golem line in 2/6 with the `Cannot encode empty ItemStack` message printed in 2/6 — every one of those legs printing `All 515 required tests passed`**; 2 of the 8 control legs are void (15/17 s, no verdict line) and are excluded. Pooled with t_04233450's control the golem signature is **7/16 base legs vs 0/18 tip legs, Fisher p = 0.0021**, and the item-entity count t_04233450 closed stays closed: **6/6 base → 0/18 tip, p = 7e-06**. Unit `test --offline` **1157 tests / 0 failures / 0 errors / 2 skipped**. The mutation tooth — `EntityGolemBase.java` restored from `origin/main` (`12cd1140`) with the probes kept — reddens **3 required tests naming this lane** (`anidlegolemsurvivesasecondsavecycle`: "the idle golem throws on its SECOND save … Chain: net.minecraft.ReportedException: Saving entity NBT | java.lang.IllegalStateException: Cannot encode empty ItemStack"; `thechunksaveframekeepstheidleandtheburdenedgolem`: "the idle golem fails the chunk-save frame once it has been loaded, so NeoForge drops it from the chunk data"; `abucketgolemsurvivesasecondsavecycle`: "the reload … leaves the field at the original's null sentinel, got 0 minecraft:empty"). Flake disclosure: 2 of the 20 tip legs are red, both on **pre-existing golem-lane probes that are not this lane** — `interact_returnhomeusesthehomeradiusandtheentityteleportsfrombeyond48` (the probe t_04233450's base control hit 1/10) and `interact_harvestcropscoreleavesunripewheatalone` ("the probe golem is no longer alive (removed=false, health=0.0…)", the pad-hazard shape `docs/testing.md` already rules on, 1/4-1/5 on its own card's legs). Against this card's own 6 measured control legs (0 reds) that is 2/20 vs 0/6, Fisher p = 1.0; against t_04233450's 10-leg base control (1 red) 2/20 vs 1/10, p = 1.0. Nothing in the fix touches a damage path: it gates an encode and normalises two fields.  that leg is also the only tip leg with a raw phrase hit, and it is the **BlockEntity** variant — the harness writes a FAILED probe's over-length report into a lectern's book and the 1024-char string cap rejects it (`LecternBlockEntity … is too long: 1105`), so the census is scored on `An Entity type …` lines per entity type, the hygiene rules living in `docs/testing.md#empty-stack-sentinel-save` (the Rules bullet this card mints; `check_docs_cites.py` 26 cites / 0 stale / 0 legacy). Deviations: **none new** — this restores 1.7.10's behaviour, no BD id is owed, and `bd_ledger.py check` output is byte-identical to `main`'s (the BD-109..112 cell-count failures and the ledger's own contiguous-range prose citation are pre-existing on `main`, reproduced on the control tree); the golem lane's ledger rows for this field are BD-30 (the home-deposit act clears `golem.itemCarried`) and BD-33 (the payload is read from `getCarried()`), and neither declares a serialization deviation — which is why the sentinel shape was never on the ledger. CI run **43804605743** on the pushed tip `930ca66f`: all three jobs (`build`, `game-test-no-curios`, `runServer`) success with no failing step, and the game-test task is NOT a cache replay there — `> Task :runGameTestServer` executes with no `UP-TO-DATE`/`FROM-CACHE` marker and both game jobs print `All 521 required tests passed` (the 517 → 521 shift is the four new probes in the required set), the no-Curios job carries the built-in-fallback marker line, and the census lines count **0** in the run log (`has thrown an exception trying to write state` 0, `Cannot encode empty` 0).

- **A pech's trade-window drop survives a world save** (`t_04233450`, product-side serialization fix, branch `wt/t_04233450`): the close-drop owner stamp — the original's `EntityItem.setOwner("PechDrop")` (`ContainerPech.java:211`) — rode vanilla's `minecraft:entity_data` component, and that component's persistent codec is `CustomData.CODEC_WITH_ID` (`DataComponents.java:172`; `CustomData.java:33-35` validate with `tag.contains("id", Tag.TAG_STRING) ? success : error("Missing id for entity in: " + tag)`). A marker compound with no entity `id` therefore threw `IllegalStateException` out of `ItemStack#save` on **every** world save: `ServerLevel#save` logged `Error saving [15 minecraft:diamond]` and the stack never reached the chunk data — every pech trade-window drop was silently lost on save/reload, measured at **186 occurrences in 53/53 legs** (t_8b63e037's crab census, both accessory arms, three trees). The literal now rides the port's own `thaumcraft:pech_drop_owner` component (`Codec.STRING` persistent / `STRING_UTF8` networked, `ModDataComponents`), written at the drop site (`PechMenu.removed`, the port of `:211`) and read back by the goal's own reader `AIPechItemEntityGoto.pechDropOwnerOf`. BD-73's original clause — rename the key off the reserved `Owner` onto `PechDropOwner` — never cured the loss, and the row now says why: the codec gate fires on the **absence of `id`**, not on the key name. New probes `PechMenuGameTest.pechDropSurvivesAWorldSave` (all five close drops through the frames the census's log line names — `Entity#saveWithoutId` → `ItemEntity#addAdditionalSaveData:333` → `ItemStack#save`, then `Entity#load` → `ItemEntity#readAdditionalSaveData:341-359` → `ItemStack#parse` — with the marker read back through the goal's reader and the drops attributed by the UUID delta of the producing call) and `vanillaEntityDataNeedsAnEntityIdAndOursDoesNot` (the codec gate pinned **at the codec**: rejects the id-less marker with `Missing id for entity in`, takes the same compound once it carries an `id`, and the port's `Codec.STRING` component round-trips beside a legal `entity_data`; reading a stack save there is forbidden because NeoForge's `DataComponentUtil.wrapEncodingExceptions` logs every stack-level encode failure, so a stack-level negative arm prints the very signature the lane is scored on — `docs/testing.md#component-codec-save-path`). Gate on the shipped tip: `--rerun-tasks build` BUILD SUCCESSFUL at **1157 unit tests / 0 failures / 2 skipped**; **10 game-test legs (5 per arm) at All 517 required tests passed** (515 + the 2 new probes) with **`grep -c "Missing id for entity in"` = 0 in every leg** — against 53/53 legs at 2-8 occurrences each before; the no-Curios arm's built-in-fallback marker line verified per leg. The mutation tooth — `PechMenu.removed` restored from `origin/main` (the vanilla-component write shape) — reddens **2 required tests naming this lane's own probes** (`pechdropsurvivesaworldsave`: "the world-save path cannot encode the pech drop 1 minecraft:diamond: ReportedException: Saving entity NBT"; `pechclosedropsstampedwithpechdrop`: "all five slots drop with the PechDrop owner (:201), got 0") and prints the signature **9 times with 5 `Error saving [` lines** in that leg. Flake disclosure: 1 red in 10 tip legs (`theguardianbreathesforfivehundredticksandburns`, the c4b-2 guardian breath probe) against 1 red in 10 control legs on `origin/main` `bccc2312` run in the same session (`interact_returnhomeusesthehomeradiusandtheentityteleportsfrombeyond48`, a golem-lane probe) - 1/10 vs 1/10, Fisher p = 1.0, neither red names this lane, and the `installation_theinstalledgoalsandtargetstickontheirown` golem-target red seen once on the pre-merge tree is the class the cleric lane rewrote in `bccc2312`. The same control legs are this fix's denominator: **34 occurrences of the signature over 10/10 base legs** (2-6 per leg) against **0 over 10/10 tip legs**, and at the `EntityStorage` level the same lines read `An Entity type entity.minecraft.item has thrown an exception trying to write state` **17 times on base and 0 on the tip**. The control also surfaced a separate pre-existing save-path loss in the GOLEM lane - `An Entity type entity.thaumcraft.golem has thrown an exception trying to write state. It will not persist.` caused by `IllegalStateException: Cannot encode empty ItemStack`, 5/10 base legs and 4/10 tip legs, pointer `entities/golems/EntityGolemBase.java:1204` (`if (this.itemCarried != null)` - the 1.7.10 sentinel, where 1.21.1's empty stack is `ItemStack.EMPTY` and cannot be encoded) - filed as **t_83e5a20d**, not this lane. Deviations: BD-73 rewritten (the `Owner`/`PechDropOwner` clause replaced by the codec gate and the item-loss measurement). CI run **43771608824** on the pushed tip `cec27dc2`: all three jobs success with no failing step (`build`, `game-test-no-curios`, `runServer`); both game jobs print `All 517 required tests passed` x3, the no-Curios job carries the built-in-fallback marker line, and `Missing id for entity in` / `Error saving [` count **0** in all three job logs.


- **The Eldritch Guardian breathes and the Shambling Husk hunts** (`TC-M6-06-s-c4b-2`, card `t_0a5d6d53` (authored, pushed tip `7a0d0ba4`), landed by land-only runner `t_fd7d1502`): `thaumcraft:eldritchguardian` + `thaumcraft:inhabitedzombie` land, joining c4b-1's `CatalogElites` holder with every rule on Level-free `EldritchGuardianAiLogic` / `InhabitedZombieAiLogic`. The guardian breathes for 500 ticks (air drains -1/tick in water, walks back +4/tick out - `LivingEntity:455-457`, `:596-597`), burns (not fire-immune), heals/regens only inside the realm, keeps its home across saves, and fires c4b-1's `EntityEldritchOrb` at its target; it is a boss and its natural-spawn gate NEVER opens (the self-inclusive census of `EntityEldritchGuardian.java:460` keeps the original's shape). The Shambling Husk rolls the three cultist plates (0.9 hard / 0.6 otherwise, helmet always), skips the vanilla zombie's whole spawn pass (no baby, no random armour, no reinforcements - zero flag), never lands a melee hit (the original's empty hit), and its death pass is the original's: a claimed kill spawns one helm crab at the feet-at-eye-height, throws the 5-point split on 1.21.1's orb table (BD-121) and 20 explode particles; an unclaimed kill throws no XP. Its spawn-gate census self-excludes, so its gate OPENS where 1.7.10's self-inclusive census never opened it (BD-123). 14 `EldritchMobGameTest` probes + 31 unit cases (`EldritchGuardianAiLogicTest` 18 + `InhabitedZombieAiLogicTest` 13); rows 323/331 flip to `done,tested` (the egg rows ride c6). The tree runs **1157 unit tests** and **All 515 required tests passed** in both game arms (3 legs per arm, 0 re-legs, 0 allowlist uses). Deviations BD-117..BD-123. The c5 boss family chain (`t_0532f205`) consumes the orb and this roster from this tip.

- **The Eldritch Crab climbs and the Eldritch Orb bursts** (`TC-M6-06-s-c4b-1`, cards `t_23520cdc` (authored @ `a48ac428`) / `t_cdc44285` (landed), branch `wt/t_23520cdc`): `thaumcraft:eldritchcrab` + `thaumcraft:eldritchorb` land. The crab's mid-air climb mounts the nearest unridden player (`crabY − playerY ≥ playerHeight/2`, `distSq < 4.0`), a shelled crab never climbs, punches land on a 4..19-tick cadence and 20 % of them throw the rider off, hard-difficulty spawns scatter their group effects (25 % skip, six shallow effects, cast forever on the port's own carrier), the crab is poison-immune (the platform hook is `final` - BD-113), a half-health hit breaks the shell with a push (BD-116), and a landed punch asks for the claw screech at the registered `thaumcraft:crabclaw` id while the strip's client event id 160 stays unregistered (BD-115). The orb bursts at 100 ticks: weakness 160/0 and thrown damage on everything living within the inflated box, the thrower out of its own sweep, undead exempt, the fizz sound on 78 % of non-hits. 27 unit cases + 14 world probes; the tree runs 1126 unit tests and **All 502 required tests passed** in both game legs. Deviations BD-113..BD-116. The Eldritch Guardian and InhabitedZombie ride c4b-2 (`t_0a5d6d53`) on this tip.

- **The warp events fire in the world** (`TC-M6-06-s-c3-b-followup`, card `t_1a83f0db`, branch `wt/t_1a83f0db`): `player/WarpEvents` + the Level-free `player/WarpEventsLogic` + `api/IWarpingGear` port the Thaumcraft warp/miracle event — the player-tick entry with its cadence, wuss and warp-ward gates (`:32-79`), the effect roll and its bands (`:50`, `:89-221`), the mind-spider swarm `suddenlySpiders` (`:281-322`, 50 spiders at 6-draw scan cells around the player, illusions harmless and viewer-marked), the eldritch mist (`:228-240`, its FX packet, the `min(8, n)` guardian seam and `warp.text.6`), the sticky-warp relief arm (`:169-176`, `warp.text.14`) and the temp-decay tail (`:224`), with `warp.text.7` on the real swarm. The mind spider therefore **does spawn in a shipped world** — through the warp seam, asserted on the spawned entities; the shipped-biome natural-spawn scan stays 0 (the original has no biome entry) and the Outer Lands passage routing stays `t_cc6182ca`. `WarpEventsLogicTest` (12) + `WarpEventsGameTest` (7) pin the arithmetic, the band edges, the gates, the occupancy/floor rules of the spawn scan and the exact draw order of the scripted queue. BD-75's warp half is flipped. the merged tree runs 1070 unit tests / 0 failures / 0 errors / 2 skipped and **All 448 required tests passed** in both the Curios and `-Ptc.noCurios` legs (exit 0 on all four gates: compile, `build`, `runGameTestServer`, `-Ptc.noCurios runGameTestServer`); the suite grew 1053 -> 1070 at TC-M7-03-r (`t_32366a27`) by exactly the 17 renderer cases (9 `MindSpiderRendererRegistrationTest` + 8 `EntityRendererCoverageTest`) and the required-probe count is unchanged at 448.

- Pech trade dice roll (TC-M7-04-m3-b-followup / t_2f4979f8): the server arm of the pech window is live - the dice button (`GuiPech.java:62`) runs `ContainerPech.generateContents` end to end, the scam roll untames the pech and fires the `pech_trade` cue, the pech's loot pack and the ported `EntityPech.tradeInventory` tables fill the output grid, and the offer loses exactly one item. The three trade tables ship verbatim from `EntityPech.java:746-830` with the metadata ids on the port's variant carriers and the books over the data-registry enchantments; the payout search is bounded against registry gating (BD-79), the `ChestGenHooks` `dungeonChest` branch ships as gate + failure arm only (BD-80), and the potion metas ship as data (BD-81). `runGameTestServer`: All 435 required tests passed (exit 0) / `-Ptc.noCurios runGameTestServer`: All 435 required tests passed (exit 0), 1037 unit tests / 0 failures / 2 skipped (build exit 0, counted from `build/test-results/test` XML on the merged tree).

The Thaumonomicon is in the shipped code path. The BOOK chain (BOOK-1 open path,
BOOK-2 tab strip and entry listing generated from the shipped research graph, BOOK-4
per-entry detail panel, the note item with its hex-grid puzzle, and the note-request
arm on node click) landed on `main` at `497e855`; 28 book game probes and 12 book unit
suites measure it, and the merged tree runs unit **594 / 0 failures / 2 skipped** with
**All 218 required tests passed** in both the Curios and `-Ptc.noCurios` modes.
The book's chrome strings are authored; its page layer resolves `tc.research_*`
translation keys that no committed lang file defines, so a code-only build shows raw
keys there. **D-016 is decided** (option 2: generate original display strings at build
time from the player's own extracted assets), which unblocks the text work - see the
decision section. Also landed: the `blockEldritch` meta list is corrected to the shipped
property range (meta 6 is unnamed, there is no meta 11).

**The published alpha.5 jar is unchanged** (built from `7c4ebaf`); everything in this
section reaches players only in the next release cut.

- **The Mind Spider is drawn** (`TC-M7-03-r`, card `t_32366a27`, branch `wt/t_32366a27`): `RenderMindSpider` lands on the `ModEntityRenderers` seam - the twin of the reference's `ClientProxy.java:450` pairing - and the 0.3 `spiderScaleAmount` (`EntityMindSpider.java:67-70`) is applied in the **renderer** only: `generic.scale` stays at its 1.0 default, because the registered box is already 0.3 and 1.21.1 multiplies the pose by the attribute before the renderer's `scale` hook runs, which is the double-shrink BD-78 measured. The body is `RenderType.entityTranslucent` with the age alpha armed at `prepareMobModel`, the eye pass is exactly one `EyesLayer` over `RenderType.eyes` at `FULL_BRIGHT` in white, the shadow stays 0.0 and the death flip 180. BD-78's renderer half closes; BD-87 files the GL-state, fade-floor and eye-depth deltas. A new `EntityRendererCoverageTest` parses the six entity catalogs and fails if any registered `EntityType` is neither rendered nor a declared gap, so no mob can ship un-drawn silently again. The two sheets stay ARR overlay rows 1035/1036 (D-004); the rendered pixels stay unproved (D-005). Gates on the final tip: `compileJava`+`compileTestJava` exit 0, `build` exit 0 with 1070 unit tests / 0 failures / 0 errors / 2 skipped (counted from the `build/test-results/test` XML), and `runGameTestServer` **All 448 required tests passed** both with and without `-Ptc.noCurios` (exit 0 each). The suite grew 1053 -> 1070 by exactly the 17 renderer cases; the required-probe count did not move. After the warp lane `t_1a83f0db` landed (`c2dfa8d1`) the viewer seam gained its first writer, so `theViewerGateIsTheOriginalThreeArmsCollapsedToOne` re-pinned the writer set to exactly `player/WarpEvents.java` (the `setViewer` call at `:193`) - a second writer would hide mobs silently, and that is where it fails now.

- **The Mind Spider lands** (`TC-M6-06-s-c3-b`, card `t_f2184302`, branch `wt/t_f2184302`): `thaumcraft:mindspider` is a registered 1.21.1 monster - `EntityMindSpider extends Spider` in its own `CatalogMindSpider` holder, salvaged from the WIP preserved at `3af7699` + `d795cb1` and rebased onto main. Every figure is cited and Level-free on `MindSpiderAiLogic`: the 0.3x0.3 box of `:18`, the `registerModEntity` triple of `ConfigEntities.java:105-106` (64 blocks handed to 1.21.1's builder as 4 CHUNKS, update 3, velocity updates on), health 1.0 / attack 1.0 with xp 1, the harmless mode on watcher 22 with its 1200-tick fuse and its strict `>` boundary, pick radius 0.0, the melee gate, the 0-xp gate, the 0.7 sound volume, the total drop shutdown and the `harmless`/`viewer` NBT pair whose round-trip keeps the original's asymmetry that loading a harmless spider does NOT re-arm the fuse (`:104-108`). Plain statement of what it does in a world: **it does not spawn** - no shipped biome carries a spawn entry naming it (probe-asserted) and the original's two seams (warp events `WarpEvents.java:281-315`, the Outer Lands passage spawner) are unported, so a player reaches it today only through a spawner, whose seam is proven to write `thaumcraft:mindspider` into `SpawnData` - **and it is inert by construction**: the original forces the AI switch off at `:90-92` and the port wires it as `Mob#isNoAi` (BD-74), so the installed spider goals never leap, bite or pathfind; the 12.0 target hook has no 1.21.1 counterpart (BD-77); the goal table is the 1.21.1 parent minus the armadillo goal, the 1.7.10 vanilla parent not being vendored (BD-76); the viewer name ships as synced data with no consumer and the 0.3 render scale is the renderer card TC-M7-03-r / `t_32366a27` (BD-78) - TC-M7-03-s closed without a mind-spider renderer. Gates: compile / `build` exit 0, 987 unit tests / 0 failures / 0 errors / 2 skipped, and **All 394 required tests passed** in both the Curios and `-Ptc.noCurios` legs (exit 0); the suite grew 384 -> 394 and 979 -> 987. The spawn-egg row is TC-M6-06-s-c6 (`t_87539644`); the renderer is the card this landing opens, TC-M7-03-r (`t_32366a27`).
- **The pech trade window opens** (`TC-M7-04-m3-b`, card `t_63e11e8c`): `thaumcraft:gui_pech` (gui_id 1) lands as `PechMenu` + `PechScreen` - the 5-slot trade grid, the player grid 9x3 and inventory 9x3 (36 slots), the dice button at (150,6) with the `PECH_DICE` sound - and the open seam `EntityPech.mobInteract` -> `openTradeGui` -> `Player.openMenu(container, container::getComponents)` (`ContainerPech.java:18-32`, `GuiPechTrade.java:19-24`, `EntityPech:696-702`, `ModGuiHandler:19-23`). Deviation BD-73: the window is the third in the port whose open path passes while its screen-superclass identity deviates (the BD-49/BD-70 idiom, row 78); the dice roll lands with the `ChestGenHooks` loot-table card; the sprite parity with the asset-overlay build is open (TC-M7-03-s); the original's 32-key slot-numbered drop NBT is one non-reserved key (`PechDropOwner`) because 1.21.1 reserves `Owner` for a UUID at ItemEntity save (the measured crash: `IllegalStateException: Missing id for entity!`). The keyed overload `openContainerKeyed` stays a documented no-op with its javadoc's own reason. Suite on the merged tree (`27e16ea4` + docs): `build` exit 0 (979 unit tests / 0 failures / 2 skipped), `runGameTestServer` `All 384 required tests passed` x2, `-Ptc.noCurios runGameTestServer` `All 384 required tests passed` x2; the suite grew 381 -> 384 with the pech window probes.
- **Ward hexagram + shield runes land as particles** (`TC-M7-02-c-s-f4`, card `t_6cfc2f2f`, branch `wt/t_6cfc2f2f-v3`): `FXBlockWard` and `FXShieldRunes` become `thaumcraft:ward`, `thaumcraft:shield_runes` and `thaumcraft:shield_runes_mob`. The hexagram draws the 16 `hemis` frames (copied whole-file from `textures/models`) with the fade-law frame ramp `min(15,(int)(15F*fade))`, the constructor roll order (lifetime `12 + rand(5)`, scale `1.4 + gaussian*0.3`, rotation `nextInt(360)`, per-component jitter `clamp(f − 0.6 + rand*0.2, −0.4, 0.4)` with the normal-axis component zeroed) pinned in client-free `FxWardRules`, and the GL rotation chain baked to a spawn offset measured to push exactly `0.505` along every face normal. The runes ride the packet's **source** entity (entity-id carrier, resolved in the client level per tick), aim at its **target** (`-3` → straight down), honour the handler's `-1` (two runes, pitch 90/270), `-2` (90) and `-3` (270) sentinels, scale with `0.4 * width`, and the mob branch swaps to the `ripple1..15` frames as its own registered type (BD-71); senders `TcFxPlans.wardBlock`/`shieldRunes`, `TcWardHitEffects` (the warded glass meta fires and suppresses vanilla's dig particles, the amber metas fall through), `FXWardBlockPayload`, and the `ClientEffectHooks.fxShield` hook wired to the rune plan; the alpha-255 `FXSheet` branch ships with them. Gates: 3 new `FxParticleGameTest` probes (12 in the file) each proven RED first (namespace 14-pin vs 13, sentinel 2-rune pin vs 3, normal-axis 0-pin vs 0.125, measured scale/lifetime bands vs invented ones — each exit 1, then the suite exit 0), `WardRuneRulesTest` (18 unit), the `ParticleSpriteSlicingTest` ward/shield frame family (whole-file byte identity; `hemis0` belongs to the ward alone). The `hemis.obj` shell draws as an atlas sprite and the `240` light pair collapses to max block light (BD-72); the camera basis is not chased (BD-16). No content-mapping row (fx set, `feature-tracking.md`).

- **Pech + Pech Blast** (`TC-M6-06-s-c3-a`): `thaumcraft:pech` and `thaumcraft:pechblast` land in their own `CatalogPech` holder, salvaged from the WIP preserved at `3af7699` + `d795cb1` after the parent card exhausted twice. The figures are cited line by line - the 0.6 x 1.8 box at the 4-chunk tracking the family rule demands, the 3-tick mob and 20-tick projectile intervals, health 30.0 / attack 6.0 / speed 0.5 with the +2 armour term, the goal table at slots 0 / 1 / 3 / 4 / 5 / 6 / 7 / 8 / 9 (plus 9 / 10 / 11 when tamed), the 8-entry loot array with its 75 % drop roll and 16-stack cap, the 4-slot trade stock at `2 + level / 2` price, the three synced data caps, and the blast's 1.5-motion / 4.0-spread launch on the pech's 20-tick blast-goal cooldown (`EntityAIArrowAttack(this, 0.6, 20, 30, 15.0F)`, :65). What the probes prove: the pech **picks up** loot, follows and attacks when tamed, names itself per type (Forager / Mage / Stalker), carries the original goal table at the original slots, and the blast firing seam of :481 puts **exactly one** blast in the world - owner = the firing pech, motion = the :483 1.5 - while a bow pech looses an arrow and no blast and the ranged goal stays unarmed with no target. Plain statement on the spawn: **the pech does not spawn in a shipped world today** - the gate is live (it rejects the pad biome; overworld / `neoforge:is_magical` / the taint + magical-forest + eerie exclusions / the 16-inflated box with its 4-pech cap all pinned) and the probe counts the shipped biomes carrying `neoforge:is_magical` at **zero**, so the spawn needs the biome cards (rows 961-963) and c6's spawn-table entry (row 347). The blast's flight, its impact and its 500-tick fuse are measured on real server ticks (`empty_24` - the 1x1x1 `empty` template has no ticking area, and the first run of these probes read y-motion 0.0 and tickCount 0). Plain statement of what does not work in a world: the mage form never appears - `thaumcraft:wandcasting` is unregistered - so the blast's damage and knockback are unit-pinned only (BD-68); the trade window never opens (BD-67); the boss flag (BD-69) and the village spawn gate (BD-70) are 1.21.1 gaps. Gate: 918 unit tests / 0 failures / 0 errors (2 skipped) and **All 350 required tests passed** with and without Curios (exit 0 on all four legs: compile, `build`, `runGameTestServer`, `-Ptc.noCurios runGameTestServer`).

- **The research page's recipe body is now drawn, on the unified book screen** (`TC-M3-04-s-iv-b-2`, card `t_79eea20e`): the open half of **BD-64** closes without resurrecting the node-browser screen. The unified `client/ThaumonomiconScreen` detail panel is the host. Its box is split by `research/book/BookDetailPanelLayout` - a plain record, because D-019 rule 2 says an assertion belongs where `runGameTestServer` can reach it and that server never constructs a `Screen` - into the text rows the panel keeps above the body and a region at its bottom, and that record asks `recipes/RecipePageLayout` (the geometry measured off `GuiResearchRecipe#drawCraftingPage:755-946`, unchanged) where the original's page block - 3x3 grid, result, station label - lands inside the region. The block is fitted **down, never up** (scale 1.0 when the panel is wide and tall enough, 0.5 floor): the shipped panel reserves a 100x146 column and the original's 104x156 block scales to fit it, every offset rounding on its own, so items stay native size (BD-17's delta, as on the pane this drew on). `ResearchDetailModel.Detail` gains a `recipeId` component filled from `ResearchRecipeLinks.linkedRowOf(entry)` - the entry answers for its own linked page, guarded so a link naming another entry never paints this one, and the id stays a string: the server-safe layer never touches `net.minecraft.world.item.crafting`. The client resolves it through `RecipePageDisplay#resolve` against the **live `RecipeManager`**, so a row the client was not sent - gated out of the sync - draws no body and the panel's full text column comes back. The grid is vanilla item renders over the vanilla 18px `container/slot` sprite (no ARR art, D-004) under a code-drawn outline, labelled `recipe.type.workbench` / `recipe.type.workbenchshapeless` as the page labelled it. Text yields before the body never does: a text row is dropped only when its box would cross into the body region, the body is clipped to its region, and a panel with no room for the block draws text only. Probes: 1 unit (`ThaumonomiconRecipePageTest#entryDetailCarriesTheRowOfTheEntryThatOwnsThePage` - the KNOWFRAG entry's panel carries `thaumcraft:recipe.256.crafting_shaped`, every other entry's panel carries nothing, and the panel's id is the id the pager puts on the page), 1 contract (`ThaumonomiconDetailPanelContractTest#thePanelReservesARegionAtItsBottomForTheRecipeBody` - the shipped panel splits into 3 text rows + a 100x146 body region and the original's 104x156 block fits the panel's column at scale <= 1), and 3 game probes (`ThaumonomiconRecipePageGameTest#theEntryDetailCarriesTheRowItsPanelDraws` - the entry answers with its own page's row id, live in the manager the server crafts with, exactly one entry in the 201-entry graph having one; `#theBookPanelReservesARegionForTheRecipeBody` - grid, result and label land inside the shipped panel's region and the label fits its column; `#aPanelWithNothingToDrawShowsItsTextBody` - all three no-draw cases (no linked row, an id the live `RecipeManager` does not carry, no room) leave the text column full). The vanilla `container/slot` sprite, the fit-to-pane scale and the code-drawn outline stay BD-17's art deltas; the other 44 `normal_crafting` pages and the port-type page bodies stay open. Measured on the merged tree (this slice over main `2d2bc94`): `compileJava`+`compileTestJava` exit 0, `gradlew build` **885 unit tests / 0 failures / 2 skipped** (`ThaumonomiconRecipePageTest` 10 — 9 + 1 new, `ThaumonomiconDetailPanelContractTest` 7 — 6 + 1 new, `BehavioralDeviationLedgerContractTest` 7, `ThaumonomiconScreenRegistrationTest` green with the client-screen isolation rule intact), `runGameTestServer` **331 game tests complete** with the 3 new probes green in every leg and exit **1** on a single required red, `bossroombuildsthroughtheseam`, an Outer Lands probe byte-identical to main that asserts on absolute coordinates in the shared game-test level: main's tip is 5/5 green at 328 probes on this host AND 2/2 green at 331 with three no-op probes added, so the suite size is exonerated and the trigger is the tick weight this card's probes add to a doorway pass the Outer Lands probe budgets in ticks — a probe-isolation gate (main's own rule from `554ac56`), measured and written up in `docs/testing.md`, with the probe fix handed to a follow-up card. **CI at the landing tip `f4bac9e`: `build` + `game-test-no-curios` + `runServer` all success.** BD ledger 66 rows, ids contiguous, `docs/bd-id-map.csv` untouched (BD-64 was pre-allocated, nothing minted, no renumbering); `content-mapping.csv` 1067 rows, shape identical to main, exactly 1 cell changed (the `recipe.256` note cell), CRLF count 979 unchanged; `docs/feature-matrix.csv` regenerated, regen diff empty after the commit.

- **A knowledge fragment is now craftable into a note, and the book learns which row that is** (`TC-M3-04-s-iv` + `TC-M3-04-s-iv-b`, cards `t_175d2196` / `t_9eefdde6`, heads `05f6495` on `wt/knowfrag-recipe` and `96b247a` on `wt/thaumonomicon-recipe-page`, landed by `t_35921e6e`): `thaumcraft:itemresearchnotes` meta 42 - the blank discovery note that rolls the day's hidden entry - had no survival path, so the note -> book -> research loop depended on creative loot. The original's single `itemResearchNotes` row (`ConfigRecipes.java:3860-3865`, `ConfigResearch.recipes.put("KnowFrag", ...)`) ships as the data row `thaumcraft:recipe.256.crafting_shaped`: `KKK/KKK/KKK` of `thaumcraft:itemresource` pinned to `thaumcraft:item_meta` 9 (the `neoforge:components` ingredient, `type` key mandatory - a bare id would let amber, nitor or pure craft notes) into one `itemresearchnotes` carrying meta 42 with no `thaumcraft:research_note` component, `neoforge:item_exists`-gated on both items, never research-gated because the original's KNOWFRAG entry is `setAutoUnlock`. Pinned by 5 unit (`KnowFragRecipeDataTest`, a field-for-field read of the decompiled registration) + 3 game probes (`KnowledgeFragmentRecipeGameTest`: every shipped `.crafting_*` row live in the `RecipeManager`, the nine-fragment grid assembling exactly `ItemResearchNotes.blankDiscoveryNote(42)`, and a bare / meta-1 / meta-6 / meta-13 / eight-fragment / nine-in-one-stack grid all refusing). `96b247a` then lands the join that puts that row on the entry's page - the original kept the row twice (the crafting table plus `ConfigResearch.recipes["KnowFrag"]`) and a vanilla `minecraft:crafting_*` row has nowhere to carry a research key: `research/book/ResearchRecipeLinks` compiles the link from the content-mapping ledger's `research=KNOWFRAG` column, `BookPageView.recipeId()` carries the row **id** (the server-safe page state never touches `net.minecraft.world.item.crafting`), and `recipes/RecipePageDisplay` resolves it against the **live `RecipeManager`** into the original's picture with the geometry measured off `GuiResearchRecipe#drawCraftingPage:755-946` (`recipes/RecipePageLayout`), under the original's `recipe.type.workbench` / `recipe.type.workbenchshapeless` labels; 9 unit (`ThaumonomiconRecipePageTest`) + 3 game probes (`ThaumonomiconRecipePageGameTest`) pin the join against its three sources and prove 44 of the graph's 45 `normal_crafting` pages carry no body. **THE PAGE-BODY DRAW DID NOT LAND, and the reason is a measurement:** this head painted the grid in `ThaumonomiconScreen#renderCraftingBody` of the research lane's node-browser screen, which the BOOK lane deleted when it merged `ThaumonomiconScreen` into the unified book screen (tab strip + entry listing + TEXT detail panel - no page body to host a 3x3 item grid). Resurrecting a deleted screen is not a landing, so at that landing the row shipped craftable, joined and resolved live while its Thaumonomicon picture was not drawn, and **BD-64** (this head's BD-19, per `docs/bd-id-map.csv`) stayed open for the drawing on top of the geometry and live resolution that did land - the DRAW landed next, at `t_79eea20e`; see the bullet above it. Merged hunk-wise with `main` incumbent: 10 conflicted files (6 docs + `client/ThaumonomiconScreen.java`, `gametest/LocalizationGameTest.java`, `lang/en_us.json`, `localization/LocalizationFileTest.java`); the screen keeps `main`'s book screen, the localization probes keep `main`'s audit shape and gain the two station-label keys (457 -> 459 parsed keys). Measured on the merged tree: Measured on the merged tree (tip `2fefa9b`): 881 unit tests / 0 failures / 2 skipped (`KnowFragRecipeDataTest` 5, `ThaumonomiconRecipePageTest` 9, `InkwellRecipeDataTest` 6, `LocalizationFileTest` 9, the BD ledger contract 7); 328 required game tests pass on `runGameTestServer` and on `-Ptc.noCurios runGameTestServer`; the BD ledger is 65 -> 66 rows, ids contiguous BD-01..BD-66, and `docs/bd-id-map.csv` gains the `wt/inkwell-recipe` BD-20 -> BD-66 row (the KnowFrag / recipe-page BD-19 -> BD-64 allocation was already in that file, so nothing here was renumbered by hand)
- **The Scribing Tools become survival-craftable** (`TC-M3-04-s-vi`, card `t_28fe696f`, head `d0ed716` on `wt/inkwell-recipe`, landed by `t_35921e6e`): `thaumcraft:iteminkwell` was registered, modelled and consumed by three infusion rows but produced by nothing, so the book's note arm - gated on Scribing Tools + paper by the landed `a3d98bc` - was creative-only. The original's `shapelessOreDictRecipe` family (the ore-dict rows the vanilla-crafting extractor skips, `ConfigRecipes.java:3971-3982`) now ships as data: `recipe.scribe1.crafting_shapeless` (empty phial pinned to `thaumcraft:item_meta` 0 + feather + `thaumcraft:oredict.dyeblack`) and `recipe.scribe2.crafting_shapeless` (glass bottle + feather + the same tag - every ingredient vanilla, so this is the unconditional path); Scribe3's recolor row landed with `t_8ebbf21d` as the original's durability repair (any-damage inkwell + `thaumcraft:oredict.dyeblack` -> a fresh full-durability inkwell) - measured against the reference the row never was a colour change: the original's inkwell has no colour family (`ItemInkwell.java:28` `setHasSubtypes(false)`, one icon for every meta at `:31-39`), so none was invented (D-004); BD-66 CLOSED `dyeBlack` was 1.7.10 dye meta 0 = ink sac, so the new `thaumcraft:oredict.dyeblack` tag carries `black_dye` + `ink_sac`. Pinned by 6 unit (`InkwellRecipeDataTest`, a field-for-field read of the decompiled Scribe1/2/3 rows) + 4 game probes (`InkwellRecipeGameTest`: both crafts assemble a fresh full-durability inkwell, and filled-phial / un-component-phial / blue-dye / feather-less grids refuse). Merged hunk-wise with `main` incumbent: 6 conflicted files, all docs, 0 of main's rows lost, 0 reverting transitions, one BD row appended as **BD-66** (was BD-20 on the scribing lane). Measured on the merged tree: Measured on the merged tree (tip `2fefa9b`): 881 unit tests / 0 failures / 2 skipped with `InkwellRecipeDataTest` 6/6; 328 required game tests pass on `runGameTestServer` and on `-Ptc.noCurios runGameTestServer`, including the live end-to-end proof this card asks for: `InkwellRecipeGameTest` asserts both rows sit in the `RecipeManager`, that the empty-phial grid assembles a fresh `thaumcraft:iteminkwell` (max damage 100, damage 0, max stack 1, every slot consumed) and that the glass-bottle grid does too, while an `itemresource` meta 9 / feather / feather grid refuses; and `ThaumonomiconNoteRequestGameTest` — landed from `a3d98bc` — passes `ResearchManager.hasScribingInk` on exactly that stack (the probe's crafted stack is `isSameItemSameComponents` to it) plus a paper, and hands the note over. The note -> book -> research chain is therefore survival-reachable: feather + `thaumcraft:oredict.dyeblack` + a bottle, and paper from three canes
- **The Outer Lands land as data, and the game-test leg cannot see them** (`TC-M6-04f-m`, card `t_d62e09c5`, head `50c6b6d` on `wt/eldritch-m`): 14 classes + 3 datapack JSONs — the `thaumcraft:dimension.-42` plane (`dimension_type/outerlands.json` carries the `WorldProviderOuter` flags verbatim: void flat over an empty layer list, the Eldritch biome, ambient 0.15 void fog, frozen noon at time 0, height 128, beds forbidden, no skylight, no natural spawn), the eldritch portal block and tile (the 5-tick player scan with the mount/passenger gate, the original's `bW = 100` cooldown and its in-window refresh rule, `TeleporterThaumcraft.findNearestPortal` targeting, `changeDimension` travel, the `ENTEROUTER` completion seam), and the maze build sweep on the `thaumcraft:labyrinth` `SavedData` (2111 → 38962 placements, 1580 blocks/layer with the 2185-block cross-check, 111 rooms, 4971 floor cells, a 120-tick build budget measured at 9 ticks). Merged hunk-wise against `main` with `main` as incumbent: **8 conflicted files, every one resolved as a merge of both sides, 0 of main's doc rows lost**. Measured on the merged tree: unit **861 / 0 failures / 35 skips**, **All 317 required tests passed** in both the Curios and `-Ptc.noCurios` modes, `en_us.json` **454 → 457** keys, `content-mapping.csv` **427 → 433** `done` (the 6 named rows flipped, the closed kind whitelist untouched, 1048 rows / 1034 unique ids), `feature-matrix.csv` regen diff empty, `research_graph` unchanged at **201 entries / 6 categories**. One red was found on this merge and fixed, not inherited: `everyregisterednamehasanentry` — the slice's new `biome.thaumcraft.` loop makes every registered biome demand a lang entry, and the landed taint biome had none, so `biome.thaumcraft.biome.biomegentaint = "Tainted Land"` (the original's `func_76735_a` at `BiomeGenTaint.java:31`) now ships. **BD-65** records why the dimension half is not gametest-provable (`GameTestServer.create` bakes its world over `new MappedRegistry<>(Registries.LEVEL_STEM).freeze()` + the flat preset, so `runGameTestServer` loads no datapack, mod or vanilla): it rides `OuterLandsParityTest`, which decodes the three shipped JSONs through the real codecs over the live registries, plus the open stage-F in-instance run. Maze features 6..14 (key/nest/library rooms) and the boss entities stay on `t_15530dc0` / TC-M6-06.
- **The BD ledger has one id space again** (`t_9a2c9f91`, D-021): `docs/BEHAVIORAL_DEVIATIONS.md`
  carried one row count on `main` and a different one on every live head — measured **14-44 rows
  across 118 heads** against `main`'s 45, median 18, 111 heads at least 9 rows short, none at
  `main`'s count, and three different rows claiming `BD-19` on three sides of three landings.
  `main`'s 45 rows stay the incumbent, ids and text verbatim, and **19 deviations arrive as
  BD-46 … BD-64** with their source head, sha, old id and landing card named in each row's last
  cell; **17 head rows are rejected** as deviations `main` already owns (`Container screen
  backgrounds and client-visible machine state` → **BD-37**, `Wisp block collision` → **BD-19**).
  `docs/bd-id-map.csv` (generated) is the old→new map every queued landing cites;
  `scripts/bd_ledger.py` runs the rule (`audit` / `emit` / `check` / `revert`); and
  `BehavioralDeviationLedgerContractTest` (7 unit probes) freezes the incumbent rows and the id
  contract — the count never decreases, both counting methods agree, no `BD-NN` citation dangles,
  no merge takes one side of the file wholesale. `BD-13`'s parenthetical moved out of its id cell,
  which is the row the `^| BD-` count saw and a strict parse did not. Measured on the reconciled
  tree: unit **733 / 0 failures / 2 skips**, **All 292 required tests passed** in both the Curios
  and `-Ptc.noCurios` modes, and **`total reverting rows across 121 heads: 0`** (57 of them
  conflicted on this very file).
- **Angry / Furious zombie pair** (`TC-M6-06-s-c2`): `thaumcraft:brainyzombie` and
  `thaumcraft:giantbrainyzombie` land as 1.21.1 `Zombie`s with the originals' figures cited line by
  line — 25.0 health / 5.0 attack with the reinforcement attribute pinned at 0.0 and armour +3 capped at
  20 for the angry zombie, and for the fury the anger ledger (start 1.0, +0.1 per hit to the 2.0 cap
  applied before `super`, 0.002 per tick above 1.0, attack rewritten to `7.0 + (anger - 1) * 5.0` every
  tick, hitbox `(1.2 + anger)` on its own 0.6 x 1.8 base), xp 15, 60.0 / 7.0, the leap goal at slot 2,
  the doubled death drops (2 loops of 6 flips of 2) and the 4-way thaumium / carrot / potato / amber
  `dropAllLoot` replacement. The pair installs the 1.7.10 parent's goal shape and strips the
  post-1.7.10 goals (village patrol, turtle egg, turtle target, door breaking). Gate: 431 unit tests /
  0 failures, 138/138 game tests with and without Curios; BD-28 records the scale-attribute resize and
  BD-29 the brain drop gated on the unregistered zombie-brain item.


## [0.1.0-alpha.5] - 2026-11-03


The artifact on this release was **replaced on 2026-11-04**: it is built from `7c4ebaf`, not
`5ee1dae`, and the tag moved with it. On top of the alpha.5 spine the shipped jar now carries
the armour slice, the taint root-cause, enchantment registration (`Repair`, `Haste`), item
models for all 63 registered items, the CI particle-sheet fixture fix, and a probe-premise fix
(the pre-taint record is keyed by 4x4 biome cell, so a probe leg must clear it). Gate numbers
on that tree: unit 417 / 0 failures / 2 skipped; `runGameTestServer` All 149 required tests
passed; `-Ptc.noCurios` All 149; asset path contract green in code-only + real overlay +
fixture overlay modes (908 mapped targets, 0 missing). The published jar is code-only: 973
entries, 0 texture entries.

Fifth pre-release — 28 commits past alpha.4. Still a pre-release, not playable
end-to-end; see Known limitations. Per-system status: `docs/FEATURE_MATRIX.md`;
deviations: `docs/BEHAVIORAL_DEVIATIONS.md`.

**Headline: the missing-texture defect is fixed.** The alpha.4 notes recorded
that every block and item rendered the magenta/black missing-texture pattern
*even in an asset-included build*, because the overlay copied the original
1.7.10 plural `textures/blocks/` layout while 1.21.1 resolves the singular
`textures/block/`. That path remap (TC-M7-01-s-a) landed and this is the first
release to carry it. Verified by mutation rather than by a green suite:
commenting the rename map out (`'blocks': 'block'` in `build.gradle`) makes
`OriginalTextureOverlayTest` FAIL (exit 1); restoring it byte-identically returns
the suite to green (exit 0).

**TC-M9-01-s turns “the mod is playable” into a gate that fails: `PlayableAcceptanceGameTest` composes the
intake's three asks into one verdict.** All 8 `blockcustomore` variants are placed and broken through the
shipped dispatch only — `level.destroyBlock` with no tool and the `Block.playerDestroy` tool lane with real
enchanted pickaxes — at the original drop formulas (variant 0 self-drop with the variant preserved, variants
1–6 one size-1 `itemshard` stack per unit at `item_meta` = variant − 1 in `1 + rand(2 + fortune)`, variant 7
`itemresource` meta 6 Amber in `1 + rand(fortune + 1)`, the `match_tool` silk-touch branch returning the block
with its variant). The creative tab's contents are compared against a set **derived from the live item
registry at test time** — never a hardcoded list, which is the trap this project keeps hitting — with the
converse asserted too (the `test_probe` / `test_aspect_source` fixtures appear in no public tab), and every
production item must resolve a `Component.translatable` name to text that is not its own key plus a model
JSON on the classpath. `theplayableintakecomposesintooneverdict` runs all of it in one fresh world and reports
**one** verdict: 135/135 required tests, green in both the Curios and `-Ptc.noCurios` configurations and
`./gradlew build` exit 0 (379 unit tests / 0 failures / 1 skipped). The gate is **mutation-proven red
twice** — hide `data/thaumcraft/loot_table/blocks/blockcustomore.json` → exit 1, “8 required tests failed”
with the ore legs red; empty the tab builder's `displayItems` → exit 1, “4 required tests failed” with the tab
legs red — and both files restore byte-identical (`diff -q` silent). The three per-card probes were green
while the intake was unmet; this is the standing gate that closes that gap. JEI needs no code for item
listing, so this is the machine-checkable form of “items are in JEI”; custom recipe categories (SPINE-4) stay
deferred.


**SPINE-3 Item model coverage closes the “items are not visible/searchable” repro: 51
  port-authored `models/item/<id>.json` (52 total) so every registered item renders a
  real icon in inventory, hand, the hotbar, the container grid, the recipe book and the
  creative search index.** Each model names the sprite the **original’s own item class**
  registered as its icon (verified per class against `reference/decompiled/`) — not a
  guessed `thaumcraft:item/<id>` — e.g. `itemcompassstone` → `item/sinister_stone`,
  `blockairy` → `item/taint_over_2` (the original’s `BlockAiryItem` icon),
  `tilearcaneworkbench` → `models/worktable`, `itemessence` → `item/phial` +
  `item/essence`. Every sprite the chains name is a published overlay path: 42 rows of
  `docs/asset-mapping.csv`, of which 4 move the original’s per-nugget icons
  `nuggetbeef.png`, `nuggetchicken.png`, `nuggetpork.png` and `nuggetfish.png`
  (registered for the 4 `ItemNuggetEdible` ids at `ConfigItems.java:399-405`) from
  UNUSED to published, taking the unused-asset inventory 42 → 38 (38 of them textures).
  A new `ItemModelCoverageGameTest` derives its expected item set from the live registry
  (52 shipped items, fixture scaffolding excluded — never a hardcoded list), checks the
  converse (0 dead models), resolves every model chain with explicit namespaces,
  resolves every chain sprite **when a local overlay is installed** (self-disabling
  under D-004’s code-only release, vanilla stand-ins checked against the 1.21.1 client
  jar) and enforces §15 rule 9 across models/lang/tabs. Models are port-authored and
  committed; the original’s textures stay overlay-only, so a code-only jar still
  resolves every model to the placeholder — by design. Per-meta appearance (19/7/15/16
  metas) and the 4 custom item renderers are filed as BD-17, not claimed (the blockstates,
  block models and the 3D block-item form landed with SPINE-4 below). RED → GREEN: `runGameTestServer` exit
  1 (“51 of 52 registered thaumcraft items have no
  /assets/thaumcraft/models/item/<id>.json”, “51 item model chains do not resolve”)
  before the models landed, exit 0 (“All 130 required tests passed”) after;
  `-Ptc.noCurios` 130/130; `./gradlew build` exit 0 (379 unit / 0 failures / 1 skipped).

Landed on `main` after the `v0.1.0-alpha.5` tag **and inside the replaced
artifact** (built from `7c4ebaf`): the armour slice, the taint root-cause,
enchantment registration, item models for all 63 registered items, and two build
fixes. Landed on `main` **after** that artifact, so it enters the next build: the
wisp FX family (TC-M7-02-c-s-f1c, `wt/fx-f1` @ `74d562e`, merged at `663386f`),
gated on that merge tree — unit **417 / 0 failures / 2 skipped**,
`runGameTestServer` **All 151 required tests passed**, `-Ptc.noCurios` **All 151**,
asset path contract green in overlay mode (248 block + 247 item textures, 908
mapped targets, 0 missing) and code-only mode, fixture overlay-check rc=0 with
**50 particle sprites** sliced (13 wisp sprites added to the 37), CI
`41881766519` success. Not released; every number below is from a gate run on the
merged tree.

### Added
- **Ore drops** (SPINE-1): `blockcustomore` shipped with NO loot table, so all
  eight variants dropped nothing, silently. `data/thaumcraft/loot_table/blocks/
  blockcustomore.json` now ports `BlockCustomOre.getDrops` 1:1 — variant 0
  (Cinnabar Ore) drops the ore itself (furnace-smelted to quicksilver later);
  variants 1-6 (infused stone) drop `thaumcraft:itemshard` with
  `thaumcraft:item_meta` = variant-1, count `1 + rand(2+fortune)` as ONE STACK
  PER UNIT; variant 7 (Amber Bearing Stone) drops `thaumcraft:itemresource` with
  `item_meta` 6, count `1 + rand(fortune+1)` via `apply_bonus` /
  `uniform_bonus_count`. Silk touch returns the block with its variant preserved,
  matching 1.7.10's vanilla `harvestBlock` path. The
  `thaumcraft:fortuned_uniform` number provider is registered in
  `ModLootNumberProviders`.
- **Creative tab** (SPINE-2): `ModCreativeTabs` declared a tab registry but
  registered no tab, so nothing was searchable in creative mode. One tab now
  enumerates the live `thaumcraft`-namespace item registry rather than a
  hardcoded list, filters the test-fixture ids, and titles itself with the
  1.21.1 `itemGroup.<namespace>.<id>` convention.

### Verification at this tag
- `./gradlew clean build` exit 0. **379 unit tests, 0 failures, 1 skipped**
  (measured 2026-11-03); **130 required game tests** passed, up from 116 at
  alpha.4. The alpha.4 figure of 368 units was measured on a different tree and
  is superseded.
- **Mutation-proved gates, not just green runs:** hiding
  `blockcustomore.json` makes **5** required tests fail (`runGameTestServer`
  exit 1), and restoring it byte-identically returns green (exit 0).
- Independent `validate-resource-pack.sh --strict` over an asset-included jar:
  all 52 item models are valid JSON and every texture reference resolves. Its one
  ERROR is inherited from the source — `textures/models/ripple.png.mcmeta` has no
  `ripple.png`, and the original tree is identical — and its one WARNING is a
  vanilla texture (`minecraft:item/compass_00`, present in
  `minecraft_1.21.1_client.jar`) that a mod-scoped validator cannot see.

### Known limitations
Not implemented: wands and foci casting, most GUI screens, the Thaumonomicon UI,
essentia transport, taint, enchantment registration, armor, entities, the
infusion matrix's rune rendering, and the traveling trunk (seam only). **Golems
are implemented on branches and are NOT in this build** — they need the shared
entity/AI base (`entities/ai` goals plus a mob-inventory base), neither of which
exists yet.

**Artifact policy:** the attached jar is **code-only** — no original textures,
sounds or models. Stated for accuracy: **232 of the 242 shipped display strings
are verbatim from the original All-Rights-Reserved `en_US.lang`**, which is
committed, so the artifact is free of original *binary* assets but not of
original *display strings*. See **D-016**, still open.

- **Build tooling: the CI asset fixture broke the particle slicer.** The fixture wrote
  every placeholder PNG as 1x1, and `sliceOriginalParticleSprites` crops a 16x16 grid of
  16 px cells out of `textures/misc/particles.png`, so every crop fell outside the raster
  ("(x + width) is outside of Raster", CI run 40938034742). The fixture now generates a
  real 256x256 solid sheet for that one file, the generator is a task input so a stale
  fixture cannot survive, and cells outside the raster degrade to a solid stand-in sprite
  with a logged summary instead of failing the build. Gate: fixture overlay-check
  BUILD SUCCESSFUL (242 `textures/block`, 236 `textures/item`, 904 mapped targets, 0
  missing); merged tree 411 unit tests / 0 failures, 134/134 game tests with and without
  Curios.

- **The merge caught a probe the slice branches passed** (TC-M5-04-s): `runGameTestServer` on the integration tree
  failed 1 required test — `bloomrestoresThePreTaintBiomeFromTheRecord` leg B, “21/22 columns restored to plains;
  the restore answered -6,-6=minecraft:forest”. The pre-taint record is stored per chunk under the 4×4 biome-cell key
  (1.21.1 biomes are 4×4×4 quarts, so 1.7.10's per-column record has no per-column equivalent), which means a record
  written by an earlier leg answers a later leg's restore in the same cell — and which cells collide depends on where
  the game-test pad is dropped, so the same probe passes on one tree and fails on another. Fixture fix, mod code
  untouched: legs B and C clear the record map over their chunks and re-check their premise. BD-18 states the
  granularity as the deviation.

- **The item-model gate caught the integration's own gap** (SPINE-3, extended): on the merged
  tree `runGameTestServer` failed **2 required tests** — `everyitemmodelchainresolves` and
  `everyshippeditemhasamodeljson`, “11 of 63 registered thaumcraft items have no
  `/assets/thaumcraft/models/item/<id>.json`” — because the armour and taint slices registered
  items without models. 11 port-authored models added: 7 armour (`clothboots`/`clothchest`/
  `clothlegs`/`thaumiumboots`/`thaumiumchest`/`thaumiumhelm`/`thaumiumlegs`/`gogglesrevealing`)
  and 3 block items (`greatwoodsapling`/`taint_soil`/`taint_fibres`), each `minecraft:item/generated`
  with a namespaced `layer0` on a published overlay path, each cited in `docs/asset-mapping.csv`.
  Item coverage is now 63/63. Rule for the next slice: an item registration lands with its
  `models/item/<id>.json`, because on this tree a missing icon fails a required test.

### Added
- **Wisp FX family — the last three effects of the M7-02 visual slice**
  (TC-M7-02-c-s-f1c, card `t_7fe21fbf`, branch `wt/fx-f1`, stacked on
  `wt/m7-beams`; not merged to `main`). `thaumcraft:wisp`,
  `thaumcraft:wisp_eg` and `thaumcraft:wisp_arcing` (`FXWisp`/`FXWispEG`/
  `FXWispArcing`) now compile on 1.21.1, register and spawn through the same
  plan/effects seam the sparkle, bubble and beam families use. Nine of the
  port's eleven particle types resolve through codec payload records
  (`TcWispOptions` 9 fields, `TcWispEgOptions` 3, `TcWispArcingOptions` 6),
  the per-tick bodies are the original's own arithmetic (0.985 homing drag
  with the 0.2 seek and ±0.2 clamp, 0.98 free drag, 0.7 ground drag, the
  up-then-down/`shrink` scale envelope, the EG −0.05 fall with its `rand*0.03`
  gaussian spread and 13-frame strip, the arcing anchor+motion re-derived
  position with its arc term), and the senders (`TcFxPlans.wisp`/`wispByType`/
  `wispEg`/`wispArcing`, `ClientEffectHooks.wispFx`/`wispFxType`/`wispFxEg`/
  `sourceStreamFx`) carry the original's `particleCount` gate and 50/25
  render-distance cull. The three original senders are client proxy calls
  (aura nodes, essentia sources, the wisp entity), not packet handlers, so no
  payload routes to them; their callers arrive with their own cards.
- **Measured gates on this branch** (literal, `--no-daemon`): `compileJava
  compileTestJava` exit 0 from a cleared `build/classes/java`; `./gradlew
  test` **371 tests / 0 failures / 0 errors / 1 pre-existing skip** (49
  result files); `runGameTestServer` **"All 118 required tests passed :)"**;
  `-Ptc.noCurios runGameTestServer` **118/118** with `curios … -> MISSING`.
- **Art stand-in recorded as BD-18** (`docs/BEHAVIORAL_DEVIATIONS.md`): the
  original's wisp and arcing-wisp quads sample the **vanilla** `/misc/fx.png`
  sheet, which the reference tree does not ship, so those two draw the sliced
  Thaumcraft glow frame; the EG mote steps its real 13-cell strip. Colour,
  size, scale envelope, motion, lifetime and blend layer are exact.
- **No localization or inventory rows were added, deliberately**: particle
  types carry no translation key in vanilla and the localization probe reds
  the build on any key that maps to no shipped content, so a
  `particle.thaumcraft.*` entry would be a *dead* key (`en_us.json` stays at
  241 keys); `docs/content-mapping.csv` has no FX/particle rows and its
  `kind` whitelist is closed, so the inventory stays at 1048 rows.
- **Research table window: the interaction and art remainder, drawn (TC-M7-04-m2b-iii /
  t_590193c0)** — `client/ResearchTableScreen.java` 460 → 1119 lines against the 927-line
  `GuiResearchTable`, built on `main` @ `be8771f0`, which already carries the m2d tag renderer
  (`fc22f7a`), so it is **reused, not re-derived** (no cross-line collision). Deleted: the
  flat colour-block cell (`fillArea` + `aspect.getColor()`) that stood in for the aspect tag.
  Added, every number read off the decompile: the inserted note's sheet family — `drawSheet`
  :452-568 (the `parchment3.png` blit at (x+94, y+8) 150x150, the hex walk centred on `(x +
  169, y + 83)` through `toPixel(9)`, the required hex's orb, the `_unknown.png` cover at
  black 0.5F, the placed tag at 1.0F and the bonus hex at 0.66F `bw`), `drawHex` :390-409
  (`hex1.png` ±8 quad at 0.25F under `glAlphaFunc(GL_GREATER, 1/255)`), `drawHexHighlight`
  :411-431 (`hex2.png` with `glBlendFunc(GL_SRC_ALPHA, GL_ONE)`), `drawLine` :433-450 (3 px at
  `glColor4f(0, 0.6, 0.8, 0.3 + sin((ticks + x)) * 0.3 + 0.3)`) over the pairs
  `checkConnections` :570-597 admits — **reusing the landed note-lane geometry (`HexUtils`,
  `HexLayout`, `ResearchNoteData`, `NotePuzzle`), not a second hex grid**; the rune clock as
  the pure `research/SheetRunes` (the 250 ms gate :458-459, the `nextInt(120) - 60` roll
  mapped by `Pixel.toHex(9)` :462, the occupied/note-hex refusal :463, `decay = lastRuneCheck
  + 15000 + nextInt(10000)` :471, the `nextInt(16)` frame :472, the
  0.5F/ramp-`progress*2`/fade-`1-progress` envelope times 0.66F :486-495, the expiry removal
  :483-484, the empty-note clear :566) with `drawRune` :599-622 (`script.png`, the 90°
  rotation under frame 16, `U = 0.0625 * rune`, the ±5 quad); the orb pair `drawOrb` :860-867
  / :869-900 (per channel `0.7 + sin((ticks + x) / 10) * 0.15 + 0.15`, green /11, blue /12;
  `ParticleEngine.PARTICLE_TEXTURE` as a 16 px quad at `U = 0.5 + (ticks % 8) / 8`, `V = 0.5`,
  spans `0.0624375`, each channel /1.8 under the colour-blind config) on the hovered hex, the
  required hex, the dragged tag and the combine plate; the two select wells at the original
  (x+3, y+99) / (x+61, y+99); the lit combine plate and the camera plate on the reference's
  gates (`RESEARCHDUPE && note.isComplete()` :254-256, the copy-cost plate on the (37, 5)
  24x24 hover :104-130); the six arm sounds (`cameraclack` 0.4F, `hhoff` 0.2F, `hhon` 0.3F,
  `write` 0.2F, `erase` 0.2F, `key` 0.3F, with the original's `1 + rand * 0.1` jitter) through
  the model's `UiSound` table; and the `isMouseButtonDown` drag state completed by
  `mouseDragged` (the original inherited it unused — additive completion, BD-149). The
  pool/bonus is read from the menu's data slots — never guessed. **Stood-in, named:** the
  `gui.png` / `gui_researchtable2.png` / `hex1.png` / `hex2.png` / `parchment3.png` /
  `script.png` / `_unknown.png` sheets, the aspect sprites and the rune grid stay overlay-only
  (D-004), so a code-only jar paints the panel tone, the aspect colour and the vanilla sparkle
  in the original's boxes; **every audio byte** — the tree ships no `sounds.json` and 0 oggs
  (`find src -name '*.ogg'` → 0), so these six sounds, like every registered Thaumcraft sound,
  are silent in code-only builds (pre-existing tree-wide, D-004); and
  `ResearchManager.completeAspect` behind the LEARN arm, which the original fires from
  `ResearchManager.java:625`/`:765`/`:799`, `ItemThaumonomicon.java:71` and
  `ScanManager.java:496`, never from the table. The sheet's own server halves (`duplicate` /
  `placeAspect` / `recalculateBonus`) stay the note card's (BD-63). New in
  `docs/BEHAVIORAL_DEVIATIONS.md`: **BD-149**. RED first: with the pre-fix screen restored
  (`git checkout be8771f0 -- client/ResearchTableScreen.java`) and the new suites kept, `test
  --tests '*ResearchTableScreenParityTest*' --tests '*SheetRunesTest*'` ran **19 tests / 2
  failed**, exit **1** — `theWindowDrawsTheOriginalSPathNotTheStandIn` and
  `theCopyPlateGateIsTheReferenceS`; `SheetRunesTest` is a new pure class and claims no RED.
  Restored, the pair runs 19 / 0. Gates on this tree: `compileJava compileTestJava` exit
  `0`; `build` exit `0` with `1273` unit tests and 0 failures;
  `runGameTestServer` exit `0` (`559` required tests); the `-Ptc.noCurios` leg
  exit `0`; `scripts/bd_ledger.py check` reports the same incumbent rows main reports
  (BD-96, BD-99…BD-133 ship 9 cells — pre-existing on main, not this card);
  `check_docs_cites.py` 107 cites / 0 stale; `build_feature_matrix.py --check` over 1049
  content rows. `ResearchTableGameTest`'s server-side contract (menu-type resolution, the
  tile-identity negatives, the slot anchors, the `dataValue(-1)` / `dataValue(DATA_COUNT)`
  boundary) is unchanged and green.


## [Unreleased]

## [0.1.0-alpha.6] - 2026-12-06

### Release summary — 0.1.0-alpha.6

The mob-campaign release. Since alpha.5 (2026-11-03, tree `7c4ebaf`) the tree
gained, in order of landing:

- **The monster roster is complete (TC-M6-06-s c1..c6).** Every registered
  thaumcraft mob ships as a 1.21.1 `Monster` with its original hitbox,
  attributes and AI body transcribed from the decompile, plus the roster's
  last two kinds: **15 spawner eggs** (one `DeferredSpawnEggItem` per mob at
  the original `addMapping` colour pairs, BD-40 dotted ids) and the **5
  `mob_spawn` biome lists** as 7 biome-modifier files on the port's own
  `thaumcraft:halloween_spawns` calendar type (BD-145..BD-148).
- **The boss family is complete (c5-1..c5-4).** The shared
  `EntityThaumcraftBoss` base (materialisation, 224.0 chase-cut, 200-tick
  rage with the 35.0F clamp), the Crimson Praetor (`cultistleader`), the
  Crimson Portal summoner (`cultistportal`, the 200-tick stage machine:
  banner wall, loot crate cadence, 32.0 scan, knight/cleric pick), the
  **Eldritch Golem repointed from stub to boss on the same id** (headless
  phase rule, charge machine, orb spend), and the Eldritch Warden (ten-goal
  table, death-to-frenzy swap, 80/20 orb seam). Rows 324/327/328/329.
- **Two product-side save-path fixes.** The pech drop-owner marker moved off
  vanilla's `minecraft:entity_data` codec (whose encode failure dropped
  filled jars on every save — 186 exceptions across 53 legs) onto a proper
  data component; the golem's carried-item/carried-bucket writes keep 1.7.10's
  null sentinel bytes and gate the encode (`saveOptional`), so an idle golem
  survives a SECOND save cycle instead of being deleted by the chunk save
  (pooled Fisher p = 0.0021 item-loss; 0/18 signature lines on tip legs).
- **The research table screen's interaction + art remainder**: the hex-sheet
  and rune family (tile-data driven), the orb pair, the six button sounds,
  drag state, and the server-side learn path (`completeAspect`).
- **The foci chain**: wands (rods/caps/capacities), focus items + casting
  mechanics, the performers head, per-focus spell bodies/combinations/upgrade
  tables, the focus pouch GUI (the 13th menu type), and the ATM10 gameplay
  battery + command-tree fix.
- **BD-17 dynamic item appearance**: per-meta sprite/tint families via
  committed itemmeta models + `custom_model_data` override mirrors (object-form
  predicates), the filled jar and thaumometer drawing their live state,
  baked element models for the traveling-trunk spawner and arcane workbench.
- **BD-58 slices 4-7**: tile-data-driven world art (jar fluid/label, crystal
  shards, mirror pane/portal TERs, table cloth, spa platform fluid) and the
  infernal furnace — buildable 3x3x3 (189 models/231 blockstate keys), one
  draw per window through five feed points, bound blaze on the plate,
  collapse-to-raw-materials on break.
- **The flake-hardening campaign**: ~30 lane fixes landed with planted
  red→green evidence (owned-cell/pad claims, tick/age coupling rules, the
  deferred-chunkgen harness gate, registration-tick measurement, sweepPad
  isolation), and the docs-cite contract (`check_docs_cites.py`) made
  mechanical — stale cites fail the build.

### Verification at this tag
Measured on this exact tree (2026-12-06, `JAVA_HOME=~/opt/jdk21`):
- `./gradlew build` exit 0 - **1380 unit tests / 0 failures / 0 errors / 2
  pre-existing skips** (XML census over build/test-results/test; the metadata
  consistency arms prove VERSION == mod_version == 0.1.0-alpha.6).
- `./gradlew runGameTestServer` exit 0 - **All 621 required tests passed**.
- `./gradlew runGameTestServer -Ptc.noCurios` exit 0 - **All 621 required
  tests passed**.
- The release jar's asset-path contract (code-only + overlay checks) was
  re-run at release-build time; the CI runs on the pushed tip are cited in the
  GitHub release notes.

### Known limitations
- **Rendered pixels are not proved in CI** — the harness is a dedicated
  server and never fires the client screen/renderer events (D-005).
- **The jar is code-only**: no original textures, sounds or models ship;
  particle/rune art is sliced at build time from the local reference tree.
  Many display strings are verbatim from the original All-Rights-Reserved
  `en_US.lang` (committed), so the artifact is free of original *binary*
  assets but not of original display strings — D-016, still open.
- Slice-4's cloth sheet + portal sprites draw missingno until the atlas
  build-time copy lands (follow-up card filed; BD-58 narrowed accordingly).
- Mob **entity renderers** are the TC-M7-03 lane (not ported); the **14 taint
  egg rows** stay `t_335be90b`'s; the **hover harness** and **focal
  manipulator** GUIs have no menu type yet (chains in flight).
- The Pech's MAGICAL biome entry selects `#neoforge:is_magical`, which
  carries no biome on this tree (BD-146); the original's four spawn-config
  toggles ship unenforced (BD-145).
- Taint restoration/conversion and essentia transport remain PARTIAL per
  `docs/compatibility-matrix.md`.

- **TC-M4-06-m (BD-58 slice 7): the formed infernal furnace burns, and a broken one collapses.** The shell metas landed as states in slice 6; the machine they build is behaviour, and it was missing. The base plate's neighbour hook now runs the 3x3x3 structure check the original ran (`BlockArcaneFurnace.java:267-287`, the scan skipping the plate's own cell and the blueprint's air cell above it — 25 of the 26 outer cells, `:268-277`), re-publishes the grid through the slice-6 publish (`:304-318`), and on the built→broken transition runs `restoreBlocks` (`:250-264`) with the original's `getItemDropped` table (`:320-328`): break a part of a built machine and the window becomes 12 nether bricks, 11 obsidian, 1 iron bar and 3 air, while a cell that is not the furnace block is left alone. The plate's placement summons the bound blaze (`:289-301`, the spa rod's `blazeMeta` pair): a Blaze at `(x+0.5, y+1.0, z+0.5)` with 6000 ticks of invisibility at amplifier 2 and 12000 ticks of fire resistance at amplifier 0, server side, gated on metadata 0 and on the cell carrying the furnace tile. **The TC-M4-06-s delta slice 6 recorded is closed by this card's decision**: the shell's nozzle-tile metas (2, 4, 5, 6, 8) feed. `TileArcaneFurnaceNozzle`'s shell branch (`:86-89`), which returned before the facing scan, is gone, so the original's multi-side feed ships — and the rate stays the per-furnace rate TC-M4-06-s measured, which is not a compromise: the draw gate is the furnace's own `speedyTime` (under 60) and every draw tops it up to 600, so the five shell tiles and the registered nozzle share ONE window and the machine draws one unit per window, not six. Two deltas are recorded, not faked: the plate tile carries `machineBuilt` (NBT `MachineBuilt`) because 4.2.3.5 built the machine in one silent pass (`WandManager.replaceArcaneFurnace :457-480`, `setBlock` flag 2, no neighbour notifications) and so its hook never saw a half-built window, while the port's player places block by block with notifications on — without the flag the hook of the first plate placed into an unfinished window reads it as a broken machine and restores materials on top of the parts being placed; and the hook reads the 3x3x3 window only while it is loaded (`Level.isLoaded` per cell, three chunks at the worst case). Probes: `ArcaneFurnaceBehaviourGameTest` (3 probes): `thebuiltmachinefeedsoneunitperwindowthroughtheplateface` (a formed 3x3x3 with a jar of FIRE on the plate's face loses exactly one unit per window with all six feed points live, not six), `abrokenpiececollapsesthemachinetotherawmaterials` (the built→broken transition rewrites the window to 12 nether bricks, 11 obsidian, 1 iron bar and 3 air — the shape `fitArcaneFurnace` writes — and leaves a non-furnace cell alone), `thebaseplatespawnstheboundblazeabovetheplate` (one blaze at the plate's `y+1.0` with 6000 ticks of invisibility at amplifier 2 and 12000 of fire resistance at amplifier 0, and the metadata-10 nozzle and a shell cell as controls summon none); `ArcaneFurnaceFaceMachineGameTest.theshellnozzletilefeedsitsfurnaceattheperfurnacerate` (the shell cell's tile aims at its jar, drains exactly one unit per window, and the draw lands on the plate's `speedyTime`); unit probe `ArcaneFurnaceLogicTest.oneDrawClosesTheWindowForEveryFeedPointOfTheMachine` (600 → 59 of decay, 541 ticks to the next draw, and the cook a fed furnace buys is the fed 80). **RED before the fix** at `cf3f3347` (the probe commit): `./gradlew runGameTestServer` **exit 1** — `4 required tests failed :(` of 152 — naming the 3 new probes + the rewritten one, and `-Ptc.noCurios runGameTestServer` **exit 1** (the same 4, `built-in fallback active` = 1). **GREEN** at `aa4feb4c`: `runGameTestServer` **exit 0** (`All 152 required tests passed`, marker 0), `-Ptc.noCurios runGameTestServer` **exit 0** (152/152, marker 1), `./gradlew --no-daemon --rerun-tasks build` **exit 0** (388 unit tests / 0 failures / 1 pre-existing skip over 52 result files). The first green run named 2 real failures and the probes are what named them: `ArcaneFurnaceStructure.rawMaterialFor` read the original's `getItemDropped` metadata table in modern variants (`meta == VARIANT_NOZZLE`, which is variant 1), so metadata 1 became iron bars and metadata 10 obsidian, and the feed probe read the tile's facing before the tick that computes it (probe order, not product).
- **TC-M4-06-m (BD-58 slice 6): the infernal furnace is buildable, and its shell's grid face rules are reachable.** 4.2.3.5's furnace is a 3x3x3: the base plate at the centre, the nozzle on one middle-layer edge, and 24 shell cells carrying metadata 1-9 (`WandManager.replaceArcaneFurnace :457-480`). The port registered only the plate and the nozzle, so the shell metas - and the 3x3 face atlas `calculateTexture` (`BlockArcaneFurnace.java:57-156`) reads for them - were unreachable. They now ship as **variants 2..10 of the same block** (`variant = metadata + 1`, D-001), and the grid is a published condition: with no wand builder, `ArcaneFurnaceStructure` takes the base plate's cell as the anchor and writes each shell cell's grid (`dx + 3*dz + 5` - the same index `(meta-1)%3 + (meta-1)/3*9` reads back at `:78-84`), vertical-run level (`calculateLevel :158-177`) and nozzle-touch side (the `add` gate `:61-63`) into its state, which is also what the original's 3x3x3 re-mark (`:304-318` did for the renderer) becomes. The original's tile map ships with it: the nozzle tile for metas 10, 2, 4, 5, 6, 8, **no tile at all** for the corner metas 1, 3, 7, 9 (the blueprint's nether brick), the plate tile for 0; the light stays 13 for plate + nozzle only (`getLightValue :179-182`), the shell is a full cube (`:193-213`) and full-support (`isSideSolid :330-332`). `scripts/build_arcanefurnace_models.py` grew the shell branch transcribed line by line (the `add=3` side, metadata 5's faces at the atlas centre, the top-of-run caps `icon[16/17/26/25]`, the four side tables) into **189 models / 231 blockstate keys**; the rule reaches icons 0-7, 9-14, 16-23, 25, 26 - icons 8 and 24 stay unreachable and unpublished. Probes: `ArcaneFurnaceShellRegistrationGameTest` (3 probes — the nine shell metas as states of the registered block with the original's tile map and light, the shipped label per variant, the self-drop per variant — with the meta domain read from `block.getStateDefinition().getProperty("variant")`, never a list in the probe), `BlockStateCoverageGameTest.arcanefurnaceshellfacesshiptheoriginalgrid`, `ArcaneFurnaceFaceMachineGameTest.thebuiltmachineshellpublishesitsgridfacesandtile`, `...onlytheregisterednozzledrawsessentiaandtheshellmetasdonot`; the 11 variants are inventoried and each drops itself with its variant (11 loot pools, `block_state` component). Delta recorded, not faked: the shell's nozzle-tile metas publish their faces and do **not** draw FIRE - the original fed a furnace from up to five sides at once, and TC-M4-06-s pins the extraction rate per furnace, so a built machine drawing from the shell would cook five times as fast. Evidence, measured on this tree: **RED before the fix** — the tree at 807db5a, whose `blockarcanefurnace` loot table carried only the plate and nozzle pools, gives `./gradlew runGameTestServer` **exit 1** (`1 required tests failed :(`) with `everyvariantdropsitselfwithitsvariant` naming variants 2..10 (metadata 1..9) as "broke into 0 items" and the other 148 passing; **GREEN** after the nine `block_state_property`-gated pools: `runGameTestServer` **exit 0** (`All 149 required tests passed`), `-Ptc.noCurios runGameTestServer` **exit 0** (149/149) and `./gradlew build` **exit 0** (387 unit tests / 0 failures / 1 pre-existing skip). The meta domain is read out of the block's own state container, never a list in the probe, and that is proven: narrowing `VARIANT` to `0..9` turns the game server **exit 1** with 4 probes red (`theshellmetasarestatesoftheregisteredblock`, `everyvariantdropsitselfwithitsvariant`, `everyblockstatecoversitsregisteredstateset`, `thebuiltmachineshellpublishesitsgridfacesandtile`), and the mutation was reverted byte-identical (md5 `1cbb015cb07089d280f054f2429262d7`).


Also entering the next build: the **eldritch realm** (TC-M6-04f-s-i, `wt/eld-int` @
`ca933c3`, merged at `6beb7f0`) — its block and item catalog, the realm's pads, 15
content rows flipped, item-model coverage **63 → 68**, and **BD-20** recorded for the
damage-type armour bypass that is not implemented at all. Gates on that merge tree:
unit **424 / 0 failures / 2 skipped**, `runGameTestServer` **All 157 required tests
passed** in both the Curios and `-Ptc.noCurios` modes, asset path contract green
(908 mapped targets, 0 missing).

**Ore drop probes assert on the stacks they own (`c81ca8a`).** The drop scans counted
every item entity in a 2-block box around the broken cell, so once the eldritch pads
changed how the harness packs probe batches, a neighbouring pad's grass seed answered
the cinnabar contract — `got 2 stacks [1 minecraft:wheat_seeds,
1 thaumcraft:blockcustomore]` — in the Curios run, while the same tree passed
`-Ptc.noCurios`. The fixture changed, not the mod. All six scan sites now assert on the
**owned** subset and name the foreign stacks in the failure message. Both axes are
proved by mutating `BlockCustomOre#getDrops`: the ore returning itself twice turns
`cinnabardropsitselfexactlyone` and `silktouchdropstheblockwithitsvariant` red, and the
ore returning one extra shard stack turns `fortunescalestheoriginalcurves` (6 stacks
against a 1..5 bound) and `infusedstonedropsitsprimalshards` (3 against 1..2) red. The
mutated file was restored byte-identically each time, sha256 against HEAD.

- **Firebat mob + the wisp's essence drop** (`TC-M6-06-s-c1`): `thaumcraft:firebat` lands as a hand-flown 1.21.1
  `Mob` - 0.5x0.9 hitbox and fire immunity, 5.0/1.0 attributes with the devil 15.0 and the summoned
  `(devil ? 3 : 2) + damBonus`, the five bat flags as bits of one byte under the original `BatFlags`/`damBonus`
  save keys, an empty goal selector with the original's own target provider and melee body driven from
  `customServerAiStep`, the fire/magic damage refusal, and the hanging/flight/explosion/vampire/spawn-light
  bodies. `EntityWisp.dropCustomDeathLoot` ships the original's `func_70628_a`: one wisp-essence stack carrying
  2 units of the wisp's own aspect, gated on the stored type resolving - and the wisp's eerie-biome pool is
  repaired to the original's `Aspect.<X>.getTag()` values, which is what makes that gate fire. Gate: 416 unit
  tests / 0 failures / 1 skipped, 127/127 game tests with and without Curios. `BD-21` records the firebat's
  unmeasurable vanilla drop roll and the deliberately unwired 1.7.10 `isNoAi` hook.
**Taint — the Ethereal Bloom's cleansing disc (TC-M5-04-s-b2).** The disc
acceptance probe shipped on `wt/taint-b1` reported that 4 of the 16 biome
palette cells under the bloom never cleansed (`MISSING=[2_0, 2_1, 2_2, 2_3]`).
That was the probe's own fixture, not the mod. `RandomSource.create(long)` is
`java.util.Random`, whose LCG amplifies a seed difference of one by only
`0x5DEECE66D` ≈ 2.3e10 inside a 2^48 state, so its **first** `nextInt(8)` moves
about once every 1400 consecutive seeds. Over the seeds 1..2500 that first draw
took four values (4, 5, 6, 7); the bloom draws x's pair first, so the roll
stream spanned x offsets −3..+7 and **never** −5..−7. 69 of the 225 offsets of
the scan box were never drawn, and the cells that received zero rolls were
exactly the four reported ones. The biome write path was cleared by
measurement: 41/41 single-column writes answer for their own column's 4-block
footprint, the paint taints 625/625 columns, and every disc cell that received
a roll fired exactly once.

- `rollSeed` spreads seeds by the golden-ratio constant, and the disc probe now
  also sweeps **every offset of the scan box exactly once** with a scripted
  `RandomSource` on a fresh paint: "the disc is cleansed" no longer depends on
  which offsets a seed sequence happens to draw. The scripted queue is supplied
  x-pair-then-z-pair, which pins the original's draw order.
- `cellKeyOf` now returns the palette cell's full identity (chunk coord +
  index). The index `(coord >> 2) & 3` repeats every chunk and the probe paints
  ±12 columns = two chunks, so an index-only key merged two different cells and
  made the "missing cell" reading ambiguous.
- "Never cleanses beyond the disc" is stated at cell granularity, the
  definition the code already used (`dx > 3 || dz > 3`): a 4×4 cell spans
  columns at |offset| ≥ 8 as its own BD-15 footprint, so a column filter at
  |offset| ≥ 8 would flag a correct cleanse.
- New mutation guard `TaintCleansingRollCoverageTest` (unit, ~50 ms, no world):
  the roll stream must span ±7 on both axes, every disc cell of every bloom
  alignment must receive rolls, and the x band −7..−5 must be drawn. Revert the
  seed spread → 3 of 4 red (`expected: <-7> but was: <-3>`); a fourth test
  pins the `java.util.Random` degeneracy itself.
- Gates on this branch: unit **386 / 0 failures / 1 pre-existing skip**;
  required game tests **All 115 passed** (111 inherited from the taint slice +
  3 cleansing probes + 1 write-location probe). No new behavioral deviation:
  the 4×4-block biome footprint is already BD-15, and the original's
  byte-per-column write shares no palette cell.
- **Thaumatorium window draws its real glyphs (TC-M7-04-m2e)**: the thaumatorium's display is no longer flat geometry. `client/ScreenPanel.drawSheet` is the new seam — it asks the resource provider for an original 1.7.10 GUI sheet, blits one rectangle of it through `GuiGraphics.blit` under `setColor` (the modern `glColor4f`) and **returns whether the bytes were there**, so the asset-overlay build draws the original texels and the code-only jar CI builds takes the documented flat stand-in: no missing-texture quad, no invented art (D-004). `client/ContainerLayout` names the sheet (`TAU_SHEET` = `thaumcraft:textures/gui/gui_thaumatorium.png`, the identity `ARR-overlay` row of `docs/asset-mapping.csv`) and every cell this window blits, transcribed from `GuiThaumatorium.java:57-160`: panel `(0,0,176,166)`, prev/next arrows `(176|192,16)`/`(176|192,24)` 16x8, aspect pager `(176|192,32)`/`(184|200,32)` 8x16, essentia bar background `(176,8)` 14x6, bar fill `(176,0)` `i1`x4 tinted by the aspect's colour, queue box `(176,56)` 24x24 and the 48x48 highlight `(176,96)`. The bar cells were then **measured on the sheet itself**: the alpha-opaque run at `(176,0)` is exactly 12x4 and at `(176,8)` exactly 14x6, so the fill scale is the cell's width — the source's uncapped `(int)(have/need*12)` (5 of a needed 4 = 15) read raw texture coordinates, while a 1.21.1 blit samples a sprite's region, so the drawn strip saturates at the 12-texel cell and the empty bar is skipped (`thaumatoriumBarFillDrawn`, pinned by the unit test). The six tags go through `client/AspectTagRenderer.drawTag` (t_9135351b) at the original's `(40 + 16p, 40)` with the recipe's amount as the tag's amount. Two claims in this card's brief did not survive the source, and the port follows the source: the thaumatorium's tags **do not pulse** — `GuiThaumatorium.java:167-168` calls the six-argument `drawTag`, which forwards `alpha = 1.0F` (`UtilsFX.java:802-804`); the `0.5 + sin((ticks + i*10)/2)*0.2 - 0.2` curve is `GuiArcaneWorkbench.java:57` and stays in that window — and the 48x48 highlight is **opaque**, because the source assigns its alpha *between* the two blits (`GuiThaumatorium.java:104-120`), so only the 24x24 box carries the sine. Making the tag drawable also needed data the menu never carried: `drawTag` binds `aspect.getImage()`, and an RGB int cannot name a file, so `menus/ThaumatoriumMenu`'s display channel grew from six (colour, needed, stored) triples to six **(colour, needed, stored, aspect-index)** columns — 32 data slots, the index being the aspect's position in `Aspect#values()` (declaration order, the same number on server and client), `-1` for an empty column, out-of-range resolving to `null` so an unknown aspect draws nothing rather than throwing. Gates: 418 unit tests / 0 failures / 1 pre-existing skip (`ContainerLayoutTest` 31 methods — the UV transcription and the CSV-row/path pin are new), `build` green, `runGameTestServer` **132/132 required** in both the Curios and `-Ptc.noCurios` configurations, the new probe being `theAspectDisplayCarriesTheAspectItself`. BD-19's glyph cell is now **RESOLVED for the overlay build** (TEMPORARY/art in the code-only jar) and BD-18 records that this window's tags ride the same renderer. Not proved: **rendered pixels** — the game-test harness is a dedicated server and never fires `RegisterMenuScreensEvent`, so the evidence is the renderer's probes, the geometry assertions and the pinned identity channel, not a screenshot.
- **Thaumatorium window (TC-M7-04-m2c)**: `thaumcraft:gui_thaumatorium` (gui_id 3) opens its real window — `menus/ThaumatoriumMenu` + `client/ThaumatoriumScreen` on the original's 176x166 default panel, hosted by the new `blockMetalDevice` meta-10/11 tiles (`tiles/TileThaumatorium` with the catalyst slot, essentia buffer and craft queue on the original's persistence keys; `tiles/TileThaumatoriumTop` whose use seam opens the base's menu at the base position). The window is what the original was: a **crucible-recipe queue** — the (48,16) catalyst, the (112,16) output box toggling the queue with the raw list index as the window button, the original's **no-cap server rule** (the `maxRecipes` cap gates the screen hitbox from synced data, exactly where the 1.7.10 client enforced it), `refreshIndex` jumping to the queued recipe on list-size change, the queued recipe staying listed when its catalyst is gone, page arrows and the >6-aspect pager, the `size/max` counter at (136,33) 0.5 scale, the queue box pulsing `0.6 + sin(t/5)*0.4 + 0.4`, the grey output tint pulsing `0.3 + sin(t/4)*0.3 + 0.3`, the essentia bars with the original's uncapped `(int)(have/need*12.0F)` fill, and `hhon`/`cameraclack` at 0.3/0.4. The list, page state, queue state and six (colour, needed, stored) triples reach the client as 26 data slots and the current recipe's output rides in a hidden `isActive() == false` slot, because 1.21.1 hands a screen only its menu. 6 `ThaumatoriumGameTest` probes (tiles + menu provider, anchors, no-cap toggle and synced display, the queued-listing quirk + refreshIndex + cap gate, the base `maxRecipes` cap and comparator gradient, persistence round-trip on 1.21.1's real load path — where the block entity has no level yet — including the drops the original's registry lookup produced). BD-19 records the title-key fix (the original titled this window "Alchemy Furnace"), the flat-geometry stand-ins, the queue's id-string + stored-cost form (1.21.1's `loadWithComponents` runs before the level exists, so the original's load-time recipe-registry rebuild is impossible), the vanilla comparator rule and the deliberately-absent machine tick (the TileThaumatorium machine row stays `not_started`). Not proved: rendered pixels.
- **Aspect tag renderer — `UtilsFX.drawTag` ported (TC-M7-04-m2d)**: `client/AspectTagRenderer` reproduces the method every original aspect tag went through (`UtilsFX.java:814-897`) — the 16x16 tag quad bound to `Aspect.getImage()` and tinted by `glColor4f(colour, alpha)` (the `bw` variant's `0.1, 0.1, 0.1, 0.8` included), the amount glyph at 0.5 scale in `16777215` with the original's `32 - width + x*2` literals, the bonus glyph with `8 - width/2 + x*2` / `15 - fontHeight + y*2`, and the bonus sparkle stepping the `particles.png` cell grid at `16 * (age % 16)`, v = 80. Both stand-in call sites now go through it: the arcane workbench's six tags on their hexagon (price as the amount, the original's sine pulse with its short-wand alpha clamp as the alpha) and the deconstruction table's `(64,48)` box, which also gains the revealed aspect as `DeconstructionTableMenu.DATA_ASPECT` so its icon is no longer empty (BD-17); the `(64,48)` click is gated on that synced aspect, so an empty box sends no no-op packet, and the server-side gate stays the authority. Geometry, alpha and text constants live in `client/ContainerLayout` so they unit-test. The sprite is a runtime resource probe (cached, the original's `getTextureSize` pattern): with the asset overlay the real `textures/aspects/<tag>.png` is tinted and drawn, and in the code-only jar the tag fills the original's box with the aspect's own colour at the original's alpha — the geometry and the animation, no invented art (D-004). BD-18 records what stays open: the art bytes are overlay-only, the greyed craft-output preview needs the unsynced result item, and the ported method carries three render-state deltas (`glAlphaFunc(GL_GREATER, 1/255)` vs the shader's `a < 0.1` discard; the ±1 outline pass vs vanilla's drop shadow; the original's additive `glBlendFunc(GL_SRC_ALPHA, GL_ONE)` compositing vs the platform's translucent GUI path). 415 unit tests / 0 failures / 1 pre-existing skip; game tests 125/125 required in both the Curios and no-Curios configurations. Not proved: rendered pixels — that needs the ATM10 client.
- **Research table menu: persistence + slot contract proven (TC-M7-04-m2b-ii)**: the menu half of t_5caddd7d's split gets its server-side round-trip under test. Three new `ResearchTableGameTest` probes: the tile's `saveWithFullMetadata` → `BlockEntity.loadStatic` cycle (item entries routed by the original's `Slot` byte, its 2-entry read cap and byte-range filter reproduced, `bonusAspects` saving as one `{tag}` per positive aspect keyed by the **registry tag**, and the pool surviving as a *set* because the original's read merges +1 per entry — the original's own collapse rule, pinned); the **container contract across the reload**, anchored on the registered `thaumcraft:gui_research_table` menu type (the same registered type, the same slot count and the original's slot anchors, the scribing stack read back out of the tag in the same container slot at full damage, the out-of-ink flag and the synced rows on a tile the chunk really loaded, the bonus column read from the **saved** pool with the live pool wiped); and the original's load filters run on a hand-built save tag. The probes caught a shipped defect: the tile wrote `aspect.getName()` (`"Aer"`) under the bonus tag while its load resolves that string as a registry id — a capital is not a legal path character — so every research table with a non-empty bonus pool unloaded as a `ResourceLocationException`; the write is now the original's `aspect.getTag()` (`TileResearchTable.java:88`). Red-before-green is the menu type id: renamed, the contract probe fails, `runGameTestServer` exits 1 with the `required tests passed` line absent; restored, the suite is **133/133 required** in both the Curios and `-Ptc.noCurios` configurations (130 before this split), `build` green. Screen rendering stays on the sibling card; rendered pixels stay unproved by CI, as on every GUI card.
- **Research table window (TC-M7-04-m2b)**: `thaumcraft:gui_research_table` (gui_id 10) becomes the port's second authored menu+screen pair — `menus/ResearchTableMenu`, `client/ResearchTableScreen`, and the research base tile `tiles/TileResearchTable` (`tileresearchtable`; the `blockTable` research variants now wire it and it is the `MenuProvider`). Every figure is measured off `GuiResearchTable`/`ContainerResearchTable`: the 255x255 panel, scribing (14,10) / note (70,10) slots, the discovered-aspect grid at (10,40) on a 16 px pitch 25-per-page (stride 5, last page `(count-20)/5`), the combine plate (35,139) behind the original's 200 ms cooldown, the page rails, clear boxes, camera plate and hex drop targets, and the two-line out-of-ink notice centred on (157,84) under the original's lang keys. Behaviour is ported, not invented: the tile's 10-slot layout and NBT keys, the 3x3 duplicate grid with the RESEARCHER1/RESEARCHDUPE gates and the one-of-every-component cost, the taint-bottle ink refill, and the whole combine rule (`PacketAspectCombinationToServer.onMessage:71-126`) — RESEARCHER1/2 gates, player-pool payment, discovery bonus, table bonus pool — arriving as `AspectCombinationToServerPayload` and paid through the TC-M3-02 knowledge API. Display state rides 148 data slots (4 flags + 3 per registered aspect). 413 unit tests / 0 failures / 1 pre-existing skip; game tests 130/130 required in both the Curios and `-Ptc.noCurios` configurations. BD-19: the note lane and the scribing lane are documented refusals (`thaumcraft:itemresearchnotes` is not registered and no port item implements `IScribeTools`, so both machine slots refuse every stack, and `duplicate`/`placeAspect`/`recalculateBonus` are logged refusals until the note card lands); the grid draws flat squares in each aspect's own colour with its amount as text until `UtilsFX.drawTag` lands (t_9135351b); the sheet is overlay-only (BD-17, D-004). Not proved: rendered pixels, which need a real client.

- **Arcane workbench window (TC-M7-04-m2)**: `thaumcraft:gui_arcane_workbench` (gui_id 13) gets the port's first menu type authored for a gui id that had none — `menus/ArcaneWorkbenchMenu` (a `BlockMenu` over the workbench tile, with 14 data slots carrying the vis prices, charges, shortage and match) and `client/ArcaneWorkbenchScreen`, registered through the same client-only mod-bus seam. Geometry is the original's, measured off `GuiArcaneWorkbench`/`ContainerArcaneWorkbench`: a 190x234 panel, the 3x3 on a **24 px** pitch at (40,40), the result at (160,64), the wand at (160,24), the player grid at (16,151), the "Insufficient vis" notice at translate (168,46) 0.5 scale in `0xEE000E`, the six vis tags on their hexagon pulsing at the original's alpha formula, and the blocked-result grey at its 0.66 alpha. Behaviour is ported, not invented: the `SlotLimitedByWand` gate, `transferStackInSlot` shift-click routing at `Menu#quickMoveStack`, the original's **second** vis charge on take and the one-per-cell grid spend (the vanilla CraftingManager step, the vis refund branch, `firePlayerCraftingEvent` and the achievement/stat hooks stay out, as TC-M4-03-s recorded). 409 unit tests / 0 failures / 1 pre-existing skip; game tests 122/122 required in both the Curios and no-Curios configurations. BD-17/BD-18: the panel is vanilla art at the original coordinates and the vis tags are flat squares in the primal's own colour until the `UtilsFX.drawTag` renderer lands (t_9135351b); the greyed preview of the craft output is not drawn because that item is not synced. Not proved: rendered pixels, which need a real client.
- **GUI screen state + layout gaps (TC-M7-04-m4)**: the four client-visible gaps the GUI slice left open are closed. `DeconstructionTableMenu` syncs the revealed aspect in menu data slot 1 (registry id + 1, 0 = none) and `DeconstructionTableScreen` paints it in the framed `(64,48)` tag with a 0.5x name; `SpaMenu` syncs the tank fluid (registry id + 1, amount, capacity) and the mix flag in data slots 0..3 and `SpaScreen` draws the original's bottom-up 48 px-scaled column at `(107,15)` and the 8x8 mix indicator at `(89,35)` (filled on / framed off) inside the original's two tooltip boxes; `MagicBoxMenu` rebinds the original's 3-row x 9-slot pages (`bindBoxInventory(row)` semantics) behind prev/next menu buttons 2/3 with a synced page counter and an arrow widget in the title band; `TrunkScreen` draws the stay control at the original's `(112,0)` inclusive-edge box from the synced `DATA_STAY` flag, with the two mode texts in `en_us.json`. 4 game probes assert every synced value (3 furniture + 1 trunk stay toggle over a stay-capable `TrunkHost` fake); `ContainerLayoutTest` 14->19 and `MenuTypeScreenCoverageTest` 8->12 tests. 410 unit tests / 0 failures / 1 pre-existing skip; game tests 120/120 in both the Curios and no-Curios configurations. BD-17's state-sync half is CLOSED; the original sheet art stays overlay-only (D-004).
- **Device machine GUIs (TC-M7-04-m1)**: the alchemical furnace (original gui_id 9) and the arcane bore (gui_id 15) get real menu types + screens for the first time — `AlchemyFurnaceMenu`/`ArcaneBoreMenu` hosted by their tiles (`Container` + `MenuProvider`), `AlchemyFurnaceScreen`/`ArcaneBoreScreen` paired on the mod bus in the same commit the coverage test guards, original slot coordinates ((80,8)/(80,48); (26,18)/(74,18) on the short 59/117 grid), the 9x46 cook rail and the bore's four readout values synced through menu data slots and proven by `DeviceGuisGameTest` (3 probes) through the real `ContainerData`; the nozzle opens no window exactly as original meta 10 had none. `gui_crucible` **closes on absence**: the 1.7.10 crucible ships no GUI — no `GuiCrucible` in the 18-class reference `client/gui/`, no crucible `openGui` site — proved by `CrucibleGuiParityTest` (4 assertions) against the reference tree and in the field (BD-20). Undrawn-for-lack-of-sync gauges/rows are BD-18 (furnace fire column, vis tank) and BD-19 (bore broken-pickaxe icon, unregistered focus item). 410 unit tests / 0 failures / 1 pre-existing skip; game tests 119/119 in both the Curios and no-Curios configurations.
- **Focus pouch GUI (TC-M7-04-m3)**: `gui_focus_pouch` (original gui_id 5) is now a live window — `menus/FocusPouchMenu` + `client/FocusPouchScreen`, opened by right-clicking the pouch. The menu reproduces `ContainerFocusPouch`: 18 focus-only slots in the 6x3 grid at `(37 + i%6*18, 51 + i/6*18)` over the `thaumcraft:focus_pouch_contents` component, the player grid at the pouch's own `151`/`209` rows, the grid seeded on open and flushed back on close (`removed` = `onContainerClosed`), and the carrier-slot fence as one `Slot#mayPickup` override; the screen draws the original's own **175x232** panel with the vanilla player piece cropped to it, and the original's client-side "close when the pouch leaves the slot" rule is server-authoritative `stillValid` (BD-53). The menu type lands in `CatalogFoci` and the screen in the `ModClientScreens` mod-bus seam, so `MenuTypeScreenCoverageTest` keeps menu and screen together. `FocusPouchLayoutTest` 6 tests / 40 assertions + `FocusPouchMenuGameTest` 3 probes / 42 assertions; 443 unit tests / 0 failures; game tests **132/132 required** in both the Curios and `-Ptc.noCurios` configurations (129 on the branch under this slice + these 3 probes).
- **GUI parity (TC-M7-04-s)**: every registered `MenuType` now has an authored client screen — `HandMirrorScreen`, `DeconstructionTableScreen` (46 px break bar + the original's `(64,48)` collect hitbox), `MagicBoxScreen`, `SpaScreen` (tank frame + the original's `(89,35)` mix hitbox) — alongside cr1's `TrunkScreen`, all client-only and registered through the mod-bus `RegisterMenuScreensEvent`. Shared geometry lives in `client/ContainerLayout`/`client/ScreenPanel`, pinned by 14 assertions cross-checked against cr1; backgrounds are vanilla because the original sheets are overlay-only (BD-17). 401 unit tests / 0 failures / 1 pre-existing skip; game tests 116/116 in both the Curios and no-Curios configurations.
Work heading for `0.1.0-alpha.5`, gated per merge on `main`.
- **BD-58 slices 2-3: the appearance the original recomputed per frame is now a block state.** 4.2.3.5 chose these looks from live tile data inside render hooks 1.21.1 does not have: the growth/fertility lamp's lit face pair and its light level (`BlockMetalDevice.java:117-155`, `:792-815` — 15 charged / 8 uncharged), the levitator's `animatedglow` shell while the tile is unpowered (`BlockLifterRenderer.java:50-89`, bottom face tinted `BlockCustomOreItem.colors[4]`, sides `0xDD11FF`), and the candle's colour, which was never in the sprite at all (`BlockCandle.java:76-78` → `Utils.colors[meta]`, 16 colours at `Utils.java:50-52`). The tiles now publish the original's condition into a block state property (`DeviceDynamicState`, D-023): `blockmetaldevice` ships 30 state keys with `blockmetaldevice_v8_lit`/`_v13_lit` for the charged lamps, `blocklifter` ships 2 keys and the unpowered one names the new `blocklifter_lifter_glow` shell, and the candle stem carries `tintindex 0` on all six faces, resolved by `DeviceBlockColors` from the state's `variant` for the block and from the stack's variant carrier for the item — the item frame has no `Level`, which is why the item path is a second handler and not a fallback. Registering colour handlers needs `bus = EventBusSubscriber.Bus.MOD`; FML's default is the game bus, and the pre-existing `OreBlockColors` subscriber sat there silently untinted everything — a source-text probe now fails on that omission. Probes: `BlockStateCoverageGameTest.dynamicAppearanceShipsAsDistinctStateModels`, `DynamicBlockAppearanceGameTest` (3), `DeviceTintRegistrationTest` (6) — RED at `0ae4f7b` (build exit 1 / 6 unit failures, game tests exit 1 / 4 failures), GREEN (build exit 0, 387 unit / 0 failures; runGameTestServer exit 0, 139/139; -Ptc.noCurios exit 0, 139/139; mutation proof exit 1).
- **SPINE-4 blockstate + block model coverage: the placed block is the asset that was
  missing.** At `407a572` the shipped jar carried **1** blockstate
  (`blockstates/blockcustomore.json`); 28 of the 29 shipped blocks rendered the
  missing-model cube in world, and their items drew the block's flat icon. This card
  commits **28 blockstates + 158 `models/block/*.json`** (all port-authored, D-004) covering
  29 blocks and **542 registered states**, with the sprite and the geometry taken from the
  original's own draw code: `BlockCosmeticSolid.getIcon` per meta (`BlockCosmeticSolid.java:79-107`),
  the infusion-matrix pedestal/wand-pedestal/focus box stacks
  (`BlockStoneDeviceRenderer.java:269-330`), the lamp, grate and brainbox boxes
  (`BlockMetalDeviceRenderer.java:115-200`), the arcane-ear bell icons
  (`BlockWoodenDevice.java:121-125`), the pressure-plate heights (`BlockWoodenDevice.java:222-227`),
  the ceiling-hung manapod stems for all 8 growth stages (`BlockManaPod.java:54-100`), the
  jar, crate, urn, candle, mirror and door art each class registers. 88 rows of
  `docs/asset-mapping.csv` are annotated with the models that consume them; **0 rows had to
  move UNUSED → published** — every sprite these models name was already a published overlay
  path, so a code-only jar resolves them all to the placeholder by design (D-004). 23
  block-item models move from `minecraft:item/generated` to the **3D `thaumcraft:block/<id>`**
  form. Five new `BlockStateCoverageGameTest` probes derive their expected set from the live
  block registry (`BuiltInRegistries.BLOCK` via `ModCreativeTabs.isShippedCatalogBlock`,
  fixture scaffolding excluded): a blockstate per shipped block, the converse (0 dead
  blockstates), the variant-key set equals the registered state set (an illegal property key
  is the 1.21.1 form of a silently dropped state), every chain resolves with explicit
  namespaces, and every chain sprite is published when an overlay is installed. RED → GREEN:
  `runGameTestServer` exit 1 at `407a572` with the probe committed and the assets absent
  ("28 of 29 registered thaumcraft blocks have no /assets/thaumcraft/blockstates/<id>.json —
  they render the missing-model cube in world"), exit 0 with 135/135 required tests after
  (130 baseline + 5 new); `-Ptc.noCurios` and `./gradlew build` quoted in the card. What a
  static model cannot express — the alchemical furnace's 27-icon `calculateTexture` face
  machine, the lit/charged lamp swaps, the candle's 16-colour `getBlockColor` tint, the
  jar/crystal/table/armature TileEntityRenderer art — is recorded as **BD-58**, not claimed.

- **Enchantments `Repair` and `Haste` are registered** (`TC-M6-05-s-e1c`): the two shipped infusion
  rows `recipe.201.infusion_enchantment.json` / `recipe.202.infusion_enchantment.json` named
  `thaumcraft:ench_repair` and `thaumcraft:ench_haste` with nothing behind those ids, so both rows
  loaded and resolved no enchantment holder — they could never match a pedestal. 1.21.1 keeps
  enchantments in the **datapack** registry `minecraft:enchantment`, so registration is two JSON
  payloads under `data/thaumcraft/enchantment/` plus their `enchantment.thaumcraft.*` labels (the
  original 4.2.3.5 wording: Repair, Haste) and a `ResourceKey` pair on `ModEnchantments` (an id
  holder, deliberately not a `DeferredRegister` — that registry is not in `BuiltInRegistries`, so a
  deferred register for it silently never populates). Gates: `EnchantmentRegistrationGameTest`
  asserts both ids in the live registry, both labels shipped, and both recipe rows resolving a holder;
  `EnchantmentIdsTest` pins the payload path/id, the codec shape, and that no infusion row names a
  thaumcraft enchantment outside the pair. `InfusionAltarGameTest` had pinned the old behaviour as an
  invariant (the 2 rows load and resolve **no** holder); that assertion is flipped to resolvable. **Registration only**: neither payload carries an
  `enchantment_effects` component, so Repair does not mend and Haste does not speed anything up —
  the effect bodies are the next slice (`TC-M6-05-s-e2`).

- **First authored container screen** (`TC-M7-04-s-cr1`): `TrunkScreen` extends 1.21.1
  `AbstractContainerScreen`; `ModClientScreens` registers it on the mod bus through
  `RegisterMenuScreensEvent`, client-only, bound to the trunk menu type. Gate: 372 unit
  tests / 0 failures, 103/103 game tests with and without Curios. This is **1 of N**
  screens: the mod ships menu types with no screen today, and the board's premise that
  screens exist in the wip tree is measured false (0 screen classes in `src`, 0 in
  `wip-salvage`), so the rest are authoring work, not porting.

- **BD-58 slice 1: the alchemical furnace's 27-icon face machine reads off the block state (t_fd5265f3).** 4.2.3.5 picks a furnace face from live data — `BlockArcaneFurnace.java:43-49` registers 27 icons `furnace<N>` skipping 8 and 24, `calculateTexture` (`:57-156`) chooses one from the metadata, from the vertical-run level `calculateLevel` (`:158-177`) answers and from whether a partner half touches a side (`:61-63`), and `BlockArcaneFurnaceRenderer.java:16-59` draws what 1.7.10 cannot express as metadata: the base plate's lava cube (`overrideBlockTexture = Blocks.lava`, `:19-21`) behind a fire pass, and the nozzle's body plus three art quads — `furnace13`, `furnace15` and a 24/16-tall flame at 0.625 / 0.8 / 0.9 blocks into the plate's cell — on the side the west / east / north / else-+Z branch picks (`:26-56`). Per D-023 the two live inputs became published block-state properties: `stack` (0 standalone / 18 top of a run / 9 mid of a run) and `attached` (the side the partner half touches), written by `TileArcaneFurnace.publishAppearance()` and `TileArcaneFurnaceNozzle.publishAppearance()` through the same `DeviceDynamicState.publishState` helper the lamps use, with no neighbour scan and no write in the tick. `blockarcanefurnace` now has 42 keys (2 variants x 3 run levels x 7 attach sides) over 9 port-authored models generated by `scripts/build_arcanefurnace_models.py` from the renderer's numbers: the plate's `blockarcanefurnace_v0_lit` names the 1.21.1 sprites the original read (`minecraft:block/lava_still` + `minecraft:block/fire_0` — 1.21.1 has no `block/lava.png`), and the nozzle models carry the art quads at x−0.625 / x−0.8 / x−0.9 and swap their side faces from `furnace7` to `furnace6` at the mid of a run. Two deltas are recorded rather than faked: the shell metas 1-9 are not registered (TC-M4-06-m) so their face rules stay unreachable, and the nozzle's top and bottom faces name `furnace7` where the original's answer for metadata 10 is `icon[27]` on a 27-slot array — an out-of-range read with no legitimate sprite behind it. Proven by `BlockStateCoverageGameTest.arcanefurnaceFaceshiptheoriginalsfacemachine` (the shipped JSON against the face table, every registered state), `ArcaneFurnaceFaceTable` and 3 `ArcaneFurnaceFaceMachineGameTest` tile probes. **RED at `c662ee6`: `runGameTestServer` exit 1 (5 of 143 required tests failed) and `-Ptc.noCurios` exit 1, `./gradlew build` exit 0 (387 unit tests).** **GREEN: build exit 0 (387 unit tests / 1 skipped), `runGameTestServer` exit 0 (All 143 required tests passed), `-Ptc.noCurios` exit 0; mutation proof: repointing the mid-of-run nozzle side sprite at `furnace7` → exit 1, reverted byte-identical.**


- **CI green for the first time since the FX merge** (`t_028f9bf8`): every branch was
  red from 2026-10-29 on `:sliceOriginalParticleSprites` — the build-time slicer indexes
  16px cells of the 256x256 `textures/misc/particles.png`, while the CI asset fixture
  wrote 1x1 placeholder PNGs, so the build job's overlay-jar step failed in ~1s with
  `(x + width) is outside of Raster` (main runs 40938034742 / 41145956204 / 41146088447).
  The fixture now writes that one sheet at its real size — every other placeholder stays
  1x1 — and the slicer states the sheet-size contract in its own failure message. Gate:
  CI run 41452841483 (jobs build / game-test-no-curios / runServer) on the code tip
  `79eb001`; locally 379 unit tests / 0 failures / 1 skipped and 116/116 game tests with
  and without Curios.

## [0.1.0-alpha.4] - 2026-10-28

Fourth pre-release. Still deliberately a pre-release, not playable end-to-end:
wands and foci, all GUI screens, the Thaumonomicon, essentia transport, taint,
enchantment registration, armor, entities, particles and item models remain
unimplemented. Per-system status: `docs/FEATURE_MATRIX.md`; deviations:
`docs/BEHAVIORAL_DEVIATIONS.md`.

**Artifact policy:** the jar attached to this release is **code-only** — no
original Thaumcraft textures, sounds, models or language files. Original assets
are All Rights Reserved and are never redistributed; local builds overlay the
user's own extracted assets (D-004).

**Known limitations, stated accurately.** The alpha.3 notes attributed missing
in-game textures to the code-only artifact policy. That explanation was
incomplete and is corrected here: even an **asset-included** build renders
blocks magenta, because the overlay copies the original 1.7.10 layout
(`textures/blocks/`) while 1.21.1 resolves `textures/block/` (singular). The
path remap is tracked as `TC-M7-01-s-a` and is **not** in this build. The
companion localization defect **is** fixed (see Added).

**Counts in this section, measured on the released tree rather than copied
forward.** Unit tests **368** (0 failures, 1 skipped); required game tests
**103/103**, and the same 103/103 in the no-Curios configuration. The alpha.3
notes' 317 unit / 89 game figures are superseded. `en_us.json` ships **241
keys** — not the 128 the localization card recorded as its own delta, nor 107
alone from the per-variant-names card; those are per-card contributions to the
same file.

**Licensing flag, stated rather than implied.** Of those 241 shipped values,
**231 appear verbatim in the original 4.2.3.5 `en_US.lang`**, which is All
Rights Reserved; only 10 are authored for port-created ids. D-004 says original
assets are never committed or redistributed, and this file is both committed to
the public repository and included in the code-only jar. It was not generated at
build time as its card specified. Recorded as **D-016** with the options; the
exposure predates this release (the commits are already public), so publishing
this jar adds no new copy, but the posture needs an explicit decision.

### Added
- **Essentia extraction and storage** (TC-M4-06-s, merged by TC-M4-06-p,
  `42d94ae`; gates re-measured on the merged tree at `22ba516`): the arcane
  furnace, essentia jars and phials as running content, with 8 game probes
  green — including the void-jar variant and the arcane furnace's self-drop via
  its block loot table. Measured on the merged tree: **103/103 game tests** and
  **368 unit tests**.
- **Localization — `assets/thaumcraft/lang/en_us.json`** (TC-LOC-s, card
  `t_a2a74726`): 128 keys ship for the first time, so the mod's identifiers
  resolve to real words in-game — 27 block display names, 15 item names, 58
  per-meta names across the 9 multi-meta item families (shards, dusts, ingots,
  nuggets, patches, capsules, vials, blocks), 9 container/screen titles
  (`container.thaumcraft.*`, covering the menu types the alpha.3 notes listed
  as "menus with no screens yet"), 1 entity name (`thaumcraft:efrite`), and 15
  tooltip and wand-action strings. 118 keys are verbatim from the original
  4.2.3.5 `en_US.lang`, 2 come from `docs/content-mapping.csv`, and 8 are
  authored for port-created ids (`container.thaumcraft:purifier`,
  `container.thaumcraft:Thaumonomicon`, `item.thaumcraft.thaumium_grapple`,
  `item.thaumcraft.primal_orb`, `item.thaumcraft.creation_pearl`, 2
  `item_category.thaumcraft.*` tab labels, `thaumcraft.slot.mirror_slot`) —
  all declared in a whitelist in the new `LocalizationGameTest`, alongside
  `LocalizationFileTest` (7 unit tests) and a 128-key static audit written to
  `build/lang-audit.txt`. No legacy `§` colour codes. Closes the
  "Thaumcraft identifiers are not localized" known limitation; item groups
  (tabs) and enchantment/mob-effect names remain open on their own cards.
- **Crucible core and gated data** (TC-M4-05-s, card `t_95373ba3`): the
  alchemy crucible now exists as a running block entity — `thaumcraft:tilecrucible`
  with `TileCrucible` + `CrucibleStateMachine`, the `thaumcraft:crucible`
  recipe type and serializer pair in `CatalogCrucible`, one wiring line in
  `ModRegistration.init`, 9 ore-dictionary item tags, and 54 crucible recipe
  files (48 `recipe.N.crucible` rows plus `recipe.0.crucible` expanded to its
  6 rarity variants). Every row carries a `neoforge:item_exists` gate, 22 use
  the registered `{"type": "neoforge:components", ...}` ingredient form, and
  none use the bare form the alpha.3 notes flagged as loading-unsafe (D-015) —
  0 JSON parse failures, and the game-test server boots with no `thaumcraft`
  ERROR line across 1404 loaded recipes. Behaviour is now **proven** by
  TC-M4-05-p (`t_5fa2e0bb`, merge `28fa0fd`): three game probes run in the
  build — the recipe type, serializer and `thaumcraft:tilecrucible` resolve;
  a real-world crucible reaches ignition in 151 ticks and crafts
  `itemshard` meta 6; and the data invariant counts **54 row files, 30
  passing their `neoforge:item_exists` gate and live in the `RecipeManager`,
  24 gated out, 30 resolving**. Gate run on the merged tree: 94/94 game tests
  and 94/94 without Curios. `gui_crucible` remains TC-M7-04 and
  tubes/transport TC-M4-07.
- **Per-variant mega-block display names** (TC-M7-01b, `t_f40bbc0d`, merge
  `5fc5051`): the 10 multi-variant mega-blocks (stone/wooden/metal devices,
  cosmetics, crystals, candles, tables, `blockairy`, custom ores) and their
  slabs now resolve their own label per variant instead of rendering the
  meta-0 name for every variant — 1.21.1 has no per-state block display name,
  so this is a block-item `getName` override reading the `variant` property.
  107 keys added to `en_us.json` (audit: required=235 missing=0 dead=0);
  103 of them are verbatim from the original 4.2.3.5 `tile.<id>.<meta>.name`
  entries, 0 mismatches, and 4 authored (the slab labels, because 1.21.1 slabs
  are separate blocks). Gate run: 95/95 game tests, 95/95 without Curios.

### Development
- Dispatch bookkeeping from the orchestrator pass at `v0.1.0-alpha.3`: the
  19-card serial chain was **frozen, not idle** — its head `t_35a2c627` sat
  `blocked` while its work was already merged as `a9303ea`, so `running=0`
  and 19 cards waited on it. The head was closed with evidence (317 unit
  tests, 89/89 game, 89/89 no-Curios, CI run 40697171757), TC-M4-05-s was
  promoted and runs in its own `git worktree`, and the seven `BLOCKED` rows
  in `docs/feature-tracking.md` / `docs/FEATURE_MATRIX.md` now name the
  reduced-scope card that owns each area, with the WIP inventory recorded
  per area (it lives on the read-only `wip-salvage` branch, not on the
  shared tree).
- `docs/FEATURE_MATRIX.md` carries a **suite at the current tag** bullet so
  per-commit counts quoted inside Evidence cells are not read as current,
  and its structures row is corrected from the stale
  `IN PROGRESS / none (uncommitted)` to VERIFIED: the code is merged
  (`d4acdb3`, a confirmed ancestor of `3a0eee0`) and
  `StructureParityTest` is in `src/test`.
- `GameTestIndex.java` is generated at build time; its committed copy is now
  byte-identical to the generated one (`07fb19d`).
- Localization (TC-LOC-s, card `t_a2a74726`): `assets/thaumcraft/lang/en_us.json`
  now ships, closing the defect where every shipped item, block, menu and
  tooltip rendered as its raw translation key. 128 keys — 27 blocks, 15
  single-name items, 58 per-meta names across the 9 multi-meta item families,
  9 container titles (5 menu ids + the 4 titles the shipped block entities
  pass), 1 entity name and 15 tooltip/action lines; 118 of them carry the
  original Thaumcraft 4.2.3.5 `en_US.lang` wording (legacy `§` colour codes
  stripped, the `%TYPE` token converted to a real `%s` argument). Guarded by
  `LocalizationGameTest` (every registered block/item/menu/entity name is
  covered, and no entry in the file is dead) and `LocalizationFileTest`
  (key shape, placeholders, and per-meta parity against the original lang):
  324 unit + 91/91 game tests, 91/91 without Curios.
  `CatalogTrinketsLootGameTest.treasureBagCarriesOriginalMetaNames` now checks
  the key *and* that it resolves, instead of asserting the raw key renders.

## [0.1.0-alpha.3] - 2026-10-28

Third pre-release. Still not playable end-to-end: the interaction layer
(wand casting, GUI screens, Thaumonomicon UI, crucible/alchemy, essentia
storage, golem, taint, entities, models and renderers) is not implemented.
Per-system status: `docs/FEATURE_MATRIX.md`; deviations:
`docs/BEHAVIORAL_DEVIATIONS.md`.

**Artifact policy:** the jar attached to this release is **code-only** — no
original Thaumcraft textures, sounds, models or language files (All Rights
Reserved, no license grant). Local builds overlay the user's own extracted
assets into the output JAR (see `docs/porting-decisions.md` D-004); a
code-only jar is markedly smaller, which is the signal the overlay did not
apply.

### Added
- **Arcane workbench core** (TC-M4-03-s `64f6ac6`, data repaired by
  TC-M4-03-fix `31ca741`, decision D-015): the `thaumcraft:arcane_workbench`
  recipe type + serializer pair, `BlockArcaneWorkbench` +
  `TileArcaneWorkbench` (`WorldlyContainer`), and vis payment through the
  TC-M4-02 `effectiveCosts → consumeAllVisCrafting` all-or-nothing chain
  (centi-vis pool = real vis × 100). Shaped matching honours the original's
  `mirrored=true` horizontal mirror; shapeless claims every grid item and
  rejects an unclaimable extra; the research gate refuses until the TC-M3-02
  knowledge bit is written. 109 extracted arcane rows ship — 38 resolve into
  the live `RecipeManager`, the other 71 carry an unmet `neoforge:item_exists`
  gate on an item their owning card has not registered, so they skip rather
  than fail. `ArcaneWorkbenchGameTest` proves registration, both match shapes,
  the research flip, exact-pool-empties / short-pool-spends-nothing, and that
  every shipped row whose conditions are satisfied is loaded with its result
  item, count and `thaumcraft:banner_color` value.
- **`thaumcraft:banner_color` data component** (D-015, `9777550`):
  `ModDataComponents.BANNER_COLOR` carries the original's banner NBT `"color"`
  byte on the crafted result stack (`banner.func_77990_d.func_74774_a("color",
  (byte)a)`, `ConfigRecipes.initializeArcaneRecipes`), range 0..15. This took
  our mod's `RecipeManager` parse errors from 31 to 0; the 16
  `recipe.112.arcane_shaped.<0..15>` rows now match with their colour. Nothing
  consumes the component yet — TC-M6-04d owns the banner tile.
- **Infusion altar core** (TC-M4-04-s `a9303ea`): `thaumcraft:infusion` and
  `thaumcraft:infusion_enchantment` recipe type + serializer pairs
  (`CatalogInfusion`), `TileInfusionMatrix` + `TileInfusionPillar` bound to
  `blockStoneDevice` metas 1-4 through `DeviceTileFactory`.
  `InfusionMatrixLogic` ports `validLocation` (complete altar only: pedestal
  two below + four corner pillars), `getSurroundings` (25×16×25 scan, +2 per
  filled pedestal, +1 with an item, −2 for the mirrored twin, stabilisers +0.1
  each / −0.2 mirrored, truncated) and the instability math (symmetry + recipe
  instability at start, increments capped at 25, event on
  `nextInt(500) <= instability`, the 21-sided event table).
  `TileInfusionMatrix` runs the original craft cycle — essentia drain via the
  new `aspect/EssentiaHandler`, five-cycle component animation,
  eject/zap/harm/lightning/warp events, concrete/NBT-tag/enchantment finish
  paths — proven end-to-end by 4 `InfusionAltarGameTest` probes. 87 extracted
  rows ship (63 infusion + 24 infusion_enchantment); 41 resolve today (17
  crafting + 24 enchantment).
- **Catalog — device blocks / standalone machines** (TC-M6-04c `04274d2`):
  14 contract rows — `blockStoneDevice/Metal/Wooden/Airy` with the original
  meta ranges 15/15/9/13 verbatim as the `as-number` variant property, plus 10
  tile entities (bellows, sensor, arcane pressure plate, bore + bore base,
  3 arcane lamps, shared ownership base, nitor). Nitor and arcane ear tick
  through the shared device ticker (redstone countdown, Fire-starved
  burn-out); the pressure plate never ticks per the original
  `canUpdate() = false`.
- **Catalog — furniture / storage / display** (TC-M6-04d `947863a`): 26
  contract rows — tables + deconstruction table, hungry chest, magic box,
  mirror + essentia mirror, arcane door + key, lifter, pedestal, wand
  pedestal, spa, banner, item grate, warding stone + fence, the
  `specialitemgrate` entity type and three menu rows. The hungry chest's 27
  slots and the magic box's item list survive a
  `saveWithFullMetadata`/`loadStatic` round-trip with slot positions,
  membership and counts intact.
- **Catalog — trinkets / tools / loot containers** (TC-M6-04e `57007b4`): 10
  contract rows — `blockLootUrn` / `blockLootCrate` as one `BlockLoot`
  carrying the original 0/1/2 rarity verbatim, treasure bags with the
  original metas on `ITEM_META` and the original stack limit 16, thaumometer,
  resonator, compass stone, hand mirror (menu, 1 input slot at (80,24) over
  36 player slots) and the traveling-trunk spawner seam. Break-drops follow
  the original `Utils.generateLoot` shape (1+rarity..3+rarity from the
  `Config.initLoot` bag tables), with silk touch and pick-block preserving the
  container and its rarity.
- **CI: dedicated-server smoke job** (`c0f0a00`): boots a real dedicated
  server with the mod, scans the complete boot log for any
  `thaumcraft`-attributable `ERROR`/`FATAL`/`Exception` line and asserts the
  mod loaded, so a single non-decoding recipe row turns CI red instead of
  shipping.

### Fixed
- ATM10 startup battery (TC-M9-01): the aggregate research graph files moved
  from `data/thaumcraft/research/` to `data/thaumcraft/research_graph/` —
  Astral Sorcery globs `data/<ns>/research/*.json` across every namespace
  and logged parse errors over our aggregates on every ATM10 startup; the
  old path is also reserved for a future `thaumcraft:research` datapack
  registry. Curios item tags (`curios:thaumcraft.ring/.amulet`) now mark
  their test-probe entries `"required": false`: the probe items are only
  registered under the gametest property, so the shipped tags failed
  vanilla tag validation in production startup.
- The 31 arcane recipe payloads that failed to parse (TC-M4-03-fix): the
  meta-carrying ingredient now uses NeoForge's own registered
  `{"type": "neoforge:components", …}` ingredient form (that `IngredientType`
  is `NeoForgeMod.DATA_COMPONENT_INGREDIENT_TYPE`, `NeoForgeMod.java:365`), so
  the bare `{"neoforge:components": …}` object — which is not an ingredient at
  all — is gone, and the 16 banner rows load because the component id above is
  registered. The earlier claim that those rows waited on their own card was
  wrong and is corrected here.
- Infusion recipe extraction (`scripts/extract_infusion_recipes.py`): rows are
  gated on `neoforge:item_exists` for every item they name (an unported item
  skips the row instead of failing the data pack), ids are 1.21.1
  (snake_case enchantments, `dead_bush` / `sugar_cane` / `cobweb` / `potion`,
  dye meta 0 → `ink_sac`, wildcard fish → `minecraft:fishes`), and the
  enchantment field decodes as a `ResourceKey` resolved on use, so the two
  rows naming the TC-M6-05 enchantments load and never match instead of
  failing the pack.

### Verification
- 317 unit tests, 0 failures; **89** required game tests passed in
  `runGameTestServer`, and the no-Curios configuration
  (`-Ptc.noCurios runGameTestServer`) also 89/89; `./gradlew build` green
  locally and on CI at this tag. (The alpha.2 notes quoted 299 unit / 65 game
  tests — those counts are superseded.)
- Recipe data invariant: of the 109 arcane rows, 38 resolve and none logs a
  `RecipeManager` parse error; of the 87 infusion rows, 41 resolve, and the
  dedicated-server smoke job is green on the boot log.
- Testing note: structures and ores generate in **new chunks** only — load a
  pre-alpha.2 world and they will not appear. Use a fresh world or explore
  ungenerated terrain.

## [0.1.0-alpha.2] - 2026-10-24

Second pre-release. Still deliberately a pre-release, and still not playable
end-to-end: the interaction layer (wands, foci, arcane crafting, infusion,
alchemy, essentia devices, taint, enchantments, armor, entities, GUIs,
Thaumonomicon, particles, models) is not implemented. Per-system status:
`docs/FEATURE_MATRIX.md`; deviations: `docs/BEHAVIORAL_DEVIATIONS.md`.

**Artifact policy:** the jar attached to this release is **code-only** — it
contains no original Thaumcraft textures or sounds. Original assets are All
Rights Reserved (no license grant) and are never redistributed. Local builds
overlay the user's own extracted assets into the output JAR (see
`docs/porting-decisions.md` D-004); a code-only jar is markedly smaller,
which is the signal the overlay did not apply.

### Added
- **Ore world generation** (TC-M5-05, `d1d7d5f`): cinnabar, amber and
  infused stone at the original counts and bands, via the
  `thaumcraft:tc_ore` feature type and a biome modifier. **Corrects the
  alpha.1 notes**, which stated ore world generation was implemented but
  not integrated and therefore absent from that JAR — it is present from
  this release onward.
- **World generation — structures** (TC-M5-05b, `d4acdb3`): totems,
  shrine-mound structure table, eldritch rings and hilltop stones, with
  `StructureParityTest` replaying the original `setBlock` sequence and roll
  frequencies.
- **Eldritch realm — maze cells, first slice** (TC-M6-04f, `f252c58`):
  `MazeGenerator`, outer-lands cell/cell-location model and
  `MazeGeneratorTest`. Catalog items and `damage_type` for this slice remain
  unsalvaged (tracked as TC-M6-04f-s).
- **Content catalog slices** (TC-M6-04a/04b, `9c29cfc`, `ea694a9`):
  resource items, shards, nuggets and food (incl. mana pod); decorative and
  cosmetic blocks.
- **Baubles-slot items + runic shielding** (TC-M8-02, `e48c4fb`): six
  original accessories (apprentice rings, runic ring/amulet/girdle, vis
  amulet, hover girdle) with original metas and costs, and the
  `RunicShielding` pool ported term-for-term from `EventHandlerRunic`
  (charge, hardening, recharge ordering, kinetic push, regeneration,
  emergency, starvation/drowning/void/wither exclusions).
- **Section-19 fidelity tracking** (`bf45efc`, `d89319d`):
  `docs/FEATURE_MATRIX.md` (per-system status with evidence and honest
  denominators), `docs/BEHAVIORAL_DEVIATIONS.md` (BD-01…BD-14 with cause,
  impact, alternatives and next steps), and
  `scripts/build_feature_matrix.py` generating the machine-readable
  `docs/feature-matrix.csv`.

### Fixed
- ATM10 startup battery (TC-M9-01): the aggregate research graph files moved
  from `data/thaumcraft/research/` to `data/thaumcraft/research_graph/` —
  Astral Sorcery globs `data/<ns>/research/*.json` across every namespace
  and logged parse errors over our aggregates on every ATM10 startup; the
  old path is also reserved for a future `thaumcraft:research` datapack
  registry. Curios item tags (`curios:thaumcraft.ring/.amulet`) now mark
  their test-probe entries `"required": false`: the probe items are only
  registered under the gametest property, so the shipped tags failed
  vanilla tag validation in production startup.

### Verification
- 299 unit tests (1 skipped), 0 failures; **65** required game tests passed
  in `runGameTestServer`; `./gradlew build` green locally and on CI at this
  tag. (The alpha.1 notes quoted 216 unit / 39 game tests — those counts are
  superseded.)
- Testing note: structures and ores generate in **new chunks** only — load a
  pre-alpha.2 world and they will not appear. Use a fresh world or explore
  ungenerated terrain.

## [0.1.0-alpha.1] - 2026-10-22

First pre-release. Deliberately a pre-release, not 0.1.0: most gameplay
systems (arcane crafting, infusion, alchemy, essentia devices, wands and
foci, the content catalog, entities, GUIs, taint) are still not
implemented — see Known limitations below and
docs/compatibility-matrix.md for the authoritative status.

### Added
- Accessory provider layer (TC-M8-01): provider SPI (equip/unequip/
  worn-tick/validate) over the original Baubles slot semantics —
  RING×2/AMULET/BELT/CHARM with frozen payload indices — with an optional
  Curios 9.5.1 bridge (data-driven slot types under the `curios` pack
  namespace, `ICurioItem` adapters attached via `CuriosApi.registerCurio`,
  no core class references Curios types — bytecode-guarded) and a
  built-in fallback (player attachment + lenient codec + right-click
  equip + keepInventory-aware death); the accessory game-test suite runs
  green under both configurations (separate `game-test-no-curios` CI
  job). See docs/architecture/accessories.md.
- Aura + node world data (TC-M5-01): `thaumcraft:node_type` /
  `thaumcraft:node_modifier` registries (the 9 frozen content-mapping
  ids), the 31-row biome aura table reproduced row-for-row against the
  original `Config.registerBiomes`, seeded wild-node generation 1:1 with
  the original `createRandomNodeAt` RNG order (golden-seed pin),
  per-chunk aura records and a server-tick driver on the world-data
  chunk pipeline, and NodeLookup query hooks. See
  docs/architecture/aura-nodes.md.
- Flux system (TC-M5-03): per-chunk `fluxAir`/`fluxGround` semantics on
  the world-data store, a generation table pinned to the original sites
  (crucible/infusion/reservoir/explodify/taint/thaumhia plus a
  spell-cast port design constant), the 40960-tick age pass derived from
  the original 1/30-per-random-tick goo decay, gas vent + neighbour
  diffusion, and the slime/taint/gas/goo effect thresholds. See
  docs/architecture/flux.md.
- Vis core (TC-M4-02): vis pool data component (centi-vis,
  all-or-nothing payment, derived capacity), the cost modifier chain
  against the TC-M0-06 tables, the visnet node-conduit-device model with
  the original's selection quirks preserved, and an ambient vis reader.
- Aspect system (TC-M4-01): `thaumcraft:aspect` registry with all 48
  original definitions (48/48 parity vs the decompiled `Aspect.java`),
  data-driven essentia tables (287 item / 56 ore-dict / 116 entity rows
  extracted 1:1 from `ConfigAspects`), the TC4 combination/reduce/cull
  rules, and discovery rules over player knowledge. See docs/aspects.md.
- Research semantics (TC-M3-02): server-authoritative completion with
  aspect-pool payment (all-or-nothing TC4 reduce), the auto-unlock
  starting set, item/entity/aspect triggers with hidden-reveal rules,
  the warp-on-research split, and the `/thaumcraft` command.
- World + player persistence substrate (TC-M2-02): versioned
  `WorldMagicData` SavedData, lenient player-attachment codecs with
  copy-on-death and client sync, and chunk hooks.
- Sound-event registry (TC-M7-05): all 66 original TC sound events with
  a per-event trigger-site map, parity + game-test guards, and the first
  wired play sites. See docs/sound-events.md.
- Research graph data foundation (TC-M3-01): the complete original research
  graph — 6 categories and 201 entries with pages, triggers, prerequisites,
  warp and flags — mechanically extracted from the decompiled original into
  `data/thaumcraft/research_graph/{categories,entries}.json`
  (`scripts/extract_research_graph.py`), with a Minecraft-free model,
  loader and registry (`research/ResearchGraph*`) and tests proving the
  extraction matches the TC-M0-04 inventory entry-for-entry, the lang
  strings are verbatim from the original `en_US.lang`, all aspect/item/
  recipe references resolve, and the prerequisite graph is acyclic
  (see docs/research-graph-notes.md).
- Registration architecture + id-stability harness (TC-M2-01):
  DeferredRegister holders for the whole mod behind one constructor-time
  ordering point, the frozen content-id contract
  (`thaumcraft:` + lowercased original path, decision D-001) mechanically
  derived into docs/content-mapping.csv, and a two-layer id-stability
  harness (unit contract test + game test resolving every implemented
  id against the live registries). See docs/architecture/registration.md.
- Networking payload foundation (TC-M2-03): 37 payloads 1:1 with the
  original message set, registered on both dists.
- Configuration parity (TC-M2-04): the full TC 4.2.3.5 option set as a
  NeoForge config spec. See docs/config-reference.md.
- Project foundation: NeoForge 21.1.259 / MC 1.21.1 Gradle build (ModDevGradle
  2.0.148, committed wrapper), mod metadata with explicit unofficial-port
  disclaimer, unit-test harness (metadata/pin guards), in-game smoke gametest,
  CI (build + gametest server with explicit pass assertion), documentation
  skeleton, and the local original-asset overlay pipeline (assets never
  committed; see docs/licensing-and-attribution.md).

### Fixed
- Accessory game tests under a no-Curios runtime: Curios slot-type JSONs
  are only loaded from the `curios` pack namespace in Curios 9.5.1
  (bytecode-verified), so the slot definitions moved from
  `data/thaumcraft/` to `data/curios/`; the provider check no longer
  class-loads the Curios bridge on a no-Curios runtime.
- Flaky aspect player-scan game test: fresh players draw seeded aspects
  from the name hash, so the assertion now pins the true invariant
  (humanus ≥ 4, total vis exactly 16) instead of a name-dependent split.
- Runic shield sound ids normalized and sound file references
  namespaced in the asset overlay.
- The `thaumcraft:empty` game-test structure template is now shipped, so
  the game-test server starts from a clean install.

### Known limitations
- Not yet playable: the content catalog (blocks/items/machines), wands
  and foci, arcane crafting/infusion/alchemy/essentia devices, taint,
  entities, world-gen structures, and all GUIs (including the
  Thaumonomicon) are not implemented. See docs/compatibility-matrix.md
  for the authoritative status.
- Ore world generation (cinnabar/amber/infused stone, TC-M5-05) is
  implemented and verified but not yet integrated into `main`; it is not
  in CI or in built JARs until that integration lands.
- Original assets are never committed; a code-only JAR is built without
  the local reference tree (decision D-004).
