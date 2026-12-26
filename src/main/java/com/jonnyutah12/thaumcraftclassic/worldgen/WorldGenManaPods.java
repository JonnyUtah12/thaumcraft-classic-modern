package com.jonnyutah12.thaumcraftclassic.worldgen;

import com.jonnyutah12.thaumcraftclassic.blocks.BlockManaPod;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogResources;
import com.jonnyutah12.thaumcraftclassic.tiles.TileManaPod;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Port of {@code thaumcraft.common.lib.world.WorldGenManaPods}
 * (TC-M5-05c-fu2): from the start row upward while {@code y < min(128,
 * surface)}: when the cell and the cell below are both air, try to place a
 * mana pod; on success call {@link TileManaPod#checkGrowth()} and stop;
 * otherwise jitter x/z by {@code rand(4) - rand(4)} and climb. The original
 * always returns true (the walk is the attempt, not an outcome) — kept.
 *
 * <p>The original's placement predicate {@code blockManaPod.canPlaceBlockAt}
 * ({@code BlockManaPod.java:135-144}: side 0, a log directly above — oak,
 * spruce or {@code blockMagicalLog} — and a MAGICAL-type biome) is exactly
 * the port's existing {@link BlockManaPod#canGrowHere} (the log set becomes
 * the vanilla {@code minecraft:logs} tag, the biome test the
 * {@code thaumcraft:is_magical} tag this card populates).</p>
 *
 * <p>The original's {@code getTopSolidOrLiquidBlock} ceiling becomes the
 * {@code MOTION_BLOCKING} heightmap (the modern twin); the meta
 * {@code 2 + rand.nextInt(5)} becomes AGE 2..6 (the port's age property is
 * the original's damage value).</p>
 */
public final class WorldGenManaPods {

    public boolean generate(final ServerLevel level, final Random random, final BlockPos start) {
        int x = start.getX();
        int z = start.getZ();
        int y = start.getY();
        final int originX = x;
        final int originZ = z;
        // The original re-evaluates min(128, topSolidOrLiquid(x, z)) every
        // iteration — the ceiling follows the jittered column.
        while (y < Math.min(128, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z))) {
            final BlockPos pos = new BlockPos(x, y, z);
            if (level.isEmptyBlock(pos) && level.isEmptyBlock(pos.below())) {
                if (BlockManaPod.canGrowHere(level, pos)) {
                    final BlockState pod = CatalogResources.BLOCK_MANA_POD.get().defaultBlockState()
                            .setValue(BlockManaPod.AGE, 2 + random.nextInt(5));
                    level.setBlock(pos, pod, 3);
                    if (level.getBlockEntity(pos) instanceof final TileManaPod tile) {
                        tile.checkGrowth();
                    }
                    return true;
                }
            } else {
                x = originX + random.nextInt(4) - random.nextInt(4);
                z = originZ + random.nextInt(4) - random.nextInt(4);
            }
            y++;
        }
        return true;
    }
}
