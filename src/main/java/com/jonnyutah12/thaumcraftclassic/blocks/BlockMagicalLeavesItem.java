package com.jonnyutah12.thaumcraftclassic.blocks;

import java.util.Set;
import com.jonnyutah12.thaumcraftclassic.items.PerMetaTabContent;
import net.minecraft.world.level.block.Block;

/**
 * Block item for {@link BlockMagicalLeaves} (content-mapping.csv row
 * {@code thaumcraft:blockMagicalLeaves}, item_class=BlockMagicalLeavesItem).
 *
 * <p>The original's {@code getSubItems} (BlockMagicalLeaves.java:57-61) lists
 * metas 0 and 1 — greatwood and silverwood leaves. The tab expansion is the
 * {@link PerMetaTabContent} mechanism (BD-17).</p>
 */
public class BlockMagicalLeavesItem extends VariantBlockItem implements PerMetaTabContent {

    public BlockMagicalLeavesItem(final Block block, final Properties properties) {
        super(block, properties);
    }

    @Override
    public Set<Integer> tabMetas() {
        return Set.of(0, 1);
    }
}
