# Porting Decisions

Every decision here is driven by the source of truth: the Thaumcraft
4.2.3.5 JAR (decompiled), the MIT-licensed Thaumcraft API 1.7.10 repo, and
the Baubles 1.7.10 repo. Adaptations are listed with reason and fidelity
impact, per the project brief.

## D-001 — Mod id and content namespace: `thaumcraft` (lowercased)

- Original: mod id `Thaumcraft`, content ids `Thaumcraft:elementium_ore`, etc.
- Minecraft 1.21.1 requires lowercase resource locations; `Thaumcraft:*` is
  impossible. Decision: mod id and content namespace `thaumcraft`, original
  paths preserved verbatim (`thaumcraft:elementium_ore`).
- Fidelity impact: ids differ from the original only in case — the closest
  the platform permits. Saves/scripts/expectations stay maximally compatible.
- The mod is clearly labelled "Unofficial" in display name and metadata to
  avoid impersonating Azanor's official release.
- TC-M2-01 addendum: "paths preserved" means lowercased only. 1.21.1 rejects
  uppercase in the path as well as the namespace, so the canonical id for
  every content entry is `thaumcraft:` + lower(original id path) — a
  mechanical, auditable rule pinned by docs/content-mapping.csv's `new_id`
  column and guarded by ContentMappingIdContractTest (unit) and
  RegistrationGameTest (in-game). Ids are frozen once shipped. Two
  documented exceptions: (1) the two original sound event ids containing
  uppercase letters were renamed to snake_case (`runicShieldCharge` →
  `runic_shield_charge`, `runicShieldEffect` → `runic_shield_effect`) —
  recorded in docs/asset-mapping.csv and docs/sound-events.md; (2) the
  original wand-trigger "ids" are registration call signatures, not resource
  locations, so those content-mapping rows share the pseudo-id
  `thaumcraft:wandtrigger` (reference-only, never registered).

## D-002 — Java package `com.jonnyutah12.thaumcraftclassic`

Original code lived in `thaumcraft.*` packages. The Java package is ours
(namespace hygiene); it has zero gameplay effect. Class names are kept
recognizable where they implement the same behavior (e.g. `ThaumcraftApi`
equivalents), but no original class is copied (see D-003).

## D-003 — Code provenance: reconstruction, not copying

Thaumcraft 4.2.3.5's implementation JAR carries no license grant
(All Rights Reserved, conservative default). Decompiled output is used as
analysis evidence only; committed code is written against documented
behavior. Exception: the **Thaumcraft API 1.7.10 repo is MIT (Azanor, 2013)**
— API interface shapes and constants may be adapted with attribution
(see docs/licensing-and-attribution.md).

## D-004 — Original assets are not committed; the local build overlays them

Textures/models/sounds/lang are All Rights Reserved and stay out of the
public repository. They are extracted from the user's own JAR into
`../reference/assets/` (git-ignored). `./gradlew build` overlays that tree
into the output JAR when present, so the artifact installed into the user's
instance carries the original visuals; CI builds a code-only JAR and tests
assert the asset mapping (docs/asset-mapping.csv) instead.
Fidelity impact: none for the user's local release; the public repo omits
assets until redistribution rights are established.

## D-005 — Baubles replacement: provider-abstracted accessory layer

