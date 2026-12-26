package com.jonnyutah12.thaumcraftclassic.worldgen;

import com.jonnyutah12.thaumcraftclassic.blocks.BlockCustomPlant;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogTaint;
import java.util.Optional;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.HugeMushroomFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

/**
 * {@code thaumcraft:magical_forest_decoration} (TC-M5-05c-fu2): the
 * {@code BiomeGenMagicalForest.decorate()} body replayed as one feature,
 * referenced from the biome JSON's {@code features[]} step 4 and placed once
 * per chunk (the feature masks its origin to the chunk corner and keeps the
 * original's pass order and single RNG stream):
 *
 * <ol>
 *   <li>hay blobs: {@code nextInt(3)} attempts, each a blob block on a grass
 *       surface (the original's {@code WorldGenBlockBlob(hay_block)}; the
 *       blob shape is vanilla-internal — the port places the modern single
 *       hay-bale twin, same grass-below gate);</li>
 *   <li>big mushrooms: the 4x4 grid at {@code +1+8+jitter(3)}, each cell
 *       {@code 1/40}, red/brown coin flip via the vanilla huge-mushroom
 *       features;</li>
 *   <li>the biome-specific part of {@code super.decorate()} in the original's
 *       pass order — trees (2/chunk, selector: {@code 1/14} silverwood(8,5),
 *       else {@code 1/10} greatwood, else the big-magic tree), flowers (10,
 *       the cleared-and-refilled uniform list: red-flower metas 0..6 = poppy,
 *       blue orchid, allium, azure bluet, red/orange/white tulip), grass
 *       (12, the {@code func_76730_b} override: {@code 1/4} fern else tall
 *       grass), mushrooms ({@code mushroomsPerChunk 6}: brown {@code 6/4 =
 *       1}, red {@code 6/8 = 0} — the field doc's own fractions), water
 *       lilies (6);</li>
 *   <li>mana pods: 10 attempts at y=64 ({@link WorldGenManaPods});</li>
 *   <li>the shroom-sanium scatter: 8 attempts, descend from the surface to
 *       water above y=50, water + replaceable above + wood adjacent →
 *       {@code blockcustomplant} meta 5 (manashroom / shroom sanium — the
 *       reference places meta 5, not the shimmerleaf meta 2).</li>
 * </ol>
 *
 * <p>Vanilla-internal quirks not reproduced (no 1.7.10 vanilla source in the
 * reference tree; modern surface equivalents, counts and order are the
 * citable decorator fields): the random-altitude y of the flower/grass/
 * mushroom/waterlily/tree passes and the {@code decorateTrees} +10% bonus
 * roll. The world-level passes of {@code super.decorate()} (lakes, surface
 * sand/clay/gravel, ores) are world-level in 1.21.1 and are not biome
 * features — the same posture every shipped biome JSON takes.</p>
 */
public final class MagicalForestDecorationFeature extends Feature<NoneFeatureConfiguration> {

    /** The original's cleared flower list: red-flower metas 0..6, uniform. */
    private static final BlockState[] FLOWERS = {
            Blocks.POPPY.defaultBlockState(),
            Blocks.BLUE_ORCHID.defaultBlockState(),
            Blocks.ALLIUM.defaultBlockState(),
            Blocks.AZURE_BLUET.defaultBlockState(),
            Blocks.RED_TULIP.defaultBlockState(),
            Blocks.ORANGE_TULIP.defaultBlockState(),
            Blocks.WHITE_TULIP.defaultBlockState(),
    };

    private static final HugeMushroomFeatureConfiguration HUGE_RED =
            new HugeMushroomFeatureConfiguration(
                    BlockStateProvider.simple(Blocks.RED_MUSHROOM_BLOCK),
                    BlockStateProvider.simple(Blocks.RED_MUSHROOM_BLOCK), 1);
    private static final HugeMushroomFeatureConfiguration HUGE_BROWN =
            new HugeMushroomFeatureConfiguration(
                    BlockStateProvider.simple(Blocks.BROWN_MUSHROOM_BLOCK),
                    BlockStateProvider.simple(Blocks.BROWN_MUSHROOM_BLOCK), 2);

