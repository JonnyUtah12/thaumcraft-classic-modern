package com.jonnyutah12.thaumcraftclassic.worldgen;

import com.jonnyutah12.thaumcraftclassic.blocks.BlockMagicalLeaves;
import com.jonnyutah12.thaumcraftclassic.blocks.BlockMagicalLog;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogMagicalWood;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code thaumcraft.common.lib.world.WorldGenSilverwoodTrees}
 * (TC-M5-05c, row {@code worldgen.silverwood_trees}): the silverwood tree —
 * a cross-armed trunk of silverwood logs, a spherical silverwood-leaf crown,
 * at most one <b>knot</b> cell that carries a vis node, and a shimmerleaf
 * scatter at the base during worldgen.
 *
 * <p>Structure transcribed from the original (WorldGenSilverwoodTrees.java):
 * height {@code minTreeHeight + nextInt(randomTreeHeight)} (worldgen calls
 * it with 7/4, sapling growth with 7/5); a clearance scan (spread 1, 0 at the
 * base row, 3 near the crown); a soil gate; grass under the base turns to
 * dirt ({@code onPlantGrow}); the crown is the rows {@code y+height-5} to
 * {@code y+height+3+nextInt(3)} with a squared-distance test {@code < 10 +
 * nextInt(8)} against the clamped crown centre; the trunk loop may roll one
 * knot (at {@code nextInt(chance)} with {@code chance = height*1.5}, +height
 * after placing) which also rolls a node through {@code
 * createRandomNodeAt(..., silverwood=true, ...)} — the {@code baura/4} + PURE
 * roll the original's flag encodes (NodeGeneration kept the flag signature for
 * exactly this call); then the fixed cross, base skirt, crown skirt and the
 * horizontal arm metas 5/9.</p>
 *
 * <p>Meta twins: metas 1/2/5/9 map to {@code variant}+{@code axis} states
 * (1 = silverwood vertical, 2 = knot vertical, 5 = silverwood east-west, 9 =
 * silverwood north-south). Leaves are placed with the modern leaves defaults
 * (distance 7, not persistent) — the original placed meta 1 with no decay bit,
 * i.e. leaves that only decay once the trunk is broken, which is exactly what
 * the modern distance machinery reproduces.</p>
 */
public final class WorldGenSilverwoodTrees {

    private final int minTreeHeight;
    private final int randomTreeHeight;
    private final boolean worldgen;

    public WorldGenSilverwoodTrees(final boolean doBlockNotify, final int minTreeHeight,
                                   final int randomTreeHeight) {
        this.worldgen = !doBlockNotify;
        this.minTreeHeight = minTreeHeight;
        this.randomTreeHeight = randomTreeHeight;
    }

