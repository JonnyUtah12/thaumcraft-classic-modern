package com.jonnyutah12.thaumcraftclassic.gametest;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import com.jonnyutah12.thaumcraftclassic.blocks.BlockAiry;
import com.jonnyutah12.thaumcraftclassic.items.wands.ItemWandCasting;
import com.jonnyutah12.thaumcraftclassic.nodes.NodeModifier;
import com.jonnyutah12.thaumcraftclassic.nodes.NodeReveal;
import com.jonnyutah12.thaumcraftclassic.nodes.NodeRuntime;
import com.jonnyutah12.thaumcraftclassic.nodes.NodeType;
import com.jonnyutah12.thaumcraftclassic.player.ModAttachments;
import com.jonnyutah12.thaumcraftclassic.player.PlayerKnowledgeData;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogArmor;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogDevices;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogTrinketsLoot;
import com.jonnyutah12.thaumcraftclassic.tiles.TileNode;
import com.jonnyutah12.thaumcraftclassic.wands.WandComponents;
import com.jonnyutah12.thaumcraftclassic.wands.WandVis;
import com.jonnyutah12.thaumcraftclassic.worldgen.NodeGeneration;
import com.jonnyutah12.thaumcraftclassic.world.NodeTickDriver;
import com.jonnyutah12.thaumcraftclassic.world.WorldMagicData;
import com.mojang.authlib.GameProfile;
import io.netty.channel.Channel;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.connection.ConnectionType;
import net.neoforged.neoforge.network.payload.SyncAttachmentsPayload;
import net.neoforged.neoforge.network.registration.ChannelAttributes;

/**
 * Node presence + wand-tap wiring (TC-M5-02-fu): the physical half the
 * simulation-only TC-M5-02 lane left open. Proves the block materialises at
 * generated and stored node positions (original: blockairy meta 0 + TileNode),
 * the wand right-click draws vis into the wand pool through the research-gated
 * tap, and the reveal gate resolves for the real goggles/thaumometer items.
 *
 * <p>Headless cannot prove pixels — the renderer's wiring is pinned by the
 * unit arm ({@code NodeRendererRegistrationTest} + {@code NodeWorldArtTest});
 * this class owns the server-side seams.</p>
 */
