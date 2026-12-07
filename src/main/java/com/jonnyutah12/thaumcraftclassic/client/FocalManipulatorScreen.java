package com.jonnyutah12.thaumcraftclassic.client;

import com.jonnyutah12.thaumcraftclassic.menus.FocalManipulatorMenu;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/**
 * The focal manipulator's window shell (content-mapping.csv
 * {@code thaumcraft:gui_focal_manupulator}, original gui_id 20 /
 * {@code GuiFocalManipulator}).
 *
 * <p>TC-M6-05-tile (t_0d5e85b6) ships this as the thin shell the registered
 * menu contract needs: the vanilla container screen over the menu's own 37
 * slots, so the menu type never opens a blank window
 * ({@code MenuTypeScreenCoverageTest}). The original's 192x233 sheet
 * ({@code GuiFocalManipulator.java:44-48}), the focus-upgrade minigame, the
 * craft-button hitbox ({@code GuiFocalManipulator.java:307-352}: the
 * (gx+48, gy+88) 96x8 confirm box and the 16x16 upgrade icons at
 * (gx+48+16a, gy+104)) and the vis cost readout belong to the screen lane
 * (t_8225c22f), which replaces this shell's drawing; the contract it will
 * drive is {@link FocalManipulatorMenu#clickMenuButton} (button = the
 * upgrade id, ContainerFocalManipulator.java:30-38) and the menu's 10-slot
 * state channel (BD-153).</p>
 */
@OnlyIn(Dist.CLIENT)
public class FocalManipulatorScreen extends AbstractContainerScreen<FocalManipulatorMenu> {

    /** The lang key of the focal manipulator menu (already shipped for the menu type). */
    static final String TITLE_KEY = "container.thaumcraft.gui_focal_manupulator";

    public FocalManipulatorScreen(final FocalManipulatorMenu menu, final Inventory inventory,
                                  final Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void renderBg(final net.minecraft.client.gui.GuiGraphics guiGraphics, final float partialTick,
                            final int mouseX, final int mouseY) {
        // The shell draws no panel: the original's 192x233 sheet
        // (GuiFocalManipulator.java:44-48), the upgrade-list rendering and the
        // craft-button hitboxes are the screen lane's (t_8225c22f), which
        // replaces this method's body. The vanilla slot/player-inventory pass
        // in AbstractContainerScreen#render still draws the menu's 37 slots.
    }
}