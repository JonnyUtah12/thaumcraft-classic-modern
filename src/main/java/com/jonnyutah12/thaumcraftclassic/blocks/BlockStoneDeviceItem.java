package com.jonnyutah12.thaumcraftclassic.blocks;

import com.jonnyutah12.thaumcraftclassic.items.PerMetaTabContent;
import net.minecraft.world.level.block.Block;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Block item for {@link BlockStoneDevice} (content-mapping.csv row
 * {@code thaumcraft:blockStoneDevice}, item_class=BlockStoneDeviceItem).
 *
 * <p>The original registered an {@code ItemBlock} per device block whose only
 * logic was the creative-tab meta listing; the sub-kind names came from the
 * {@code tile.<id>.<meta>.name} keys (e.g. {@code tile.blockStoneDevice.0.name=Alchemical Furnace}, {@code .1.name=Arcane Pedestal}, {@code .12.name=Arcane Spa}). TC-M7-01b restores
 * those names through {@link VariantBlockItem}, which reads the stack's
 * {@code variant} value; the creative-tab listing is {@link #tabMetas()} — the original's
 * {@code getSubBlocks} meta set, landed by TC-M7-01-r7 (t_b53c8766).</p>
 *
 * <p>The original's metas 3/4 (infusion pillars) drop {@code blockCosmeticSolid} — {@link BlockStoneDevice#getDrops} keeps that, so a pillar stack names the cosmetic block, as in the original.</p>
 */
public class BlockStoneDeviceItem extends VariantBlockItem implements PerMetaTabContent {

    /** The original's {@code getSubBlocks} meta set ({@code BlockStoneDevice.java}); the
     * {@link LinkedHashSet} keeps the original's tab display order verbatim. */
    public static final Set<Integer> TAB_METAS = Collections.unmodifiableSet(
            new LinkedHashSet<>(java.util.Arrays.asList(0, 1, 2, 5, 8, 9, 10, 11, 12, 13, 14)));

    @Override
    public Set<Integer> tabMetas() {
        return TAB_METAS;
    }

    public BlockStoneDeviceItem(final Block block, final Properties properties) {
        super(block, properties);
    }
}