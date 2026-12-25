package com.jonnyutah12.thaumcraftclassic.gametest;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import com.jonnyutah12.thaumcraftclassic.menus.ChestHungryMenu;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogFurniture;
import com.jonnyutah12.thaumcraftclassic.tiles.TileChestHungry;
import com.mojang.authlib.GameProfile;
import io.netty.channel.Channel;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.connection.ConnectionType;
import net.neoforged.neoforge.network.payload.SyncAttachmentsPayload;
import net.neoforged.neoforge.network.registration.ChannelAttributes;

/**
 * TC-M7-04 acceptance probes: the hungry chest window
 * (content-mapping.csv {@code thaumcraft:gui_chest_hungry}, original
 * {@code RefGui.GUI_CHEST_HUNGRY} = gui_id 11, handler {@code -}) on the live
 * registries of the game-test server.
 *
 * <p>What the original was: no GUI class at all. The block opened the tile through
 * vanilla's generic inventory open — {@code par5EntityPlayer.func_71007_a((IInventory)
 * var10)} ({@code BlockChestHungry.java:153}) — so the window was the vanilla 27-slot
 * chest over the tile's live {@code IInventory}: chest rows at {@code (8 + col*18,
 * 18 + row*18)}, player grid at {@code (8, 84 + row*18)}, hotbar at {@code (8, 142)},
 * title {@code "Hungry Chest"} ({@code TileChestHungry.java:59-61}), close rule
 * {@code func_70300_a} — the block entity still at its position and the player within
 * {@code distanceToSqr <= 64.0} ({@code TileChestHungry.java:97-100}) — and the vanilla
 * chest container's two shift-click legs.</p>
 *
 * <p>What these probes prove: the menu type is registered under the csv's own id
 * {@code thaumcraft:gui_chest_hungry}; the menu binds the tile's live 27 slots at the
 * original coordinates (63 slots, chest origin {@code (8, 18)}, player grid 84, hotbar
 * 142) and reads and writes the tile live (no seed/flush — the contents persist in the
 * tile, TC-M6-04d); both shift-click legs move stacks chest↔player with the vanilla
 * merge semantics; the block's use seam opens the window on a connected player and the
 * tile's viewer bookkeeping ({@code startOpen}/{@code stopOpen}, the original's
 * {@code openInventory}/{@code closeInventory} lid counters) tracks it; and the close
 * rule is the tile's own {@code stillValid} — valid next to the chest, invalid beyond
 * the original's 64 squared-blocks bound, which {@code ServerPlayer#tickContainer}
 * turns into a server-authoritative close (the BD-152/BD-53 seam, here carrying the
 * original's own rule rather than a client-side poll).</p>
 *
 * <p>Not proved here: pixels. The game-test server is a dedicated server — it never
 * fires {@code RegisterMenuScreensEvent}, so the screen's wiring rides the unit-side
 * {@code MenuTypeScreenCoverageTest} and its geometry with the menu's slot coordinates
 * rides {@code ContainerLayoutTest} (BD-37/BD-171).</p>
 */
