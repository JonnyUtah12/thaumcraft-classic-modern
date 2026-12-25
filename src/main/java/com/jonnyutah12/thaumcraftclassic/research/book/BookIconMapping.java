package com.jonnyutah12.thaumcraftclassic.research.book;

import java.util.Map;

/**
 * BOOK-R4 (t_a8ae6950): the research icon's original item id to port item id
 * join, compiled from the {@code docs/content-mapping.csv} ledger's
 * {@code original_id,new_id} columns (kind {@code item}/{@code block} rows) —
 * the same posture as {@link ResearchRecipeLinks}: the ledger is a build-time
 * document, so the join is compiled in and {@code BookIconMappingTest}
 * re-derives it from the CSV on every build.
 *
 * <p>The shipped graph carries 172 item-icon entries over 67 distinct original
 * ids; 66 of them (171 entries) have a ledger row, and the one without
 * ({@code minecraft:gold_nugget}, 1 entry) is a vanilla id that needs no
 * translation — it maps to itself. An icon whose port id is not a registered
 * item draws no icon (the live registration check lives client-side; the game
 * probe sweeps it against the live registry). The icon's {@code meta} is not
 * part of this join: it rides the port's {@code item_meta} data component at
 * draw time, where BD-17's per-meta model chain resolves the sprite.
 */
public final class BookIconMapping {

