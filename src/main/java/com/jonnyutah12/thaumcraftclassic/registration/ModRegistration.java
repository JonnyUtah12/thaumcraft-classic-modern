package com.jonnyutah12.thaumcraftclassic.registration;

import com.jonnyutah12.thaumcraftclassic.casting.EffectPerformers;
import com.jonnyutah12.thaumcraftclassic.casting.FocusSpells;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogArcaneWorkbench;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogArmor;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogBaubles;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogCultists;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogThaumatorium;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogDecorativeBlocks;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogCrucible;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogEntities;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogDevices;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogEldritchCrab;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogEldritchGuardian;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogEldritchRealm;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogMindSpider;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogVillagerProfessions;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogOuterLands;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogEssentiaStorage;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogFoci;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogEssentiaTransport;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogFurniture;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogGolems;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogInfusion;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogMobSpawns;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogPech;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogResearchBook;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogResources;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogMagicalWood;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogTaint;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogTaintMobs;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogTrinketsLoot;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogWandRecipes;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogWands;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.M3ResearchContent;
import net.neoforged.bus.api.IEventBus;

/**
 * Central wiring for every registration holder in the mod (TC-M2-01).
 *
 * <p>All {@code DeferredRegister}s must be attached to the mod event bus from
 * the mod constructor, before any {@code RegisterEvent} fires — attaching one
 * later throws "DeferredRegister ... registered too late". This class is the
 * single ordering point; the mod constructor calls {@link #init(IEventBus)}
 * once.</p>
 *
 * <h2>Ordering</h2>
 * NeoForge drives the actual per-registry order itself (GameData fires
 * {@code RegisterEvent} per registry: data components, then vanilla order —
 * blocks before items before block entities — then modded registries). The
 * order below mirrors that dependency chain for readability and safety:
 * <ol>
 *   <li>data components — items reference component types at construction;</li>
 *   <li>blocks;</li>
 *   <li>items — block items reference block holders;</li>
 *   <li>block entities — bound to block holders;</li>
 *   <li>entities, mob effects, particles — independent leaf registries;</li>
 *   <li>creative tabs — reference item/block holders.</li>
 * </ol>
 * Holders owned by other milestones (player attachments TC-M2-02, sound
 * events TC-M7-05) are registered from the mod constructor around this call;
 * they are independent of the block/item chain and must be registered exactly
 * once — do not duplicate them here.
 *
 * <p>{@link ModEnchantments} is deliberately absent: enchantments are a
 * datapack registry in 1.21.1 and are not bus-registered (see its javadoc).
 * Custom registries for aspects, research, wand components and node
 * types/modifiers are created by their feature milestones via
 * {@code NewRegistryEvent} + their own DeferredRegister, following this same
 * constructor-time rule; their registry keys are pinned in
 * docs/architecture/registration.md.</p>
 *
 * <p>The id contract for everything registered is the {@code new_id} column of
 * docs/content-mapping.csv, guarded by ContentMappingIdContractTest (unit) and
 * RegistrationGameTest (in-game). See docs/architecture/registration.md.</p>
 */
public final class ModRegistration {

    /** Set by the gameTestServer run config; enables {@link TestProbeContent}. */
    public static final String TEST_PROBE_PROPERTY = "thaumcraft.testprobe";

