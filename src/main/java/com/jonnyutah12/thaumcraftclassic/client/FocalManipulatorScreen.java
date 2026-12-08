package com.jonnyutah12.thaumcraftclassic.client;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import com.jonnyutah12.thaumcraftclassic.api.foci.FocusUpgradeType;
import com.jonnyutah12.thaumcraftclassic.aspect.Aspect;
import com.jonnyutah12.thaumcraftclassic.aspect.AspectList;
import com.jonnyutah12.thaumcraftclassic.foci.FocusUpgradeList;
import com.jonnyutah12.thaumcraftclassic.items.foci.ItemFocus;
import com.jonnyutah12.thaumcraftclassic.menus.FocalManipulatorMenu;
import com.jonnyutah12.thaumcraftclassic.player.ModAttachments;
import com.jonnyutah12.thaumcraftclassic.player.PlayerKnowledgeData;
import com.jonnyutah12.thaumcraftclassic.research.ResearchManager;
import com.jonnyutah12.thaumcraftclassic.sound.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;

/**
 * The focal manipulator's window (content-mapping.csv
 * {@code thaumcraft:gui_focal_manupulator}, gui_id 20; original
 * {@code thaumcraft.client.gui.GuiFocalManipulator}, 494 lines — the largest
 * GUI in the original — over {@code ContainerFocalManipulator} and
 * {@code TileFocalManipulator}).
 *
 * <p><b>What the original drew</b>, in its own draw order
 * ({@code GuiFocalManipulator.func_146976_a}, :122-249): the 192x233
 * {@code gui_wandtable.png} sheet (:47-48, :130); the selected-upgrade
 * highlight, sheet (200,0) 16x16 over the offered icon it marks (:141-148);
 * inside {@code rank > 0 && selected >= 0 && focus != null} the confirm bar
 * (sheet (8,240) 96x8 at (48,88), only while {@code size == 0} and
 * {@code rank * 8 <= experienceLevel}, :150-154), the vis-to-xp arrow (sheet
 * (200,16) at (108,59), :156), the draining progress segments (sheet
 * (112+start,240), width {@code amount / size * 96}, tinted the aspect's own
 * colour at alpha 0.9, :158-176), the xp readout at (125,64) red-while-short
 * (:178) and the 0.5-scaled aspect list at (49, 68 - count*2.5) with the
 * amount at {@code amount / 100.0} under {@code DecimalFormat("#######.#")}
 * (:179-197); then the offered-upgrade icons at (48+16a, 104) (:220-228) and
 * the applied-upgrade icons at (56+16a, 32) (:238-246), both bound to the
 * upgrade's {@code textures/foci/<tag>.png} and drawn as full 16x16 quads
 * ({@code UtilsFX.drawTexturedQuadFull}, :552-560). The tooltips (:55-120):
 * the upgrade name (dark purple, underlined) + text at the FIXED position
 * (xSize-36, 24) = (156,24) via {@code drawHoveringTextFixed}, and the
 * mouse-following {@code wandtable.text1/2/3} lines over the vis-cost box
 * (48,48) 36x36, the xp-cost box (108,58) 36x16 and the confirm bar (gated
 * like its draw). The clicks (:307-355): the confirm box sends the container's
 * button channel with {@code this.selected} — the upgrade id — and plays
 * {@code thaumcraft:cameraclack} at volume 0.4 (:320-321, :357-370); an
 * offered-icon click toggles the selection, previews the cost
 * ({@code 200 * 2^(rank-1)} per cost aspect, reduced to primals, :329-347) and
 * plays the same click; both arms are gated on {@code size == 0}.</p>
 *
 * <p><b>State.</b> The original held the tile and read
 * {@code size/rank/upgrade/aspects} off it directly; this screen reads the
 * menu's BD-157 channel (the write-back half of which TC-M7-04-m3-d repaired
 * — see {@link FocalManipulatorMenu}). The minigame's rank, applied list and
 * offered list are pure functions of the focus stack's upgrade component
 * ({@code gatherInfo}, :251-283), so they are recomputed every frame instead
 * of cached behind the original's client {@code reset} flag — BD-156's
 * "the GUI refreshes without a flag". {@code selected} and the preview
 * ledger are the only carried state: {@code selected} initialises from data
 * slot 2 when a craft is in flight (the constructor's :49-52), re-asserts on
 * the size 0-to-positive transition, and clears on the positive-to-zero
 * transition, on the focus slot emptying, and on the focus stack's contents
 * changing (the reset flag's three triggers, :131-139). The hellbat rule's
 * VAMPBAT research flag rides the synced {@code PLAYER_KNOWLEDGE} attachment
 * read straight off the player — the original's {@code canApplyUpgrade(stack,
 * player, ...)} read the player directly too (:274), and
 * {@code ResearchTableScreen}/{@code ThaumonomiconScreen} established this
 * client read; data slot 3 is NOT it (the menu computes that slot from
 * FOCALMANIPULATION, which the use gate already guarantees — see the card
 * comment).</p>
 *
 * <p><b>Art.</b> Every texel here is ARR-overlay (D-004): the sheet branch
 * blits {@code gui_wandtable.png}'s own regions through
 * {@link ScreenPanel#drawSheet} (which gates on the bytes), and the code-only
 * jar draws the documented flat stand-ins at the same geometry — the sampled
 * confirm-bar green and highlight wash
 * ({@link ContainerLayout#FOCAL_CONFIRM_FILL}, measured off the reference
 * sheet), framed boxes for the arrow and the icons, and the aspect's own
 * colour at 0.9 for the segments (the {@code AspectTagRenderer} fallback
 * idiom). The sheet bakes the slot rectangles in (measured), so the fallback
 * frames the slots and the sheet branch does not — the Thaumatorium rule. The
 * sparkle streams (:166-173, :200-216, :285-305, :372-394) landed with the FX
 * card (t_672932c2, closing BD-158): {@link FocalSparkles} carries the spawn
 * geometry, the timing and the frame walk as pure math, the screen carries the
 * original's time-keyed map (:42 — two sparkles in the same millisecond
 * overwrite, the original's own quirk), the overlay path blits the sliced
 * {@code sparkle_<frame>.png} cell (cells 112..120, the v=0.4375 row both the
 * GUI and the tile's stream index) through {@link ScreenPanel#drawSprite}'s
 * bytes gate and the code-only jar stands the quad in with a brighter tint at
 * a reduced alpha — the additive {@code glBlendFunc(770, 1)} has no 1.21.1 GUI
 * path (the BD-54 family); BD-158's row records the choice.</p>
 *
 * <p><b>Not proved here:</b> rendered pixels (the game-test harness is a
 * dedicated server and never fires {@code RegisterMenuScreensEvent}). The
 * geometry, the hitboxes, the colour gates and the channel wiring are pinned
 * by {@code ContainerLayoutTest}, the two {@code FocalManipulatorGameTest}
 * seam probes and {@code MenuTypeScreenCoverageTest}.</p>
 */
