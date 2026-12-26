package com.jonnyutah12.thaumcraftclassic.gametest;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import com.jonnyutah12.thaumcraftclassic.aspect.Aspect;
import com.jonnyutah12.thaumcraftclassic.blocks.BlockTube;
import com.jonnyutah12.thaumcraftclassic.entities.golems.EntityGolemBase;
import com.jonnyutah12.thaumcraftclassic.entities.golems.EnumGolemType;
import com.jonnyutah12.thaumcraftclassic.entities.golems.GolemHelper;
import com.jonnyutah12.thaumcraftclassic.entities.golems.Marker;
import com.jonnyutah12.thaumcraftclassic.entities.golems.ai.AIEssentiaEmpty;
import com.jonnyutah12.thaumcraftclassic.entities.golems.ai.AIEssentiaGoto;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogEssentiaStorage;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogEssentiaTransport;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogGolems;
import com.jonnyutah12.thaumcraftclassic.tiles.TileEssentiaReservoir;
import com.jonnyutah12.thaumcraftclassic.tiles.TileJarFillable;
import com.jonnyutah12.thaumcraftclassic.tiles.TileTube;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * TC-M4-07-g probes: the golem-side DISCOVERY of transport tiles — the
 * reservoir and generic-transport marker arms of the original
 * {@code GolemHelper.findJarWithRoom} ({@code GolemHelper.java:297-316}) and
 * the emptying arm they feed ({@code AIEssentiaEmpty.java:66-117}).
 *
 * <p>The goals are driven <b>directly</b> ({@code canUse()} → {@code start()})
 * with the golem parked next to its target, exactly as
 * {@code GolemFluidAiGameTest} documents: no probe depends on the goal
 * selector or on pathfinding, and no level tick runs the tube's own
 * {@code calculateSuction} over the suction the probe advertised. The tube's
 * suction is set through the shipped {@code setSuction} seam — the same call
 * {@code TubeTransportLogic.suctionFromNeighbour} applies when a consumer
 * raises the line.</p>
 *
 * <h2>Geometry (the pitfall rules of the sibling class apply)</h2>
 * The golem's feet sit in the cell adjacent to the transport tile, never in
 * its own cell; the transport tile sits inside the squared-4.0 gate of
 * {@code AIEssentiaEmpty.java:34} (centre-to-centre squared 1.25 for the
 * z+1 cell). The far-range probe uses the wood golem's own
 * {@code getRange() = 16} ({@code EntityGolemBase.java:571-580}, no upgrades)
 * and cells inside the template box, so the vouched chunk still covers them.
 */
