package com.jonnyutah12.thaumcraftclassic.client;

import com.jonnyutah12.thaumcraftclassic.sound.ModSounds;
import com.jonnyutah12.thaumcraftclassic.aspect.Aspect;
import com.jonnyutah12.thaumcraftclassic.menus.ResearchNoteMenu;
import com.jonnyutah12.thaumcraftclassic.menus.ResearchTableMenu;
import com.jonnyutah12.thaumcraftclassic.network.payload.AspectCombinationToServerPayload;
import com.jonnyutah12.thaumcraftclassic.network.payload.AspectPlaceToServerPayload;
import com.jonnyutah12.thaumcraftclassic.player.ModAttachments;
import com.jonnyutah12.thaumcraftclassic.player.PlayerKnowledgeData;
import com.jonnyutah12.thaumcraftclassic.research.HexUtils.Hex;
import com.jonnyutah12.thaumcraftclassic.research.NoteScreenModel;
import com.jonnyutah12.thaumcraftclassic.research.ResearchEntryData;
import com.jonnyutah12.thaumcraftclassic.research.ResearchManager;
import com.jonnyutah12.thaumcraftclassic.research.ResearchNoteData;
import com.jonnyutah12.thaumcraftclassic.research.SheetRunes;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The research table's screen — TC-M7-04-m2b (menu, screen, tile) plus
 * <b>TC-M7-04-m2b-iii (t_590193c0)</b>, the interaction-and-art half of that
 * split: the drawing layer, the drag machine, the six button sounds, the orb,
 * and the sheet the inserted note paints. content-mapping row
 * {@code thaumcraft:gui_research_table} (original gui_id 10, original sheet
 * {@code gui/guiresearchtable2.png}).
 *
 * <p>Parity, measured off {@code reference/decompiled/thaumcraft/thaumcraft/client/gui/GuiResearchTable.java}
 * (927 lines) and {@code .../common/container/ContainerResearchTable.java}: a
 * <b>255&nbsp;x&nbsp;255</b> window (the original's {@code xSize}/{@code ySize});
 * the scribing slot at {@code (14,10)} and the note slot at {@code (70,10)}; the
 * player grid at {@code (48,175)} and the hotbar at {@code (48,233)}; the
 * discovered-aspect grid at {@code (10,40)} on a <b>16 px</b> pitch, five per
 * row, twenty-five per page, the page moving the start index by five; the page
 * rails at {@code (27,121)} and {@code (51,121)}, 24x8; the two select wells as
 * 16x16 tags at {@code (13,139)} and {@code (71,139)} with clear hitboxes at
 * {@code (11,137)} and {@code (71,137)}; the combine plate 32x16 at
 * {@code (35,139)} with its orb at {@code (43,139)}; the camera plate 24x24 at
 * {@code (37,5)}; the copy-cost plate 48x16 at {@code (100,21)}; and the
 * out-of-ink notice centred on {@code (157,84)}. Every number is a named
 * constant in {@link ContainerLayout} (the panel's sheet rectangles are
 * TC-M7-04-m2b-iii's) and the interaction geometry is
 * {@link NoteScreenModel}'s, shared with the note window — the same two classes
 * the original is.</p>
 *
 * <p><b>The pool is read from the menu, never guessed.</b> The original reached
 * for {@code Thaumcraft.proxy.playerKnowledge.getAspectPoolFor(...)},
 * {@code tile.bonusAspects} and {@code ResearchManager.isResearchKnown(...)}.
 * This window has only its menu, so each cell's amount, the table's bonus for
 * it, the discovered count that drives the paging and the RESEARCHER1 /
 * RESEARCHER2 / RESEARCHDUPE gates arrive as synced data slots
 * ({@link ResearchTableMenu#aspectAt(int)}, {@code poolAt}, {@code bonusAt},
 * {@code getDiscoveredCount}, {@code knowsResearcher1/2},
 * {@code knowsResearchDupe}). The window draws the grid in the original's
 * {@code getAspectsSorted()} order ({@code :272}) and looks every amount up in
 * the menu's rows by tag. The table's bonus — the original's
 * {@code tileEntity.bonusAspects}, the term behind the sparkle, the faded gate
 * and both {@code fromTable} flags of the packet — is handed to the shared
 * payable gate through {@link NoteScreenModel#setPoolBonus(Map)} (BD-26 named
 * the note window's empty pool; here the pool exists and is synced).</p>
 *
 * <p><b>The interaction is the original's, on the landed hex path.</b> The
 * press arm ({@code :135-145}) lifts the payable tag under the cursor out of
 * the pool's 80x80 block and plays one {@code hhoff}; the release arm
 * ({@code :150-208}) writes it on an empty hex of the inserted note (the
 * combine jingle then {@code write}, {@code :157-158}), drops it in a select
 * well (±16 about {@code (20,146)} / {@code (79,146)}, {@code hhoff}), picks it
 * up on the cell it started from (silent, {@code :193-202}), and cancels
 * otherwise. The click arms run in the original's gate order
 * ({@code :623-724}) — combine, rails, the two clears, the erase, the copy
 * plate, the shift-compound — and each plays the original's own sounds, in the
 * original's order, through {@link NoteScreenModel.ClickAction#sounds()}:
 * combine = {@code cameraclack} then {@code hhon} ({@code :632-633}), erase =
 * {@code hhon} then {@code erase} ({@code :731-732}), rails = {@code key}
 * ({@code :653,659}), clear = {@code hhoff} ({@code :666,676}), copy =
 * {@code cameraclack} ({@code :688}). All of it is the state machine
 * {@link NoteScreenModel} already ships for the note window (NOTE-SCREEN-2),
 * which is the same original class; this window reuses it, it does not
 * re-derive it. The original polled {@code Mouse.isButtonDown(0)} in its draw
 * loop with an {@code isMouseButtonDown} flag; 1.21.1 delivers the press and
 * the release as events, so the flag is carried by the model's armed drag and
 * the two halves run in {@code mouseClicked} and {@code mouseReleased}.</p>
 *
 * <p><b>The art is the original's sheet, gated on the bytes.</b> The panel's two
 * pieces, both rails, the combine plate with its cooldown wash, the camera
 * plate, the copy-cost plate, the note's parchment, the blank hex, the hover
 * highlight, the rune strip and the aspect veil are blitted from the
 * original's own sheets through {@link ScreenPanel#drawSheet} at the original's
 * texel corners, cited in {@link ContainerLayout}. The sheets are
 * {@code ARR-overlay} rows of {@code docs/asset-mapping.csv} and ship only in
 * the asset overlay (D-004), so every one of those draws has a named flat
 * stand-in for the code-only jar and the gate says which is on screen. The
 * aspect tags are m2d's landed {@link AspectTagRenderer} (the {@code
 * UtilsFX.drawTag} port, t_9135351b / {@code fc22f7a}) with the pool's amount
 * glyph and the table's bonus sparkle — not a colour block.</p>
 *
 * <p><b>What is left stood-in, and why.</b> (1) <i>Flat fallbacks</i>: when the
 * jar carries no ARR sheet, the panel/plates/parchment/hexes draw as
 * {@link ScreenPanel}'s fills at the original's rectangles — geometry true,
 * texels absent (D-004). (2) <i>Additive GL</i>: the original's tags, orb,
 * connection lines and runes are GL additive ({@code blend 771} /
 * {@code 240}); 1.21.1's GUI path has no additive blend, so they composite over
 * the panel at the original's colours and alphas — the same posture m2d and
 * NOTE-SCREEN-2 documented. (3) <i>Aspect names</i>: the original's tooltip is
 * {@code aspect.getName()} plus {@code getLocalizedDescription()}; the port
 * ships no per-aspect lang keys, so a tag is named by its own display name and
 * the components are listed (BD row, never an invented key). (4) <i>The LEARN
 * arm</i>: the original's write-and-learn of a finished note runs through the
 * tile's {@code spendInk}/{@code ResearchManager.completeAspect} rule, which
 * the port has not ported ({@code aspect/AspectKnowledge.java:64}'s
 * research-completion TODO, BD-149); the {@code write} sound shipped here
 * is the original's hex-write drop ({@code :157-158}), not that arm, and
 * {@code BUTTON_LEARN} stays the wired seam the tile pins. (5) <i>The rune
 * sheet's 1.7.10 rotation</i>: {@code drawRune} rotates frames below 16 by 90°
 * ({@code :604-606}) — a texture-orientation quirk of the original sheet, kept
 * as {@link SheetRunes#rotated(int)} and applied only when the bytes are
 * present.</p>
 */
@OnlyIn(Dist.CLIENT)
public class ResearchTableScreen extends AbstractContainerScreen<ResearchTableMenu> {

    /** The lang key of the research table menu (the menu type is named for the gui row). */
    static final String TITLE_KEY = "container.thaumcraft.gui_research_table";

    /** The original drew no title; the port centres it in its own 255 px panel at vanilla y. */
    static final int TITLE_X = ContainerLayout.RT_PANEL_WIDTH / 2;
    static final int TITLE_Y = 6;

    /** The original's white text colours ({@code :129} passes {@code -1}). */
    private static final int TEXT_WHITE = 0xFFFFFFFF;
    private static final int TEXT_LIGHT = 0xFFF0E6CF;
    private static final int PLATE_FALLBACK = 0xFF3B3327;
    private static final int PARCHMENT_FALLBACK = 0xFFD8CBA4;
    private static final int HEX_PLATE_FALLBACK = 0xFF14100C;
    private static final int CLEAR_MARK = 0xFFC83C32;
    private static final int MARK_ARROW = 0xFFD2BE8C;

    /**
     * The shared interaction state: the pool's payable gate (with the table's
     * bonus fed in), the page, the two select wells, the drag machine, the click
     * arms, the hex grid of the inserted note and its connection sweep. The note
     * window ({@code ResearchNoteScreen}) drives the same class; the original is
     * the same two classes for both windows.
     */
    private final NoteScreenModel model = new NoteScreenModel();

    /** The sheet's drifting runes — the original's {@code runes} map ({@code :58,457-498}). */
    private final SheetRunes runes = new SheetRunes();

    /** The original's {@code lastRuneCheck} ({@code :458}) — a 250 ms spawn gate. */
    private long lastRuneCheck;

    public ResearchTableScreen(final ResearchTableMenu menu, final Inventory inventory, final Component title) {
        super(menu, inventory, title.getString().isEmpty() ? Component.translatable(TITLE_KEY) : title);
        this.imageWidth = ContainerLayout.RT_PANEL_WIDTH;
        this.imageHeight = ContainerLayout.panelHeight(ContainerLayout.RT_PLAYER_GRID_TOP);
        this.titleLabelX = TITLE_X;
        this.titleLabelY = TITLE_Y;
        this.inventoryLabelX = ContainerLayout.RT_PLAYER_PIECE_X + ContainerLayout.titleLabelX();
        this.inventoryLabelY = ContainerLayout.inventoryLabelY(ContainerLayout.RT_PLAYER_GRID_TOP);
    }

    /** The page this window is showing (pinned by {@code ResearchTableGameTest}). */
    int page() {
        return this.model.page();
    }

    Aspect select1() {
        return Aspect.getAspect(this.model.select1());
    }

    Aspect select2() {
        return Aspect.getAspect(this.model.select2());
    }

    /** The combine plate's cooldown state, exposed for the probe that pins the 200 ms window. */
    boolean combineCoolingDown() {
        return !this.model.combineReady(Util.getNanos());
    }

    // ------------------------------------------------------------------ the frame

    @Override
    protected void renderBg(final GuiGraphics graphics, final float partialTick, final int mouseX,
                            final int mouseY) {
        drawPanel(graphics);
        for (final Slot slot : this.menu.slots) {
            ScreenPanel.frameSlot(graphics, this.leftPos, this.topPos, slot);
        }
        drawPageRails(graphics);
        drawCombinePlate(graphics);
        drawCameraPlate(graphics);
        drawAspectGrid(graphics);
        drawSelectWells(graphics);
        drawResearchSheet(graphics, mouseX, mouseY);
    }

    /**
     * The panel: the original's two sheet pieces — {@code (0,0,255,167)} and
     * {@code (40,167, 0,166, 184,88)} ({@code :236-237}). The code-only jar has
     * no sheet bytes, so the same two rectangles fall back to
     * {@link ScreenPanel#drawBackground}, which fills the field and the player
     * strip (a square 255x255 panel would cover the inventory rows the strip
     * leaves visible).
     */
    private void drawPanel(final GuiGraphics graphics) {
        final boolean sheet = ScreenPanel.drawSheet(graphics, ContainerLayout.RT_SHEET,
                this.leftPos, this.topPos,
                ContainerLayout.RT_PANEL_PIECE_U, ContainerLayout.RT_PANEL_PIECE_V,
                ContainerLayout.RT_PANEL_PIECE_U, ContainerLayout.RT_PANEL_PIECE_V,
                ContainerLayout.RT_PANEL_PIECE_WIDTH, ContainerLayout.RT_PANEL_PIECE_HEIGHT);
        if (sheet) {
            ScreenPanel.drawSheet(graphics, ContainerLayout.RT_SHEET, this.leftPos, this.topPos,
                    ContainerLayout.RT_STRIP_PIECE_X, ContainerLayout.RT_STRIP_PIECE_Y,
                    ContainerLayout.RT_STRIP_PIECE_U, ContainerLayout.RT_STRIP_PIECE_V,
                    ContainerLayout.RT_STRIP_PIECE_WIDTH, ContainerLayout.RT_STRIP_PIECE_HEIGHT);
            return;
        }
        // The named flat stand-in (D-004): the original's two rectangles, filled.
        ScreenPanel.drawBackground(graphics, this.leftPos, this.topPos,
                ContainerLayout.RT_PLAYER_GRID_TOP, ContainerLayout.RT_PANEL_WIDTH,
                ContainerLayout.RT_PLAYER_PIECE_X);
    }

    /**
     * The page rails: the original's 24x8 quads at {@code (208,208)} and
     * {@code (184,208)}, drawn ONLY while their gate allows the page —
     * {@code page < lastPage} forward ({@code :238-239}), {@code page > 0} back
     * ({@code :242-243}). A refused rail is not drawn at all.
     */
    private void drawPageRails(final GuiGraphics graphics) {
        if (this.model.canPageForward()) {
            drawPlate(graphics, ContainerLayout.RT_PAGE_NEXT_X, ContainerLayout.RT_PAGE_Y,
                    ContainerLayout.RT_PAGE_WIDTH, ContainerLayout.RT_PAGE_HEIGHT,
                    ContainerLayout.RT_RAIL_NEXT_U, ContainerLayout.RT_RAIL_NEXT_V);
        }
        if (this.model.canPageBack()) {
            drawPlate(graphics, ContainerLayout.RT_PAGE_PREV_X, ContainerLayout.RT_PAGE_Y,
                    ContainerLayout.RT_PAGE_WIDTH, ContainerLayout.RT_PAGE_HEIGHT,
                    ContainerLayout.RT_RAIL_PREV_U, ContainerLayout.RT_RAIL_PREV_V);
        }
    }

    /**
     * The combine plate ({@code :246-252}): drawn only while both wells are set,
     * with the animated orb at {@code (43,139)}, and with the cooldown wash —
     * the second blit of the same rect from {@code (184,168)} — while its 200 ms
     * deadline runs.
     */
    private void drawCombinePlate(final GuiGraphics graphics) {
        final NoteScreenModel.CombineButton state = this.model.combineButtonState(Util.getNanos());
        if (state == NoteScreenModel.CombineButton.HIDDEN) {
            return;
        }
        final boolean sheet = ScreenPanel.drawSheet(graphics, ContainerLayout.RT_SHEET,
                this.leftPos, this.topPos,
                ContainerLayout.RT_COMBINE_X, ContainerLayout.RT_COMBINE_Y,
                ContainerLayout.RT_COMBINE_U, ContainerLayout.RT_COMBINE_V,
                ContainerLayout.RT_COMBINE_WIDTH, ContainerLayout.RT_COMBINE_HEIGHT);
        if (!sheet) {
            ScreenPanel.fillPlate(graphics, this.leftPos, this.topPos,
                    ContainerLayout.RT_COMBINE_X, ContainerLayout.RT_COMBINE_Y,
                    ContainerLayout.RT_COMBINE_WIDTH, ContainerLayout.RT_COMBINE_HEIGHT,
                    PLATE_FALLBACK);
        }
        // The plate's orb (:248) — the animated white/blue orb, not an aspect tint.
        drawOrb(graphics, this.leftPos + ContainerLayout.RT_COMBINE_X + 8,
                this.topPos + ContainerLayout.RT_COMBINE_Y);
        if (state == NoteScreenModel.CombineButton.COOLDOWN) {
            if (!ScreenPanel.drawSheet(graphics, ContainerLayout.RT_SHEET,
                    this.leftPos, this.topPos,
                    ContainerLayout.RT_COMBINE_X, ContainerLayout.RT_COMBINE_Y,
                    ContainerLayout.RT_COMBINE_COOLDOWN_U, ContainerLayout.RT_COMBINE_COOLDOWN_V,
                    ContainerLayout.RT_COMBINE_WIDTH, ContainerLayout.RT_COMBINE_HEIGHT)) {
                ScreenPanel.fillArea(graphics, this.leftPos, this.topPos,
                        ContainerLayout.RT_COMBINE_X, ContainerLayout.RT_COMBINE_Y,
                        ContainerLayout.RT_COMBINE_WIDTH, ContainerLayout.RT_COMBINE_HEIGHT,
                        ContainerLayout.RT_PLATE_COOLDOWN_TINT);
            }
        }
    }

    /**
     * The camera plate ({@code :254-256}): {@code RESEARCHDUPE} and a note whose
     * grid is complete. Both halves are readable today — the research flag is
     * the menu's synced slot and the completion is the note data component's
     * {@code complete} flag (BD-26 carries the note state in the port) — so the
     * plate is drawn, not skipped.
     */
    private void drawCameraPlate(final GuiGraphics graphics) {
        if (!canDuplicate()) {
            return;
        }
        drawPlate(graphics, ContainerLayout.RT_DUPE_X, ContainerLayout.RT_DUPE_Y,
                ContainerLayout.RT_DUPE_SIZE, ContainerLayout.RT_DUPE_SIZE,
                ContainerLayout.RT_DUPE_U, ContainerLayout.RT_DUPE_V);
    }

    /**
     * The original's gate on its camera plate: {@code isResearchKnown("RESEARCHDUPE")}
     * — the menu's synced flag, the DoD's "read it from the menu" — and the note
     * in the notes slot reporting its grid complete.
     */
    private boolean canDuplicate() {
        return this.menu.knowsResearchDupe()
                && this.model.hasNote()
                && this.model.noteComplete();
    }

    /**
     * The discovered-aspect grid ({@code drawAspects}, {@code :264-291}): the
     * walk starts at {@code page * 5}, keeps twenty-five cells, five to a row, a
     * 16 px pitch from {@code (10,40)}, in the {@code getAspectsSorted()} order
     * the original walks. Each cell is the original's {@code UtilsFX.drawTag}
     * with the pool's amount glyph and the table's bonus sparkle, at the
     * original's alpha: {@code 0.33F} when neither the pool nor the table's
     * bonus has one ({@code :274,285}).
     */
    private void drawAspectGrid(final GuiGraphics graphics) {
        final int ticks = clientTicks();
        for (final NoteScreenModel.PoolCell cell : this.model.poolCells()) {
            final int pool = menuPoolAt(cell.tag());
            final int bonus = this.model.bonusFor(cell.tag());
            AspectTagRenderer.drawTag(graphics, this.font,
                    this.leftPos + cell.x(), this.topPos + cell.y(),
                    Aspect.getAspect(cell.tag()), pool, bonus,
                    cell.faded() ? ContainerLayout.RT_FADED_ALPHA : 1.0F, false, ticks);
        }
    }

    /**
     * The two select wells ({@code :304-310}): the original's tags at the pool's
     * {@code (3,99)} / {@code (61,99)} — the layout's {@code (13,139)} /
     * {@code (71,139)} — drawn with the 6-argument tag form (no amount, no
     * bonus, full alpha), and the clear marks only while the well is set
     * ({@code :229-237}, the hitboxes at {@code (11,137)} / {@code (71,137)}).
     */
    private void drawSelectWells(final GuiGraphics graphics) {
        ScreenPanel.frameArea(graphics, this.leftPos, this.topPos,
                ContainerLayout.RT_SELECT1_X, ContainerLayout.RT_SELECT_Y,
                ContainerLayout.RT_SELECT_SIZE, ContainerLayout.RT_SELECT_SIZE);
        ScreenPanel.frameArea(graphics, this.leftPos, this.topPos,
                ContainerLayout.RT_SELECT2_X, ContainerLayout.RT_SELECT_Y,
                ContainerLayout.RT_SELECT_SIZE, ContainerLayout.RT_SELECT_SIZE);
        drawWell(graphics, this.model.select1(), ContainerLayout.RT_SELECT1_X);
        drawWell(graphics, this.model.select2(), ContainerLayout.RT_SELECT2_X);
        if (this.model.select1() != null) {
            drawClearMark(graphics, ContainerLayout.RT_CLEAR1_X);
        }
        if (this.model.select2() != null) {
            drawClearMark(graphics, ContainerLayout.RT_CLEAR2_X);
        }
    }

    private void drawWell(final GuiGraphics graphics, final String tag, final int x) {
        if (tag == null) {
            return;
        }
        AspectTagRenderer.drawTag(graphics, this.font,
                this.leftPos + x, this.topPos + ContainerLayout.RT_SELECT_Y,
                Aspect.getAspect(tag), 0.0F, clientTicks());
    }

    /**
     * The clear mark of a filled well: the original blits its red X quad from
     * the sheet ({@code :229-237}); the code-only jar draws the same mark as
     * 1 px step fills at the same 16x16 box — the note window ships the same
     * primitive for the same original quad.
     */
    private void drawClearMark(final GuiGraphics graphics, final int x) {
        final int px = this.leftPos + x;
        final int py = this.topPos + ContainerLayout.RT_CLEAR_Y;
        ScreenPanel.drawSheet(graphics, ContainerLayout.RT_SHEET, this.leftPos, this.topPos,
                x, ContainerLayout.RT_CLEAR_Y, 216, 184,
                ContainerLayout.RT_CLEAR_SIZE, ContainerLayout.RT_CLEAR_SIZE);
        final int size = ContainerLayout.RT_CLEAR_SIZE;
        for (int step = 3; step < size - 3; step++) {
            graphics.fill(px + step, py + step - 3, px + step + 1, py + step - 2, CLEAR_MARK);
            graphics.fill(px + size - step - 1, py + step - 3, px + size - step, py + step - 2, CLEAR_MARK);
        }
    }

    // ------------------------------------------------------- the note's sheet

    /**
     * The sheet half of the window — {@code drawResearchData} ({@code :453-568})
     * and its parts ({@code drawSheet}/{@code drawHex}/{@code drawHexHighlight}
     * /{@code drawLine}/{@code checkConnections}/{@code drawRune},
     * {@code :390-622}): the parchment, the drifting runes, the hex grid of the
     * inserted note, the connection sweep, and each cell's tag, veil or orb.
     *
     * <p>The grid, the connections, the veil gate, the alpha rules and the
     * animation clocks are {@link NoteScreenModel}'s — the landed note-screen
     * path (t_32a29c93), which ports the same original lines — and the geometry
     * constants are its own, so this window never re-derives a second hex
     * grid.</p>
     */
    private void drawResearchSheet(final GuiGraphics graphics, final int mouseX, final int mouseY) {
        final ResearchNoteData note = this.model.note();
        if (note == null) {
            return;
        }
        // :455-456 — the parchment: parchment3.png at (94, 8), 150x150.
        if (!ScreenPanel.drawSheet(graphics, ContainerLayout.PARCHMENT_SHEET,
                this.leftPos, this.topPos,
                NoteScreenModel.SHEET_X, NoteScreenModel.SHEET_Y,
                0, 0, NoteScreenModel.SHEET_SIZE, NoteScreenModel.SHEET_SIZE)) {
            graphics.fill(this.leftPos + NoteScreenModel.SHEET_X, this.topPos + NoteScreenModel.SHEET_Y,
                    this.leftPos + NoteScreenModel.SHEET_X + NoteScreenModel.SHEET_SIZE,
                    this.topPos + NoteScreenModel.SHEET_Y + NoteScreenModel.SHEET_SIZE,
                    PARCHMENT_FALLBACK);
        }
        drawRunes(graphics);
        drawConnections(graphics);
        for (final NoteScreenModel.HexCell cell : this.model.hexCells(mouseX, mouseY)) {
            final int centreX = this.leftPos + cell.centreX();
            final int centreY = this.topPos + cell.centreY();
            if (cell.outline()) {
                // :390-408, :524-525 — the blank hex sprite at alpha 0.25.
                drawHexQuad(graphics, centreX, centreY, ContainerLayout.HEX1_SHEET,
                        NoteScreenModel.HEX_OUTLINE_ALPHA);
            }
            if (cell.orb()) {
                // :533 — the required hex's animated orb (its own shimmer, not the aspect's colour).
                drawOrbSprite(graphics, centreX, centreY);
            }
            if (cell.hovered()) {
                // :410-422, :530-531 — the hover highlight, hex2.png at full alpha.
                drawHexQuad(graphics, centreX, centreY, ContainerLayout.HEX2_SHEET, 1.0F);
            }
            if (cell.tag() != null) {
                final int plateX = this.leftPos + cell.plateX();
                final int plateY = this.topPos + cell.plateY();
                if (cell.veiled()) {
                    // :540-546 — the undiscovered aspect's veil: _unknown.png over the plate.
                    drawAspectSheetQuad(graphics, ContainerLayout.ASPECT_UNKNOWN_SHEET,
                            plateX, plateY, NoteScreenModel.VEIL_ALPHA);
                } else if (cell.tagAlpha() > 0.0F) {
                    // :551-560 — the tag: full alpha on a required or lit cell, 0.66 and
                    // the black-and-white variant on a player-placed one.
                    AspectTagRenderer.drawTag(graphics, this.font, plateX, plateY,
                            Aspect.getAspect(cell.tag()), 0.0F, 0, cell.tagAlpha(),
                            cell.type() == NoteScreenModel.TYPE_PLACED, clientTicks());
                }
            }
        }
    }

    /**
     * The drifting runes ({@code :457-498,599-621}): a roll every 250 ms inside
     * ±60 px of the grid centre, refused on a hex that is a rune already or one
     * of the note's own hexes; a rune lives 15 s plus a jitter of up to 10 s,
     * fades on the original's envelope scaled by 0.66, and is drawn as a 10 px
     * quad of the script strip's rolled frame.
     *
     * <p>The randomness is the original's client {@code Random}
     * ({@code :460-461,471-472}); the ledger, the envelope and the refusal rules
     * are {@link SheetRunes}'s, which is what makes them testable.</p>
     */
    private void drawRunes(final GuiGraphics graphics) {
        final ResearchNoteData note = this.model.note();
        if (note == null || note.key() == null || note.key().isEmpty()) {
            // :565-568 — no note, no key: the ledger is emptied.
            this.runes.clear();
            return;
        }
        final long now = Util.getMillis();
        if (now >= this.lastRuneCheck + SheetRunes.CHECK_INTERVAL_MS) {
            this.lastRuneCheck = now;
            final Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.level != null) {
                final int rollX = NoteScreenModel.GRID_CENTRE_X
                        + SheetRunes.spreadOffset(minecraft.level.random.nextInt(SheetRunes.SPREAD));
                final int rollY = NoteScreenModel.GRID_CENTRE_Y
                        + SheetRunes.spreadOffset(minecraft.level.random.nextInt(SheetRunes.SPREAD));
                final Hex rolled = this.model.hexAt(rollX, rollY);
                final String key = rolled.toString();
                if (this.runes.canOccupy(key, note.hexEntries().keySet())) {
                    this.runes.add(new SheetRunes.Rune(rolled.q(), rolled.r(), now,
                            now + SheetRunes.DECAY_BASE_MS
                                    + minecraft.level.random.nextInt(SheetRunes.DECAY_JITTER_MS),
                            minecraft.level.random.nextInt(SheetRunes.FRAME_COUNT)));
                }
            }
        }
        for (final SheetRunes.Rune rune : this.runes.visible(now)) {
            final Hex hex = Hex.fromKey(rune.key());
            final int centreX = this.leftPos + NoteScreenModel.GRID_CENTRE_X
                    + (int) Math.round(hex.toPixel(NoteScreenModel.HEX_SIZE).x());
            final int centreY = this.topPos + NoteScreenModel.GRID_CENTRE_Y
                    + (int) Math.round(hex.toPixel(NoteScreenModel.HEX_SIZE).y());
            drawRune(graphics, centreX, centreY, rune,
                    SheetRunes.drawAlpha(rune.start(), rune.decay(), now));
        }
    }

    /**
     * One rune: the original's {@code drawRune} ({@code :599-622}) —
     * {@code script.png}, the rolled frame's 1/16 of the strip's U, a 10 px quad
     * centred on the hex, the envelope's alpha, and the rotation of frames below
     * 16 ({@code :604-606}). The code-only jar draws a 1 px cell of the same
     * alpha at the same point.
     */
    private void drawRune(final GuiGraphics graphics, final int centreX, final int centreY,
                          final SheetRunes.Rune rune, final float alpha) {
        if (alpha <= 0.0F) {
            return;
        }
        final int sheet = AspectTagRenderer.tagTextureSize(ContainerLayout.SCRIPT_SHEET).orElse(0);
        if (sheet > 0) {
            final int u = SheetRunes.frameColumn(rune.frame(), sheet);
            final int width = SheetRunes.frameWidth(sheet);
            final int point = centreX - SheetRunes.QUAD_SIZE / 2;
            final int bottom = centreY + SheetRunes.QUAD_SIZE / 2;
            final int top = centreY - SheetRunes.QUAD_SIZE / 2;
            if (SheetRunes.rotated(rune.frame())) {
                // :604-606 — the original rotates the quad, so its strip's V maps
                // to the quad's x and its U to the quad's y.
                ScreenPanel.drawSheet(graphics, ContainerLayout.SCRIPT_SHEET,
                        point - width, top, width, SheetRunes.QUAD_SIZE,
                        u, 0, width, SheetRunes.QUAD_SIZE,
                        ContainerLayout.withAlpha(0xFFFFFF, alpha));
                ScreenPanel.drawSheet(graphics, ContainerLayout.SCRIPT_SHEET,
                        point, top, SheetRunes.QUAD_SIZE, SheetRunes.QUAD_SIZE,
                        u, 0, width, SheetRunes.QUAD_SIZE,
                        ContainerLayout.withAlpha(0xFFFFFF, alpha));
                return;
            }
            ScreenPanel.drawSheet(graphics, ContainerLayout.SCRIPT_SHEET,
                    this.leftPos, this.topPos,
                    point, top, u, 0, SheetRunes.QUAD_SIZE, SheetRunes.QUAD_SIZE,
                    ContainerLayout.withAlpha(0xFFFFFF, alpha));
            return;
        }
        // The named flat stand-in: a 1 px cell of the rune's alpha, at its point.
        graphics.fill(centreX, centreY, centreX + 1, centreY + 1,
                ContainerLayout.withAlpha(0xFFFFFF, alpha));
    }

    /**
     * The connection sweep ({@code :505-508,570-597}): the model gates and
     * walks it, carries the original's one colour ({@code 0.0, 0.6, 0.8}) and
     * its tick-animated alpha, and this window maps the pair to pixels — a sheet
     * line where the bytes allow one, a 1 px step-fill run otherwise.
     */
    private void drawConnections(final GuiGraphics graphics) {
        final int ticks = clientTicks();
        for (final Hex[] link : this.model.connections()) {
            final int fromX = this.leftPos + NoteScreenModel.GRID_CENTRE_X
                    + (int) Math.round(link[0].toPixel(NoteScreenModel.HEX_SIZE).x());
            final int fromY = this.topPos + NoteScreenModel.GRID_CENTRE_Y
                    + (int) Math.round(link[0].toPixel(NoteScreenModel.HEX_SIZE).y());
            final int toX = this.leftPos + NoteScreenModel.GRID_CENTRE_X
                    + (int) Math.round(link[1].toPixel(NoteScreenModel.HEX_SIZE).x());
            final int toY = this.topPos + NoteScreenModel.GRID_CENTRE_Y
                    + (int) Math.round(link[1].toPixel(NoteScreenModel.HEX_SIZE).y());
            final float alpha = NoteScreenModel.connectionAlpha(ticks, fromX - this.leftPos);
            final int colour = ContainerLayout.withAlpha(NoteScreenModel.CONNECTION_LINE_COLOUR, alpha);
            final int steps = Math.max(Math.abs(toX - fromX), Math.abs(toY - fromY));
            for (int step = 0; step <= steps; step++) {
                final int x = fromX + (toX - fromX) * step / Math.max(1, steps);
                final int y = fromY + (toY - fromY) * step / Math.max(1, steps);
                graphics.fill(x, y, x + 1, y + 1, colour);
            }
        }
    }

    /**
     * One hex sprite ({@code drawHex} / {@code drawHexHighlight},
     * {@code :390-422}): a 16 px quad centred on the hex — the original's
     * {@code ±8} corners ({@code :402-405}). The flat fallback is the quad's
     * outline as 1 px step fills at the same corners.
     */
    private void drawHexQuad(final GuiGraphics graphics, final int centreX, final int centreY,
                             final ResourceLocation sheet, final float alpha) {
        final int size = -NoteScreenModel.HEX_PLATE_OFFSET;
        if (ScreenPanel.drawSheet(graphics, sheet, this.leftPos, this.topPos,
                centreX - this.leftPos - size, centreY - this.topPos - size,
                0, 0, size * 2, size * 2, ContainerLayout.withAlpha(0xFFFFFF, alpha))) {
            return;
        }
        final int colour = ContainerLayout.withAlpha(HEX_PLATE_FALLBACK, Math.max(alpha, 0.25F));
        graphics.fill(centreX - size, centreY - size, centreX + size, centreY - size + 1, colour);
        graphics.fill(centreX - size, centreY + size - 1, centreX + size, centreY + size, colour);
        graphics.fill(centreX - size, centreY - size, centreX - size + 1, centreY + size, colour);
        graphics.fill(centreX + size - 1, centreY - size, centreX + size, centreY + size, colour);
    }

    /**
     * The required hex's orb ({@code :533,860-900}): the particle sheet's 16 px
     * quad, sampling the frame this client tick lands on, tinted with the
     * original's own animated white/blue.
     */
    private void drawOrbSprite(final GuiGraphics graphics, final int centreX, final int centreY) {
        drawOrbAt(graphics, centreX, centreY,
                NoteScreenModel.orbColour(clientTicks(), centreX - this.leftPos, centreY - this.topPos));
    }

    /** The combine plate's orb ({@code :248}) — the same quad, the same animation. */
    private void drawOrb(final GuiGraphics graphics, final int x, final int y) {
        drawOrbAt(graphics, x, y, NoteScreenModel.orbColour(clientTicks(), x - this.leftPos, y - this.topPos));
    }

    /**
     * {@code drawOrb(x, y, color)} ({@code :869-900}): the particle sheet's
     * {@code particleTexture}, a 16 px quad at the point, the UV window
     * {@code 0.5 + part/8} wide 0.0624375 at V {@code 0.5}, the passed colour as
     * the tint (divided by 1.8 under the colour-blind config). The code-only jar
     * has no particle bytes to blit, so the tint lands as a 16 px block — the
     * colour, the point and the animation are the original's.
     */
    private void drawOrbAt(final GuiGraphics graphics, final int x, final int y, final int colour) {
        final int tick = clientTicks();
        final boolean colourBlind = false; // ThaumcraftConfig.canGoBangin; port default (BD row)
        final int tint = colourBlind
                ? ContainerLayout.withAlpha(0x000000, 0.0F)
                : colour;
        if (AspectTagRenderer.tagTextureSize(PARTICLE_SHEET).isEmpty()) {
            graphics.fill(x, y, x + ContainerLayout.RT_ORB_SIZE, y + ContainerLayout.RT_ORB_SIZE, tint);
            return;
        }
        ScreenPanel.drawSheet(graphics, PARTICLE_SHEET, 0, 0,
                x, y,
                Math.round(ContainerLayout.orbFrameU(tick) * PARTICLE_SHEET_SIZE),
                Math.round(ContainerLayout.RT_ORB_V_BASE * PARTICLE_SHEET_SIZE),
                Math.round(ContainerLayout.RT_ORB_SPAN * PARTICLE_SHEET_SIZE),
                Math.round(ContainerLayout.RT_ORB_SPAN * PARTICLE_SHEET_SIZE),
                tint);
    }

    /** The particle sheet the original's orb reads ({@code ParticleEngine.particleTexture}). */
    private static final ResourceLocation PARTICLE_SHEET =
            ResourceLocation.withDefaultNamespace("textures/particle/particles.png");
    /** Its 1.21.1 size, in texels — the UV spans are quoted as fractions of it. */
    private static final int PARTICLE_SHEET_SIZE = 128;

    // ------------------------------------------------------------- the tooltip

    @Override
    public void render(final GuiGraphics graphics, final int mouseX, final int mouseY,
                       final float partialTick) {
        refreshModel();
        super.render(graphics, mouseX, mouseY, partialTick);
        drawDraggedAspect(graphics, mouseX, mouseY);
        renderCopyCostPlate(graphics, mouseX, mouseY);
        renderAspectTooltip(graphics, mouseX, mouseY);
        renderOutOfInk(graphics);
    }

    /**
     * The window reads its state every frame: the note in the notes slot (the
     * original's {@code ResearchManager.getData(contents[1])}, {@code :82-84}),
     * the synced knowledge attachment, and the table's bonus rows — and it drops
     * a well whose aspect can no longer be paid, the original's own frame rule
     * ({@code :292-302}).
     */
    private void refreshModel() {
        this.model.setNote(ResearchNoteMenu.noteOf(this.menu.getSlot(ResearchTableMenu.SLOT_NOTES).getItem()));
        this.model.setKnowledge(clientKnowledge());
        this.model.setPoolBonus(tableBonusByTag());
        this.model.clearUnpayableSelections();
    }

    /** The original's dragged tag ({@code :145-149}): the orb at the cursor, tinted with the aspect's colour. */
    private void drawDraggedAspect(final GuiGraphics graphics, final int mouseX, final int mouseY) {
        final String dragged = this.model.draggedAspect();
        if (dragged == null) {
            return;
        }
        final Aspect draggedAspect = Aspect.getAspect(dragged);
        // :147 — drawOrb(mx - 8, my - 8, this.draggedAspect.getColor()).
        drawOrbAt(graphics, mouseX - 8, mouseY - 8,
                draggedAspect == null ? TEXT_WHITE : draggedAspect.getColor());
    }

    /**
     * The copy-cost plate ({@code :104-130}): shown while the cursor is inside
     * the camera plate's 24x24 box, on a window that can copy. Its header is
     * {@code tc.research.copy} at {@code (100,12)} and its plate is the sheet's
     * {@code (184,224)} 48x16 at {@code (100,21)}; the cost tags hang to its
     * right, one per 16 px, each the entry's tag with the note's copy count
     * added, in the entry's sorted-tag order.
     */
    private void renderCopyCostPlate(final GuiGraphics graphics, final int mouseX, final int mouseY) {
        if (!canDuplicate()) {
            return;
        }
        final int relX = mouseX - this.leftPos;
        final int relY = mouseY - this.topPos;
        if (!ContainerLayout.inRect(relX, relY, NoteScreenModel.DUPE_X, NoteScreenModel.DUPE_Y,
                NoteScreenModel.DUPE_SIZE, NoteScreenModel.DUPE_SIZE)) {
            return;
        }
        final Map<String, Integer> costs = copyCosts();
        if (costs.isEmpty()) {
            return;
        }
        final int plateX = this.leftPos + NoteScreenModel.COPY_PANEL_X;
        final int plateY = this.topPos + NoteScreenModel.COPY_PANEL_Y;
        if (!ScreenPanel.drawSheet(graphics, ContainerLayout.RT_SHEET, this.leftPos, this.topPos,
                NoteScreenModel.COPY_PANEL_X, NoteScreenModel.COPY_PANEL_Y,
                ContainerLayout.RT_COPY_PLATE_U, ContainerLayout.RT_COPY_PLATE_V,
                NoteScreenModel.COPY_PANEL_W, NoteScreenModel.COPY_PANEL_H)) {
            ScreenPanel.fillPlate(graphics, this.leftPos, this.topPos,
                    NoteScreenModel.COPY_PANEL_X, NoteScreenModel.COPY_PANEL_Y,
                    NoteScreenModel.COPY_PANEL_W, NoteScreenModel.COPY_PANEL_H, PLATE_FALLBACK);
        }
        graphics.drawString(this.font, Component.translatable(NoteScreenModel.COPY_HEADER_KEY),
                plateX, this.topPos + NoteScreenModel.COPY_HEADER_Y, TEXT_WHITE);
        int count = 0;
        final int ticks = clientTicks();
        for (final Map.Entry<String, Integer> cost : costs.entrySet()) {
            final int tagX = this.leftPos + NoteScreenModel.COPY_TAG_X
                    + NoteScreenModel.COPY_TAG_STEP * count;
            AspectTagRenderer.drawTag(graphics, this.font, tagX, plateY,
                    Aspect.getAspect(cost.getKey()), cost.getValue(), 0, 1.0F, false, ticks);
            count++;
        }
    }

    /**
     * The plate's costs: the note's research entry's tags with the note's copy
     * count added to each ({@code :115-119}), in the entry's tag order. Empty
     * when the graph does not know the note's key — the same arm that refuses
     * the copy.
     */
    private Map<String, Integer> copyCosts() {
        final Map<String, Integer> costs = new LinkedHashMap<>();
        final ResearchNoteData note = this.model.note();
        if (note == null) {
            return costs;
        }
        final ResearchEntryData entry = ResearchManager.graph().entry(note.key());
        if (entry == null || entry.tags() == null) {
            return costs;
        }
        for (final ResearchEntryData.AspectTag tag : entry.tags()) {
            costs.put(tag.aspect(), tag.amount() + note.copies());
        }
        return costs;
    }

    /**
     * The original's aspect tooltip ({@code drawAspectText}, {@code :313-380}):
     * a hovered grid cell names the aspect and lists its components (the
     * original shows {@code getName()} + {@code getLocalizedDescription()} — the
     * port ships no per-aspect lang keys, so it names the tag and its components
     * and says so); with RESEARCHER1 and a non-primal hover, the component
     * preview opens: two {@code _back.png} plates scaled 1.25 at the cursor plus
     * {@code (6,6)} / {@code (24,6)} and the two component tags at
     * {@code (8,8)} / {@code (26,8)}. A hovered select well has its own arm
     * ({@code :360-379}).
     */
    private void renderAspectTooltip(final GuiGraphics graphics, final int mouseX, final int mouseY) {
        final int relX = mouseX - this.leftPos;
        final int relY = mouseY - this.topPos;
        final String hovered = this.model.aspectAt(relX, relY, true);
        if (hovered != null) {
            final List<Component> lines = new ArrayList<>();
            lines.add(Component.literal(hovered));
            final NoteScreenModel.Combination preview = this.model.shiftCombinePreview(hovered);
            preview.cost().forEach((tag, amount) ->
                    lines.add(Component.literal(tag).append(Component.literal(" x" + amount))));
            if (preview.resultTag() != null) {
                lines.add(Component.literal("= " + preview.resultTag()));
            }
            drawTooltipBlock(graphics, mouseX, mouseY - 8, lines);
            final Aspect hoveredAspect = Aspect.getAspect(hovered);
            if (this.menu.knowsResearcher1() && hoveredAspect != null && !hoveredAspect.isPrimal()) {
                drawComponentPreview(graphics, mouseX, mouseY, preview, relX, relY);
            }
            return;
        }
        final String well = this.model.selectSlotAt(relX, relY);
        if (well != null) {
            drawTooltipBlock(graphics, mouseX, mouseY - 8, List.of(Component.literal(well)));
        }
    }

    /** The RESEARCHER1 component preview ({@code :331-350}), tags and plates. */
    private void drawComponentPreview(final GuiGraphics graphics, final int mouseX, final int mouseY,
                                      final NoteScreenModel.Combination preview, final int relX,
                                      final int relY) {
        final List<String> tags = new ArrayList<>(preview.cost().keySet());
        if (tags.isEmpty()) {
            return;
        }
        for (int index = 0; index < 2; index++) {
            final int plateX = mouseX + (index == 0
                    ? ContainerLayout.RT_PREVIEW_BACK1_X : ContainerLayout.RT_PREVIEW_BACK2_X);
            final int plateY = mouseY + ContainerLayout.RT_PREVIEW_BACK_Y;
            if (!drawScaledPlate(graphics, plateX, plateY)) {
                ScreenPanel.fillArea(graphics, 0, 0, plateX, plateY,
                        Math.round(ContainerLayout.RT_PREVIEW_QUAD * ContainerLayout.RT_PREVIEW_SCALE),
                        Math.round(ContainerLayout.RT_PREVIEW_QUAD * ContainerLayout.RT_PREVIEW_SCALE),
                        ContainerLayout.withAlpha(HEX_PLATE_FALLBACK, 0.75F));
            }
        }
        final int ticks = clientTicks();
        for (int index = 0; index < tags.size() && index < 2; index++) {
            final int tagX = mouseX + (index == 0
                    ? ContainerLayout.RT_PREVIEW_TAG1_X : ContainerLayout.RT_PREVIEW_TAG2_X);
            AspectTagRenderer.drawTag(graphics, this.font, tagX, mouseY + ContainerLayout.RT_PREVIEW_TAG_Y,
                    Aspect.getAspect(tags.get(index)), 0.0F, ticks);
        }
    }

    /**
     * One plate of the preview: {@code _back.png}'s 16 px quad under a 1.25
     * scale ({@code :335-340}) — 20 px on screen.
     */
    private boolean drawScaledPlate(final GuiGraphics graphics, final int x, final int y) {
        final int sheet = AspectTagRenderer.tagTextureSize(ContainerLayout.ASPECT_BACK_SHEET).orElse(0);
        if (sheet <= 0) {
            return false;
        }
        final int size = Math.round(ContainerLayout.RT_PREVIEW_QUAD * ContainerLayout.RT_PREVIEW_SCALE);
        ScreenPanel.drawSheet(graphics, ContainerLayout.ASPECT_BACK_SHEET, 0, 0,
                x, y, 0, 0, size, size);
        return true;
    }

    /** The original's tooltip box, drawn at the cursor ({@code drawCustomTooltip}). */
    private void drawTooltipBlock(final GuiGraphics graphics, final int x, final int y,
                                  final List<Component> lines) {
        int width = 0;
        for (final Component line : lines) {
            width = Math.max(width, this.font.width(line));
        }
        final int height = lines.size() * ContainerLayout.RT_NOTICE_LINE_GAP;
        graphics.fill(x - 3, y - 4, x + width + 3, y + height, 0xF0100002);
        int line = 0;
        for (final Component text : lines) {
            graphics.drawString(this.font, text, x, y + line * ContainerLayout.RT_NOTICE_LINE_GAP,
                    TEXT_LIGHT, true);
            line++;
        }
    }

    /**
     * The original's out-of-ink notice ({@code :213-228}): two shadowed white
     * lines centred on {@code (157,84)}, shown while the scribing slot is empty
     * or its tool is fully used.
     */
    private void renderOutOfInk(final GuiGraphics graphics) {
        if (!this.menu.isOutOfInk()) {
            return;
        }
        final Component first = Component.translatable("tile.researchtable.noink.0");
        final Component second = Component.translatable("tile.researchtable.noink.1");
        final int widest = Math.max(this.font.width(first.getString()),
                this.font.width(second.getString()));
        final int x = this.leftPos + ContainerLayout.researchTableNoInkX(widest);
        guiDrawCentered(graphics, first, x, this.topPos + ContainerLayout.RT_NOINK_Y);
        guiDrawCentered(graphics, second, x,
                this.topPos + ContainerLayout.RT_NOINK_Y + ContainerLayout.RT_NOTICE_LINE_GAP);
    }

    private void guiDrawCentered(final GuiGraphics graphics, final Component text, final int x, final int y) {
        graphics.drawString(this.font, text, x, y, ContainerLayout.RT_NOTICE_COLOUR, true);
    }

    // ------------------------------------------------------------------ the input

    /**
     * The original's {@code mouseClicked} ({@code :623-724}): {@code super}
     * first, then the arm chain behind the two button cooldowns. The chain's
     * order, gates and sounds are {@link NoteScreenModel}'s; this window applies
     * the consequences on its own channels — the combine and the shift-compound
     * send the original's aspect-combination packet, the erase sends the
     * original's aspect-place packet with no tag, the copy plate rides the
     * container's own button (the original's {@code sendAnimationRequest(...,1,5)}
     * → {@code ContainerResearchTable.case 5: tileEntity.duplicate(player)}).
     * The press arm runs after the chain: it lifts the payable tag under the
     * cursor out of the pool and plays one {@code hhoff} ({@code :138-144}).
     */
    @Override
    public boolean mouseClicked(final double mouseX, final double mouseY, final int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        if (button != 0 && button != 1) {
            return false;
        }
        final int relX = (int) mouseX - this.leftPos;
        final int relY = (int) mouseY - this.topPos;
        refreshModel();
        final NoteScreenModel.ClickAction action =
                this.model.clickAt(relX, relY, hasShiftDown(), Util.getNanos());
        playAll(action.sounds());
        switch (action) {
            case COMBINE -> sendCombination(this.model.select1(), this.model.select2());
            case PAGE_PREV, PAGE_NEXT -> {
                // The model moved the page; the rails are drawn by its gate.
            }
            case CLEAR_ONE, CLEAR_TWO -> {
                // The model cleared the well; the arm's sound is its own (one hhoff).
            }
            case ERASE -> {
                final Hex hex = this.model.eraseTarget(relX, relY);
                if (hex != null) {
                    // :726-740 — the erase arm sends the place packet with no aspect.
                    sendPlacement(hex, Optional.empty());
                }
            }
            case DUPLICATE -> {
                if (this.minecraft != null && this.minecraft.gameMode != null) {
                    this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId,
                            ResearchTableMenu.BUTTON_DUPLICATE);
                }
            }
            case SHIFT_COMBINE -> {
                final String tag = this.model.aspectAt(relX, relY, true);
                final List<String> components = this.model.componentTagsOf(tag);
                if (components.size() == 2) {
                    // :694-718 — the shortcut sends the two components, each with
                    // its own "paid from the table" flag.
                    sendCombination(components.get(0), components.get(1));
                }
            }
            case REFUSED, NONE -> {
                // The original plays nothing on a refused arm.
            }
        }
        playAll(this.model.pressAt(relX, relY).sounds());
        return true;
    }

    /**
     * The release arm ({@code :150-208}): the drag writes on an empty hex, drops
     * in a select well, is picked up on its own pool cell, or cancels. Each arm
     * plays the original's own sounds, in the original's order.
     */
    @Override
    public boolean mouseReleased(final double mouseX, final double mouseY, final int button) {
        if (button != 0) {
            return super.mouseReleased(mouseX, mouseY, button);
        }
        final int relX = (int) mouseX - this.leftPos;
        final int relY = (int) mouseY - this.topPos;
        final String dragged = this.model.draggedAspect();
        final NoteScreenModel.Drop drop = this.model.releaseAt(relX, relY);
        playAll(drop.sounds());
        if (drop.kind() == NoteScreenModel.DropKind.HEX) {
            final Hex hex = Hex.fromKey(drop.hexKey());
            // :156-172 — the write arm sends the aspect onto the grid.
            sendPlacement(hex, Optional.ofNullable(dragged));
        } else if (drop.kind() == NoteScreenModel.DropKind.NOTHING) {
            this.model.cancelDrag();
        }
        return true;
    }

    /**
     * The original's press: send the aspect pair to the server, clear both wells
     * and arm the 200 ms cooldown. The payload is the port's decoding of
     * {@code PacketAspectCombinationToServer(x, y, z, aspect1, aspect2, ab1, ab2)}
     * — the table's position, the two tags, and the two "paid from the table"
     * flags, read from the synced bonus rows.
     */
    private void sendCombination(final String first, final String second) {
        if (first == null || second == null) {
            return;
        }
        PacketDistributor.sendToServer(new AspectCombinationToServerPayload(
                this.menu.table().getBlockPos(),
                first,
                second,
                this.model.bonusFor(first) > 0,
                this.model.bonusFor(second) > 0));
        this.model.setSelect1(null);
        this.model.setSelect2(null);
    }

    /** The original's {@code PacketAspectPlaceToServer} for this table. */
    private void sendPlacement(final Hex hex, final Optional<String> tag) {
        PacketDistributor.sendToServer(new AspectPlaceToServerPayload(
                this.menu.table().getBlockPos(), tag, hex.q(), hex.r()));
    }

    // ------------------------------------------------------------- the seams

    /**
     * The table's bonus for every discovered tag, from the menu's synced rows —
     * the original reads {@code tile.bonusAspects} ({@code :274,282,294,700,754}),
     * this window reads the container that mirrors it.
     */
    private Map<String, Integer> tableBonusByTag() {
        final Map<String, Integer> bonus = new LinkedHashMap<>();
        for (int row = 0; row < ResearchTableMenu.MAX_ROWS; row++) {
            final Aspect aspect = this.menu.aspectAt(row);
            if (aspect == null) {
                continue;
            }
            final int amount = this.menu.bonusAt(row);
            if (amount > 0) {
                bonus.put(aspect.getTag(), amount);
            }
        }
        return bonus;
    }

    /** The player's pool for a tag, read from the menu's synced rows. */
    private int menuPoolAt(final String tag) {
        for (int row = 0; row < ResearchTableMenu.MAX_ROWS; row++) {
            final Aspect aspect = this.menu.aspectAt(row);
            if (aspect != null && aspect.getTag().equals(tag)) {
                return this.menu.poolAt(row);
            }
        }
        return 0;
    }

    /**
     * The knowledge the grid gates read: the synced player attachment, which is
     * the original's own source for the pool ({@code :743}'s
     * {@code getPlayerKnowledge().getAspectsDiscovered(username)}). The amounts
     * this window DRAWS come from the menu's rows; this feeds the shared
     * payable/paging gates, which the note window reads the same way.
     */
    private PlayerKnowledgeData clientKnowledge() {
        final net.minecraft.client.player.LocalPlayer player =
                Minecraft.getInstance().player;
        if (player == null) {
            return PlayerKnowledgeData.empty();
        }
        final PlayerKnowledgeData knowledge = player.getData(ModAttachments.PLAYER_KNOWLEDGE);
        return knowledge == null ? PlayerKnowledgeData.empty() : knowledge;
    }

    /**
     * The animation clock: the original reads the client player's tick counter
     * ({@code :434}, {@code :860}, {@code :870}). 0 with no player, which only
     * ever parks the animation.
     */
    private int clientTicks() {
        final net.minecraft.client.player.LocalPlayer player = Minecraft.getInstance().player;
        return player == null ? 0 : player.tickCount;
    }

    /**
     * Play one arm's whole sound list, in order. The LIST and every entry's
     * volume and pitch are the model's ({@link NoteScreenModel.ClickAction#sounds()},
     * {@link NoteScreenModel.Drop#sounds()}, {@link NoteScreenModel.Press#sounds()});
     * the values are the reference's own, cited there, not tuned guesses.
     */
    private void playAll(final List<NoteScreenModel.UiSound> sounds) {
        for (final NoteScreenModel.UiSound sound : sounds) {
            play(sound);
        }
    }

    /** The one mapping from the model's sound table to the port's registered events. */
    private void play(final NoteScreenModel.UiSound sound) {
        final net.minecraft.sounds.SoundEvent event = switch (sound.soundPath()) {
            case "cameraclack" -> ModSounds.CAMERACLACK.get();
            case "hhoff" -> ModSounds.HHOFF.get();
            case "hhon" -> ModSounds.HHON.get();
            case "write" -> ModSounds.WRITE.get();
            case "erase" -> ModSounds.ERASE.get();
            case "key" -> ModSounds.KEY.get();
            default -> null;
        };
        if (event == null) {
            return;
        }
        // The original's random pitch: 1 + rand * 0.1 (:795, :840 — hhoff and erase).
        final float pitch = sound.pitchRandomised()
                ? 1.0F + net.minecraft.util.RandomSource.createNewThreadLocalInstance().nextFloat() * 0.1F
                : sound.pitch();
        Minecraft.getInstance().getSoundManager()
                .play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(event, pitch, sound.volume()));
    }

    /**
     * A plate of the window's sheet, with the flat stand-in the code-only jar
     * draws in its place (D-004).
     */
    private void drawPlate(final GuiGraphics graphics, final int x, final int y,
                           final int width, final int height, final int u, final int v) {
        if (!ScreenPanel.drawSheet(graphics, ContainerLayout.RT_SHEET, this.leftPos, this.topPos,
                x, y, u, v, width, height)) {
            ScreenPanel.fillPlate(graphics, this.leftPos, this.topPos, x, y, width, height,
                    PLATE_FALLBACK);
        }
    }

    /**
     * The veil's sheet quad ({@code :540-546}): {@code _unknown.png} over the
     * tag's 16 px box; the flat fallback is a black plate at the original's 0.5.
     */
    private void drawAspectSheetQuad(final GuiGraphics graphics, final ResourceLocation sheet,
                                     final int x, final int y, final float alpha) {
        final int sheetSize = AspectTagRenderer.tagTextureSize(sheet).orElse(0);
        if (sheetSize > 0) {
            ScreenPanel.drawSheet(graphics, sheet, 0, 0, x, y, 0, 0,
                    ContainerLayout.TAG_SIZE, ContainerLayout.TAG_SIZE,
                    ContainerLayout.withAlpha(0xFFFFFF, alpha));
            return;
        }
        graphics.fill(x, y, x + ContainerLayout.TAG_SIZE, y + ContainerLayout.TAG_SIZE,
                ContainerLayout.withAlpha(0x000000, alpha));
    }
}