@OnlyIn(Dist.CLIENT)
public class FocalManipulatorScreen extends AbstractContainerScreen<FocalManipulatorMenu> {

    /** The lang key of the focal manipulator menu (already shipped for the menu type). */
    static final String TITLE_KEY = "container.thaumcraft.gui_focal_manupulator";

    /** The carried minigame state: the selection and its preview (the original's :34, :41). */
    private int selected = -1;
    private AspectList preview = new AspectList();
    /** The last frame's {@code size}, for the reset transitions (:131-139). */
    private int lastSize = -1;
    /** The last frame's focus stack, for the reset flag's slot-change trigger. */
    private ItemStack lastFocus = ItemStack.EMPTY;

    // --- the sparkle streams (GuiFocalManipulator :36-42, landed by t_672932c2) ---

    /** The frame's wall-clock ms — the original's {@code time} (:36, set at :123). */
    private long time;
    /** The idle stream's next deadline — the original's {@code nextSparkle} (:37). */
    private long nextSparkle;
    /**
     * The live sparkles keyed by spawn millisecond — the original's
     * {@code HashMap<Long, Sparkle>} (:42). The time key is the original's own:
     * two sparkles spawned in the same millisecond overwrite each other, and
     * the screen keeps the field shape so the quirk survives.
     */
    private final HashMap<Long, FocalSparkles.Sparkle> sparkles = new HashMap<>();

    /** The per-frame derivation of {@code gatherInfo} (:251-283) — pure reads of the synced stack. */
    private record Minigame(ItemStack focus, ItemFocus itemFocus, int rank,
                            List<FocusUpgradeType> applied, List<FocusUpgradeType> possible) {
    }

