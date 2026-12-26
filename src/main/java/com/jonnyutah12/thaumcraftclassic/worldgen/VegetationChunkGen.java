package com.jonnyutah12.thaumcraftclassic.worldgen;

import com.jonnyutah12.thaumcraftclassic.config.TcConfig;
import com.jonnyutah12.thaumcraftclassic.config.TcConfigCatalog;
import com.jonnyutah12.thaumcraftclassic.world.MagicChunkHooks;
import com.jonnyutah12.thaumcraftclassic.world.WorldMagicData;
import com.mojang.logging.LogUtils;
import java.util.Random;
import java.util.concurrent.atomic.AtomicLong;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import org.slf4j.Logger;

/**
 * Vegetation generation pass over the deferred chunk pipeline (TC-M5-05c):
 * the greatwood/silverwood tree rolls and the desert cinderpearl scatter.
 * Replaces the original's {@code ThaumcraftWorldGenerator.generateVegetation}
 * (ThaumcraftWorldGenerator.java:491-514) plus its {@code generateSilverwood}
 * / {@code generateGreatwood} / {@code generateFlowers} helpers (L588-615).
 *
 * <p>Gate transcription from {@code generateSurface}: overworld only (the
 * original's vegetation call sits in the surface entry), dimension blacklist
 * {@code == -1}, {@code World_Generation.generate_trees} (Config.genTrees),
 * and the generator-name {@code startsWith("flat")} guard is not reproduced
 * (BD-175, same posture as {@link StructureChunkGen}). The original also
 * gated on {@code getBiomeBlacklist(biome) == -1}; the port ships no biome
 * blacklist config (the original's default was empty, i.e. the gate always
 * passed), so there is nothing to reproduce.</p>
 *
 * <p>Hook order: the original ran vegetation BEFORE the aura block, so the
 * wild-node surface scan ({@code firstUncoveredY}) sees the trees, exactly as
 * here — {@link AuraNodeChunkGen}'s static initializer touches this class
 * before registering its own hook, pinning the order regardless of class-load
 * order. One consequence: a silverwood knot node written by a tree here lands
 * in the chunk's node records before {@link StructureChunkGen} computes its
 * {@code auraGen} from {@code data.getNodes(pos)}, so a knot node suppresses
 * that chunk's totem (the original's local {@code auraGen} flag never saw
 * tree nodes) — BD-176.</p>
 *
 * <p>Per-chunk RNG: seeded from world seed ^ chunk coords like every other
 * pass here (the original shared one Random across vegetation → ores → aura;
 * each port pass owns its own identically-seeded stream — the established
 * TC-M5-01/05b posture).</p>
 */
public final class VegetationChunkGen {

    /** The MAGICAL biome type (the original's {@code BiomeDictionary Type.MAGICAL}). */
    static final TagKey<Biome> MAGICAL_TYPE = TagKey.create(Registries.BIOME,
            ResourceLocation.fromNamespaceAndPath("c", "is_magical"));

    /** The DESERT biome type — the original's {@code biome.topBlock == sand} twin. */
    static final TagKey<Biome> DESERT_TYPE = TagKey.create(Registries.BIOME,
            ResourceLocation.fromNamespaceAndPath("c", "is_desert"));

    /** 1.7.10 {@code BiomeGenBase.forestHills} (field_76785_t) — modern wooded_hills. */
    static final ResourceKey<Biome> FOREST_HILLS =
            ResourceKey.create(Registries.BIOME, ResourceLocation.withDefaultNamespace("wooded_hills"));

    /** 1.7.10 {@code BiomeGenBase.birchForestHills} (field_150582_Q) — modern birch_hills. */
    static final ResourceKey<Biome> BIRCH_FOREST_HILLS =
            ResourceKey.create(Registries.BIOME, ResourceLocation.withDefaultNamespace("birch_hills"));

    static {
        MagicChunkHooks.registerChunkGenHook(VegetationChunkGen::generateChunk);
    }

    /**
     * Forces this class (and the hook registration above) to initialize; called
     * by {@link AuraNodeChunkGen} BEFORE it registers its own hook, so the
     * vegetation pass runs first (the original's order). The class carries no
     * @EventBusSubscriber annotation: the tick driver lives in
     * {@link AuraNodeChunkGen}.
     */
    public static void ensureHookRegistered() {
        // no-op: touching the class is the point (static init registers).
    }

    private VegetationChunkGen() {
    }

    /** Chunks the harness gate skipped this JVM — census counter (t_764d1e8e pattern). */
    private static final AtomicLong GATED_SKIPS = new AtomicLong();
    private static final Logger LOGGER = LogUtils.getLogger();