    public MagicalForestDecorationFeature() {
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

        // 1. Hay blobs (BiomeGenMagicalForest.java:92-99).
        final int blobs = random.nextInt(3);
        for (int i = 0; i < blobs; i++) {
            placeSurfaceBlob(level, random, cx + random.nextInt(16) + 8, cz + random.nextInt(16) + 8,
                    Blocks.HAY_BLOCK.defaultBlockState());
        }

        // 2. Big-mushroom grid (L101-111): 4x4 cells, 1/40 each.
        for (int a = 0; a < 4; a++) {
            for (int b = 0; b < 4; b++) {
                final int x = cx + a * 4 + 1 + 8 + random.nextInt(3);
                final int z = cz + b * 4 + 1 + 8 + random.nextInt(3);
                if (random.nextInt(40) == 0) {
                    final BlockPos pos = new BlockPos(x, surface(level, x, z), z);
                    if (random.nextBoolean()) {
                        Feature.HUGE_RED_MUSHROOM.place(new FeaturePlaceContext<>(
                                Optional.empty(), context.level(), context.chunkGenerator(),
                                random, pos, HUGE_RED));
                    } else {
                        Feature.HUGE_BROWN_MUSHROOM.place(new FeaturePlaceContext<>(
                                Optional.empty(), context.level(), context.chunkGenerator(),
                                random, pos, HUGE_BROWN));
                    }
                }
            }
        }

        // 3a. Trees: treesPerChunk 2, the biome's selector (L67-71).
        for (int i = 0; i < 2; i++) {
            final int x = cx + random.nextInt(16) + 8;
            final int z = cz + random.nextInt(16) + 8;
            final BlockPos base = new BlockPos(x, surface(level, x, z), z);
            if (random.nextInt(14) == 0) {
                new WorldGenSilverwoodTrees(false, 8, 5).generate(level, javaRandom, base);
            } else if (random.nextInt(10) == 0) {
                new WorldGenGreatwoodTrees(0).generate(level, javaRandom, base,
                        random.nextInt(8) == 0);
            } else {
                new WorldGenBigMagicTree().generate(level, javaRandom, base);
            }
        }

        // 3b. Flowers: flowersPerChunk 10, uniform over the seven.
        for (int i = 0; i < 10; i++) {
            placeIfSurvives(level, random, cx + random.nextInt(16) + 8, cz + random.nextInt(16) + 8,
                    FLOWERS[random.nextInt(FLOWERS.length)]);
        }

        // 3c. Grass: grassPerChunk 12, the func_76730_b override (1/4 fern).
        for (int i = 0; i < 12; i++) {
            final BlockState plant = random.nextInt(4) == 0
                    ? Blocks.FERN.defaultBlockState() : Blocks.SHORT_GRASS.defaultBlockState();
            placeIfSurvives(level, random, cx + random.nextInt(16) + 8, cz + random.nextInt(16) + 8,
                    plant);
        }

        // 3d. Mushrooms: mushroomsPerChunk 6 → brown 6/4 = 1, red 6/8 = 0.
        placeIfSurvives(level, random, cx + random.nextInt(16) + 8, cz + random.nextInt(16) + 8,
                Blocks.BROWN_MUSHROOM.defaultBlockState());

        // 3e. Water lilies: waterlilyPerChunk 6 on water surfaces.
        for (int i = 0; i < 6; i++) {
            final int x = cx + random.nextInt(16) + 8;
            final int z = cz + random.nextInt(16) + 8;
            final int y = surface(level, x, z);
            final BlockPos pos = new BlockPos(x, y, z);
            final BlockState lily = Blocks.LILY_PAD.defaultBlockState();
            if (level.isEmptyBlock(pos) && lily.canSurvive(level, pos)) {
                level.setBlock(pos, lily, 2);
            }
        }

        // 4. Mana pods: 10 attempts at y=64 (L114-121).
        for (int i = 0; i < 10; i++) {
            new WorldGenManaPods().generate(level, javaRandom,
                    new BlockPos(cx + random.nextInt(16) + 8, 64, cz + random.nextInt(16) + 8));
        }

        // 5. Shroom-sanium scatter (L123-138): water above y=50, replaceable
        //    above, wood adjacent → blockcustomplant meta 5.
        for (int i = 0; i < 8; i++) {
            final int x = cx + random.nextInt(16);
            final int z = cz + random.nextInt(16);
            int y = surface(level, x, z);
            while (y > 50 && !level.getBlockState(new BlockPos(x, y, z)).is(Blocks.WATER)) {
                y--;
            }
            final BlockPos water = new BlockPos(x, y, z);
            final BlockPos above = water.above();
            if (level.getBlockState(water).is(Blocks.WATER)
                    && level.getBlockState(above).canBeReplaced()
                    && isAdjacentToWood(level, above)) {
                level.setBlock(above, CatalogTaint.BLOCK_CUSTOM_PLANT.get().defaultBlockState()
                        .setValue(BlockCustomPlant.VARIANT, 5), 2);
            }
        }
        return true;
    }

    static int surface(final ServerLevel level, final int x, final int z) {
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
    }

    /** The original's WorldGenBlockBlob gate: a grass surface; modern single-block twin. */
    static void placeSurfaceBlob(final ServerLevel level, final RandomSource random,
                                 final int x, final int z, final BlockState blob) {
        final int y = surface(level, x, z);
        final BlockPos below = new BlockPos(x, y - 1, z);
        if (level.getBlockState(below).is(Blocks.GRASS_BLOCK)) {
            level.setBlock(new BlockPos(x, y, z), blob, 2);
        }
    }

    static void placeIfSurvives(final ServerLevel level, final RandomSource random,
                                        final int x, final int z, final BlockState plant) {
        final BlockPos pos = new BlockPos(x, surface(level, x, z), z);
        if (level.isEmptyBlock(pos) && plant.canSurvive(level, pos)) {
            level.setBlock(pos, plant, 2);
        }
    }

    /** The original's {@code isBlockAdjacentToWood} (L141-155): 26-neighbour log test. */
    static boolean isAdjacentToWood(final ServerLevel level, final BlockPos centre) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if ((dx != 0 || dy != 0 || dz != 0)
                            && level.getBlockState(centre.offset(dx, dy, dz)).is(BlockTags.LOGS)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
