package com.jonnyutah12.thaumcraftclassic.menus;

import com.jonnyutah12.thaumcraftclassic.client.ContainerLayout;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogFurniture;
import com.jonnyutah12.thaumcraftclassic.tiles.TileChestHungry;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * The hungry chest window (content-mapping.csv {@code thaumcraft:gui_chest_hungry},
 * original {@code RefGui.GUI_CHEST_HUNGRY} = gui_id 11, TC-M7-04 / t_6ee4182f).
 *
 * <h2>What the original was</h2>
 * The original shipped <em>no</em> hungry-chest GUI class: {@code RefGui.GUI_CHEST_HUNGRY}
 * ({@code RefGui.java:12}) is defined but never dispatched, and the block opened the
 * window through vanilla's generic inventory open —
 * {@code par5EntityPlayer.func_71007_a((IInventory)var10)}
 * ({@code reference/decompiled/thaumcraft/thaumcraft/common/blocks/BlockChestHungry.java:153})
 * — which draws the vanilla 27-slot chest window over the tile's live
 * {@code IInventory}: three rows of nine at {@code (8 + col*18, 18 + row*18)}, the
 * standard player grid at {@code (8, 84 + row*18)} and the hotbar at {@code (8, 142)}
 * (the same 1.7.10 chest geometry {@code ContainerLayout}'s measured {@code generic_54}
 * blit arithmetic pins: "a 3-row chest blits it at {@code rows*18 + 17 = 71} and its
 * first player row is at {@code 84}"). The window title was the tile's hardcoded
 * {@code "Hungry Chest"} ({@code TileChestHungry.java:59-61}), and the close rule was
 * the tile's own {@code func_70300_a} ({@code TileChestHungry.java:97-100}): the block
 * entity must still stand at its position and the player must be within
 * {@code distanceToSqr <= 64.0}. Shift-click was the vanilla chest container's two
 * legs: chest slot merges into the player region, player slot merges into the chest.
 *
 * <h2>Port shape</h2>
 * The fleet contract (BD-171) mints a dedicated menu type for every gui row, so this
 * is the vanilla chest window as {@code thaumcraft:gui_chest_hungry}: the menu binds
 * the tile's live 27 slots (no seed-on-open / flush-back-on-close — the chest's
 * contents persist in the tile, TC-M6-04d, and the original's container wrote through
 * to the same {@code IInventory} live), reproduces the vanilla two shift-click legs
 * in {@link #quickMoveStack}, and delegates {@link #stillValid(Player)} to the tile's
 * landed {@code MenuProvider#stillValid} — the original's {@code func_70300_a} rule,
 * which {@code ServerPlayer#tickContainer} turns into a server-authoritative close.
 * The slot geometry uses the fleet's {@link ContainerLayout} constants so the layout
 * pin and the screen share one source of truth.
 */
public class ChestHungryMenu extends AbstractContainerMenu {

    /** The tile's 27 storage slots ({@code TileChestHungry.func_70302_i_} = 27). */
    public static final int CHEST_SLOTS = 27;

    /** The chest region's rows (27 slots / 9 columns). */
    public static final int CHEST_ROWS = CHEST_SLOTS / ContainerLayout.GRID_COLUMNS;

    /** First container slot of the player's 27-slot main inventory. */
    public static final int PLAYER_INV_START = CHEST_SLOTS;

    /** Total container slots: 27 chest + 27 player + 9 hotbar. */
    public static final int SLOT_COUNT = CHEST_SLOTS + 36;

    /** The live tile the window reads and writes — the original opened the tile directly. */
    private final TileChestHungry chest;

    public ChestHungryMenu(final int id, final Inventory playerInventory, final TileChestHungry chest) {
        super(CatalogFurniture.MENU_CHEST_HUNGRY.get(), id);
        this.chest = chest;
        // The lid counter: the original's generic open built a vanilla
        // ContainerChest, whose constructor called IInventory.openInventory()
        // (the tile's numUsingPlayers++, TileChestHungry.java) and whose
        // onContainerClosed called closeInventory(). 1.21.1's ChestMenu
        // reproduces that contract through WorldlyContainer#startOpen /
        // stopOpen; this menu binds the tile directly, so it carries the
        // same pair.
        this.chest.startOpen(playerInventory.player);

        // The vanilla chest region: three rows of nine at (8 + col*18, 18 + row*18)
        // — the platform's own ChestMenu binds the identical formula
        // (ChestMenu.java:58-60), and it is what the original's generic open drew.
        for (int row = 0; row < CHEST_ROWS; row++) {
            for (int col = 0; col < ContainerLayout.GRID_COLUMNS; col++) {
                this.addSlot(new Slot(chest, col + row * ContainerLayout.GRID_COLUMNS,
                        ContainerLayout.CHEST_SLOT_X_ORIGIN + col * ContainerLayout.SLOT_FRAME,
                        ContainerLayout.CHEST_SLOT_Y_ORIGIN + row * ContainerLayout.SLOT_FRAME));
            }
        }

        // The standard player grid at (8, 84 + row*18) and the hotbar at (8, 142)
        // — the original's 1.7.10 chest geometry (ContainerLayout.PLAYER_GRID_TOP /
        // PLAYER_HOTBAR_TOP; 1.21.1's own ChestMenu sits 1 px lower at 85/143, the
        // port keeps the original's measured numbers like every GUI card here).
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < ContainerLayout.GRID_COLUMNS; col++) {
                this.addSlot(new Slot(playerInventory,
                        col + row * ContainerLayout.GRID_COLUMNS + ContainerLayout.GRID_COLUMNS,
                        ContainerLayout.CHEST_SLOT_X_ORIGIN + col * ContainerLayout.SLOT_FRAME,
                        ContainerLayout.PLAYER_GRID_TOP + row * ContainerLayout.SLOT_FRAME));
            }
        }
        for (int col = 0; col < ContainerLayout.GRID_COLUMNS; col++) {
            this.addSlot(new Slot(playerInventory, col,
                    ContainerLayout.CHEST_SLOT_X_ORIGIN + col * ContainerLayout.SLOT_FRAME,
                    ContainerLayout.PLAYER_HOTBAR_TOP));
        }
    }

    /** The tile this window reads and writes. */
    public TileChestHungry chest() {
        return this.chest;
    }

    /**
     * The vanilla chest container's two shift-click legs, which the original got
     * for free from its generic open: a chest slot merges into the player region
     * (bottom-up search, the vanilla {@code mergeItemStack(27, size, true)}), a
     * player slot merges into the chest region (top-down, {@code mergeItemStack(0,
     * 27, false)}). The tile accepts every item ({@code func_94041_b} returns true,
     * {@code TileChestHungry.java:181-183}), so no leg is filtered.
     */
    @Override
    public ItemStack quickMoveStack(final Player playerMoving, final int index) {
        ItemStack result = ItemStack.EMPTY;
        final Slot slot = this.slots.get(index);
        if (slot.hasItem()) {
            final ItemStack stack = slot.getItem();
            result = stack.copy();
            if (index < CHEST_SLOTS) {
                if (!this.moveItemStackTo(stack, CHEST_SLOTS, SLOT_COUNT, true)) {
                    return ItemStack.EMPTY;
                }
            } else if (!this.moveItemStackTo(stack, 0, CHEST_SLOTS, false)) {
                return ItemStack.EMPTY;
            }
            if (stack.isEmpty()) {
                slot.set(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }
        return result;
    }

    /**
     * The original's close rule was the tile's own {@code func_70300_a}
     * ({@code TileChestHungry.java:97-100}): the block entity must still be the one
     * at its position and the player within {@code distanceToSqr <= 64.0}. The
     * landed tile carries that rule as its {@code MenuProvider#stillValid}; the
     * menu delegates to it so {@code ServerPlayer#tickContainer} closes the window
     * on the tick the player walks away or the chest is broken.
     */
    @Override
    public boolean stillValid(final Player player) {
        return this.chest.stillValid(player);
    }

    /** Close runs stopOpen - the original's closeInventory, unwinding the lid counter. */
    @Override
    public void removed(final Player player) {
        super.removed(player);
        this.chest.stopOpen(player);
    }
}
