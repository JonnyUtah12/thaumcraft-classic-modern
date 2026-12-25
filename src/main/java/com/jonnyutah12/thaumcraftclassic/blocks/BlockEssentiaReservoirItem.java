package com.jonnyutah12.thaumcraftclassic.blocks;

import com.jonnyutah12.thaumcraftclassic.tiles.TileEssentiaReservoir;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/**
 * The reservoir's block item (content-mapping.csv
 * {@code thaumcraft:blockEssentiaReservoir}, {@code item_class=BlockEssentiaReservoirItem}).
 *
 * <p>Original: {@code thaumcraft.common.blocks.BlockEssentiaReservoirItem} —
 * an {@code ItemBlock} whose one rule is the post-placement aim: after the
 * block lands, the tile's {@code facing} becomes the face <em>opposite</em> the
 * clicked side (the placer's view), then the tile is marked dirty and the block
 * re-rendered ({@code BlockEssentiaReservoirItem.java:22-38}). The original
 * wrapped that in a try/catch so a tile-less placement failed silently; the port
 * uses an {@code instanceof} guard — same effect, no swallowed crash.</p>
 *
 * <p>The original's {@code setMaxDamage(0)} + {@code setHasSubtypes(true)} and
 * its identity {@code getMetadata} are 1.7.10 metadata plumbing with no 1.21.1
 * counterpart (the block has no variants; the drop comes from the shipped loot
 * table).</p>
 */
public class BlockEssentiaReservoirItem extends BlockItem {

    public BlockEssentiaReservoirItem(final Block block, final Properties properties) {
        super(block, properties);
    }

    @Override
    protected boolean placeBlockAt(final ItemStack stack, final Level level, final BlockPos pos,
                                   final BlockPlaceContext context) {
        final boolean placed = super.placeBlockAt(stack, level, pos, context);
        if (placed && level.getBlockEntity(pos) instanceof TileEssentiaReservoir reservoir) {
            reservoir.facing = context.getClickedFace().getOpposite();
            reservoir.setChanged();
            level.sendBlockUpdated(pos, level.getBlockState(pos), level.getBlockState(pos), 3);
        }
        return placed;
    }
}
