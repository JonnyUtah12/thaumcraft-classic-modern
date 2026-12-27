package com.jonnyutah12.thaumcraftclassic.menus;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * The tile surface {@link AlchemyFurnaceMenu} needs — the shared shape of the
 * two furnaces that open the original {@code gui_id} 9 window: the stone
 * alchemical furnace (the original body of that GUI,
 * {@code TileAlchemyFurnace}) and the infernal arcane furnace plate
 * ({@link com.jonnyutah12.thaumcraftclassic.tiles.TileArcaneFurnace}, which
 * the window was already riding).
 *
 * <p>The original had one container class reading duck-typed getters off both
 * tiles ({@code ContainerAlchemyFurnace} accepted anything with
 * {@code furnaceCookTime}/{@code furnaceMaxCookTime}/{@code canSmelt}); this
 * interface is that duck type made explicit, so the menu keeps one field type
 * and each tile answers its own model.</p>
 */
public interface AlchemyFurnaceView extends Container {

    /**
     * The {@code SlotLimitedHasAspects} analogue: whether the stack belongs in
     * the input slot.
     */
    boolean canSmeltStack(ItemStack stack);

    /**
     * Whether the stack belongs in the second slot. The original's second slot
     * was the fuel slot of the alchemical furnace; the arcane furnace plate
     * burns nothing (its class doc), so it keeps the default and the slot
     * stays a plain machine slot for it.
     */
    default boolean isItemFuel(final ItemStack stack) {
        return false;
    }

    /** Data slot 0: the cook progress. */
    int getFurnaceCookTime();

    void setFurnaceCookTime(int value);

    /** Data slot 1: the cook duration the progress divides over. */
    int getFurnaceMaxCookTime();

    void setFurnaceMaxCookTime(int value);

    /** The original's {@code func_70300_a}: same BE, within 64 blocks. */
    boolean stillValid(Player player);
}