    public FocalManipulatorScreen(final FocalManipulatorMenu menu, final Inventory inventory,
                                  final Component title) {
        super(menu, inventory, title.getString().isEmpty() ? Component.translatable(TITLE_KEY) : title);
        this.imageWidth = ContainerLayout.FOCAL_PANEL_WIDTH;
        this.imageHeight = ContainerLayout.FOCAL_PANEL_HEIGHT;
        this.titleLabelX = ContainerLayout.titleLabelX();
        this.titleLabelY = ContainerLayout.titleLabelY();
        this.inventoryLabelX = ContainerLayout.titleLabelX();
        this.inventoryLabelY = ContainerLayout.inventoryLabelY(ContainerLayout.FOCAL_PLAYER_GRID_TOP);
        // Original constructor (:49-52): a craft in flight re-selects its upgrade.
        // Before the first sync the client tile reads idle, so the first frame
        // with size > 0 re-asserts it (the transition below) — the same value
        // either way.
        if (this.menu.focalData().get(0) > 0) {
            this.selected = this.menu.focalData().get(2);
        }
    }

    @Override
    public void render(final GuiGraphics guiGraphics, final int mouseX, final int mouseY,
                       final float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        this.renderMinigameTooltips(guiGraphics, mouseX, mouseY);
        // The sparkle pass is the last draw — the original ran it in the
        // foreground layer (func_146979_b) at z = 200, over everything (:377).
        this.renderSparkles(guiGraphics);
    }

    // ------------------------------------------------------------------ the frame

    @Override
    protected void renderBg(final GuiGraphics guiGraphics, final float partialTick,
                            final int mouseX, final int mouseY) {
        // The original's first statement (:123): the frame's wall clock, which
        // both sparkle streams' timing keys off.
        this.time = System.currentTimeMillis();
        final Minigame game = this.minigame();
        this.applyResetTransitions(game);

        // The panel: the original's sheet where the bytes are (the overlay
        // build), the flat stand-in where they are not (D-004, BD-37). The
        // sheet bakes the slot rectangles in, so the frames belong to the
        // fallback only — the Thaumatorium rule.
        if (!ScreenPanel.drawSheet(guiGraphics, ContainerLayout.FOCAL_SHEET, this.leftPos, this.topPos,
                0, 0, ContainerLayout.FOCAL_SHEET_U, ContainerLayout.FOCAL_SHEET_V,
                ContainerLayout.FOCAL_SHEET_W, ContainerLayout.FOCAL_SHEET_H)) {
            ScreenPanel.drawWideCroppedBackground(guiGraphics, this.leftPos, this.topPos,
                    ContainerLayout.FOCAL_PLAYER_GRID_TOP, ContainerLayout.FOCAL_PANEL_WIDTH,
                    ContainerLayout.FOCAL_PANEL_HEIGHT);
            for (final Slot slot : this.menu.slots) {
                ScreenPanel.frameSlot(guiGraphics, this.leftPos, this.topPos, slot);
            }
        }

        // The selection highlight over the offered icon it marks (:141-148).
        if (game.rank() > 0) {
            for (int a = 0; a < game.possible().size(); a++) {
                if (this.selected == game.possible().get(a).id()) {
                    final int x = ContainerLayout.FOCAL_ICON_X + a * ContainerLayout.FOCAL_ICON_PITCH;
                    if (!ScreenPanel.drawSheet(guiGraphics, ContainerLayout.FOCAL_SHEET, this.leftPos,
                            this.topPos, x, ContainerLayout.FOCAL_ICON_Y,
                            ContainerLayout.FOCAL_HIGHLIGHT_U, ContainerLayout.FOCAL_HIGHLIGHT_V,
                            ContainerLayout.FOCAL_ICON_SIZE, ContainerLayout.FOCAL_ICON_SIZE)) {
                        ScreenPanel.fillArea(guiGraphics, this.leftPos, this.topPos,
                                x, ContainerLayout.FOCAL_ICON_Y,
                                ContainerLayout.FOCAL_ICON_SIZE, ContainerLayout.FOCAL_ICON_SIZE,
                                ContainerLayout.FOCAL_HIGHLIGHT_FILL);
                    }
                }
            }
        }

        // The cost block (:150-198): rank > 0, a selection, and a focus in place.
        if (game.rank() > 0 && this.selected >= 0 && !game.focus().isEmpty()) {
            this.renderCostBlock(guiGraphics, game);
        }

        // The offered icons (:220-228); the rank == 0 && focus arm of the
        // original's else-if (:229-234) needs no port — the recomputation
        // above IS the gatherInfo. The original's idle sparkle stream (:200-216)
        // shares this rank > 0 scope and fires before the icons draw.
        if (game.rank() > 0) {
            this.spawnIdleSparkle(game);
            for (int a = 0; a < game.possible().size(); a++) {
                this.drawUpgradeIcon(guiGraphics, game.possible().get(a),
                        ContainerLayout.FOCAL_ICON_X + a * ContainerLayout.FOCAL_ICON_PITCH,
                        ContainerLayout.FOCAL_ICON_Y);
            }
        }

        // The applied icons (:238-246) — always drawn, empty with no focus.
        for (int a = 0; a < game.applied().size(); a++) {
            this.drawUpgradeIcon(guiGraphics, game.applied().get(a),
                    ContainerLayout.FOCAL_APPLIED_X + a * ContainerLayout.FOCAL_ICON_PITCH,
                    ContainerLayout.FOCAL_APPLIED_Y);
        }
    }

