package com.jonnyutah12.thaumcraftclassic.gametest;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import com.jonnyutah12.thaumcraftclassic.aspect.Aspect;
import com.jonnyutah12.thaumcraftclassic.aspect.AspectList;
import com.jonnyutah12.thaumcraftclassic.blocks.BlockTube;
import com.jonnyutah12.thaumcraftclassic.network.payload.AspectPoolPayload;
import com.jonnyutah12.thaumcraftclassic.network.payload.ResearchCompletePayload;
import com.jonnyutah12.thaumcraftclassic.network.payload.SyncWarpPayload;
import com.jonnyutah12.thaumcraftclassic.network.payload.WarpMessagePayload;
import com.jonnyutah12.thaumcraftclassic.player.ModAttachments;
import com.jonnyutah12.thaumcraftclassic.recipes.InfusionCraftingRecipe;
import com.jonnyutah12.thaumcraftclassic.registration.ModDataComponents;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogEssentiaStorage;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogEssentiaTransport;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogResources;
import com.jonnyutah12.thaumcraftclassic.research.ResearchManager;
import com.jonnyutah12.thaumcraftclassic.tiles.ReservoirLogic;
import com.jonnyutah12.thaumcraftclassic.tiles.TileEssentiaReservoir;
import com.jonnyutah12.thaumcraftclassic.tiles.TileTube;
import com.jonnyutah12.thaumcraftclassic.tiles.TileTubeBuffer;
import com.jonnyutah12.thaumcraftclassic.tiles.TubeTransportLogic;
import com.mojang.authlib.GameProfile;
import io.netty.channel.Channel;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.connection.ConnectionType;
import net.neoforged.neoforge.network.payload.SyncAttachmentsPayload;
import net.neoforged.neoforge.network.registration.ChannelAttributes;

import java.util.List;
import java.util.UUID;

/**
 * TC-M4-07-r evidence: the essentia reservoir in a real world. The arithmetic
 * is pinned as numbers in {@code ReservoirLogicTest}; what these probes prove
 * is that the tile placed in a world holds the cap, conserved, equalises
 * through a real tube line in both directions, answers the transport contract
 * with the original's figures, aims its face with the wand, walks its client
 * display, round-trips its NBT (including the wipe-on-read), and that
 * recipe.108 resolves live and gates on ESSENTIARESERVOIR.
 *
 * <p>Reference: {@code reference/decompiled/thaumcraft/thaumcraft/common/tiles/
 * TileEssentiaReservoir.java} (282 L) and {@code common/blocks/
 * BlockEssentiaReservoir.java} (114 L); every figure cites the original line.</p>
 */
@GameTestHolder(ThaumcraftClassic.MOD_ID)
@PrefixGameTestTemplate(false)
public final class EssentiaReservoirGameTest {

    private EssentiaReservoirGameTest() {
    }

    private static Aspect ignis() {
        return Aspect.getAspect("ignis");
    }

    private static Aspect aer() {
        return Aspect.getAspect("aer");
    }

    private static BlockState reservoirState() {
        return CatalogEssentiaTransport.BLOCK_RESERVOIR.get().defaultBlockState();
    }

    private static TileEssentiaReservoir reservoirAt(final GameTestHelper helper, final int x, final int y,
                                                    final int z) {
        return (TileEssentiaReservoir) helper.getLevel()
                .getBlockEntity(helper.absolutePos(new BlockPos(x, y, z)));
    }

    // --- capacity + conservation + the comparator read -----------------------

