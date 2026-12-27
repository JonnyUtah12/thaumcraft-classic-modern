package com.jonnyutah12.thaumcraftclassic.worldgen;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import com.jonnyutah12.thaumcraftclassic.config.TcConfig;
import com.jonnyutah12.thaumcraftclassic.world.MagicChunkHooks;
import com.jonnyutah12.thaumcraftclassic.world.WorldMagicData;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Drives vis node generation from the chunk pipeline (TC-M5-01). Replaces the
 * original's {@code ThaumcraftWorldGenerator.generateSurface}/{@code
 * generateNether} entry points (worldgen IWorldGenerator), which map onto the
 * TC-M2-02 {@link MagicChunkHooks} deferred-chunk pipeline: one pass per chunk,
 * tracked by the {@code magicGenDone} marker (the modern regenKey equivalent).
 *
 * <p>Dimension gates are transcribed from the original: the End gets nothing,
 * the Nether gets wild nodes only (its totem check belongs to the structure
 * milestone), Outer Lands dimensions get their maze only (registered by
 * TC-M6-04f), and blacklisted dimensions skip the surface path. The
 * {@code World_Generation.generate_aura_nodes} option gates everything, as
 * {@code Config.genAura} did.</p>
 *
 * <p>Per-chunk aura values: the biome aura potential (BiomeHandler table) is
 * recorded as the chunk's vis density with purity 100 (pristine baseline;
 * flux/taint lower it via later milestones). The original had no per-chunk
 * ambient vis store — TC4 vis lived only in nodes — so the aspect map stays
 * empty at generation; TC-M5-03 (flux) writes ambient aspects.</p>
 *
 * <p>Deviations from the original, both deliberate: the per-chunk RNG is seeded
 * from the world seed + chunk coords (the original used the unsalted
 * {@code world.rand}, making node placement load-order dependent), and the
 * {@code World_Regeneration.*} options have no effect here because the modern
 * pipeline generates each chunk exactly once (docs/architecture/worldgen.md
 * note 7).</p>
 */
@EventBusSubscriber(modid = ThaumcraftClassic.MOD_ID)
public final class AuraNodeChunkGen {

    /** Baseline purity of freshly generated aura (100 = pristine; flux/taint reduce it). */
    public static final int PRISTINE_PURITY = 100;

    static {
        // Class-loaded by the @EventBusSubscriber scan at mod construction —
        // the right moment to join the chunk pipeline. Registration order ==
        // execution order in MagicChunkHooks.HOOKS, so the vegetation pass is
        // touched FIRST here: the original's generateSurface ran
        // generateVegetation before the aura block, and the wild-node surface
        // scan (firstUncoveredY) must see the trees (worldgen.md TC-M5-05c).
        VegetationChunkGen.ensureHookRegistered();
        MagicChunkHooks.registerChunkGenHook(AuraNodeChunkGen::generateChunk);
        // Registration order == execution order in MagicChunkHooks.HOOKS, so the
        // TC-M5-05b structure pass must be touched here: its totem gate reads the
        // aura nodes this pass just created. Touching the class (not merely
        // naming it) is what runs its static initializer; the structure pass is
        // not itself an EventBusSubscriber, since the fml scan rejects annotated
        // classes without a @SubscribeEvent method.
        StructureChunkGen.ensureHookRegistered();
    }

    private AuraNodeChunkGen() {
    }

    /**
     * TC4 parity: EventHandlerWorld/ThaumcraftWorldGenerator ran magic gen from
     * a server-tick queue. This is the driver {@link MagicChunkHooks} was
     * designed for (M2-02 left it to M5).
     */
    @SubscribeEvent
    static void onServerTickPost(final ServerTickEvent.Post event) {
        for (final ServerLevel level : event.getServer().getAllLevels()) {
            MagicChunkHooks.runPendingChunkGen(level);
        }
    }