    /** The confirm bar, arrow, progress segments, xp readout and aspect list (:150-198). */
    private void renderCostBlock(final GuiGraphics guiGraphics, final Minigame game) {
        final int size = this.menu.focalData().get(0);
        final int xp = game.rank() * 8;
        final int level = this.experienceLevel();

        // The confirm bar: only while idle and payable (:150-154).
        if (size == 0 && xp <= level) {
            if (!ScreenPanel.drawSheet(guiGraphics, ContainerLayout.FOCAL_SHEET, this.leftPos, this.topPos,
                    ContainerLayout.FOCAL_CONFIRM_X, ContainerLayout.FOCAL_CONFIRM_Y,
                    ContainerLayout.FOCAL_CONFIRM_U, ContainerLayout.FOCAL_CONFIRM_V,
                    ContainerLayout.FOCAL_CONFIRM_WIDTH, ContainerLayout.FOCAL_CONFIRM_HEIGHT)) {
                ScreenPanel.fillPlate(guiGraphics, this.leftPos, this.topPos,
                        ContainerLayout.FOCAL_CONFIRM_X, ContainerLayout.FOCAL_CONFIRM_Y,
                        ContainerLayout.FOCAL_CONFIRM_WIDTH, ContainerLayout.FOCAL_CONFIRM_HEIGHT,
                        ContainerLayout.FOCAL_CONFIRM_FILL);
            }
        }

        // The vis-to-xp arrow (:156).
        if (!ScreenPanel.drawSheet(guiGraphics, ContainerLayout.FOCAL_SHEET, this.leftPos, this.topPos,
                ContainerLayout.FOCAL_ARROW_X, ContainerLayout.FOCAL_ARROW_Y,
                ContainerLayout.FOCAL_ARROW_U, ContainerLayout.FOCAL_ARROW_V,
                ContainerLayout.FOCAL_ICON_SIZE, ContainerLayout.FOCAL_ICON_SIZE)) {
            ScreenPanel.frameArea(guiGraphics, this.leftPos, this.topPos,
                    ContainerLayout.FOCAL_ARROW_X, ContainerLayout.FOCAL_ARROW_Y,
                    ContainerLayout.FOCAL_ICON_SIZE, ContainerLayout.FOCAL_ICON_SIZE);
        }

        // The draining progress segments (:158-176): the ledger against the
        // size frozen at craft start, each segment the aspect's own colour at
        // 0.9 over the sheet's grey strip. The sparkles the original emitted
        // from the bar's leading edge (:166-173) ride the same loop — one
        // 1/66 roll per aspect per frame, the aspect's own colour.
        final AspectList ledger = this.menu.ledger();
        if (ledger.size() > 0) {
            int start = 0;
            for (final Aspect aspect : ledger.getAspectsSorted()) {
                final int amount = ledger.getAmount(aspect);
                if (amount != 0) {
                    final int width = ContainerLayout.focalProgressWidth(amount, size);
                    final int colour = ContainerLayout.focalSegmentColour(aspect.getColor());
                    if (!ScreenPanel.drawSheet(guiGraphics, ContainerLayout.FOCAL_SHEET, this.leftPos,
                            this.topPos, ContainerLayout.FOCAL_CONFIRM_X + start,
                            ContainerLayout.FOCAL_CONFIRM_Y,
                            ContainerLayout.FOCAL_STRIP_U + start, ContainerLayout.FOCAL_STRIP_V,
                            width, ContainerLayout.FOCAL_CONFIRM_HEIGHT, colour)) {
                        ScreenPanel.fillArea(guiGraphics, this.leftPos, this.topPos,
                                ContainerLayout.FOCAL_CONFIRM_X + start, ContainerLayout.FOCAL_CONFIRM_Y,
                                width, ContainerLayout.FOCAL_CONFIRM_HEIGHT, colour);
                    }
                    start += width;
                    this.spawnDrainSparkle(start, game.rank(), aspect.getColor());
                }
            }
        }

        // The xp readout (:178): red while the level is short, green when payable.
        guiGraphics.drawString(this.font, Integer.toString(xp),
                this.leftPos + ContainerLayout.FOCAL_XP_TEXT_X,
                this.topPos + ContainerLayout.FOCAL_XP_TEXT_Y,
                ContainerLayout.focalXpColour(xp, level), false);

        // The aspect list (:179-197): the ledger during a craft, the selection's
        // preview otherwise — 0.5-scaled name + amount/100 rows. The original's
        // ±1 text outline is vanilla's single drop shadow elsewhere in this port
        // (BD-18 family); here the original drew no outline at all, so the rows
        // are plain.
        final AspectList al = size > 0 ? ledger : this.preview;
        int q = 0;
        for (final Aspect ax : al.getAspectsSorted()) {
            final var pose = guiGraphics.pose();
            pose.pushPose();
            pose.translate(this.leftPos + ContainerLayout.FOCAL_ASPECT_LIST_X,
                    this.topPos + ContainerLayout.FOCAL_ASPECT_LIST_Y - al.size() * 2.5, 0.0);
            pose.scale(ContainerLayout.FOCAL_ASPECT_LIST_SCALE, ContainerLayout.FOCAL_ASPECT_LIST_SCALE, 1.0F);
            guiGraphics.drawString(this.font, ax.getName(), 0,
                    q * ContainerLayout.FOCAL_ASPECT_LIST_ROW_PITCH, ax.getColor(), false);
            guiGraphics.drawString(this.font, ContainerLayout.focalAmountText(al.getAmount(ax)),
                    ContainerLayout.FOCAL_ASPECT_LIST_AMOUNT_X,
                    q * ContainerLayout.FOCAL_ASPECT_LIST_ROW_PITCH, ax.getColor(), false);
            pose.popPose();
            q++;
        }
    }

