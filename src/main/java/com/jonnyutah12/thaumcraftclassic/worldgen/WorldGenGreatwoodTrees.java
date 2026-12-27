package com.jonnyutah12.thaumcraftclassic.worldgen;

import com.jonnyutah12.thaumcraftclassic.blocks.BlockMagicalLeaves;
import com.jonnyutah12.thaumcraftclassic.blocks.BlockMagicalLog;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogMagicalWood;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code thaumcraft.common.lib.world.WorldGenGreatwoodTrees}
 * (TC-M5-05c, row {@code worldgen.greatwood_trees}): the greatwood tree —
 * the original is vanilla's big-oak generator forked with TC's blocks and
 * two twists, and this class transcribes the fork.
 *
 * <p>The big-oak machinery is kept verbatim (field values, the leaf-node list
 * maths, the layer/line helpers, the two-pass build with {@code
 * scaleWidth} 1.2 then 1.66): {@code heightAttenuation 0.618}, {@code
 * branchSlope 0.38}, {@code trunkSize 2} (the 2x2 greatwood trunk), {@code
 * heightLimitLimit 11}, {@code leafDistanceLimit 4}, {@code leafDensity 0.9}.
 * The fork's substitutions: trunk blocks are {@code blockMagicalLog} meta
 * 0/4/8 (greatwood, vertical / east-west / north-south — the line direction's
 * dominant axis), canopy blocks are {@code blockMagicalLeaves} meta 0
 * (greatwood leaves), and the replaceable tests count air and the magical
 * leaves (the original compares {@code ConfigBlocks.blockMagicalLeaves}
 * literally, not the leaves tag).</p>
 *
 * <p>The fork's twist is the <b>spider variant</b> ({@code spiders} flag,
 * rolled by the vegetation caller at 1-in-8 and by the WorldGenerator entry
 * at 1-in-8): the tree base cell becomes a mob spawner for CaveSpider (the
 * 1.21.1 twin per the {@code GenCommon.applySpawnerId} precedent —
 * {@code StructureGen.setSpawnerEntity}), 50 attempts scatter cobwebs
 * ({@code field_150321_G = web}) in air cells touching the trunk or canopy,
 * and the cell below the base holds a chest filled with a dungeon-chest roll
 * ({@code StructureGen.fillDungeonChest}, the modern twin of {@code
 * ChestGenHooks("dungeonChest")}).</p>
 */
public final class WorldGenGreatwoodTrees {

    private static final byte[] OTHER_COORD_PAIRS = {2, 0, 0, 1, 2, 1};

    private final Random rand = new Random();
    private ServerLevel level;
    private final int[] basePos = {0, 0, 0};
    private int heightLimit;
    private int height;
    private final double heightAttenuation = 0.618;
    private final double branchSlope = 0.38;
    private double scaleWidth = 1.2;
    private final double leafDensity = 0.9;
    private final int trunkSize = 2;
    private final int heightLimitLimit = 11;
    private final int leafDistanceLimit = 4;
    private int[][] leafNodes;