@GameTestHolder(ThaumcraftClassic.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ChestHungryMenuGameTest {

    private ChestHungryMenuGameTest() {
    }

    /** The menu type is registered, and the grid is the vanilla chest over the live tile. */
    @GameTest(template = "empty")
    public static void chestHungryMenuIsTheVanillaChestWindowOverTheTile(final GameTestHelper helper) {
        helper.assertTrue(CatalogFurniture.MENU_CHEST_HUNGRY.get()
                        == BuiltInRegistries.MENU.get(ResourceLocation.parse("thaumcraft:gui_chest_hungry")),
                "the hungry chest's menu type must be registered as thaumcraft:gui_chest_hungry (gui_id 11)");

        final BlockPos chestPos = new BlockPos(0, 1, 0);
        helper.setBlock(chestPos, CatalogFurniture.BLOCK_CHEST_HUNGRY.get());
        final BlockEntity placed = helper.getBlockEntity(chestPos);
        helper.assertTrue(placed instanceof TileChestHungry,
                "the hungry chest cell hosts no hungry-chest tile (grid contamination?)");
        final TileChestHungry chest = (TileChestHungry) placed;
        chest.setItem(0, new ItemStack(Items.DIRT, 5));
        chest.setItem(26, new ItemStack(Items.GOLD_INGOT));

        final Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        final ChestHungryMenu menu = new ChestHungryMenu(1, player.getInventory(), chest);

        // 27 chest + 27 player + 9 hotbar — the vanilla chest container's shape.
        helper.assertTrue(menu.slots.size() == ChestHungryMenu.SLOT_COUNT
                        && ChestHungryMenu.SLOT_COUNT == 63,
                "27 chest + 27 player + 9 hotbar slots, got " + menu.slots.size());

        // The original's coordinates (the vanilla chest geometry the generic open drew):
        // chest rows at (8 + col*18, 18 + row*18), player grid at (8, 84 + row*18),
        // hotbar at (8, 142).
        helper.assertTrue(menu.getSlot(0).x == 8 && menu.getSlot(0).y == 18,
                "the chest grid starts at (8, 18), got " + menu.getSlot(0).x + "," + menu.getSlot(0).y);
        helper.assertTrue(menu.getSlot(8).x == 152 && menu.getSlot(8).y == 18,
                "the first chest row's last column is at x = 8 + 8*18 = 152");
        helper.assertTrue(menu.getSlot(26).x == 152 && menu.getSlot(26).y == 54,
                "the chest grid's last slot is at (152, 54) — three rows of nine");
        helper.assertTrue(menu.getSlot(27).x == 8 && menu.getSlot(27).y == 84,
                "the player grid starts at (8, 84) — the original's chest geometry");
        helper.assertTrue(menu.getSlot(54).x == 8 && menu.getSlot(54).y == 142,
                "the hotbar row is at (8, 142)");

        // The window reads the tile live — the original's container wrapped the same
        // IInventory, and the chest's contents persist in the tile (TC-M6-04d).
        helper.assertTrue(ItemStack.isSameItem(menu.getSlot(0).getItem(), new ItemStack(Items.DIRT))
                        && menu.getSlot(0).getItem().getCount() == 5,
                "the menu shows the tile's slot 0 stack");
        helper.assertTrue(ItemStack.isSameItem(menu.getSlot(26).getItem(), new ItemStack(Items.GOLD_INGOT)),
                "and the tile's slot 26 stack");
        chest.setItem(5, new ItemStack(Items.STICK));
        helper.assertTrue(ItemStack.isSameItem(menu.getSlot(5).getItem(), new ItemStack(Items.STICK)),
                "a write to the tile shows through the open menu — one live inventory, no seed copy");

        // The tile accepts every item (TileChestHungry.func_94041_b returns true,
        // TileChestHungry.java:181-183), so no slot is filtered.
        helper.assertTrue(menu.getSlot(0).mayPlace(new ItemStack(Items.BEDROCK)),
                "the chest slots take anything — the original's func_94041_b was unconditional true");

        // The original's close rule (TileChestHungry.java:97-100): the BE must still
        // stand at its position and the player be within distanceToSqr <= 64.0.
        final BlockPos anchor = helper.absolutePos(chestPos);
        player.setPos(anchor.getX() + 1.5, anchor.getY(), anchor.getZ() + 0.5);
        helper.assertTrue(menu.stillValid(player),
                "the menu is valid while the player stands next to the chest");
        player.setPos(anchor.getX() + 20.0, anchor.getY(), anchor.getZ());
        helper.assertTrue(!menu.stillValid(player),
                "the menu goes invalid beyond the original's 64 squared-blocks bound — the"
                        + " distanceToSqr <= 64.0 rule the tile carries (TileChestHungry.java:97-100)");
        player.setPos(anchor.getX() + 0.5, anchor.getY(), anchor.getZ() + 0.5);
        helper.assertTrue(menu.stillValid(player), "and comes back valid when the player returns");
        helper.succeed();
    }

    /** The vanilla chest container's two shift-click legs, with its merge semantics. */
    @GameTest(template = "empty")
    public static void chestHungryShiftClickMovesBothWays(final GameTestHelper helper) {
        final BlockPos chestPos = new BlockPos(0, 1, 0);
        helper.setBlock(chestPos, CatalogFurniture.BLOCK_CHEST_HUNGRY.get());
        final TileChestHungry chest = (TileChestHungry) helper.getBlockEntity(chestPos);
        chest.setItem(0, new ItemStack(Items.DIRT, 5));
        chest.setItem(1, new ItemStack(Items.DIRT, 60));

        final Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        // The harness player ships with a kit — clear the rows so the legs are the
        // only thing that moves stacks (capture the inventory once, per the harness rule).
        final Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            inv.setItem(i, ItemStack.EMPTY);
        }
        final ChestHungryMenu menu = new ChestHungryMenu(1, inv, chest);

        // Leg 1 (vanilla: mergeItemStack(27, size, true)): a chest slot empties into
        // the player region.
        final ItemStack out = menu.quickMoveStack(player, 0);
        helper.assertTrue(!out.isEmpty() && ItemStack.isSameItem(out, new ItemStack(Items.DIRT)),
                "a chest stack shift-clicks into the player region");
        helper.assertTrue(chest.getItem(0).isEmpty(), "and leaves the chest slot empty");
        helper.assertTrue(containsStack(inv.items, Items.DIRT, 5), "the dirt landed in the player rows");

        // Leg 2 (vanilla: mergeItemStack(0, 27, false)): a player slot merges into the
        // chest — first into a matching partial stack (slot 1 had 60 dirt, room for 4),
        // the remainder into the first empty slot (slot 0).
        inv.setItem(9, new ItemStack(Items.DIRT, 10));
        final ItemStack in = menu.quickMoveStack(player, ChestHungryMenu.PLAYER_INV_START);
        helper.assertTrue(!in.isEmpty(), "a player stack shift-clicks into the chest");
        helper.assertTrue(chest.getItem(1).getCount() == 64,
                "the merge fills the matching partial stack to its limit first, got "
                        + chest.getItem(1).getCount());
        helper.assertTrue(chest.getItem(0).getCount() == 6,
                "the remainder lands in the first empty chest slot, got " + chest.getItem(0).getCount());
        helper.assertTrue(inv.getItem(9).isEmpty(), "and the player slot is empty");

        // The hotbar is part of the player region (container slots 54..62).
        inv.setItem(0, new ItemStack(Items.GOLD_INGOT));
        final ItemStack hotbar = menu.quickMoveStack(player, ChestHungryMenu.PLAYER_INV_START + 27);
        helper.assertTrue(!hotbar.isEmpty() && chestContains(chest, Items.GOLD_INGOT),
                "a hotbar stack shift-clicks into the chest too");
        helper.succeed();
    }

    /** The block's use seam opens the window; the tile's viewer counters and close rule ride it. */
    @GameTest(template = "empty")
    public static void chestHungryOpensFromBlockUseAndTracksViewers(final GameTestHelper helper) {
        final BlockPos chestPos = new BlockPos(2, 1, 2);
        helper.setBlock(chestPos, CatalogFurniture.BLOCK_CHEST_HUNGRY.get());
        final TileChestHungry chest = (TileChestHungry) helper.getBlockEntity(chestPos);
        chest.setItem(0, new ItemStack(Items.DIRT, 3));

        final ServerPlayer player = connectedMockPlayer(helper, "tc-chest-gui");
        final BlockPos anchor = helper.absolutePos(chestPos);
        player.setPos(anchor.getX() + 0.5, anchor.getY(), anchor.getZ() + 2.5);

        // BlockChestHungry.useWithoutItem: server side, player.openMenu(chest, pos) —
        // the port's shape for the original's func_71007_a(IInventory) generic open.
        // The use seam is a raw level call: it needs the ABSOLUTE cell (the pad's
        // template-relative (2,1,2) is a world position in the millions away).
        final BlockPos absolute = helper.absolutePos(chestPos);
        final InteractionResult used = CatalogFurniture.BLOCK_CHEST_HUNGRY.get().useWithoutItem(
                helper.getLevel().getBlockState(absolute), helper.getLevel(), absolute, player,
                new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false));
        helper.assertTrue(used == InteractionResult.CONSUME,
                "right-clicking the hungry chest consumes the action (the original opened its window), got " + used);
        helper.assertTrue(player.containerMenu instanceof ChestHungryMenu,
                "the use seam opens the chest-hungry menu, got "
                        + player.containerMenu.getClass().getSimpleName());
        final ChestHungryMenu menu = (ChestHungryMenu) player.containerMenu;
        helper.assertTrue(menu.chest() == chest, "the opened menu is bound to this tile");
        helper.assertTrue(chest.numUsingPlayers == 1,
                "opening runs startOpen — the original's openInventory lid counter, got "
                        + chest.numUsingPlayers);

        // Live both ways: the window reads the tile and writes through to it, exactly
        // as the original's ContainerChest wrapped the same IInventory.
        helper.assertTrue(menu.getSlot(0).getItem().getCount() == 3, "the window shows the tile's contents");
        menu.getSlot(1).set(new ItemStack(Items.GOLD_INGOT));
        helper.assertTrue(ItemStack.isSameItem(chest.getItem(1), new ItemStack(Items.GOLD_INGOT)),
                "a slot write reaches the tile immediately — no close-time flush");

        // The close rule: the tile's own stillValid (the original's func_70300_a),
        // which ServerPlayer#tickContainer closes the container on.
        helper.assertTrue(menu.stillValid(player), "valid while the player stands at the chest");
        player.setPos(anchor.getX() + 20.0, anchor.getY(), anchor.getZ());
        helper.assertTrue(!menu.stillValid(player),
                "invalid beyond the original's distanceToSqr <= 64.0 bound");
        player.setPos(anchor.getX() + 0.5, anchor.getY(), anchor.getZ() + 0.5);

        // Closing runs stopOpen — the lid counter unwinds (the original's closeInventory).
        player.closeContainer();
        helper.assertTrue(chest.numUsingPlayers == 0,
                "closing runs stopOpen, got numUsingPlayers = " + chest.numUsingPlayers);
        helper.assertTrue(player.containerMenu == player.inventoryMenu,
                "and the player is back in their own inventory");
        helper.succeed();
    }

    private static boolean containsStack(final java.util.List<ItemStack> items,
                                         final net.minecraft.world.item.Item item, final int count) {
        for (final ItemStack stack : items) {
            if (stack.is(item) && stack.getCount() == count) {
                return true;
            }
        }
        return false;
    }

    private static boolean chestContains(final TileChestHungry chest,
                                         final net.minecraft.world.item.Item item) {
        for (int i = 0; i < chest.getContainerSize(); i++) {
            if (chest.getItem(i).is(item)) {
                return true;
            }
        }
        return false;
    }

    /**
     * A {@link ServerPlayer} with a packet-collecting connection: opening a menu sends
     * {@code ClientboundOpenScreenPacket} plus the full slot state, so {@code openMenu}
     * needs a {@code connection}, which {@code makeMockPlayer} does not provide. The
     * same shape {@code HoverHarnessMenuGameTest.connectedMockPlayer} ships — packets
     * are queued on an {@link EmbeddedChannel}, never written.
     */
    private static ServerPlayer connectedMockPlayer(final GameTestHelper helper, final String name) {
        final var level = helper.getLevel();
        final var server = level.getServer();
        final CommonListenerCookie cookie =
                CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), name), false);
        final ServerPlayer player =
                new ServerPlayer(server, level, cookie.gameProfile(), cookie.clientInformation());
        final Channel nettyChannel = new EmbeddedChannel();
        final Connection connection = new Connection(PacketFlow.SERVERBOUND) {
            @Override
            public Channel channel() {
                return nettyChannel;
            }
        };
        ChannelAttributes.setConnectionType(connection, ConnectionType.NEOFORGE);
        ChannelAttributes.getOrCreateAdHocChannels(connection).add(SyncAttachmentsPayload.TYPE.id());
        // The block's open seam uses NeoForge's openMenu(provider, pos) overload,
        // which sends the advanced-open-screen payload; whitelist its channel the
        // same way the SyncAttachments channel above is whitelisted (packets are
        // queued on the EmbeddedChannel, never written).
        ChannelAttributes.getOrCreateAdHocChannels(connection).add(
                net.neoforged.neoforge.network.payload.AdvancedOpenScreenPayload.TYPE.id());
        player.connection = new ServerGamePacketListenerImpl(server, connection, player, cookie);
        return player;
    }
}
