package com.jonnyutah12.thaumcraftclassic.client;

import com.jonnyutah12.thaumcraftclassic.menus.ChestHungryMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/**
 * The hungry chest screen (content-mapping.csv {@code thaumcraft:gui_chest_hungry},
 * original gui_id 11, TC-M7-04 / t_6ee4182f).
 *
 * <p>Parity target: the original shipped no hungry-chest GUI class — the block opened
 * the tile through vanilla's generic inventory open
 * ({@code BlockChestHungry.java:153}), so the window was the vanilla 27-slot chest
 * panel: the {@code generic_54} pieces (top piece {@code 0..71}, player piece at 71,
 * the arithmetic {@code ContainerLayout} measures for a 3-row chest), the chest rows
 * at {@code (8, 18)}, the player grid at {@code (8, 84)} and the hotbar at
 * {@code (8, 142)}, the chest title at the label origin and the player-inventory
 * label above the grid. The title text was the tile's hardcoded {@code "Hungry
 * Chest"} ({@code TileChestHungry.java:59-61}); the port ships it as the lang key
 * {@code container.thaumcraft.chesthungry} (already shipped with the tile) and the
 * menu-type fallback key {@code container.thaumcraft.gui_chest_hungry}.</p>
 *
 * <p>What this screen draws: the vanilla panel pieces at the original coordinates
 * through {@code ScreenPanel.drawBackground} (BD-37 convention — the code-only jar
 * fills the machine region with the vanilla panel tone and blits the vanilla
 * {@code generic_54} player piece; for a chest window the "machine region" is the
 * three chest rows, and vanilla's own chest sheet is a plain panel there, so the
 * stand-in is the same pixels), plus the slot frames and both labels, which the
 * {@code AbstractContainerScreen} base draws from the menu's slots and the label
 * origins set in the constructor.</p>
 */
@OnlyIn(Dist.CLIENT)
public class ChestHungryScreen extends AbstractContainerScreen<ChestHungryMenu> {

    /** The lang key of the chest hungry menu type. */
    static final String TITLE_KEY="container.thaumcraft.gui_chest_hungry";

    public ChestHungryScreen(final ChestHungryMenu menu, final Inventory inventory, final Component title) {
        super(menu, inventory, title.getString().isEmpty() ? Component.translatable(TITLE_KEY) : title);
        this.imageWidth = ContainerLayout.PANEL_WIDTH;
        // The vanilla 3-row chest panel: top piece 0..71 + the 96 px player piece.
        this.imageHeight = ContainerLayout.panelHeight(ContainerLayout.PLAYER_GRID_TOP);
        this.titleLabelX = ContainerLayout.titleLabelX();
        this.titleLabelY = ContainerLayout.titleLabelY();
        this.inventoryLabelX = ContainerLayout.titleLabelX();
        this.inventoryLabelY = ContainerLayout.inventoryLabelY(ContainerLayout.PLAYER_GRID_TOP);
    }

    @Override
    public void render(final GuiGraphics guiGraphics, final int mouseX, final int mouseY,
                       final float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        this.renderTooltip(guiGraphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(final GuiGraphics guiGraphics, final float partialTick,
                            final int mouseX, final int mouseY) {
        // The chest region fill + the vanilla generic_54 player piece — the same
        // two pieces the original's GuiChest blitted for a 3-row chest (BD-37).
        ScreenPanel.drawBackground(guiGraphics, this.leftPos, this.topPos,
                ContainerLayout.PLAYER_GRID_TOP);
    }
}
