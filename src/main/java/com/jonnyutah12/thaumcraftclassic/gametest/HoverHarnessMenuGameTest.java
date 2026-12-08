package com.jonnyutah12.thaumcraftclassic.gametest;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import com.jonnyutah12.thaumcraftclassic.aspect.Aspect;
import com.jonnyutah12.thaumcraftclassic.aspect.EssentiaContainer;
import com.jonnyutah12.thaumcraftclassic.items.ItemJarFilled;
import com.jonnyutah12.thaumcraftclassic.items.armor.Hover;
import com.jonnyutah12.thaumcraftclassic.menus.HoverHarnessMenu;
import com.jonnyutah12.thaumcraftclassic.registration.ModDataComponents;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogArmor;
import com.mojang.authlib.GameProfile;
import io.netty.channel.Channel;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.connection.ConnectionType;
import net.neoforged.neoforge.network.payload.SyncAttachmentsPayload;
import net.neoforged.neoforge.network.registration.ChannelAttributes;

/**
 * TC-M7-04-m3-c acceptance probes: the hover harness window
 * (content-mapping.csv {@code thaumcraft:gui_hover_harness}, original gui_id
 * 17 / {@code ContainerHoverHarness} + {@code InventoryHoverHarness}) on the
 * live registries of the game-test server.
 *
 * <p>What they prove: the menu type is registered under the csv's own id; the
 * one-slot grid is seeded from the harness's {@code thaumcraft:harness_jar}
 * component when the container opens (the original seeded from the held
 * harness's {@code "jar"} NBT, {@code ContainerHoverHarness.java:32-38}); the
 * slot accepts a potentia jar and refuses everything
 * {@code InventoryHoverHarness.func_94041_b} ({@code :71-80}) refuses; the slot
 * and the player grid sit at the original coordinates — the jar slot at
 * {@code (80, 32)} ({@code ContainerHoverHarness.java:30}), the player grid at
 * 84 and the hotbar at 142 (lines 43-53); the slot carrying the harness
 * refuses the cursor (the original's {@code blockSlot = currentItem + 28},
 * line 29, fenced in both {@code transferStackInSlot} and {@code slotClick});
 * a jar shift-clicks out of the harness slot and a non-jar shift-click moves
 * nothing at all (lines 64-70); {@code removed} flushes the slot back to the
 * component (the original's {@code onContainerClosed}, lines 104-125); and
 * right-clicking the harness opens the menu (the original's
 * {@code openGui(17)}, {@code ItemHoverHarness.java:83-96}), which the server
 * then closes on the tick the harness leaves the hotbar slot that opened it.</p>
 *
 * <p>That last rule is the deviation (BD-152, the seam BD-53 recorded for the
 * focus pouch). The original polled the hotbar slot from its <em>client</em>
 * draw method ({@code GuiHoverHarness.func_146976_a}, lines 35-45) and closed
 * its own window, so the rule was unobservable from a server. Here it is
 * {@link HoverHarnessMenu#stillValid(Player)}:
 * {@code ServerPlayer#tickContainer} closes the container on the tick it
 * reports false, and closing fires the writeback, so no window outlives its
 * stack.</p>
 *
 * <p>Not proved here: pixels. The game-test server is a dedicated server — it
 * never fires {@code RegisterMenuScreensEvent}, and a {@code Screen} cannot
 * even be constructed on it (its {@code Minecraft} instance is null), so the
 * screen's wiring rides the unit-side {@code MenuTypeScreenCoverageTest} and
 * its 176x166 geometry with the jar slot at {@code (80, 32)} rides
 * {@code ContainerLayoutTest} (BD-37/BD-152).</p>
 */
