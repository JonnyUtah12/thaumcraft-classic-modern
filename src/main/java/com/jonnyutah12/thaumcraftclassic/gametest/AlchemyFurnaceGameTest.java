package com.jonnyutah12.thaumcraftclassic.gametest;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import com.jonnyutah12.thaumcraftclassic.blocks.BlockStoneDevice;
import com.jonnyutah12.thaumcraftclassic.menus.AlchemyFurnaceMenu;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogDevices;
import com.jonnyutah12.thaumcraftclassic.tiles.TileAlchemyFurnace;
import com.jonnyutah12.thaumcraftclassic.tiles.TileBellows;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

/**
 * Card t_b60333c9 (BD-58): the stone alchemical furnace — the producer tile of
 * {@code blockstonedevice} variant 0 — and its two independently published lit
 * appearances.
 *
 * <p>The original gated the lit sprites from live tile data inside its render
 * hook ({@code BlockStoneDevice.java:152-176}): the top face answered
 * {@code al_furnace_top_filled} while {@code TileAlchemyFurnace.vis > 0}
 * ({@code :156-162}) and the horizontal faces answered
 * {@code al_furnace_front_on} while {@code isBurning()} ({@code :166-170}),
 * with light 12 while burning ({@code :214-226}). The port publishes each
 * condition as its own block state property — {@code burning} and
 * {@code filled} — and the shipped blockstate names a model per combination
 * (the JSON side is gated by BlockStateCoverageGameTest's dynamic-appearance
 * probe; what is proved here is that the <em>values</em> follow the tile, the
 * light follows the fire, and the smelt cycle that fills the tank runs the
 * original's rules).</p>
 */