    /**
     * The cap is 256 and the overflow is conserved: a 300-unit push through
     * the facing face leaves 256 stored and hands 44 back (69-76); a push
     * through any other face is refused whole (136-138, 184-187); the full
     * reservoir reads comparator 15 and an empty one 0 (BlockEssentiaReservoir
     * .java:75-83); the all-or-nothing take hands out exactly what it has
     * (88-97, 179-182).
     */
    @GameTest(template = "empty")
    public static void reservoirCapacityIsTwoFiftySixAndOverflowIsConserved(final GameTestHelper helper) {
        helper.setBlock(0, 1, 0, reservoirState());
        final TileEssentiaReservoir reservoir = reservoirAt(helper, 0, 1, 0);
        helper.assertTrue(reservoir != null, "the reservoir must have placed its tile");
        final Level level = helper.getLevel();
        final BlockPos pos = helper.absolutePos(new BlockPos(0, 1, 0));
        final BlockState state = level.getBlockState(pos);

        helper.assertTrue(state.getAnalogOutputSignal(level, pos) == 0, "empty reads 0 (79)");
        helper.assertTrue(reservoir.addEssentia(ignis(), 300, Direction.DOWN) == 256,
                "256 accepted, the 44-unit overflow stays with the caller (69-76, 186)");
        helper.assertTrue(reservoir.essentia.visSize() == 256, "the cap is 256 (20)");
        helper.assertTrue(reservoir.essentia.getAmount(ignis()) == 256, "all of it ignis");
        helper.assertTrue(state.getAnalogOutputSignal(level, pos) == 15, "full reads 15 (79)");
        helper.assertTrue(reservoir.addEssentia(aer(), 1, Direction.NORTH) == 0,
                "the off face is refused whole (136, 186)");
        helper.assertTrue(reservoir.essentia.visSize() == 256, "the refused push changed nothing");
        helper.assertTrue(reservoir.takeEssentia(aer(), 1, Direction.DOWN) == 0,
                "the all-or-nothing take refuses a short aspect (89, 181)");
        helper.assertTrue(reservoir.takeEssentia(ignis(), 256, Direction.DOWN) == 256,
                "the exact take hands the whole store out (94, 181)");
        helper.assertTrue(reservoir.essentia.visSize() == 0, "emptied");
        helper.assertTrue(state.getAnalogOutputSignal(level, pos) == 0, "empty again reads 0 (79)");
        // 300 pushed = 256 stored + 44 handed back; the take returned the 256.
        helper.succeed();
    }

    // --- the transport contract on a placed tile -----------------------------

    /**
     * The face pair, the suction figures and the face-less content read,
     * measured on a placed tile: only {@code facing} (DOWN by default)
     * connects, inputs and outputs (131-143); the suction is untyped (160-162)
     * at 24 while there is room and 0 at the cap (164-167), minimum 24
     * (155-157); {@code getEssentiaType} answers only the face-less query
     * (170-172); {@code renderExtendedTube} is false (150-152).
     */
    @GameTest(template = "empty")
    public static void reservoirSuctionRulesHoldOnAPlacedTile(final GameTestHelper helper) {
        helper.setBlock(0, 1, 0, reservoirState());
        final TileEssentiaReservoir reservoir = reservoirAt(helper, 0, 1, 0);
        helper.assertTrue(reservoir != null, "the reservoir must have placed its tile");

        helper.assertTrue(reservoir.facing == Direction.DOWN, "facing defaults to DOWN (21)");
        helper.assertTrue(reservoir.isConnectable(Direction.DOWN) && !reservoir.isConnectable(Direction.UP)
                        && !reservoir.isConnectable(Direction.NORTH),
                "the facing face only (131-133)");
        helper.assertTrue(reservoir.canInputFrom(Direction.DOWN) && !reservoir.canInputFrom(Direction.UP),
                "input on the facing face only (136-138)");
        helper.assertTrue(reservoir.canOutputTo(Direction.DOWN) && !reservoir.canOutputTo(Direction.NORTH),
                "output on the facing face too — the reservoir gives back (141-143)");
        helper.assertTrue(reservoir.getSuctionType(Direction.DOWN) == null, "never typed (160-162)");
        helper.assertTrue(reservoir.getSuctionAmount(Direction.DOWN) == 24, "room: 24 (166)");
        helper.assertTrue(reservoir.getMinimumSuction() == 24, "minimum suction 24 (155-157)");
        helper.assertTrue(reservoir.getEssentiaType(Direction.DOWN) == null,
                "a real face answers null (171)");
        helper.assertTrue(reservoir.getEssentiaType(TubeTransportLogic.ANY) == null,
                "the face-less query on an empty store is null (171)");
        helper.assertTrue(!reservoir.renderExtendedTube(), "no extended tube render (150-152)");

        reservoir.addToContainer(ignis(), 256);
        helper.assertTrue(reservoir.getSuctionAmount(Direction.DOWN) == 0, "full: 0 (166)");
        helper.assertTrue(reservoir.getEssentiaType(TubeTransportLogic.ANY) == ignis(),
                "the face-less query names the first stored aspect (171)");
        helper.assertTrue(reservoir.getEssentiaAmount(Direction.DOWN) == 256, "visSize read (176)");
        reservoir.setSuction(aer(), 64);
        helper.assertTrue(reservoir.getSuctionType(Direction.DOWN) == null,
                "setSuction is a no-op (145-147)");
        helper.succeed();
    }

