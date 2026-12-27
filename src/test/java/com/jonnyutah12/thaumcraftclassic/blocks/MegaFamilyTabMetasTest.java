package com.jonnyutah12.thaumcraftclassic.blocks;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * TC-M7-01-r7 (t_b53c8766): the mega-block families enumerate the original's
 * {@code getSubBlocks} meta sets verbatim in the creative tab — the sets and
 * the order (the original's tab order is its add-order, kept through
 * {@link java.util.LinkedHashSet}). Each expectation cites the original
 * block class's {@code func_149666_a}.
 */
class MegaFamilyTabMetasTest {

    private static List<Integer> orderOf(final Set<Integer> metas) {
        return new ArrayList<>(metas);
    }

    @Test
    void stoneDeviceListsTheOriginalSubBlocks() {
        // BlockStoneDevice.java:180-192: 0,1,2,5,8,9,10,11,12,13,14.
        assertEquals(List.of(0, 1, 2, 5, 8, 9, 10, 11, 12, 13, 14),
                orderOf(BlockStoneDeviceItem.TAB_METAS));
    }

    @Test
    void metalDeviceKeepsTheOriginalAddOrder() {
        // BlockMetalDevice.java: the add-order is NOT sorted — 0,1,5,7,8,13,
        // 9,3,12,14,2 — and the tab shows that order.
        assertEquals(List.of(0, 1, 5, 7, 8, 13, 9, 3, 12, 14, 2),
                orderOf(BlockMetalDeviceItem.TAB_METAS));
    }

    @Test
    void tableListsPedestalTableAndDeconstruction() {
        // BlockTable.java: 0, 14, 15.
        assertEquals(List.of(0, 14, 15), orderOf(BlockTableItem.TAB_METAS));
    }

    @Test
    void crystalListsAllSevenGems() {
        // BlockCrystal.java: for 0..6.
        assertEquals(List.of(0, 1, 2, 3, 4, 5, 6), orderOf(BlockCrystalItem.TAB_METAS));
    }

    @Test
    void candleListsAllSixteenColours() {
        // BlockCandle.java: for 0..15.
        assertEquals(16, BlockCandleItem.TAB_METAS.size());
        assertTrue(BlockCandleItem.TAB_METAS.containsAll(Set.of(0, 5, 9, 14, 15)));
    }

    @Test
    void cosmeticSolidSkipsTheUnlistedMetas() {
        // BlockCosmeticSolid.java: 0-9, 11, 12, 14, 15 (10 and 13 unlisted).
        assertEquals(List.of(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 11, 12, 14, 15),
                orderOf(BlockCosmeticSolidItem.TAB_METAS));
    }

    @Test
    void cosmeticOpaqueListsThreeMetas() {
        // BlockCosmeticOpaque.java: 0, 1, 2.
        assertEquals(List.of(0, 1, 2), orderOf(BlockCosmeticOpaqueItem.TAB_METAS));
    }

    @Test
    void slabsListEveryType() {
        // BlockCosmeticWoodSlab.java / BlockCosmeticStoneSlab.java: every type.
        assertEquals(2, BlockCosmeticWoodSlabItem.TAB_METAS.size());
        assertEquals(2, BlockCosmeticStoneSlabItem.TAB_METAS.size());
    }

    @Test
    void woodenDeviceListsTheOriginalSubBlocks() {
        // BlockWoodenDevice.java: 0,1,2,4,5,6,7,8 (meta 3 unlisted). The same
        // getSubBlocks also appended 16 meta-8 banner-colour stacks — those are
        // extra tab STACKS, not extra metas, and ship as
        // BlockWoodenDeviceItem.extraTabStacks (TC-M7-01-r7e, t_11f1443a).
        assertEquals(List.of(0, 1, 2, 4, 5, 6, 7, 8),
                orderOf(BlockWoodenDeviceItem.TAB_METAS));
    }
}