    public static void init(final IEventBus modEventBus) {
        if (Boolean.getBoolean(TEST_PROBE_PROPERTY)) {
            TestProbeContent.init();
        }

        // Feature content holders (append-only): each registers into the
        // shared ModItems holder; class-init trigger only, no new bus wiring.
        CatalogBaubles.init(); // TC-M8-02 bauble items
        CatalogWands.init(modEventBus); // TC-M6-01 wand items + thaumcraft:wand_component registry
        CatalogFoci.init(modEventBus); // TC-M6-02 focus items + the focus pouch; TC-M7-04-m3 adds its menu type
        FocusSpells.registerAll(); // TC-M6-03-s: the ten per-focus spell bodies on the casting seam
        EffectPerformers.registerAll(); // TC-M6-03-p: the effect performers behind every SpellEffects key

        ModDataComponents.DATA_COMPONENT_TYPES.register(modEventBus);
        ModLootNumberProviders.register(modEventBus); // SPINE-1 fortuned_uniform rolls
        ModBlocks.BLOCKS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITY_TYPES.register(modEventBus);
        ModEntities.ENTITY_TYPES.register(modEventBus);
        ModMobEffects.MOB_EFFECTS.register(modEventBus);
        ModParticles.PARTICLE_TYPES.register(modEventBus);
        ModCreativeTabs.CREATIVE_MODE_TABS.register(modEventBus);

        // Catalog cards (TC-M6-04 split, docs/catalog-triage.md rule 3): each
        // card owns one holder class under registration/catalog/ with its own
        // DeferredRegisters and appends exactly one wiring line here.
        // TC-M6-04a: resource/shard/nugget mega-items, food (meat nuggets,
        // triple meat treat, mana bean), wisp/crystal essences, mana pod
        // block + tile entity.
        CatalogResources.init(modEventBus);

        // TC-M5-05c: the magical wood family (blockMagicalLog /
        // blockMagicalLeaves) — the trunk and canopy blocks the tree
        // generators of the same card place.
        CatalogMagicalWood.init(modEventBus);

        // TC-M6-04b: decorative/cosmetic blocks — blockCosmeticOpaque /
        // blockCosmeticSolid / blockCrystal (+ TileCrystal), the four cosmetic
        // stairs, the wood/stone slabs (plus their legacy double-slab ids), the
        // tallow candle, and their variant-carrying block items.
        CatalogDecorativeBlocks.init(modEventBus);

        // TC-M6-04c-s: the shared multi-variant device blocks (blockStoneDevice /
        // blockMetalDevice / blockWoodenDevice / blockAiry) with their block items,
        // this card's standalone device tiles (bellows, sensor, arcane pressure
        // plate, bore + bore base, arcane lamps, nitor, the shared ownership base)
        // and the (block, variant) -> tile suppliers for those metas.
        CatalogDevices.init(modEventBus);

        // TC-M6-04d-s: furniture/storage/display — the table family (blockTable
        // variants incl. the deconstruction table), hungry chest storage with its
        // persisted container inventory, magic box, mirrors (tilemirror/tilemirroressentia),
        // arcane door + key, levitator, and the tiles hosted on sibling device
        // blocks (banner on blockWoodenDevice 8, item grate on blockMetalDevice
        // 5/6, pedestal on blockCosmeticSolid 3/15, wand pedestal + spa on
        // blockStoneDevice 9/11, warding stone/fence), the decon-table/magic-box/spa
        // menus and the specialitemgrate entity; suppliers go through
        // DeviceTileFactory. Research-table tiles/workbench and portable-hole
        // style rows stay on their cards.
        CatalogFurniture.init(modEventBus);

        // TC-M6-04e-s: trinkets / curios tools / loot containers — the old urn
        // and abandoned crate (blockLootUrn / blockLootCrate: rarity carried as
        // the shared ITEM_META component, break-drops from the original Config.
        // initLoot bag tables in loot/LootRoller), treasure bags, the thaumom-
        // eter, essentia resonator, sinister lodestone, magic hand mirror and
        // the traveling-trunk spawner with its hand-mirror and trunk menus
        // (the trunk entity itself stays on TC-M6-06).
        CatalogTrinketsLoot.init(modEventBus);

        // TC-M4-03-s: arcane workbench core — the recipe type + serializer pair
        // the 109 data files under data/thaumcraft/recipe/ resolve through, the
        // workbench block/item + its TileArcaneWorkbench block entity, and vis
        // payment routed through TC-M4-02's cost chain. The GUI (gui_arcane_workbench)
        // stays on TC-M7-04.
        CatalogArcaneWorkbench.init(modEventBus);

        // TC-M4-04-s: infusion altar core — the runic matrix + infusion pillar
        // block entities hosted on blockStoneDevice (its variants 1-4, the
        // arcane pedestal / matrix / two pillar orientations), the (block,
        // variant) -> tile bindings, and the recipe type + serializer pair the
        // 87 data files under data/thaumcraft/recipe/ resolve through. The
        // matrix's client-side particles/runes stay on TC-M7-01 and the essentia
        // jar that feeds it on TC-M4-06.
        CatalogInfusion.init(modEventBus);

        // TC-M4-05-s: crucible (alchemy) core — the tilecrucible block entity
        // on its blockMetalDevice variant-0 host, and the recipe type +
        // serializer pair the 54 data files under data/thaumcraft/recipe/
        // resolve through. The essentia jar that refills it stays on TC-M4-06.
        CatalogCrucible.init(modEventBus);

        // TC-M6-06-s: the elemental mob family — `thaumcraft:wisp`
        // (EntityWisp) as a real 1.21.1 flying monster with its original
        // hand-rolled AI/navigation (entities/monster/WispAiLogic pins every
        // figure). Renderers stay on TC-M7-03-s, golems on TC-M6-08-s.
        CatalogEntities.init(modEventBus);
        // TC-M6-06-s-b: the taint mob family (taint animals, taintacles, spore
        // chain, thaumic slime, taint spider, falling taint). The spawn-guard
        // ids TaintManager and BlockTaint look up at call time (taintspore,
        // taintswarmer, fallingtaint) land here, flipping those seams on.
        CatalogTaintMobs.init(modEventBus);

        // TC-M4-06-s: essentia extraction + storage — the infernal furnace
        // (base + nozzle) and its smelting-bonus table, the warded/void jars
        // with their jar tiles, the glass phial and the filled-jar item. The
        // tube network that moves essentia between them stays on TC-M4-07.
        CatalogEssentiaStorage.init(modEventBus);

        // TC-M6-07-s: thaumic armour + equipment effects — the two armour
        // materials the original registers (armorMatThaumium / armorMatSpecial)
        // as real ARMOR_MATERIAL registry entries, the four thaumium pieces,
        // the three robe pieces and the goggles of revealing, and their effects
        // through the already-merged contracts: IVisDiscountGear into
        // wands/WornGearDiscounts, IRunicArmor into runic/RunicShielding's
        // armour-slot scan, and IRevealer into nodes/NodeReveal. The boots of
        // the traveller, the thaumostatic harness, the fortress/void/cult
        // families, the robe dye mechanics and the armour models stay on
        // TC-M6-07b / TC-M6-06 / TC-M7-01.
        CatalogArmor.init(modEventBus);
        // TC-M5-04-s: taint — the crust/soil/flesh and fibres mega-blocks and
        // their variant items. The Tainted Land biome is a datapack entry
        // (data/thaumcraft/worldgen/biome/), and the spread/conversion rules
        // run in TaintManager; the config keys already live in
        // TcConfigCatalog. Taint cleansing and aura restore stay on the
        // sibling card TC-M5-04b, the taint creatures and the Taint Poison
        // effect on TC-M6-06 / TC-M6-05, and the worldgen biome hook on
        // TC-M5-05.
        CatalogTaint.init(modEventBus);
        // TC-M6-04f-s: the Eldritch realm's content — blockEldritch (11
        // variants) + blockEldritchnothing, their tiles (altar, obelisk, cap,
        // lock, crab spawner, nothing), the pure/death fluids with their
        // blocks and buckets, the Eldritch Objects mega-item, and the
        // taint/dissolve damage types (data/thaumcraft/damage_type). The
        // dimension/portal and structure placement are TC-M6-04f-m; the maze
        // generation shipped in f252c58.
        CatalogEldritchRealm.init(modEventBus);
        // BOOK-1 (t_1e6b18cc): the Thaumonomicon book item — the book's open
        // path. Right-click runs the original's research sync (the siblings of
        // everything completed) and sends the S2C open payload; the browser
        // itself is containerless like the original's GuiScreen, so this card
        // registers NO menu type (BD-22). Pages/navigation stay on BD-13.
        CatalogResearchBook.init(modEventBus);
        // TC-M3-04-s-ii: the research note item (thaumcraft:itemresearchnotes)
        // — the meta-carrying note/discovery family whose right-click finishes a
        // completed note (plus requisition-satisfying siblings) and whose blank
        // discovery note (meta 24/42) rolls findHiddenResearch into a fresh
        // NotePuzzle note or 7-9 knowledge fragments. Its note state is the
        // thaumcraft:research_note component; the hex-grid note screen and the
        // per-meta icons/glint stay on their cards.
        M3ResearchContent.init(modEventBus);
        // TC-M6-08-s: golem content — the five golem items
        // (itemgolemplacer / itemgolemcore / itemgolemupgrade / golembell /
        // itemgolemdecoration) and the thaumcraft:golem entity type
        // (EntityGolemBase substrate; behaviour is TC-M6-08-s-b, GUI and
        // renderers TC-M6-08-s-c). Registering the items makes the shipped
        // GOLEM*/CORE*/UPGRADE*/TINY* crucible, arcane and infusion recipe rows
        // that gate on them live.
        CatalogGolems.init(modEventBus);
        // TC-M6-01-s-b: the wand/sceptre assembly recipes' ingredient type —
        // the JSON form of ArcaneWandRecipe.checkItemEquals (item + original
        // damage value) that the 107 wand + 108 sceptre rows under
        // data/thaumcraft/recipe/ name. The rows themselves ride the
        // CatalogArcaneWorkbench type/serializer pair above.
        CatalogWandRecipes.init(modEventBus);
        // TC-M6-04f-m: the Outer Lands dimension family — the eldritch portal
        // block/tile (thaumcraft:blockPortalEldritch), the maze build sweep
        // (MazeHandler) and the teleporter. The dimension itself is the
        // dimension_type/dimension datapack pair under data/thaumcraft/.
        CatalogOuterLands.init(modEventBus);
        // TC-M7-04-m2c: the thaumatorium window — the TileThaumatorium /
        // TileThaumatoriumTop block entities for blockMetalDevice metas 10/11
        // (the original's createTileEntity), their (block, variant) -> tile
        // bindings through DeviceTileFactory, and the gui_thaumatorium menu
        // type. The machine tick loop / essentia transport stay on the
        // thaumatorium machine card (BD-19).
        CatalogThaumatorium.init(modEventBus);

        // TC-M6-06-s-c3-a: the pech — thaumcraft:pech (EntityPech, monster
        // with its own hand-rolled AI/navigation in PechAiLogic) and
        // thaumcraft:pechblast (EntityPechBlast, the pech wand's projectile).
        // Renderer + spawn egg stay on TC-M7-03-s / TC-M6-06-s-c6; the trade
        // GUI has no menu surface in the port (BD row).
        CatalogPech.init(modEventBus);
        // TC-M4-07-i (t_765fab90, consolidating TC-M4-07-s t_62ddfe14 + TC-M4-07-m t_bd264b62 +
        // TC-M4-07-f t_0d3b1b2a): the essentia transport network — the tube block
        // (thaumcraft:blocktube, the original's metadata 0..7 on a variant property) with the six
        // conduit tiles it hosts (tube, valve, filter, buffer, restricted, directional) and their
        // suction/flow rules. The two machines the original also hosted on this block (metadata 2
        // centrifuge, metadata 7 crystallizer) and the wand/resonator face toggling (the
        // IWandable seam over the tiles' sub-hit cuboids) landed in the same consolidation.
        // The pipe/machine renderers, particles and sounds stay on TC-M7-01/TC-M7-05 and the
        // per-variant item labels on TC-M7-01b.
        CatalogEssentiaTransport.init(modEventBus);

        // TC-M6-06-s-c3-b: the mind spider — thaumcraft:mindspider
        // (EntityMindSpider extends the vanilla spider, with its harmless mode,
        // viewer name, 1200-tick harmless fuse and every drop shut off in
        // MindSpiderAiLogic). The AI switch is forced ON exactly as the
        // original's func_145773_az() = true does, so the inherited spider
        // goals never run. Renderer TC-M7-03-r (t_32366a27, shipped here), spawn
        // egg row TC-M6-06-s-c6.
        CatalogMindSpider.init(modEventBus);

        // TC-M6-06-s-c4a-1: the crimson cultist family — thaumcraft:cultistknight
        // (EntityCultistKnight over the shared, deliberately UNREGISTERED
        // EntityCultist base: the original registers Knight/Cleric/Leader/Portal
        // and no base, and this lane ships the knight alone — the Cleric +
        // GolemOrb half is t_6160444c). Plate + weapon roll + light-gated
        // enchantment and the family goal set ride CultistAiLogic. Renderer
        // TC-M7-03-s, spawn egg row TC-M6-06-s-c6.
        CatalogCultists.init(modEventBus);

        // TC-M6-06-s-c4b-1: the eldritch crab lane — thaumcraft:eldritchcrab
        // (EntityEldritchCrab over Monster: the shell flag that carries armour
        // 5 / speed 0.275 and breaks at half health into a cultist chest plate,
        // the climb onto a bareheaded player, the 10..19-tick mount punch, the
        // spider GroupData spawn pass, the crab-only canAttackTarget and the
        // poison immunity) and thaumcraft:eldritchorb (EntityEldritchOrb, the
        // gravity-free 100-tick orb that bursts on ANY impact for 0.666x the
        // thrower's attack damage plus 160 ticks of weakness). Renderer
        // TC-M7-03, spawn egg row TC-M6-06-s-c6; the guardian and the inhabited
        // zombie are card c4b-2's.
        CatalogEldritchCrab.init(modEventBus);

        // thaumcraft:eldritchguardian (EntityEldritchGuardian, the 50-health
        // gate-warden that fires thaumcraft:eldritchorb 90% of its shots and
        // the wither+warp sonic blast the other 10%) and
        // thaumcraft:inhabitedzombie (EntityInhabitedZombie, the zombie that
        // lands no melee and spawns an Eldritch Crab + XP orbs on death). This
        // catalog also claims the guardian's EldritchMobHost id, which is what
        // turns the eldritch structures' and the warp lane's guardian summon
        // from the documented no-op into the live seam. Renderer TC-M7-03,
        // spawn-egg rows TC-M6-06-s-c6.
        CatalogEldritchGuardian.init(modEventBus);

        // TC-M6-06-s-c6b: the monster roster's biome spawn lists. The five
        // addSpawn calls of ConfigEntities.initEntitySpawns (:157-187) ship as
        // data/thaumcraft/neoforge/biome_modifier/*.json; this holder registers
        // the one code piece they need — the thaumcraft:halloween_spawns
        // serializer behind the calendar-gated Firebat entry (:178-181).
        CatalogMobSpawns.init(modEventBus);

        // TC-M5-05c-fu3 (t_9aff3edb): the wizard and banker villager
        // professions — thaumcraft:wizard / thaumcraft:banker as built-in
        // VillagerProfession entries with workstation-less (PoiType.NONE) job
        // sites, the vanilla NITWIT shape (the original had no job-site block;
        // the numeric villager ids 190/191 retire with config rows 954-955).
        // The 15/12 trade lists ride the trade cards; the village pieces ride
        // the fu1 placement ruling (docs/architecture/worldgen-village-pieces.md).
        CatalogVillagerProfessions.init(modEventBus);

        // Modded registries (TC-M4-01): the aspect registry is created via
        // NewRegistryEvent and its 48 holders attach here, same constructor-
        // time rule as the chain above (docs/aspects.md).
        ModAspects.register(modEventBus);
    }

    private ModRegistration() {
    }
}