    /** One 16x16 upgrade icon: the overlay's foci sprite, or the framed box (BD-37). */
    private void drawUpgradeIcon(final GuiGraphics guiGraphics, final FocusUpgradeType type,
                                 final int x, final int y) {
        // Original: bind u.icon and draw the full quad (drawTexturedQuadFull,
        // UtilsFX.java:552-560); u.icon is "thaumcraft:textures/foci/<tag>.png"
        // (FocusUpgradeType.java:18-74, the port's FocusUpgradeType.tag()).
        final ResourceLocation icon = ResourceLocation.fromNamespaceAndPath(
                ThaumcraftClassic.MOD_ID, "textures/foci/" + type.tag() + ".png");
        if (!ScreenPanel.drawSheet(guiGraphics, icon, this.leftPos, this.topPos, x, y,
                0, 0, ContainerLayout.FOCAL_ICON_SIZE, ContainerLayout.FOCAL_ICON_SIZE)) {
            ScreenPanel.frameArea(guiGraphics, this.leftPos, this.topPos,
                    x, y, ContainerLayout.FOCAL_ICON_SIZE, ContainerLayout.FOCAL_ICON_SIZE);
        }
    }

    // ------------------------------------------------------------------ the sparkle streams

    /**
     * The world's random source — the original read {@code world.rand}
     * (:166, :202, :207-213) for both streams. Null only before the first
     * client level exists; the spawn sites skip then.
     */
    private net.minecraft.util.RandomSource sparkleRandom() {
        return this.minecraft != null && this.minecraft.level != null
                ? this.minecraft.level.random
                : null;
    }

    /**
     * The drain stream (:166-173): one {@code nextInt(66) == 0} roll per
     * aspect per frame, spawned at the bar's leading edge ({@code 48 + start}
     * AFTER this frame's segment), tinted the aspect's own colour, flying the
     * applied-icon row in nine frame steps.
     */
    private void spawnDrainSparkle(final int leadingEdge, final int rank, final int aspectRgb) {
        final net.minecraft.util.RandomSource rand = this.sparkleRandom();
        if (rand != null && FocalSparkles.drainRoll(rand)) {
            this.sparkles.put(this.time,
                    FocalSparkles.drainSparkle(this.time, leadingEdge, rank, aspectRgb));
        }
    }

    /**
     * The idle stream (:200-216): whenever the deadline passes, one sparkle
     * above the rank-th applied icon at the {@code size > 0 ? 10 : 500} +
     * {@code rand(200)} ms cadence, in the bluish-white roll, motionless.
     */
    private void spawnIdleSparkle(final Minigame game) {
        final net.minecraft.util.RandomSource rand = this.sparkleRandom();
        if (rand == null || !FocalSparkles.idleDue(this.time, this.nextSparkle)) {
            return;
        }
        this.nextSparkle = FocalSparkles.idleDeadline(this.time,
                this.menu.focalData().get(0) > 0, rand);
        this.sparkles.put(this.time, FocalSparkles.idleSparkle(rand, this.time, game.rank()));
    }