    public boolean generate(final ServerLevel level, final Random random, final BlockPos base) {
        final int x = base.getX();
        final int y = base.getY();
        final int z = base.getZ();
        final int height = random.nextInt(this.randomTreeHeight) + this.minTreeHeight;
        boolean flag = true;
        if (y < 1 || y + height + 1 > 256) {
            return false;
        }
        for (int row = y; row <= y + 1 + height; row++) {
            int spread = 1;
            if (row == y) {
                spread = 0;
            }
            if (row >= y + 1 + height - 2) {
                spread = 3;
            }
            for (int xx = x - spread; xx <= x + spread && flag; xx++) {
                for (int zz = z - spread; zz <= z + spread && flag; zz++) {
                    if (row >= 0 && row < 256) {
                        final BlockState state = level.getBlockState(new BlockPos(xx, row, zz));
                        if (!state.isAir() && !isLeaves(state) && !state.canBeReplaced() && row > y) {
                            flag = false;
                        }
                    } else {
                        flag = false;
                    }
                }
            }
        }
        if (!flag) {
            return false;
        }
        final BlockPos below = base.below();
        final BlockState soil = level.getBlockState(below);
        if (!isSaplingSoil(soil) || y >= 256 - height) {
            return false;
        }
        // The original's onPlantGrow: grass under a grown tree becomes dirt.
        if (soil.is(Blocks.GRASS_BLOCK)) {
            level.setBlockAndUpdate(below, Blocks.DIRT.defaultBlockState());
        }

        final int start = y + height - 5;
        final int end = y + height + 3 + random.nextInt(3);
        for (int row = start; row <= end; row++) {
            final int crownY = net.minecraft.util.Mth.clamp(row, y + height - 3, y + height);
            for (int xx = x - 5; xx <= x + 5; xx++) {
                for (int zz = z - 5; zz <= z + 5; zz++) {
                    final double dx = xx - x;
                    final double dy = row - crownY;
                    final double dz = zz - z;
                    final double dist = dx * dx + dy * dy + dz * dz;
                    if (dist < 10 + random.nextInt(8)
                            && canBeReplacedByLeaves(level.getBlockState(new BlockPos(xx, row, zz)))) {
                        setLeaves(level, xx, row, zz, BlockMagicalLeaves.VARIANT_SILVERWOOD);
                    }
                }
            }
        }

        int chance = (int) (height * 1.5);
        boolean lastblock = false;
        int row = 0;
        for (row = 0; row < height; row++) {
            final BlockState cell = level.getBlockState(new BlockPos(x, y + row, z));
            if (cell.isAir() || isLeaves(cell) || cell.canBeReplaced()) {
                if (row > 0 && !lastblock && random.nextInt(chance) == 0) {
                    setLog(level, x, y + row, z, BlockMagicalLog.VARIANT_KNOT, Direction.Axis.Y);
                    NodeGeneration.createRandomNodeAt(level, x, y + row, z, random, true, false, false);
                    chance += height;
                    lastblock = true;
                } else {
                    setLog(level, x, y + row, z, BlockMagicalLog.VARIANT_SILVERWOOD, Direction.Axis.Y);
                    lastblock = false;
                }
                setLog(level, x - 1, y + row, z, BlockMagicalLog.VARIANT_SILVERWOOD, Direction.Axis.Y);
                setLog(level, x + 1, y + row, z, BlockMagicalLog.VARIANT_SILVERWOOD, Direction.Axis.Y);
                setLog(level, x, y + row, z - 1, BlockMagicalLog.VARIANT_SILVERWOOD, Direction.Axis.Y);
                setLog(level, x, y + row, z + 1, BlockMagicalLog.VARIANT_SILVERWOOD, Direction.Axis.Y);
            }
        }

        setLog(level, x, y + row, z, BlockMagicalLog.VARIANT_SILVERWOOD, Direction.Axis.Y);
        setLog(level, x - 1, y, z - 1, BlockMagicalLog.VARIANT_SILVERWOOD, Direction.Axis.Y);
        setLog(level, x + 1, y, z + 1, BlockMagicalLog.VARIANT_SILVERWOOD, Direction.Axis.Y);
        setLog(level, x - 1, y, z + 1, BlockMagicalLog.VARIANT_SILVERWOOD, Direction.Axis.Y);
        setLog(level, x + 1, y, z - 1, BlockMagicalLog.VARIANT_SILVERWOOD, Direction.Axis.Y);
        if (random.nextInt(3) != 0) {
            setLog(level, x - 1, y + 1, z - 1, BlockMagicalLog.VARIANT_SILVERWOOD, Direction.Axis.Y);
        }
        if (random.nextInt(3) != 0) {
            setLog(level, x + 1, y + 1, z + 1, BlockMagicalLog.VARIANT_SILVERWOOD, Direction.Axis.Y);
        }
        if (random.nextInt(3) != 0) {
            setLog(level, x - 1, y + 1, z + 1, BlockMagicalLog.VARIANT_SILVERWOOD, Direction.Axis.Y);
        }
        if (random.nextInt(3) != 0) {
            setLog(level, x + 1, y + 1, z - 1, BlockMagicalLog.VARIANT_SILVERWOOD, Direction.Axis.Y);
        }
        setLog(level, x - 2, y, z, BlockMagicalLog.VARIANT_SILVERWOOD, Direction.Axis.X);
        setLog(level, x + 2, y, z, BlockMagicalLog.VARIANT_SILVERWOOD, Direction.Axis.X);
        setLog(level, x, y, z - 2, BlockMagicalLog.VARIANT_SILVERWOOD, Direction.Axis.Z);
        setLog(level, x, y, z + 2, BlockMagicalLog.VARIANT_SILVERWOOD, Direction.Axis.Z);
        setLog(level, x - 2, y - 1, z, BlockMagicalLog.VARIANT_SILVERWOOD, Direction.Axis.Y);
        setLog(level, x + 2, y - 1, z, BlockMagicalLog.VARIANT_SILVERWOOD, Direction.Axis.Y);
        setLog(level, x, y - 1, z - 2, BlockMagicalLog.VARIANT_SILVERWOOD, Direction.Axis.Y);
        setLog(level, x, y - 1, z + 2, BlockMagicalLog.VARIANT_SILVERWOOD, Direction.Axis.Y);
        setLog(level, x - 1, y + (height - 4), z - 1, BlockMagicalLog.VARIANT_SILVERWOOD, Direction.Axis.Y);
        setLog(level, x + 1, y + (height - 4), z + 1, BlockMagicalLog.VARIANT_SILVERWOOD, Direction.Axis.Y);
        setLog(level, x - 1, y + (height - 4), z + 1, BlockMagicalLog.VARIANT_SILVERWOOD, Direction.Axis.Y);
        setLog(level, x + 1, y + (height - 4), z - 1, BlockMagicalLog.VARIANT_SILVERWOOD, Direction.Axis.Y);
        if (random.nextInt(3) == 0) {
            setLog(level, x - 1, y + (height - 5), z - 1, BlockMagicalLog.VARIANT_SILVERWOOD, Direction.Axis.Y);
        }
        if (random.nextInt(3) == 0) {
            setLog(level, x + 1, y + (height - 5), z + 1, BlockMagicalLog.VARIANT_SILVERWOOD, Direction.Axis.Y);
        }
        if (random.nextInt(3) == 0) {
            setLog(level, x - 1, y + (height - 5), z + 1, BlockMagicalLog.VARIANT_SILVERWOOD, Direction.Axis.Y);
        }
        if (random.nextInt(3) == 0) {
            setLog(level, x + 1, y + (height - 5), z - 1, BlockMagicalLog.VARIANT_SILVERWOOD, Direction.Axis.Y);
        }
        setLog(level, x - 2, y + (height - 4), z, BlockMagicalLog.VARIANT_SILVERWOOD, Direction.Axis.X);
        setLog(level, x + 2, y + (height - 4), z, BlockMagicalLog.VARIANT_SILVERWOOD, Direction.Axis.X);
        setLog(level, x, y + (height - 4), z - 2, BlockMagicalLog.VARIANT_SILVERWOOD, Direction.Axis.Z);
        setLog(level, x, y + (height - 4), z + 2, BlockMagicalLog.VARIANT_SILVERWOOD, Direction.Axis.Z);
        if (this.worldgen) {
            new WorldGenCustomFlowers(2).generate(level, random, base);
        }
        return true;
    }