    // --- equalise through a placed reservoir ---------------------------------

    /**
     * In: a buffer of 10 ignis below the reservoir (facing DOWN) — the
     * reservoir's suction 24 out-sucks the buffer's 16, so every fifth tick
     * one unit walks up (192, 235-254) until the line is empty; the essentia
     * is conserved (10 units, all in the reservoir at the end).
     */
    @GameTest(template = "empty_24", timeoutTicks = 300)
    public static void reservoirDrawsFromTheLineBelow(final GameTestHelper helper) {
        final Level level = helper.getLevel();
        helper.setBlock(0, 1, 0, reservoirState());
        helper.setBlock(0, 0, 0, CatalogEssentiaTransport.state(BlockTube.VARIANT_BUFFER));
        final TileEssentiaReservoir reservoir = reservoirAt(helper, 0, 1, 0);
        final TileTubeBuffer source = (TileTubeBuffer) level
                .getBlockEntity(helper.absolutePos(new BlockPos(0, 0, 0)));
        helper.assertTrue(reservoir != null && source != null,
                "the reservoir and the buffer must both have placed their tiles");
        source.aspects.add(ignis(), 10);

        helper.runAtTickTime(80L, () -> {
            helper.assertTrue(source.aspects.visSize() == 0,
                    "the line must be drained, got " + source.aspects.visSize());
            helper.assertTrue(reservoir.essentia.visSize() == 10
                            && reservoir.essentia.getAmount(ignis()) == 10,
                    "all ten units must have walked into the reservoir, got " + reservoir.essentia);
            helper.assertTrue(reservoir.getSuctionAmount(Direction.DOWN) == 24,
                    "still room: still 24 (166)");
            helper.succeed();
        });
    }

    /**
     * Out: the reservoir seeds a real line and a consumer drains it through
     * it — reservoir (facing DOWN) over a plain tube over a second tube over
     * a warded jar. The jar's own suction 32 raises the line above the
     * reservoir's 24 (the tube mirrors a neighbour's request at {@code suck
     * - 1}, so the reservoir alone can never out-suck itself), and the tube
     * above the reservoir reads the store through the face-less
     * {@code getEssentiaType} fallback the original's equalise pass posted
     * UNKNOWN into (170-172; TileTube.java:225-227). Conserved end to end.
     */
    @GameTest(template = "empty_24", timeoutTicks = 400)
    public static void reservoirFeedsBackIntoTheLine(final GameTestHelper helper) {
        final Level level = helper.getLevel();
        helper.setBlock(1, 3, 1, reservoirState());
        helper.setBlock(1, 2, 1, CatalogEssentiaTransport.state(BlockTube.VARIANT_TUBE));
        helper.setBlock(2, 2, 1, CatalogEssentiaTransport.state(BlockTube.VARIANT_TUBE));
        helper.setBlock(2, 1, 1, CatalogEssentiaStorage.jarState(false));
        final TileEssentiaReservoir reservoir = reservoirAt(helper, 1, 3, 1);
        final TileTube first = (TileTube) level.getBlockEntity(helper.absolutePos(new BlockPos(1, 2, 1)));
        final TileTube second = (TileTube) level.getBlockEntity(helper.absolutePos(new BlockPos(2, 2, 1)));
        final com.jonnyutah12.thaumcraftclassic.tiles.TileJarFillable jar =
                (com.jonnyutah12.thaumcraftclassic.tiles.TileJarFillable)
                        level.getBlockEntity(helper.absolutePos(new BlockPos(2, 1, 1)));
        helper.assertTrue(reservoir != null && first != null && second != null && jar != null,
                "the reservoir, both tubes and the jar must all have placed their tiles");
        helper.assertTrue(reservoir.addEssentia(ignis(), 5, Direction.DOWN) == 5,
                "the seed push lands whole (186)");

        helper.runAtTickTime(190L, () -> {
            helper.assertTrue(jar.amount > 0 && TubeTransportLogic.same(jar.aspect, ignis()),
                    "the jar at the end of the line must have received the reservoir's ignis, got "
                            + jar.amount + " " + jar.aspect);
            helper.assertTrue(reservoir.essentia.visSize() < 5,
                    "the reservoir must actually have been drawn from, got "
                            + reservoir.essentia.visSize());
            final int total = reservoir.essentia.visSize() + first.essentiaAmount
                    + second.essentiaAmount + jar.amount;
            helper.assertTrue(total == 5,
                    "no essentia may be created or destroyed in transit: total = " + total
                            + " (reservoir " + reservoir.essentia.visSize() + ", tubes "
                            + first.essentiaAmount + "+" + second.essentiaAmount + ", jar "
                            + jar.amount + ")");
            helper.succeed();
        });
    }

