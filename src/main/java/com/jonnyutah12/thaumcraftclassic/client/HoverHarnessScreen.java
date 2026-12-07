package com.jonnyutah12.thaumcraftclassic.client;

import com.jonnyutah12.thaumcraftclassic.menus.HoverHarnessMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/**
 * The hover harness screen (content-mapping.csv {@code thaumcraft:gui_hover_harness},
 * original gui_id 17 / {@code GuiHoverHarness} + {@code ContainerHoverHarness},
 * TC-M7-04-m3-c / t_ce3cc5ea).
 *
 * <p>Parity target, measured off
 * {@code reference/decompiled/thaumcraft/thaumcraft/client/gui/GuiHoverHarness.java}:
 * the 1.7.10 {@code GuiContainer} default panel — the class overrides no size, so
 * {@code field_146999_f}/{@code field_147000_g} (xSize/ySize,
 * {@code reference/mcp-mappings/fields_1.7.10_mcp_stable_11.csv:648-649}) stand
 * at their 176x166 defaults, and the port's derived height is the original's 166
 * px plus vanilla's 1 px label inset (the GolemScreen convention) — over
 * {@code textures/gui/guihoverharness.png} blitted at
 * {@code (0,0)} ({@code func_146976_a}, lines 35-45), the jar slot at
 * {@code (80, 32)} ({@code ContainerHoverHarness.java:30}), the player grid at
 * {@code 84}/{@code 142} ({@code ContainerHoverHarness.bindPlayerInventory},
 * lines 43-53), and one foreground draw: the 16x16 marker at
 * {@code (8 + currentItem*18, 142)} that marks the hotbar slot carrying the
 * harness ({@code func_146979_b}, lines 21-29 — sheet cell {@code (240, 0)},
 * drawn at zLevel 200 with blending over the slot). It overrides no button and
 * sends no menu button ({@code func_146983_a} returns false, lines 31-33).</p>
 *
 * <p>What this screen draws: the vanilla panel at the original 176x166, the one
 * vanilla slot frame at the original coordinates, and the frame of the
 * carrier-slot marker box at the original anchor — the original marker texel
 * ships only in the asset-overlay build (D-004), so the frame is the code-only
 * stand-in (BD-37/BD-152). The 1.21.1 draw order supersedes the original's
 * zLevel-200 trick: the marker is blitted after the slot frames, so it lands on
 * top exactly as the raised z-level did. The "close when the harness leaves that
 * slot" rule the original drew client-side is
 * {@link HoverHarnessMenu#stillValid(net.minecraft.world.entity.player.Player)}
 * here (BD-152), so nothing in this class needs to observe it.</p>
 */
@OnlyIn(Dist.CLIENT)
public class HoverHarnessScreen extends AbstractContainerScreen<HoverHarnessMenu> {

    /** The lang key of the hover harness menu type. */
    static final String TITLE_KEY = "container.thaumcraft.gui_hover_harness";

    public HoverHarnessScreen(final HoverHarnessMenu menu, final Inventory inventory, final Component title) {
        super(menu, inventory, title.getString().isEmpty() ? Component.translatable(TITLE_KEY) : title);
        this.imageWidth = ContainerLayout.PANEL_WIDTH;
        // The 1.7.10 GuiContainer default panel, which the original keeps.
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
        ScreenPanel.drawBackground(guiGraphics, this.leftPos, this.topPos, ContainerLayout.PLAYER_GRID_TOP);

        // The jar slot, at ContainerHoverHarness's own coordinates.
        ScreenPanel.frameSlot(guiGraphics, this.leftPos, this.topPos, this.menu.slots.get(HoverHarnessMenu.HARNESS_SLOT));

        // The carrier-slot marker box: (8 + currentItem*18, 142), 16x16, exactly
        // the slot's item anchor. The original blits a texel here; the frame is
        // the code-only stand-in (BD-37/BD-152).
        ScreenPanel.frameArea(guiGraphics, this.leftPos, this.topPos,
                ContainerLayout.harnessMarkerX(this.menu.carrierHotbarSlot()),
                ContainerLayout.PLAYER_HOTBAR_TOP,
                ContainerLayout.HARNESS_MARKER_SIZE, ContainerLayout.HARNESS_MARKER_SIZE);
    }
}