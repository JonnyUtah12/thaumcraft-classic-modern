package com.jonnyutah12.thaumcraftclassic.blocks;

import com.jonnyutah12.thaumcraftclassic.items.PerMetaTabContent;
import net.minecraft.world.level.block.Block;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Block item for {@link BlockCosmeticOpaque} (content-mapping.csv row
 * {@code thaumcraft:blockCosmeticOpaque}, item_class=BlockCosmeticOpaqueItem).
 *
 * <p>The original class existed to list the three variants in the creative tab;
 * variant-carrying stacks use the vanilla {@code block_state} component (see
 * {@link VariantStateItems}) and the creative listing is {@link #tabMetas()}
 * (TC-M7-01-r7 / t_b53c8766). The per-variant display names — the original's
 * {@code tile.<id>.<meta>.name} strings — arrive with TC-M7-01b through
 * {@link VariantBlockItem}.</p>
 */
public class BlockCosmeticOpaqueItem extends VariantBlockItem implements PerMetaTabContent {

    /** The original's {@code getSubBlocks} meta set ({@code BlockCosmeticOpaque.java}); the
     * {@link LinkedHashSet} keeps the original's tab display order verbatim. */
    public static final Set<Integer> TAB_METAS = Collections.unmodifiableSet(
            new LinkedHashSet<>(java.util.Arrays.asList(0, 1, 2)));

    @Override
    public Set<Integer> tabMetas() {
        return TAB_METAS;
    }

    public BlockCosmeticOpaqueItem(final Block block, final Properties properties) {
        super(block, properties);
    }
}