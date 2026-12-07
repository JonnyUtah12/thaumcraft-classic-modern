package com.jonnyutah12.thaumcraftclassic.menus;

import com.jonnyutah12.thaumcraftclassic.aspect.Aspect;
import com.jonnyutah12.thaumcraftclassic.api.foci.FocusUpgrades;
import com.jonnyutah12.thaumcraftclassic.items.foci.ItemFocus;
import com.jonnyutah12.thaumcraftclassic.research.ResearchManager;
import com.jonnyutah12.thaumcraftclassic.sound.ModSounds;
import com.jonnyutah12.thaumcraftclassic.tiles.TileFocalManipulator;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.sounds.SoundSource;

/**
 * Focal manipulator menu (content-mapping.csv {@code thaumcraft:gui_focal_manupulator},
 * gui_id 20; original {@code thaumcraft.common.container.ContainerFocalManipulator}).
 *
 * <p>Slot layout verbatim from ContainerFocalManipulator.java:15-28: the focus
 * slot at (88, 60) restricted to foci (SlotLimitedByClass, :17), the 27-slot
 * player grid at (16 + 18j, 151 + 18i) (:19-23) and the hotbar at
 * (16 + 18i, 209) (:25-27). The craft buttons ride the container's button
 * channel: button = the upgrade id, and a rejected press plays
 * {@code craftfail} at the tile (:30-38). Shift-click rules
 * (:44-80): foci move to the focus slot, grid items to the hotbar, hotbar to
 * the grid, and the focus slot empties into the player inventory.</p>
 *
 * <p>BD-153: the 1.7.10 screen read {@code tile.size/rank/upgrade/aspects}
 * directly; 1.21.1 screens read menus, so the tile state travels in the
 * data slots below — the same values over a channel the platform forces,
 * no new rules.</p>
 */
public class FocalManipulatorMenu extends AbstractContainerMenu {

    /** The fixed primal order the data slots expose (BD-153). */
    public static final String[] PRIMAL_SLOTS = {"aqua", "ignis", "terra", "aer", "ordo", "perditio"};

    private final TileFocalManipulator tile;
    private final int vampbatFlag;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(final int index) {
            if (index == 0) {
                return FocalManipulatorMenu.this.tile.size;
            }
            if (index == 1) {
                return FocalManipulatorMenu.this.tile.rank;
            }
            if (index == 2) {
                return FocalManipulatorMenu.this.tile.upgrade;
            }
            if (index == 3) {
                return FocalManipulatorMenu.this.vampbatFlag;
            }
            final Aspect primal = Aspect.getAspect(PRIMAL_SLOTS[index - 4]);
            return primal == null ? 0 : FocalManipulatorMenu.this.tile.aspects.getAmount(primal);
        }

        @Override
        public void set(final int index, final int value) {
            // The original screen had no write path to these fields; the
            // channel is read-only (the craft path runs through button ids).
        }

        @Override
        public int getCount() {
            return 4 + PRIMAL_SLOTS.length;
        }
    };

    public FocalManipulatorMenu(final int id, final Inventory playerInventory, final TileFocalManipulator tile,
                                final Player player) {
        super(null, id);
        this.tile = tile;
        this.vampbatFlag = TileFocalManipulator.hasResearchAccess(player) ? 1 : 0;
        // Original: new SlotLimitedByClass(ItemFocusBasic.class, tile, 0, 88, 60) (:17).
        this.addSlot(new Slot(tile, 0, 88, 60) {
            @Override
            public boolean mayPlace(final ItemStack stack) {
                return FocalManipulatorMenu.this.tile.canPlaceItem(0, stack);
            }
        });
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 9; j++) {
                this.addSlot(new Slot(playerInventory, j + i * 9 + 9, 16 + j * 18, 151 + i * 18));
            }
        }
        for (int i = 0; i < 9; i++) {
            this.addSlot(new Slot(playerInventory, i, 16 + i * 18, 209));
        }
        addDataSlots(data);
    }

    /**
     * Original {@code onCraftButtonClick} (ContainerFocalManipulator.java:30-38):
     * the button id is the upgrade id; a rejected {@code startCraft} plays
     * {@code craftfail} at the tile, and the method always reports "nothing
     * happened" (the 1.7.10 return value is unused).
     */
    @Override
    public boolean clickMenuButton(final Player player, final int button) {
        if (button >= 0 && !this.tile.startCraft(button, player)) {
            if (!player.level().isClientSide()) {
                player.level().playSound(null, this.tile.getBlockPos().getX(), this.tile.getBlockPos().getY(),
                        this.tile.getBlockPos().getZ(), ModSounds.CRAFTFAIL.get(), SoundSource.BLOCKS, 0.33F, 1.0F);
            }
        }
        return false;
    }

    /** Original {@code transferStackInSlot} (ContainerFocalManipulator.java:44-80). */
    @Override
    public ItemStack quickMoveStack(final Player player, final int index) {
        ItemStack copy = ItemStack.EMPTY;
        final Slot slot = this.slots.get(index);
        if (slot.hasItem()) {
            final ItemStack stack = slot.getItem();
            copy = stack.copy();
            if (index != 0) {
                if (stack.getItem() instanceof ItemFocus) {
                    if (!this.moveItemStackTo(stack, 0, 1, false)) {
                        return ItemStack.EMPTY;
                    }
                } else if (index >= 1 && index < 28) {
                    if (!this.moveItemStackTo(stack, 28, 37, false)) {
                        return ItemStack.EMPTY;
                    }
                } else if (index >= 28 && index < 37 && !this.moveItemStackTo(stack, 1, 28, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (!this.moveItemStackTo(stack, 1, 37, false)) {
                return ItemStack.EMPTY;
            }
            if (stack.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
            if (stack.getCount() == copy.getCount()) {
                return ItemStack.EMPTY;
            }
            slot.onTake(player, stack);
        }
        return copy;
    }

    @Override
    public boolean stillValid(final Player player) {
        return this.tile.stillValid(player);
    }

    /** The state channel (BD-153) for screens and probes. */
    public ContainerData focalData() {
        return this.data;
    }
}