    public WorldGenGreatwoodTrees(final int heightLimit) {
        this.heightLimit = heightLimit;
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

    void genTreeLayer(final int x, final int y, final int z, final float radius, final byte axis,
                      final BlockState leaf) {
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
                    if ((existing.isAir() || existing.is(CatalogMagicalWood.BLOCK_MAGICAL_LEAVES.get()))
                            && canBeReplacedByLeaves(existing)) {
                        this.level.setBlock(pos, leaf, 2);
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
        final BlockState leaf = CatalogMagicalWood.BLOCK_MAGICAL_LEAVES.get().defaultBlockState()
                .setValue(BlockMagicalLeaves.VARIANT, 0);
        for (int row = y; row < y + this.leafDistanceLimit; row++) {
            final float size = this.leafSize(row - y);
            this.genTreeLayer(x, row, z, size, (byte) 1, leaf);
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
                // The original's meta rule (WorldGenGreatwoodTrees.placeBlockLine
                // :216-224): the dominant horizontal axis of the step decides
                // the orientation bits — 4 east-west, 8 north-south, else 0.
                final int dx = Math.abs(cursor[0] - from[0]);
                final int dz = Math.abs(cursor[2] - from[2]);
                final int dominant = Math.max(dx, dz);
                int orientation = 0;
                if (dominant > 0) {
                    orientation = dx == dominant ? 4 : 8;
                }
                final Direction.Axis axis = orientation == 4 ? Direction.Axis.X
                        : orientation == 8 ? Direction.Axis.Z : Direction.Axis.Y;
                this.level.setBlock(new BlockPos(cursor[0], cursor[1], cursor[2]),
                        log.setValue(BlockMagicalLog.VARIANT, 0)
                                .setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, axis), 2);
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
        final BlockState log = CatalogMagicalWood.BLOCK_MAGICAL_LOG.get().defaultBlockState();
        int[] from = {x, y, z};
        int[] to = {x, top, z};
        this.placeBlockLine(from, to, log);
        if (this.trunkSize == 2) {
            from[0]++;
            to[0]++;
            this.placeBlockLine(from, to, log);
            from[2]++;
            to[2]++;
            this.placeBlockLine(from, to, log);
            from[0] += -1;
            to[0] += -1;
            this.placeBlockLine(from, to, log);
        }
    }

    void generateLeafNodeBases() {
        int[] base = {this.basePos[0], this.basePos[1], this.basePos[2]};
        final BlockState log = CatalogMagicalWood.BLOCK_MAGICAL_LOG.get().defaultBlockState();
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
            if (!state.isAir() && !state.is(CatalogMagicalWood.BLOCK_MAGICAL_LEAVES.get())) {
                break;
            }
        }
        return progress == delta[main] + step ? -1 : Math.abs(progress);
    }

    boolean validTreeLocation(final int offsetX, final int offsetZ) {
        final int[] from = {this.basePos[0] + offsetX, this.basePos[1], this.basePos[2] + offsetZ};
        final int[] to = {this.basePos[0] + offsetX, this.basePos[1] + this.heightLimit - 1,
                this.basePos[2] + offsetZ};
        final BlockState soil = this.level.getBlockState(
                new BlockPos(this.basePos[0] + offsetX, this.basePos[1] - 1, this.basePos[2] + offsetZ));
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

    public boolean generate(final ServerLevel level, final Random random, final BlockPos base,
                            final boolean spiders) {
        this.level = level;
        this.rand.setSeed(random.nextLong());
        this.basePos[0] = base.getX();
        this.basePos[1] = base.getY();
        this.basePos[2] = base.getZ();
        if (this.heightLimit == 0) {
            this.heightLimit = this.heightLimitLimit + this.rand.nextInt(this.heightLimitLimit);
        }

        boolean valid = false;
        outer:
        for (int a = -1; a < 2; a++) {
            for (int b = -1; b < 2; b++) {
                for (int i = 0; i < this.trunkSize; i++) {
                    for (int j = 0; j < this.trunkSize; j++) {
                        if (!this.validTreeLocation(i + a, j + b)) {
                            continue outer;
                        }
                    }
                }
                valid = true;
                this.basePos[0] += a;
                this.basePos[2] += b;
                break outer;
            }
        }
        if (!valid) {
            return false;
        }

        this.generateLeafNodeList();
        this.generateLeaves();
        this.generateLeafNodeBases();
        this.generateTrunk();
        this.scaleWidth = 1.66;
        this.basePos[0] = base.getX();
        this.basePos[1] = base.getY() + this.height;
        this.basePos[2] = base.getZ();
        this.generateLeafNodeList();
        this.generateLeaves();
        this.generateLeafNodeBases();
        this.generateTrunk();

        if (spiders) {
            final BlockPos spawnerPos = base.below();
            level.setBlock(spawnerPos, Blocks.SPAWNER.defaultBlockState(), 3);
            StructureGen.setSpawnerEntity(level, spawnerPos, "minecraft:cave_spider");
            for (int attempt = 0; attempt < 50; attempt++) {
                final int xx = base.getX() - 7 + random.nextInt(14);
                final int yy = base.getY() + random.nextInt(10);
                final int zz = base.getZ() - 7 + random.nextInt(14);
                final BlockPos pos = new BlockPos(xx, yy, zz);
                if (level.isEmptyBlock(pos)
                        && (touches(level, pos, CatalogMagicalWood.BLOCK_MAGICAL_LEAVES.get())
                            || touches(level, pos, CatalogMagicalWood.BLOCK_MAGICAL_LOG.get()))) {
                    level.setBlock(pos, Blocks.COBWEB.defaultBlockState(), 3);
                }
            }
            final BlockPos chestPos = base.below(2);
            level.setBlock(chestPos, Blocks.CHEST.defaultBlockState(), 3);
            StructureGen.fillDungeonChest(level, chestPos);
        }
        return true;
    }

    /** The original's {@code BlockUtils.isBlockTouching}: any of the six neighbours. */
    private static boolean touches(final ServerLevel level, final BlockPos pos,
                                   final net.minecraft.world.level.block.Block block) {
        for (final Direction direction : Direction.values()) {
            if (level.getBlockState(pos.relative(direction)).is(block)) {
                return true;
            }
        }
        return false;
    }

    /** The original's {@code canBeReplacedByLeaves} twin (see WorldGenSilverwoodTrees). */
    private static boolean canBeReplacedByLeaves(final BlockState state) {
        return state.isAir() || state.is(net.minecraft.tags.BlockTags.LEAVES);
    }
}
