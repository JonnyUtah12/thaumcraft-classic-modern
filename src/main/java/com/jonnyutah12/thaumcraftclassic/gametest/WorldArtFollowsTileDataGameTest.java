package com.jonnyutah12.thaumcraftclassic.gametest;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import com.jonnyutah12.thaumcraftclassic.aspect.Aspect;
import com.jonnyutah12.thaumcraftclassic.blocks.BlockCrystal;
import com.jonnyutah12.thaumcraftclassic.blocks.BlockCustomOreItem;
import com.jonnyutah12.thaumcraftclassic.blocks.BlockMirror;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogDecorativeBlocks;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogDevices;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogEssentiaStorage;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogFurniture;
import com.jonnyutah12.thaumcraftclassic.render.art.CrystalWorldArt;
import com.jonnyutah12.thaumcraftclassic.render.art.JarWorldArt;
import com.jonnyutah12.thaumcraftclassic.render.art.MirrorWorldArt;
import com.jonnyutah12.thaumcraftclassic.render.art.TableWorldArt;
import com.jonnyutah12.thaumcraftclassic.tiles.TileCrystal;
import com.jonnyutah12.thaumcraftclassic.tiles.TileJarFillable;
import com.jonnyutah12.thaumcraftclassic.tiles.TileJarFillableVoid;
import com.jonnyutah12.thaumcraftclassic.tiles.TileMirror;
import com.jonnyutah12.thaumcraftclassic.tiles.TileMirrorEssentia;
import com.jonnyutah12.thaumcraftclassic.tiles.TileSpa;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * BD-58 slice 4 (t_9b8c0c39, routes D-024): the world art is <b>driven by tile
 * data</b> — the sibling cards' unit tests pin the plan formulas and the
 * renderer registration; these probes pin the half neither can reach: a real
 * placed tile in a real level, mutated through the tile's own data paths, with
 * the observable the renderer reads every frame changing accordingly. The
 * mutation proof is the card's standard — mutate the data source, show the gate
 * go red; the deliberate-revert red run is recorded on the card.
 *
 * <p><b>Per scene (D-024):</b></p>
 * <ul>
 *   <li><b>Jar (scene 1, t_cf6613be).</b> {@link JarWorldArt#plan(TileJarFillable)}
 *       is the data source {@code JarTer} reads every frame; the probe mutates the
 *       placed tile's amount/aspect/filter/facing through the original's own
 *       container calls and asserts the plan follows. Both jar tile types
 *       ({@code TILE_JAR} + {@code TILE_JAR_VOID}) share the one plan class, as
 *       the original served every {@code TileJarFillable} through one renderer
 *       (TileJarRenderer.java:47-86).</li>
 *   <li><b>Crystal (scene 2, t_cf6613be).</b> The TER reads the blockstate
 *       {@code VARIANT} + {@code TileCrystal.getOrientation()} + the tile's
 *       position + the level game time. The probe mutates the orientation field
 *       and re-places the block at a different variant, asserting the placement
 *       pivot, the seeded cluster and the tints follow.</li>
 *   <li><b>Table (scene 3, t_9a611ffb).</b> A static model with NO renderer — the
 *       blockstate JSON <em>is</em> the renderer, and the data source is the
 *       block state's {@code variant}, not tile data. The probe reads the shipped
 *       JSON off the classpath, asserts it keys the cloth for the original's
 *       {@code md < 6} gate (TileTableRenderer.java:22) with the pair-placed
 *       variant's 90° yaw (:27-29), cross-checks {@link TableWorldArt}'s formula
 *       against it, and asserts a placed table keeps the variant in the world
 *       state.</li>
 *   <li><b>Armourer's stand (scene 4).</b> DECLINED upstream — the citations
 *       ({@code BlockArmourersStandRenderer}/{@code BlockEntityDummyRenderer})
 *       are phantoms and the port ships no armour-stand block (D-024, measured:
 *       0 hits under {@code src/main}). There is no tile to mutate and no art to
 *       follow data, so the probe pins the decline itself: no registered
 *       thaumcraft block/item/tile-type id may name it. The unit pin
 *       {@code TableMirrorWorldArtTest.armourerStandDeclinesBecauseTheReferenceHasNoRenderer}
 *       keeps no plan class or renderer growing for it.</li>
 *   <li><b>Mirror/portal (scene 5, t_9a611ffb).</b> The pane/portal plan reads
 *       {@code TileMirror.isLinkValidSimple()} + {@code instability} every frame
 *       (MirrorBlockEntityRenderer). The probe places both mirror families (the
 *       tile-factory wiring t_9a611ffb landed is the prerequisite), links two
 *       mirrors through the tiles' own link fields, and mutates the link and the
 *       instability to assert the pane swap, the portal layers and the jitter
 *       offset follow.</li>
 *   <li><b>Spa water (scene 6, t_9a611ffb).</b> No renderer — the platform's
 *       fluid renderer draws a <b>placed fluid block</b>; the observable is the
 *       fluid above the spa. D-024 names this probe
 *       ({@code spawaterfollowsthetank}): the tank's fluid identity, amount and
 *       mix flag are the data source, and the placed fluid must follow. The
 *       mix-ON arm dispenses nothing because bath salts
 *       ({@code thaumcraft:itembathsalts}) are not registered — a content-mapping
 *       {@code not_started} row; the salt gate is {@code !isEmpty()}-guarded (a
 *       fix this card landed — see the probe javadoc); if that item lands, this
 *       arm must be re-pointed.</li>
 * </ul>
 *
 * <p><b>What is NOT proved here: pixels.</b> The dedicated-server harness
 * never bakes the block atlas, so these probes pin the <b>data plans</b> and
 * the <b>published bytes</b>, not the rendered output. The atlas-publication
 * gap the slice-4 landing flagged (cloth sheet + portal sprites were not
 * block-atlas materials) closed with t_d340ad1d's build-time copy;
 * {@code atlasSpritesShipRealBytesWhenTheOverlayIsInstalled} pins that the
 * three copied sprites ship as real PNG bytes in an overlay build and stay
 * absent in the code-only jar (the D-004 flat-stand-in posture). Every probe owns a padded cell
 * ({@code template = "gametest_pad_32"}) so no neighbour's {@code setBlock} or
 * fluid can land on its fixtures (docs/testing.md#pad-template-owned-cell), and
 * world reads go through {@code helper.absolutePos} / {@code helper.getBlockEntity}
 * — never the raw level at a relative position.</p>
 */
@GameTestHolder(ThaumcraftClassic.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WorldArtFollowsTileDataGameTest {

    private WorldArtFollowsTileDataGameTest() {
    }

    // ------------------------------------------------------------ scene 1: jar

    /**
     * The jar's fluid + label plan is a pure read of the tile every frame
     * (JarTer calls {@link JarWorldArt#plan(TileJarFillable)} with no visual
     * state of its own), so mutating the tile's data — amount, held aspect,
     * filter, facing — must move the plan with it. Each expected value is
     * computed from first principles over the tile's LIVE fields, so a plan
     * that caches, constants, or reads the wrong field reddens this probe.
     */
    @GameTest(template = "gametest_pad_32")
    public static void jarArtFollowsTheTilesFillAndFilter(final GameTestHelper helper) {
        final BlockPos jarPos = new BlockPos(1, 1, 1);
        final BlockPos voidPos = new BlockPos(4, 1, 1);
        helper.setBlock(jarPos, CatalogEssentiaStorage.jarState(false));
        helper.setBlock(voidPos, CatalogEssentiaStorage.jarState(true));

        final BlockEntity jarBe = helper.getBlockEntity(jarPos);
        helper.assertTrue(jarBe instanceof TileJarFillable
                        && jarBe.getType() == CatalogEssentiaStorage.TILE_JAR.get(),
                "blockjar variant 0 must place the warded jar tile the renderer is registered for (TILE_JAR), got "
                        + jarBe + " at " + stateAt(helper, jarPos));
        final TileJarFillable jar = (TileJarFillable) jarBe;
        final BlockEntity voidBe = helper.getBlockEntity(voidPos);
        helper.assertTrue(voidBe instanceof TileJarFillableVoid
                        && voidBe.getType() == CatalogEssentiaStorage.TILE_JAR_VOID.get(),
                "blockjar variant 3 must place the void jar tile (TILE_JAR_VOID), got " + voidBe);
        final TileJarFillable voidJar = (TileJarFillable) voidBe;

        final Aspect terra = Aspect.getAspect("terra");
        final Aspect aer = Aspect.getAspect("aer");
        final Aspect aqua = Aspect.getAspect("aqua");
        helper.assertTrue(terra != null && aer != null && aqua != null,
                "the probe's aspects must resolve in the live registry (terra/aer/aqua)");

        // Baseline: an empty, unfiltered jar plans no fluid and no label.
        JarWorldArt.Plan plan = JarWorldArt.plan(jar);
        helper.assertTrue(!plan.fluidVisible(),
                "an empty jar (amount=0) must plan no fluid — the original's gate is amount > 0 (TileJarRenderer.java:48)");
        helper.assertTrue(Math.abs(plan.fluidTop() - JarWorldArt.FLUID_BASE_Y) < 1e-6f,
                "an empty jar's fluid surface must sit at the base " + JarWorldArt.FLUID_BASE_Y
                        + ", got " + plan.fluidTop());
        helper.assertTrue(!plan.labelVisible(),
                "a jar with no aspectFilter must plan no label (TileJarRenderer.java:52-85 draws it only when labelled)");
        helper.assertTrue(plan.filterColor() == 0xFFFFFF,
                "an unlabelled jar's filter colour must be the frame white 0xFFFFFF, got " + plan.filterColor());
        helper.assertTrue(plan.facingDegrees() == 0,
                "facing 2 (north, the placer default) must plan 0 degrees of label rotation, got " + plan.facingDegrees());
        helper.assertTrue(plan.tiltDegrees() == 0,
                "an unfiltered jar's crooked-label tilt must be 0, got " + plan.tiltDegrees());

        // MUTATION 1 — the fill: through the original's own container call.
        final int leftover = jar.addToContainer(terra, 16);
        helper.assertTrue(leftover == 0 && jar.amount == 16,
                "addToContainer(terra, 16) into an empty jar must store all 16, got amount=" + jar.amount
                        + " leftover=" + leftover);
        plan = JarWorldArt.plan(jar);
        helper.assertTrue(plan.fluidVisible(),
                "a jar holding 16 must plan visible fluid (amount > 0 gate)");
        final float expectedTop16 = JarWorldArt.FLUID_BASE_Y
                + (16f / (float) jar.maxAmount()) * JarWorldArt.FILL_PER_UNIT;
        helper.assertTrue(Math.abs(plan.fluidTop() - expectedTop16) < 1e-6f,
                "the fluid surface must be base + amount/maxAmount*0.625 (TileJarRenderer.java:110-112) at amount=16:"
                        + " expected " + expectedTop16 + ", got " + plan.fluidTop());
        helper.assertTrue(plan.fluidColor() == terra.getColor(),
                "the fluid colour must be the held aspect's colour (TileJarRenderer.java:114-116): expected "
                        + terra.getColor() + ", got " + plan.fluidColor());

        // MUTATION 2 — more fill: the surface must rise with the amount.
        jar.addToContainer(terra, 16);
        helper.assertTrue(jar.amount == 32, "the second push must stack to 32, got " + jar.amount);
        plan = JarWorldArt.plan(jar);
        final float expectedTop32 = JarWorldArt.FLUID_BASE_Y
                + (32f / (float) jar.maxAmount()) * JarWorldArt.FILL_PER_UNIT;
        helper.assertTrue(Math.abs(plan.fluidTop() - expectedTop32) < 1e-6f,
                "the surface must follow the amount up: expected " + expectedTop32 + ", got " + plan.fluidTop());
        helper.assertTrue(plan.fluidTop() > expectedTop16,
                "the surface must rise monotonically with the fill, got " + plan.fluidTop() + " vs " + expectedTop16);

        // MUTATION 3 — the contents: drain, refill with a different aspect.
        helper.assertTrue(jar.takeFromContainer(terra, 32),
                "draining the full 32 of terra must succeed");
        helper.assertTrue(jar.amount == 0 && jar.aspect == null,
                "an emptied jar must hold no aspect, got amount=" + jar.amount + " aspect=" + jar.aspect);
        jar.addToContainer(aer, 8);
        plan = JarWorldArt.plan(jar);
        helper.assertTrue(plan.fluidColor() == aer.getColor() && plan.fluidColor() != terra.getColor(),
                "the fluid colour must follow the held aspect: expected " + aer.getColor()
                        + ", got " + plan.fluidColor());

        // MUTATION 4 — the filter: the label appears with the filter's colour
        // and the original's crooked jitter over the tile's live fields.
        jar.aspectFilter = aer;
        plan = JarWorldArt.plan(jar);
        helper.assertTrue(plan.labelVisible(),
                "a jar with an aspectFilter must plan the label (TileJarRenderer.java:52-85)");
        helper.assertTrue(plan.filterColor() == aer.getColor(),
                "the label's filter colour must be the filter aspect's: expected " + aer.getColor()
                        + ", got " + plan.filterColor());
        final int expectedTilt = (aer.getTag().hashCode() + jar.getBlockPos().getX() + jar.facing) % 4 - 2;
        helper.assertTrue(plan.tiltDegrees() == expectedTilt,
                "the crooked tilt must be (tagHash + x + facing) % 4 - 2 over the tile's live fields"
                        + " (TileJarRenderer.java:65): expected " + expectedTilt + ", got " + plan.tiltDegrees());

        // MUTATION 5 — the facing: the label rotation and the tilt follow it.
        jar.facing = 3;
        plan = JarWorldArt.plan(jar);
        helper.assertTrue(plan.facingDegrees() == 180,
                "facing 3 (south) must plan 180 degrees (TileJarRenderer.java:54-63), got " + plan.facingDegrees());
        helper.assertTrue(plan.tiltDegrees() == ((aer.getTag().hashCode() + jar.getBlockPos().getX() + 3) % 4 - 2),
                "the tilt must follow the facing through the jitter formula, got " + plan.tiltDegrees());
        jar.facing = 4;
        helper.assertTrue(JarWorldArt.plan(jar).facingDegrees() == 270,
                "facing 4 (west) must plan 270 degrees, got " + JarWorldArt.plan(jar).facingDegrees());
        jar.facing = 5;
        helper.assertTrue(JarWorldArt.plan(jar).facingDegrees() == 90,
                "facing 5 (east) must plan 90 degrees, got " + JarWorldArt.plan(jar).facingDegrees());
        jar.facing = 2;
        helper.assertTrue(JarWorldArt.plan(jar).facingDegrees() == 0,
                "facing 2 (north) must plan 0 degrees, got " + JarWorldArt.plan(jar).facingDegrees());

        // The void jar shares the one plan class — the original served every
        // TileJarFillable through one renderer, and so does the port's JarTer.
        voidJar.addToContainer(aqua, 24);
        final JarWorldArt.Plan voidPlan = JarWorldArt.plan(voidJar);
        helper.assertTrue(voidPlan.fluidVisible(),
                "the void jar holding 24 must plan visible fluid through the SAME plan class (shared JarTer)");
        final float expectedVoidTop = JarWorldArt.FLUID_BASE_Y
                + (24f / (float) voidJar.maxAmount()) * JarWorldArt.FILL_PER_UNIT;
        helper.assertTrue(Math.abs(voidPlan.fluidTop() - expectedVoidTop) < 1e-6f,
                "the void jar's surface must follow its own amount: expected " + expectedVoidTop
                        + ", got " + voidPlan.fluidTop());
        helper.assertTrue(voidPlan.fluidColor() == aqua.getColor(),
                "the void jar's fluid colour must be its held aspect's, got " + voidPlan.fluidColor());

        helper.succeed();
    }

    // --------------------------------------------------------- scene 2: crystal

    /**
     * The crystal TER reads four tile-side inputs every frame: the blockstate
     * {@code VARIANT} (the cluster seed + tint index), {@code TileCrystal}'s
     * orientation field (the placement pivot), the tile's position (in the
     * seed) and the level game time (the shade pulse). This probe mutates the
     * orientation field and re-places the block at other variants, asserting
     * the plan inputs follow; the game-time pulse itself is a unit pin
     * (CrystalWorldArtTest).
     */
    @GameTest(template = "gametest_pad_32")
    public static void crystalArtFollowsTheTilesVariantAndOrientation(final GameTestHelper helper) {
        final BlockPos pos = new BlockPos(1, 1, 1);
        // A sturdy floor first, so even a stray neighbour update cannot drop the
        // cluster mid-probe (BlockCrystal.neighborChanged destroys an
        // unsupported cluster).
        helper.setBlock(pos.below(), Blocks.STONE.defaultBlockState());
        helper.setBlock(pos, crystalState(BlockCrystal.VARIANT_WATER));

        final BlockEntity be = helper.getBlockEntity(pos);
        helper.assertTrue(be instanceof TileCrystal
                        && be.getType() == CatalogDecorativeBlocks.TILE_CRYSTAL.get(),
                "blockcrystal variant 2 must place the cluster tile the renderer is registered for (TILE_CRYSTAL), got "
                        + be);
        final TileCrystal crystal = (TileCrystal) be;
        final BlockPos abs = helper.absolutePos(pos);

        helper.assertTrue(CrystalWorldArt.drawsCluster(BlockCrystal.VARIANT_WATER),
                "variant 2 (water) is inside the cluster gate (0..6) and must draw");

        // MUTATION 1 — the orientation field: the placement pivot follows it.
        helper.assertTrue(crystal.getOrientation() == Direction.UP,
                "a fresh cluster records the original's default orientation UP (TileCrystal)");
        final CrystalWorldArt.Placement up = CrystalWorldArt.placement(crystal.getOrientation());
        helper.assertTrue(up.equals(CrystalWorldArt.placement(Direction.UP)),
                "the UP placement must be the reference pivot (TileCrystalRenderer.java:20-39)");
        crystal.setOrientation(Direction.DOWN);
        helper.assertTrue(crystal.getOrientation() == Direction.DOWN,
                "the tile must keep the orientation it was given");
        final CrystalWorldArt.Placement down = CrystalWorldArt.placement(crystal.getOrientation());
        helper.assertTrue(!down.equals(up),
                "the DOWN pivot must differ from the UP pivot — the plan reads the tile's orientation field, not a"
                        + " constant: got " + down + " for both");

        // The seed: deterministic per (variant, position), and the position is
        // part of the seed (new Random(variant + x + y*z), :80).
        final List<CrystalWorldArt.Shard> shards = CrystalWorldArt.shards(BlockCrystal.VARIANT_WATER, abs);
        helper.assertTrue(shards.size() == CrystalWorldArt.SHARD_COUNT,
                "the cluster is one main shard plus five satellites (:70-105), got " + shards.size());
        helper.assertTrue(shards.equals(CrystalWorldArt.shards(BlockCrystal.VARIANT_WATER, abs)),
                "the cluster must be deterministic for one seed, so two reads of the same tile agree");
        helper.assertTrue(!shards.equals(CrystalWorldArt.shards(BlockCrystal.VARIANT_WATER, abs.offset(3, 0, 0))),
                "the seed includes the position (x + y*z), so a different cell must draw a different cluster —"
                        + " identical clusters mean the plan ignores the tile's position");

        // The tint follows the variant: colors[variant + 1], index 0 the unused
        // white entry (:73-77).
        helper.assertTrue(CrystalWorldArt.mainTint(BlockCrystal.VARIANT_WATER)
                        == BlockCustomOreItem.COLORS[BlockCrystal.VARIANT_WATER + 1],
                "variant 2's main tint must be colors[3], got " + CrystalWorldArt.mainTint(BlockCrystal.VARIANT_WATER));

        // MUTATION 2 — the world-side variant: re-place the same cell at the
        // mixed variant; the seed and the tints must follow the new data.
        helper.setBlock(pos, crystalState(BlockCrystal.VARIANT_MIXED));
        final BlockEntity mixedBe = helper.getBlockEntity(pos);
        helper.assertTrue(mixedBe instanceof TileCrystal,
                "the mixed variant (6) must still place the cluster tile, got " + mixedBe);
        final List<CrystalWorldArt.Shard> mixedShards = CrystalWorldArt.shards(BlockCrystal.VARIANT_MIXED, abs);
        helper.assertTrue(!mixedShards.equals(shards),
                "the seed includes the variant, so variant 6 at the same cell must draw a different cluster —"
                        + " identical clusters mean the plan ignores the variant");
        helper.assertTrue(CrystalWorldArt.mainTint(BlockCrystal.VARIANT_MIXED) == BlockCustomOreItem.COLORS[5],
                "the mixed cluster keeps colors[5] (:73-77), got " + CrystalWorldArt.mainTint(BlockCrystal.VARIANT_MIXED));
        helper.assertTrue(CrystalWorldArt.mainTint(BlockCrystal.VARIANT_MIXED)
                        != CrystalWorldArt.mainTint(BlockCrystal.VARIANT_WATER),
                "the mixed tint must differ from the water tint — the tints follow the variant");
        helper.assertTrue(CrystalWorldArt.satelliteTint(BlockCrystal.VARIANT_MIXED, 1)
                        == BlockCustomOreItem.COLORS[1]
                        && CrystalWorldArt.satelliteTint(BlockCrystal.VARIANT_MIXED, 5)
                        == BlockCustomOreItem.COLORS[6],
                "inside the mixed variant the satellites cycle colors[a == 5 ? 6 : a] for a = 1..5 (:93-96)");

        // MUTATION 3 — the gate: variant 7 (the eldritch crystal, not shipped —
        // TC-M6-04f) draws no cluster and places no tile. The no-tile arm needs
        // a FRESH cell: a same-block setBlock replacement keeps the incumbent
        // block entity (BlockBehaviour.onRemove removes it only when
        // !state.is(newState.getBlock())), so re-placing the crystal at its own
        // position would still read the variant-2 tile back.
        helper.assertTrue(!CrystalWorldArt.drawsCluster(BlockCrystal.VARIANT_STRANGE),
                "variant 7 is past the cluster gate (BlockCrystal.VARIANT_MIXED) and must draw no cluster —"
                        + " the original's colors[md + 1] would run off the seven-entry array there");
        final BlockPos freshPos = pos.offset(4, 0, 0);
        helper.setBlock(freshPos, crystalState(BlockCrystal.VARIANT_STRANGE));
        helper.assertTrue(helper.getLevel().getBlockEntity(helper.absolutePos(freshPos)) == null,
                "variant 7's TileEldritchCrystal is not shipped, so a fresh variant-7 cell must host no block"
                        + " entity, got " + helper.getLevel().getBlockEntity(helper.absolutePos(freshPos)));

        helper.succeed();
    }

    // ------------------------------------------------------------ scene 3: table

    /**
     * The table has NO renderer — D-024 scene 3 ships the cloth as a published
     * block state + port-authored model, and the blockstate JSON <em>is</em> the
     * renderer (TableWorldArt's javadoc). Its data source is the block state's
     * {@code variant}, so the probe asserts the three halves of that story:
     * the shipped JSON keys the cloth for the original's {@code md < 6} gate
     * with the pair-placed variant's 90° yaw, the formula ({@link TableWorldArt})
     * tells the same story, and a placed table keeps the variant in the world
     * state the JSON keys on.
     */
    @GameTest(template = "gametest_pad_32")
    public static void tableClothFollowsTheBlockStateVariant(final GameTestHelper helper) {
        final JsonObject root = parseAsset(helper, "blockstates/blocktable.json");
        final JsonObject variants = root.getAsJsonObject("variants");
        helper.assertTrue(variants != null,
                "blocktable.json must carry a variants object — it IS the table's renderer (D-024 scene 3)");

        for (int v = 0; v <= 15; v++) {
            final JsonElement key = variants.get("variant=" + v);
            helper.assertTrue(key != null && key.isJsonObject(),
                    "blocktable.json must enumerate variant=" + v + " — the block registers 0..15");
            final JsonObject entry = key.getAsJsonObject();
            helper.assertTrue(entry.has("model"),
                    "variant=" + v + " must name a model");
            final String model = entry.get("model").getAsString();
            final boolean jsonCloth = model.equals("thaumcraft:block/blocktable_cloth");

            // The formula and the JSON must tell the same story.
            final TableWorldArt.Plan plan = TableWorldArt.plan(v);
            helper.assertTrue(plan.cloth() == jsonCloth,
                    "variant " + v + ": TableWorldArt says cloth=" + plan.cloth() + " but the blockstate keys "
                            + model + " — the formula the gate cites and the JSON the renderer reads must agree");
            if (v <= TableWorldArt.CLOTH_LAST_VARIANT) {
                helper.assertTrue(jsonCloth,
                        "variants 0..5 carry the cloth — the original's md < 6 gate (TileTableRenderer.java:22) —"
                                + " but variant=" + v + " keys " + model);
            } else {
                helper.assertTrue(!jsonCloth,
                        "the original draws cloth for md < 6 only, so variants 6..15 must not carry it;"
                                + " variant=" + v + " keys " + model);
            }
            if (v == TableWorldArt.PAIR_PLACEMENT_VARIANT) {
                helper.assertTrue(plan.yawDeg() == TableWorldArt.PAIR_PLACEMENT_YAW
                                && entry.has("y") && entry.get("y").getAsInt() == TableWorldArt.PAIR_PLACEMENT_YAW,
                        "variant 1 (the pair-placed cloth) carries the original's extra 90° yaw"
                                + " (TileTableRenderer.java:27-29) in BOTH the plan and the JSON");
            } else {
                helper.assertTrue(plan.yawDeg() == 0,
                        "only the pair-placed variant 1 carries a yaw, variant " + v + " plans " + plan.yawDeg());
            }
        }

        // In-world: the variant the JSON keys on is the placed state's variant —
        // setBlock must carry it, or the cloth renders for the wrong metadata.
        final BlockPos pos = new BlockPos(1, 1, 1);
        final var table = CatalogFurniture.BLOCK_TABLE.get();
        helper.setBlock(pos, table.withVariant(0));
        helper.assertTrue(table.variant(stateAt(helper, pos)) == 0,
                "a placed variant-0 table must keep variant 0 in the world state (the cloth's data source), got "
                        + stateAt(helper, pos));
        helper.setBlock(pos, table.withVariant(1));
        helper.assertTrue(table.variant(stateAt(helper, pos)) == 1,
                "re-placing at variant 1 must carry variant 1 into the world state, got " + stateAt(helper, pos));
        helper.setBlock(pos, table.withVariant(14));
        helper.assertTrue(table.variant(stateAt(helper, pos)) == 14,
                "re-placing at variant 14 (the deconstruction table, no cloth) must carry variant 14, got "
                        + stateAt(helper, pos));

        helper.succeed();
    }

    // -------------------------------------------------- scene 4: armourer's stand

    /**
     * D-024 scene 4 DECLINED the armourer's stand: {@code BlockArmourersStandRenderer}
     * and {@code BlockEntityDummyRenderer} are phantoms (0 hits tree-wide in
     * {@code reference/decompiled/}), and the port ships no armour-stand block.
     * There is no tile to mutate and no art to follow data — this probe pins the
     * decline so it stays gate-visible: the day a card registers an armour-stand
     * id, this goes red and forces the art decision instead of silently shipping
     * a stand with no scene.
     */
    @GameTest(template = "gametest_pad_32")
    public static void armourersStandStaysDeclinedNoBlockIsRegistered(final GameTestHelper helper) {
        final List<String> hits = new ArrayList<>();
        for (final ResourceLocation id : BuiltInRegistries.BLOCK.keySet()) {
            if (id.getNamespace().equals(ThaumcraftClassic.MOD_ID) && id.getPath().contains("armour")) {
                hits.add("block:" + id);
            }
        }
        for (final ResourceLocation id : BuiltInRegistries.ITEM.keySet()) {
            if (id.getNamespace().equals(ThaumcraftClassic.MOD_ID) && id.getPath().contains("armour")) {
                hits.add("item:" + id);
            }
        }
        for (final ResourceLocation id : BuiltInRegistries.BLOCK_ENTITY_TYPE.keySet()) {
            if (id.getNamespace().equals(ThaumcraftClassic.MOD_ID) && id.getPath().contains("armour")) {
                hits.add("tile:" + id);
            }
        }
        helper.assertTrue(hits.isEmpty(),
                "D-024 scene 4 declined the armourer's stand (phantom citations, no block shipped); a registered"
                        + " thaumcraft id now names it: " + hits + " — re-decide the scene, do not silently ship it");
        helper.succeed();
    }

    // ----------------------------------------------------------- scene 5: mirror

    /**
     * The mirror pane/portal plan reads the tile's link state and instability
     * every frame (MirrorBlockEntityRenderer: {@code isLinkValidSimple()} swaps
     * the pane, {@code instability} drives the jitter). The tile-factory wiring
     * t_9a611ffb landed is the prerequisite this probe stands on: a placed
     * mirror must SPAWN its tile (variants 0-5 -> TileMirror, 6-11 ->
     * TileMirrorEssentia). The probe links two mirrors through the tiles' own
     * link fields — the renderer's own gate — and mutates the link and the
     * instability to assert the plan follows.
     */
    @GameTest(template = "gametest_pad_32")
    public static void mirrorPaneAndPortalFollowTheTilesLinkAndInstability(final GameTestHelper helper) {
        final BlockPos aPos = new BlockPos(1, 1, 1);
        final BlockPos bPos = new BlockPos(4, 1, 1);
        final BlockPos eaPos = new BlockPos(7, 1, 1);
        final BlockPos ebPos = new BlockPos(10, 1, 1);
        helper.setBlock(aPos, CatalogFurniture.BLOCK_MIRROR.get().withVariant(0));
        helper.setBlock(bPos, CatalogFurniture.BLOCK_MIRROR.get().withVariant(0));
        helper.setBlock(eaPos, CatalogFurniture.BLOCK_MIRROR.get().withVariant(BlockMirror.VARIANT_ESSENTIA_BASE));
        helper.setBlock(ebPos, CatalogFurniture.BLOCK_MIRROR.get()
                .withVariant(BlockMirror.VARIANT_ESSENTIA_BASE + 1));

        final BlockEntity aBe = helper.getBlockEntity(aPos);
        helper.assertTrue(aBe instanceof TileMirror && aBe.getType() == CatalogFurniture.TILE_MIRROR.get(),
                "mirror variant 0 must place the plain mirror tile the renderer reads (the t_9a611ffb"
                        + " tile-factory wiring), got " + aBe);
        final TileMirror a = (TileMirror) aBe;
        final BlockEntity bBe = helper.getBlockEntity(bPos);
        helper.assertTrue(bBe instanceof TileMirror, "the second mirror must place a TileMirror, got " + bBe);
        final TileMirror b = (TileMirror) bBe;
        final BlockEntity eaBe = helper.getBlockEntity(eaPos);
        helper.assertTrue(eaBe instanceof TileMirrorEssentia
                        && eaBe.getType() == CatalogFurniture.TILE_MIRROR_ESSENTIA.get(),
                "mirror variant 6 must place the essentia mirror tile, got " + eaBe);
        final TileMirrorEssentia ea = (TileMirrorEssentia) eaBe;
        final BlockEntity ebBe = helper.getBlockEntity(ebPos);
        helper.assertTrue(ebBe instanceof TileMirrorEssentia,
                "mirror variant 7 must place the essentia mirror tile, got " + ebBe);
        final TileMirrorEssentia eb = (TileMirrorEssentia) ebBe;

        final BlockPos aAbs = helper.absolutePos(aPos);
        final BlockPos bAbs = helper.absolutePos(bPos);
        final BlockPos eaAbs = helper.absolutePos(eaPos);
        final BlockPos ebAbs = helper.absolutePos(ebPos);
        final ResourceKey<Level> dim = helper.getLevel().dimension();

        // Baseline: unlinked mirrors plan the plain pane and no portal.
        helper.assertTrue(!a.isLinkValidSimple() && !b.isLinkValidSimple(),
                "a freshly placed mirror is unlinked");
        MirrorWorldArt.Plan plan = MirrorWorldArt.plan(a.isLinkValidSimple(),
                MirrorWorldArt.jitter(a.instability, 0.5f));
        helper.assertTrue(plan.paneSprite().equals(MirrorWorldArt.PANE_SPRITE),
                "an unlinked mirror must plan the mirrorpane quad (TileMirrorRenderer.java:627-629), got "
                        + plan.paneSprite());
        helper.assertTrue(plan.tunnelSprite() == null && plan.fieldSprite() == null,
                "an unlinked mirror must plan no portal layers, got " + plan.tunnelSprite() + "/" + plan.fieldSprite());
        helper.assertTrue(Math.abs(plan.paneOffset() - MirrorWorldArt.PANE_OFFSET) < 1e-6f,
                "an unlinked pane sits at the bare 0.02 standoff (:628), got " + plan.paneOffset());
        helper.assertTrue(a.instability == 0,
                "a fresh mirror's instability starts at 0, got " + a.instability);

        // MUTATION 1 — the link: set through the tiles' own fields, the state
        // the renderer's gate (isLinkValidSimple) reads.
        a.linked = true;
        a.linkX = bAbs.getX();
        a.linkY = bAbs.getY();
        a.linkZ = bAbs.getZ();
        a.linkDim = dim;
        b.linked = true;
        b.linkX = aAbs.getX();
        b.linkY = aAbs.getY();
        b.linkZ = aAbs.getZ();
        b.linkDim = dim;
        helper.assertTrue(a.isLinkValidSimple() && b.isLinkValidSimple(),
                "two mirrors linked to each other in this level must validate (the renderer's own gate)");
        plan = MirrorWorldArt.plan(a.isLinkValidSimple(), MirrorWorldArt.jitter(a.instability, 0.5f));
        helper.assertTrue(plan.paneSprite().equals(MirrorWorldArt.PANE_TRANSPARENT_SPRITE),
                "a linked mirror must swap to the mirrorpanetrans pane (TileMirrorRenderer.java:621), got "
                        + plan.paneSprite());
        helper.assertTrue(plan.tunnelSprite().equals(MirrorWorldArt.TUNNEL_SPRITE)
                        && plan.fieldSprite().equals(MirrorWorldArt.FIELD_SPRITE),
                "a linked mirror must plan the tunnel + particlefield portal layers (:34-574), got "
                        + plan.tunnelSprite() + "/" + plan.fieldSprite());

        // MUTATION 2 — the instability: the jitter scales the pane standoff.
        helper.assertTrue(MirrorWorldArt.jitter(0, 0.9f) == 0.0f,
                "zero instability must not jitter the pane");
        a.instability = 5000;
        final float jitter = MirrorWorldArt.jitter(a.instability, 0.5f);
        helper.assertTrue(Math.abs(jitter - 0.25f) < 1e-6f,
                "instability 5000 at render random 0.5 must jitter 0.25 (random * instability / 10000,"
                        + " TileMirrorRenderer.java:578-582), got " + jitter);
        plan = MirrorWorldArt.plan(true, jitter);
        helper.assertTrue(Math.abs(plan.paneOffset() - (MirrorWorldArt.PANE_OFFSET + 0.25f)) < 1e-6f,
                "the linked pane's standoff must carry the jitter over the 0.02 base (:619-621), got "
                        + plan.paneOffset());

        // MUTATION 3 — the unlink: the plan must fall back to the plain pane.
        a.linked = false;
        helper.assertTrue(!a.isLinkValidSimple(),
                "unlinking the mirror must drop the link validity");
        plan = MirrorWorldArt.plan(a.isLinkValidSimple(), 0.0f);
        helper.assertTrue(plan.paneSprite().equals(MirrorWorldArt.PANE_SPRITE) && plan.tunnelSprite() == null,
                "an unlinked mirror must plan back to the plain pane with no portal, got " + plan.paneSprite());

        // The essentia family rides the same link machinery (one renderer serves
        // both tile classes, as in the original, ClientProxy.java:496-498).
        helper.assertTrue(!ea.isLinkValidSimple() && !eb.isLinkValidSimple(),
                "the freshly placed essentia mirrors are unlinked");
        ea.linked = true;
        ea.linkX = ebAbs.getX();
        ea.linkY = ebAbs.getY();
        ea.linkZ = ebAbs.getZ();
        ea.linkDim = dim;
        eb.linked = true;
        eb.linkX = eaAbs.getX();
        eb.linkY = eaAbs.getY();
        eb.linkZ = eaAbs.getZ();
        eb.linkDim = dim;
        helper.assertTrue(ea.isLinkValidSimple() && eb.isLinkValidSimple(),
                "two linked essentia mirrors must validate through TileMirrorEssentia's own gate");
        final MirrorWorldArt.Plan essentiaPlan = MirrorWorldArt.plan(ea.isLinkValidSimple(), 0.0f);
        helper.assertTrue(essentiaPlan.paneSprite().equals(MirrorWorldArt.PANE_TRANSPARENT_SPRITE)
                        && essentiaPlan.tunnelSprite() != null && essentiaPlan.fieldSprite() != null,
                "the linked essentia mirror must plan the same pane swap + portal layers, got " + essentiaPlan);

        helper.succeed();
    }

    // ------------------------------------------------------------- scene 6: spa

    /**
     * The spa draws NO renderer — D-024 scene 6: the platform's fluid renderer
     * draws a <b>placed fluid block</b>, so the observable is the fluid above
     * the spa and the data source is the tank (fluid identity, amount, mix).
     * D-024 names this probe {@code spawaterfollowsthetank}: "measures the
     * placed fluid against the tank, not renderer pixels."
     *
     * <p>The mix-ON arm dispenses nothing because bath salts
     * ({@code thaumcraft:itembathsalts}) are not registered — content-mapping
     * {@code not_started}. The salt gate is {@code !isEmpty()}-guarded: this
     * probe's first leg measured that the unregistered lookup resolves to
     * {@code minecraft:air}, and {@code ItemStack.EMPTY.getItem()} is ALSO
     * {@code Items.AIR} — a bare {@code stack.is(lookup)} matched the empty slot
     * and opened the gate (the spa dispensed {@code blockfluidpure} from an
     * empty slot; {@code TileSpa.isBathSalts} fixed in this card). If the salt
     * item lands, this arm must be re-pointed at a real salts stack and
     * {@code blockfluidpure}.</p>
     *
     * <p><b>skyAccess.</b> This probe needs the cell ABOVE the spa open: the
     * harness's default ({@code skyAccess = false}) encases the structure with a
     * barrier CEILING one layer over the template ({@code
     * StructureUtils.encaseStructure}, measured: the pad template sits one layer
     * above the structure block, so the ceiling lands exactly on the fluid cell
     * and {@code TileSpa.isValidLocation}'s {@code canBeReplaced} gate then
     * refuses to dispense — the first leg read
     * {@code got Block{minecraft:barrier}}). {@code skyAccess = true} drops only
     * that ceiling — the walls stay — so the placed fluid has somewhere to go.</p>
     */
    @GameTest(template = "gametest_pad_32", skyAccess = true)
    public static void spaWaterFollowsTheTank(final GameTestHelper helper) {
        final BlockPos emptyPos = new BlockPos(1, 1, 1);
        final BlockPos waterPos = new BlockPos(5, 1, 1);
        final BlockPos lavaPos = new BlockPos(9, 1, 1);
        final BlockPos mixPos = new BlockPos(13, 1, 1);
        helper.setBlock(emptyPos, CatalogDevices.BLOCK_STONE_DEVICE.get().withVariant(11));
        helper.setBlock(waterPos, CatalogDevices.BLOCK_STONE_DEVICE.get().withVariant(11));
        helper.setBlock(lavaPos, CatalogDevices.BLOCK_STONE_DEVICE.get().withVariant(11));
        helper.setBlock(mixPos, CatalogDevices.BLOCK_STONE_DEVICE.get().withVariant(11));

        final TileSpa emptySpa = spaAt(helper, emptyPos, "the empty-tank spa");
        final TileSpa waterSpa = spaAt(helper, waterPos, "the water-tank spa");
        final TileSpa lavaSpa = spaAt(helper, lavaPos, "the lava-tank spa");
        final TileSpa mixSpa = spaAt(helper, mixPos, "the mix-ON spa");

        // ARM 1 — an empty tank dispenses nothing: the ingredient gate.
        emptySpa.toggleMix();
        emptySpa.serverTick();
        helper.assertTrue(isAirAbove(helper, emptyPos),
                "an empty tank must dispense nothing above the spa (TileSpa.hasIngredients), got "
                        + stateAbove(helper, emptyPos));

        // ARM 2 — mix OFF dispenses the tank's OWN fluid: water, as a source.
        waterSpa.toggleMix();
        final int filled = waterSpa.fill(Fluids.WATER, 1200, true);
        helper.assertTrue(filled == 1200, "the tank must accept the 1200 mB water fill, got " + filled);
        waterSpa.serverTick();
        final BlockState aboveWater = stateAbove(helper, waterPos);
        helper.assertTrue(aboveWater.getFluidState().getType() == Fluids.WATER
                        && aboveWater.getFluidState().isSource(),
                "the mix-off spa must dispense the tank's own fluid (water) as a source above (TileSpa.java:185),"
                        + " got " + aboveWater);
        helper.assertTrue(waterSpa.getTankAmount() == 200,
                "each placement consumes 1000 mB from the tank, got " + waterSpa.getTankAmount());

        // ARM 3 — MUTATION: the same code path with lava in the tank must
        // dispense LAVA. If this arm draws water, the placed fluid does not
        // follow the tank's data.
        lavaSpa.toggleMix();
        lavaSpa.fill(Fluids.LAVA, 1200, true);
        lavaSpa.serverTick();
        final BlockState aboveLava = stateAbove(helper, lavaPos);
        helper.assertTrue(aboveLava.getFluidState().getType() == Fluids.LAVA
                        && aboveLava.getFluidState().isSource(),
                "the spa's placed fluid must follow the tank's fluid identity: a lava tank must dispense lava above"
                        + " (TileSpa.dispenseTarget's mix-off branch), got " + aboveLava);

        // ARM 4 — mix ON without bath salts dispenses nothing: the mix flag is
        // part of the tank data, and the salt gate holds until itembathsalts
        // lands (see the probe javadoc). The gate is !isEmpty()-guarded (t_9b8c0c39
        // fix): an empty slot must never read as bath salts.
        mixSpa.fill(Fluids.WATER, 1200, true);
        helper.assertTrue(mixSpa.getMix(), "the spa's mix flag starts true (TileSpa's field default)");
        mixSpa.serverTick();
        helper.assertTrue(isAirAbove(helper, mixPos),
                "mix ON requires bath salts (thaumcraft:itembathsalts — not registered, content-mapping"
                        + " not_started), so nothing must be dispensed, got " + stateAbove(helper, mixPos));

        helper.succeed();
    }

    // ------------------------------------------------ atlas publication (t_d340ad1d)

    /**
     * The BD-58 slice-4 atlas copy (t_d340ad1d): the cloth sheet and the
     * mirror portal pair are block-atlas sprites in the port, so the overlay
     * build must ship them under {@code textures/block/} as real PNG bytes —
     * bytes the atlas can bake instead of the missing-texture stand-in. The
     * mirror pane ({@code textures/block/mirrorpane.png}, an overlay-only
     * texture the slice-4 BER already draws) detects the mode, exactly like
     * {@code BlockStateCoverageGameTest}'s overlay probes: with an overlay
     * installed every copied sprite must resolve to a non-empty PNG; in the
     * code-only jar (CI, D-004) none of the three may be present, so the
     * documented flat stand-ins and the BER's isMissing skip stay the shipped
     * behaviour. This pins the bytes that go in, not the pixels that come out
     * — the dedicated-server harness bakes no atlas.
     */
    @GameTest(template = "empty")
    public static void atlasSpritesShipRealBytesWhenTheOverlayIsInstalled(final GameTestHelper helper) {
        final boolean overlayInstalled = classResourcePresent("textures/block/mirrorpane.png");
        final List<String> copiedSprites = List.of(
                "textures/block/table.png",          // cloth sheet (blocktable_cloth.json)
                "textures/block/tunnel.png",         // portal layer 1 (MirrorWorldArt.TUNNEL_SPRITE)
                "textures/block/particlefield.png"); // portal layer 2 (MirrorWorldArt.FIELD_SPRITE)
        for (final String sprite : copiedSprites) {
            if (!overlayInstalled) {
                helper.assertTrue(!classResourcePresent(sprite),
                        "the code-only jar must ship no original bytes (D-004): " + sprite
                                + " leaked into a build with no overlay installed");
                continue;
            }
            try (InputStream in = WorldArtFollowsTileDataGameTest.class
                    .getResourceAsStream("/assets/" + ThaumcraftClassic.MOD_ID + "/" + sprite)) {
                helper.assertTrue(in != null,
                        "the overlay build must publish the copied sprite at " + sprite
                                + " — the block atlas only bakes textures/block/, and the cloth/portal"
                                + " surfaces draw missingno without it (copyOriginalAtlasSprites, t_d340ad1d)");
                final byte[] bytes = in.readAllBytes();
                helper.assertTrue(bytes.length > 8
                                && (bytes[0] & 0xFF) == 0x89 && bytes[1] == 'P' && bytes[2] == 'N' && bytes[3] == 'G',
                        sprite + " is not a PNG (" + bytes.length + " bytes) — the atlas would fall back"
                                + " to the missing-texture sprite, which is the defect this probe names");
            } catch (IOException e) {
                throw new IllegalStateException(sprite + " unreadable", e);
            }
        }
        ThaumcraftClassic.LOGGER.info("[BD-58s4] atlas copy publication: overlay={} sprites={}",
                overlayInstalled, copiedSprites.size());
        helper.succeed();
    }

    // ------------------------------------------------------------------ helpers

    private static boolean classResourcePresent(final String relativePath) {
        return WorldArtFollowsTileDataGameTest.class
                .getResource("/assets/" + ThaumcraftClassic.MOD_ID + "/" + relativePath) != null;
    }

    private static TileSpa spaAt(final GameTestHelper helper, final BlockPos pos, final String label) {
        final BlockEntity be = helper.getBlockEntity(pos);
        helper.assertTrue(be instanceof TileSpa && be.getType() == CatalogFurniture.TILE_SPA.get(),
                label + " (blockstonedevice variant 11) must place the spa tile, got " + be);
        return (TileSpa) be;
    }

    private static BlockState stateAbove(final GameTestHelper helper, final BlockPos pos) {
        return helper.getLevel().getBlockState(helper.absolutePos(pos.above()));
    }

    private static boolean isAirAbove(final GameTestHelper helper, final BlockPos pos) {
        final BlockState above = stateAbove(helper, pos);
        return above.isAir() && above.getFluidState().isEmpty();
    }

    /** The shipped state at a position — through the absolute position, never the relative one. */
    private static BlockState stateAt(final GameTestHelper helper, final BlockPos pos) {
        return helper.getLevel().getBlockState(helper.absolutePos(pos));
    }

    private static BlockState crystalState(final int variant) {
        return CatalogDecorativeBlocks.BLOCK_CRYSTAL.get().defaultBlockState()
                .setValue(BlockCrystal.VARIANT, variant);
    }

    private static JsonObject parseAsset(final GameTestHelper helper, final String relativePath) {
        try (InputStream in = WorldArtFollowsTileDataGameTest.class
                .getResourceAsStream("/assets/" + ThaumcraftClassic.MOD_ID + "/" + relativePath)) {
            helper.assertTrue(in != null,
                    relativePath + " must be on the classpath — it IS this scene's renderer (D-024)");
            return JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException e) {
            throw new IllegalStateException(relativePath + " unreadable", e);
        }
    }
}