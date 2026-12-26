package com.jonnyutah12.thaumcraftclassic.blocks;

import java.util.Set;
import com.jonnyutah12.thaumcraftclassic.items.PerMetaTabContent;
import net.minecraft.world.level.block.Block;

/**
 * Block item for {@link BlockMagicalLog} (content-mapping.csv row
 * {@code thaumcraft:blockMagicalLog}, item_class=BlockMagicalLogItem).
 *
 * <p>The original's {@code getSubItems} (BlockMagicalLog.java:100-104) lists
 * metas 0 and 1 — greatwood and silverwood — and never the knot (meta 2), so
 * the knot is unobtainable in creative exactly as in 1.7.10. The tab
 * expansion is the {@link PerMetaTabContent} mechanism (BD-17).</p>
 */
public class BlockMagicalLogItem extends VariantBlockItem implements PerMetaTabContent {

    public BlockMagicalLogItem(final Block block, final Properties properties) {
        super(block, properties);
    }

    @Override
    public Set<Integer> tabMetas() {
        return Set.of(0, 1);
    }
}