@GameTestHolder(ThaumcraftClassic.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AlchemyFurnaceGameTest {

    private AlchemyFurnaceGameTest() {
    }

    private static BlockPos at(final GameTestHelper helper, final int x, final int y, final int z) {
        return helper.absolutePos(new BlockPos(x, y, z));
    }

    private static TileAlchemyFurnace placeFurnace(final GameTestHelper helper, final int x,
                                                   final int y, final int z) {
        final BlockPos pos = at(helper, x, y, z);
        helper.setBlock(x, y, z, CatalogDevices.BLOCK_STONE_DEVICE.get()
                .withVariant(BlockStoneDevice.VARIANT_ALCHEMY_FURNACE));
        final BlockEntity be = helper.getLevel().getBlockEntity(pos);
        helper.assertTrue(be instanceof TileAlchemyFurnace,
                "blockstonedevice v0 must place the alchemical furnace tile, got " + be);
        return (TileAlchemyFurnace) be;
    }

    private static BlockState stateAt(final GameTestHelper helper, final BlockPos pos) {
        return helper.getLevel().getBlockState(pos);
    }

    /**
     * The burn publishes {@code burning=true} and the light follows the fire:
     * the original's {@code getLightValue} gave meta 0 a 12 while burning
     * ({@code BlockStoneDevice.java:214-226}).
     */
    @GameTest(template = "empty_24")
    public static void theFirePublishesTheLitFrontAndTheLight(final GameTestHelper helper) {
        final BlockPos pos = at(helper, 2, 1, 1);
        final TileAlchemyFurnace tile = placeFurnace(helper, 2, 1, 1);
        helper.assertTrue(!stateAt(helper, pos).getValue(BlockStoneDevice.BURNING),
                "a cold furnace sits unlit (burning=false, the al_furnace_front_off model)");
        helper.assertTrue(stateAt(helper, pos).getLightEmission() == 0,
                "a cold stone furnace gives no light");

        // Coal (vanilla furnace fuel table: 1600 ticks) + dirt (terra 2 — the
        // port's essentia data, data/thaumcraft/essentia/tags.json).
        tile.setItem(TileAlchemyFurnace.SLOT_FUEL, new ItemStack(Items.COAL));
        tile.setItem(TileAlchemyFurnace.SLOT_INPUT, new ItemStack(Items.DIRT));
        tile.serverTick();

        helper.assertTrue(tile.isBurning(), "the fuel lit while something could smelt");
        helper.assertTrue(stateAt(helper, pos).getValue(BlockStoneDevice.BURNING),
                "the burn must publish burning=true so the blockstate picks al_furnace_front_on");
        helper.assertTrue(stateAt(helper, pos).getLightEmission() == 12,
                "the light follows the fire: 12 while burning (BlockStoneDevice.java:214-226), got "
                        + stateAt(helper, pos).getLightEmission());
        helper.assertTrue(helper.getLevel().getBlockEntity(pos) == tile,
                "publishing the state must keep the block entity (its inventory and tank)");
        helper.assertTrue(!stateAt(helper, pos).getValue(BlockStoneDevice.FILLED),
                "the fire alone must not light the top — the original gated the two sprites "
                        + "independently (BlockStoneDevice.java:152-176)");
        helper.succeed();
    }

    /**
     * The smelt cycle: dirt (terra 2) costs 20 ticks at zero bellows
     * (original {@code canSmelt}: {@code (int)(vs * 10 * (1.0F - 0.125F *
     * bellows))}, {@code TileAlchemyFurnace.java:302-323}), consumes the
     * input, fills the tank, and the filled tank publishes {@code filled=true}
     * — the top face's {@code al_furnace_top_filled} gate ({@code :156-162}).
     */
    @GameTest(template = "empty_24")
    public static void theSmeltFillsTheTankAndPublishesTheFilledTop(final GameTestHelper helper) {
        final BlockPos pos = at(helper, 2, 1, 1);
        final TileAlchemyFurnace tile = placeFurnace(helper, 2, 1, 1);
        tile.setItem(TileAlchemyFurnace.SLOT_FUEL, new ItemStack(Items.COAL));
        tile.setItem(TileAlchemyFurnace.SLOT_INPUT, new ItemStack(Items.DIRT));

        tile.serverTick(); // lights
        helper.assertTrue(tile.smeltTime == 20,
                "dirt carries terra 2: the original's formula gives (int)(2*10*1.0) = 20 ticks, got "
                        + tile.smeltTime);
        for (int i = 0; i < 20; i++) {
            tile.serverTick();
        }

        helper.assertTrue(tile.vis == 2,
                "the smelted input's essentia (terra 2) is in the tank, vis=" + tile.vis);
        helper.assertTrue(tile.aspects.visSize() == 2, "the tank's aspects match the cached vis");
        helper.assertTrue(tile.getItem(TileAlchemyFurnace.SLOT_INPUT).isEmpty(),
                "smelting consumed the input (TileAlchemyFurnace.java:327-340)");
        helper.assertTrue(stateAt(helper, pos).getValue(BlockStoneDevice.FILLED),
                "vis > 0 must publish filled=true so the top picks al_furnace_top_filled");
        helper.assertTrue(stateAt(helper, pos).getValue(BlockStoneDevice.BURNING),
                "the fire is still burning — both lit states are on at once");
        helper.succeed();
    }

    /**
     * The two lit states are independent: with the tank full and the fire out,
     * {@code filled} stays published and {@code burning} clears — the original
     * answered {@code iconFurnace[4]} on the top from {@code vis} alone, no
     * matter the fire ({@code BlockStoneDevice.java:156-162}).
     */
    @GameTest(template = "empty_24")
    public static void theLitFrontAndTheFilledTopAreIndependent(final GameTestHelper helper) {
        final BlockPos pos = at(helper, 2, 1, 1);
        final TileAlchemyFurnace tile = placeFurnace(helper, 2, 1, 1);
        tile.setItem(TileAlchemyFurnace.SLOT_FUEL, new ItemStack(Items.COAL));
        tile.setItem(TileAlchemyFurnace.SLOT_INPUT, new ItemStack(Items.DIRT));
        for (int i = 0; i < 21; i++) {
            tile.serverTick(); // light + one full smelt
        }
        helper.assertTrue(tile.vis > 0 && tile.isBurning(), "both lit states are on");

        // Burn the fire out: no fuel left, burn clock cleared.
        tile.setItem(TileAlchemyFurnace.SLOT_FUEL, ItemStack.EMPTY);
        tile.furnaceBurnTime = 1;
        tile.serverTick(); // decrements to 0, cannot relight without fuel
        tile.serverTick();

        helper.assertTrue(!tile.isBurning(), "the fire is out");
        helper.assertTrue(!stateAt(helper, pos).getValue(BlockStoneDevice.BURNING),
                "the front goes back to al_furnace_front_off");
        helper.assertTrue(stateAt(helper, pos).getLightEmission() == 0,
                "the light goes with the fire");
        helper.assertTrue(stateAt(helper, pos).getValue(BlockStoneDevice.FILLED),
                "the tank still holds vis — the top stays al_furnace_top_filled");
        helper.succeed();
    }

    /**
     * A bellows facing the furnace cuts the cook: the original's
     * {@code (1.0F - 0.125F * bellows)} factor ({@code TileAlchemyFurnace.java:302-323})
     * with one bellows gives dirt {@code (int)(2*10*0.875)} = 17 ticks.
     */
    @GameTest(template = "empty_24")
    public static void aBellowsFacingTheFurnaceCutsTheCookTime(final GameTestHelper helper) {
        final TileAlchemyFurnace tile = placeFurnace(helper, 2, 1, 1);
        // Bellows east of the furnace, facing back at it (the original's
        // TileBellows.getBellows counts only bellows whose orientation points
        // at the furnace and that are unpowered).
        helper.setBlock(3, 1, 1, CatalogDevices.BLOCK_WOODEN_DEVICE.get()
                .withVariant(0)); // wooden device meta 0: the bellows
        final BlockEntity bellowsBe = helper.getLevel().getBlockEntity(at(helper, 3, 1, 1));
        helper.assertTrue(bellowsBe instanceof TileBellows, "wooden device v0 is the bellows");
        ((TileBellows) bellowsBe).orientation = Direction.WEST;

        tile.setItem(TileAlchemyFurnace.SLOT_FUEL, new ItemStack(Items.COAL));
        tile.setItem(TileAlchemyFurnace.SLOT_INPUT, new ItemStack(Items.DIRT));
        tile.serverTick();
        helper.assertTrue(tile.bellows == 1, "the furnace counts the one bellows facing it");
        helper.assertTrue(tile.smeltTime == 17,
                "one bellows: (int)(2*10*0.875) = 17 ticks, got " + tile.smeltTime);
        helper.succeed();
    }

    /**
     * The tank cap: the original refused a smelt whose vis would not fit under
     * {@code maxVis = 50} ({@code TileAlchemyFurnace.java:302-323}:
     * {@code vs > maxVis - vis}).
     */
    @GameTest(template = "empty_24")
    public static void theTankRefusesVisOverTheCap(final GameTestHelper helper) {
        final TileAlchemyFurnace tile = placeFurnace(helper, 2, 1, 1);
        tile.setItem(TileAlchemyFurnace.SLOT_INPUT, new ItemStack(Items.DIRT));
        helper.assertTrue(tile.canSmelt(), "an empty tank takes the dirt (terra 2)");
        tile.vis = 49; // one vis of room left; the dirt needs two
        helper.assertTrue(!tile.canSmelt(),
                "vs 2 > maxVis 50 - vis 49: the original refuses (TileAlchemyFurnace.java:311-313)");
        tile.vis = 48;
        helper.assertTrue(tile.canSmelt(), "exactly enough room is enough");
        helper.succeed();
    }

    /**
     * The window seam: the original opened {@code gui_id} 9 on this tile
     * ({@code BlockStoneDevice.func_149727_a}, meta 0). The port's window is
     * the shared {@code gui_alchemy_furnace} menu type, now typed to the
     * furnace view both tiles implement.
     */
    @GameTest(template = "empty_24")
    public static void theWindowOpensOnTheStoneFurnace(final GameTestHelper helper) {
        final BlockPos pos = at(helper, 2, 1, 1);
        final TileAlchemyFurnace tile = placeFurnace(helper, 2, 1, 1);
        final ServerPlayer player = mockPlayer(helper, pos);

        final AlchemyFurnaceMenu menu =
                (AlchemyFurnaceMenu) tile.createMenu(1, player.getInventory(), player);
        helper.assertTrue(menu.slots.size() == 38,
                "2 machine slots + the 36-slot player inventory");
        helper.assertTrue(menu.slots.get(0).mayPlace(new ItemStack(Items.DIRT)),
                "the input slot takes aspect-bearing items (SlotLimitedHasAspects analogue)");
        helper.assertTrue(menu.slots.get(0).mayPlace(new ItemStack(Items.COAL)),
                "coal carries potentia + ignis in the essentia table, so the original's slot "
                        + "accepted it as an input too");
        helper.assertTrue(!menu.slots.get(0).mayPlace(new ItemStack(Items.NETHERITE_INGOT)),
                "netherite has no essentia entry (no 1.7.10 original): the input slot rejects "
                        + "anything without aspects");

        // The original's shift-click branches: fuel lands in the fuel slot,
        // aspect items in the input slot (ContainerAlchemyFurnace func_82846_b).
        player.getInventory().setItem(9, new ItemStack(Items.COAL, 3));
        menu.quickMoveStack(player, 2);
        helper.assertTrue(tile.getItem(TileAlchemyFurnace.SLOT_FUEL).is(Items.COAL),
                "the fuel shift-click filled the fuel slot (the original's move(1,2) branch)");
        player.getInventory().setItem(10, new ItemStack(Items.DIRT, 2));
        menu.quickMoveStack(player, 3);
        helper.assertTrue(tile.getItem(TileAlchemyFurnace.SLOT_INPUT).is(Items.DIRT),
                "the aspect item shift-clicked into the input slot");

        // The cook gauge: data slot 1 is this tile's bellows-accelerated
        // smeltTime (the interface's max-cook answer).
        tile.furnaceCookTime = 7;
        tile.smeltTime = 20;
        helper.assertTrue(menu.getCookTime() == 7 && menu.getMaxCookTime() == 20,
                "data slots 0/1 carry the cook progress and the smelt duration");
        helper.assertTrue(tile.stillValid(player), "the window stays valid next to the furnace");
        helper.succeed();
    }

    /**
     * The fuel rules of the original's {@code canPlaceItem} ({@code :341-352}):
     * the input takes anything with essentia, the fuel slot anything the
     * vanilla furnace table burns.
     */
    @GameTest(template = "empty_24")
    public static void theSlotsTakeWhatTheOriginalAllowed(final GameTestHelper helper) {
        final TileAlchemyFurnace tile = placeFurnace(helper, 2, 1, 1);
        helper.assertTrue(tile.canPlaceItem(TileAlchemyFurnace.SLOT_INPUT, new ItemStack(Items.DIRT)),
                "slot 0 takes an aspect-bearing item");
        helper.assertTrue(tile.canPlaceItem(TileAlchemyFurnace.SLOT_INPUT, new ItemStack(Items.COAL)),
                "slot 0 takes coal too — it carries essentia (potentia + ignis), which is all "
                        + "the original's slot-0 rule asked (TileAlchemyFurnace.java:341-352)");
        helper.assertTrue(!tile.canPlaceItem(TileAlchemyFurnace.SLOT_INPUT,
                        new ItemStack(Items.NETHERITE_INGOT)),
                "slot 0 refuses an item with no essentia");
        helper.assertTrue(tile.canPlaceItem(TileAlchemyFurnace.SLOT_FUEL, new ItemStack(Items.COAL)),
                "slot 1 takes furnace fuel");
        helper.assertTrue(!tile.canPlaceItem(TileAlchemyFurnace.SLOT_FUEL, new ItemStack(Items.DIRT)),
                "slot 1 refuses non-fuel");
        helper.succeed();
    }

    private static ServerPlayer mockPlayer(final GameTestHelper helper, final BlockPos at) {
        final MinecraftServer server = helper.getLevel().getServer();
        final CommonListenerCookie cookie =
                CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "tc-dev-furnace"), false);
        final ServerPlayer player =
                new ServerPlayer(server, helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());
        player.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0.0F, 0.0F);
        return player;
    }
}
