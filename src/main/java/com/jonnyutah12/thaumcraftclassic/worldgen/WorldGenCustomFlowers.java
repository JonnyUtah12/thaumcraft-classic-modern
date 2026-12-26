package com.jonnyutah12.thaumcraftclassic.worldgen;

import com.jonnyutah12.thaumcraftclassic.blocks.BlockCustomPlant;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogTaint;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code thaumcraft.common.lib.world.WorldGenCustomFlowers}
 * (TC-M5-05c, row {@code worldgen.shimmerleaf_flowers}): scatter 18 copies
 * of one {@code blockCustomPlant} meta around a centre.
 *
 * <p>The original's body verbatim (WorldGenCustomFlowers.java:17-30): 18
 * attempts, each at {@code x + nextInt(8) - nextInt(8)}, {@code y +
 * nextInt(4) - nextInt(4)}, {@code z + nextInt(8) - nextInt(8)}; a copy lands
 * only in air with grass ({@code field_150349_c}) or sand ({@code
 * field_150354_m}) below — the two floors the original's plant family grows
 * on (its Desert plant type takes sand, its Plains type takes grass). The
 * two call sites are the silverwood tree base (meta 2, shimmerleaf) and the
 * vegetation desert branch (meta 3, cinderpearl).</p>
 *
 * <p>The original always returns true (the roll is the attempt count, not an
 * outcome); kept, so callers match.</p>
 */
public final class WorldGenCustomFlowers {

    private final int plantVariant;

    public WorldGenCustomFlowers(final int plantVariant) {
        this.plantVariant = plantVariant;
    }

    public boolean generate(final ServerLevel level, final Random random, final BlockPos centre) {
        final BlockState plant = CatalogTaint.BLOCK_CUSTOM_PLANT.get().defaultBlockState()
                .setValue(BlockCustomPlant.VARIANT, plantVariant);
        for (int attempt = 0; attempt < 18; attempt++) {
            final int x = centre.getX() + random.nextInt(8) - random.nextInt(8);
            final int y = centre.getY() + random.nextInt(4) - random.nextInt(4);
            final int z = centre.getZ() + random.nextInt(8) - random.nextInt(8);
            final BlockPos pos = new BlockPos(x, y, z);
            if (level.isEmptyBlock(pos)) {
                final BlockState floor = level.getBlockState(pos.below());
                if (floor.is(Blocks.GRASS_BLOCK) || floor.is(Blocks.SAND)) {
                    level.setBlock(pos, plant, 3);
                }
            }
        }
        return true;
    }
}
