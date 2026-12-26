package com.jonnyutah12.thaumcraftclassic.worldgen;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code thaumcraft.common.lib.world.WorldGenBigMagicTree}
 * (TC-M5-05c-fu2): the big-magic tree — vanilla's big-oak generator forked
 * with vanilla oak log/leaves (the original places {@code Blocks.log} /
 * {@code Blocks.leaves} literally, {@code WorldGenBigMagicTree.java:161,238}),
 * and this class transcribes the fork the same way
 * {@link WorldGenGreatwoodTrees} transcribed its sibling.
 *
 * <p>The big-oak machinery is kept verbatim (field values, the leaf-node list
 * maths, the layer/line helpers): {@code heightAttenuation 0.6618}, {@code
 * branchSlope 0.381}, {@code trunkSize 1} (single-column trunk — the
 * {@code trunkSize == 2} branch is dead for this fork), {@code
 * heightLimitLimit 12}, {@code leafDistanceLimit 3}, {@code scaleWidth 1.0},
 * {@code leafDensity 1.0}; {@code heightLimit = 11 + rand.nextInt(12)} on
 * first use (the original's {@code if (heightLimit == 0)} quirk keeps the
 * value across calls on one instance — the biome holds one instance, like
 * {@code BiomeGenMagicalForest.bigTree}).</p>
 *
 * <p>The trunk line keeps the original's per-cell orientation bits (meta 4
 * east-west, 8 north-south, else vertical — {@code
 * WorldGenBigMagicTree.java:196-208}) as the modern log AXIS property. The
 * replaceable tests are air-or-oak-leaves, the original's literal
 * comparisons. The original's {@code func_76487_a(scale, width, height)}
 * tuning hook has zero callers in the reference (only the dead
 * {@code WorldGenSilverwoodTreesOld} and the greatwood fork carry it) and is
 * not ported.</p>
 */
public final class WorldGenBigMagicTree {

    private static final byte[] OTHER_COORD_PAIRS = {2, 0, 0, 1, 2, 1};

    private final Random rand = new Random();
    private ServerLevel level;
    private final int[] basePos = {0, 0, 0};
    private int heightLimit;
    private int height;
    private final double heightAttenuation = 0.6618;
    private final double branchSlope = 0.381;
    private double scaleWidth = 1.0;
    private final double leafDensity = 1.0;
    private final int trunkSize = 1;
    private final int heightLimitLimit = 12;
    private final int leafDistanceLimit = 3;
    private int[][] leafNodes;

    public boolean generate(final ServerLevel level, final Random random, final BlockPos base) {
        this.level = level;
        this.rand.setSeed(random.nextLong());
        this.basePos[0] = base.getX();
        this.basePos[1] = base.getY();
        this.basePos[2] = base.getZ();
        if (this.heightLimit == 0) {
            this.heightLimit = 11 + this.rand.nextInt(this.heightLimitLimit);
        }
        if (!this.validTreeLocation()) {
            return false;
        }
        this.generateLeafNodeList();
        this.generateLeaves();
        this.generateTrunk();
        this.generateLeafNodeBases();
        return true;
    }