    /** One magic-generation pass for a chunk (public for the game test). */
    public static void generateChunk(final ServerLevel level, final ChunkPos pos, final WorldMagicData data) {
        final ResourceKey<Level> dimension = level.dimension();
        if (dimension.equals(Level.END)) {
            return; // original: End gets no TC features
        }
        if (NodeGeneration.isOuterLandsDimension(dimension)) {
            return; // Outer Lands gets the maze only (TC-M6-04f)
        }
        if (!TcConfig.getBool(com.jonnyutah12.thaumcraftclassic.config.TcConfigCatalog.GENERATE_AURA_NODES)) {
            return; // Config.genAura gate
        }

        final int nodeRarity = TcConfig.getInt(com.jonnyutah12.thaumcraftclassic.config.TcConfigCatalog.NODE_RARITY);
        final Random random = new Random(level.getSeed() ^ pos.asLong(pos.x, pos.z));

        if (dimension.equals(Level.NETHER)) {
            // Original generateNether: wild nodes only (totems belong to structures).
            NodeGeneration.generateWildNodes(level, pos, random, nodeRarity, false);
            recordAura(level, pos, data);
            return;
        }

        // Original generateSurface: the aura block is skipped for blacklisted
        // dimensions (its "blacklist == 0 || == 2" gate).
        if (NodeGeneration.isDimBlacklisted(dimension)) {
            return;
        }
        // Original generateSurface:431-440 (TC-M5-05c): each scattered feature
        // (village, desert temple, jungle temple, swamp hut — the 1.7.10
        // MapGenScatteredFeature set; igloo arrived in 1.9 and is NOT in the
        // original's set) gets exactly one vis node at its centre, placed
        // before the wild-node roll and suppressing it for this chunk. The
        // modern structure-reference table (startsForStructure reads the
        // chunk's STRUCTURE_REFERENCES — references exist for every chunk the
        // feature's bounding box touches; the original tested the chunk centre
        // inside the box, but the dedup map makes the difference immaterial:
        // one node per feature either way). The dedup set is the original's
        // {@code structureNode} map, keyed by the feature's bounding-box
        // centre (the original keyed the feature-centre ChunkPosition) and the
        // node rides that centre column at surface + 3, exactly as there.
        final boolean auraGen = placeScatteredFeatureNode(level, pos, random);
        NodeGeneration.generateWildNodes(level, pos, random, nodeRarity, auraGen);
        recordAura(level, pos, data);
    }

    /** The 1.7.10 MapGenScatteredFeature set — the features that seed a node
     *  (one village generator there; the five modern village variants here). */
    private static final Set<ResourceKey<net.minecraft.world.level.levelgen.structure.Structure>>
            SCATTERED_FEATURES = Set.of(
            net.minecraft.world.level.levelgen.structure.BuiltinStructures.VILLAGE_PLAINS,
            net.minecraft.world.level.levelgen.structure.BuiltinStructures.VILLAGE_DESERT,
            net.minecraft.world.level.levelgen.structure.BuiltinStructures.VILLAGE_SAVANNA,
            net.minecraft.world.level.levelgen.structure.BuiltinStructures.VILLAGE_SNOWY,
            net.minecraft.world.level.levelgen.structure.BuiltinStructures.VILLAGE_TAIGA,
            net.minecraft.world.level.levelgen.structure.BuiltinStructures.DESERT_PYRAMID,
            net.minecraft.world.level.levelgen.structure.BuiltinStructures.JUNGLE_TEMPLE,
            net.minecraft.world.level.levelgen.structure.BuiltinStructures.SWAMP_HUT);

    /** Features already given their centre node this JVM — the {@code structureNode} twin. */
    private static final Set<BlockPos> SEEN_FEATURE_CENTRES = ConcurrentHashMap.newKeySet();

    /**
     * The original's scattered-feature branch: first not-yet-seen feature
     * overlapping this chunk gets its node at the feature centre. Returns the
     * original's {@code auraGen} flag (suppresses this chunk's wild-node
     * roll). Package-visible for the parity probe.
     */
    static boolean placeScatteredFeatureNode(final ServerLevel level, final ChunkPos pos,
                                             final Random random) {
        final List<BlockPos> centres = new ArrayList<>();
        for (final net.minecraft.world.level.levelgen.structure.StructureStart start
                : level.structureManager().startsForStructure(pos, structure ->
                        level.registryAccess()
                                .registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE)
                                .getResourceKey(structure)
                                .map(SCATTERED_FEATURES::contains).orElse(false))) {
            if (start.isValid()) {
                centres.add(start.getBoundingBox().getCenter());
            }
        }
        final BlockPos centre = firstUnseenCentre(centres, SEEN_FEATURE_CENTRES);
        if (centre == null) {
            return false;
        }
        final int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, centre.getX(), centre.getZ()) + 3;
        NodeGeneration.createRandomNodeAt(level, centre.getX(), y, centre.getZ(), random,
                false, false, false);
        return true;
    }

    /**
     * The original's {@code structureNode.containsKey} check + put, as a pure
     * step: the first centre not yet in {@code seen}, marked seen, or null.
     * Unit-pinned by {@code ScatteredFeatureDedupTest}.
     */
    static BlockPos firstUnseenCentre(final List<BlockPos> centres, final Set<BlockPos> seen) {
        for (final BlockPos centre : centres) {
            if (seen.add(centre)) {
                return centre;
            }
        }
        return null;
    }

    /** Record the chunk's biome aura potential + pristine purity (TC-M4-02 AmbientVis contract). */
    private static void recordAura(final ServerLevel level, final ChunkPos pos, final WorldMagicData data) {
        final Holder<Biome> biome = level.getBiome(pos.getMiddleBlockPosition(0));
        data.setAura(pos, BiomeAura.getBiomeAura(biome), PRISTINE_PURITY);
    }
}