    /** The original's {@code isLeaves} (the vanilla tag covers the magical leaves too). */
    private static boolean isLeaves(final BlockState state) {
        return state.is(BlockTags.LEAVES);
    }

    /**
     * The original's {@code canBeReplacedByLeaves} twin: air or leaves (the
     * 1.7.10 default is {@code isAir || this == Blocks.leaves}, and vanilla
     * leaves answer true for themselves).
     */
    private static boolean canBeReplacedByLeaves(final BlockState state) {
        return state.isAir() || isLeaves(state);
    }

    /**
     * The original's {@code canSustainPlant(..., (BlockSapling)Blocks.sapling)}
     * twin: the vanilla sapling soil set (the {@code minecraft:dirt} tag plus
     * farmland) — the same rule the vegetation gate needs.
     */
    static boolean isSaplingSoil(final BlockState soil) {
        return soil.is(BlockTags.DIRT) || soil.is(Blocks.FARMLAND);
    }

    private static void setLog(final ServerLevel level, final int x, final int y, final int z,
                               final int variant, final Direction.Axis axis) {
        final BlockState state = CatalogMagicalWood.BLOCK_MAGICAL_LOG.get().defaultBlockState()
                .setValue(BlockMagicalLog.VARIANT, variant)
                .setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, axis);
        level.setBlock(new BlockPos(x, y, z), state, 2);
    }

    private static void setLeaves(final ServerLevel level, final int x, final int y, final int z,
                                  final int variant) {
        final BlockState state = CatalogMagicalWood.BLOCK_MAGICAL_LEAVES.get().defaultBlockState()
                .setValue(BlockMagicalLeaves.VARIANT, variant);
        level.setBlock(new BlockPos(x, y, z), state, 2);
    }
}