    // --- the wand aims the face ----------------------------------------------

    /**
     * The wand right-click aims {@code facing}: the clicked face while
     * sneaking, the face opposite otherwise (256-262); the port consumes the
     * click through the block's wand dispatch (TC-M4-07-f posture).
     */
    @GameTest(template = "empty")
    public static void reservoirWandAimsItsFacingFace(final GameTestHelper helper) {
        helper.setBlock(0, 1, 0, reservoirState());
        final TileEssentiaReservoir reservoir = reservoirAt(helper, 0, 1, 0);
        helper.assertTrue(reservoir != null, "the reservoir must have placed its tile");
        final ServerPlayer player = freshPlayer(helper);
        final BlockPos pos = helper.absolutePos(new BlockPos(0, 1, 0));

        player.setPose(net.minecraft.world.entity.Pose.STANDING);
        reservoir.onWandRightClick(helper.getLevel(), ItemStack.EMPTY, player, pos,
                Direction.UP, 0);
        helper.assertTrue(reservoir.facing == Direction.DOWN,
                "not sneaking: the face opposite the clicked one (261)");

        player.setPose(net.minecraft.world.entity.Pose.CROUCHING);
        reservoir.onWandRightClick(helper.getLevel(), ItemStack.EMPTY, player, pos,
                Direction.NORTH, 0);
        helper.assertTrue(reservoir.facing == Direction.NORTH,
                "sneaking: the clicked face itself (259)");
        helper.succeed();
    }

    // --- the client display ----------------------------------------------------

    /**
     * The client half, driven headlessly: while the store is empty the display
     * never turns (197-198); every twentieth tick the {@code displayAspect}
     * walks the stored aspects and the current colour starts its ramp toward
     * the aspect's own (212-230). The arithmetic is {@link ReservoirLogic};
     * the ticker that drives this in-game lands with the renderer card
     * (TC-M7-01), the crystallizer's client half is deferred the same way.
     */
    @GameTest(template = "empty")
    public static void reservoirClientDisplayWalksAndRamps(final GameTestHelper helper) {
        helper.setBlock(0, 1, 0, reservoirState());
        final TileEssentiaReservoir reservoir = reservoirAt(helper, 0, 1, 0);
        helper.assertTrue(reservoir != null, "the reservoir must have placed its tile");

        for (int t = 0; t < 40; t++) {
            reservoir.clientTick();
        }
        helper.assertTrue(reservoir.displayAspect == null,
                "an empty store never turns the display (197-198)");

        reservoir.addEssentia(ignis(), 5, Direction.DOWN);
        for (int t = 0; t < 20; t++) {
            reservoir.clientTick();
        }
        helper.assertTrue(ignis().equals(reservoir.displayAspect),
                "the display turns to the stored aspect at the twentieth tick (212-213)");
        final java.awt.Color c = new java.awt.Color(reservoir.displayAspect.getColor());
        final float tr = c.getRed() / 255.0F;
        final float tg = c.getGreen() / 255.0F;
        final float tb = c.getBlue() / 255.0F;
        // The original's ramp law: tri = (cr - tr) / 20 then cr -= tri, from
        // the field default 1.0 (215-220, 227) — pinned as the exact figure.
        helper.assertTrue(Math.abs(reservoir.cr - (1.0F - (1.0F - tr) / 20.0F)) < 1e-5
                        && Math.abs(reservoir.cg - (1.0F - (1.0F - tg) / 20.0F)) < 1e-5
                        && Math.abs(reservoir.cb - (1.0F - (1.0F - tb) / 20.0F)) < 1e-5,
                "the current colour took exactly one twentieth of the way toward the aspect's own "
                        + "(218-220, 227-229)");
        helper.succeed();
    }