@GameTestHolder(ThaumcraftClassic.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GolemTransportAiGameTest {

    /** Same posture as {@code GolemFluidAiGameTest.HOME_FACING}. */
    private static final int HOME_FACING = Direction.NORTH.get3DDataValue();

    /** A concrete, non-wildcard marker colour. */
    private static final byte MARKER_COLOUR = 3;

    /** The face every probe marks on the transport tile. */
    private static final Direction MARKED_FACE = Direction.UP;

    /** The aspect every probe carries. */
    private static final String POTENTIA_TAG = "potentia";

    private GolemTransportAiGameTest() {
    }

    // ------------------------------------------------------------------ helpers ---

    private static BlockPos at(final GameTestHelper helper, final int x, final int y, final int z) {
        return helper.absolutePos(new BlockPos(x, y, z));
    }

    private static int dim(final ServerLevel level) {
        return level.dimension().location().hashCode();
    }

    private static EntityGolemBase spawn(final ServerLevel level, final BlockPos home, final int core) {
        final EntityGolemBase golem = CatalogGolems.GOLEM.get().create(level);
        golem.setMaterial(EnumGolemType.WOOD);
        golem.setCore(core);
        golem.setOwnerName("probe-owner");
        golem.moveTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5, 0.0F, 0.0F);
        golem.setup(HOME_FACING);
        // Same fixture rule as GolemFluidAiGameTest: the probe owns the goal
        // set, the engine never arms it.
        golem.goalSelector.removeAllGoals(goal -> true);
        golem.targetSelector.removeAllGoals(goal -> true);
        golem.restrictTo(home, EntityGolemBase.HOME_RANGE);
        golem.tickCount = 0;
        level.addFreshEntity(golem);
        return golem;
    }

    private static void mark(final EntityGolemBase golem, final BlockPos pos, final Direction side) {
        golem.addMarker(new Marker(pos.getX(), pos.getY(), pos.getZ(),
                dim((ServerLevel) golem.level()), (byte) side.get3DDataValue(), MARKER_COLOUR));
    }

    private static TileTube tubeAt(final ServerLevel level, final BlockPos pos,
                                   final GameTestHelper helper) {
        final BlockEntity tile = level.getBlockEntity(pos);
        helper.assertTrue(tile instanceof TileTube, "blocktube must place a TileTube, got " + tile);
        return (TileTube) tile;
    }

    private static TileEssentiaReservoir reservoirAt(final ServerLevel level, final BlockPos pos,
                                                    final GameTestHelper helper) {
        final BlockEntity tile = level.getBlockEntity(pos);
        helper.assertTrue(tile instanceof TileEssentiaReservoir,
                "blockessentiareservoir must place a TileEssentiaReservoir, got " + tile);
        return (TileEssentiaReservoir) tile;
    }

    // ------------------------------------------------------------------ probes ---

    /**
     * A marker on a plain tube face joins the candidate set and the golem
     * empties through the transport seam (original {@code GolemHelper.java:304-316}
     * discovery + {@code AIEssentiaEmpty.java:88-117} emptying).
     *
     * <ol>
     *   <li>an unmarked tube is not a target; the same tube marked on an open
     *       face with suction is: {@code findJarWithRoom} resolves it and
     *       {@code AIEssentiaGoto} arms on it (the walk half);</li>
     *   <li>{@code AIEssentiaEmpty.start()} pushes through the marked face:
     *       the tube holds exactly <b>1</b> unit of {@code potentia} (a tube
     *       takes one unit per {@code addEssentia}, {@code TileTube.java:419-427}),
     *       the golem keeps {@code 4 - 1 = 3} and its aspect;</li>
     *   <li>the goal accepts again but the full tube refuses: nothing moves
     *       ({@code added == 0} keeps the payload, {@code AIEssentiaEmpty.java:98-102}).</li>
     * </ol>
     */
    @GameTest(template = "empty_24")
    public static void transportMarkerOnATubeFaceWalksAndEmptiesThroughTheSeam(final GameTestHelper helper) {
        final ServerLevel level = helper.getLevel();
        final BlockPos home = at(helper, 2, 1, 3);
        final BlockPos tubePos = at(helper, 2, 1, 4);
        helper.setBlock(2, 1, 4, CatalogEssentiaTransport.state(BlockTube.VARIANT_TUBE));
        final TileTube tube = tubeAt(level, tubePos, helper);
        tube.setSuction(null, 12); // untyped suction, as a consumer raises the line

        final Aspect potentia = Aspect.getAspect(POTENTIA_TAG);
        helper.assertTrue(potentia != null, "the shipped aspect graph defines potentia");
        final EntityGolemBase golem = spawn(level, home, 6);
        golem.setEssentia(potentia, 4);

        helper.assertTrue(GolemHelper.findJarWithRoom(golem) == null,
                "an unmarked tube is not a target — the marker walk is the discovery");
        mark(golem, tubePos, MARKED_FACE);
        helper.assertTrue(tubePos.equals(GolemHelper.findJarWithRoom(golem)),
                "the marked tube face with suction qualifies (GolemHelper.java:304-316)");

        final AIEssentiaGoto gotoGoal = new AIEssentiaGoto(golem);
        helper.assertTrue(gotoGoal.canUse(),
                "AIEssentiaGoto arms on the transport target — the golem walks to it (:32-38)");

        final AIEssentiaEmpty goal = new AIEssentiaEmpty(golem);
        helper.assertTrue(goal.canUse(), "the tube is inside the squared-4.0 gate");
        goal.start();
        helper.assertTrue(tube.essentiaAmount == 1 && potentia.equals(tube.essentiaType),
                "the tube took exactly one unit of the payload, got " + tube.essentiaAmount
                        + " of " + tube.essentiaType);
        helper.assertTrue(golem.getEssentiaAmount() == 3 && potentia.equals(golem.getEssentia()),
                "the golem keeps the 4 - 1 the tube refused, got " + golem.getEssentiaAmount());

        // The full tube still qualifies (suction unchanged) but addEssentia
        // refuses — the seam's one-unit rule, not a targeting change.
        helper.assertTrue(goal.canUse(), "the marked tube still qualifies while it advertises suction");
        goal.start();
        helper.assertTrue(tube.essentiaAmount == 1, "a full tube takes nothing more, got " + tube.essentiaAmount);
        helper.assertTrue(golem.getEssentiaAmount() == 3, "and the golem keeps its 3, got " + golem.getEssentiaAmount());
        helper.succeed();
    }

    /**
     * A marker on a reservoir qualifies through the reservoir's OWN facing
     * face (original {@code GolemHelper.java:297-303}) and the emptying goes
     * through that face ({@code AIEssentiaEmpty.java:66-87}).
     *
     * <ol>
     *   <li>the reservoir is aimed NORTH at the golem and marked on its TOP —
     *       the arm reads {@code res.facing}, not the marker's side, so the
     *       mismatch is deliberate and the marker still qualifies;</li>
     *   <li>the empty reservoir advertises the untyped 24 (ReservoirLogic:
     *       {@code visSize < max ? 24 : 0}) and takes the whole 4 through its
     *       facing face; the golem's payload clears to nothing.</li>
     * </ol>
     */
    @GameTest(template = "empty_24")
    public static void transportMarkerOnAReservoirEmptiesThroughItsFacingFace(final GameTestHelper helper) {
        final ServerLevel level = helper.getLevel();
        final BlockPos home = at(helper, 2, 1, 3);
        final BlockPos resPos = at(helper, 2, 1, 4);
        helper.setBlock(2, 1, 4, CatalogEssentiaTransport.BLOCK_RESERVOIR.get().defaultBlockState());
        final TileEssentiaReservoir reservoir = reservoirAt(level, resPos, helper);
        reservoir.facing = Direction.NORTH; // the wand-aimed face, pointing at the golem

        final Aspect potentia = Aspect.getAspect(POTENTIA_TAG);
        helper.assertTrue(potentia != null, "the shipped aspect graph defines potentia");
        final EntityGolemBase golem = spawn(level, home, 6);
        mark(golem, resPos, MARKED_FACE); // UP — deliberately NOT the facing face
        golem.setEssentia(potentia, 4);

        helper.assertTrue(reservoir.getSuctionAmount(reservoir.facing) == 24
                        && reservoir.getSuctionType(reservoir.facing) == null,
                "an empty reservoir advertises the untyped 24 on its facing face");
        helper.assertTrue(resPos.equals(GolemHelper.findJarWithRoom(golem)),
                "the reservoir marker qualifies via res.facing, not the marker side (GolemHelper.java:299-301)");

        final AIEssentiaEmpty goal = new AIEssentiaEmpty(golem);
        helper.assertTrue(goal.canUse(), "the reservoir is inside the squared-4.0 gate");
        goal.start();
        helper.assertTrue(reservoir.containerContains(potentia) == 4,
                "the reservoir took the whole charge through its facing face, got "
                        + reservoir.containerContains(potentia));
        helper.assertTrue(golem.getEssentiaAmount() == 0 && golem.getEssentia() == null,
                "the golem's payload cleared (AIEssentiaEmpty.java:72-75)");
        helper.succeed();
    }

    /**
     * A typed suction that wants a different aspect refuses the marker
     * (original {@code GolemHelper.java:310-313}), and the same tube with a
     * matching typed suction accepts — the two sides of the type gate on one
     * fixture.
     */
    @GameTest(template = "empty_24")
    public static void transportMarkerSuctionTypeMismatchIsRefused(final GameTestHelper helper) {
        final ServerLevel level = helper.getLevel();
        final BlockPos home = at(helper, 2, 1, 3);
        final BlockPos tubePos = at(helper, 2, 1, 4);
        helper.setBlock(2, 1, 4, CatalogEssentiaTransport.state(BlockTube.VARIANT_TUBE));
        final TileTube tube = tubeAt(level, tubePos, helper);

        final Aspect potentia = Aspect.getAspect(POTENTIA_TAG);
        final Aspect ignis = Aspect.getAspect("ignis");
        helper.assertTrue(potentia != null && ignis != null, "the shipped aspect graph defines both aspects");
        final EntityGolemBase golem = spawn(level, home, 6);
        mark(golem, tubePos, MARKED_FACE);
        golem.setEssentia(potentia, 4);

        tube.setSuction(ignis, 12); // the line wants fire, the golem carries potentia
        helper.assertTrue(GolemHelper.findJarWithRoom(golem) == null,
                "a typed suction that wants another aspect refuses the marker (:310-313)");
        final AIEssentiaEmpty goal = new AIEssentiaEmpty(golem);
        helper.assertTrue(!goal.canUse(), "and the emptying goal has no target");
        helper.assertTrue(tube.essentiaAmount == 0, "nothing moved into the tube, got " + tube.essentiaAmount);
        helper.assertTrue(golem.getEssentiaAmount() == 4, "and the golem still carries its 4");

        tube.setSuction(potentia, 12); // the positive control: the type now matches
        helper.assertTrue(tubePos.equals(GolemHelper.findJarWithRoom(golem)),
                "a typed suction that wants exactly the payload accepts (:310-313)");
        helper.assertTrue(goal.canUse(), "and the goal accepts it");
        goal.start();
        helper.assertTrue(tube.essentiaAmount == 1 && potentia.equals(tube.essentiaType),
                "the matching typed line takes the unit, got " + tube.essentiaAmount);
        helper.succeed();
    }

    /**
     * A marker on a face the tube cannot input from refuses (original
     * {@code GolemHelper.java:308} — {@code canInputFrom(getOrientation(marker.side))}).
     * The closed face is the wand-toggle state: {@code TileTube.openSides}
     * drives {@code canInputFrom} ({@code TileTube.java:359-361}), and the
     * positive control reopens it.
     */
    @GameTest(template = "empty_24")
    public static void transportMarkerOnAClosedTubeFaceIsRefused(final GameTestHelper helper) {
        final ServerLevel level = helper.getLevel();
        final BlockPos home = at(helper, 2, 1, 3);
        final BlockPos tubePos = at(helper, 2, 1, 4);
        helper.setBlock(2, 1, 4, CatalogEssentiaTransport.state(BlockTube.VARIANT_TUBE));
        final TileTube tube = tubeAt(level, tubePos, helper);
        tube.setSuction(null, 12);
        tube.openSides[MARKED_FACE.ordinal()] = false; // the wand closed this face

        final Aspect potentia = Aspect.getAspect(POTENTIA_TAG);
        final EntityGolemBase golem = spawn(level, home, 6);
        mark(golem, tubePos, MARKED_FACE);
        golem.setEssentia(potentia, 4);

        helper.assertTrue(!tube.canInputFrom(MARKED_FACE),
                "the fixture really closed the marked face (canInputFrom false)");
        helper.assertTrue(GolemHelper.findJarWithRoom(golem) == null,
                "a marker on a face that cannot input refuses (:308)");
        helper.assertTrue(!new AIEssentiaEmpty(golem).canUse(), "and the goal has no target");
        helper.assertTrue(tube.essentiaAmount == 0, "nothing moved into the tube");

        tube.openSides[MARKED_FACE.ordinal()] = true; // the positive control
        helper.assertTrue(tubePos.equals(GolemHelper.findJarWithRoom(golem)),
                "the reopened face accepts");
        helper.succeed();
    }

    /**
     * The squared {@code getRange()} bound applies to transport markers
     * (original {@code GolemHelper.java:314}). A wood golem with no upgrades
     * has {@code getRange() = 16}, squared 256: the tube at distance 19 is
     * out, the tube at distance 15 is in, and the out-of-range marker stays
     * marked while the in-range one is found.
     */
    @GameTest(template = "empty_24")
    public static void transportMarkerBeyondTheGolemRangeIsRefused(final GameTestHelper helper) {
        final ServerLevel level = helper.getLevel();
        final BlockPos home = at(helper, 2, 1, 3);
        final BlockPos farPos = at(helper, 21, 1, 3);  // dx 19 → squared 361 > 256
        final BlockPos nearPos = at(helper, 17, 1, 3); // dx 15 → squared 225 ≤ 256
        helper.setBlock(21, 1, 3, CatalogEssentiaTransport.state(BlockTube.VARIANT_TUBE));
        helper.setBlock(17, 1, 3, CatalogEssentiaTransport.state(BlockTube.VARIANT_TUBE));
        final TileTube far = tubeAt(level, farPos, helper);
        final TileTube near = tubeAt(level, nearPos, helper);
        far.setSuction(null, 12);
        near.setSuction(null, 12);

        final Aspect potentia = Aspect.getAspect(POTENTIA_TAG);
        final EntityGolemBase golem = spawn(level, home, 6);
        helper.assertTrue(golem.getRange() == 16.0F,
                "a wood golem with no upgrades has getRange() 16 (EntityGolemBase.java:571-580)");
        mark(golem, farPos, MARKED_FACE);
        golem.setEssentia(potentia, 4);

        helper.assertTrue(GolemHelper.findJarWithRoom(golem) == null,
                "the tube at squared 361 is past the squared 256 bound (:314)");
        mark(golem, nearPos, MARKED_FACE);
        helper.assertTrue(nearPos.equals(GolemHelper.findJarWithRoom(golem)),
                "the tube at squared 225 is inside it — and the far marker stays marked and ignored, got "
                        + GolemHelper.findJarWithRoom(golem));
        helper.succeed();
    }

    /**
     * The merged candidate set keeps the original's exact gate shape and the
     * landed jar passes stay unregressed (original {@code GolemHelper.java:320-440}).
     *
     * <ol>
     *   <li><b>the passes-2-6 suppression</b>: an UNFILTERED jar with room
     *       fails pass 1 ({@code :337-348} wants a filter), and passes 2-6
     *       each run only while the merged set is still empty ({@code :350-422})
     *       — with a qualifying transport marker present the tube wins even
     *       though the jar is closer. Pinned so the merge order is the
     *       original's, not a "jar always wins" invention;</li>
     *   <li><b>the pass-1 jar wins the distance race</b>: a jar filtered to
     *       the carried aspect joins the set in pass 1 beside the transport
     *       marker and wins on squared 1 vs squared 2; the emptying lands in
     *       the jar (30 → 34) and the golem clears — the landed jar passes,
     *       unregressed;</li>
     *   <li><b>no early return</b>: the jar topped to full fails pass 1 too;
     *       the tube alone keeps the candidate set alive ({@code :320-335})
     *       and takes the next charge's unit.</li>
     * </ol>
     */
    @GameTest(template = "empty_24")
    public static void theMergedCandidateSetKeepsTheOriginalPreferenceOrder(final GameTestHelper helper) {
        final ServerLevel level = helper.getLevel();
        final BlockPos home = at(helper, 2, 1, 3);
        final BlockPos jarPos = at(helper, 2, 1, 4); // squared 1
        final BlockPos tubePos = at(helper, 3, 1, 4); // squared 2
        helper.setBlock(2, 1, 4, CatalogEssentiaStorage.jarState(false));
        helper.setBlock(3, 1, 4, CatalogEssentiaTransport.state(BlockTube.VARIANT_TUBE));
        final TileJarFillable jar = (TileJarFillable) level.getBlockEntity(jarPos);
        final TileTube tube = tubeAt(level, tubePos, helper);
        tube.setSuction(null, 12);

        final Aspect potentia = Aspect.getAspect(POTENTIA_TAG);
        final EntityGolemBase golem = spawn(level, home, 6);
        mark(golem, jarPos, Direction.UP);
        mark(golem, tubePos, MARKED_FACE);
        helper.assertTrue(jar.addToContainer(potentia, 30) == 0, "the jar takes its 30-unit priming fill");
        golem.setEssentia(potentia, 4);

        // Arm 1: unfiltered jar (filter null) fails pass 1; the passes 2-6
        // gate on the merged set being EMPTY, and the tube already sits in it.
        helper.assertTrue(jar.aspectFilter == null, "the fixture jar is unfiltered");
        helper.assertTrue(tubePos.equals(GolemHelper.findJarWithRoom(golem)),
                "a qualifying transport marker suppresses passes 2-6 (the original gates them on jars.size() == 0)");

        // Arm 2: filter the jar to the carried aspect — pass 1 now joins the
        // merged set, and the closer jar wins the distance race.
        jar.aspectFilter = potentia;
        helper.assertTrue(jarPos.equals(GolemHelper.findJarWithRoom(golem)),
                "the pass-1 filtered jar wins the merged distance race, got "
                        + GolemHelper.findJarWithRoom(golem));
        final AIEssentiaEmpty goal = new AIEssentiaEmpty(golem);
        helper.assertTrue(goal.canUse(), "the jar is inside the squared-4.0 gate");
        goal.start();
        helper.assertTrue(jar.amount == 34, "the jar took the whole charge, got " + jar.amount);
        helper.assertTrue(golem.getEssentiaAmount() == 0, "and the golem cleared");

        // Arm 3: top the jar to full — pass 1 now fails too, and the tube
        // alone keeps the set alive (no early return).
        helper.assertTrue(jar.addToContainer(potentia, jar.maxAmount() - 34) == 0, "the jar tops to 64");
        golem.setEssentia(potentia, 4);
        helper.assertTrue(tubePos.equals(GolemHelper.findJarWithRoom(golem)),
                "jars-empty-but-others-present does not early-return null — the tube takes over, got "
                        + GolemHelper.findJarWithRoom(golem));
        helper.assertTrue(goal.canUse(), "the tube is inside the squared-4.0 gate");
        goal.start();
        helper.assertTrue(tube.essentiaAmount == 1 && potentia.equals(tube.essentiaType),
                "the tube took the unit the full jar could not, got " + tube.essentiaAmount);
        helper.assertTrue(golem.getEssentiaAmount() == 3, "and the golem keeps 3, got " + golem.getEssentiaAmount());
        helper.succeed();
    }
}