    void generateLeafNodeList() {
        this.height = (int) (this.heightLimit * this.heightAttenuation);
        if (this.height >= this.heightLimit) {
            this.height = this.heightLimit - 1;
        }
        int targetNodes = (int) (1.382 + Math.pow(this.leafDensity * this.heightLimit / 13.0, 2.0));
        if (targetNodes < 1) {
            targetNodes = 1;
        }
        int[][] nodes = new int[targetNodes * this.heightLimit][4];
        int topRow = this.basePos[1] + this.heightLimit - this.leafDistanceLimit;
        int count = 1;
        int floorRow = this.basePos[1] + this.height;
        int row = topRow - this.basePos[1];
        nodes[0][0] = this.basePos[0];
        nodes[0][1] = topRow;
        nodes[0][2] = this.basePos[2];
        nodes[0][3] = floorRow;
        topRow--;
        while (row >= 0) {
            int placed = 0;
            float size = this.layerSize(row);
            if (size < 0.0F) {
                topRow--;
                row--;
            } else {
                for (int attempt = 0; attempt < targetNodes; attempt++) {
                    double radius = this.scaleWidth * size * (this.rand.nextFloat() + 0.328);
                    double angle = this.rand.nextFloat() * 2.0 * Math.PI;
                    int nx = Mth.floor(radius * Math.sin(angle) + this.basePos[0] + 0.5);
                    int nz = Mth.floor(radius * Math.cos(angle) + this.basePos[2] + 0.5);
                    int[] from = {nx, topRow, nz};
                    int[] to = {nx, topRow + this.leafDistanceLimit, nz};
                    if (this.checkBlockLine(from, to) == -1) {
                        int[] branchBase = {this.basePos[0], this.basePos[1], this.basePos[2]};
                        double horizontal = Math.sqrt(Math.pow(Math.abs(this.basePos[0] - from[0]), 2.0)
                                + Math.pow(Math.abs(this.basePos[2] - from[2]), 2.0));
                        double slope = horizontal * this.branchSlope;
                        if (from[1] - slope > floorRow) {
                            branchBase[1] = floorRow;
                        } else {
                            branchBase[1] = (int) (from[1] - slope);
                        }
                        if (this.checkBlockLine(branchBase, from) == -1) {
                            nodes[count][0] = nx;
                            nodes[count][1] = topRow;
                            nodes[count][2] = nz;
                            nodes[count][3] = branchBase[1];
                            count++;
                        }
                    }
                }
                topRow--;
                row--;
            }
        }
        this.leafNodes = new int[count][4];
        System.arraycopy(nodes, 0, this.leafNodes, 0, count);
    }

    void genTreeLayer(final int x, final int y, final int z, final float radius, final byte axis) {
        int span = (int) (radius + 0.618);
        byte other1 = OTHER_COORD_PAIRS[axis];
        byte other2 = OTHER_COORD_PAIRS[axis + 3];
        int[] origin = {x, y, z};
        int[] cursor = new int[3];
        for (cursor[axis] = origin[axis], cursor[other1] = origin[other1] - span,
             cursor[other2] = origin[other2] - span;
             cursor[other1] <= origin[other1] + span; cursor[other1]++) {
            for (cursor[other2] = origin[other2] - span; cursor[other2] <= origin[other2] + span;
                 cursor[other2]++) {
                double distance = Math.pow(Math.abs(cursor[other1] - origin[other1]) + 0.5, 2.0)
                        + Math.pow(Math.abs(cursor[other2] - origin[other2]) + 0.5, 2.0);
                if (distance <= radius * radius) {
                    final BlockPos pos = new BlockPos(cursor[0], cursor[1], cursor[2]);
                    final BlockState existing = this.level.getBlockState(pos);
                    if (existing.isAir() || existing.is(Blocks.OAK_LEAVES)) {
                        this.level.setBlock(pos, Blocks.OAK_LEAVES.defaultBlockState(), 2);
                    }
                }
            }
        }
    }

    float layerSize(final int row) {
        if (row < this.heightLimit * 0.3) {
            return -1.618F;
        }
        final float half = this.heightLimit / 2.0F;
        final float offset = this.heightLimit / 2.0F - row;
        final float size;
        if (offset == 0.0F) {
            size = half;
        } else if (Math.abs(offset) >= half) {
            size = 0.0F;
        } else {
            size = (float) Math.sqrt(Math.pow(Math.abs(half), 2.0) - Math.pow(Math.abs(offset), 2.0));
        }
        return size * 0.5F;
    }

    float leafSize(final int row) {
        if (row >= 0 && row < this.leafDistanceLimit) {
            return row != 0 && row != this.leafDistanceLimit - 1 ? 3.0F : 2.0F;
        }
        return -1.0F;
    }

    void generateLeafNode(final int x, final int y, final int z) {
        for (int row = y; row < y + this.leafDistanceLimit; row++) {
            final float size = this.leafSize(row - y);
            this.genTreeLayer(x, row, z, size, (byte) 1);
        }
    }