    // --- persistence -------------------------------------------------------------

    /**
     * The NBT keys and the wipe-on-read, pinned without a world (the
     * {@code TileNBTProbe} trick): the {@code Aspects} list + byte {@code face}
     * round-trip (48-52); a save whose {@code visSize()} exceeds 256 is wiped
     * whole on read, not clipped (41-43); a missing {@code face} key reads
     * ordinal 0 — the port's DOWN, the crystalizer's face-byte posture
     * (D-001); {@code setAspects} stores a copy (60-62); the list take is
     * always false (99-102).
     */
    @GameTest(template = "empty")
    public static void reservoirNbtRoundTripsAndWipesWhenOverFull(final GameTestHelper helper) {
        final BlockPos pos = helper.absolutePos(new BlockPos(0, 0, 0));
        final TileEssentiaReservoir tile = new TileEssentiaReservoir(pos, reservoirState());

        tile.essentia.add(ignis(), 10);
        tile.facing = Direction.NORTH;
        final CompoundTag tag = new CompoundTag();
        tile.writeCustomNBT(tag);
        helper.assertTrue(tag.contains("Aspects"), "the Aspects key (50)");
        helper.assertTrue(tag.getByte("face") == Direction.NORTH.ordinal(), "the face byte (51)");

        final TileEssentiaReservoir copy = new TileEssentiaReservoir(pos, reservoirState());
        copy.readCustomNBT(tag);
        helper.assertTrue(copy.essentia.getAmount(ignis()) == 10, "the list round-trips");
        helper.assertTrue(copy.facing == Direction.NORTH, "the face round-trips");

        final TileEssentiaReservoir fresh = new TileEssentiaReservoir(pos, reservoirState());
        fresh.readCustomNBT(new CompoundTag());
        helper.assertTrue(fresh.facing == Direction.DOWN, "a missing face key reads ordinal 0 = DOWN (45)");

        final CompoundTag over = new CompoundTag();
        final AspectList tooMuch = new AspectList();
        tooMuch.add(ignis(), ReservoirLogic.MAX_AMOUNT + 44);
        tooMuch.writeToNBT(over);
        final TileEssentiaReservoir wiped = new TileEssentiaReservoir(pos, reservoirState());
        wiped.readCustomNBT(over);
        helper.assertTrue(wiped.essentia.visSize() == 0,
                "an over-full save is wiped whole on read, not clipped (41-43)");

        final AspectList seed = new AspectList();
        seed.add(aer(), 3);
        tile.setAspects(seed);
        seed.add(aer(), 100);
        helper.assertTrue(tile.essentia.getAmount(aer()) == 3,
                "setAspects stores a copy (61)");
        helper.assertTrue(!tile.takeFromContainer(new AspectList()),
                "the list take is always false (100-102)");
        helper.assertTrue(tile.doesContainerAccept(aer()), "the reservoir accepts anything (126-128)");
        helper.succeed();
    }

    // --- recipe.108: live resolution + the research gate -------------------------