    /**
     * The frame walk + draw (:285-305): every live sparkle draws its current
     * frame, an elapsed 50 ms advances one frame and steps the position by the
     * motion, and a sparkle whose frame reaches 9 is removed. The original
     * iterated a snapshot of the key set (:287) so the in-loop remove/put is
     * safe — the same shape here.
     */
    private void renderSparkles(final GuiGraphics guiGraphics) {
        for (final Long key : List.copyOf(this.sparkles.keySet())) {
            FocalSparkles.Sparkle sparkle = this.sparkles.get(key);
            this.drawSparkle(guiGraphics, sparkle);
            if (sparkle.nextframe() < this.time) {
                sparkle = FocalSparkles.advance(sparkle, this.time);
            }
            if (FocalSparkles.expired(sparkle)) {
                this.sparkles.remove(key);
            } else {
                this.sparkles.put(key, sparkle);
            }
        }
    }

    /**
     * One sparkle quad (:372-394): the ±4 px box around the sparkle's
     * panel-relative position, the frame's sliced sheet cell through the bytes
     * gate at the original's colour and 0.9 alpha, or — code-only jar, no
     * particle-sheet bytes (D-004) — the brighter-tint reduced-alpha stand-in
     * (FocalSparkles' recorded choice; BD-158's row).
     */
    private void drawSparkle(final GuiGraphics guiGraphics, final FocalSparkles.Sparkle sparkle) {
        final int x = (int) sparkle.x() - FocalSparkles.QUAD_HALF;
        final int y = (int) sparkle.y() - FocalSparkles.QUAD_HALF;
        if (!ScreenPanel.drawSprite(guiGraphics, FocalSparkles.sprite(sparkle.frame()),
                this.leftPos, this.topPos, x, y, FocalSparkles.QUAD_SIZE,
                FocalSparkles.tint(sparkle))) {
            ScreenPanel.fillArea(guiGraphics, this.leftPos, this.topPos, x, y,
                    FocalSparkles.QUAD_SIZE, FocalSparkles.QUAD_SIZE,
                    FocalSparkles.standInTint(sparkle));
        }
    }

    // ------------------------------------------------------------------ the state

    /** {@code gatherInfo} (:251-283), recomputed per frame: pure reads of the synced stack. */
    private Minigame minigame() {
        final ItemStack focus = this.menu.getSlot(0).getItem();
        if (focus.isEmpty() || !(focus.getItem() instanceof final ItemFocus itemFocus)) {
            return new Minigame(focus, null, 0, List.of(), List.of());
        }
        final FocusUpgradeList upgrades = ItemFocus.upgrades(focus);
        final int rank = ContainerLayout.focalRank(upgrades);
        final List<FocusUpgradeType> applied = upgrades.appliedTypes();
        List<FocusUpgradeType> possible = List.of();
        if (rank > 0) {
            final FocusUpgradeType[] tree = itemFocus.getPossibleUpgradesByRank(focus, rank);
            if (tree != null) {
                // The original filtered through the player's research (:274);
                // the port's canApplyUpgrade takes the hellbat rule's VAMPBAT
                // flag, read off the synced attachment below.
                final boolean research = this.vampireBatsResearched();
                final List<FocusUpgradeType> offered = new ArrayList<>();
                for (final FocusUpgradeType type : tree) {
                    if (itemFocus.canApplyUpgrade(focus, type, rank, research)) {
                        offered.add(type);
                    }
                }
                possible = offered;
            }
        }
        return new Minigame(focus, itemFocus, rank, applied, possible);
    }

    /**
     * The reset transitions (:131-139), without the tile's client flag: the
     * craft ending clears the selection (the original's reset fired on
     * {@code table.rank < 0} at completion), an empty focus slot clears it,
     * and a focus whose contents changed clears it (the flag's
     * {@code setInventorySlotContents} trigger). A size 0-to-positive
     * transition re-asserts the in-flight upgrade (the constructor's :49-52,
     * for a window that opened onto a running craft before the first sync).
     */
    private void applyResetTransitions(final Minigame game) {
        // The reset flag's slot-change trigger FIRST: a focus whose contents
        // changed (or vanished) clears the selection. The sentinel's first-frame
        // EMPTY->focus transition is harmless — selected is -1 at open, or the
        // size transition below re-asserts it for a window that opened onto a
        // running craft whose sync already landed.
        if (game.focus().isEmpty() || focusChanged(this.lastFocus, game.focus())) {
            this.selected = -1;
            this.preview = new AspectList();
        }
        this.lastFocus = game.focus().copy();
        final int size = this.menu.focalData().get(0);
        if (size > 0 && this.lastSize <= 0) {
            // A craft began (or the window opened onto one): the original's
            // constructor selected the in-flight upgrade (:49-52).
            this.selected = this.menu.focalData().get(2);
        } else if (size <= 0 && this.lastSize > 0) {
            // The craft ended: the original's reset branch cleared selected.
            this.selected = -1;
            this.preview = new AspectList();
        }
        this.lastSize = size;
    }

