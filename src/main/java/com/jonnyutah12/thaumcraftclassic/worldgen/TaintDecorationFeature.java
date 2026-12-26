package com.jonnyutah12.thaumcraftclassic.worldgen;

import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogTaint;
import com.jonnyutah12.thaumcraftclassic.taint.TaintBiomes;
import java.util.Optional;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.minecraft.world.level.levelgen.feature.featuresize.TwoLayersFeatureSize;
import net.minecraft.world.level.levelgen.feature.foliageplacers.BlobFoliagePlacer;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.levelgen.feature.trunkplacers.StraightTrunkPlacer;
import net.minecraft.util.valueproviders.ConstantInt;

/**
 * {@code thaumcraft:taint_decoration} (TC-M5-05c-fu2): the
 * {@code BiomeGenTaint.decorate()} body replayed as one feature, referenced
 * from the taint biome JSON's {@code features[]} step 4 (the wiring the
 * biome JSON's own {@code _comment} anticipated) and placed once per chunk.
 *
 * <p>Order and counts are the original's: the {@code super.decorate()} biome
 * part first — trees (2/chunk; selector {@code 1/8} big-magic tree, else
 * the base tree, whose vanilla-internal sub-rolls are unrecoverable and
 * become a small vanilla oak via {@link Feature#TREE}) and grass (2, plain
 * tall grass; flowers/reeds are {@code -999} in the reference) — then
 * {@code decorateSpecial()} ({@code BiomeGenTaint.java:50-91}): taint blobs
 * ({@code nextInt(3)} attempts, the {@code WorldGenBlockBlob(blockTaint)}
 * twin on a grass surface), fibres (10: at surface-1, water → fibres above
 * the water; replaceable with water below → fibres in place), and the spread
 * pass (8: at the first uncovered row, paint the column's biome to taint —
 * the original's {@code Utils.setBiomeAt} — then, if the cell is air with a
 * solid neighbour, place fibres).</p>
 *
 * <p>The fibres block is {@code blocktaintfibres} meta 0 (young fibres, the
 * original's literal meta). The original's {@code isAdjacentToSolidBlock}
 * becomes the six-neighbour {@code isSolid} test.</p>
 */
public final class TaintDecorationFeature extends Feature<NoneFeatureConfiguration> {

    /** The base-tree stand-in: vanilla's small oak (4+2 trunk, blob foliage). */
    private static final TreeConfiguration SMALL_OAK =
            new TreeConfiguration.TreeConfigurationBuilder(
                    BlockStateProvider.simple(Blocks.OAK_LOG),
                    new StraightTrunkPlacer(4, 2, 0),
                    BlockStateProvider.simple(Blocks.OAK_LEAVES),
                    new BlobFoliagePlacer(ConstantInt.of(2), ConstantInt.of(0), 4),
                    new TwoLayersFeatureSize(1, 0, 2))
                    .ignoreVines()
                    .build();

    public TaintDecorationFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(final FeaturePlaceContext<NoneFeatureConfiguration> context) {
        if (!(context.level().getLevel() instanceof final ServerLevel level)) {
            return false;
        }
        final RandomSource random = context.random();
        final Random javaRandom = new RandomSourceBackedRandom(random);
        final BlockPos origin = context.origin();
        final int cx = origin.getX() & ~15;
        final int cz = origin.getZ() & ~15;

        // super.decorate() biome part: trees 2/chunk (BiomeGenTaint.java:40),
        // selector 1/8 big-magic (L44-48), else small oak.
        for (int i = 0; i < 2; i++) {
            final int x = cx + random.nextInt(16) + 8;
            final int z = cz + random.nextInt(16) + 8;
            final BlockPos base = new BlockPos(x,
                    MagicalForestDecorationFeature.surface(level, x, z), z);
            if (random.nextInt(8) == 0) {
                new WorldGenBigMagicTree().generate(level, javaRandom, base);
            } else {
                Feature.TREE.place(new FeaturePlaceContext<>(
                        Optional.empty(), context.level(), context.chunkGenerator(),
                        random, base, SMALL_OAK));
            }
        }
        // grass 2/chunk (BiomeGenTaint.java:41), plain tall grass.
        for (int i = 0; i < 2; i++) {
            MagicalForestDecorationFeature.placeIfSurvives(level, random,
                    cx + random.nextInt(16) + 8, cz + random.nextInt(16) + 8,
                    Blocks.SHORT_GRASS.defaultBlockState());
        }

        // decorateSpecial: taint blobs (L52-59).
        final int blobs = random.nextInt(3);
        for (int i = 0; i < blobs; i++) {
            MagicalForestDecorationFeature.placeSurfaceBlob(level, random,
                    cx + random.nextInt(16) + 8, cz + random.nextInt(16) + 8,
                    CatalogTaint.BLOCK_TAINT.get().defaultBlockState());
        }

        // fibres 10 (L61-73): surface-1; water → fibres above; replaceable
        // over water → fibres in place.
        final BlockState fibres = CatalogTaint.BLOCK_TAINT_FIBRES.get().defaultBlockState();
        for (int i = 0; i < 10; i++) {
            final int x = cx + random.nextInt(16);
            final int z = cz + random.nextInt(16);
            final int y = MagicalForestDecorationFeature.surface(level, x, z) - 1;
            final BlockState here = level.getBlockState(new BlockPos(x, y, z));
            if (!here.isAir()) {
                if (here.is(Blocks.WATER)) {
                    level.setBlock(new BlockPos(x, y + 1, z), fibres, 2);
                } else if (here.canBeReplaced()
                        && level.getBlockState(new BlockPos(x, y - 1, z)).is(Blocks.WATER)) {
                    level.setBlock(new BlockPos(x, y, z), fibres, 2);
                }
            }
        }

        // spread 8 (L75-90): paint the column biome to taint, then fibres on
        // air-over-solid.
        for (int i = 0; i < 8; i++) {
            final int x = cx + random.nextInt(16);
            final int z = cz + random.nextInt(16);
            final int y = MagicalForestDecorationFeature.surface(level, x, z);
            final BlockPos pos = new BlockPos(x, y, z);
            if (!level.getBiome(pos).is(TaintBiomes.TAINT_BIOME)) {
                TaintBiomes.setBiomeAt(level, x, z, TaintBiomes.taintBiomeHolder(level));
            }
            if (level.isEmptyBlock(pos) && hasSolidNeighbour(level, pos)) {
                level.setBlock(pos, fibres, 2);
            }
        }
        return true;
    }

    private static boolean hasSolidNeighbour(final ServerLevel level, final BlockPos pos) {
        return level.getBlockState(pos.above()).isSolid()
                || level.getBlockState(pos.below()).isSolid()
                || level.getBlockState(pos.north()).isSolid()
                || level.getBlockState(pos.south()).isSolid()
                || level.getBlockState(pos.east()).isSolid()
                || level.getBlockState(pos.west()).isSolid();
    }
}