    /**
     * recipe.108.infusion resolves live in the RecipeManager (its
     * {@code item_exists} gates are all satisfied now the block is registered)
     * and its research gate refuses then flips: the row's exact ingredient set
     * (tube meta 4 centre; two itemresource meta 16 + three jars as the six
     * components) matches only once the player has ESSENTIARESERVOIR
     * (InfusionCraftingRecipe's {@code isResearchComplete} arm, the original's
     * {@code RecipeInfusionCrafting.matches} research check).
     */
    @GameTest(template = "empty")
    public static void recipe108ResolvesLiveAndGatesOnItsResearch(final GameTestHelper helper) {
        final Level level = helper.getLevel();
        final var held = level.getRecipeManager().byKey(
                ResourceLocation.parse("thaumcraft:recipe.108.infusion"));
        helper.assertTrue(held.isPresent(),
                "recipe.108.infusion must resolve live in the RecipeManager once the block exists");
        helper.assertTrue(held.get().value() instanceof InfusionCraftingRecipe,
                "the row must load as the port's infusion recipe type");
        final InfusionCraftingRecipe recipe = (InfusionCraftingRecipe) held.get().value();
        helper.assertTrue("ESSENTIARESERVOIR".equals(recipe.research()),
                "the row gates on ESSENTIARESERVOIR, got " + recipe.research());
        final ItemStack out = recipe.getResultItem(level.registryAccess());
        helper.assertTrue(out.getItem() == CatalogEssentiaTransport.ITEM_RESERVOIR.get()
                        && out.getCount() == 1,
                "the row crafts one essentia reservoir, got " + out);

        final ItemStack central = new ItemStack(CatalogEssentiaTransport.BLOCK_TUBE.get());
        central.set(ModDataComponents.ITEM_META.get(), 4);
        final ItemStack resource = new ItemStack(CatalogResources.ITEM_RESOURCE.get());
        resource.set(ModDataComponents.ITEM_META.get(), 16);
        final List<ItemStack> pedestals = List.of(resource,
                new ItemStack(CatalogEssentiaStorage.ITEM_JAR.get()),
                new ItemStack(CatalogEssentiaStorage.ITEM_JAR.get()),
                resource,
                new ItemStack(CatalogEssentiaStorage.ITEM_JAR.get()),
                new ItemStack(CatalogEssentiaStorage.ITEM_JAR.get()));
        final ServerPlayer player = freshPlayer(helper);
        final InfusionCraftingRecipe.InfusionInput in =
                new InfusionCraftingRecipe.InfusionInput(central, pedestals, player);

        helper.assertTrue(!recipe.matches(in, level),
                "without the research the row must refuse");
        player.setData(ModAttachments.PLAYER_KNOWLEDGE,
                ResearchManager.completeResearchUnsaved(
                        player.getData(ModAttachments.PLAYER_KNOWLEDGE), "ESSENTIARESERVOIR"));
        helper.assertTrue(recipe.matches(in, level),
                "with ESSENTIARESERVOIR the exact ingredient set must match");
        helper.assertTrue(recipe.assemble(in, level.registryAccess()).getItem()
                        == CatalogEssentiaTransport.ITEM_RESERVOIR.get(),
                "the assembled result is the reservoir");
        helper.succeed();
    }

    // --- the mock player (the ResearchProgressionGameTest shape) ------------------

    private static ServerPlayer freshPlayer(final GameTestHelper helper) {
        final MinecraftServer server = helper.getLevel().getServer();
        final CommonListenerCookie cookie =
                CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "tc-reservoir-"
                        + UUID.randomUUID().toString().substring(0, 8)), false);
        final ServerPlayer player =
                new ServerPlayer(server, helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());

        final Channel nettyChannel = new EmbeddedChannel();
        final Connection connection = new Connection(PacketFlow.SERVERBOUND) {
            @Override
            public Channel channel() {
                return nettyChannel;
            }
        };
        ChannelAttributes.setConnectionType(connection, ConnectionType.NEOFORGE);
        final var adHoc = ChannelAttributes.getOrCreateAdHocChannels(connection);
        adHoc.add(SyncAttachmentsPayload.TYPE.id());
        adHoc.add(ResearchCompletePayload.TYPE.id());
        adHoc.add(AspectPoolPayload.TYPE.id());
        adHoc.add(SyncWarpPayload.TYPE.id());
        adHoc.add(WarpMessagePayload.TYPE.id());
        player.connection = new ServerGamePacketListenerImpl(server, connection, player, cookie);
        return player;
    }
}