    /** The slot-change test the original's reset flag encoded: item, count, upgrades. */
    private static boolean focusChanged(final ItemStack previous, final ItemStack current) {
        if (previous.isEmpty() != current.isEmpty()) {
            return true;
        }
        if (previous.isEmpty()) {
            return false;
        }
        return !ItemStack.isSameItem(previous, current)
                || previous.getCount() != current.getCount()
                || !Objects.equals(ItemFocus.upgrades(previous), ItemFocus.upgrades(current));
    }

    /** The hellbat rule's VAMPBAT flag (:274's player read): the synced knowledge attachment. */
    private boolean vampireBatsResearched() {
        if (this.minecraft == null || this.minecraft.player == null) {
            return false;
        }
        final PlayerKnowledgeData knowledge = this.minecraft.player.getData(ModAttachments.PLAYER_KNOWLEDGE);
        return knowledge != null
                && ResearchManager.isResearchComplete(knowledge,
                        com.jonnyutah12.thaumcraftclassic.api.foci.FocusUpgrades.VAMPIREBATS_RESEARCH);
    }

    private int experienceLevel() {
        return this.minecraft != null && this.minecraft.player != null
                ? this.minecraft.player.experienceLevel
                : 0;
    }

    // ------------------------------------------------------------------ the tooltips

    /**
     * The original's {@code updateScreen} (:55-120): the upgrade tooltips at
     * the FIXED position (156,24) — {@code drawHoveringTextFixed}'s own
     * (x+12, y-12) landing matches 1.21.1's {@code renderTooltip} — and the
     * mouse-following {@code wandtable.text1/2/3} lines over the three boxes,
     * the confirm bar's gated on the same rule its draw uses (:96).
     */
    private void renderMinigameTooltips(final GuiGraphics guiGraphics, final int mouseX, final int mouseY) {
        final Minigame game = this.minigame();
        final int relX = mouseX - this.leftPos;
        final int relY = mouseY - this.topPos;

        // The offered icons' tooltips, rank > 0 (:63-77).
        if (game.rank() > 0) {
            for (int a = 0; a < game.possible().size(); a++) {
                if (inBox(relX, relY,
                        ContainerLayout.FOCAL_ICON_X + a * ContainerLayout.FOCAL_ICON_PITCH,
                        ContainerLayout.FOCAL_ICON_Y,
                        ContainerLayout.FOCAL_ICON_SIZE, ContainerLayout.FOCAL_ICON_SIZE)) {
                    guiGraphics.renderTooltip(this.font, upgradeTooltip(game.possible().get(a)),
                            this.leftPos + ContainerLayout.FOCAL_TIP_X,
                            this.topPos + ContainerLayout.FOCAL_TIP_Y);
                }
            }
        }

        // The three cost-box tooltips, selected >= 0 (:79-105).
        if (this.selected >= 0) {
            if (inBox(relX, relY, ContainerLayout.FOCAL_VIS_TIP_X, ContainerLayout.FOCAL_VIS_TIP_Y,
                    ContainerLayout.FOCAL_VIS_TIP_SIZE, ContainerLayout.FOCAL_VIS_TIP_SIZE)) {
                guiGraphics.renderTooltip(this.font,
                        List.of(Component.translatable("wandtable.text1").getVisualOrderText()),
                        mouseX, mouseY);
            }
            if (inBox(relX, relY, ContainerLayout.FOCAL_XP_TIP_X, ContainerLayout.FOCAL_XP_TIP_Y,
                    ContainerLayout.FOCAL_XP_TIP_WIDTH, ContainerLayout.FOCAL_XP_TIP_HEIGHT)) {
                guiGraphics.renderTooltip(this.font,
                        List.of(Component.translatable("wandtable.text2").getVisualOrderText()),
                        mouseX, mouseY);
            }
            if (this.menu.focalData().get(0) == 0
                    && game.rank() * 8 <= this.experienceLevel()
                    && inBox(relX, relY, ContainerLayout.FOCAL_CONFIRM_X, ContainerLayout.FOCAL_CONFIRM_Y,
                            ContainerLayout.FOCAL_CONFIRM_WIDTH, ContainerLayout.FOCAL_CONFIRM_HEIGHT)) {
                guiGraphics.renderTooltip(this.font,
                        List.of(Component.translatable("wandtable.text3").getVisualOrderText()),
                        mouseX, mouseY);
            }
        }

        // The applied icons' tooltips (:107-119) — the same fixed-position card.
        for (int a = 0; a < game.applied().size(); a++) {
            if (inBox(relX, relY,
                    ContainerLayout.FOCAL_APPLIED_X + a * ContainerLayout.FOCAL_ICON_PITCH,
                    ContainerLayout.FOCAL_APPLIED_Y,
                    ContainerLayout.FOCAL_ICON_SIZE, ContainerLayout.FOCAL_ICON_SIZE)) {
                guiGraphics.renderTooltip(this.font, upgradeTooltip(game.applied().get(a)),
                        this.leftPos + ContainerLayout.FOCAL_TIP_X,
                        this.topPos + ContainerLayout.FOCAL_TIP_Y);
            }
        }
    }

