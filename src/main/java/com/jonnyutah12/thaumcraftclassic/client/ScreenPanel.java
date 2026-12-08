package com.jonnyutah12.thaumcraftclassic.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.Slot;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.OptionalInt;

/**
 * The shared drawing primitives every authored container screen in this crate
 * uses (TC-M7-04-s). {@link ContainerLayout} carries the arithmetic; this class
 * carries the three calls that do the drawing, so five screens do not each
 * repeat the vanilla panel recipe.
 *
 * <p>The recipe is the one {@code TrunkScreen} (TC-M7-04-s-cr1) established,
 * generalized to a player-grid origin: a flat vanilla-toned panel behind the
 * machine region, a 1 px vanilla frame around the whole panel, the vanilla
 * player-inventory piece of {@code generic_54.png} under the player grid, and
 * one vanilla {@code minecraft:container/slot} sprite per machine slot. No
 * original Thaumcraft sheet is referenced — they ship only in the
 * asset-overlay build (D-004) — and no legacy GL is used: 1.21.1 draws through
 * {@link GuiGraphics} (docs/BEHAVIORAL_DEVIATIONS.md BD-37).</p>
 * one vanilla {@code minecraft:container/slot} sprite per machine slot. That is
 * the <b>fallback</b> branch: no legacy GL is used, and 1.21.1 draws through
 * {@link GuiGraphics} (docs/BEHAVIORAL_DEVIATIONS.md BD-17).</p>
 *
 * <p>{@link #drawSheet} is the other branch, added by TC-M7-04-m2e: a rectangle
 * of an original GUI sheet, drawn only when this jar carries the bytes.
 * Original sheets are All Rights Reserved and ship in the asset-overlay build
 * only (D-004), so the primitive asks the resource provider first and reports
 * the answer — the caller keeps its flat stand-in for the code-only jar, and
 * nothing is ever invented.</p>
 */
@OnlyIn(Dist.CLIENT)
final class ScreenPanel {

    /** The flat panel plus the vanilla player piece, for a player-grid origin. */
    static void drawBackground(final GuiGraphics guiGraphics, final int left, final int top,
                               final int playerGridTop) {
        drawBackground(guiGraphics, left, top, playerGridTop,
                ContainerLayout.PANEL_WIDTH, 0);
    }

    /**
     * The same recipe for a panel that is wider than vanilla's 176 px, which is
     * what the arcane workbench is ({@code GuiArcaneWorkbench} blits a 234 px
     * sheet): the vanilla player piece is a fixed 176 px, so it is blitted at a
     * caller-chosen x inside the panel and the strips of panel it does not cover
     * are filled with the same vanilla tone.
     *
     * @param playerPieceX panel-relative x of the 176 px {@code generic_54.png} piece
     */
    static void drawBackground(final GuiGraphics guiGraphics, final int left, final int top,
                               final int playerGridTop, final int panelWidth, final int playerPieceX) {
        final int playerPanelTop = ContainerLayout.playerPanelTop(playerGridTop);
        final int panelHeight = ContainerLayout.panelHeight(playerGridTop);
        // The machine region, then the strips beside the fixed-width player piece.
        // A vanilla-width panel (pieceX = 0, panelWidth = 176) has no strips; the
        // arcane workbench (pieceX = 0, panelWidth = 190) has one 14 px strip on
        // the right of the piece.
        guiGraphics.fill(left, top, left + panelWidth, top + playerPanelTop, ContainerLayout.PANEL_FILL);
        if (playerPieceX > 0) {
            guiGraphics.fill(left, top + playerPanelTop, left + playerPieceX,
                    top + panelHeight, ContainerLayout.PANEL_FILL);
        }
        fillRightStrip(guiGraphics, left, top, playerPieceX + ContainerLayout.PANEL_WIDTH,
                panelWidth, playerPanelTop, panelHeight);
        guiGraphics.renderOutline(left, top, panelWidth, panelHeight, ContainerLayout.PANEL_FRAME);
        guiGraphics.blit(ContainerLayout.PLAYER_PANEL,
                left + playerPieceX, top + playerPanelTop,
                ContainerLayout.PLAYER_PANEL_U, ContainerLayout.PLAYER_PANEL_V,
                ContainerLayout.PANEL_WIDTH, ContainerLayout.PLAYER_PANEL_HEIGHT);
    }

/**
     * The same panel for a container whose own sheet is not the 1.7.10 default
     * size. The focus pouch's {@code gui_focuspouch.png} is 175x232
     * ({@code GuiFocusPouch.java:19-20}), so the vanilla player piece — 176 px
     * wide and 96 px tall, i.e. 234 px down from the piece top the piece
     * implies — is cropped to the panel on both axes: 1 px of its right edge
     * and 2 px of its bottom shadow. The 1 px frame is drawn over the full
     * panel, so the crop stays inside the frame (docs/BEHAVIORAL_DEVIATIONS.md
     * BD-53).
     */
    static void drawSizedBackground(final GuiGraphics guiGraphics, final int left, final int top,
                               final int playerGridTop, final int panelWidth, final int panelHeight) {
        final int playerPanelTop = ContainerLayout.playerPanelTop(playerGridTop);
        guiGraphics.fill(left, top, left + panelWidth, top + playerPanelTop,
                ContainerLayout.PANEL_FILL);
        guiGraphics.renderOutline(left, top, panelWidth, panelHeight,
                ContainerLayout.PANEL_FRAME);
        guiGraphics.blit(ContainerLayout.PLAYER_PANEL,
                left, top + playerPanelTop,
                ContainerLayout.PLAYER_PANEL_U, ContainerLayout.PLAYER_PANEL_V,
                panelWidth, ContainerLayout.playerPieceHeight(panelHeight, playerGridTop));
    }