Baubles 1.7.10 is CC BY-NC-SA and cannot run on 1.21.1. The port keeps the
original slot semantics (RING/AMULET/BELT/CHARM as used by TC4) behind an
internal provider abstraction; the default backend is an optional Curios
9.5.1 bridge (ATM10 ships Curios), with a built-in fallback (player data
attachment) so the core mod never requires any accessory mod.
Fidelity impact: TC equipment behaves identically; the inventory GUI comes
from Curios when present (documented UX difference vs. Baubles' own GUI).

## D-006 — Item NBT → data components; entity fields → data attachments

1.7.10 stored wand vis, focus metadata, and player research knowledge in item
NBT and player entity fields. 1.21.1 mechanisms: data components (stack
state) and player data attachments (player state, synced, death-aware).
Behavior is preserved field-by-field from the decompiled originals; only the
storage substrate changes.

## D-007 — Research data: from hardcoded Java to data-driven JSON

TC4 hardcodes its research graph in `Research.java` / page classes. The port
extracts the full graph (entries, prerequisites, stages, requirements,
page text) from the decompiled source into generated JSON data, loaded at
runtime. The graph itself is preserved exactly; the representation changes
because 1.21.1 data-driven content is the platform convention and keeps the
graph auditable. Any difference between the JSON and the original is a bug.

## D-008 — Versioning

`mod_version` in gradle.properties is the single source of truth; VERSION
mirrors it. Dev builds are `X.Y.Z-SNAPSHOT`; pre-releases are tagged
`vX.Y.Z-alpha.N` / `-beta.N`; stable is `vX.Y.Z`. Mod version is independent
of MC/NeoForge versions (pinned separately and asserted by unit tests).

## D-009 — Sibling project `thaumaturgical-legacy`

A prior, deliberately clean-room prototype (new ids, no original assets,
subset of systems) exists at `~/minecraft mods/thaumaturgical-legacy`
(MIT, same author). This port is NOT that mod: it targets full fidelity and
original ids. Its build harness, test infrastructure, accessory design, and
reverse-engineering documents are reused as engineering inputs; its gameplay
classes are re-implemented against the original behavior.

## D-010 — Configuration: one COMMON spec; numeric-id options not ported

The original config is a single Forge 1.7.10 `Configuration` file
(`Thaumcraft.cfg`, 62 options in 8 categories, all reads in
`Config.java`). The port implements the same option set as one NeoForge
`ModConfigSpec` registered as `ModConfig.Type.COMMON`
(`thaumcraft-common.toml`): same category names, option names, types,
defaults and comments, so a config file reads the same on both platforms.
Nine options that exist only to assign numeric registry ids
(`biome_*`, `outer_lands_dim`, `ench_*`, `thaumcraft_*_id`) have no
target-platform equivalent — 1.21.1 registries are name-keyed — and are
not implemented; they remain listed, marked not-ported, in
docs/config-reference.md so the parity record stays complete. The
original's read-time value clamps (golem/runic/node options) are
reproduced at read time, not by rewriting the file, exactly like the
original. Fidelity impact: none for gameplay options; the nine id options
were plumbing for 1.7.10's id-based registries.

## D-011 — Rejected orchestrator directives (target-fact errors + an unsound guardrail)

Recorded so future sessions do not re-propose them. Each item was checked
against the repository, not against recollection.

1. **"Forge 1.20.1 / Modern Forge Connect Loader (MFCL)" as the target.**
   Rejected: factually wrong. `gradle.properties` pins
   `minecraft_version=1.21.1`, `minecraft_version_range=[1.21.1]`,
   `neo_version=21.1.259`; the loader is NeoForge, verified against the
   user's ATM10 8.3 instance. There is no Forge, no 1.20.1, and no such
   component as "MFCL" in any recorded decision (D-001…D-010). Acting on
   it would fail `compileJava` and void the verified green state.

   Restated 2026-10-28 as the **NeoForge `1.20.1` branch** specifically — a
   real and separate branch (last commit 2024-05-28), so it is not the same
   string as "Forge 1.20.1", but it is the same error under a new label.
   Refused for a stronger reason than a pin mismatch: the ATM10 8.3
   integration target is itself `net.minecraft=1.21.1` /
   `net.neoforged=21.1.259`, read from the instance's `mmc-pack.json`, so a
   1.20.1 artifact cannot load in ATM10 **at all**. Retargeting would make the
   project's stated primary objective impossible, not merely expensive.
   `docs/target-platform.md` already bars that surface: "1.20.x / 1.21.4+ /
   Fabric APIs — the exact 1.21.1 NeoForge API surface only." The substrate
   this port is built on is also absent there: data components and the codecs
   built on them postdate 1.20.1, and the 1.21 recipe/loot path conventions
   differ. Cost if it were ever chosen deliberately: 6 landed commits, the
   `v0.1.0-alpha.2` release, and every 1.21.1-specific adaptation (BD-04,
   D-006, D-007) invalidated.

1b. **The Thaumcraft API `1.7.10` repo is not in dispute — it is already the
   guideline.** Confirmed in use, not merely proposed: cloned at
   `../reference/api-repos/thaumcraft-api` on branch `1.7.10` at commit
   `ced30ed35097d53cdb2a843d705477e52896e54b`, the exact revision cited in
   `docs/licensing-and-attribution.md` as MIT, Copyright (c) 2013 Azanor.
   API interface shapes and constants are adapted from it with attribution
   per D-003; it does not license the implementation JAR or its assets.

2. **Mixin injections as a verification subject.** Rejected: this project
   ships **zero** Mixins. Introducing injection points would be a design
   change requiring its own record, not a guardrail step. "Builds cleanly
   without mixin crashes" is also not this project's acceptance standard —
   the standard is 65 required game tests plus per-card test evidence.

3. **"Legacy aspect registrations `Antiquitas`, `Modernitas`, `Echo`".**
   Rejected: not Thaumcraft 4.2.3.5 aspects. The verified set is 48
   definitions at 1:1 parity with the decompiled `Aspect.java`
   (TC-M4-01 → `5ce3dee`). A task to "validate compatibility" of these
   would invent gameplay — forbidden by the preservation brief — and would
   corrupt the combination graph, since they have no original rules to port.

4. **A generative "calibrated probability" gate (Jev) over worker actions,
   wired to blocking.** Rejected as unsound here on two independent grounds.
   (a) Two of its three gates have empty subject domains (see 2 and 3), so
   they can only ever pass — that is false confidence, not a guardrail.
   (b) Scoring a model's own proposal with that same model measures
   agreement, not correctness. Every defect found during this port was found
   by deterministic checks whose output could not be predicted in advance
   (two JARs compared byte-for-byte and found identical; `link` returning
   rc=0 while parents stayed empty; an unlink pass that silently ran zero
   unlinks; a ledger reading 1028 `not_started`). A flag-and-block gate
   would also reintroduce the block-storm failure mode that stalled this
   board for three days (see D-012).

   **Correction and verified state (2026-10-27).** Jev is genuinely installed
   on this profile, and an earlier summary of this decision that called it a
   tool which "does not exist in this environment" was wrong. Verified:
   `hermes-jev` is enabled in `~/.hermes/config.yaml`, `~/.hermes/skills/jev/`
   holds 13 Jev skills, a `jev` binary is on PATH (`~/.hermes/bin/jev` →
   `~/hermes-jev-skills/bin/jev`), and the plugin catalog carries `jev-judge`,
   `jev-approvals`, `jev-skill-router` and `jev-model-router`. Its existence is
   not in question. What is rejected is narrower and unchanged: adopting a
   calibrated-probability gate as this project's **blocking** verification of
   correctness, for the two reasons above.

5. **A third-party generative "persona" offered as a code-writing capability**
   (LobeHub "Minecraft Senior Developer", `java-development`, from the
   lobe-chat-agents collection, dated 2025-11-11). Rejected on three grounds.
   It is a prompt for a different host (LobeChat + MCP) whose counters are
   usage stats, not capabilities, so adopting it installs documentation and
   adds a new way to produce plausible wrong code. Its stated value is
   greenfield invention — its own showcase is "add a special item that
   triggers an explosion within a radius", alongside "enhance gameplay" and
   "maintain server stability" — which is precisely what the preservation
   brief forbids; and "complete, executable, well-commented" is
   confidence-shaped rather than verifiable, indistinguishable in tone from a
   correct port. It carries no version boundary at all (no loader, no 1.21.1 /
   NeoForge pin, and it predates the 26.x refresh), and part of its domain is
   server-plugin work this client modpack never does. Where this project wants
   that kind of help, `~/.hermes/skills/mc-style-api-migration` (derived from
   this tree) already covers it in a version-correct form: `javap` against the
   compiled NeoForge jar rather than guessing or trusting decompiled sources,
   the accessor-clash rename gotchas that cost wasted builds, per-package
   compile proof instead of drifting whole-project totals, and the rule that a
   test unreachable because main fails to compile is not a pass.

**What is used instead** — deterministic and free: `compileJava` / `build`
exit codes; `runGameTestServer` asserting "required tests passed"; CI green
on the pushed SHA; `git merge-base --is-ancestor` before claiming a commit
is on main; `git status` for tracked worktree deletions; the feature-matrix
generator exiting non-zero on an unparseable table; and the verified-instance
check before any ATM10 install.

**Fidelity impact:** none. This record changes no game behaviour; it exists
to prevent the loss of verified state.

## D-012 — Chain concurrency: serial integration, and the stall hazard it creates

The re-dispatch lane (the `-s` cards, created after 16 original cards hit the
150/150 iteration ceiling) is a **strictly serial** chain: each card's parent
is the previous card, so exactly one integration runs against `main` at a
time. The reason is this project's dominant historical failure: parallel
workers sharing one tree — and, in worktrees, concurrently merging to `main`
— repeatedly broke `compileJava` for each other, collided on untracked WIP,
and once produced a poisoned index with staged deletions of live code.

Observed cost, 2026-10-24 → 2026-10-27. The chain head `t_49883b51`
exhausted its iteration budget twice, `gave_up`, and sat `blocked`. Because
every downstream card is gated on the head, the dispatcher had **nothing
ready to spawn** for three days: `gateway.log` shows no dispatcher spawn for
`thaumcraft-classic-port` between 10-25 02:19 and 10-27 18:26, and
`git rev-list --count 378e8c6..origin/main` was **0** — three days of zero
commits while the board looked merely "running". Nothing escalates a
long-blocked chain head; it waits for a human to notice.

Consequences adopted:

- A blocked chain head is an **incident, not a resting state**. Re-dispatch
  it, or split it, rather than letting it sit.
- Every integration card carries `--max-runtime` (currently 2h). A **second**
  iteration-exhaustion on the same card forces a split into smaller cards —
  never a whole re-run at the same scope.
- A stall longer than a few hours, with a blocked/idle head and no new commits,
  should raise an alert rather than depend on someone checking by hand.

**Fidelity impact:** none (process only).

## D-013 — Third-party Minecraft agent skills: installed subset and authority limits

Installed 2026-10-27 from https://github.com/Jahrome907/minecraft-agent-skills
at pinned commit `30137f93fdbd4446910ceaa8776d561fd291aed1` (2026-10-11), MIT.
The clone lives outside the repository at `~/.hermes/cache/minecraft-agent-skills`.

Placed in the agent-skills tree, **not** committed to this repository:
`~/.hermes/skills/minecraft/{minecraft-modding, minecraft-testing,
minecraft-world-generation, minecraft-resource-pack}`, plus a
`PROVENANCE.md` in the same directory. Four of the thirteen. Only the
canonical `.agents/skills/` tree was copied — `.claude/skills/` and
`.codex/skills/` are generated mirrors, so copying all three would create 39
duplicate copies competing for the same skill names. Discovery was verified
rather than assumed (`skills_list` resolves all four; `skill_view` loads
`minecraft-modding` with its four references and `setup_needed: false`).

Not installed, and why: `minecraft-plugin-dev` (Paper/Bukkit/Spigot — wrong
target for a mod), `minecraft-multiloader` (Architectury/Fabric — a loader and
dependency change; D-001…D-010 pin native NeoForge with no extra runtime
dependencies), `minecraft-datapack` and `minecraft-commands-scripting` (this
project's JSON is generated from the decompiled sources, not authored as
datapack schemas), `minecraft-ci-release` (the ModDevGradle harness is proven
and both real defects in it were found by inspection), and `imagegen` /
`server-admin` / `worldedit-ops` / `essentials-ops` (different domain).

**Authority — the load-bearing part of this record.** The bundle is reviewed
against Minecraft 26.3 / Java 25, and its own audit states "No Minecraft,
Gradle, or server runtime was launched" — validation is static and was never
run against a target. This project is pinned `minecraft_version=1.21.1`,
`neo_version=21.1.259`, Java 21. Therefore:

- The skills are **advisory documentation for platform mechanics only**. They
  know nothing about Thaumcraft behaviour: they have never seen the decompiled
  tree, `docs/balance-values.md`, or `docs/content-mapping.csv`. Ground truth
  for behaviour remains the decompiled 4.2.3.5 JAR, this repo's pins, and
  green CI.
- Where a skill contradicts a pin, a recorded decision, or the decompiled
  original, **the pin/decision/original wins**, and the conflict is recorded
  in `BEHAVIORAL_DEVIATIONS.md` rather than adopted. A concrete instance
  already visible: `minecraft-modding` teaches
  `Identifier.fromNamespaceAndPath(...)` for "26.x official names" and
  1.21.4+ item-definition JSON, whereas this tree uses `ResourceLocation`
  under Mojang mappings on 1.21.1.
- Do not adopt 26.x-only idioms (pack formats, loot/predicate/worldgen JSON
  shapes, NeoForge datagen routing) into this tree, and do not "modernise" the
  recorded 1.21.1 adaptations — NBT → data components/codecs (BD-04, D-006)
  and hardcoded research → data-driven JSON (BD-05, D-007).
- A skill's bundled validator is **not** evidence and must never be cited as
  verification. Authoritative gates remain `./gradlew build` and
  `runGameTestServer` ("required tests passed"), CI green on the pushed SHA,
  `git merge-base --is-ancestor`, `git status` for tracked worktree
  deletions, and per-card test evidence.
- The repository's npm tooling (`npm install` / `run check` / `run
  sync:skills`) was deliberately **not** executed: the brief forbids running
  arbitrary scripts from reference repositories, and the README states the
  copied skill directories do not need it.

**Expected value, stated honestly.** These help with generic 1.21-adjacent
plumbing on the M5/M7 edges — worldgen feature and structure JSON, model and
blockstate wiring, GameTest shape. They cannot help the hard part of this
port, which is Thaumcraft-specific behavioural fidelity: essentia matching,
vis all-or-nothing payment ordering, the research hidden-parent quirk, and
original RNG ordering. Modest benefit on platform mechanics; none on fidelity.

**Loading policy:** per-card opt-in via `kanban --skill`, on matching cards
only, never a global auto-load. Blanket-loading thirteen skills across ~23
live cards inflates every worker's context against a fixed iteration budget —
the same budget that already produced three consecutive 150/150 ceilings
(D-012).

**Fidelity impact:** none on game behaviour. This record exists so the version
boundary is visible where the skills are used, and so they are never mistaken
for authority.

## D-014 — Authoritative platform documentation, and the "latest" banner trap

The binding NeoForge documentation for this project is the **versioned** page,
https://docs.neoforged.net/docs/1.21.1/gettingstarted/, which matches the pin
(`minecraft_version=1.21.1`, `neo_version=21.1.259`).

**The banner on that page is a trap, not guidance.** It reads: *"This is
documentation for NeoForged 1.21 - 1.21.1, which is no longer actively
maintained. For up-to-date documentation, see the latest version (26.1)."*
Following that link lands on 26.1 documentation, describing a loader and pack
surface this project does not target — the same contamination class as the
26.3 agent skills fenced by D-013. **Authority follows the pin.** Where the
versioned page and the "latest" page disagree, the 1.21.1 page wins, and any
difference is recorded here rather than adopted.

Verified against that page rather than assumed:

- Prerequisite "Java 21 JDK and 64-bit JVM" — satisfied: Temurin
  `21.0.12.1+1 LTS`, reporting `OpenJDK 64-Bit Server VM`.
- Build-output convention `<archivesBaseName>-<version>.jar` in `build/libs`
  — satisfied: `thaumcraft-0.1.0-alpha.2.jar` (`archivesBaseName` defaults to
  `mod_id` = `thaumcraft`).
- Workspace template — satisfied by ModDevGradle (the page covers both
  ModDevGradle and NeoGradle; this project is ModDevGradle).
- Integration issue tracker — https://github.com/AllTheMods/ATM-10 is the
  official repository and issue-tracker for *All the Mods 10 1.21.1*, i.e.
  the right place to check known conflicts during ATM10 triage (TC-M9-02).

**One gap the page exposes, tracked as its own card rather than claimed as
done:** the page states *"You should always test your mod in a dedicated
server environment."* CI currently runs `build`, `runGameTestServer`, and
`-Ptc.noCurios runGameTestServer`. A game-test server is **not** a plain
dedicated-server smoke — it does not cover `runs/server`, EULA acceptance, or
`online-mode=false`. There is no `runServer` gate in CI.

**Fidelity impact:** none directly. This record fixes which documentation is
authoritative and closes the prerequisite checks.


## D-015 — Banner colour as a registered data component (TC-M4-03-s-b)

The 16 generated banner recipe instances name `thaumcraft:banner_color` in
`result.components`. Nothing registers that component id, so the RecipeManager
rejects all 16 payloads (`No component with type: 'thaumcraft:banner_color'`)
and the dedicated-server smoke gate is red. Two ways out, chosen deliberately:

- **Register `thaumcraft:banner_color`** (chosen, `ModDataComponents.BANNER_COLOR`).
  The original writes exactly this value onto the result stack:
  `banner.func_77990_d.func_74774_a("color", (byte)a)` in
  `ConfigRecipes.initializeArcaneRecipes` (the `a < 16` loop, line 751). D-006
  already fixes the rule "original ItemStack NBT key → typed data component", and
  the other members of this same block/item family already ride that rule
  (`minecraft:block_state` for block metas, `thaumcraft:item_meta` for item
  metas). The new component has the same shape as those, value range 0..15 = the
  original's colour index.
- **Stop emitting the component** (rejected). The colour would then only be
  implied by which coloured wool the recipe asked for; the crafted banner itself
  would carry no colour, the 16 instances would collapse onto one identical
  result, and TC-M6-04d's `TileBanner.color` — an entity field, i.e. placed-tile
  state, not stack state — would have nothing to read from the crafted item. That
  deletes original data instead of representing it.

**Why not the block's `variant` property instead?** `blockwoodendevice`'s variant
property is `IntegerProperty(0, 8)`, the original meta map. Colour is 0..15 — a
different axis, and not a legal value of that property, so it cannot be smuggled
through it.

Verified against the built 21.1.259 jars rather than assumed: in an ingredient /
`key` position the only valid way to carry components is NeoForge's own
custom-ingredient object `{"type": "neoforge:components", "items": …,
"components": …}` (`DataComponentIngredient`, dispatched on a `"type"` key by
`CraftingHelper.makeIngredientMapCodec()` = `Ingredient.MAP_CODEC_NONEMPTY`); the
bare `{"neoforge:components": …}` wrapper this card inherited is not an
ingredient at all, which is why 15 more payloads were rejected.

**Fidelity impact:** the 16 banner recipes now encode the colour the originals
encoded; nothing consumes it on this card (TC-M6-04d owns the banner tile), so no
in-game behaviour changes here. The observable change is the data contract: the
RecipeManager's parse errors for our mod go from 31 to 0.



## D-016 — Original display strings are committed, and ship in the public jar

**Status: DECIDED (owner, 2026-11-05) — option 2 adopted: build-time generation.**
Found 2026-10-28 while cutting v0.1.0-alpha.4.

**Fact.** `src/main/resources/assets/thaumcraft/lang/en_us.json` is committed to
the public repository (landed `fca4fb8`, merged `3810797`). Of its **242 shipped
values, 232 appear verbatim in the original 4.2.3.5 `en_US.lang`** (All Rights
Reserved); 10 are authored for port-created ids. (SPINE-2 / t_76ab9b65 added the
242nd: the creative-tab label `itemGroup.thaumcraft.thaumcraft` = “Thaumcraft”
mirrors the original `itemGroup.thaumcraft=Thaumcraft` (en_US.lang:670) verbatim,
recorded here per the D-004 rule that original-mirroring strings go to D-016; the
1.21.1 key convention is `itemGroup.<ns>.<id>`, NOT `item_category.*` — the
shipped code and both localization probes key tabs as `itemGroup.thaumcraft.*`
and no `item_category` key ever shipped.) Measured by comparing shipped
values against the original file, not by trusting the card's own 118-key claim.

**Why it conflicts.** D-004 states original assets are never committed or
redistributed. The card that closed the localization defect
(`TC-LOC-s`, `t_a2a74726`) explicitly specified generating original strings at
**build time** from the user's own extracted assets, committing only port-created
ids. The port-created half was done; the original half went into git. The
code-only release artifact is built from `src/`, so those strings ship in it.

**Mitigating.** The commits are already public, so publishing the jar adds no new
copy. Individual item/block names are short and weakly protectable. This is the
same class as the alpha.1 release still carrying a ~10.38 MB asset-included jar.

**Options.**
1. Keep as shipped; record the position in `docs/licensing-and-attribution.md`
   and stop calling the artifact strictly "code-only".
2. Move original-derived strings to build-time generation like the other
   mappings (message A: `asset-mapping.csv` already specifies the `.lang`
   conversion), leaving only the 10 port-authored values committed. Consequence
   to state plainly: a code-only build then has **almost no display names**, so
   public testers see raw keys again until they overlay their own assets. This is
   the policy-aligned outcome, and it is a visible regression for the exact
   symptom just fixed.
3. Keep the file but drop it from the release artifact, so the public jar and the
   repository disagree.

**Recommendation:** option 2 deferred by one release, with option 1's wording
correction done now (the notes should not claim the jar is free of original
content while it carries 231 original strings).

**Decision (owner, 2026-11-05).** Option 2, undelayed: original display strings are
**generated at build time** from the user's own extracted assets (`reference/assets`,
the `.lang` conversion the `asset-mapping.csv` rule specified and never implemented),
and only port-authored ids stay committed. Measured scope (re-measured 2026-11-05 on
`9345066`; an earlier note here said **993** keys with **591** pages — that counted
reference *sites*, the same key listed by several entries, not distinct keys): the
shipped graph references **711 distinct** `tc.research_*` keys — **201**
`research_name`, **201** `research_text`, **309** `research_page` — and
`en_us.json` defines **0** of them, so the Thaumonomicon's page layer
resolves to raw translation keys today, while its detail pane renders real English from
the graph's own `nameEnUs`/`textEnUs` (199 of 201 entries; `CAP_iron` and `ROD_wood`
carry neither). Coverage against the player's own extracted
`reference/assets/thaumcraft/lang/en_US.lang` (1793 lines, 722 `tc.research*` keys) is
**707 of 711 by exact string**: 199 name, 199 text, and the page set matches the graph
1:1 (309/309). The **4** keys with no original string anywhere are
`tc.research_name.CAP_iron`, `tc.research_text.CAP_iron`, `tc.research_name.ROD_wood`,
`tc.research_text.ROD_wood` — the same two entries that carry no `nameEnUs`/`textEnUs`.
So option 2 closes 707 keys by conversion and leaves 4 to be port-authored. The 27 `tc.*` keys the book's chrome draws (purchase, short, missing,
popup, error, resonator, forbidden levels) are port-authored and stay.
The 232 already-committed original values move out of `src/` on their own card, because
that migration moves `LocalizationFileTest` and `LocalizationGameTest` expectations.
Stated plainly, the consequence this option warns about: **a code-only artifact ships
with raw keys** for every original-derived name, description and book page, until the
player overlays their own extracted assets. Git history is not rewritten.

**Effect on the board.** BOOK-3 (`t_552332a0`) is unblocked by this call and re-scoped
to the generation mechanism plus the **711** research keys — **707 by conversion** from
the player's own `en_US.lang`, **4** (`CAP_iron` / `ROD_wood` name + text) needing
port-authored strings; it is no longer a licensing question.

## D-017 — A golem card proposal was rejected for naming non-existent classes

**Rejected 2026-10-28**, while adding the golem system to the board.

**What was proposed.** A five-card golem breakdown naming, as the classes to port:
`GolemGenerator`, `EntityGolem`, `GolemTasks`, `GolemAIBag`, `BlockGolem`,
`ItemGolemHeart`, `ItemTabard`, `TileGolemBell`, `GolemFarmer`, `planterbell`.
It also asserted specific balance values — "vis cost 25", "the per-player golem
cap from the original is 10", "16-block radius", "40-tick scan", "3 damage",
"100-tick planter bell cycle", "10 essentia points capped at 100", "2 vis/tick"
— as if quoted from the original.

**Checked against the tree.** `find ../reference/decompiled -ipath '*golem*'`
returns **29 files**, and **not one** of those ten names appears anywhere in the
885-file decompiled source. The real names are `EntityGolemBase` (1326 lines,
which is what `EntityGolem` was being paraphrased into), `EnumGolemType`,
`GolemHelper`, `ItemGolemPlacer`, `ItemGolemCore`, `ItemGolemUpgrade`,
`ItemGolemBell`, `ItemGolemDecoration`, `ContainerGolem`, `GuiGolem`, `Marker`,
`AIGolemAttackOnCollide`. There is no `GolemGenerator`, no `GolemTasks` file and
no `GolemFarmer` class; there is no block-form golem, so no `BlockGolem`; the
material item is a **placer** (`ItemGolemPlacer`, 8 variants), not a heart; and
the research category is `GOLEMANCY`, not `thaumery.golem`.

**Why it matters.** The invented names are not slow to discover — two `find`
calls settle them. Every fabricated class in a card body is an import a worker
will write and a compile error it will then debug, which is how the arcane
workbench card burned roughly 92 errors on names like
`world.inventory.BaseContainerStacks` and `gametest.framework.TestMessageItem`.
The invented numbers are worse: they would have entered the port as *balance
values that look like they were read from the original*, violating "Do not
invent gameplay" and "Do not intentionally change gameplay balance" in a way no
review would catch, because the card body would have read as sourced.

**Rule.** A card body may only name a class, item, entity, research key or
numeric constant after it has been located in `reference/decompiled/`,
`docs/content-mapping.csv` or `docs/original-content-inventory.md`. Where a
value must be pinned and has not yet been read, the card says **pin it from the
source** and names the file to read — it does not supply a plausible figure.

**Filed instead.** TC-M6-08-s (`t_7de99735`), TC-M6-08-s-b (`t_a7293d2c`) and
TC-M6-08-s-c (`t_d0a98369`) — three serial cards grounded in the real class
names, the real `EnumGolemType` (8 materials), the 6 primal upgrades, the 41
golem research entries already shipped, and the 96 golem rows already in
`content-mapping.csv`. Golems were also removed from TC-M6-06-s
(`t_26136494`), which had been carrying "elemental + golem + taint mob" in one
150-iteration budget.

## D-018 — Item models are port-authored, and the sprite they name is the original's own icon (SPINE-3, `t_15e43d12`)

**Status: Accepted.**

**Context.** The user's playability report says items are invisible/unsearchable.
Measured on `ebf6030`: 52 registered items, **1** committed item model
(`models/item/blockcustomore.json`). An item with no model JSON renders the
missing-model placeholder, and its textures are absent from the code-only jar
anyway (D-004). The alpha.3/alpha.4 release notes already list "item models and
renderers" as not implemented, so the fix must say which half it closes.

**Decision.**

1. **One model per registered id** at
   `src/main/resources/assets/thaumcraft/models/item/<id>.json`. Meta-carrying
   families (`itemresource` 19 metas, `itemshard` 7, `itemnugget` 15,
   `blockcosmeticopaque` 16) stay **one id** with the
   `thaumcraft:item_meta` / `block_item_meta` component, so they get **one**
   model; per-meta appearance is recorded as BD-17, not silently collapsed.
2. **A model is authored, never copied** (D-004). 4.2.3.5 registers item icons
   in code — its asset tree has no item model files — so every committed model
   is ours (MIT), and it names original textures **by path** through the
   overlay's `items`→`item` / `blocks`→`block` remap (D-005).
3. **The sprite must be the original's icon.** The card forbids the lazy
   `thaumcraft:item/<id>` guess: each model's `layer0` is the sprite the
   original's own item/block class registered as icon index 0 (e.g.
   `itemcompassstone` → `item/sinister_stone`, `blockairy` → `item/taint_over_2`
   from `BlockAiryItem`, `tilearcaneworkbench` → `models/worktable`,
   `itemessence` → `item/phial` + `item/essence`). Three items whose original
   draw was a custom **renderer** with a blank registered icon
   (`blockjarfilleditem`, `itemthaumometer`, `trunkspawner`) use the original's
   own art as a flat sprite (`block/jar_side`, the vanilla compass face,
   `models/trunk`) because the port ships no item renderer — stated in the model,
   the CSV rows and BD-17.
4. **Every named sprite must be a published overlay path.** `asset-mapping.csv`
   is the contract, so a model that names an UNUSED texture is a contract break.
   The four `ItemNuggetEdible` ids (`itemnuggetbeef/chicken/pork/fish`) register
   the original's `nuggetbeef/chicken/pork/fish` icons
   (`reference/.../config/ConfigItems.java:399-405`), so those 4 rows moved
   UNUSED → published and the unused-asset inventory went 42 → 38. The card's
   "39 registered items" count is the same registry read in the same tree state
   as SPINE-2 (which measured 52); this card reports 52 and says so.
5. **The gate derives its expected set from the registry.** A hardcoded model
   list can never go red, so `ItemModelCoverageGameTest` enumerates
   `BuiltInRegistries.ITEM` (via `ModCreativeTabs.isShippedCatalogItem`, which
   also excludes the `testprobe` fixture fixtures) and asserts a model per id,
   the converse (no dead models), chain resolution with explicit namespaces,
   sprite resolution **when an overlay is installed** (self-disabling with a
   logged note when it is not, so the code-only release artifact stays green),
   and §15 rule 9 lang/tab consistency.
6. **Scope stays honest.** Models only: blockstates/block models for the other
   51 blocks, 3D block-item rendering, per-meta models and the 4 custom item
   renderers are follow-up cards (BD-17). The block-item models use the
   `minecraft:item/generated` form with the block's own icon, which is what the
   original's block items displayed in 1.7.10 inventory.

**Verification.** RED: `runGameTestServer` exit 1 — "2 required tests failed"
(51 of 52 items had no model / 51 chains did not resolve). GREEN: exit 0
"All 130 required tests passed"; `-Ptc.noCurios` 130/130; `./gradlew build`
exit 0 (379 unit / 0 failures / 1 skipped). The asset gates
`check_asset_paths.py` (2929 assets) and `check_content_mapping.py`
(1001 entries / 910 done) run inside `build` and stayed green.

## D-019 — GUI port posture: assert against the port's classes, and derive the listing from data (BOOK-2, `t_10805b95`)

**Status: Accepted.** This is the section the `a084fc8` commit message announced
as "D-018 GUI port posture". D-018 is already the item-model decision, so the
GUI posture lands here as D-019 and the `BD-13` cross-reference is repointed.
The section is written by the GUI card that needs it, for the same reason
`a084fc8` says the posture exists: a GUI card read `done` with no screen and no
menu in the tree.

**Context.** Every 1.7.10 GUI in the original is immediate-mode GL:
`GuiResearchBrowser.java` measures 890 lines of `GL11` state calls,
`Tessellator` quads and `UtilsFX.bindTexture`, and `GuiResearchRecipe` is 1613
lines more. There is no 1.21.1 class with that shape, so there is nothing to
`javap` against and no decompiled port target to translate line by line: the
platform replaced the whole idiom with `GuiGraphics` and `Screen`. Two failure
modes follow from that and this rule closes both. (a) A card invents a 1.21.1
counterpart and asserts against it — the `t_547e7ad8` record is the concrete
case: `done`, with no book screen and no book menu in the tree, and
`ModClientScreens` registering only `TrunkScreen`. (b) A card asserts a GUI
feature in the only harness the build gates on, `runGameTestServer`, which is a
**dedicated server**: `Minecraft.getInstance()` is null, no `Screen` is ever
constructed, no key or mouse event is ever delivered, and
`RegisterMenuScreensEvent` never fires. An "the player sees the tabs" assertion
is therefore unfalsifiable there, and a card that believes it shipped has
shipped a green test over an empty window.

**Rule.**

1. **Assertions target the port's classes.** A GUI card names the class it
   ships and asserts against it (structure, wiring, data flow), never against a
   class the port does not have and never against a pixel.
2. **The measurable half goes outside the `Screen`.** The listing, selection
   and navigation state live in a class that imports no Minecraft type
   (`ResearchBrowserModel` for the book), so the game probes can build it on the
   server against the live registries and the unit tests can build it in a plain
   JVM. The `Screen` draws what that object computes and holds no list of its
   own. A GUI feature with no non-GUI seam is a design problem: state it, do
   not fake its test.
3. **The expected set comes from data, never from a list.** A research listing
   is gated against the shipped JSON parsed raw at test time, the way D-018 §5
   gates item models against the live registry. A hardcoded id list can never
   go red — the trap that has bitten this repo repeatedly.
4. **The honest limit is written down.** Pixels need the ATM10 client; the
   matrix row says the harness cannot see the window, in the same cell as the
   tests that pass. "TESTED" on a GUI row means the structure is measured, not
   that the render was observed.

**Verification.** `ResearchBrowserGraphContentTest` (7 unit tests, expected set
read out of `entries.json` / `categories.json` at test time) and
`ThaumonomiconBookGameTest` (3 BOOK-2 probes, 8 in the suite). RED with the
hardcoded-category mutation: `runGameTestServer` **exit 1** —
`booktabstripisthegraphscategoriesinregistrationorder`,
`bookrowscovereverygraphentryandnothingoutsideit`,
`booknavigationwalkscategoriesandentriesandrefusesstrangers`; unit
`theBrowserSourcesCarryNoHardcodedGraphKeys` **exit 1** on the same mutation.
GREEN on the shipped tree: exit 0, all required tests passed, `build` exit 0.

## D-020 — The two Thaumonomicon lanes merge into ONE screen (INTEGRATE-BOOK-LANES, `t_ee886c7e`)

**Status: Accepted.** Two unmerged lanes both shipped a class called
`client/ThaumonomiconScreen`: the BOOK lane's (`7a1108a`, tabs + entry listing +
per-entry detail panel, stacked on main `a084fc8`) and the research lane's
(`a3d98bc`, a node-browser over the presentation model). One tree cannot carry
both, and the note↔book wiring needs both lanes.

**The decision, and why this direction.** The BOOK lane's screen is THE book
screen. The research lane's node-browser and its `ThaumonomiconClientHooks`
open seam are deleted, and its note/purchase affordance moves onto the BOOK
screen's entry rows. The direction is not a preference between two screens: it
is the open path. BOOK-1 chose the containerless payload route (BD-22) over a
`thaumcraft:gui_thaumonomicon` `MenuType`, so the research lane's
`ThaumonomiconClientHooks` open seam has nothing to hook into on this tree, and
its `ThaumonomiconScreen.open` was a second open path for the same book. The
research lane's presentation model — `research/book/{ThaumonomiconBook,BookFrame,
BookPageView,BookTab,BookNode,BookEdge,BookNoteRequest,ThaumonomiconKnowledge,
ThaumonomiconHost}` — survives as data, and its probes keep measuring it.

**The wiring that replaced the deleted screen.** Right-click on an entry row
sends that row's arm on its own; left-click opens the row and then runs the arm,
which is a no-op for an entry the player already knows, so the BOOK-2/BOOK-4
row behaviour is unchanged. The arm is decided by the shipped pure rule
`BookNoteRequest.decide` (reached through `ResearchDetailModel.affordance`, the
same seam BOOK-4 put under the panel) and rides the shipped
`PlayerCompleteToServerPayload` — type 1 for the note, type 0 for the aspect
purchase — into `ResearchManager.handlePlayerCompleteRequest`. That stays the
port's only completion path (with `ResearchManager.completeResearch` and
`ResearchCompletePayload`): the merge adds no second one. The five-state hint
line draws beside the cursor inside the 256x230 pane and repeats in the detail
panel; the 3000 ms `tc.research.popup` centring expression from
`GuiResearchBrowser.java:722-725`, `(width - paneWidth)/2 + 128`, lands on that
pane (`ThaumonomiconScreen.BOOK_PAGE_WIDTH` × 2).

**Ids.** The research lane re-used BD-17/BD-18/BD-19, which main `a084fc8`
already owns (item models, taint, wisp FX). Those rows renumber to
**BD-23/BD-24/BD-25** and the research lane's duplicate `BD-13` reference is
folded into main's BD-13 row; every cross-reference (the BD-13 pointer, the
`FEATURE_MATRIX` cells, `feature-tracking`, `content-mapping`) follows, so
`BEHAVIORAL_DEVIATIONS.md` is BD-01…BD-25 with no reused number.

**Gate evidence on the merged tree.** `build --rerun-tasks` exit 0 with **562
unit tests / 0 failures / 0 errors / 2 pre-existing skips**; `runGameTestServer`
exit 0 **"All 199 required tests passed :)"**; `-Ptc.noCurios runGameTestServer`
exit 0 with the same 199. The merge also had to teach the tree two things the
BOOK lane never registered: `models/item/itemresearchnotes.json` and
`models/item/iteminkwell.json`, because main's `everyshippeditemhasamodeljson` +
`everyitemmodelchainresolves` gates demand a model chain for every registered
item and the research lane shipped none (the sprites are ARR, D-004, so they
render with the overlay); and `InfusionAltarGameTest`'s essentia-drain assertion
now measures a **delta** over a baseline, because `TestProbeContent`'s probe
drain counter is static and the merged registration order put
`CrucibleGameTest`'s essentia leg in front of it — the absolute read was a
cross-test read, not a regression.

## D-021 — The BD ledger's id space is `main`'s: incoming rows append, they never renumber (ledger reconcile, `t_9a2c9f91`)

**Status: Accepted.** `docs/BEHAVIORAL_DEVIATIONS.md` is one file that carried
many ledgers at once. Measured on 118 live heads against `main` = `7933db8`:
**14-44 `| BD-` rows per head, median 18, 111 of the 118 heads at least 9 rows
short of `main`'s 45, and not one head at `main`'s count.** The card that owns
this (`t_9a2c9f91`) opened on 29 rows on `main` and 16/19/20/27/27 on the first
five heads it measured, and grew to twelve+ ledgers as more clusters were
adjudicated; between that measurement and this reconcile the golem lane landed
its own reconcile (`0c66385`, see the precedent below) and `main` grew from
BD-01…BD-29 to BD-01…BD-45. So the divergence is not a numbering drift, it is
**deleted rows**: a stale head merged with a wholesale "take theirs" on this
prose file deletes every row that head never carried — a row nobody edited
carries no conflict marker, so the deletion lands green. The same channel
reverted 43 rows of `docs/content-mapping.csv`. `BD-19` had three distinct
occupants at once: Wisp FX art on `main`, Scribing Tools on `d0ed716`, the
KnowFrag recipe row on `96b247a`, and the id space is contiguous with no slack,
so every reassignment shifts its neighbours.

**The decision, and why this direction.** `main`'s rows are the **incumbent**:
their ids and their text are kept verbatim, and the incoming rows are appended
on the **end** of main's id space. Three moves are forbidden, and they are
forbidden in code, not in prose — renumbering to match a branch's numbering is
what produced the divergent ledgers; trimming rows to make two counts agree
deletes real records; taking either side of the file wholesale on the strength
of it conflicting is the deletion channel above. A head's row is **rejected**
(not appended) when `main` already owns that deviation, measured three ways:
its fingerprint appears in a historical blob of the ledger in main's history
(a stale predecessor of a row main rewrote), its System cell is textually the
same row as a main row (token Jaccard ≥ 0.50), or main's ledger narrates ≥ 55 %
of its distinctive tokens on a token set big enough to be a fair test (≥ 12).
Variants of one deviation across several heads collapse to one row keyed by the
deviation's label — the System cell before its first parenthesis — and the
fullest variant is canonical, because lanes suffix the same label with their own
card ids (`Thaumatorium window (TC-M7-04-m2c / t_8f57a102)` vs the same label
with `…and TC-M7-04-m2e / t_f1395853`).

**Ids.** The reconcile appended **19 deviations as BD-46 … BD-64** (measured:
19 novel deviations across 118 heads; 39 head-rows collapsed into them), and
**rejected 17** head rows as deviations main already owns. The two rejections
that need a name, pinned in `ADJUDICATED` in `scripts/bd_ledger.py` with the
measured coverage: `Container screen backgrounds and client-visible machine
state` → **BD-37** (main's row records `authored as BD-17 on wt/m7-gui,
renumbered at landing`; coverage of main's ledger 1.00 for the
`wt/m7-gui-tau-glyphs` variant, 0.69 for `wt/m7-gui-state`, whose only delta is
"state sync closed by TC-M7-04-m4" — that fact belongs in BD-37's cells when the
GUI fleet lands, not in a new row), and `Wisp block collision` → **BD-19**
(main's row documents the ported push verbatim, `FxWispPush` reading the mote's
own cell, coverage 0.57). Every (head, old id) pair is in the generated
**`docs/bd-id-map.csv`** (39 rows, `head,head_sha,old_id,new_id,card,canonical,system`)
— that file is what a queued landing cites: rewrite your citations to the
allocated id, and where the map says your row is covered, edit the incumbent
row's cells at landing instead of adding a row. One incumbent row is touched,
and only its cell placement: `BD-13`'s id cell carried
`BD-13 (see D-019 for the GUI port posture)`, which made the row count in the
`^| BD-` line count every card quotes and vanish from a strict parse — a row
invisible to a merge audit. The parenthetical moved to its System cell.

**The tool, and the test that keeps it true.** `scripts/bd_ledger.py` runs the
rule: `audit` (per-head row counts, novel rows, and the rejections with their
reasons), `emit` (writes the reconciled ledger + the id map, main incumbent),
`check` (count floor, id uniqueness/contiguity/zero-padding, the two counting
methods agreeing, declared status token per row, every citation resolving), and
`revert` (merge-tree each head onto the reconciled tree and report the incumbent
rows its merge deletes). `BehavioralDeviationLedgerContractTest`
(`src/test/java/com/jonnyutah12/thaumcraftclassic/docs/`, 7 probes, pure JDK —
the ledger is plain Markdown, so it belongs in `./gradlew test`, CI's `build`
job, not the game-test harness) freezes all 45 incumbent rows as
id → System-cell fingerprints and asserts: the count never decreases and both
counting methods agree; the incumbent rows survive with their System cells
verbatim (the anti-revert assertion); ids unique / zero-padded / contiguous;
every `BD-NN` cited anywhere in `docs/`, `src/`, `scripts/`, `README.md`,
`CHANGELOG.md` resolves to exactly one row; every row carries a token the file's
own `Status vocabulary:` paragraph declares (the paragraph was extended to the
11 classes the rows actually use, measured over the reconciled file); the map
resolves and every appended row names its source head, old id and landing card;
and appended ids start exactly where the incumbent space ends, so an incoming
row can never steal a main id.

**Precedent, not invention.** The golem lane did exactly this in-branch
(`0c66385`, "the six golem renderers/models + BD-30..BD-45 renumbering",
`t_647f672e`): main's BD-01…BD-29 kept as incumbent, its own rows appended as
BD-30…BD-45, no side-pick, no count-matching trim. That landing is why `main`
carries 45 rows here, and it is the measured proof that the rule lands.

**Gate evidence on the reconciled tree.** The test was written first and shown
**RED** on the unreconciled tree: `./gradlew test --tests
'*BehavioralDeviationLedgerContractTest*'` → **exit 1**, `7 tests completed, 6
failed` (deleted incumbent BD-13, missing `docs/bd-id-map.csv`, 3 cited ids
resolving to 0 rows, the loose/strict count split at 45 vs 44, 19 rows with no
declared status token). After the reconcile the same command → **exit 0**
(`BUILD SUCCESSFUL`, 7/7 probes, 0 skipped). `./gradlew build --rerun-tasks` →
**exit 0** with **733 unit tests / 0 failures / 0 errors / 2 pre-existing
skips**; `./gradlew runGameTestServer` → **exit 0 "All 292 required tests
passed :)"**; `./gradlew -Ptc.noCurios runGameTestServer` → **exit 0** with the
same 292. `python3 scripts/bd_ledger.py --main <reconciled head> revert` over
**121 heads (57 of them CONFLICTED on this very file)** reports
**`total reverting rows across 121 heads: 0`, exit 0** — no head's merge deletes
an incumbent row once the ids are allocated and the map exists.


> *Id provenance (measured at the landing merge, t_fa981d1a): this lane minted these two
> decisions as `D-019`/`D-020` on `wt/t_42864caf`/`wt/t_fa981d1a`. `main` already occupies
> `D-019` (GUI port posture, BOOK-2 `t_10805b95`), `D-020` (the two Thaumonomicon lanes,
> `t_ee886c7e`) and `D-021` (the ledger id-space rule, `t_9a2c9f91`), so the lane's two
> decisions append as `D-022` and `D-023` and every citation of them in this lane's code,
> tests, scripts and docs was rewritten in the same merge commit.*

## D-022 — Block models name the sprite the original's `getIcon` registers, and the boxes its renderer draws (SPINE-4, `t_4f36e7d7`)

**Status: Accepted.**

**Context.** SPINE-3 shipped item models and deferred the block half (BD-17): 28 of 29
shipped blocks had no blockstate, so every placed block rendered the missing-model cube.
4.2.3.5 has no blockstate/model files to copy (D-004: its asset tree ships `textures/`,
`lang/`, `sounds/`, `shader/` only) — it decides a block's appearance in code: the icon its
`Block.getIcon`/`getConnectedIcon` returns for that meta/side, and, for the device families,
the boxes its `ISMR.renderWorldBlock` sets up between `setBlockBounds` calls.

**Decision.**
1. **The sprite is the original's answer for that state**, not a guess and not a
   neighbouring family's texture: `blockcosmeticsolid` meta 2 → `paving_stone_travel`,
   meta 9/10 → `golem_stone_side` + `golem_stone_top[_active]` (`BlockCosmeticSolid.java:79-107`);
   the alchemical furnace takes `al_furnace_top`/`al_furnace_front_off`/`al_furnace_side`
   (`BlockStoneDevice.java:97-104`, `BlockStoneDeviceRenderer.java:146-160`).
2. **The geometry is the original's box list.** Where the ISMR composes boxes
   (`BlockStoneDeviceRenderer.java:269-330`, `BlockMetalDeviceRenderer.java:115-200`,
   `BlockManaPod.java:79-100`, `BlockWoodenDevice.java:222-227`) the model reproduces them
   at 1/16 scale, top-anchored where the original is top-anchored.
3. **Where the original renders a meta through a TileEntityRenderer the port has not
   ported**, the model uses the block's own registered icon on the block's own bounds — a
   visible stand-in, recorded per meta in BD-58 — and where the ISMR explicitly declines to
   draw a meta (`BlockWoodenDeviceRenderer.java:231-236`) the model is the item-render art
   the original used in the inventory, or an empty `{"elements": []}` model for the metas the
   original renders as nothing (stone device 3 "air").
4. **Every sprite must be a published row of `docs/asset-mapping.csv`** (the D-004/D-005
   contract). 88 rows are annotated with the models that consume them; none needed to move
   UNUSED → published, because all 114 sprites the chains name were already published.
5. **The gate is registry-derived and the RED is real.** The 5 `BlockStateCoverageGameTest`
   probes enumerate `BuiltInRegistries.BLOCK` through `ModCreativeTabs.isShippedCatalogBlock`;
   RED was measured on `407a572` with the probe committed and the assets absent (exit 1,
   "1 of 29 shipped blocks have a blockstate"), so the gate is what turns green, not a
   tautology.

**Consequences.** A placed block renders the original's faces for every state the port
registers; dynamic per-tile appearance stays BD-58 and the per-meta item/renderer half stays
BD-17 / `t_f04c44fb`. The block-item models of 23 blocks switch to the 3D block form, which
is what 1.7.10's block items showed.
(51 of 52 items had no model / 51 chains did not resolve). GREEN: exit 0
"All 130 required tests passed"; `-Ptc.noCurios` 130/130; `./gradlew build`
exit 0 (379 unit / 0 failures / 1 skipped). The asset gates
`check_asset_paths.py` (2929 assets) and `check_content_mapping.py`
(1001 entries / 910 done) run inside `build` and stayed green.

## D-023 — Appearance the original recomputed per frame becomes a published block state, not a renderer (BD-58, `t_065502ba`)

**Status: Accepted.**

**Context.** 4.2.3.5 decides part of a block's look inside its render hooks, from live tile
data, every frame: `BlockMetalDevice.java:117-155` returns the growth/fertility lamp's
`lamp_grow_top`/`lamp_grow_side` (or `lamp_fert_*`) pair instead of the `*_off` pair whenever
`TileArcaneLamp*.charges > 0`, and `getLightValue` follows at `:792-815` (15 charged, 8 not);
`BlockLifterRenderer.java:50-89` draws an `animatedglow` shell around the levitator — bottom
face tinted `BlockCustomOreItem.colors[4]` (`:57`, drawn at `y - 0.01` only when the block
above is solid, `:64-66`), four sides tinted `0xDD11FF` (`:68-83`) — at the full-bright
lightmap while the tile is **not** powered (`:59-63`); `BlockCandle.java:76-78` returns
`Utils.colors[metadata]` (`Utils.java:50-52`, 16 colours) for a single greyscale stem, and the
same value answers `colorRepresentative` at `:52-54`. 1.21.1 has none of those hooks: a
blockstate JSON maps a state to a model, and the connected-texture/colour callbacks fire on the
client with no state to write.

**Decision.**
1. **The tile publishes the original's condition into a block state property.**
   `DeviceDynamicState.publishAppearance()` writes the property from the tile's own server tick
   (`BlockMetalDevice.CHARGED`, `BlockLifter.POWERED`) with `BLOCK|FLAG_NO_NOTIFIER`-free
   updates so the block entity survives the write. The condition is the original's, read from
   the original's fields (`TileArcaneLamp.use/charges`, the levitator's power query).
2. **The appearance is a model per state**, so the blockstate names it: 30
   `blockmetaldevice` keys (15 variants × `charged`, with `blockmetaldevice_v8_lit` /
   `blockmetaldevice_v13_lit` for the two lamps that light) and 2 `blocklifter` keys
   (`powered=false` → the glow shell, `powered=true` → the plain cube). Variants that never
   lit in the original keep one model for both values, which the coverage probe allows
   explicitly.
3. **Colour is a tint, never a baked texture.** Every candle face carries `tintindex 0`;
   `DeviceBlockColors` resolves it from the state's `variant` for the block and from the
   stack's variant carrier for the item — the item frame has no `Level`, so a state-only
   source would lose the colour there.
4. **No `ModelData`/`ModelTransformer`, no BE-aware model, no TER** for these three. A
   state-addressable appearance is readable by a comparator/observer/loot table and by the
   coverage gate, survives a save/load with no client tick, and keeps the lit look identical on
   a dedicated server's light map.
5. **Two original details are recorded, not faked:** the shell's full-bright lightmap
   (`bb = 180`) and its per-face "draw only if that neighbour is solid" gate, which the JSON
   spells as `cullface`. The levitator ships no `BlockItem`, so the original's
   `renderInventoryBlock` shells have no port-side counterpart.
6. **Colour subscribers must declare `bus = EventBusSubscriber.Bus.MOD`.** FML's default is the
   game bus, where `RegisterColorHandlersEvent` never fires: the pre-existing
   `OreBlockColors` subscriber was silently dead and is fixed here. A source-text unit probe
   now fails for any `RegisterColorHandlersEvent` subscriber that omits the bus.

**Consequences.** The lit lamp, the glowing levitator and the 16-colour candle are expressible,
queryable and gated on a code-only jar; the alchemical furnace's 27-icon face machine, the
remaining lit-swap wiring and the TER art stay BD-58, and the item-side per-meta work stays
BD-17 / `t_f04c44fb`.

## D-024 — The slice-4 world art routes per scene: a TER on the MOD bus where tile data drives the pixels, a published block state where the appearance is state-addressable, a decline where 4.2.3.5 ships no renderer (BD-58 slice 4, `t_843a3456`)

**Status: Accepted.**

**Numbering — and what D-020/D-023 do and do not decide.** The slice-4 card asked for this
decision as "D-021", but `main` already owns `D-021` (the BD ledger id-space rule,
`t_9a2c9f91`), `D-022` (SPINE-4 block models, `t_4f36e7d7`) and `D-023` (the BD-58 lit/tint
slice, `t_065502ba`), so under the append-don't-renumber rule (D-021) this decision appends
as **D-024** — the same renumbering the lane's own D-019/D-020 underwent at landing (the
provenance note under D-021). The card body's "D-020 covers the lit/tint slices" was the
branch-local number on `wt/t_065502ba` @ `0e3d49e` (measured: that tip carries the lit/tint
decision under `## D-020 — Appearance the original recomputed per frame becomes a published
block state, not a renderer`); on `main` it is **D-023**, and `main`'s D-020 is the
Thaumonomicon book-lane merge (`t_ee886c7e`), which decides nothing about rendering.
**Neither decides the TER route for the six slice-4 scenes.** D-023 rule 4 explicitly declines
a TER for its own three devices ("no `ModelData`/`ModelTransformer`, no BE-aware model, no TER
for these three") and its consequences leave the slice-4 world art open; BD-58 names the
jar/crystal/table/mirror cells and records that "there is no `TileEntityRenderer` wired for the
jar/crystal/table/armature tiles (the port ships no BEER for them)". This entry is the decision
those cells were waiting for.

**Context.** BD-18/BD-58 slice 4 is the world-side art of six scenes: jar (stack + contained
fluid), crystal, table (tablecloth + contents), armourer's stand/dummy, mirror (+ portal quad),
spa water. The citation audit (`t_54f3d1e7`, workspace table) verified every line range against
`reference/decompiled/` and refuted five of the card's own citations (the `blockjar_v1..v5`
range — correct: `v0..v3`; `BlockArmourersStandRenderer`/`BlockEntityDummyRenderer` — phantoms;
`BlockMirrorRenderer` — nonexistent; `models/pillar`/`models/door` — the former belongs to the
infusion pillar, the latter a phantom string; `BlockSpa.java:69-71`/`water_still` — refuted
doubly). The card posed two routes: (1) a per-scene `BlockEntityRenderer` registered via
"RegisterRenderersEvent.RegisterRenderers" on the MOD bus, or (2) a "ModelData /
BlockStateRenderer" route. Measured on the compiled NeoForge **21.1.259** jar
(`gradle.properties` `neo_version`), neither name is exact: no top-level `RegisterRenderersEvent`
class exists in the jar (0 hits) and neither does any `BlockStateRenderer` class (0 hits); the
real BER registration site is the nested class
`net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers`, whose
`registerBlockEntityRenderer(BlockEntityType<? extends T>, BlockEntityRendererProvider<T>)`
method (javap-verified) is the hook; `ModelData` does exist
(`net.neoforged.neoforge.client.model.data.ModelData` + `ModelDataManager`) but has zero
consumers in the port (0 hits under `src/main`) and feeds model data — it draws no geometry by
itself. The model-driven route this tree actually uses, and that D-022/D-023 already decided, is
the blockstate-JSON → port-authored-model route. D-017's discipline applies to this decision's
own text: no phantom class names.

**Decision.** Per scene:

1. **Jar — split along the original's own renderer boundary: the stack on the published-model
   route (shipped), the fluid + label a TER.** The two-box stack is fixed geometry the original's
   ISMR draws (`BlockJarRenderer.java:17-45`, `:47-60`) and SPINE-4 already ships it
   (`blockjar.json` variant=0..3 → `blockjar_v0..v3`, the D-022 rule 3 stand-in). The contained
   fluid is continuous per-tile data the ISMR never drew: fill level =
   `amount / maxAmount * 0.625` (`TileJarRenderer.java:110-112`), aspect tint (`:114-116`),
   brightness `max(200, light)` (`:118-123`), the `animatedglow` liquid icon on six faces
   (`:124-131`; `BlockJar.java:59` registers `thaumcraft:animatedglow`), gated on
   `amount > 0` (`:47-50`), plus the aspect-filter label — facing rotation, crooked jitter,
   `textures/models/label.png` quad, `drawTag` (`:52-85`). A blockstate cannot carry a
   0..maxAmount fill meter and ~70 aspect tags; D-023 state-ified the lamps because their
   condition was binary, this one is continuous. The TER attaches to the two registered jar tile
   types (`CatalogEssentiaStorage.java:110-117`, `:146-152` — `TileJarFillable` meta 0,
   `TileJarFillableVoid` meta 3); the brain/node tiles (`TileJarBrain`/`TileJarNode`,
   `BlockJar.java:91-101`) are not shipped in the port, so their scenes (brain model + brine,
   node scale pulse) have no tile to attach to and stay out of slice 4. Sprites:
   `textures/block/animatedglow.png`, `textures/models/label.png` — published rows.

2. **Crystal — TER.** The world art is per-instance seeded geometry: one main shard at size 1.1
   plus five satellite shards at 0.8, each seeded `Random(meta + x + y*z)`, additive blend,
   lightmap `210*shade`, colour from `BlockCustomOreItem.colors[md+1]`
   (`TileCrystalRenderer.java:70-105`, `:41-68`); the original's own ISMR declines world drawing
   (`BlockCrystalRenderer.java:31-33`, `renderWorldBlock` false — inventory-only `:14-29`). No
   model can express it. Attaches to `TILE_CRYSTAL` (`CatalogDecorativeBlocks.java:77`; variants
   0-6 carry `TileCrystal`, `BlockCrystal.java:148-150`); variant 7's `TileEldritchCrystal` is
   not shipped (TC-M6-04f), so its scene stays there. Sprite: `textures/models/crystal.png` —
   published row. The `blockcrystal_cluster` stand-in (all 8 variants) stays until the art lands.

3. **Table — published-model route, no TER.** The tablecloth is pure metadata: fixed geometry
   (`ModelTable.java:12-39` — top 16×4×16, two legs 4×8×4, crossbar 16×4×8, rendered at 0.0625
   scale), gated `md < 6` (`TileTableRenderer.java:22`), one extra 90° Y-rotation at meta 1
   (`:27-29`), bind `textures/models/table.png` (`:24`), `renderAll()` (`:32`). Every input is a
   blockstate property — D-023's principle applies in full: a state-addressable appearance ships
   as a published block state + port-authored model, and a TER here would add per-frame cost for
   nothing. The research-table contents the original drew (inkwell + notes,
   `BlockTableRenderer.java:20-23`) are item-side appearance — BD-17 / `t_f04c44fb`, out of
   slice-4 scope. Sprite: `textures/models/table.png` — published row. The `blocktable_table`
   stand-in stays until the cloth variants land.

4. **Armourer's stand / dummy — declined; no route.** The card's citations are phantoms:
   `BlockArmourersStandRenderer` and `BlockEntityDummyRenderer.java` exist nowhere in
   `reference/decompiled/` (0 files, 0 content hits tree-wide including baubles — the audit's
   exhaustive search); the only armour renderers in 4.2.3.5 are golem gear models and armour
   items. The port ships no armour-stand block (0 hits under `src/main`). There is no scene to
   route: nothing to register, nothing to model, no sprite to publish. The decline is recorded,
   not silent — it stands unless a new source is found.

5. **Mirror + portal quad — split: the frame on the model route (shipped), the pane + portal a
   TER.** The meta-6 frame-icon swap (`mirrorframe`/`mirrorframe2`, `BlockMirror.java:48-50`
   getIcon) is state-addressable and SPINE-4 already ships it (`blockmirror.json` +
   `blockmirror_v0..v11`, D-022). The pane and portal are tile-driven: linked/unlinked pane quads
   (`textures/blocks/mirrorpanetrans.png` `TileMirrorRenderer.java:621` / `mirrorpane.png`
   `:627-630`) and six directional portal-tunnel renderers (`textures/misc/tunnel.png` `:27`,
   `particlefield.png` `:28`; `drawPlaneYPos` `:34-122` … `drawPlaneXPos` `:479-574`), all riding
   the tile's link state + orientation (`:575-645`, `:646`). Link state is tile-to-tile — not
   state-addressable; the port's `TileMirror`/`TileMirrorEssentia` track it. One renderer instance
   serves both tile classes, as in the original (`ClientProxy.java:496-498`). Sprites:
   `mirrorpane`, `mirrorpanetrans`, `tunnel`, `particlefield` — published rows.
   **Prerequisite (measured on main):** the mirror `BlockEntityType`s exist
   (`CatalogFurniture.java:142-147`) but `wireDeviceTiles` registers no tile factory for the
   mirror variants — a placed mirror currently spawns no tile, so a TER would have nothing to
   render; the implementation card wires variants 0-5 → `TileMirror`, 6-11 → `TileMirrorEssentia`
   first (the unmerged attempt-2 WIP did exactly this; its salvage is not a settled
   implementation). Phantom names that must never be cited: `BlockMirrorRenderer`
   (nonexistent), `models/pillar` (belongs to `TileInfusionPillarRenderer.java:17,28` — the
   infusion pillar, a different block), `models/door` (0 hits tree-wide).

6. **Spa water — no port-side renderer; the platform's fluid renderer draws it.** The spa's water
   surface is a placed fluid block: `TileSpa.func_145845_h` places fluid above the spa every 40
   ticks (`TileSpa.java:174-205` — 5×5 scan `:189-198`, mix ON → `blockFluidPure` `:182-183`, mix
   OFF → the tank fluid's own block `:185`), rendered by the platform's fluid renderer; the
   original ships no water sprite (`water_still`: 0 hits tree-wide — the card's
   `BlockSpa.java:69-71` cite is refuted doubly: no such file, no such string) and registers no
   spa TER (`ClientProxy` carries no `TileSpaRenderer`; `GuiSpa` `:376`). The port's `TileSpa`
   already implements the placement (`tiles/TileSpa.java` javadoc `:30-34`; `TILE_SPA` binds
   `blockstonedevice` meta 11, `CatalogFurniture.java:166-168`, `:249`). Route: keep the
   placement green and let vanilla fluid rendering draw the surface — no TER, no custom model, no
   sprite. This overrides the unmerged salvage WIP's "spa water: TER" idea (pre-audit; the audit
   found no spa TER and no water sprite in the original). The mutation probe
   (`spawaterfollowsthetank`) measures the placed fluid against the tank, not renderer pixels.

**The bus rule — applies to every TER above (scenes 1, 2, 5).**

1. Register through `EntityRenderersEvent.RegisterRenderers#registerBlockEntityRenderer` — the
   nested class that actually exists on 21.1.259; the card body's "RegisterRenderersEvent
   .RegisterRenderers" names a class absent from the compiled jar (measured), and D-017's
   phantom-class rejection applies to this decision's own vocabulary.
2. MOD bus: `@EventBusSubscriber(modid = ThaumcraftClassic.MOD_ID,
   bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)`. FML's default bus is the game bus,
   where these events never fire — the `OreBlockColors` lesson D-023 rule 6 recorded for colour
   subscribers bites renderer registration identically: a subscriber missing `bus = Bus.MOD` is
   silently dead. `main`'s precedent: `client/entity/ModEntityRenderers.java:84`.
3. `Dist.CLIENT`: renderer classes must never load on a dedicated server or the game-test server.
4. Gate consequence: the implementation cards' probes must extend D-023's source-text probe shape
   (which fails any `RegisterColorHandlersEvent` subscriber omitting the bus) to every
   `EntityRenderersEvent.RegisterRenderers` subscriber.

**Constraints restated.** D-004: all render code is port-authored and committed;
`reference/assets/` ships textures/lang/sounds/shader only — never copy model files, never copy
PNGs (the original's `ModelTable`/`ModelJar`/`ModelBrain` classes are transcribed as port-authored
geometry/plan code; the cloth model and every stand-in are port-authored JSON). Published-sprite
contract (D-022 rule 4): every sprite a model or renderer names must be a published row of
`docs/asset-mapping.csv`; verified for this decision — `animatedglow`, `models/label.png`,
`models/crystal.png`, `models/table.png`, `blocks/mirrorpane.png`, `blocks/mirrorpanetrans.png`,
`misc/tunnel.png`, `misc/particlefield.png` are all published rows; the slice-4 card's
unpublished sprite set carries no asset-mapping row at all (measured: 0 hits across `docs/`) and
no route above names it — none may. No new dependencies.

**Consequences.** `t_cf6613be` (jar + crystal) and `t_9a611ffb` (table + mirror + spa) build on
these routes; the armature scene stays declined; the spa route overrides the salvage WIP, whose
other five scene routes this entry confirms (its javadoc's "D-021" label is rewritten to D-024 at
landing, per the provenance-note precedent). BD-58 is the ledger row owning the remaining
dynamic-appearance cells; the slice-4 cards' "BD-18 TER cell" label predates the D-021 ledger
reconcile (`main`'s BD-18 is the taint row), so the docs card narrows the right cell. RED→GREEN
gates, the mutation proof and the Curio-less leg belong to `t_9b8c0c39` / `t_f8616fa1`; the
citation audit recorded the green baseline at the parent tip (build exit 0,
`runGameTestServer` 139/139) — slice-4's RED arises at the implementation cards' probe commits.

**Gate evidence for this entry (docs-only).** `JAVA_HOME=~/opt/jdk21 ./gradlew --no-daemon
--rerun-tasks build` → exit 0 (the doc-contract tests, `BehavioralDeviationLedgerContractTest`
7/7 and `ContentMappingIdContractTest` included, green with the entry; unit census from the XML:
**1324 tests / 0 failures / 0 errors / 2 pre-existing skips**, 139 result files);
`python3 scripts/check_docs_cites.py` → exit 0 ("155 cites, 0 stale, 0 legacy"); the
conflict-marker grep → empty. Decision facts measured: javap on the compiled NeoForge 21.1.259
jar (`registerBlockEntityRenderer` present; `RegisterRenderersEvent`, `BlockStateRenderer`
absent); port greps (0 `ModelData` consumers; the mirror tile factory unwired; 0 armour-stand
hits; the unpublished sprite set absent from `docs/`); citation audit `t_54f3d1e7` (workspace
table).

## D-025 — Static custom-renderer items port as baked element models over the original model textures, not as client item renderers (BD-17 follow-up, `t_3b8cd6dd`)

**Status: Accepted.**

**Numbering.** The card named no D-number; `main` owns D-001..D-024 (max D-024,
`t_843a3456`), so under the append-don't-renumber rule (D-021) this decision appends
as **D-025**. Sibling BD-17 lanes running in parallel (`t_acdb5314` jar/thaumometer
items, `t_af3c986a` per-meta families) may also append D-rows; the landing card
(`t_881b000b`) reconciles numbers if they collide.

**Context.** 4.2.3.5 drew two of the port's items through custom renderers.
`ItemTrunkSpawnerRenderer` (registered at `ClientProxy.java:404`) drew the vanilla
`ModelChest` over `textures/models/trunk.png` (`ItemTrunkSpawnerRenderer.java:26,39`);
the vanilla chest boxes are copied box-for-box by TC's own `ModelTrunk.java:15-33` —
lid 14x5x14 at texture (0,0) rotation point (1,7,15), body 14x10x14 at texture (0,19)
rotation point (1,6,1), knob 2x4x1 at texture (0,0) rotation point (8,7,15), texture
64x64 — and match the 1.12.2 MCP `ModelChest` verbatim. `TileArcaneWorkbenchRenderer`
(a TER, `TileArcaneWorkbenchRenderer.java:23,27`) drew `ModelArcaneWorkbench` over
`textures/models/worktable.png`: top 16x8x16 at texture (0,0) rotation point (-8,0,-8),
base 16x4x16 at texture (0,32) rotation point (-8,12,-8), four legs 4x4x4 at texture
(72,0) (`ModelArcaneWorkbench.java:14-53`), texture 128x64. SPINE-3 (D-018 clause 3)
shipped flat sprites for these ids as an explicit stopgap — "because the port ships no
item renderer — stated in the model, the CSV rows and BD-17". This card closes that gap.

Both originals draw STATIC geometry: the trunk renderer draws a closed chest with no
per-frame state (its only variable is the EQUIPPED-type translate; the lid never
animates for the item), and the workbench TER draws a fixed table (the wand flourish at
`:29-42` is tile-data-driven and belongs to the block's world rendering, not the item).

**Decision.**

1. **Baked element models, not client item renderers.**
   `models/item/trunkspawner.json` carries the chest as three element boxes — body
   [1,0,1]-[15,10,15], lid [1,9,1]-[15,14,15] (the original's 1-unit rim overlap kept),
   knob [7,7,0]-[9,11,1] on the north face — and `models/item/tilearcaneworkbench.json`
   carries the table as six boxes — top [0,8,0]-[16,16,16], base [0,0,0]-[16,4,16],
   four 4x4x4 corner legs at y[4..8]. 1.7.10 model space is +Y-down (`ModelBiped`'s
   head sits at y[-8..0] and renders upright); the chest converts as
   `item_y = 16 - model_y`, the table through the TER's own placement (translate y+1.0,
   rotate 180 about X: `item = (model+8, 16-model_y, 8-model_z)`). The port registers
   NO `IClientItemRenderer` (measured: 0 hits for `IClientItemRenderer`/
   `RegisterItemRenderers` in `src/main/java` on `main`), so no shared renderer
   registration is touched and the sibling lanes' per-meta mechanism (D-018 model/tint
   hooks + the `custom_model_data` mirror) stays the only appearance mechanism.
2. **The parent is `minecraft:block/block`, never `minecraft:item/generated`.**
   Measured in the 1.21.1 decompiled sources: `ModelBakery.loadBlockModel` maps
   `builtin/generated` to GENERATION_MARKER, and the bake routes any model rooted there
   through `ItemModelGenerator.generateBlockModel`, which rebuilds the element list from
   layer0..layer4 ONLY — declared `elements` are dropped, and a model with no layer0
   renders nothing. `block/block` is the vanilla element-model root (gui_light + display
   transforms, no textures of its own; measured in the 1.21.1 client jar). The prior-art
   branch (`wt/t_f04c44fb` @ `675871a`) shipped its trunkspawner box model under
   `minecraft:item/generated` — structurally gate-green but bake-invisible; this decision
   and `PortedRendererItemModelsTest` pin the trap shut.
3. **UVs are the 1.7.10 `ModelBox` unwrap on the original texture sizes**, expressed in
   the 1.21.1 uv convention — texture pixels on the 16-grid (measured:
   `models/block/button_pressed.json` in the 1.21.1 client jar maps its 5..11 x 6..10
   top face to uv [5,6,11,10] on the 16x16 stone texture). trunk.png 64x64 → u=v=px/4;
   worktable.png 128x64 → u=px/8, v=px/4. Side-row order west|north|east|south (the
   `ModelBox` constructor's quads i[0..5]); both textures are symmetric under
   re-ordering of the side row (worktable: verified repeating wood/felt pattern; trunk:
   the lid's metal bands land on west+east exactly where the unwrap puts them — px x=0
   and x=40 of the y[14..19] side row), so the mapping is visually pinned, not assumed.
   The `y_max` face's v-flip in the original quad is not replicated — invisible on the
   wood/felt grain, noted for the record.
4. **The blocker check held: both sprites are published rows.** `docs/asset-mapping.csv`
   on `main` (lines 1044/1079): `textures/models/trunk.png` →
   `ItemTrunkSpawnerRenderer (item); RenderTravelingTrunk (entity-render);
   models/item/trunkspawner.json (SPINE-3)` and `textures/models/worktable.png` →
   `TileArcaneWorkbenchRenderer (block-entity); models/item/tilearcaneworkbench.json
   (SPINE-3); ... SPINE-4: tilearcaneworkbench` — both ARR-overlay with path-literal
   evidence. No new PNG ships (D-004); the models name the published overlay paths.
   (The card cites the `items`→`item` / `blocks`→`block` remap as "D-005"; on `main`
   that remap is cited inside D-018 clause 2 and enforced by
   `scripts/check_asset_paths.py` gate 2 — `main`'s D-005 section is the Baubles
   decision and the remap has no section of its own. Noted, not renumbered.)
5. **Scope boundary.** The workbench block's world rendering stays SPINE-4's stand-in
   (blockstate → `block/tilearcaneworkbench_bench`, cube_all woodplain); the ITEM now
   carries the 3D table the original's TER drew in-world. The original's item itself was
   a flat woodplain face (`BlockTable.java:45,50-51` — the icon the block item drew);
   this card follows the card's goal (the original 3D-ish model presentation on the
   item) and records the divergence. The block-side 3D rendering belongs to the BD-58/
   TER lane, not this card. No registered id changes (both ids already existed).

**Verification.** RED: `PortedRendererItemModelsTest` 2/3 failed against the flat
models — "trunkspawner must parent minecraft:block/block ... expected:
<minecraft:block/block> but was: <minecraft:item/generated>". GREEN on
`wt/t_3b8cd6dd`: the test class 3/3; `./gradlew build` exit 0 (**1327 unit tests /
0 failures / 0 errors / 2 skipped** over 140 XML — main's 1324 + the 3 new arms;
`checkAssetPathsCodeOnlyJar` + `checkAssetPathsOverlayJar` both ran);
`runGameTestServer` exit 0 **All 608 required tests passed** with `ItemModelCoverage-
GameTest` green (107/107 items modelled, 0 broken chains) and overlay sprite
resolution **120 refs / 0 unresolved** (the `.worktrees/reference` symlink feeds the
real overlay tree into worktree builds, so probe 4 gated this card's sprites);
`-Ptc.noCurios runGameTestServer` exit 0 **All 608 required tests passed**.
Mutations: M1 — `trunkspawner.json` restored from `origin/main` (flat generated art) →
test exit 1, 2 failures naming the model; M2 — leg1 up-face uv v1 shifted 0→0.5 →
test exit 1, 1 failure (`uvRectsFollowTheModelBoxUnwrap...`); both restored
sha256-identical and re-run green.

## D-026 — Per-meta appearance ships as item-model overrides keyed on the custom_model_data mirror of item_meta, plus MOD-bus color handlers for the tinted families — not per-meta ids, not client item renderers (BD-17 closeout, `t_881b000b`)

**Status: Accepted.**

**Numbering.** `main` owns D-001..D-024; the sibling BD-17 lane appended D-025 (`t_3b8cd6dd`, baked element
models for the two static renderer items); no sibling appended past it, so under the append-don't-renumber
rule (D-021) this decision appends as **D-026**.

**Context.** BD-17 recorded that 4.2.3.5 gives meta-carrying families a distinct icon (and sometimes a
distinct renderer) per meta, while the port registers one id per family with one model (D-018 clause 1) —
so every meta of a family drew the meta-0 art and the four custom-renderer items used flat art. The fix
lanes (t_4822af29 RED gate, t_af3c986a sprite+tint families, t_acdb5314 jar/thaumometer, t_3b8cd6dd
trunk/workbench, t_d9ff8c69 names+tabs) closed the item-side half; this decision records the mechanism
they converged on. The expected set was never hardcoded: `PerMetaAppearanceExpectations.java` (generated
by `scripts/derive_per_meta_expectations.py` from the 4.2.3.5 decompile, drift-gated by `--check`) names
the 9 appearance + 5 text families with file:line citations, and `PerMetaAppearanceGameTest` turned RED→GREEN
as the mechanisms landed (RED baseline: 4 families failing; GREEN: 9 families, 0 failing).

**Decision.**

1. **Item-model overrides keyed on `minecraft:custom_model_data`, mirrored from `thaumcraft:item_meta`.**
   One registered id per family stays (D-018 clause 1 — per-meta ids were rejected: they churn the catalog,
   the lang keys, the creative tab, `content-mapping.csv` and the loot/recipe data).
   `ItemMetaAppearance.mirror(stack, meta)` writes the authoritative `item_meta` component and the
   `minecraft:custom_model_data` mirror in one call from every meta-carrying factory, so label and sprite
   can never disagree. The family base model carries the `overrides` array; per-meta models live under
   `models/itemmeta/` (never `models/item/`, so `ItemModelCoverageGameTest`'s dead-model converse never
   sees them).
2. **The override predicate is a JSON OBJECT.** Measured against the 1.21.1 jar: `ItemOverride$Deserializer`
   reads `predicate` via `GsonHelper.getAsJsonObject` + `ResourceLocation.parse` + `convertToFloat`, and
   the only int-component model property `ItemProperties` registers is `minecraft:custom_model_data`
   (`thaumcraft:item_meta` is NOT a registered model predicate). The flat form
   (`"predicate": "custom_model_data", "value": N`) the prior-art branch (`wt/t_f04c44fb` @ `675871a`)
   ships is rejected at load in a real client and would silently render meta-0 art;
   `DynamicItemAppearanceTest` pins the object form. Override values ascend (the matcher picks the closest
   value at or below the stack's).
3. **Tinted families tint; they do not swap sprites.** The artifact's tint halves (`itemessence` per-aspect
   overlay, `itemshard` ore colours, `itemresource` meta-13 label band) ship as MOD-bus color handlers
   reading the stack's own carried state (the aspect component) — the 1.21.1 form of the original's
   `getRenderPasses`/tint passes. Scoped to the three artifact families with a recorded colour half;
   bauble/crystal/wisp/mana-bean tints belong to families the artifact does not measure.
4. **Dynamic renderer items resolve from the stack, not a renderer.** The filled jar mirrors a
   `(isVoid?8:0)+fillBucket` key at stack()/dropFor() and resolves 10 object-form overrides (jar block
   elements + liquid box at the bucket height, liquid faces on tintindex 1) tinted with the carried
   aspect's color; the thaumometer gains the `thaumcraft:scan_reading` component the client scan loop
   writes/clears, selecting a reading-variant override tinted with the reading's aspect color. No TESR, no
   `IClientItemRenderer` (the port ships none — D-025).
5. **Per-meta text is a component function.** Display names and creative-tab entries resolve from
   `item_meta`/`block_state` (lang keys verbatim from the original, e.g. `blockjar`'s four
   `tile.blockJar.<meta>.name` keys); `PerMetaTabContent` is the 1.21.1 form of `getSubItems`. No new
   registry ids.
6. **Constraints honoured.** D-004 (overlay-only): zero new PNGs; every sprite named by the new models is a
   published `docs/asset-mapping.csv` row, pinned by the unit arms + `checkAssetPaths*`. D-018: one id per
   family; the models are port-authored. The asset-mapping layout (`items`→`item`, `blocks`→`block`) is
   cited inside D-018 clause 2 and enforced by `scripts/check_asset_paths.py` gate 2 — the closeout card's
   "D-005" label for that remap does not match main's D-005 section (Baubles); same note as D-025, not
   renumbered.
7. **Gates.** `ItemModelCoverageGameTest` stays green (107/107, 0 broken chains) under the new override
   models; `generate_itemmeta_models.py --check` (build gate `checkItemMetaModels`) derives the four sprite
   families' models from the artifact and — as of this closeout — treats a committed `models/itemmeta/`
   model named by a base model's overrides array as OWNED by that mechanism (the sibling dynamic lanes pin
   theirs from there), reddening only on a file neither the table derives nor any overrides array names.
   Mutation proofs per lane are recorded on their cards; the closeout re-ran the three legs on the
   integrated tree (quotes in the closeout commit message).

**Fidelity impact.** The measured families now resolve a distinct selection per meta server-side; pixel
rendering itself is not headless-verifiable (the game-test harness is a dedicated server), so the
structural pin + cited original geometry is the verifiable proxy. The recorded residuals stay in BD-17's
row (BD-58 dynamic block look, the warded-glass 47-frame client selection, the empty-phial overlay,
jar-fill quantization, scanner box approximation, reading-hue expression, AspectFilter label icon,
workbench-block stand-in).