    void placeBlockLine(final int[] from, final int[] to, final BlockState log) {
        final int[] delta = new int[3];
        byte main = 0;
        for (int axis = 0; axis < 3; axis++) {
            delta[axis] = to[axis] - from[axis];
            if (Math.abs(delta[axis]) > Math.abs(delta[main])) {
                main = (byte) axis;
            }
        }
        if (delta[main] != 0) {
            final byte other1 = OTHER_COORD_PAIRS[main];
            final byte other2 = OTHER_COORD_PAIRS[main + 3];
            final int step = delta[main] > 0 ? 1 : -1;
            final double ratio1 = (double) delta[other1] / delta[main];
            final double ratio2 = (double) delta[other2] / delta[main];
            final int[] cursor = new int[3];
            for (int progress = 0; progress != delta[main] + step; progress += step) {
                cursor[main] = Mth.floor(from[main] + progress + 0.5);
                cursor[other1] = Mth.floor(from[other1] + progress * ratio1 + 0.5);
                cursor[other2] = Mth.floor(from[other2] + progress * ratio2 + 0.5);
                // The original's meta rule (WorldGenBigMagicTree.placeBlockLine
                // :196-208): the dominant horizontal axis of the step decides
                // the orientation bits — 4 east-west, 8 north-south, else 0.
                final int dx = Math.abs(cursor[0] - from[0]);
                final int dz = Math.abs(cursor[2] - from[2]);
                final int dominant = Math.max(dx, dz);
                final Direction.Axis axis;
                if (dominant == 0) {
                    axis = Direction.Axis.Y;
                } else {
                    axis = dx == dominant ? Direction.Axis.X : Direction.Axis.Z;
                }
                this.level.setBlock(new BlockPos(cursor[0], cursor[1], cursor[2]),
                        log.setValue(RotatedPillarBlock.AXIS, axis), 2);
            }
        }
    }

    void generateLeaves() {
        for (final int[] node : this.leafNodes) {
            this.generateLeafNode(node[0], node[1], node[2]);
        }
    }

    boolean leafNodeNeedsBase(final int row) {
        return row >= this.heightLimit * 0.2;
    }

    void generateTrunk() {
        final int x = this.basePos[0];
        final int y = this.basePos[1];
        final int top = this.basePos[1] + this.height;
        final int z = this.basePos[2];
        final BlockState log = Blocks.OAK_LOG.defaultBlockState();
        this.placeBlockLine(new int[] {x, y, z}, new int[] {x, top, z}, log);
        // trunkSize == 1: the original's 2x2 widening branch never runs here.
    }

    void generateLeafNodeBases() {
        int[] base = {this.basePos[0], this.basePos[1], this.basePos[2]};
        final BlockState log = Blocks.OAK_LOG.defaultBlockState();
        for (final int[] node : this.leafNodes) {
            final int[] top = {node[0], node[1], node[2]};
            base[1] = node[3];
            if (this.leafNodeNeedsBase(base[1] - this.basePos[1])) {
                this.placeBlockLine(base, top, log);
            }
        }
    }

    int checkBlockLine(final int[] from, final int[] to) {
        final int[] delta = new int[3];
        byte main = 0;
        for (int axis = 0; axis < 3; axis++) {
            delta[axis] = to[axis] - from[axis];
            if (Math.abs(delta[axis]) > Math.abs(delta[main])) {
                main = (byte) axis;
            }
        }
        if (delta[main] == 0) {
            return -1;
        }
        final byte other1 = OTHER_COORD_PAIRS[main];
        final byte other2 = OTHER_COORD_PAIRS[main + 3];
        final int step = delta[main] > 0 ? 1 : -1;
        final double ratio1 = (double) delta[other1] / delta[main];
        final double ratio2 = (double) delta[other2] / delta[main];
        final int[] cursor = new int[3];
        int progress = 0;
        for (progress = 0; progress != delta[main] + step; progress += step) {
            cursor[main] = from[main] + progress;
            cursor[other1] = Mth.floor(from[other1] + progress * ratio1);
            cursor[other2] = Mth.floor(from[other2] + progress * ratio2);
            final BlockState state = this.level.getBlockState(
                    new BlockPos(cursor[0], cursor[1], cursor[2]));
            if (!state.isAir() && !state.is(Blocks.OAK_LEAVES)) {
                break;
            }
        }
        return progress == delta[main] + step ? -1 : Math.abs(progress);
    }

    boolean validTreeLocation() {
        final int[] from = {this.basePos[0], this.basePos[1], this.basePos[2]};
        final int[] to = {this.basePos[0], this.basePos[1] + this.heightLimit - 1, this.basePos[2]};
        final BlockState soil = this.level.getBlockState(
                new BlockPos(this.basePos[0], this.basePos[1] - 1, this.basePos[2]));
        if (!WorldGenSilverwoodTrees.isSaplingSoil(soil)) {
            return false;
        }
        final int clear = this.checkBlockLine(from, to);
        if (clear == -1) {
            return true;
        }
        if (clear < 6) {
            return false;
        }
        this.heightLimit = clear;
        return true;
    }
}