    /**
     * The flat stand-in for a panel WIDER than vanilla's 176 px whose sheet is
     * also shorter than the full player piece implies — the focal manipulator's
     * 192x233 sheet ({@code GuiFocalManipulator.java:47-48}, grid 151): the
     * machine region fills at the panel width, the 176 px player piece is
     * blitted at x = 0 cropped to the panel's bottom (1 px of its shadow — the
     * BD-53 crop at 233), the strip right of the piece takes the panel tone
     * (the arcane workbench's {@code fillRightStrip} shape), and the frame
     * closes the panel at its own height rather than {@code panelHeight}'s
     * 234. {@link #drawSizedBackground} over-samples the 176 px piece at a
     * 192 px width, so the wide case gets its own method.
     */
    static void drawWideCroppedBackground(final GuiGraphics guiGraphics, final int left, final int top,
                                          final int playerGridTop, final int panelWidth, final int panelHeight) {
        final int playerPanelTop = ContainerLayout.playerPanelTop(playerGridTop);
        guiGraphics.fill(left, top, left + panelWidth, top + playerPanelTop,
                ContainerLayout.PANEL_FILL);
        final int pieceWidth = Math.min(panelWidth, ContainerLayout.PANEL_WIDTH);
        guiGraphics.blit(ContainerLayout.PLAYER_PANEL,
                left, top + playerPanelTop,
                ContainerLayout.PLAYER_PANEL_U, ContainerLayout.PLAYER_PANEL_V,
                pieceWidth, ContainerLayout.playerPieceHeight(panelHeight, playerGridTop));
        if (pieceWidth < panelWidth) {
            guiGraphics.fill(left + pieceWidth, top + playerPanelTop, left + panelWidth,
                    top + panelHeight, ContainerLayout.PANEL_FILL);
        }
        guiGraphics.renderOutline(left, top, panelWidth, panelHeight,
                ContainerLayout.PANEL_FRAME);
    }

    /** The panel tone from {@code fromX} to the panel's right edge; skipped when empty. */
    private static void fillRightStrip(final GuiGraphics guiGraphics, final int left, final int top,
                                       final int fromX, final int panelWidth, final int fromY,
                                       final int panelHeight) {
        if (fromX < panelWidth) {
            guiGraphics.fill(left + fromX, top + fromY, left + panelWidth, top + panelHeight,
                    ContainerLayout.PANEL_FILL);
        }
    }

    /** One vanilla slot square, one pixel up-left of the slot's item anchor. */
    static void frameSlot(final GuiGraphics guiGraphics, final int left, final int top, final Slot slot) {
        guiGraphics.blitSprite(ContainerLayout.SLOT_SPRITE,
                left + ContainerLayout.slotFrameX(slot.x), top + ContainerLayout.slotFrameY(slot.y),
                ContainerLayout.SLOT_FRAME, ContainerLayout.SLOT_FRAME);
    }

    /** A framed rectangle at panel-relative coordinates (an unmovable UI box). */
    static void frameArea(final GuiGraphics guiGraphics, final int left, final int top,
                          final int x, final int y, final int width, final int height) {
        guiGraphics.renderOutline(left + x, top + y, width, height, ContainerLayout.PANEL_FRAME);
    }

    /**
     * A flat filled rectangle at panel-relative coordinates — the primitive for
     * the state a 1.7.10 GUI drew from a texture the port does not ship, e.g. the
     * arcane workbench's vis-cost tags, where the aspect's own colour stands in
     * for {@code UtilsFX.drawTag}'s 16x16 tag (BD-17: no invented art).
     */
    static void fillArea(final GuiGraphics guiGraphics, final int left, final int top,
                         final int x, final int y, final int width, final int height, final int colour) {
        guiGraphics.fill(left + x, top + y, left + x + width, top + y + height, colour);
    }