    /** One vegetation pass for a chunk (public for the game test). */
    public static void generateChunk(final ServerLevel level, final ChunkPos pos, final WorldMagicData data) {
        if (MagicChunkHooks.deferredChunkGenGated()) {
            final long skipped = GATED_SKIPS.incrementAndGet();
            if (skipped == 1L || skipped % 200L == 0L) {
                LOGGER.info("CHUNKGEN-GATE -D{} armed: the deferred vegetation pass skipped {} chunk(s) "
                                + "(last chunk x={} z={} at gameTime {} in dimension {}); -Ptc.chunkGenOn re-arms it",
                        MagicChunkHooks.NO_CHUNK_GEN_PROPERTY, skipped, pos.x, pos.z,
                        level.getGameTime(), level.dimension().location());
            }
            return;
        }
        if (!level.dimension().equals(Level.OVERWORLD)) {
            return; // generateVegetation lives in generateSurface — overworld only
        }
        if (NodeGeneration.isDimBlacklisted(level.dimension())) {
            return; // original: blacklist == -1 gate
        }
        if (!TcConfig.getBool(TcConfigCatalog.GENERATE_TREES)) {
            return; // Config.genTrees gate
        }
        // The original's generator-name "flat" guard is not reproduced (BD-175).
        final Random random = new Random(level.getSeed() ^ pos.asLong(pos.x, pos.z));
        generateVegetation(level, pos, random);
    }

    /**
     * The original's {@code generateVegetation} body verbatim, including the
     * roll order (silverwood 1/60==3, greatwood 1/25==7, then the flower
     * column roll). Package-visible with an injected random for the seeded
     * parity test.
     */
    static void generateVegetation(final ServerLevel level, final ChunkPos pos, final Random random) {
        if (random.nextInt(60) == 3) {
            generateSilverwood(level, random, pos);
        }
        if (random.nextInt(25) == 7) {
            generateGreatwood(level, random, pos);
        }
        final int randPosX = pos.x * 16 + random.nextInt(16);
        final int randPosZ = pos.z * 16 + random.nextInt(16);
        final int randPosY = level.getHeight(Heightmap.Types.WORLD_SURFACE, randPosX, randPosZ);
        if (randPosY <= level.getMaxBuildHeight()) { // original's getActualHeight guard (vestigial)
            final Holder<Biome> biome = level.getBiome(new BlockPos(randPosX, randPosY, randPosZ));
            // The original's test is biome.topBlock == sand; 1.21.1 biomes carry
            // no top-block field, so the DESERT type (exactly the sand-topped
            // biomes in 1.7.10 vanilla) stands in.
            if (biome.is(DESERT_TYPE) && biome.value().getBaseTemperature() > 1.0F
                    && random.nextInt(30) == 0) {
                new WorldGenCustomFlowers(3).generate(level, random,
                        new BlockPos(randPosX, randPosY, randPosZ));
            }
        }
    }

    /**
     * The original's {@code generateSilverwood}: one column in the chunk; the
     * tree grows iff the biome is not the magical forest, not taint, and is
     * MAGICAL-type or one of the two hill biomes. The magical-forest
     * exclusion is live via {@link TcBiomes#MAGICAL_FOREST} (the biome landed
     * with TC-M5-05c-fu2 and joins the MAGICAL tag, so the original's
     * {@code biome != magicalForest} clause must be explicit now); the taint
     * exclusion is live via {@link BiomeAura#isTaintBiome}.
     */
    static boolean generateSilverwood(final ServerLevel level, final Random random, final ChunkPos pos) {
        final int x = pos.x * 16 + random.nextInt(16);
        final int z = pos.z * 16 + random.nextInt(16);
        final int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
        final Holder<Biome> biome = level.getBiome(new BlockPos(x, y, z));
        final boolean generate = !biome.is(TcBiomes.MAGICAL_FOREST)
                && !BiomeAura.isTaintBiome(biome)
                && (biome.is(MAGICAL_TYPE)
                    || biome.is(FOREST_HILLS)
                    || biome.is(BIRCH_FOREST_HILLS));
        if (!generate) {
            return false;
        }
        return new WorldGenSilverwoodTrees(false, 7, 4).generate(level, random, new BlockPos(x, y, z));
    }

    /**
     * The original's {@code generateGreatwood}: one column in the chunk; the
     * biome's greatwood chance (BiomeHandler table, ported as
     * {@link BiomeAura#supportsGreatwood}) beats a float roll; the spider
     * variant rolls 1-in-8 only when the gate passed (the original's ternary
     * consumes the float first, the spider roll second).
     */
    static boolean generateGreatwood(final ServerLevel level, final Random random, final ChunkPos pos) {
        final int x = pos.x * 16 + random.nextInt(16);
        final int z = pos.z * 16 + random.nextInt(16);
        final int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
        final Holder<Biome> biome = level.getBiome(new BlockPos(x, y, z));
        if (!(BiomeAura.supportsGreatwood(biome) > random.nextFloat())) {
            return false;
        }
        return new WorldGenGreatwoodTrees(0).generate(level, random, new BlockPos(x, y, z),
                random.nextInt(8) == 0);
    }
}
