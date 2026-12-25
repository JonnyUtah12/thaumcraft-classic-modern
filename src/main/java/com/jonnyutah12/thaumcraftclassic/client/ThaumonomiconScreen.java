package com.jonnyutah12.thaumcraftclassic.client;

import com.jonnyutah12.thaumcraftclassic.aspect.Aspect;
import com.jonnyutah12.thaumcraftclassic.config.TcConfig;
import com.jonnyutah12.thaumcraftclassic.config.TcConfigCatalog;
import com.jonnyutah12.thaumcraftclassic.network.ClientNetworkData;
import com.jonnyutah12.thaumcraftclassic.network.payload.PlayerCompleteToServerPayload;
import com.jonnyutah12.thaumcraftclassic.player.ModAttachments;
import com.jonnyutah12.thaumcraftclassic.player.PlayerKnowledgeData;
import com.jonnyutah12.thaumcraftclassic.registration.ModDataComponents;
import com.jonnyutah12.thaumcraftclassic.research.ResearchBrowserModel;
import com.jonnyutah12.thaumcraftclassic.research.ResearchCategoryData;
import com.jonnyutah12.thaumcraftclassic.research.ResearchDetailModel;
import com.jonnyutah12.thaumcraftclassic.research.ResearchEntryData;
import com.jonnyutah12.thaumcraftclassic.research.ResearchGraph;
import com.jonnyutah12.thaumcraftclassic.research.ResearchManager;
import com.jonnyutah12.thaumcraftclassic.research.book.BookDetailPanelLayout;
import com.jonnyutah12.thaumcraftclassic.research.book.BookEdge;
import com.jonnyutah12.thaumcraftclassic.research.book.BookGraphLayout;
import com.jonnyutah12.thaumcraftclassic.research.book.BookIconMapping;
import com.jonnyutah12.thaumcraftclassic.research.book.BookNode;
import com.jonnyutah12.thaumcraftclassic.research.book.BookNoteRequest;
import com.jonnyutah12.thaumcraftclassic.research.book.PageMarkup;
import com.jonnyutah12.thaumcraftclassic.research.book.ThaumonomiconBook;
import com.jonnyutah12.thaumcraftclassic.research.book.ThaumonomiconKnowledge;
import com.jonnyutah12.thaumcraftclassic.recipes.ArcanePageLayout;
import com.jonnyutah12.thaumcraftclassic.recipes.CruciblePageLayout;
import com.jonnyutah12.thaumcraftclassic.recipes.InfusionEnchantmentPageLayout;
import com.jonnyutah12.thaumcraftclassic.recipes.InfusionPageLayout;
import com.jonnyutah12.thaumcraftclassic.recipes.PortRecipePageDisplay;
import com.jonnyutah12.thaumcraftclassic.recipes.RecipePageDisplay;
import com.jonnyutah12.thaumcraftclassic.recipes.RecipePageLayout;
import com.jonnyutah12.thaumcraftclassic.sound.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.Util;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The Thaumonomicon browser screen (BOOK-1 / t_1e6b18cc + BOOK-2 / t_10805b95;
 * content-mapping row {@code Thaumcraft:GUI_THAUMONOMICON} →
 * {@code thaumcraft:gui_thaumonomicon}, original {@code gui_id = 12}).
 *
 * <p><b>Containerless, on purpose.</b> The original is
 * {@code public class GuiResearchBrowser extends GuiScreen}
 * ({@code reference/decompiled/thaumcraft/thaumcraft/client/gui/GuiResearchBrowser.java:41}):
 * no {@code Container}, no slots, no {@code ContainerData}; 1.7.10 opens it as
 * a GuiScreen-only GUI through {@code player.openGui(Thaumcraft.instance, 12,
 * world, 0, 0, 0)} ({@code ItemThaumonomicon.java:79}). This class therefore
 * extends 1.21.1's {@link Screen} and NOT {@code AbstractContainerScreen}: the
 * port opens it with the S2C {@code thaumcraft:open_thaumonomicon} payload
 * (BD-22), not with {@code openMenu}, and registers no menu type. The reason
 * the menu route was rejected is stated in {@code OpenThaumonomiconPayload} and
 * pinned by {@code ThaumonomiconOpenPathContractTest}
 * ({@code screenExtendsScreenAndNotAContainerScreen}) and by the game probe
 * {@code theBookRegistersNoMenuTypeAndTheOpenPayloadInstead}.</p>
 *
 * <p><b>What BOOK-2 draws.</b> The category tab strip and the entry listing of
 * the selected category, both taken from {@link ResearchBrowserModel}, which
 * computes them out of {@code data/thaumcraft/research_graph/{categories,entries}.json}
 * (6 categories / 201 entries). Nothing in this class names a category key or
 * an entry key: the tabs are the graph's categories in registration order —
 * the original's tab loop over {@code ResearchCategories.researchCategories.keySet()}
 * ({@code :480-530}), 24x24 tabs at {@code paneLeft - 24},
 * {@code paneTop + i * 24} — and the rows are the selected category's entries
 * in the graph's order, the list {@code updateResearch()} builds at
 * {@code :101-103}. Clicking a tab switches the listing and clicking a row
 * opens that entry: the original's own mouse handling (tab hit test
 * {@code :745-765}, hit → {@code selectedCategory = obj; updateResearch();};
 * the node click that opens the entry's page at {@code :711} →
 * {@code GuiResearchRecipe}).</p>
 *
 * <p><b>The node grid, at the original coordinates (BOOK-R4).</b> The graph
 * view is back: BOOK-R4 (t_a8ae6950) draws the category's nodes at the
 * original's own positions — 24 px pitch, viewport at pane+16/+17 sized
 * 224x196, drag-to-pan inside the original's pan bounds
 * ({@code GuiResearchBrowser.java:105-113}, :253-254, :344-348) — with the
 * original's prerequisite lines and its hidden/known gates, all computed by
 * {@link BookGraphLayout} (D-019: the geometry is measurable, the pixels are
 * not). The node frames and icons were ARR sheets (BD-17/BD-23): the port draws
 * vanilla-primitive markers in port-authored colors and the entry's icon item
 * — the original id mapped to the registered port item through the
 * content-mapping ledger join {@link BookIconMapping} carries; an unregistered
 * icon item draws no icon and a {@code texture} icon draws nothing (the
 * textures stay ARR, D-004). The original has NO list: the BD-23 row list
 * stays as the port's adaptation, reachable through the header's view toggle
 * (the toggle itself is port-authored — BD-174). Clicking a node runs the row
 * arm: open the entry in the detail panel, and the note/purchase affordance
 * (the original's node click, {@code :682-730}).</p>
 *
 * <p>The hover popups ({@code GuiResearchPopup} — landed as the completion
 * toast in BOOK-R2) and the recipe pages ({@code GuiResearchRecipe}, 1613
 * lines) and the node art stay BD-13. A tab click plays
 * {@code thaumcraft:cameraclack}
 * at volume {@code 0.4F} / pitch {@code 1.0F} through the level at the
 * player's position — the original's {@code playButtonClick}
 * ({@code :774-787}), fired on any tab hit ({@code :748-750}: no equality
 * gate, so re-clicking the already-selected tab plays it too). The decision
 * is {@link ResearchBrowserModel#tabClickSound()}'s and the window plays it
 * (BOOK-R1, t_07a516f2; the earlier claim here that the port registered only
 * {@code cameraticks} was wrong — {@code ModSounds.CAMERACLACK} has been
 * registered since TC-M7-05).</p>
 *
 * <p><b>Labels are the graph's strings.</b> Row text, tab text and the entry
 * pane's body are the {@code nameEnUs} / {@code textEnUs} values of the JSON —
 * the original en_US strings, committed verbatim as quotation under D-016 — so
 * a row shows the entry's real name and the entry pane shows real text. The
 * book invents no copy: an entry the graph gives no name to is listed by its
 * key and shows an empty body. The original's {@code tc.research_name.*} /
 * {@code tc.research_text.*} lang keys are not in the port's lang file, so
 * per-locale translation of research names is follow-up work, stated in the
 * docs (BD-13) and not silently skipped.</p>
 *
 * <p><b>What BOOK-4 adds.</b> The per-entry detail panel: the selected entry's
 * essentia requirements, its unlock state, and its related-research links
 * ({@code parents}, {@code parentsHidden}, {@code siblings}), resolved by
 * {@link ResearchDetailModel} out of the shipped graph and out of the player's
 * own {@link PlayerKnowledgeData} attachment — the same synced store the
 * server gates completions on, so the panel cannot show a state the server
 * disagrees with (TC-M3-01/02; no new store). The original composes the same
 * information in its hover card ({@code GuiResearchBrowser.java:540-660}: the
 * {@code tc.researchmissing} card when {@code canUnlockResearch} is false, the
 * warp line, the tag list with the pool check) and reads the same three edge
 * arrays for the node's lines ({@code :288-333}); the port has no GL canvas
 * and no hover popup, so the panel is a text column and a link is a row that
 * opens that entry, which is what the original's node click does ({@code :711}).
 * Every line the panel draws is a line {@link ResearchDetailModel.Detail#lines()}
 * computed — the window adds no copy of its own, and the entry the graph names
 * nothing is labelled by its key (the BOOK-3 posture: render the key, do not
 * fail). The recipe pages ({@code GuiResearchRecipe}, 1613 lines: the page
 * renderer, its aspect art and its minigames) and the node art stay BD-13.</p>
 *
 * <p><b>What the merge adds (INTEGRATE-BOOK-LANES / t_ee886c7e).</b> The
 * research lane's note/purchase affordance, moved off its node-browser screen
 * and onto this screen's entry rows: the right button sends
 * {@link BookNoteRequest}'s arm for the row under the cursor (the original's
 * whole node click), the left button opens the row and then runs the same arm
 * (a no-op for an entry already known, so BOOK-2/BOOK-4 rows behave as before),
 * the five-state hint line is the original's own hover line drawn beside the
 * cursor and repeated in the detail panel, and the 3000 ms
 * {@code tc.research.popup} is the original's popup centred on this 256x230
 * pane. The decision itself is not here: it is {@code BookNoteRequest}, and the
 * only thing that completes research stays
 * {@code ResearchManager.completeResearch} behind
 * {@code ResearchManager.handlePlayerCompleteRequest} (BD-13). This is the
 * merged screen: the port has ONE Thaumonomicon, opened by the containerless
 * payload of BOOK-1 and no other path.</p>
 *
 * <p><b>What TC-M3-04-s-iv-b-2 adds (BD-64 closed).</b> The detail panel draws
 * the recipe page body of the entry it shows: the vanilla crafting row that
 * entry's own {@code normal_crafting} page names, joined from the
 * content-mapping ledger's {@code research=} column by
 * {@code ResearchRecipeLinks}. The entry detail carries the row's <b>id</b> only
 * ({@link ResearchDetailModel.Detail#recipeId()} — that class imports no
 * {@code net.minecraft.world.item.crafting} type); this screen resolves the id
 * against the client's live {@code RecipeManager}
 * ({@code RecipePageDisplay#resolve}) and draws the grid the game actually
 * crafts with, at the original's {@code drawCraftingPage} offsets through
 * {@code RecipePageLayout}, inside the region {@code BookDetailPanelLayout}
 * reserves at the panel's bottom. A row the client was not sent (its conditions
 * are not met) draws no body, and neither does an entry with no linked row —
 * which is 44 of the graph's 45 {@code normal_crafting} pages: the panel keeps
 * its text body in every one of those cases. The page pager of the node-browser
 * screen, where an earlier slice first drew this body, stays deleted — the port
 * has one screen and this is it.</p>
 *
 * <p><b>Close path.</b> The original overrides no key handler and no
 * {@code doesGuiPauseGame}, so vanilla governs it: ESC closes the screen and
 * the screen is a pause screen in singleplayer. This class keeps both vanilla
 * defaults — the same "no override" fidelity the contract test pins
 * structurally, because the game-test harness is a dedicated server and can
 * never fire a key event at a screen. {@link #mouseClicked} is the navigation
 * handler, the original's own {@code func_73864_a}.</p>
 *
 * <p><b>State across reopens.</b> The original remembers the category in the
 * static {@code selectedCategory} ({@code :63}) and recomputes its pan
 * position into the statics {@code lastX}/{@code lastY} in
 * {@code onGuiClosed} ({@code :116-121}); that is why reopening the book
 * lands where the player left it. {@link #lastCategory} + {@link #removed()}
 * are the same mechanism in 1.21.1, and an empty payload category resolves
 * through it.</p>
 */
@OnlyIn(Dist.CLIENT)
public class ThaumonomiconScreen extends Screen {

    /**
     * The screen's title key — the key the card names. A containerless screen
     * gets no title from the server (a menu's title rides the open-screen
     * packet), so the screen translates this key itself.
     */
    public static final String TITLE_KEY = "container.thaumcraft.thaumonomicon";

    /** The original's pane size ({@code GuiResearchBrowser.java:46-47}). */
    static final int PANE_WIDTH = 256;
    static final int PANE_HEIGHT = 230;

    /** The original's tab size ({@code :753-756}: 24x24 per category tab). */
    static final int TAB_SIZE = 24;
    /** The row pitch inside the pane (port-authored: 9 px font + 2 px leading). */
    static final int ROW_PITCH = 11;
    /** The y of the first listing row, inside the pane, under the header. */
    static final int ROWS_TOP = 40;

    /**
     * The listing column's width. BOOK-4 hands the rest of the pane's width to
     * the detail panel: the original has no such column (its detail is a hover
     * card at the cursor, {@code GuiResearchBrowser.java:540-660}, and the
     * entry's own page opens in {@code GuiResearchRecipe}), so the split is
     * port-authored and the row labels are trimmed to it.
     */
    static final int LIST_WIDTH = 140;
    /** The detail panel's left edge, inside the pane (right of the listing). */
    static final int DETAIL_LEFT = 148;
    /** The detail panel's text width. */
    static final int DETAIL_WIDTH = PANE_WIDTH - DETAIL_LEFT - 8;
    /** The detail panel's row pitch (9 px font + leading). */
    static final int DETAIL_PITCH = 9;

    /** The book pane's fill (the original's plate is an ARR texture, D-004). */
    static final int PANE_FILL = 0xFF1D1D2D;
    /** The listing plate, one step lighter than the pane. */
    static final int PLATE_FILL = 0xFF272738;
    /** The book's light-grey text. */
    static final int TEXT = 0xFFE0E0E0;
    /** The selected row / active tab band. */
    static final int HIGHLIGHT = 0xFF4C6B8A;
    /** The page footer and the "pick an entry" hint. */
    static final int DIM_TEXT = 0xFFA0A0B4;
    /** The flat plate behind the tab hover label. */
    static final int TOOLTIP_BG = 0xF0101020;
    /** The locked state: the original draws a locked node at 0.3 brightness and names it {@code tc.researchmissing}. */
    static final int STATE_LOCKED = 0xFFC06060;
    /** The available state: the original pulses an unlockable node ({@code :370-373}). */
    static final int STATE_AVAILABLE = 0xFF7EC87E;
    /** A related-research link row (the original's node, clickable at {@code :711}). */
    static final int LINK_TEXT = 0xFF9AB4D8;
    /** The band behind a link row under the cursor. */
    static final int LINK_HOVER = 0xFF33405C;

    /**
     * The vanilla 18x18 dark slot square: the framing of every cell of the
     * recipe body. The original framed its grid with the 52x52
     * {@code gui_researchbook_overlay.png} region and a 32x32 result plate
     * ({@code GuiResearchRecipe.java:783-789}), an All Rights Reserved file this
     * repo never commits (D-004), so the cells use the vanilla sprite the book
     * already uses for its page panel — recorded as BD-17's art delta.
     */
    static final ResourceLocation SLOT_SPRITE =
            ResourceLocation.withDefaultNamespace("container/slot");

    /** The code-drawn outline of the recipe body block (BD-17: no ARR backdrop). */
    static final int BODY_FRAME = 0xFF555555;

    /** The station label over the grid — the original's centred header line. */
    static final int BODY_LABEL = DIM_TEXT;

    /**
     * The infusion-enchantment page's cycling name colour — the original's
     * {@code 7360656} ({@code GuiResearchRecipe.java:1364}). Unlike the
     * station label's {@code 0x505050}, this mid-tone reads on the dark
     * panel, so it ships verbatim.
     */
    static final int ENCHANTMENT_NAME = 0xFF705090;

    /** The infusion-enchantment page's XP colour — the original's {@code 5277776} ({@code :1368}). */
    static final int ENCHANTMENT_XP = 0xFF508850;

    /**
     * The {@code <LINE>} rule's width: the original's own 96 px — it blitted a
     * 96x4 slice of {@code textures/gui/gui_researchbook.png} at
     * (x + width/2 - 48, y + 2) ({@code TCFontRenderer.java:573-575, 585-590}).
     * The ARR texture is not shipped (D-004), so the port draws the rule as a
     * filled rectangle at the same width and centring (t_77554687's documented
     * substitute; the deviations card records the row).
     */
    static final int RULE_WIDTH = 96;
    /** The {@code <LINE>} rule's colour (port-authored: the original blitted an ARR slice). */
    static final int RULE_COLOR = 0xFF8A8AA0;
    /** The {@code <IMG>} placeholder's colour — port-authored chrome (D-016). */
    static final int IMAGE_TEXT = DIM_TEXT;

    /**
     * The original's static category memory ({@code GuiResearchBrowser.java:63}
     * {@code private static String selectedCategory}) — the mechanism that
     * makes a reopen land on the page the player was reading.
     */
    private static String lastCategory = null;

    /**
     * The original's static pan memory ({@code GuiResearchBrowser.java:57-58}
     * {@code lastX}/{@code lastY}, written back in {@code onGuiClosed}
     * {@code :116-121}) — reopening the book lands where the player left the
     * pan. The original's fresh-session default was the arbitrary
     * {@code lastX=-5}/{@code lastY=-6} before its first clamp; the port opens
     * at the graph origin (0,0), clamped to the category's bounds (BD-174).
     */
    private static int lastPanX = 0;
    private static int lastPanY = 0;

    /**
     * BOOK-R4: which view the pane shows. The original has only the node grid;
     * the BD-23 row list is the port's adaptation, so the grid is the default
     * and the list lives behind the header toggle (BD-174).
     */
    private boolean gridView = true;

    /** The current pan, the original's {@code guiMapX}/{@code guiMapY}. */
    private int panX;
    private int panY;

    /** True while a drag inside the viewport is panning the grid. */
    private boolean panning;

    /** The grid geometry of the last frame (viewport test for the click arms). */
    private BookGraphLayout graphLayout;

    /** The node under the cursor in grid view (the original's currentHighlight). */
    private String hoveredNode;

    /** The view-toggle button's hit rectangle, rebuilt every render. */
    private int toggleLeft;
    private int toggleTop;
    private int toggleRight;
    private int toggleBottom;

    /**
     * The listing this window draws: tabs, rows, page and selection, all
     * computed from the shipped research graph. The window keeps no list of its
     * own, which is what makes the listing the graph's and not the GUI's.
     */
    private final ResearchBrowserModel browser;

    /**
     * The detail resolver this window draws: aspect requirements, unlock state
     * and related-research links for the selected entry, computed out of the
     * graph and the player's knowledge. The window keeps no list of its own
     * here either (D-019 rule 2).
     */
    private final ResearchDetailModel details;

    /**
     * The affordance of the row under the cursor (TC-M3-04-s-v, merged onto
     * this screen): the arm a click there sends, plus the original's five-state
     * hint line for it. Recomputed every frame, because the original recomputed
     * it in its tooltip pass ({@code GuiResearchBrowser.java:554-660}) and the
     * inputs are live inventory, pool and config values.
     */
    private BookNoteRequest.Request hint =
            new BookNoteRequest.Request(BookNoteRequest.Arm.NONE, null, null);

    /** Wall-clock ms until which the "got a research note!" popup draws (:722). */
    private long popupUntil;

    /** The popup line — the original's {@code tc.research.popup} text (:723-726). */
    private Component popupText;

    /** Where the cursor was when {@link #hint} was computed. */
    private int hoverX;
    private int hoverY;

    /**
     * The link rows drawn by the last frame, in pane coordinates: the click
     * targets of the detail panel. Rebuilt every render, because the panel's
     * content and the window's size are what decide them.
     */
    private final List<DetailHit> detailHits = new ArrayList<>();

    /** One clickable link row of the detail panel. */
    private record DetailHit(String key, int left, int top, int right, int bottom) {
    }

    public ThaumonomiconScreen(final String category) {
        super(Component.translatable(TITLE_KEY));
        this.browser = new ResearchBrowserModel(ResearchManager.graph());
        this.details = new ResearchDetailModel(this.browser.graph());
        this.browser.selectCategory(resolveCategory(category));
        this.panX = lastPanX;
        this.panY = lastPanY;
    }

    /** The graph-derived listing this window draws (tabs, rows, page, selection). */
    public ResearchBrowserModel browser() {
        return this.browser;
    }

    /** The detail resolver this window draws (aspects, unlock state, links). */
    public ResearchDetailModel details() {
        return this.details;
    }

    /**
     * The player's knowledge, read from the synced attachment — the server's
     * research store, not a client copy: {@code ModAttachments.PLAYER_KNOWLEDGE}
     * is {@code .sync(...)()} so the client holds the server's value, and the
     * server gates every completion against that same record
     * ({@code ResearchManager}, TC-M3-01/02). No player (a dedicated server,
     * which is where no screen exists anyway) reads as the empty store.
     */
    public static PlayerKnowledgeData playerKnowledge() {
        final Player player = Minecraft.getInstance().player;
        if (player == null) {
            return PlayerKnowledgeData.empty();
        }
        final PlayerKnowledgeData knowledge = player.getData(ModAttachments.PLAYER_KNOWLEDGE);
        return knowledge == null ? PlayerKnowledgeData.empty() : knowledge;
    }

    /**
     * The detail this window shows: the selected entry resolved against the
     * player's knowledge, or null with nothing selected.
     */
    public ResearchDetailModel.Detail selectedDetail() {
        final ResearchBrowserModel.Row selected = this.browser.selectedRow();
        return selected == null ? null : this.details.detail(selected.key(), playerKnowledge());
    }

    /**
     * The client open: the S2C payload handler calls this on the client game
     * thread (the {@code enqueueWork} hop in {@code ModNetwork}), which is the
     * 1.21.1 equivalent of the client half of FML's GuiOpen packet. The class
     * is {@code @OnlyIn(Dist.CLIENT)}, so a dedicated server never resolves
     * this method — the payload is registered on both dists but only ever
     * received by a client.
     */
    public static void openFromServer(final String category) {
        Minecraft.getInstance().setScreen(new ThaumonomiconScreen(category));
    }

    /**
     * Empty payload category → the last category the player read, else the
     * first category of the graph: the original's
     * {@code if (selectedCategory == null) selectedCategory = categories.iterator().next()}
     * ({@code GuiResearchBrowser.java:96-99}).
     */
    static String resolveCategory(final String category) {
        if (category != null && !category.isEmpty()
                && ResearchManager.graph().category(category) != null) {
            return category;
        }
        if (lastCategory != null && ResearchManager.graph().category(lastCategory) != null) {
            return lastCategory;
        }
        for (final ResearchCategoryData candidate : ResearchManager.graph().categories()) {
            return candidate.key();
        }
        return "";
    }

    /** The category page this instance shows (also the state saved on close). */
    public String selectedCategory() {
        return this.browser.selectedCategory();
    }

    /** The test seam for the reopen memory (the original's static field). */
    public static String lastCategory() {
        return lastCategory;
    }

    /** The test seam: clear the memory (the state of a fresh client session). */
    public static void forgetCategory() {
        lastCategory = null;
    }

    /** The pane's left edge in the current window. */
    int paneLeft() {
        return (this.width - PANE_WIDTH) / 2;
    }

    /** The pane's top edge in the current window. */
    int paneTop() {
        return (this.height - PANE_HEIGHT) / 2;
    }

    @Override
    public void removed() {
        // The original's onGuiClosed writes its view state back into the
        // statics (:116-121). Same mechanism: category and pan memory.
        lastCategory = this.browser.selectedCategory();
        lastPanX = this.panX;
        lastPanY = this.panY;
        super.removed();
    }

    @Override
    public boolean mouseClicked(final double mouseX, final double mouseY, final int button) {
        // The original's func_73864_a: a node click opens the entry (:711) and
        // a tab click switches the category (:745-765). The same three hit
        // tests on the port's geometry; super keeps vanilla's behaviour for
        // everything outside the book (and the vanilla ESC path is untouched).
        final int left = paneLeft();
        final int top = paneTop();

        // BOOK-R4: the view toggle, top-right of the pane header (port-authored
        // chrome — the original has no list to toggle to, BD-174).
        if (this.toggleRight > this.toggleLeft
                && mouseX >= this.toggleLeft && mouseX < this.toggleRight
                && mouseY >= this.toggleTop && mouseY < this.toggleBottom) {
            this.gridView = !this.gridView;
            return true;
        }

        // Tabs: 24x24 squares down the pane's left edge (:753-756, :752-761).
        final List<ResearchBrowserModel.Tab> tabs = this.browser.tabs();
        for (int i = 0; i < tabs.size(); i++) {
            final int tabTop = top + i * TAB_SIZE;
            if (mouseX >= left - TAB_SIZE - 1 && mouseX < left - 1
                    && mouseY >= tabTop && mouseY < tabTop + TAB_SIZE) {
                this.browser.selectCategory(tabs.get(i).key());
                // The original plays on ANY tab hit (:748-750) — no equality
                // gate — so the arm fires here on every accepted click,
                // including a re-click of the already-selected tab.
                this.playTabClick();
                return true;
            }
        }

        // Detail-panel link rows: the port's stand-in for the original's node
        // click, which opens that entry (:711). Checked first because the panel
        // owns the pane's right column.
        for (final DetailHit hit : this.detailHits) {
            if (mouseX >= hit.left() && mouseX < hit.right()
                    && mouseY >= hit.top() && mouseY < hit.bottom()) {
                return this.browser.selectEntry(hit.key()) || super.mouseClicked(mouseX, mouseY, button);
            }
        }

        // BOOK-R4 grid view: the node hit test is the original's (:455-464),
        // and a press inside the viewport that hits no node starts a pan
        // (the original's isMouseButtonDown state machine, :148-163).
        if (this.gridView) {
            final BookGraphLayout layout = graphLayout();
            final String node = layout.nodeAt(visibleNodes(), (int) mouseX, (int) mouseY);
            if (node != null) {
                if (button == 1) {
                    requestEntry(node);
                    return true;
                }
                final boolean opened = this.browser.selectEntry(node);
                if (opened) {
                    this.popupUntil = System.currentTimeMillis() - 1L;
                }
                requestEntry(node);
                return true;
            }
            if (layout.inViewportPoint((int) mouseX, (int) mouseY)) {
                this.panning = true;
                return true;
            }
            return super.mouseClicked(mouseX, mouseY, button);
        }

        // Rows of the page on screen, top to bottom, from the model's window.
        final List<ResearchBrowserModel.Row> rows =
                this.browser.page(this.browser.selectedCategory(), this.browser.page());
        for (int i = 0; i < rows.size(); i++) {
            final int rowTop = top + ROWS_TOP + i * ROW_PITCH;
            if (mouseX >= left + 8 && mouseX < left + LIST_WIDTH
                    && mouseY >= rowTop - 1 && mouseY < rowTop + ROW_PITCH - 1) {
                final String key = rows.get(i).key();
                if (button == 1) {
                    // Right button: the note/purchase arm on its own — the
                    // original's whole node-click behaviour (it never opened a
                    // page for an entry the player did not already know).
                    requestEntry(key);
                    return true;
                }
                final boolean opened = this.browser.selectEntry(key);
                if (opened) {
                    // The original cleared the popup when it opened an entry
                    // view (popuptime = now - 1, :683).
                    this.popupUntil = System.currentTimeMillis() - 1L;
                }
                // The arm is a no-op for a known entry, so a known row behaves
                // exactly as BOOK-2/BOOK-4 left it.
                requestEntry(key);
                return true;
            }
        }

        // The footer band: left third turns back, right third turns forward.
        final int footerTop = footerTop();
        if (mouseY >= footerTop && mouseY < footerTop + ROW_PITCH + 2) {
            if (mouseX < left + PANE_WIDTH / 3) {
                return this.browser.prevPage() || super.mouseClicked(mouseX, mouseY, button);
            }
            if (mouseX >= left + 2 * PANE_WIDTH / 3) {
                return this.browser.nextPage() || super.mouseClicked(mouseX, mouseY, button);
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(final double mouseX, final double mouseY, final int button,
                                final double dragX, final double dragY) {
        // BOOK-R4: drag-to-pan inside the viewport (the original accumulates
        // guiMapX -= (mx - mouseX) while the button is held inside it,
        // :148-163) and clamps to the category's pan bounds (:165-179). The
        // original eased toward the target (:217-229); the port drags directly
        // (BD-174).
        if (this.gridView && this.panning && button == 0) {
            final BookGraphLayout layout = graphLayout();
            this.panX = layout.clampPanX(this.panX - (int) Math.round(dragX));
            this.panY = layout.clampPanY(this.panY - (int) Math.round(dragY));
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(final double mouseX, final double mouseY, final int button) {
        this.panning = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    /**
     * The original's {@code playButtonClick} ({@code GuiResearchBrowser.java:774-787}):
     * the world plays {@code thaumcraft:cameraclack} at the player's position,
     * volume {@code 0.4F}, pitch {@code 1.0F}. The decision — which event,
     * which source, which values — is the model's
     * ({@link ResearchBrowserModel#tabClickSound()}, D-019); this method only
     * maps the model's names to the port's registered event and the 1.21.1
     * source and plays it through the level at the player's position, the
     * same client-side positional form {@code items/ItemThaumonomicon.use}
     * uses for the book-open {@code PAGE} sound (on a {@code ClientLevel} the
     * player argument is the player that hears it). An unmapped name plays
     * nothing: the model's table is the contract.
     */
    private void playTabClick() {
        if (this.minecraft == null || this.minecraft.level == null || this.minecraft.player == null) {
            return;
        }
        final ResearchBrowserModel.TabClickSound sound = this.browser.tabClickSound();
        final SoundEvent event = switch (sound.soundPath()) {
            case "cameraclack" -> ModSounds.CAMERACLACK.get();
            default -> null;
        };
        final SoundSource source = switch (sound.soundSource()) {
            case "players" -> SoundSource.PLAYERS;
            default -> null;
        };
        if (event == null || source == null) {
            return;
        }
        this.minecraft.level.playSound(this.minecraft.player,
                this.minecraft.player.getX(), this.minecraft.player.getY(), this.minecraft.player.getZ(),
                event, source, sound.volume(), sound.pitch());
    }

    /** The y of the page footer band (under the last possible row). */
    private int footerTop() {
        return paneTop() + ROWS_TOP + ResearchBrowserModel.ROWS_PER_PAGE * ROW_PITCH + 2;
    }

    @Override
    public void render(final GuiGraphics guiGraphics, final int mouseX, final int mouseY,
                       final float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        final int left = paneLeft();
        final int top = paneTop();
        updateHover(mouseX, mouseY);

        // The pane: the original's 256x230 plate (:46-47).
        guiGraphics.fill(left, top, left + PANE_WIDTH, top + PANE_HEIGHT, PANE_FILL);
        guiGraphics.drawCenteredString(this.font, this.title, left + PANE_WIDTH / 2, top + 8, TEXT);

        renderTabs(guiGraphics, left, top, mouseX, mouseY);

        final String category = this.browser.selectedCategory();
        guiGraphics.drawCenteredString(this.font, Component.literal(categoryLabel(category)),
                left + PANE_WIDTH / 2, top + 22, TEXT);

        // BOOK-R4: the pane shows either the node grid (the original's view)
        // or the BD-23 row list (the port's adaptation), per the header toggle.
        final ResearchBrowserModel.Row selected = this.browser.selectedRow();
        if (this.gridView) {
            renderGraphView(guiGraphics, left, top, mouseX, mouseY);
            renderViewToggle(guiGraphics, left, top);
            if (selected != null) {
                // The detail panel overlays the grid's right column, the way
                // the original opened the entry page over the browser.
                renderDetailPanel(guiGraphics, left, top, selected, mouseX, mouseY);
            } else {
                this.detailHits.clear();
            }
        } else {
            // The listing: the entries of this category, ROWS_PER_PAGE to a page,
            // in the pane's left column.
            final int page = this.browser.page();
            final List<ResearchBrowserModel.Row> rows = this.browser.page(category, page);
            guiGraphics.fill(left + 8, top + ROWS_TOP - 2, left + LIST_WIDTH - 2,
                    top + ROWS_TOP + ResearchBrowserModel.ROWS_PER_PAGE * ROW_PITCH - 1, PLATE_FILL);
            for (int i = 0; i < rows.size(); i++) {
                final ResearchBrowserModel.Row row = rows.get(i);
                final int rowTop = top + ROWS_TOP + i * ROW_PITCH;
                final boolean isSelected = selected != null && selected.key().equals(row.key());
                if (isSelected) {
                    guiGraphics.fill(left + 9, rowTop - 1, left + LIST_WIDTH - 3, rowTop + ROW_PITCH - 1, HIGHLIGHT);
                }
                final int number = page * ResearchBrowserModel.ROWS_PER_PAGE + i + 1;
                guiGraphics.drawString(this.font, Component.literal(number + ". " + trim(row.label(), 24)),
                        left + 12, rowTop, isSelected ? 0xFFFFFFFF : TEXT);
            }
            renderPageFooter(guiGraphics, left, top, category, page);
            renderViewToggle(guiGraphics, left, top);
            renderDetailPanel(guiGraphics, left, top, selected, mouseX, mouseY);
        }
        renderHoverHint(guiGraphics, left, top);
        renderPopup(guiGraphics, left, top);
    }

    /** The category strip: one 24x24 tab per category of the graph (:480-530). */
    private void renderTabs(final GuiGraphics guiGraphics, final int left, final int top,
                            final int mouseX, final int mouseY) {
        final List<ResearchBrowserModel.Tab> tabs = this.browser.tabs();
        String hover = null;
        for (int i = 0; i < tabs.size(); i++) {
            final ResearchBrowserModel.Tab tab = tabs.get(i);
            final int tabTop = top + i * TAB_SIZE;
            final boolean active = tab.key().equals(this.browser.selectedCategory());
            final boolean over = mouseX >= left - TAB_SIZE - 1 && mouseX < left - 1
                    && mouseY >= tabTop && mouseY < tabTop + TAB_SIZE;
            guiGraphics.fill(left - TAB_SIZE - 1, tabTop, left - 1, tabTop + TAB_SIZE,
                    active ? HIGHLIGHT : (over ? 0xFF3A3A52 : PLATE_FILL));
            guiGraphics.drawCenteredString(this.font,
                    Component.literal(tab.label().substring(0, 1).toUpperCase()),
                    left - TAB_SIZE / 2 - 1, tabTop + 8, TEXT);
            if (over) {
                hover = tab.label() + "  (" + tab.entryCount() + ")";
            }
        }
        if (hover != null) {
            // The port has no icon art for a tab, so the name follows the
            // cursor on hover (the original's tab carries the category's icon
            // texture, :513-517). Drawn as plain text: the port's screen has no
            // tooltip helper on this platform version.
            guiGraphics.fill(mouseX + 4, mouseY - 3, mouseX + 8 + hover.length() * 6, mouseY + 9,
                    TOOLTIP_BG);
            guiGraphics.drawString(this.font, Component.literal(hover), mouseX + 7, mouseY, TEXT);
        }
    }

    /** The page band: turn back / page number / turn forward. */
    private void renderPageFooter(final GuiGraphics guiGraphics, final int left, final int top,
                                  final String category, final int page) {
        final int footerTop = top + ROWS_TOP + ResearchBrowserModel.ROWS_PER_PAGE * ROW_PITCH + 2;
        final int pages = this.browser.pageCount(category);
        guiGraphics.drawString(this.font, Component.literal(page > 0 ? "< prev" : ""),
                left + 12, footerTop, DIM_TEXT);
        guiGraphics.drawCenteredString(this.font, Component.literal("Page " + (page + 1) + " / " + pages),
                left + PANE_WIDTH / 2, footerTop, DIM_TEXT);
        guiGraphics.drawString(this.font, Component.literal(page + 1 < pages ? "next >" : ""),
                left + PANE_WIDTH - 46, footerTop, DIM_TEXT);
    }

    /**
     * The per-entry detail panel (BOOK-4). Every line is one
     * {@link ResearchDetailModel.Detail.Line} computed out of the graph and the
     * player's knowledge — state, missing prerequisites, warp, essentia
     * requirements, and one clickable row per related entry — followed by the
     * graph's own text for the entry. The window adds no copy of its own, wraps
     * the lines to the column's width, and counts the lines it cannot fit
     * instead of inventing them. A link row opens that entry, which is the
     * original's node click ({@code GuiResearchBrowser.java:711}).
     */
    private void renderDetailPanel(final GuiGraphics guiGraphics, final int left, final int top,
                                   final ResearchBrowserModel.Row selected, final int mouseX, final int mouseY) {
        this.detailHits.clear();
        final int panelLeft = left + DETAIL_LEFT;
        final int panelTop = top + ROWS_TOP - 2;
        final int panelBottom = top + PANE_HEIGHT - 4;
        guiGraphics.fill(panelLeft - 4, panelTop, left + PANE_WIDTH - 4, panelBottom, PLATE_FILL);

        final ResearchDetailModel.Detail detail = selected == null
                ? null : this.details.detail(selected.key(), playerKnowledge());
        if (detail == null) {
            guiGraphics.drawString(this.font, Component.literal("Pick an entry"),
                    panelLeft, panelTop + 6, DIM_TEXT);
            return;
        }

        // The page body this entry's normal_crafting page names, read out of the
        // live manager before the text is laid out: when there is no body — no
        // linked row, no world, or a row the pack gated out — the text keeps the
        // whole panel, which is the degradation the card asks for (BD-64).
        // BOOK-R3 (t_c3805f4c): with no vanilla row, the entry's port-family
        // page (arcane / crucible / infusion / infusion-enchantment) resolves
        // its own live row through the same id-only posture — the model carries
        // the family and the original's recipes-map key, and only here, on the
        // client, is that resolved against the live RecipeManager. A page with
        // no live row (gated out, or a kind the port has no rows for —
        // compound, smelting) keeps this same text degradation.
        final BookDetailPanelLayout panel = new BookDetailPanelLayout(
                panelLeft, panelTop, DETAIL_WIDTH, panelBottom, DETAIL_PITCH);
        final Optional<RecipePageDisplay> pageBody = resolveBody(detail);
        final Optional<PortRecipePageDisplay> portBody = pageBody.isEmpty()
                ? resolvePortBody(detail) : Optional.empty();
        final boolean drawBody = pageBody.isPresent()
                ? panel.bodyFits()
                : portBody.isPresent() && portBodyFits(portBody.get(), panel);
        final int textBottom = drawBody ? panel.textBottomWithBody() : panel.textBottom();

        // The panel's text, wrapped to the column: the entry's own label, the
        // model's lines, then the graph's own text for the entry.
        final List<FlatLine> flat = new ArrayList<>();
        wrap(flat, detail.label(), 0xFFFFFFFF, null);
        final List<ResearchDetailModel.Detail.Line> lines = detail.displayLines();
        for (int i = 0; i < lines.size(); i++) {
            final ResearchDetailModel.Detail.Line line = lines.get(i);
            final int color = i == 0 ? stateColor(detail.state())
                    : line.linkKey() != null ? LINK_TEXT : TEXT;
            wrap(flat, line.text(), color, line.linkKey());
        }
        // The affordance line: the original's per-state hint for the hovered
        // row (its tooltip pass, GuiResearchBrowser.java:608-618 / :651-659),
        // merged onto this panel. The five states and their colours are
        // BookNoteRequest's; this window only draws them.
        if (selected != null && selected.key().equals(this.hint.key())
                && this.hint.hintKey() != null) {
            wrap(flat, Component.translatable(this.hint.hintKey()).getString(),
                    0xFF000000 | BookNoteRequest.colorFor(this.hint.hintKey()), null);
        }
        final String body = this.browser.selectedText();
        if (!body.isEmpty()) {
            wrap(flat, body, TEXT, null);
        }

        int y = panelTop + 3;
        int shown = 0;
        for (final FlatLine line : flat) {
            if (y + DETAIL_PITCH > textBottom) {
                break;
            }
            final int lineTop = y;
            switch (line.kind()) {
                case TEXT -> {
                    if (line.key() != null) {
                        final boolean over = mouseX >= panelLeft - 3 && mouseX < panelLeft + DETAIL_WIDTH
                                && mouseY >= lineTop - 1 && mouseY < lineTop + DETAIL_PITCH - 1;
                        if (over) {
                            guiGraphics.fill(panelLeft - 3, lineTop - 1, panelLeft + DETAIL_WIDTH,
                                    lineTop + DETAIL_PITCH - 1, LINK_HOVER);
                        }
                        this.detailHits.add(new DetailHit(line.key(), panelLeft - 3, lineTop - 1,
                                panelLeft + DETAIL_WIDTH, lineTop + DETAIL_PITCH - 1));
                    }
                    guiGraphics.drawString(this.font, line.text(), panelLeft, lineTop, line.color());
                }
                // The <LINE> substitute: the original's 96 px centred rule as a
                // filled rectangle (PageMarkup's javadoc + RULE_WIDTH's citation).
                case RULE -> guiGraphics.fill(panelLeft + DETAIL_WIDTH / 2 - RULE_WIDTH / 2, lineTop + 4,
                        panelLeft + DETAIL_WIDTH / 2 + RULE_WIDTH / 2, lineTop + 6, RULE_COLOR);
                // The <IMG> substitute: a dim placeholder naming the image — the
                // research textures are ARR and not shipped (D-004), so the
                // payload is named, never drawn and never dropped.
                case IMAGE -> guiGraphics.drawString(this.font, line.text(), panelLeft, lineTop, IMAGE_TEXT);
            }
            y += DETAIL_PITCH;
            shown++;
        }
        if (shown < flat.size()) {
            guiGraphics.drawString(this.font, Component.literal("+" + (flat.size() - shown) + " more"),
                    panelLeft, y, DIM_TEXT);
        }
        if (drawBody) {
            if (pageBody.isPresent()) {
                renderRecipeBody(guiGraphics, panel, pageBody.get(), mouseX, mouseY);
            } else {
                renderPortBody(guiGraphics, panel, portBody.get(), mouseX, mouseY);
            }
        }
    }

    /**
     * Resolve the body of the entry's recipe page out of the {@code RecipeManager}
     * the client was sent (TC-M3-04-s-iv-b-2, closes BD-64). The page state
     * carries the row's <b>id</b> only — {@link ResearchDetailModel.Detail#recipeId()},
     * joined from the content-mapping ledger's {@code research=} column by
     * {@code ResearchRecipeLinks} — so this is where a Minecraft recipe type is
     * first touched, on the client, and where the picture can only ever be the
     * row the game crafts with.
     *
     * @return the row's picture, or empty when the entry names no row, no world
     *     is loaded, or the live manager does not carry the row (its
     *     {@code neoforge:item_exists} conditions are not met) — in every one of
     *     those cases the panel shows its text body and draws no grid.
     */
    private Optional<RecipePageDisplay> resolveBody(final ResearchDetailModel.Detail detail) {
        if (detail == null || detail.recipeId() == null) {
            return Optional.empty();
        }
        final ClientLevel level = this.minecraft == null ? null : this.minecraft.level;
        if (level == null) {
            return Optional.empty();
        }
        return RecipePageDisplay.resolve(ResourceLocation.parse(detail.recipeId()),
                level.getRecipeManager(), level.registryAccess());
    }

    /**
     * Draw the resolved row in the panel's body region (BD-64), at the original's
     * offsets — the station label centred on its centre line, the ingredient grid
     * at {@code x + 16 + col * 32} / {@code y + 76 + row * 32}, the result beside
     * it at {@code x + 48, y + 32} ({@code GuiResearchRecipe#drawCraftingPage},
     * {@code reference/decompiled/thaumcraft/thaumcraft/client/gui/GuiResearchRecipe.java:755-946})
     * — scaled down, never up, to fit the region by {@link RecipePageLayout}, the
     * book's panel being narrower than the original's 256x181 pane.
     *
     * <p>The items are vanilla {@link GuiGraphics#renderItem} draws and every
     * cell is framed by the vanilla slot square: the original's parchment
     * backdrop and result plate are All Rights Reserved and are never committed
     * (D-004), which is BD-17's art delta, and the block's outline is code-drawn.
     * Every cell and the result carry the original's ingredient tooltip (its
     * {@code drawCraftingPage} mouse loops, lines 807-818 and 866-884), which is
     * what shows a {@code neoforge:components} ingredient's per-meta name — the
     * port's stand-in for the original's {@code getDisplayName(ItemStack)} path
     * (lines 791-793).</p>
     */
    private void renderRecipeBody(final GuiGraphics guiGraphics, final BookDetailPanelLayout panel,
                                  final RecipePageDisplay row, final int mouseX, final int mouseY) {
        final RecipePageLayout layout = panel.bodyLayout();
        final int slot = layout.slotSize();

        // The station label, centred on the original's centre line (lines 821-823
        // shaped, 887-890 shapeless); the keys ship verbatim in en_us.json.
        final String label = Component.translatable(row.station().labelKey()).getString();
        guiGraphics.drawString(this.font, label, layout.headerX(this.font.width(label)),
                layout.y(0), BODY_LABEL, false);

        // The original's ARR backdrop is not shipped: a code-drawn box (BD-17).
        guiGraphics.renderOutline(layout.x(0), layout.y(0),
                layout.size(RecipePageLayout.BLOCK_WIDTH),
                layout.size(RecipePageLayout.BLOCK_HEIGHT), BODY_FRAME);

        ItemStack hover = null;
        for (int cell = 0; cell < row.grid().size(); cell++) {
            final int col = cell % row.width();
            final int gridRow = cell / row.width();
            final int itemX = layout.cellX(col);
            final int itemY = layout.cellY(gridRow);
            guiGraphics.blitSprite(SLOT_SPRITE, layout.slotX(col), layout.slotY(gridRow), slot, slot);
            final ItemStack stack = row.grid().get(cell);
            if (!stack.isEmpty()) {
                guiGraphics.renderItem(stack, itemX, itemY);
                guiGraphics.renderItemDecorations(this.font, stack, itemX, itemY);
                if (within(mouseX, mouseY, itemX, itemY,
                        itemX + RecipePageLayout.ITEM, itemY + RecipePageLayout.ITEM)) {
                    hover = stack;
                }
            }
        }

        // The result beside the grid (lines 798-799, tooltip 807-818).
        final int resultX = layout.resultX();
        final int resultY = layout.resultY();
        guiGraphics.blitSprite(SLOT_SPRITE, layout.resultSlotX(), layout.resultSlotY(), slot, slot);
        guiGraphics.renderItem(row.result(), resultX, resultY);
        guiGraphics.renderItemDecorations(this.font, row.result(), resultX, resultY);
        if (within(mouseX, mouseY, resultX, resultY,
                resultX + RecipePageLayout.ITEM, resultY + RecipePageLayout.ITEM)) {
            hover = row.result();
        }
        if (hover != null) {
            guiGraphics.renderTooltip(this.font, hover, mouseX, mouseY);
        }
    }

    /**
     * Resolve the entry's port-family page body out of the {@code RecipeManager}
     * the client was sent (BOOK-R3, t_c3805f4c). The page state carries the
     * family and the original's recipes-map key only —
     * {@link ResearchDetailModel.Detail#pageRow()}, joined from the shipped
     * graph by {@code BookRecipePage} — so this is where a port recipe type is
     * first touched, on the client, and where the picture can only ever be the
     * row the game crafts with.
     *
     * @return the row's picture, or empty when the entry names no port-family
     *     page, no world is loaded, or the live manager carries no row for the
     *     page — in every one of those cases the panel shows its text body.
     */
    private Optional<PortRecipePageDisplay> resolvePortBody(final ResearchDetailModel.Detail detail) {
        if (detail == null || detail.pageRow() == null) {
            return Optional.empty();
        }
        final ClientLevel level = this.minecraft == null ? null : this.minecraft.level;
        if (level == null) {
            return Optional.empty();
        }
        return PortRecipePageDisplay.resolve(detail.pageRow(), detail.key(),
                level.getRecipeManager(), level.registryAccess());
    }

    /** Whether the family's block fits the panel's body region at its fitted scale. */
    private static boolean portBodyFits(final PortRecipePageDisplay body, final BookDetailPanelLayout panel) {
        return switch (body) {
            case PortRecipePageDisplay.CrucibleBody ignored ->
                    CruciblePageLayout.fits(panel.width(), panel.bodyHeight());
            case PortRecipePageDisplay.ArcaneBody ignored ->
                    ArcanePageLayout.fits(panel.width(), panel.bodyHeight());
            case PortRecipePageDisplay.InfusionBody ignored ->
                    InfusionPageLayout.fits(panel.width(), panel.bodyHeight());
            case PortRecipePageDisplay.InfusionEnchantmentBody ignored ->
                    InfusionEnchantmentPageLayout.fits(panel.width(), panel.bodyHeight());
        };
    }

    /** Draw the resolved port-family row in the panel's body region (BOOK-R3). */
    private void renderPortBody(final GuiGraphics guiGraphics, final BookDetailPanelLayout panel,
                                final PortRecipePageDisplay body, final int mouseX, final int mouseY) {
        switch (body) {
            case PortRecipePageDisplay.CrucibleBody crucible ->
                    renderCrucibleBody(guiGraphics, panel, crucible, mouseX, mouseY);
            case PortRecipePageDisplay.ArcaneBody arcane ->
                    renderArcaneBody(guiGraphics, panel, arcane, mouseX, mouseY);
            case PortRecipePageDisplay.InfusionBody infusion ->
                    renderInfusionBody(guiGraphics, panel, infusion, mouseX, mouseY);
            case PortRecipePageDisplay.InfusionEnchantmentBody enchantment ->
                    renderInfusionEnchantmentBody(guiGraphics, panel, enchantment, mouseX, mouseY);
        }
    }

    /**
     * Draw the crucible row at the original's offsets — the station label
     * centred on {@code x + 56}, the result at {@code (48, 36)}, the thrown
     * catalyst at {@code (26, 72)}, the aspect list in the original's
     * centring grid at {@code (28, 128 - 10 * rows)} with 20 px pitch
     * ({@code GuiResearchRecipe#drawCruciblePage},
     * {@code reference/decompiled/thaumcraft/thaumcraft/client/gui/GuiResearchRecipe.java:948-1075})
     * — scaled down, never up, through {@link CruciblePageLayout}.
     *
     * <p>The original's ARR backdrop is not shipped (D-004): the block is a
     * code-drawn outline and the two item cells carry the vanilla slot square
     * (BD-17's art delta, the same posture as the crafting body). The tags go
     * through the ported {@code UtilsFX.drawTag}
     * ({@link AspectTagRenderer#drawTag}) at alpha 1.0 — the original's
     * six-argument call ({@code :1000}) — and every cell and tag carries the
     * original's tooltip (its mouse loops at {@code :1032-1054, 1058-1071});
     * the tag tooltip names the aspect, its description line deferred with the
     * {@code tc.aspect.*} lang family (BD-173).</p>
     */
    private void renderCrucibleBody(final GuiGraphics guiGraphics, final BookDetailPanelLayout panel,
                                    final PortRecipePageDisplay.CrucibleBody row,
                                    final int mouseX, final int mouseY) {
        final float scale = CruciblePageLayout.scaleFor(panel.width(), panel.bodyHeight());
        final CruciblePageLayout layout = CruciblePageLayout.fit(
                panel.bodyCenteredLeft(Math.round(CruciblePageLayout.BLOCK_WIDTH * scale)),
                panel.bodyTop(), panel.width(), panel.bodyHeight());
        final int slot = layout.slotSize();

        final String label = Component.translatable("recipe.type.crucible").getString();
        guiGraphics.drawString(this.font, label, layout.headerX(this.font.width(label)),
                layout.y(0), BODY_LABEL, false);
        guiGraphics.renderOutline(layout.x(0), layout.y(0),
                layout.size(CruciblePageLayout.BLOCK_WIDTH),
                layout.size(CruciblePageLayout.BLOCK_HEIGHT), BODY_FRAME);

        ItemStack hover = null;
        final int resultX = layout.resultX();
        final int resultY = layout.resultY();
        guiGraphics.blitSprite(SLOT_SPRITE, layout.resultSlotX(), layout.resultSlotY(), slot, slot);
        guiGraphics.renderItem(row.result(), resultX, resultY);
        guiGraphics.renderItemDecorations(this.font, row.result(), resultX, resultY);
        if (within(mouseX, mouseY, resultX, resultY,
                resultX + RecipePageLayout.ITEM, resultY + RecipePageLayout.ITEM)) {
            hover = row.result();
        }
        final int catalystX = layout.catalystX();
        final int catalystY = layout.catalystY();
        guiGraphics.blitSprite(SLOT_SPRITE, layout.catalystSlotX(), layout.catalystSlotY(), slot, slot);
        guiGraphics.renderItem(row.catalyst(), catalystX, catalystY);
        guiGraphics.renderItemDecorations(this.font, row.catalyst(), catalystX, catalystY);
        if (within(mouseX, mouseY, catalystX, catalystY,
                catalystX + RecipePageLayout.ITEM, catalystY + RecipePageLayout.ITEM)) {
            hover = row.catalyst();
        }

        final List<Aspect> aspects = row.aspects().getAspectsSorted();
        final int count = aspects.size();
        for (int i = 0; i < count; i++) {
            final Aspect aspect = aspects.get(i);
            final int tagX = layout.aspectX(i, count);
            final int tagY = layout.aspectY(i, count);
            AspectTagRenderer.drawTag(guiGraphics, this.font, tagX, tagY,
                    aspect, row.aspects().getAmount(aspect), 0);
            if (within(mouseX, mouseY, tagX, tagY,
                    tagX + CruciblePageLayout.TAG, tagY + CruciblePageLayout.TAG)) {
                guiGraphics.renderTooltip(this.font, List.of(Component.literal(aspect.getName())),
                        Optional.empty(), mouseX, mouseY);
            }
        }
        if (hover != null) {
            guiGraphics.renderTooltip(this.font, hover, mouseX, mouseY);
        }
    }

    /** The cursor inside a box, as the original's tooltip loops tested it. */
    private static boolean within(final double mouseX, final double mouseY,
                                  final int x1, final int y1, final int x2, final int y2) {
        return mouseX >= x1 && mouseX <= x2 && mouseY >= y1 && mouseY <= y2;
    }

    /**
     * Draw the arcane row at the original's offsets — the station label
     * centred on {@code x + 56} ({@code :648-649}), the result at
     * {@code (48, 22)} with its tooltip box at {@code y + 27} ({@code :624,
     * :641}), the 3x3 ingredient grid from {@code (16, 66)} at a 32 px pitch
     * ({@code :663-664, :711-712}) and the aspect row at {@code y = 172}
     * centred by {@code (5 - n) * 8} ({@code :593}) — scaled down, never up,
     * through {@link ArcanePageLayout}.
     *
     * <p>The original's ARR backdrop, slot frame and dim pedestal glyph are
     * not shipped (D-004): the block is a code-drawn outline and every cell
     * carries the vanilla slot sprite (BD-17's art delta). Item cells and tags
     * carry the original's tooltips ({@code :641, :680-693, :600-602}); the
     * original's click-through line into the referencing recipe
     * ({@code recipe.clickthrough}, {@code :685-687}) rides the detail panel's
     * own link rows, not the body.</p>
     */
    private void renderArcaneBody(final GuiGraphics guiGraphics, final BookDetailPanelLayout panel,
                                  final PortRecipePageDisplay.ArcaneBody row,
                                  final int mouseX, final int mouseY) {
        final float scale = ArcanePageLayout.scaleFor(panel.width(), panel.bodyHeight());
        final ArcanePageLayout layout = ArcanePageLayout.fit(
                panel.bodyCenteredLeft(Math.round(ArcanePageLayout.BLOCK_WIDTH * scale)),
                panel.bodyTop(), panel.width(), panel.bodyHeight());
        final int slot = layout.slotSize();

        final String label = Component.translatable("recipe.type.arcane").getString();
        guiGraphics.drawString(this.font, label, layout.headerX(this.font.width(label)),
                layout.y(0), BODY_LABEL, false);
        guiGraphics.renderOutline(layout.x(0), layout.y(0),
                layout.size(ArcanePageLayout.BLOCK_WIDTH),
                layout.size(ArcanePageLayout.BLOCK_HEIGHT), BODY_FRAME);

        ItemStack hover = null;
        final int resultX = layout.resultX();
        final int resultY = layout.resultY();
        guiGraphics.blitSprite(SLOT_SPRITE, layout.resultSlotX(), layout.resultSlotY(), slot, slot);
        guiGraphics.renderItem(row.result(), resultX, resultY);
        guiGraphics.renderItemDecorations(this.font, row.result(), resultX, resultY);
        if (within(mouseX, mouseY, resultX, layout.y(ArcanePageLayout.RESULT_TIP_Y),
                resultX + RecipePageLayout.ITEM, layout.y(ArcanePageLayout.RESULT_TIP_Y)
                        + RecipePageLayout.ITEM)) {
            hover = row.result();
        }

        for (int cell = 0; cell < row.cells().size(); cell++) {
            final ItemStack stack = row.cells().get(cell);
            if (stack.isEmpty()) {
                continue;
            }
            final int cellX = layout.cellX(cell);
            final int cellY = layout.cellY(cell);
            guiGraphics.blitSprite(SLOT_SPRITE, layout.cellSlotX(cell), layout.cellSlotY(cell),
                    slot, slot);
            guiGraphics.renderItem(stack, cellX, cellY);
            guiGraphics.renderItemDecorations(this.font, stack, cellX, cellY);
            if (within(mouseX, mouseY, cellX, cellY,
                    cellX + RecipePageLayout.ITEM, cellY + RecipePageLayout.ITEM)) {
                hover = stack;
            }
        }

        final List<Aspect> aspects = row.aspects().getAspectsSorted();
        for (int i = 0; i < aspects.size(); i++) {
            final Aspect aspect = aspects.get(i);
            final int tagX = layout.aspectX(i, aspects.size());
            final int tagY = layout.aspectY();
            AspectTagRenderer.drawTag(guiGraphics, this.font, tagX, tagY,
                    aspect, row.aspects().getAmount(aspect), 0);
            if (within(mouseX, mouseY, tagX, tagY,
                    tagX + ArcanePageLayout.TAG, tagY + ArcanePageLayout.TAG)) {
                guiGraphics.renderTooltip(this.font, List.of(Component.literal(aspect.getName())),
                        Optional.empty(), mouseX, mouseY);
            }
        }
        if (hover != null) {
            guiGraphics.renderTooltip(this.font, hover, mouseX, mouseY);
        }
    }

    /**
     * Draw the infusion row at the original's offsets — the station label
     * centred on {@code x + 56} ({@code GuiResearchRecipe#drawInfusionPage},
     * {@code reference/decompiled/thaumcraft/thaumcraft/client/gui/GuiResearchRecipe.java:1162-1164}),
     * the instability line at {@code y + 194} ({@code :1165-1168}), the result
     * at {@code (48, 28)} ({@code :1214}), the infused input at {@code (48, 94)}
     * ({@code :1225}), the components on their circle around {@code (56, 102)}
     * ({@code :1244-1263}) and the aspect list in the original's centring grid
     * at {@code (8, 164 - 10 * rows)} ({@code :1182-1197}) — scaled down, never
     * up, through {@link InfusionPageLayout}.
     *
     * <p>The original's ARR altar art is not shipped (D-004): the block is a
     * code-drawn outline and every item cell carries the vanilla slot square
     * (BD-17's art delta, the crucible posture). Item cells and tags carry the
     * original's tooltips (its mouse loops at {@code :1276-1339}); the tag
     * tooltip names the aspect, its description line deferred with the
     * {@code tc.aspect.*} lang family (BD-173). The instability line composes
     * {@code tc.inst + " " + tc.inst.<min(5, instability/2)>} exactly as the
     * original did ({@code :1166}); the port's {@code tc.inst} value drops the
     * original's trailing space, so the rendered line carries one join space
     * where the original rendered two.</p>
     */
    private void renderInfusionBody(final GuiGraphics guiGraphics, final BookDetailPanelLayout panel,
                                    final PortRecipePageDisplay.InfusionBody row,
                                    final int mouseX, final int mouseY) {
        final float scale = InfusionPageLayout.scaleFor(panel.width(), panel.bodyHeight());
        final InfusionPageLayout layout = InfusionPageLayout.fit(
                panel.bodyCenteredLeft(Math.round(InfusionPageLayout.BLOCK_WIDTH * scale)),
                panel.bodyTop(), panel.width(), panel.bodyHeight());
        final int slot = layout.slotSize();

        final String label = Component.translatable("recipe.type.infusion").getString();
        guiGraphics.drawString(this.font, label, layout.headerX(this.font.width(label)),
                layout.y(0), BODY_LABEL, false);
        guiGraphics.renderOutline(layout.x(0), layout.y(0),
                layout.size(InfusionPageLayout.BLOCK_WIDTH),
                layout.size(InfusionPageLayout.BLOCK_HEIGHT), BODY_FRAME);

        ItemStack hover = null;
        final int resultX = layout.resultX();
        final int resultY = layout.resultY();
        guiGraphics.blitSprite(SLOT_SPRITE, layout.resultSlotX(), layout.resultSlotY(), slot, slot);
        guiGraphics.renderItem(row.result(), resultX, resultY);
        guiGraphics.renderItemDecorations(this.font, row.result(), resultX, resultY);
        if (within(mouseX, mouseY, resultX, resultY,
                resultX + RecipePageLayout.ITEM, resultY + RecipePageLayout.ITEM)) {
            hover = row.result();
        }
        final int inputX = layout.inputX();
        final int inputY = layout.inputY();
        guiGraphics.blitSprite(SLOT_SPRITE, layout.inputSlotX(), layout.inputSlotY(), slot, slot);
        guiGraphics.renderItem(row.input(), inputX, inputY);
        guiGraphics.renderItemDecorations(this.font, row.input(), inputX, inputY);
        if (within(mouseX, mouseY, inputX, inputY,
                inputX + RecipePageLayout.ITEM, inputY + RecipePageLayout.ITEM)) {
            hover = row.input();
        }
        final int componentCount = row.components().size();
        for (int i = 0; i < componentCount; i++) {
            final ItemStack stack = row.components().get(i);
            final int componentX = layout.componentX(i, componentCount);
            final int componentY = layout.componentY(i, componentCount);
            guiGraphics.blitSprite(SLOT_SPRITE, componentX - Math.round(scale),
                    componentY - Math.round(scale), slot, slot);
            guiGraphics.renderItem(stack, componentX, componentY);
            guiGraphics.renderItemDecorations(this.font, stack, componentX, componentY);
            if (within(mouseX, mouseY, componentX, componentY,
                    componentX + RecipePageLayout.ITEM, componentY + RecipePageLayout.ITEM)) {
                hover = stack;
            }
        }

        final List<Aspect> aspects = row.aspects().getAspectsSorted();
        final int count = aspects.size();
        for (int i = 0; i < count; i++) {
            final Aspect aspect = aspects.get(i);
            final int tagX = layout.aspectX(i, count);
            final int tagY = layout.aspectY(i, count);
            AspectTagRenderer.drawTag(guiGraphics, this.font, tagX, tagY,
                    aspect, row.aspects().getAmount(aspect), 0);
            if (within(mouseX, mouseY, tagX, tagY,
                    tagX + InfusionPageLayout.TAG, tagY + InfusionPageLayout.TAG)) {
                guiGraphics.renderTooltip(this.font, List.of(Component.literal(aspect.getName())),
                        Optional.empty(), mouseX, mouseY);
            }
        }

        final String instability = Component.translatable("tc.inst").getString() + " "
                + Component.translatable("tc.inst." + Math.min(5, row.instability() / 2)).getString();
        guiGraphics.drawString(this.font, instability,
                layout.headerX(this.font.width(instability)),
                layout.y(InfusionPageLayout.INSTABILITY_Y), BODY_LABEL, false);

        if (hover != null) {
            guiGraphics.renderTooltip(this.font, hover, mouseX, mouseY);
        }
    }

    /**
     * Draw the infusion-enchantment row at the original's offsets — the station
     * label centred on {@code x + 56} ({@code GuiResearchRecipe#drawInfusionEnchantingPage},
     * {@code reference/decompiled/thaumcraft/thaumcraft/client/gui/GuiResearchRecipe.java:1355-1357}),
     * the cycling enchantment name at {@code y + 24} in {@code 0x705090}
     * ({@code :1354, 1362-1364}), the XP line at {@code y + 40} in
     * {@code 0x508850} ({@code :1365-1368}), the instability line at
     * {@code y + 194} ({@code :1358-1361}), the components on their circle
     * around {@code (56, 102)} ({@code :1404-1424}) and the aspect grid with
     * amounts scaled by the cycling level ({@code :1381-1396}) — scaled down,
     * never up, through {@link InfusionEnchantmentPageLayout}.
     *
     * <p>The name is {@code Enchantment.getFullname(holder, level)} — the
     * 1.21.1 counterpart of the original's {@code getTranslatedName(level)} —
     * drawn as a plain string at the original's colour; the XP line prints
     * {@code baseXp * level} through the port's
     * {@code gui.thaumcraft.infusion_enchantment.levels} key, the original's
     * hardcoded {@code " levels"} suffix ({@code :1366}) under the
     * {@code container.thaumcraft.insufficient_vis} precedent. The level cycle
     * is the original's wall-clock second ({@code :1354}); the panel redraws
     * every frame, so it advances on its own. The backdrop art is not shipped
     * (D-004): code-drawn outline, vanilla slot squares on the component ring
     * (BD-17's art delta), original tooltips on every cell and tag.</p>
     */
    private void renderInfusionEnchantmentBody(final GuiGraphics guiGraphics,
                                               final BookDetailPanelLayout panel,
                                               final PortRecipePageDisplay.InfusionEnchantmentBody row,
                                               final int mouseX, final int mouseY) {
        final float scale = InfusionEnchantmentPageLayout.scaleFor(panel.width(), panel.bodyHeight());
        final InfusionEnchantmentPageLayout layout = InfusionEnchantmentPageLayout.fit(
                panel.bodyCenteredLeft(Math.round(InfusionEnchantmentPageLayout.BLOCK_WIDTH * scale)),
                panel.bodyTop(), panel.width(), panel.bodyHeight());
        final int slot = layout.slotSize();

        final String label = Component.translatable("recipe.type.infusionenchantment").getString();
        guiGraphics.drawString(this.font, label, layout.headerX(this.font.width(label)),
                layout.y(0), BODY_LABEL, false);
        guiGraphics.renderOutline(layout.x(0), layout.y(0),
                layout.size(InfusionEnchantmentPageLayout.BLOCK_WIDTH),
                layout.size(InfusionEnchantmentPageLayout.BLOCK_HEIGHT), BODY_FRAME);

        // The original's wall-clock level cycle (:1354): 1 + millis/1000 % maxLevel.
        final int level = 1 + (int) (System.currentTimeMillis() / 1000 % row.maxLevel());
        final String name = Enchantment.getFullname(row.enchantment(), level).getString();
        guiGraphics.drawString(this.font, name, layout.headerX(this.font.width(name)),
                layout.y(InfusionEnchantmentPageLayout.NAME_Y), ENCHANTMENT_NAME, false);
        final String xp = Component.translatable("gui.thaumcraft.infusion_enchantment.levels",
                row.baseXp() * level).getString();
        guiGraphics.drawString(this.font, xp, layout.headerX(this.font.width(xp)),
                layout.y(InfusionEnchantmentPageLayout.XP_Y), ENCHANTMENT_XP, false);

        ItemStack hover = null;
        final int componentCount = row.components().size();
        for (int i = 0; i < componentCount; i++) {
            final ItemStack stack = row.components().get(i);
            final int componentX = layout.componentX(i, componentCount);
            final int componentY = layout.componentY(i, componentCount);
            guiGraphics.blitSprite(SLOT_SPRITE, componentX - Math.round(scale),
                    componentY - Math.round(scale), slot, slot);
            guiGraphics.renderItem(stack, componentX, componentY);
            guiGraphics.renderItemDecorations(this.font, stack, componentX, componentY);
            if (within(mouseX, mouseY, componentX, componentY,
                    componentX + RecipePageLayout.ITEM, componentY + RecipePageLayout.ITEM)) {
                hover = stack;
            }
        }

        final List<Aspect> aspects = row.aspects().getAspectsSorted();
        final int count = aspects.size();
        for (int i = 0; i < count; i++) {
            final Aspect aspect = aspects.get(i);
            final int tagX = layout.aspectX(i, count);
            final int tagY = layout.aspectY(i, count);
            AspectTagRenderer.drawTag(guiGraphics, this.font, tagX, tagY,
                    aspect, row.aspects().getAmount(aspect) * level, 0);
            if (within(mouseX, mouseY, tagX, tagY,
                    tagX + InfusionEnchantmentPageLayout.TAG, tagY + InfusionEnchantmentPageLayout.TAG)) {
                guiGraphics.renderTooltip(this.font, List.of(Component.literal(aspect.getName())),
                        Optional.empty(), mouseX, mouseY);
            }
        }

        final String instability = Component.translatable("tc.inst").getString() + " "
                + Component.translatable("tc.inst." + Math.min(5, row.instability() / 2)).getString();
        guiGraphics.drawString(this.font, instability,
                layout.headerX(this.font.width(instability)),
                layout.y(InfusionEnchantmentPageLayout.INSTABILITY_Y), BODY_LABEL, false);

        if (hover != null) {
            guiGraphics.renderTooltip(this.font, hover, mouseX, mouseY);
        }
    }

    /** One wrapped row of the detail panel: its kind, its content, and its click target. */
    private record FlatLine(RowKind kind, FormattedCharSequence text, int color, String key) {
    }

    /** What a panel row draws as: wrapped text, the {@code <LINE>} rule, or the {@code <IMG>} placeholder. */
    private enum RowKind {
        TEXT,
        RULE,
        IMAGE
    }

    /**
     * Append one panel body, markup-mapped and wrapped to the column's width,
     * as FlatLine rows (t_77554687). The 1.7.10 page markup is mapped first by
     * {@link PageMarkup} — the measured inventory's one case per code: section
     * codes become {@link Style}s applied per run, {@code <BR>} becomes the
     * hard break the original wrapped on, {@code <LINE>}/{@code <IMG>} become
     * their documented rows. No raw code reaches a drawn row: clean text maps
     * to one run, and the fallbacks drop what they cannot map.
     */
    private void wrap(final List<FlatLine> out, final String text, final int color, final String key) {
        MutableComponent run = Component.empty();
        boolean hasText = false;
        for (final PageMarkup.Segment segment : PageMarkup.translate(text)) {
            if (segment instanceof PageMarkup.Text styledRun) {
                run = run.append(Component.literal(styledRun.text()).withStyle(toStyle(styledRun.style())));
                hasText = true;
            } else if (segment instanceof PageMarkup.Break) {
                // The original replaced <BR> with '\n' before wrapping
                // (TCFontRenderer.java:630-631); a real newline is a hard break
                // on 1.21.1's split path (StringSplitter.java:265).
                run = run.append("\n");
                hasText = true;
            } else if (segment instanceof PageMarkup.Rule) {
                flushWrapped(out, run, hasText, color, key);
                out.add(new FlatLine(RowKind.RULE, null, color, null));
                run = Component.empty();
                hasText = false;
            } else if (segment instanceof PageMarkup.Image image) {
                flushWrapped(out, run, hasText, color, key);
                out.add(new FlatLine(RowKind.IMAGE,
                        Component.literal(imagePlaceholder(image)).getVisualOrderText(), color, null));
                run = Component.empty();
                hasText = false;
            }
        }
        flushWrapped(out, run, hasText, color, key);
    }

    /** Wrap one accumulated styled run into TEXT rows; an empty run draws nothing. */
    private void flushWrapped(final List<FlatLine> out, final MutableComponent run, final boolean hasText,
                              final int color, final String key) {
        if (!hasText) {
            return;
        }
        for (final FormattedCharSequence line : this.font.split(run, DETAIL_WIDTH)) {
            out.add(new FlatLine(RowKind.TEXT, line, color, key));
        }
    }

    /**
     * The mapping's resolved style as 1.21.1's own: {@code TextColor.fromRgb}
     * for the legacy palette colour and the {@code Style} flag setters — the
     * faithful equivalents the inventory's verdicts name ({@code ChatFormatting}
     * carries every code; {@code Style.applyLegacyFormat} is the semantics
     * {@link PageMarkup} already resolved).
     */
    private static Style toStyle(final PageMarkup.MarkupStyle style) {
        Style out = Style.EMPTY;
        if (style.color() != null) {
            out = out.withColor(TextColor.fromRgb(style.color()));
        }
        if (style.bold()) {
            out = out.withBold(true);
        }
        if (style.italic()) {
            out = out.withItalic(true);
        }
        if (style.underlined()) {
            out = out.withUnderlined(true);
        }
        if (style.strikethrough()) {
            out = out.withStrikethrough(true);
        }
        if (style.obfuscated()) {
            out = out.withObfuscated(true);
        }
        return out;
    }

    /**
     * The {@code <IMG>} substitute's text: the original drew a scaled, centred
     * crop of the payload texture ({@code TCFontRenderer.java:576-592}); the
     * research textures are ARR and not shipped ({@code docs/asset-mapping.csv}
     * marks them UNUSED / local-build overlay only, D-004), so the row names
     * the image instead of drawing it. The payload travels in the segment and
     * is never dropped.
     */
    private static String imagePlaceholder(final PageMarkup.Image image) {
        final String name = image.parsed() && image.path() != null
                ? image.path().substring(image.path().lastIndexOf('/') + 1)
                : image.payload();
        return "[image: " + name + "]";
    }

    /** The state's colour: the original dims a locked node and pulses an open one (:370-376). */
    private static int stateColor(final ResearchDetailModel.State state) {
        return switch (state) {
            case COMPLETED -> DIM_TEXT;
            case AVAILABLE -> STATE_AVAILABLE;
            case LOCKED -> STATE_LOCKED;
        };
    }

    // ---------------------------------- the note / purchase arm (TC-M3-04-s-v)

    /**
     * The client's own readings for a click, as the original read them
     * in-process at {@code GuiResearchBrowser.java:683-727}: the
     * {@code research_difficulty} config value, the scribing kit
     * ({@code hasScribestuff}, {@code :104-108}), whether a note for this entry
     * is already carried, and the synced aspect pools. The server re-runs every
     * one of those gates on its own copy
     * ({@code ResearchManager.handlePlayerCompleteRequest} +
     * {@code ResearchManager.createResearchNoteForPlayer}), so a client that
     * lies about them gets nothing.
     */
    private ResearchDetailModel.AffordanceContext affordanceContext(final String key) {
        final List<ItemStack> rows =
                this.minecraft == null || this.minecraft.player == null
                        ? List.of() : this.minecraft.player.getInventory().items;
        final var pools = ClientNetworkData.aspectPools();
        return new ResearchDetailModel.AffordanceContext(
                TcConfig.getInt(TcConfigCatalog.RESEARCH_DIFFICULTY),
                ResearchManager.hasScribingInk(rows),
                ResearchManager.noteSlot(rows, key) >= 0,
                tag -> pools.getOrDefault(tag, 0));
    }

    /** What a click on {@code key} would ask the server for. */
    public BookNoteRequest.Request requestFor(final String key) {
        return this.details.affordance(key, playerKnowledge(), affordanceContext(key));
    }

    /**
     * Send the row's request on the single server path: the same
     * {@code PlayerCompleteToServerPayload} the note item's chain drives
     * research through — type 0 for an aspect purchase, type 1 for a note. The
     * book never completes research itself; {@code Arm.NOTE} asks the server
     * for a puzzle note and the note item is what completes the entry.
     *
     * <p>The popup is set on the click, as the original's was
     * ({@code :717-727}): the original had no reply packet to wait for and the
     * gates are identical on both sides, so the note is normally there.</p>
     */
    private void requestEntry(final String key) {
        final BookNoteRequest.Request request = requestFor(key);
        this.hint = request;
        switch (request.arm()) {
            case NONE -> {
                return;
            }
            case PURCHASE -> PacketDistributor.sendToServer(new PlayerCompleteToServerPayload(
                    key, PlayerCompleteToServerPayload.REQUEST_COMPLETE));
            case NOTE -> {
                PacketDistributor.sendToServer(new PlayerCompleteToServerPayload(
                        key, PlayerCompleteToServerPayload.REQUEST_NOTE));
                this.popupText = BookNoteRequest.popupMessage(ResearchManager.graph().entry(key));
                this.popupUntil = System.currentTimeMillis() + BookNoteRequest.POPUP_MILLIS;
            }
        }
    }

    /** The row under the cursor of the current page, or null (the original's node hit test). */
    private String rowAt(final int mouseX, final int mouseY) {
        final int left = paneLeft();
        final int top = paneTop();
        final List<ResearchBrowserModel.Row> rows =
                this.browser.page(this.browser.selectedCategory(), this.browser.page());
        for (int i = 0; i < rows.size(); i++) {
            final int rowTop = top + ROWS_TOP + i * ROW_PITCH;
            if (mouseX >= left + 8 && mouseX < left + LIST_WIDTH
                    && mouseY >= rowTop - 1 && mouseY < rowTop + ROW_PITCH - 1) {
                return rows.get(i).key();
            }
        }
        return null;
    }

    /** Recompute the hovered row's affordance (the original's render-time tooltip pass). */
    private void updateHover(final int mouseX, final int mouseY) {
        this.hoverX = mouseX;
        this.hoverY = mouseY;
        // BOOK-R4: in grid view the hovered thing is a node (the original's
        // currentHighlight, set by the same hit test its tooltip pass used).
        final String target = this.gridView
                ? graphLayout().nodeAt(visibleNodes(), mouseX, mouseY)
                : rowAt(mouseX, mouseY);
        this.hoveredNode = this.gridView ? target : null;
        this.hint = target == null
                ? new BookNoteRequest.Request(BookNoteRequest.Arm.NONE, null, null)
                : requestFor(target);
    }

    // ------------------------------------------- the node grid view (BOOK-R4)

    /**
     * The book state machine for the current category and the player's synced
     * knowledge — the same {@link ThaumonomiconBook} the game probes drive
     * through the {@code ThaumonomiconHost} seam, so the window and the probes
     * measure one model (D-019).
     */
    private ThaumonomiconBook bookView() {
        final ThaumonomiconBook book = ThaumonomiconBook.open(
                this.browser.graph(),
                ThaumonomiconKnowledge.of(playerKnowledge().researchKeys()));
        book.selectCategory(this.browser.selectedCategory());
        return book;
    }

    /** The placed nodes of the current category, gates included. */
    private List<BookNode> visibleNodes() {
        return bookView().frame().visibleNodes();
    }

    /**
     * The grid geometry for this frame: the original's viewport inside the pane
     * (pane+16/+17, 224x196 — {@code GuiResearchBrowser.java:253-254, :455-458})
     * at the current pan, clamped into the category's pan bounds (:165-179).
     */
    private BookGraphLayout graphLayout() {
        final var nodes = bookView().frame().nodes();
        final BookGraphLayout bounds = BookGraphLayout.forCategory(
                paneLeft() + BookGraphLayout.VIEW_OFFSET_X,
                paneTop() + BookGraphLayout.VIEW_OFFSET_Y,
                this.panX, this.panY, nodes);
        this.panX = bounds.clampPanX(this.panX);
        this.panY = bounds.clampPanY(this.panY);
        final BookGraphLayout layout = new BookGraphLayout(
                bounds.viewLeft(), bounds.viewTop(), this.panX, this.panY,
                bounds.minColumn(), bounds.maxColumn(), bounds.minRow(), bounds.maxRow());
        this.graphLayout = layout;
        return layout;
    }

    /**
     * Draw the node grid: viewport plate, prerequisite lines under the nodes,
     * node markers with the mapped item icon, and the hovered node's label at
     * the cursor (the original's tooltip, {@code :542-675}). Every position and
     * color comes from {@link BookGraphLayout}; the window computes nothing.
     */
    private void renderGraphView(final GuiGraphics guiGraphics, final int left, final int top,
                                 final int mouseX, final int mouseY) {
        final BookGraphLayout layout = graphLayout();
        final var frame = bookView().frame();
        guiGraphics.fill(layout.viewLeft(), layout.viewTop(),
                layout.viewLeft() + BookGraphLayout.VIEW_WIDTH,
                layout.viewTop() + BookGraphLayout.VIEW_HEIGHT,
                BookGraphLayout.VIEWPORT_PLATE_FILL);

        final java.util.Map<String, BookNode> byKey = new java.util.HashMap<>();
        for (final BookNode node : frame.nodes()) {
            byKey.put(node.key(), node);
        }
        for (final BookEdge edge : frame.edges()) {
            final BookNode parent = byKey.get(edge.parentKey());
            final BookNode child = byKey.get(edge.childKey());
            if (parent == null || child == null) {
                continue;
            }
            final int color = switch (BookGraphLayout.lineKind(parent, child)) {
                case COMPLETED -> BookGraphLayout.LINE_COLOR_COMPLETED;
                case AVAILABLE -> BookGraphLayout.LINE_COLOR_AVAILABLE;
                case VISIBLE -> BookGraphLayout.LINE_COLOR_VISIBLE;
                case NONE -> 0;
            };
            if (color == 0) {
                continue;
            }
            drawLine(guiGraphics,
                    layout.lineCenterX(parent.column()), layout.lineCenterY(parent.row()),
                    layout.lineCenterX(child.column()), layout.lineCenterY(child.row()), color);
        }

        final ResearchGraph graph = this.browser.graph();
        final PlayerKnowledgeData knowledge = playerKnowledge();
        for (final BookNode node : frame.nodes()) {
            if (!node.visible() || !layout.inViewport(node)) {
                continue;
            }
            final int fx = layout.frameX(node.column());
            final int fy = layout.frameY(node.row());
            final ResearchDetailModel.State state =
                    this.details.detail(node.key(), knowledge).state();
            final float shade = BookGraphLayout.nodeShade(node.known(),
                    state == ResearchDetailModel.State.AVAILABLE, Util.getMillis() / 50L);
            final int ring = switch (node.kind()) {
                case ROOT -> BookGraphLayout.NODE_ROOT_RING;
                case PARENTED -> BookGraphLayout.NODE_PARENTED_RING;
                case HIDDEN -> BookGraphLayout.NODE_HIDDEN_RING;
            };
            guiGraphics.fill(fx, fy, fx + BookGraphLayout.FRAME_SIZE,
                    fy + BookGraphLayout.FRAME_SIZE, tint(BookGraphLayout.NODE_PLATE_FILL, shade));
            guiGraphics.renderOutline(fx, fy, BookGraphLayout.FRAME_SIZE,
                    BookGraphLayout.FRAME_SIZE, tint(ring, shade));
            if (node.kind() == BookNode.Kind.ROOT) {
                // The original drew roots as round frames (:384-395); the port
                // has no circle primitive, so a root carries a second outline.
                guiGraphics.renderOutline(fx + 2, fy + 2, BookGraphLayout.FRAME_SIZE - 4,
                        BookGraphLayout.FRAME_SIZE - 4, tint(ring, shade));
            }
            renderNodeIcon(guiGraphics, layout, graph, node);
        }

        if (this.hoveredNode != null) {
            final ResearchBrowserModel.Row row = this.browser.row(this.hoveredNode);
            final String label = trim(row == null ? this.hoveredNode : row.label(), 40);
            guiGraphics.fill(mouseX + 4, mouseY - 3,
                    mouseX + 8 + label.length() * 6, mouseY + 9, TOOLTIP_BG);
            guiGraphics.drawString(this.font, Component.literal(label), mouseX + 7, mouseY, TEXT);
        }
    }

    /**
     * The node's icon: the entry's icon item mapped original-id to port-id by
     * the ledger join {@link BookIconMapping} carries, drawn only when the port
     * item is actually registered (an unregistered icon draws nothing — no
     * invented sprites, D-004). The icon's {@code meta} rides the port's
     * {@code item_meta} component, so BD-17's per-meta model chain resolves
     * the sprite the original's meta selected. {@code texture} icons draw
     * nothing: the research textures are ARR and not shipped (D-004).
     */
    private void renderNodeIcon(final GuiGraphics guiGraphics, final BookGraphLayout layout,
                                final ResearchGraph graph, final BookNode node) {
        final ResearchEntryData entry = graph.entry(node.key());
        final ResearchEntryData.Icon icon = entry == null ? null : entry.icon();
        if (icon == null || !"item".equals(icon.kind())) {
            return;
        }
        final String portId = BookIconMapping.portItem(icon.item());
        if (portId == null) {
            return;
        }
        final ResourceLocation id = ResourceLocation.tryParse(portId);
        if (id == null || !BuiltInRegistries.ITEM.containsKey(id)) {
            return;
        }
        final ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(id));
        if (icon.meta() != null && icon.meta() != 0) {
            stack.set(ModDataComponents.ITEM_META.get(), icon.meta());
        }
        guiGraphics.renderItem(stack,
                layout.iconX(node.column()), layout.iconY(node.row()));
    }

    /** The view toggle: the mode the click would switch to (port chrome, BD-174). */
    private void renderViewToggle(final GuiGraphics guiGraphics, final int left, final int top) {
        final String label = this.gridView ? "list view" : "graph view";
        final int textWidth = this.font.width(label);
        final int x = left + PANE_WIDTH - 8 - textWidth;
        final int y = top + 8;
        this.toggleLeft = x - 4;
        this.toggleTop = y - 3;
        this.toggleRight = x + textWidth + 4;
        this.toggleBottom = y + this.font.lineHeight + 3;
        guiGraphics.fill(this.toggleLeft, this.toggleTop, this.toggleRight, this.toggleBottom, PLATE_FILL);
        guiGraphics.drawString(this.font, Component.literal(label), x, y, DIM_TEXT);
    }

    /** Multiply a color's channels by the original's node shade (:354-375). */
    private static int tint(final int argb, final float shade) {
        final int alpha = argb & 0xFF000000;
        final int r = (int) (((argb >> 16) & 0xFF) * shade);
        final int g = (int) (((argb >> 8) & 0xFF) * shade);
        final int b = (int) ((argb & 0xFF) * shade);
        return alpha | (r << 16) | (g << 8) | b;
    }

    /**
     * A straight 2x2-pixel line: the port's stand-in for the original's wiggled
     * 3 px line ({@code :815-874}; the wiggle and its fade are animation the
     * port does not reproduce — BD-174). Endpoints are the layout's node
     * centers; the window adds no geometry.
     */
    private static void drawLine(final GuiGraphics guiGraphics, final int x0, final int y0,
                                 final int x1, final int y1, final int color) {
        final int dx = x1 - x0;
        final int dy = y1 - y0;
        final int steps = Math.max(Math.abs(dx), Math.abs(dy));
        if (steps == 0) {
            guiGraphics.fill(x0, y0, x0 + 2, y0 + 2, color);
            return;
        }
        for (int i = 0; i <= steps; i++) {
            final int x = x0 + dx * i / steps;
            final int y = y0 + dy * i / steps;
            guiGraphics.fill(x, y, x + 2, y + 2, color);
        }
    }

    /**
     * The hint line, drawn beside the cursor inside the book pane (the original
     * drew it beside the hovered node, {@code :554-660}); the colour is the
     * original's per-state colour and the box behind it is the original's
     * translucent black ({@code :558}).
     */
    private void renderHoverHint(final GuiGraphics guiGraphics, final int left, final int top) {
        if (this.hint.hintKey() == null) {
            return;
        }
        final String text = Component.translatable(this.hint.hintKey()).getString();
        final int width = this.font.width(text);
        final int x = Math.max(left + 2, Math.min(this.hoverX - width / 2, left + PANE_WIDTH - width - 3));
        final int y = top + PANE_HEIGHT - this.font.lineHeight - 4;
        guiGraphics.fill(x - 3, y - 3, x + width + 3, y + this.font.lineHeight + 2, 0x80000000);
        guiGraphics.drawString(this.font, text, x, y - 1,
                0xFF000000 | BookNoteRequest.colorFor(this.hint.hintKey()), false);
    }

    /**
     * The "got a research note!" popup: the original wrapped the message at
     * 150 px ({@code font.split(popupmessage, 150)}) and drew it centred on the
     * graph pane — {@code xq = (width - paneWidth)/2 + 128},
     * {@code yq = (height - paneHeight)/2 + 128} ({@code :187-191}) — in its
     * khaki colour, while {@code popuptime} was ahead of the clock. The book's
     * 256x230 pane is the same pane the original's centre sat in, so the
     * centre is this pane's centre.
     */
    private void renderPopup(final GuiGraphics guiGraphics, final int left, final int top) {
        if (this.popupText == null || System.currentTimeMillis() > this.popupUntil) {
            return;
        }
        final List<FormattedCharSequence> lines =
                this.font.split(this.popupText, BookNoteRequest.POPUP_WRAP);
        final int blockHeight = lines.size() * this.font.lineHeight;
        final int centreX = left + PANE_WIDTH / 2;
        final int centreY = top + PANE_HEIGHT / 2;
        int y = centreY - blockHeight / 2;
        for (final FormattedCharSequence line : lines) {
            final int x = centreX - this.font.width(line) / 2;
            guiGraphics.drawString(this.font, line, x, y,
                    0xFF000000 | BookNoteRequest.COLOR_POPUP, false);
            y += this.font.lineHeight;
        }
    }

    /** The last popup text set by a note request (test seam; null before the first). */
    public Component popupText() {
        return this.popupText;
    }

    /** The affordance of the row under the cursor, as of the last frame. */
    public BookNoteRequest.Request hint() {
        return this.hint;
    }

    private String categoryLabel(final String categoryKey) {
        for (final ResearchBrowserModel.Tab tab : this.browser.tabs()) {
            if (tab.key().equals(categoryKey)) {
                return tab.label();
            }
        }
        return categoryKey;
    }

    private static String trim(final String label, final int max) {
        return label.length() <= max ? label : label.substring(0, max - 1) + "...";
    }
}