    /**
     * One rectangle of an original 1.7.10 GUI sheet, at the sheet's own texel
     * coordinates — the 1.21.1 spelling of the original's
     * {@code bindTexture(sheet)} + {@code drawTexturedModalRect(x, y, u, v, w, h)}.
     *
     * <p><b>The D-004 gate, stated once.</b> The bytes are asked for before
     * anything is drawn ({@link AspectTagRenderer#tagTextureSize}, cached), which
     * is how the code-only jar is told apart from the asset-overlay build: the
     * original sheets are {@code ARR-overlay} rows of
     * {@code docs/asset-mapping.csv} and ship only in the overlay. So the return
     * value is the branch the screen documents: {@code true} = the original
     * texels are on the panel; {@code false} = this jar has no bytes, and the
     * caller draws its flat stand-in — never a missing-texture quad, never an
     * invented sprite.</p>
     *
     * @param shaderColour the ARGB shader colour, i.e. the original's
     *                     {@code glColor4f(r, g, b, a)} for this draw
     * @return true when the texels were drawn, false when the sheet is not in
     *         this jar (the code-only build, D-004)
     */
    static boolean drawSheet(final GuiGraphics guiGraphics, final ResourceLocation sheet,
                             final int left, final int top, final int x, final int y,
                             final int u, final int v, final int width, final int height,
                             final int shaderColour) {
        final OptionalInt edge = AspectTagRenderer.tagTextureSize(sheet);
        if (edge.isEmpty()) {
            return false;
        }
        if (width <= 0 || height <= 0) {
            // drawTexturedModalRect of an empty rect draws nothing; the gate is
            // still "the bytes are here", so the caller must not draw a stand-in.
            return true;
        }
        final int size = edge.getAsInt();
        guiGraphics.setColor(((shaderColour >> 16) & 0xFF) / 255.0F,
                ((shaderColour >> 8) & 0xFF) / 255.0F, (shaderColour & 0xFF) / 255.0F,
                ((shaderColour >>> 24) & 0xFF) / 255.0F);
        try {
            guiGraphics.blit(sheet, left + x, top + y, width, height,
                    (float) u, (float) v, width, height, size, size);
        } finally {
            // The original's glColor4f(1,1,1,1) tail (e.g. UtilsFX.java:892).
            guiGraphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        }
        return true;
    }

    /** The same sheet rectangle at the original's {@code glColor4f(1,1,1,1)}. */
    static boolean drawSheet(final GuiGraphics guiGraphics, final ResourceLocation sheet,
                             final int left, final int top, final int x, final int y,
                             final int u, final int v, final int width, final int height) {
        return drawSheet(guiGraphics, sheet, left, top, x, y, u, v, width, height, 0xFFFFFFFF);
    }

    /**
     * One whole particle-sheet frame downscaled onto a {@code size}-px screen
     * square (TC-M7-04-m3-d FX card, t_672932c2): the focal manipulator GUI's
     * sparkle quad draws the original's 16 px sheet cell onto a ±4 px quad
     * (GuiFocalManipulator.java:386-389), so the screen rect and the texel
     * window differ — unlike {@link #drawSheet}, whose window is 1:1. The same
     * bytes gate applies: the sliced frame ships in the overlay build, the
     * caller keeps its stand-in in the code-only jar (D-004).
     *
     * @return true when the sprite's bytes are present and the quad was drawn
     */
    static boolean drawSprite(final GuiGraphics guiGraphics, final ResourceLocation sprite,
                              final int left, final int top, final int x, final int y,
                              final int size, final int shaderColour) {
        final OptionalInt edge = AspectTagRenderer.tagTextureSize(sprite);
        if (edge.isEmpty()) {
            return false;
        }
        final int texEdge = edge.getAsInt();
        guiGraphics.setColor(((shaderColour >> 16) & 0xFF) / 255.0F,
                ((shaderColour >> 8) & 0xFF) / 255.0F,
                (shaderColour & 0xFF) / 255.0F,
                ((shaderColour >>> 24) & 0xFF) / 255.0F);
        try {
            // The 11-arg blit (GuiGraphics.java:852) takes an INDEPENDENT texel
            // window: the whole texEdge-sized sprite onto the size-sized square.
            guiGraphics.blit(sprite, left + x, top + y, size, size,
                    0.0F, 0.0F, texEdge, texEdge, texEdge, texEdge);
        } finally {
            guiGraphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        }
        return true;
    }

    /**
     * A filled plate with a vanilla outline: the shared primitive for a drawn
     * button, which is what the research table's combine plate, its two page
     * rails, its camera plate and its two clear boxes all are (TC-M7-04-m2b).
     * Composed from the two calls above, so no screen restates the recipe.
     */
    static void fillPlate(final GuiGraphics guiGraphics, final int left, final int top,
                          final int x, final int y, final int width, final int height, final int colour) {
        fillArea(guiGraphics, left, top, x, y, width, height, colour);
        frameArea(guiGraphics, left, top, x, y, width, height);
    }

    private ScreenPanel() {
    }
}