@GameTestHolder(ThaumcraftClassic.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HoverHarnessMenuGameTest {

    private HoverHarnessMenuGameTest() {
    }

    /** The menu type is registered, and the grid is the original's one jar-only slot. */
    @GameTest(template = "empty")
    public static void hoverHarnessMenuGrid(final GameTestHelper helper) {
        helper.assertTrue(CatalogArmor.GUI_HOVER_HARNESS.get()
                        == BuiltInRegistries.MENU.get(ResourceLocation.parse("thaumcraft:gui_hover_harness")),
                "the harness's menu type must be registered as thaumcraft:gui_hover_harness (gui_id 17)");

        final Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.getInventory().items.set(0, harness());
        final ItemStack harness = player.getInventory().items.get(0);
        Hover.setJar(harness, potentiaJar(8));

        final HoverHarnessMenu menu = new HoverHarnessMenu(1, player.getInventory());

        // ContainerHoverHarness binds one jar slot + the player grid: 1 + 27 + 9.
        helper.assertTrue(menu.slots.size() == HoverHarnessMenu.SLOT_COUNT
                        && HoverHarnessMenu.SLOT_COUNT == 37,
                "1 harness + 27 player + 9 hotbar slots, got " + menu.slots.size());

        // The original's own coordinates (ContainerHoverHarness.java:30, 43-53).
        helper.assertTrue(menu.getSlot(HoverHarnessMenu.HARNESS_SLOT).x == 80
                        && menu.getSlot(HoverHarnessMenu.HARNESS_SLOT).y == 32,
                "the jar slot sits at (80, 32) (ContainerHoverHarness.java:30), got "
                        + menu.getSlot(0).x + "," + menu.getSlot(0).y);
        helper.assertTrue(menu.getSlot(1).x == 8 && menu.getSlot(1).y == 84,
                "the player grid starts at (8, 84) — the crate's standard origin "
                        + "(ContainerHoverHarness.bindPlayerInventory, lines 43-53)");
        helper.assertTrue(menu.getSlot(28).x == 8 && menu.getSlot(28).y == 142,
                "the hotbar row is at (8, 142) (ContainerHoverHarness.bindPlayerInventory, line 51)");

        // InventoryHoverHarness was seeded from the harness's stored jar.
        helper.assertTrue(ItemStack.isSameItem(menu.getSlot(0).getItem(), potentiaJar(8)),
                "the jar slot is seeded from thaumcraft:harness_jar (ContainerHoverHarness.java:32-38)");
        helper.assertTrue(ItemStack.isSameItem(menu.getSlot(0).getItem(), Hover.getJar(harness)),
                "and the seed is the harness's own jar stack");

        // func_94041_b (InventoryHoverHarness.java:71-80): a filled jar with
        // ENERGY passes; everything the validator refuses fails.
        helper.assertTrue(menu.getSlot(0).mayPlace(potentiaJar(8)),
                "a jar holding potentia is accepted into the harness slot");
        helper.assertTrue(!menu.getSlot(0).mayPlace(ItemJarFilled.stack(ItemJarFilled.META_WARDED)),
                "an empty jar is refused (no aspects)");
        helper.assertTrue(!menu.getSlot(0).mayPlace(otherAspectJar(4)),
                "a jar without ENERGY is refused");
        helper.assertTrue(!menu.getSlot(0).mayPlace(new ItemStack(Items.DIRT)),
                "a non-jar item is refused");
        helper.assertTrue(!menu.getSlot(0).mayPlace(harness()),
                "a harness is refused — the slot takes jars only");
        helper.succeed();
    }

    /** The carrier-slot fence, the shift-click legs, the writeback and the close rule. */
    @GameTest(template = "empty")
    public static void hoverHarnessCarrierFenceAndWriteback(final GameTestHelper helper) {
        final Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.getInventory().items.set(0, harness());
        final ItemStack harness = player.getInventory().items.get(0);
        Hover.setJar(harness, potentiaJar(8));

        final HoverHarnessMenu menu = new HoverHarnessMenu(1, player.getInventory());
        final int carrier = menu.carrierSlotIndex();
        helper.assertTrue(carrier == 28,
                "the harness is hotbar slot 0, i.e. container slot currentItem + 28 — the original's"
                        + " blockSlot (ContainerHoverHarness.java:29)");

        // The fence. One predicate covers the original's two guards: 1.21.1's
        // AbstractContainerMenu#clicked gates pick-up, QUICK_MOVE (shift-click)
        // and SWAP (number-key) on Slot#mayPickup; the original's guard is
        // unconditional (transferStackInSlot :56-58, slotClick :84-86).
        helper.assertTrue(!menu.getSlot(carrier).mayPickup(player),
                "the slot carrying the harness refuses the cursor");
        helper.assertTrue(menu.getSlot(carrier + 1).mayPickup(player),
                "the neighbouring hotbar slot stays draggable — the fence is one slot, not the row");
        helper.assertTrue(menu.getSlot(1).mayPickup(player),
                "the player grid stays draggable");
        helper.assertTrue(menu.quickMoveStack(player, carrier).isEmpty(),
                "shift-clicking the carrier slot moves nothing (transferStackInSlot returns null"
                        + " for blockSlot)");
        helper.assertTrue(ItemStack.isSameItem(harness, player.getInventory().items.get(0)),
                "and the harness is still in the slot afterwards");

        // transferStackInSlot's first leg (lines 64-66): the jar slot merges
        // into the player region — the original's mergeItemStack(..., 1, size,
        // true, 64).
        final ItemStack movedOut = menu.quickMoveStack(player, HoverHarnessMenu.HARNESS_SLOT);
        helper.assertTrue(!movedOut.isEmpty() && movedOut.getItem() instanceof ItemJarFilled,
                "the jar shift-clicks out of the harness slot into the player region");
        helper.assertTrue(menu.getSlot(HoverHarnessMenu.HARNESS_SLOT).getItem().isEmpty(),
                "and leaves the jar slot empty");
        helper.assertTrue(contains(player.getInventory().items, potentiaJar(8)),
                "the jar lands in the player inventory");

        // The player-side leg (line 68): the validator gates the merge into the
        // jar slot, so a stick shift-clicked in this window moves NOTHING — the
        // original returned null without touching the slot.
        player.getInventory().items.set(1, new ItemStack(Items.STICK));
        final int stickContainer = HoverHarnessMenu.PLAYER_HOTBAR_START + 1;
        helper.assertTrue(menu.quickMoveStack(player, stickContainer).isEmpty(),
                "a stick shift-clicked in the harness window moves nothing — func_94041_b refuses it"
                        + " (ContainerHoverHarness.java:68)");
        helper.assertTrue(ItemStack.isSameItem(new ItemStack(Items.STICK),
                player.getInventory().items.get(1)),
                "and the stick is still in its slot");

        // A valid jar shift-clicks INTO the jar slot (the validator passes).
        player.getInventory().items.set(1, potentiaJar(3));
        final ItemStack movedIn = menu.quickMoveStack(player, stickContainer);
        helper.assertTrue(!movedIn.isEmpty(),
                "a potentia jar shift-clicks into the harness slot (the validator accepts it)");
        helper.assertTrue(ItemStack.isSameItem(menu.getSlot(HoverHarnessMenu.HARNESS_SLOT).getItem(),
                potentiaJar(3)),
                "and it lands in the jar slot");

        // onContainerClosed (ContainerHoverHarness.java:104-125): the slot's
        // stack goes back through Hover.setJar, server side only.
        menu.removed(player);
        helper.assertTrue(ItemStack.isSameItem(Hover.getJar(harness), potentiaJar(3)),
                "removed() flushes the jar slot back to the harness stack");

        // GuiHoverHarness.func_146976_a closed the window when that hotbar slot
        // went empty. Here it is the menu's validity (BD-152).
        helper.assertTrue(menu.stillValid(player),
                "the menu is valid while the harness is the stack in its carrier slot");
        player.getInventory().items.set(0, ItemStack.EMPTY);
        helper.assertTrue(!menu.stillValid(player),
                "the menu reports invalid once the harness leaves the slot, which is what"
                        + " ServerPlayer#tickContainer closes the container on");
        helper.succeed();
    }

    /** Right-click opens the menu (the original's {@code openGui(17)}); the server closes it. */
    @GameTest(template = "empty")
    public static void hoverHarnessOpensFromRightClickAndServerClosesIt(final GameTestHelper helper) {
        final ServerPlayer player = connectedMockPlayer(helper, "tc-harness-gui");
        player.getInventory().items.set(0, harness());
        final ItemStack harness = player.getInventory().items.get(0);
        Hover.setJar(harness, potentiaJar(8));

        // ItemHoverHarness.func_77659_a: server side, openGui(player, 17, x, y, z).
        // The position arguments were pure 1.7.10 GUI-channel plumbing —
        // ContainerHoverHarness reads the harness off getCurrentItem()
        // (ContainerHoverHarness.java:28) — so the port needs no payload. The
        // probe drives ItemStack#use(Level, Player, hand) — 1.21.1's public
        // front for the right-click path, which forwards to the item's own use.
        final InteractionResultHolder<ItemStack> used =
                harness.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(used.getResult() == InteractionResult.CONSUME,
                "right-clicking the harness consumes the action (the original opened its GUI), got "
                        + used.getResult());
        helper.assertTrue(player.containerMenu instanceof HoverHarnessMenu,
                "right-click opens the harness menu, got " + player.containerMenu.getClass().getSimpleName());
        final HoverHarnessMenu menu = (HoverHarnessMenu) player.containerMenu;
        helper.assertTrue(menu.carrierSlotIndex() == 28,
                "the opened menu fences the hotbar slot the harness sat in");
        helper.assertTrue(menu.slots.size() == HoverHarnessMenu.SLOT_COUNT,
                "the opened menu is bound to the live player");
        helper.assertTrue(menu.harness() == harness, "the menu holds the harness stack itself");

        // The grid is live: a slot filled here reaches the component only on
        // close, exactly as the original wrote its InventoryHoverHarness back in
        // onContainerClosed.
        menu.getSlot(HoverHarnessMenu.HARNESS_SLOT).set(potentiaJar(2));
        helper.assertTrue(ItemStack.isSameItem(Hover.getJar(harness), potentiaJar(8)),
                "an open menu keeps its jar to itself — the component is not rewritten per slot");

        // The close rule, seen from the server: the harness leaves the slot,
        // stillValid reports false, the container closes and the writeback lands.
        player.getInventory().items.set(0, ItemStack.EMPTY);
        helper.assertTrue(!menu.stillValid(player),
                "the menu goes invalid the tick the harness leaves the hotbar slot");
        player.closeContainer();
        helper.assertTrue(player.containerMenu == player.inventoryMenu,
                "and the server-side close returns the player to their own inventory");
        helper.assertTrue(ItemStack.isSameItem(Hover.getJar(harness), potentiaJar(2)),
                "the close wrote the jar back to the harness (BD-152: no window outlives its stack)");
        helper.succeed();
    }

    /** A Thaumostatic Harness stack (the item t_cbf098b3 registered). */
    private static ItemStack harness() {
        return new ItemStack(CatalogArmor.ITEM_HOVER_HARNESS.get());
    }

    /** A warded jar holding {@code amount} potentia (the ENERGY aspect). */
    private static ItemStack potentiaJar(final int amount) {
        final ItemStack jar = ItemJarFilled.stack(ItemJarFilled.META_WARDED);
        jar.set(ModDataComponents.ESSENTIA_CONTAINER.get(),
                EssentiaContainer.of(Aspect.getAspect("potentia"), amount));
        return jar;
    }

    /** A warded jar holding a non-ENERGY aspect (terra). */
    private static ItemStack otherAspectJar(final int amount) {
        final ItemStack jar = ItemJarFilled.stack(ItemJarFilled.META_WARDED);
        jar.set(ModDataComponents.ESSENTIA_CONTAINER.get(),
                EssentiaContainer.of(Aspect.getAspect("terra"), amount));
        return jar;
    }

    /** True if the list holds a matching stack. */
    private static boolean contains(final List<ItemStack> items, final ItemStack want) {
        for (final ItemStack stack : items) {
            if (ItemStack.isSameItem(stack, want)) {
                return true;
            }
        }
        return false;
    }

    /**
     * A {@link ServerPlayer} with a packet-collecting connection: opening a
     * menu sends {@code ClientboundOpenScreenPacket} plus the full slot state,
     * so {@code openMenu} needs a {@code connection}, which
     * {@code makeMockPlayer} does not provide. The same shape as
     * {@code FocusPouchMenuGameTest.connectedMockPlayer} — packets are queued
     * on an {@link EmbeddedChannel}, never written.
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
        player.connection = new ServerGamePacketListenerImpl(server, connection, player, cookie);
        return player;
    }
}