@GameTestHolder(ThaumcraftClassic.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NodePresenceGameTest {

    private static int sum(final Map<String, Integer> map) {
        return map.values().stream().mapToInt(Integer::intValue).sum();
    }

    private static int poolCentiVis(final ItemStack wand) {
        return WandVis.poolOf(wand).centiVis().values().stream().mapToInt(Integer::intValue).sum();
    }

    /**
     * A connected mock ServerPlayer whose knowledge has the listed research
     * done. The tap seam (BlockDeviceBase.useItemOn -> DeviceItemUseTile)
     * dispatches only for ServerPlayer, so the plain makeMockPlayer Player
     * cannot drive it — the CrucibleGameTest thrower pattern (dummy
     * EmbeddedChannel connection so attachment sync has a channel).
     */
    private static ServerPlayer playerWithResearch(final GameTestHelper helper, final List<String> keys) {
        final MinecraftServer server = helper.getLevel().getServer();
        final CommonListenerCookie cookie = CommonListenerCookie.createInitial(
                new GameProfile(UUID.randomUUID(), "tc-node-tap"), false);
        final ServerPlayer player = new ServerPlayer(
                server, (ServerLevel) helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());
        final Channel nettyChannel = new EmbeddedChannel();
        final Connection connection = new Connection(PacketFlow.SERVERBOUND) {
            @Override
            public Channel channel() {
                return nettyChannel;
            }
        };
        ChannelAttributes.setConnectionType(connection, ConnectionType.NEOFORGE);
        ChannelAttributes.getOrCreateAdHocChannels(connection).add(SyncAttachmentsPayload.TYPE.id());
        player.connection = new ServerGamePacketListenerImpl(server, connection, player, cookie);
        PlayerKnowledgeData knowledge = player.getData(ModAttachments.PLAYER_KNOWLEDGE);
        for (final String key : keys) {
            knowledge = knowledge.withResearchCompleted(key);
        }
        player.setData(ModAttachments.PLAYER_KNOWLEDGE, knowledge);
        return player;
    }

    /** Store a record and let the driver reconcile runtime + block presence. */
    private static void seedNode(final ServerLevel level, final BlockPos pos,
            final Map<String, Integer> aspects) {
        WorldMagicData.get(level).addNode(new ChunkPos(pos), new WorldMagicData.Node(
                pos.getX(), pos.getY(), pos.getZ(), "normal", null, 10, aspects));
        NodeTickDriver.runNodePass(level);
    }

    /** Drive the full block item-use path (BlockStateBase#useItemOn). */
    private static ItemInteractionResult clickNode(final ServerLevel level, final BlockPos pos,
            final ServerPlayer player, final ItemStack wand) {
        player.setItemInHand(InteractionHand.MAIN_HAND, wand);
        final BlockHitResult hit = new BlockHitResult(
                Vec3.atCenterOf(pos), Direction.UP, pos, false);
        return level.getBlockState(pos).useItemOn(wand, level, player,
                InteractionHand.MAIN_HAND, hit);
    }

    // ------------------------------------------------------------- presence

    @GameTest(template = "empty")
    public static void generatedNodeMaterialisesBlockAiryNodeBlock(final GameTestHelper helper) {
        final ServerLevel level = (ServerLevel) helper.getLevel();
        // (2,2,2): the framework's barrier frame sits at offset 1 around the 1x1x1
        // template, and the bridge guard (BD-181) must not clobber it.
        final BlockPos pos = helper.absolutePos(new BlockPos(2, 2, 2));

        NodeGeneration.createNodeAt(level, pos.getX(), pos.getY(), pos.getZ(),
                new NodeGeneration.PlannedNode(NodeType.NORMAL, null, 10, Map.of("aer", 5)));

        helper.assertTrue(
                level.getBlockState(pos).is(CatalogDevices.BLOCK_AIRY.get())
                        && level.getBlockState(pos).getValue(
                                CatalogDevices.BLOCK_AIRY.get().variantProperty())
                                == BlockAiry.VARIANT_NODE,
                "generated node did not place blockairy variant 0 at " + pos);
        final BlockEntity be = level.getBlockEntity(pos);
        helper.assertTrue(be instanceof TileNode,
                "node block carries no TileNode (got " + be + ")");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void driverBackfillsMissingNodeBlock(final GameTestHelper helper) {
        final ServerLevel level = (ServerLevel) helper.getLevel();
        final BlockPos pos = helper.absolutePos(new BlockPos(2, 2, 2));

        // A bare record (pre-card worlds, probes): the reconcile pass must
        // materialise the block when the runtime first materialises.
        WorldMagicData.get(level).addNode(new ChunkPos(pos), new WorldMagicData.Node(
                pos.getX(), pos.getY(), pos.getZ(), "normal", null, 10, Map.of("aer", 4)));
        helper.assertTrue(!level.getBlockState(pos).is(CatalogDevices.BLOCK_AIRY.get()),
                "block appeared before the driver pass");
        NodeTickDriver.runNodePass(level);
        helper.assertTrue(
                level.getBlockState(pos).is(CatalogDevices.BLOCK_AIRY.get()),
                "driver pass did not backfill the node block");
        final TileNode tile = (TileNode) level.getBlockEntity(pos);
        helper.assertTrue(tile != null && tile.renderAspects().containsKey("aer"),
                "tile render state was not refreshed from the record on load");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void deadNodeRemovesItsBlock(final GameTestHelper helper) {
        final ServerLevel level = (ServerLevel) helper.getLevel();
        final BlockPos pos = helper.absolutePos(new BlockPos(3, 2, 3));

        // Every aspect at base 0 with an empty container: the 2400-tick spiral
        // kills the node (NodeBehaviorGameTest pins the record half); the
        // death path must also clear the block (original TileNode L749-758).
        WorldMagicData.get(level).addNode(new ChunkPos(pos), new WorldMagicData.Node(
                pos.getX(), pos.getY(), pos.getZ(), "normal", null, 10,
                Map.of("aer", 0, "ignis", 0), Map.of("aer", 0, "ignis", 0), 0L));
        NodeTickDriver.runNodePass(level);
        helper.assertTrue(level.getBlockState(pos).is(CatalogDevices.BLOCK_AIRY.get()),
                "node block did not materialise for the dying record");

        for (int tick = 1; tick <= 2400; tick++) {
            NodeTickDriver.runNodePass(level);
        }
        helper.assertTrue(!level.getBlockState(pos).is(CatalogDevices.BLOCK_AIRY.get()),
                "dead node must remove its block");
        helper.succeed();
    }

    // ------------------------------------------------------------- wand tap

    @GameTest(template = "empty")
    public static void wandRightClickTapsVisIntoTheWandPool(final GameTestHelper helper) {
        final ServerLevel level = (ServerLevel) helper.getLevel();
        final BlockPos pos = helper.absolutePos(new BlockPos(2, 2, 2));
        seedNode(level, pos, Map.of("aer", 10));

        final ServerPlayer player = playerWithResearch(helper, List.of());
        final ItemStack wand = ItemWandCasting.stack(
                WandComponents.cap("iron"), WandComponents.rod("wood"));

        final ItemInteractionResult result = clickNode(level, pos, player, wand);
        helper.assertTrue(result == ItemInteractionResult.CONSUME,
                "wand right-click on the node must be consumed, got " + result);
        helper.assertTrue(poolCentiVis(wand) == 100,
                "one tap must store 100 centi-vis, got " + poolCentiVis(wand));

        final NodeRuntime runtime = NodeTickDriver.runtime(level, pos);
        helper.assertTrue(runtime != null && runtime.getAspects().visSize() == 9,
                "node must have lost exactly 1 vis");
        // The tap writes through the store immediately (survives chunk unload).
        WorldMagicData.Node stored = null;
        for (final WorldMagicData.Node node : WorldMagicData.get(level).getNodes(new ChunkPos(pos))) {
            if (node.x() == pos.getX() && node.y() == pos.getY() && node.z() == pos.getZ()) {
                stored = node;
            }
        }
        helper.assertTrue(stored != null && sum(stored.aspects()) == 9,
                "store did not receive the drained container");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void tapSizeFollowsTapperResearch(final GameTestHelper helper) {
        final ServerLevel level = (ServerLevel) helper.getLevel();
        final BlockPos pos = helper.absolutePos(new BlockPos(2, 2, 2));
        seedNode(level, pos, Map.of("aer", 10));

        // Base wand: tap 1.
        final ServerPlayer bare = playerWithResearch(helper, List.of());
        final ItemStack wand1 = ItemWandCasting.stack(
                WandComponents.cap("iron"), WandComponents.rod("wood"));
        clickNode(level, pos, bare, wand1);
        helper.assertTrue(poolCentiVis(wand1) == 100,
                "unresearched tap must draw 1 vis, got " + poolCentiVis(wand1));

        // NODETAPPER1: tap 2.
        final ServerPlayer tapper1 = playerWithResearch(helper, List.of("NODETAPPER1"));
        final ItemStack wand2 = ItemWandCasting.stack(
                WandComponents.cap("iron"), WandComponents.rod("wood"));
        clickNode(level, pos, tapper1, wand2);
        helper.assertTrue(poolCentiVis(wand2) == 200,
                "NODETAPPER1 tap must draw 2 vis, got " + poolCentiVis(wand2));

        // NODETAPPER1 + NODETAPPER2: tap 3.
        final ServerPlayer tapper2 = playerWithResearch(helper, List.of("NODETAPPER1", "NODETAPPER2"));
        final ItemStack wand3 = ItemWandCasting.stack(
                WandComponents.cap("iron"), WandComponents.rod("wood"));
        clickNode(level, pos, tapper2, wand3);
        helper.assertTrue(poolCentiVis(wand3) == 300,
                "both tappers must draw 3 vis, got " + poolCentiVis(wand3));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void preserveKeepsOneUnitWhenResearched(final GameTestHelper helper) {
        final ServerLevel level = (ServerLevel) helper.getLevel();
        final BlockPos pos = helper.absolutePos(new BlockPos(2, 2, 2));
        seedNode(level, pos, Map.of("aer", 3));

        // A good wand (silverwood rod, thaumium cap) so the preserve gate can
        // fire; tap size 3 either way — preserve only changes what is taken.
        final ItemStack goodWand = ItemWandCasting.stack(
                WandComponents.cap("thaumium"), WandComponents.rod("silverwood"));

        // Researched, not sneaking: tap 3 against 3 held -> preserve keeps 1.
        final ServerPlayer preserving = playerWithResearch(helper,
                List.of("NODETAPPER1", "NODETAPPER2", "NODEPRESERVE"));
        clickNode(level, pos, preserving, goodWand);
        helper.assertTrue(poolCentiVis(goodWand) == 200,
                "preserve must keep one unit: expected 2 vis stored, got "
                        + poolCentiVis(goodWand));
        final NodeRuntime runtime = NodeTickDriver.runtime(level, pos);
        helper.assertTrue(runtime != null && runtime.getAspects().getAmount(
                        com.jonnyutah12.thaumcraftclassic.aspect.Aspect.getAspect("aer")) == 1,
                "preserve must leave exactly 1 vis on the node");

        // Same wand, sneaking: preserve off -> the tap drains the last unit.
        final ServerPlayer sneaking = playerWithResearch(helper,
                List.of("NODETAPPER1", "NODETAPPER2", "NODEPRESERVE"));
        sneaking.setShiftKeyDown(true);
        final ItemStack wand2 = ItemWandCasting.stack(
                WandComponents.cap("thaumium"), WandComponents.rod("silverwood"));
        clickNode(level, pos, sneaking, wand2);
        helper.assertTrue(poolCentiVis(wand2) == 100,
                "sneaking must disable preserve: expected 1 vis stored, got "
                        + poolCentiVis(wand2));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void nonWandClickFallsThrough(final GameTestHelper helper) {
        final ServerLevel level = (ServerLevel) helper.getLevel();
        final BlockPos pos = helper.absolutePos(new BlockPos(2, 2, 2));
        seedNode(level, pos, Map.of("aer", 5));

        final ServerPlayer player = playerWithResearch(helper, List.of());
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STONE));
        final BlockHitResult hit = new BlockHitResult(
                Vec3.atCenterOf(pos), Direction.UP, pos, false);
        final ItemInteractionResult result = level.getBlockState(pos)
                .useItemOn(new ItemStack(Items.STONE), level, player, InteractionHand.MAIN_HAND, hit);
        helper.assertTrue(result == ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION,
                "non-wand clicks must pass through unchanged, got " + result);
        helper.succeed();
    }

    // ------------------------------------------------------------- reveal gate

    @GameTest(template = "empty")
    public static void revealGateResolvesForTheRealRevealerItems(final GameTestHelper helper) {
        final ItemStack goggles = new ItemStack(CatalogArmor.ITEM_GOGGLES.get());
        final ItemStack thaumometer = new ItemStack(CatalogTrinketsLoot.ITEM_THAUMOMETER.get());
        final ItemStack empty = ItemStack.EMPTY;

        // Goggles reveal through the IRevealer interface (no registration).
        helper.assertTrue(NodeReveal.canSeeNodes(empty, goggles, null),
                "goggles in the helmet slot must reveal nodes");
        helper.assertTrue(NodeReveal.revealsViaHelmet(goggles, null),
                "the helmet branch must resolve for goggles (renderer view-distance split)");
        helper.assertTrue(!NodeReveal.revealsViaHelmet(empty, null),
                "a bare head must not resolve the helmet branch");
        // The real thaumometer is registered by the catalog wiring itself —
        // nothing in this probe registers it, so a pass proves the wiring ran.
        helper.assertTrue(NodeReveal.canSeeNodes(thaumometer, empty, null),
                "held thaumometer must reveal nodes (CatalogTrinketsLoot wiring)");
        helper.assertTrue(!NodeReveal.canSeeNodes(empty, empty, null),
                "bare viewer must not reveal nodes");
        helper.succeed();
    }
}