    /** The upgrade card: dark-purple underlined name + the description (:70-71, :113-114). */
    private static List<FormattedCharSequence> upgradeTooltip(final FocusUpgradeType type) {
        return List.of(
                Component.translatable(type.nameKey())
                        .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.UNDERLINE)
                        .getVisualOrderText(),
                Component.translatable(type.textKey()).getVisualOrderText());
    }

    private static boolean inBox(final int x, final int y, final int boxX, final int boxY,
                                 final int width, final int height) {
        return x >= boxX && y >= boxY && x < boxX + width && y < boxY + height;
    }

    // ------------------------------------------------------------------ the clicks

    /**
     * The original's {@code func_73864_a} (:307-355): super handles the slots,
     * then the confirm box (gated {@code size == 0 && selected >= 0 &&
     * rank * 8 <= level}) sends the container's button channel with the
     * selected upgrade id — {@code FocalManipulatorMenu.clickMenuButton} is
     * the handler ({@code ContainerFocalManipulator.java:30-38}) — and an
     * offered-icon click (gated {@code size == 0}) toggles the selection and
     * previews its cost. Both arms play {@code cameraclack} (:321, :349).
     * The house spelling of the original's unchecked mouse button is
     * {@code button == 0} (SpaScreen, DeconstructionTableScreen).
     */
    @Override
    public boolean mouseClicked(final double mouseX, final double mouseY, final int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        final Minigame game = this.minigame();
        final int relX = (int) mouseX - this.leftPos;
        final int relY = (int) mouseY - this.topPos;
        final int size = this.menu.focalData().get(0);
        final boolean confirmGate = size == 0 && this.selected >= 0
                && game.rank() * 8 <= this.experienceLevel();
        if (confirmGate && button == 0
                && inBox(relX, relY, ContainerLayout.FOCAL_CONFIRM_X, ContainerLayout.FOCAL_CONFIRM_Y,
                        ContainerLayout.FOCAL_CONFIRM_WIDTH, ContainerLayout.FOCAL_CONFIRM_HEIGHT)) {
            if (this.minecraft != null) {
                this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, this.selected);
            }
            this.playCameraclack();
            return true;
        }
        if (size == 0 && button == 0) {
            for (int a = 0; a < game.possible().size(); a++) {
                final FocusUpgradeType u = game.possible().get(a);
                if (inBox(relX, relY,
                        ContainerLayout.FOCAL_ICON_X + a * ContainerLayout.FOCAL_ICON_PITCH,
                        ContainerLayout.FOCAL_ICON_Y,
                        ContainerLayout.FOCAL_ICON_SIZE, ContainerLayout.FOCAL_ICON_SIZE)) {
                    // :329-347 — deselect, or select and preview the cost.
                    this.preview = new AspectList();
                    if (this.selected == u.id()) {
                        this.selected = -1;
                    } else {
                        this.selected = u.id();
                        this.preview = ContainerLayout.focalPreviewCost(u, game.rank());
                    }
                    this.playCameraclack();
                    return true;
                }
            }
        }
        return false;
    }

    /** The original's {@code playButtonClick} (:357-370): cameraclack at volume 0.4, pitch 1.0. */
    private void playCameraclack() {
        if (this.minecraft != null) {
            this.minecraft.getSoundManager()
                    .play(SimpleSoundInstance.forUI(ModSounds.CAMERACLACK.get(), 1.0F, 0.4F));
        }
    }
}