package com.jonnyutah12.thaumcraftclassic.menus;

import com.jonnyutah12.thaumcraftclassic.client.ContainerLayout;
import com.jonnyutah12.thaumcraftclassic.items.armor.Hover;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogArmor;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * The hover harness window (content-mapping.csv {@code thaumcraft:gui_hover_harness},
 * original gui_id 17 / {@code ContainerHoverHarness} + {@code InventoryHoverHarness},
 * TC-M7-04-m3-c / t_ce3cc5ea).
 *
 * <h2>What the original was</h2>
 * One jar slot at {@code (80, 32)} ({@code ContainerHoverHarness.java:30},
 * {@code new Slot(this.input, 0, 80, 32)}) over the crate's standard player grid —
 * rows at {@code (8 + j*18, 84 + i*18)} and the hotbar at {@code (8 + i*18, 142)}
 * ({@code bindPlayerInventory}, lines 43-53) — on the 1.7.10 {@code GuiContainer}
 * default panel, which {@code GuiHoverHarness} never overrode. Its {@code input} was
 * a live one-slot {@code InventoryHoverHarness} ({@code new ItemStack[1]},
 * {@code InventoryHoverHarness.java:12}, {@code :63-65}) seeded from the held
 * harness's {@code "jar"} NBT when the container opened (lines 32-38, server side)
 * and written back on close ({@code onContainerClosed}, lines 104-125, server
 * side): the slot's stack serialized onto the armor stack's {@code "jar"} tag, an
 * empty slot writing an empty compound. Every write into the slot passed the
 * validator {@code func_94041_b} ({@code InventoryHoverHarness.java:71-80}): a
 * non-empty {@code ItemJarFilled} whose aspect list is non-empty and carries at
 * least one ENERGY — the port's {@link Hover#acceptsJar(ItemStack)}
 * ({@code ContainerHoverHarness.java:98-102} gates {@code putStackInSlot} with
 * the same predicate). The hotbar slot carrying the harness was fenced:
 * {@code blockSlot = currentItem + 28} (line 29), and both {@code transferStackInSlot}
 * (lines 55-57) and {@code slotClick} (lines 83-85) returned null for it.
 * Shift-click legs (lines 64-70): the jar slot merges into the player region with
 * a 64 cap; a player slot merges into the jar slot ONLY when the validator passes,
 * with a 1 cap — a non-jar shift-clicked in this window moves nothing at all.
 *
 * <h2>Port shape</h2>
 * <ul>
 *   <li>The jar slot is a {@link SimpleContainer} seeded from
 *       {@link Hover#getJar(ItemStack)} (the {@code thaumcraft:harness_jar}
 *       component, the port of the original's {@code "jar"} NBT) and flushed back
 *       through {@link Hover#setJar(ItemStack, ItemStack)} in
 *       {@link #removed(Player)} — the original's open-seed / close-writeback
 *       pair, server-only like both original halves ({@code :32}, {@code :105}).
 *       The seed is unconditional where the original gated on
 *       {@code !world.isRemote}: the component is network-synchronized
 *       ({@code ModDataComponents.HARNESS_JAR}), so the client's copy of the
 *       harness carries the jar too and both sides seed identically — the same
 *       resolution {@code FocusPouchMenu} took for the pouch's synced component.</li>
 *   <li>The jar-only filter is {@link Hover#acceptsJar(ItemStack)} on
 *       {@link Slot#mayPlace}, the original's {@code func_94041_b}.</li>
 *   <li>The carrier-slot fence is one {@link Slot#mayPickup(Player)} override on
 *       the hotbar slot carrying the harness (the original's {@code blockSlot},
 *       {@code currentItem + 28}). 1.21.1 gates the whole click surface on that
 *       predicate — {@code AbstractContainerMenu#clicked} consults it on the
 *       pick-up, shift-click ({@code QUICK_MOVE}) and number-key ({@code SWAP})
 *       branches — so the original's two guards ({@code slotClick}'s early return
 *       and {@code transferStackInSlot}'s early return) collapse onto one method,
 *       and {@link #quickMoveStack} keeps the original's explicit early return as
 *       well.</li>
 *   <li>The original closed the GUI from its <em>client</em> draw method
 *       ({@code GuiHoverHarness.func_146976_a}, lines 35-45: when the carrier
 *       hotbar slot went empty the player's window closed). A 1.21.1 screen gets
 *       no such hook, so the same rule is {@link #stillValid(Player)}: the menu is
 *       valid while the harness is still the stack in its carrier slot, and
 *       {@code ServerPlayer#tickContainer} closes the container on the tick that
 *       reports it false — server-authoritative, and observable in a game test
 *       (BD-152, the same seam BD-53 recorded for the focus pouch).</li>
 * </ul>
 *
 * <p>The original's close handler carried one more branch — when the player's
 * current item was still the harness stack, the harness was re-seated
 * ({@code ContainerHoverHarness.java:115-121}). It is unreachable here by
 * construction: the carrier fence keeps the harness in its slot for as long as
 * the window is open, and {@link #stillValid} closes the window the tick it
 * leaves, so there is no state in which the writeback needs to re-seat it. The
 * original's post-writeback {@code InventoryPlayer} refresh (line 123) has no
 * counterpart either: 1.21.1 syncs slot state on the container-close path.</p>
 */
public class HoverHarnessMenu extends AbstractContainerMenu {

    /** The original's one harness slot ({@code InventoryHoverHarness.java:12}). */
    public static final int HARNESS_SLOTS = Hover.SLOT_COUNT;

    /** The harness slot's container index ({@code ContainerHoverHarness.java:30}). */
    public static final int HARNESS_SLOT = Hover.SLOT_INDEX;

    /** First container slot of the player's 27-slot main inventory. */
    public static final int PLAYER_INV_START = HARNESS_SLOTS;

    /** First container slot of the player hotbar (the original's {@code +28}). */
    public static final int PLAYER_HOTBAR_START = HARNESS_SLOTS + 27;

    /** Total container slots: 1 harness + 27 player + 9 hotbar. */
    public static final int SLOT_COUNT = HARNESS_SLOTS + 36;

    /** The harness stack this menu was opened from (the original's {@code armor}). */
    private final ItemStack harness;

    /** Hotbar index carrying the harness (the original's {@code InventoryPlayer.currentItem}). */
    private final int carrierHotbarSlot;

    /** The container slot that carries the harness (the original's {@code blockSlot}). */
    private final int carrierSlotIndex;

    /** The live one-slot grid, the original's {@code InventoryHoverHarness}. */
    private final SimpleContainer input = new SimpleContainer(HARNESS_SLOTS);

    public HoverHarnessMenu(final int id, final Inventory playerInventory) {
        super(CatalogArmor.GUI_HOVER_HARNESS.get(), id);
        this.harness = playerInventory.getSelected();
        this.carrierHotbarSlot = playerInventory.selected;
        this.carrierSlotIndex = PLAYER_HOTBAR_START + this.carrierHotbarSlot;

        // Original lines 30-38: the jar slot first — index 0 at (80, 32) —
        // seeded from the harness's stored jar (the original's "jar" NBT; the
        // port's thaumcraft:harness_jar component), then the player grid.
        this.addSlot(new SlotHoverHarness(this.input, HARNESS_SLOT,
                ContainerLayout.HARNESS_JAR_X, ContainerLayout.HARNESS_JAR_Y));
        this.input.setItem(HARNESS_SLOT, Hover.getJar(this.harness).copy());
        bindPlayerInventory(playerInventory);
    }

    /**
     * Original {@code bindPlayerInventory} (lines 43-53): the crate's standard
     * player grid — rows at {@code 84 + row*18}, hotbar at {@code 142} — because
     * the harness keeps the 1.7.10 default panel ({@code GuiHoverHarness}
     * overrides no size). The slot that carries the harness is fenced from the
     * cursor.
     */
    private void bindPlayerInventory(final Inventory inventoryPlayer) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(inventoryPlayer, col + row * 9 + 9,
                        8 + col * 18, ContainerLayout.PLAYER_GRID_TOP + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            final int index = PLAYER_HOTBAR_START + col;
            if (index == this.carrierSlotIndex) {
                this.addSlot(new SlotCarrierFenced(inventoryPlayer, col, 8 + col * 18,
                        ContainerLayout.PLAYER_HOTBAR_TOP));
            } else {
                this.addSlot(new Slot(inventoryPlayer, col, 8 + col * 18,
                        ContainerLayout.PLAYER_HOTBAR_TOP));
            }
        }
    }

    /** The stack the menu was opened from. */
    public ItemStack harness() {
        return this.harness;
    }

    /** The hotbar index the harness sat in when the menu opened (original {@code currentItem}). */
    public int carrierHotbarSlot() {
        return this.carrierHotbarSlot;
    }

    /** The container slot that carries the harness (original {@code blockSlot}). */
    public int carrierSlotIndex() {
        return this.carrierSlotIndex;
    }

    /**
     * Original {@code transferStackInSlot} (lines 55-81): the carrier slot is
     * refused outright; the jar slot merges into the player region (the
     * original's 64 cap, line 65) and a player slot merges into the jar slot
     * ONLY when the validator passes (the original's {@code func_94041_b} gate,
     * line 68, with its 1 cap) — so a stick shift-clicked in this window moves
     * nothing at all, exactly as the original's null return left it.
     */
    @Override
    public ItemStack quickMoveStack(final Player playerMoving, final int index) {
        if (index == this.carrierSlotIndex) {
            // The original returns null for blockSlot before touching any slot.
            return ItemStack.EMPTY;
        }
        final Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        final ItemStack stack = slot.getItem();
        final ItemStack copy = stack.copy();
        if (index == HARNESS_SLOT) {
            // Line 64-66: the jar must still validate, then merges into the
            // player region (the original's mergeItemStack(..., 1, size, true, 64)).
            if (!Hover.acceptsJar(stack)
                    || !this.moveItemStackTo(stack, PLAYER_INV_START, SLOT_COUNT, true)) {
                return ItemStack.EMPTY;
            }
        } else {
            // Line 68: the validator gates the merge into the jar slot (the
            // original's mergeItemStack(..., 0, 1, false, 1)); a non-jar refuses.
            if (!Hover.acceptsJar(stack)
                    || !this.moveItemStackTo(stack, HARNESS_SLOT, HARNESS_SLOT + 1, false)) {
                return ItemStack.EMPTY;
            }
        }
        if (stack.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return copy;
    }

    /**
     * Original {@code onContainerClosed} (lines 104-125): the slot's stack is
     * written back to the harness stack, server side only — the original's
     * {@code armor.setTagInfo("jar", ...)} / empty-compound pair, on the
     * {@code thaumcraft:harness_jar} component. {@link Hover#setJar} removes the
     * component for an empty slot, which every reader (fuel, validator, drain)
     * already treats as "no jar", exactly as the original's empty compound was.
     */
    @Override
    public void removed(final Player playerLeaving) {
        super.removed(playerLeaving);
        if (!playerLeaving.level().isClientSide && !this.harness.isEmpty()) {
            Hover.setJar(this.harness, this.slots.get(HARNESS_SLOT).getItem());
        }
    }

    /**
     * The original closed its GUI from the client draw method the moment the
     * carrier hotbar slot went empty ({@code GuiHoverHarness.func_146976_a},
     * lines 35-45). Here the same rule is the menu's own validity, which
     * {@code ServerPlayer#tickContainer} turns into a close on the tick it
     * reports false (BD-152; the seam BD-53 recorded for the focus pouch).
     */
    @Override
    public boolean stillValid(final Player playerCheck) {
        if (this.harness.isEmpty()) {
            return false;
        }
        final ItemStack carried = playerCheck.getInventory().items.get(this.carrierHotbarSlot);
        return ItemStack.isSameItem(this.harness, carried);
    }

    /**
     * A harness slot: jar-only, the original's {@code InventoryHoverHarness.func_94041_b}
     * ({@code InventoryHoverHarness.java:71-80}) via {@link Hover#acceptsJar} —
     * the same predicate {@code ContainerHoverHarness.func_75141_a}
     * ({@code :98-102}) gated raw writes with.
     */
    private static final class SlotHoverHarness extends Slot {

        SlotHoverHarness(final SimpleContainer container, final int index, final int x, final int y) {
            super(container, index, x, y);
        }

        @Override
        public boolean mayPlace(final ItemStack stack) {
            return Hover.acceptsJar(stack);
        }
    }

    /**
     * The hotbar slot carrying the harness: the original's two guards —
     * {@code transferStackInSlot}'s early return ({@code ContainerHoverHarness.java:56-58})
     * and {@code slotClick}'s early return ({@code :84-86}) — as 1.21.1's one
     * pickup predicate. {@code AbstractContainerMenu#clicked} gates the pick-up,
     * {@code QUICK_MOVE} (shift-click) and {@code SWAP} (number-key) branches on
     * {@link Slot#mayPickup(Player)}, so the harness cannot leave the slot while
     * its own GUI is open, whichever way the player reaches for it. The original's
     * fence is unconditional (no predicate behind it), so this is {@code false}
     * outright.
     */
    private static final class SlotCarrierFenced extends Slot {

        SlotCarrierFenced(final Inventory inventory, final int index, final int x, final int y) {
            super(inventory, index, x, y);
        }

        @Override
        public boolean mayPickup(final Player playerReaching) {
            return false;
        }
    }
}