    /** The compiled ledger join: original icon item id to port item id. */
    private static final Map<String, String> PORT_ITEM_BY_ORIGINAL = Map.ofEntries(
            Map.entry("Thaumcraft:BlockJarNodeItem", "thaumcraft:blockjarnodeitem"), // 1 entry
            Map.entry("Thaumcraft:BootsTraveller", "thaumcraft:bootstraveller"), // 1 entry
            Map.entry("Thaumcraft:FocusExcavation", "thaumcraft:focusexcavation"), // 1 entry
            Map.entry("Thaumcraft:FocusFire", "thaumcraft:focusfire"), // 1 entry
            Map.entry("Thaumcraft:FocusFrost", "thaumcraft:focusfrost"), // 1 entry
            Map.entry("Thaumcraft:FocusHellbat", "thaumcraft:focushellbat"), // 1 entry
            Map.entry("Thaumcraft:FocusPortableHole", "thaumcraft:focusportablehole"), // 1 entry
            Map.entry("Thaumcraft:FocusPouch", "thaumcraft:focuspouch"), // 1 entry
            Map.entry("Thaumcraft:FocusPrimal", "thaumcraft:focusprimal"), // 1 entry
            Map.entry("Thaumcraft:FocusShock", "thaumcraft:focusshock"), // 1 entry
            Map.entry("Thaumcraft:FocusTrade", "thaumcraft:focustrade"), // 1 entry
            Map.entry("Thaumcraft:FocusWarding", "thaumcraft:focuswarding"), // 1 entry
            Map.entry("Thaumcraft:GolemBell", "thaumcraft:golembell"), // 1 entry
            Map.entry("Thaumcraft:HandMirror", "thaumcraft:handmirror"), // 1 entry
            Map.entry("Thaumcraft:HoverHarness", "thaumcraft:hoverharness"), // 1 entry
            Map.entry("Thaumcraft:ItemAmuletRunic", "thaumcraft:itemamuletrunic"), // 1 entry
            Map.entry("Thaumcraft:ItemAmuletVis", "thaumcraft:itemamuletvis"), // 1 entry
            Map.entry("Thaumcraft:ItemArcaneDoor", "thaumcraft:itemarcanedoor"), // 1 entry
            Map.entry("Thaumcraft:ItemAxeElemental", "thaumcraft:itemaxeelemental"), // 1 entry
            Map.entry("Thaumcraft:ItemBathSalts", "thaumcraft:itembathsalts"), // 1 entry
            Map.entry("Thaumcraft:ItemBottleTaint", "thaumcraft:itembottletaint"), // 1 entry
            Map.entry("Thaumcraft:ItemBowBone", "thaumcraft:itembowbone"), // 1 entry
            Map.entry("Thaumcraft:ItemBucketDeath", "thaumcraft:itembucketdeath"), // 1 entry
            Map.entry("Thaumcraft:ItemCompassStone", "thaumcraft:itemcompassstone"), // 1 entry
            Map.entry("Thaumcraft:ItemEldritchObject", "thaumcraft:itemeldritchobject"), // 3 entries
            Map.entry("Thaumcraft:ItemEssence", "thaumcraft:itemessence"), // 1 entry
            Map.entry("Thaumcraft:ItemGirdleHover", "thaumcraft:itemgirdlehover"), // 1 entry
            Map.entry("Thaumcraft:ItemGirdleRunic", "thaumcraft:itemgirdlerunic"), // 1 entry
            Map.entry("Thaumcraft:ItemGoggles", "thaumcraft:itemgoggles"), // 2 entries
            Map.entry("Thaumcraft:ItemGolemCore", "thaumcraft:itemgolemcore"), // 12 entries
            Map.entry("Thaumcraft:ItemGolemDecoration", "thaumcraft:itemgolemdecoration"), // 8 entries
            Map.entry("Thaumcraft:ItemGolemPlacer", "thaumcraft:itemgolemplacer"), // 9 entries
            Map.entry("Thaumcraft:ItemGolemUpgrade", "thaumcraft:itemgolemupgrade"), // 6 entries
            Map.entry("Thaumcraft:ItemHelmetFortress", "thaumcraft:itemhelmetfortress"), // 1 entry
            Map.entry("Thaumcraft:ItemHelmetVoidFortress", "thaumcraft:itemhelmetvoidfortress"), // 1 entry
            Map.entry("Thaumcraft:ItemHoeElemental", "thaumcraft:itemhoeelemental"), // 1 entry
            Map.entry("Thaumcraft:ItemInkwell", "thaumcraft:iteminkwell"), // 1 entry
            Map.entry("Thaumcraft:ItemNugget", "thaumcraft:itemnugget"), // 11 entries
            Map.entry("Thaumcraft:ItemPickaxeElemental", "thaumcraft:itempickaxeelemental"), // 1 entry
            Map.entry("Thaumcraft:ItemPrimalCrusher", "thaumcraft:itemprimalcrusher"), // 1 entry
            Map.entry("Thaumcraft:ItemResource", "thaumcraft:itemresource"), // 8 entries
            Map.entry("Thaumcraft:ItemRingRunic", "thaumcraft:itemringrunic"), // 3 entries
            Map.entry("Thaumcraft:ItemSanityChecker", "thaumcraft:itemsanitychecker"), // 1 entry
            Map.entry("Thaumcraft:ItemSanitySoap", "thaumcraft:itemsanitysoap"), // 1 entry
            Map.entry("Thaumcraft:ItemShovelElemental", "thaumcraft:itemshovelelemental"), // 1 entry
            Map.entry("Thaumcraft:ItemSwordElemental", "thaumcraft:itemswordelemental"), // 1 entry
            Map.entry("Thaumcraft:ItemThaumometer", "thaumcraft:itemthaumometer"), // 1 entry
            Map.entry("Thaumcraft:ItemThaumonomicon", "thaumcraft:itemthaumonomicon"), // 1 entry
            Map.entry("Thaumcraft:PrimalArrow", "thaumcraft:primalarrow"), // 1 entry
            Map.entry("Thaumcraft:TrunkSpawner", "thaumcraft:trunkspawner"), // 1 entry
            Map.entry("Thaumcraft:WandCap", "thaumcraft:wandcap"), // 5 entries
            Map.entry("Thaumcraft:WandCasting", "thaumcraft:wandcasting"), // 2 entries
            Map.entry("Thaumcraft:WandRod", "thaumcraft:wandrod"), // 17 entries
            Map.entry("Thaumcraft:blockChestHungry", "thaumcraft:blockchesthungry"), // 1 entry
            Map.entry("Thaumcraft:blockCosmeticSolid", "thaumcraft:blockcosmeticsolid"), // 4 entries
            Map.entry("Thaumcraft:blockCustomOre", "thaumcraft:blockcustomore"), // 1 entry
            Map.entry("Thaumcraft:blockCustomPlant", "thaumcraft:blockcustomplant"), // 2 entries
            Map.entry("Thaumcraft:blockEssentiaReservoir", "thaumcraft:blockessentiareservoir"), // 1 entry
            Map.entry("Thaumcraft:blockJar", "thaumcraft:blockjar"), // 3 entries
            Map.entry("Thaumcraft:blockLifter", "thaumcraft:blocklifter"), // 1 entry
            Map.entry("Thaumcraft:blockMetalDevice", "thaumcraft:blockmetaldevice"), // 8 entries
            Map.entry("Thaumcraft:blockMirror", "thaumcraft:blockmirror"), // 2 entries
            Map.entry("Thaumcraft:blockStoneDevice", "thaumcraft:blockstonedevice"), // 9 entries
            Map.entry("Thaumcraft:blockTable", "thaumcraft:blocktable"), // 4 entries
            Map.entry("Thaumcraft:blockTube", "thaumcraft:blocktube"), // 4 entries
            Map.entry("Thaumcraft:blockWoodenDevice", "thaumcraft:blockwoodendevice") // 4 entries
    );

    private BookIconMapping() {
    }

    /**
     * The port item id an original icon item id maps to, or {@code null} when
     * the ledger has no row and the id is not already a vanilla id. Vanilla
     * ({@code minecraft:}) ids are their own port ids (D-001 lowercases only
     * the {@code Thaumcraft} namespace).
     */
    public static String portItem(String originalItem) {
        if (originalItem == null) {
            return null;
        }
        String mapped = PORT_ITEM_BY_ORIGINAL.get(originalItem);
        if (mapped != null) {
            return mapped;
        }
        return originalItem.startsWith("minecraft:") ? originalItem : null;
    }

    /** True when the id has a compiled ledger row (as opposed to vanilla identity). */
    public static boolean isLedgerMapped(String originalItem) {
        return PORT_ITEM_BY_ORIGINAL.containsKey(originalItem);
    }

    /** The compiled table, for the ledger-consistency gate. */
    public static Map<String, String> ledgerJoin() {
        return PORT_ITEM_BY_ORIGINAL;
    }
}
