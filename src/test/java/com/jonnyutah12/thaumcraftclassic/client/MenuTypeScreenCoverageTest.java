package com.jonnyutah12.thaumcraftclassic.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.jonnyutah12.thaumcraftclassic.menus.ArcaneWorkbenchMenu;
import com.jonnyutah12.thaumcraftclassic.menus.AlchemyFurnaceMenu;
import com.jonnyutah12.thaumcraftclassic.menus.ArcaneBoreMenu;
import com.jonnyutah12.thaumcraftclassic.menus.ChestHungryMenu;
import com.jonnyutah12.thaumcraftclassic.menus.DeconstructionTableMenu;
import com.jonnyutah12.thaumcraftclassic.menus.FocalManipulatorMenu;
import com.jonnyutah12.thaumcraftclassic.menus.FocusPouchMenu;
import com.jonnyutah12.thaumcraftclassic.menus.HandMirrorMenu;
import com.jonnyutah12.thaumcraftclassic.menus.HoverHarnessMenu;
import com.jonnyutah12.thaumcraftclassic.menus.MagicBoxMenu;
import com.jonnyutah12.thaumcraftclassic.menus.PechMenu;
import com.jonnyutah12.thaumcraftclassic.menus.ResearchTableMenu;
import com.jonnyutah12.thaumcraftclassic.menus.SpaMenu;
import com.jonnyutah12.thaumcraftclassic.menus.ThaumatoriumMenu;
import com.jonnyutah12.thaumcraftclassic.menus.TrunkMenu;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Constructor;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * TC-M7-04-s acceptance for screen coverage: <b>every {@code MenuType} the mod
 * registers is paired with a client screen</b>, each screen has the 1.21.1
 * shape {@code RegisterMenuScreensEvent} demands, and each title falls back to a
 * lang key that actually ships.
 *
 * <p>Why this test exists in this shape. The mod shipped zero screens before
 * TC-M7-04 and the {@code wip-salvage} tree contains no screen sources
 * ({@code git ls-tree -r --name-only wip-salvage | grep -icE "screen|gui"} = 0),
 * so GUI parity here is <i>authoring</i>: the failure mode to guard against is
 * not a mis-ported screen, it is a menu type that opens a blank window. The
 * catalogs are therefore parsed for their {@code MenuType} declarations and
 * every one of them must appear in {@link ModClientScreens}' wiring — a new
 * menu type added without a screen fails this test instead of shipping a blank
 * GUI.</p>
 *
 * <p>Level of proof, stated honestly: this is contract + source-wiring level on
 * a plain JVM. {@code RegisterMenuScreensEvent} cannot be fired for real here —
 * the mod-bus handler resolves each {@code DeferredHolder}, and the unit harness
 * bootstraps the vanilla registries frozen (the reason cr1's fifth assertion was
 * dropped). A live check of the screen map needs a real client; the game-test
 * harness is a dedicated server and never sees the event. Rendered pixels are
 * not proved by anything in this repo's CI.</p>
 *
 * <p>TC-M7-04-m1 grew the table with the two device machines ({@code
 * gui_alchemy_furnace} = original gui_id 9, {@code gui_arcane_bore} = gui_id
 * 15), whose tiles gained {@code MenuProvider}s in that commit. The crucible
 * is not in this table: the 1.7.10 crucible ships no GUI at all (no {@code
 * GuiCrucible} in the reference {@code client/gui/}, and both proxy
 * {@code getServerGuiElement}/{@code getClientGuiElement} switches return
 * null for every crucible id), proved by {@code CrucibleGuiParityTest}.</p>
 */
class MenuTypeScreenCoverageTest {

    /** screen class -> { catalog class, holder field, menu class, registered id }. */
    private static final Map<Class<?>, ScreenUnderTest> SCREENS = new LinkedHashMap<>();
    /** menu class -> registered id, parsed from the catalogs. */
    private static final Map<String, String> EXPECTED_HOLDERS = new LinkedHashMap<>();

    static {
        SCREENS.put(TrunkScreen.class, new ScreenUnderTest("CatalogTrinketsLoot", "GUI_TRUNK",
                TrunkMenu.class, "gui_trunk"));
        SCREENS.put(HandMirrorScreen.class, new ScreenUnderTest("CatalogTrinketsLoot", "GUI_HAND_MIRROR",
                HandMirrorMenu.class, "gui_hand_mirror"));
        SCREENS.put(DeconstructionTableScreen.class, new ScreenUnderTest("CatalogFurniture", "MENU_DECON_TABLE",
                DeconstructionTableMenu.class, "gui_decon_table"));
        SCREENS.put(MagicBoxScreen.class, new ScreenUnderTest("CatalogFurniture", "MENU_MAGIC_BOX",
                MagicBoxMenu.class, "gui_magic_box"));
        SCREENS.put(SpaScreen.class, new ScreenUnderTest("CatalogFurniture", "MENU_SPA",
                SpaMenu.class, "gui_spa"));
        SCREENS.put(ArcaneWorkbenchScreen.class, new ScreenUnderTest("CatalogArcaneWorkbench",
                "MENU_ARCANE_WORKBENCH", ArcaneWorkbenchMenu.class, "gui_arcane_workbench"));
        SCREENS.put(ThaumatoriumScreen.class, new ScreenUnderTest("CatalogThaumatorium",
                "MENU_THAUMATORIUM", ThaumatoriumMenu.class, "gui_thaumatorium"));
        SCREENS.put(ResearchTableScreen.class, new ScreenUnderTest("CatalogFurniture",
                "MENU_RESEARCH_TABLE", ResearchTableMenu.class, "gui_research_table"));
        // TC-M7-04-m1: the device machines (original gui ids 9 and 15).
        SCREENS.put(AlchemyFurnaceScreen.class, new ScreenUnderTest("CatalogEssentiaStorage", "MENU_ALCHEMY_FURNACE",
                AlchemyFurnaceMenu.class, "gui_alchemy_furnace"));
        SCREENS.put(ArcaneBoreScreen.class, new ScreenUnderTest("CatalogDevices", "MENU_ARCANE_BORE",
                ArcaneBoreMenu.class, "gui_arcane_bore"));
        // TC-M7-04-m3-b (t_63e11e8c): PechScreen extends AbstractContainerScreen<PechMenu>
        // directly, so it takes the strict contract this test enforces. The golem and
        // research-note screens stay out of SCREENS: their superclass identity deviates
        // (BD-49/BD-70, rows in docs/BEHAVIORAL_DEVIATIONS.md) and the strict
        // everyScreenIsAContainerScreenForItsOwnMenu assertion is exactly where that
        // deviation lands - their parity lives in GolemMenuGameTest / GolemGuiParityTest.
        SCREENS.put(PechScreen.class, new ScreenUnderTest("CatalogPech", "GUI_PECH",
                PechMenu.class, "gui_pech"));
        // TC-M7-04-m3: the focus pouch's menu type lives in the foci family's
        // catalog (TC-M6-02's CatalogFoci), not the two GUI catalogs.
        SCREENS.put(FocusPouchScreen.class, new ScreenUnderTest("CatalogFoci", "GUI_FOCUS_POUCH",
                FocusPouchMenu.class, "gui_focus_pouch"));
        // TC-M6-05-tile (t_0d5e85b6): the focal manipulator's window shell over
        // the tile card's menu contract; the screen lane (t_8225c22f) replaces
        // the shell's drawing with the original's minigame.
        SCREENS.put(FocalManipulatorScreen.class, new ScreenUnderTest("CatalogFurniture", "MENU_FOCAL_MANIPULATOR",
                FocalManipulatorMenu.class, "gui_focal_manupulator"));
        // TC-M7-04-m3-c: the hover harness window (original gui_id 17). Its menu
        // type rides the armour family's catalog (CatalogArmor), the harness
        // item's own holder.
        SCREENS.put(HoverHarnessScreen.class, new ScreenUnderTest("CatalogArmor", "GUI_HOVER_HARNESS",
                HoverHarnessMenu.class, "gui_hover_harness"));
        // TC-M7-04 / t_6ee4182f: the hungry chest window (original gui_id 11,
        // handler -). Its menu type rides the chest block's own catalog
        // (CatalogFurniture); the menu binds the tile's live 27 slots (BD-171).
        SCREENS.put(ChestHungryScreen.class, new ScreenUnderTest("CatalogFurniture", "MENU_CHEST_HUNGRY",
                ChestHungryMenu.class, "gui_chest_hungry"));

        EXPECTED_HOLDERS.put("CatalogTrinketsLoot.GUI_TRUNK", "gui_trunk");
        EXPECTED_HOLDERS.put("CatalogTrinketsLoot.GUI_HAND_MIRROR", "gui_hand_mirror");
        EXPECTED_HOLDERS.put("CatalogFurniture.MENU_DECON_TABLE", "gui_decon_table");
        EXPECTED_HOLDERS.put("CatalogFurniture.MENU_MAGIC_BOX", "gui_magic_box");
        EXPECTED_HOLDERS.put("CatalogFurniture.MENU_SPA", "gui_spa");
        EXPECTED_HOLDERS.put("CatalogArcaneWorkbench.MENU_ARCANE_WORKBENCH", "gui_arcane_workbench");
        EXPECTED_HOLDERS.put("CatalogThaumatorium.MENU_THAUMATORIUM", "gui_thaumatorium");
        EXPECTED_HOLDERS.put("CatalogFurniture.MENU_RESEARCH_TABLE", "gui_research_table");
        EXPECTED_HOLDERS.put("CatalogEssentiaStorage.MENU_ALCHEMY_FURNACE", "gui_alchemy_furnace");
        EXPECTED_HOLDERS.put("CatalogDevices.MENU_ARCANE_BORE", "gui_arcane_bore");
        EXPECTED_HOLDERS.put("CatalogPech.GUI_PECH", "gui_pech");
        EXPECTED_HOLDERS.put("CatalogFoci.GUI_FOCUS_POUCH", "gui_focus_pouch");
        EXPECTED_HOLDERS.put("CatalogFurniture.MENU_FOCAL_MANIPULATOR", "gui_focal_manupulator");
        EXPECTED_HOLDERS.put("CatalogArmor.GUI_HOVER_HARNESS", "gui_hover_harness");
        EXPECTED_HOLDERS.put("CatalogFurniture.MENU_CHEST_HUNGRY", "gui_chest_hungry");
    }

    private record ScreenUnderTest(String catalog, String holder, Class<?> menu, String id) {
    }

    // ------------------------------------------------- contract level

    @Test
    void everyScreenIsAContainerScreenForItsOwnMenu() {
        for (final Map.Entry<Class<?>, ScreenUnderTest> entry : SCREENS.entrySet()) {
            final Class<?> screen = entry.getKey();
            final ScreenUnderTest expected = entry.getValue();
            assertEquals(AbstractContainerScreen.class, screen.getSuperclass(),
                    screen.getSimpleName() + " must extend 1.21.1's AbstractContainerScreen");
            final Type superType = screen.getGenericSuperclass();
            assertTrue(superType instanceof ParameterizedType,
                    screen.getSimpleName() + "'s base must be parameterized");
            assertEquals(expected.menu(), ((ParameterizedType) superType).getActualTypeArguments()[0],
                    screen.getSimpleName() + " must be parameterized on " + expected.menu().getSimpleName());
            assertTrue(MenuAccess.class.isAssignableFrom(screen),
                    screen.getSimpleName() + " must supply the MenuAccess pairing the event requires");
            assertTrue(Screen.class.isAssignableFrom(screen), screen.getSimpleName() + " must be a Screen");
            assertTrue(AbstractContainerMenu.class.isAssignableFrom(expected.menu()),
                    expected.menu().getSimpleName() + " must be a menu type");
        }
    }

    @Test
    void everyScreenHasThe1211ScreenConstructorShape() throws Exception {
        for (final Map.Entry<Class<?>, ScreenUnderTest> entry : SCREENS.entrySet()) {
            final Class<?> screen = entry.getKey();
            final Constructor<?> ctor = screen.getConstructor(entry.getValue().menu(), Inventory.class,
                    Component.class);
            assertNotNull(ctor, "1.21.1 builds a container screen as (menu, inventory, title-from-the-packet): "
                    + screen.getSimpleName());
        }
    }

    @Test
    void everyTitleKeyIsTheShippedMenuKey() throws Exception {
        for (final Map.Entry<Class<?>, ScreenUnderTest> entry : SCREENS.entrySet()) {
            final Class<?> screen = entry.getKey();
            final String id = entry.getValue().id();
            final String key = "container.thaumcraft." + id;
            final java.lang.reflect.Field titleKey = screen.getDeclaredField("TITLE_KEY");
            titleKey.setAccessible(true);
            assertEquals(key, titleKey.get(null),
                    screen.getSimpleName() + " must fall back to the key its own menu type ships");
            assertTrue(langKeyIsShipped(key), key + " must ship in en_us.json (the screen title fallback)");
        }
    }

    @Test
    void theBoreReadoutTextKeysAreShipped() throws Exception {
        // GuiArcaneBore's six literals (the original hard-codes English; the
        // port ships them as lang keys so the readout is translatable).
        for (final String suffix : new String[] {"width", "speed", "other", "native", "fortune", "silk"}) {
            final String key = "gui.thaumcraft.arcane_bore." + suffix;
            assertTrue(langKeyIsShipped(key), key + " must ship (the bore readout rows)");
        }
    }

    // --------------------------------------------------- coverage level

    @Test
    void everyMenuTypeDeclaredInTheCatalogsIsWiredToAScreen() throws Exception {
        final String wiring = readSource("src/main/java/com/jonnyutah12/thaumcraftclassic/client/ModClientScreens.java");
        for (final Map.Entry<Class<?>, ScreenUnderTest> entry : SCREENS.entrySet()) {
            final ScreenUnderTest expected = entry.getValue();
            assertTrue(wiring.contains("event.register(" + expected.catalog() + "." + expected.holder()
                            + ".get(), " + entry.getKey().getSimpleName() + "::new)"),
                    "a registered menu type with no screen registration: "
                            + expected.catalog() + "." + expected.holder());
        }
        assertEquals(15, SCREENS.size(), "the fifteen gui rows whose menus have a screen on this tree: the five "
                + "TC-M7-04-s rows, the workbench, the thaumatorium, the research table, the two device machines "
                + "TC-M7-04-m1 lands (gui_alchemy_furnace = original gui_id 9, gui_arcane_bore = gui_id 15), "
                + "the pech trade window TC-M7-04-m3-b lands (gui_pech = original gui_id 1), the focus pouch "
                + "TC-M7-04-m3 lands (gui_focus_pouch = original gui_id 5), the focal manipulator shell "
                + "TC-M6-05-tile lands (gui_focal_manupulator = original gui_id 20; its screen drawing rides "
                + "t_8225c22f), the hover harness TC-M7-04-m3-c lands (gui_hover_harness = original gui_id 17) "
                + "and the hungry chest TC-M7-04 / t_6ee4182f lands (gui_chest_hungry = original gui_id 11 — "
                + "the last gui row to gain a menu type, BD-171). "
                + "The golem and research-note screens stay outside this strict table (BD-49/BD-70).");
    }

    @Test
    void catalogSourcesDeclareExactlyTheWiredScreensMenus() throws Exception {
        final Map<String, String> declared = new LinkedHashMap<>();
        collectDeclaredMenuTypes("src/main/java/com/jonnyutah12/thaumcraftclassic/registration/catalog/CatalogTrinketsLoot.java",
                "CatalogTrinketsLoot", declared);
        collectDeclaredMenuTypes("src/main/java/com/jonnyutah12/thaumcraftclassic/registration/catalog/CatalogFurniture.java",
                "CatalogFurniture", declared);
        collectDeclaredMenuTypes("src/main/java/com/jonnyutah12/thaumcraftclassic/registration/catalog/CatalogArcaneWorkbench.java",
                "CatalogArcaneWorkbench", declared);
        collectDeclaredMenuTypes("src/main/java/com/jonnyutah12/thaumcraftclassic/registration/catalog/CatalogThaumatorium.java",
                "CatalogThaumatorium", declared);
        collectDeclaredMenuTypes("src/main/java/com/jonnyutah12/thaumcraftclassic/registration/catalog/CatalogEssentiaStorage.java",
                "CatalogEssentiaStorage", declared);
        collectDeclaredMenuTypes("src/main/java/com/jonnyutah12/thaumcraftclassic/registration/catalog/CatalogDevices.java",
                "CatalogDevices", declared);
        collectDeclaredMenuTypes("src/main/java/com/jonnyutah12/thaumcraftclassic/registration/catalog/CatalogPech.java",
                "CatalogPech", declared);
        collectDeclaredMenuTypes("src/main/java/com/jonnyutah12/thaumcraftclassic/registration/catalog/CatalogFoci.java",
                "CatalogFoci", declared);
        collectDeclaredMenuTypes("src/main/java/com/jonnyutah12/thaumcraftclassic/registration/catalog/CatalogArmor.java",
                "CatalogArmor", declared);
        assertEquals(EXPECTED_HOLDERS, declared,
                "the catalogs' MenuType declarations and this test's expectations must agree; a new menu type "
                        + "needs a screen and an entry here");
    }

    @Test
    void everyScreenIsRegisteredFromTheClientOnlyModBusHandler() throws Exception {
        final String wiring = readSource("src/main/java/com/jonnyutah12/thaumcraftclassic/client/ModClientScreens.java");
        assertTrue(wiring.contains("@EventBusSubscriber(modid = ThaumcraftClassic.MOD_ID,"),
                "the screen wiring must be self-registering for this mod");
        assertTrue(wiring.contains("bus = EventBusSubscriber.Bus.MOD"),
                "RegisterMenuScreensEvent is a mod-bus event in NeoForge 21.1");
        assertTrue(wiring.contains("value = Dist.CLIENT"),
                "the wiring is client-only, so a dedicated server never loads a screen class");
        assertTrue(wiring.contains("@SubscribeEvent"), "21.1 needs @SubscribeEvent on the handler");
        assertTrue(wiring.contains("RegisterMenuScreensEvent event"),
                "the handler must take RegisterMenuScreensEvent");
    }

    @Test
    void everyScreenClassIsClientOnly() throws Exception {
        for (final Class<?> screen : SCREENS.keySet()) {
            final String source = readSource("src/main/java/com/jonnyutah12/thaumcraftclassic/client/"
                    + screen.getSimpleName() + ".java");
            assertTrue(source.contains("@OnlyIn(Dist.CLIENT)"),
                    screen.getSimpleName() + " must be annotated client-only");
            assertTrue(source.contains("import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;"),
                    screen.getSimpleName() + " must extend the 1.21.1 container screen");
        }
    }

    // ---------------------------------------------------- menu buttons

    @Test
    void theScreensSendTheOriginalMenuButtonIds() throws Exception {
        // Original: GuiDeconstructionTable's aspect box and GuiSpa's mix box both
        // call handleInventoryButtonClick(containerId, 1).
        assertEquals(1, DeconstructionTableScreen.BUTTON_COLLECT_ASPECT);
        assertEquals(1, SpaScreen.BUTTON_TOGGLE_MIX);
        // GuiPech.java:62 sends handleInventoryButtonClick(containerId, 0) - the dice is
        // button 0, NOT the trunk/spa id 1 (run 418's audit of the WIP, kept in the landing).
        assertEquals(0, PechMenu.DICE_BUTTON);
        for (final Class<?> screen : new Class<?>[] {DeconstructionTableScreen.class, SpaScreen.class,
                PechScreen.class}) {
            final String source = readSource("src/main/java/com/jonnyutah12/thaumcraftclassic/client/"
                    + screen.getSimpleName() + ".java");
            assertTrue(source.contains("handleInventoryButtonClick(this.menu.containerId,"),
                    screen.getSimpleName() + " must submit the original's menu button");
        }
    }

    // ---------------------------------------- TC-M7-04-m4: synced channels

    @Test
    void theDeconAspectStateTravelsInAMenuDataSlot() throws Exception {
        // BD-17 closure: the 1.7.10 GUI read tableInventory.aspect off the tile;
        // the port ships it as the aspect registry id + 1 in data slot 1 (0 = none).
        assertEquals(0, DeconstructionTableMenu.DATA_BREAK_TIME, "the original's own slot stays slot 0");
        assertEquals(1, DeconstructionTableMenu.DATA_ASPECT, "the aspect joins beside it");
        assertEquals(0, DeconstructionTableMenu.encodeAspectIndex(null), "no aspect encodes as 0");
        org.junit.jupiter.api.Assertions.assertNull(DeconstructionTableMenu.decodeAspectIndex(0),
                "0 decodes back to no aspect");
        org.junit.jupiter.api.Assertions.assertNull(DeconstructionTableMenu.decodeAspectIndex(1 << 20),
                "an id the registry never served decodes to no aspect");
        final String menu = readSource("src/main/java/com/jonnyutah12/thaumcraftclassic/menus/"
                + "DeconstructionTableMenu.java");
        assertTrue(menu.contains("return 2;") && menu.contains("addDataSlots(data)"),
                "the menu must carry two data slots to the client");
        assertTrue(menu.contains("table.aspect = decodeAspectIndex(value)"),
                "the client landing point writes the sync into the tile the getter reads");
        final String screen = readSource("src/main/java/com/jonnyutah12/thaumcraftclassic/client/"
                + "DeconstructionTableScreen.java");
        assertTrue(screen.contains("menu.getRevealedAspect()") && screen.contains("drawAspectTag"),
                "the screen draws the aspect only from the synced getter (BD-17)");
    }

    @Test
    void theSpaTankAndMixStateTravelInMenuDataSlots() throws Exception {
        assertEquals(0, SpaMenu.DATA_FLUID_ID);
        assertEquals(1, SpaMenu.DATA_FLUID_AMOUNT);
        assertEquals(2, SpaMenu.DATA_CAPACITY, "the original 5000 mB tank scales the 48 px column");
        assertEquals(3, SpaMenu.DATA_MIX);
        final String menu = readSource("src/main/java/com/jonnyutah12/thaumcraftclassic/menus/SpaMenu.java");
        assertTrue(menu.contains("return 4;") && menu.contains("addDataSlots(data)"),
                "the spa menu must carry four data slots to the client");
        assertTrue(menu.contains("spa.setTankFromSync") && menu.contains("spa.setMixFromSync"),
                "the client landing point writes the sync into the tile the getters read");
        final String screen = readSource("src/main/java/com/jonnyutah12/thaumcraftclassic/client/SpaScreen.java");
        assertTrue(screen.contains("ContainerLayout.scaledFluidHeight")
                        && screen.contains("ContainerLayout.fluidTop"),
                "the fluid column must use the original's floor-scaled bottom-up fill");
        assertTrue(screen.contains("menu.getMix()"),
                "the 8x8 mix indicator must draw from the synced flag, on filled / off framed");
        assertTrue(screen.contains("ContainerLayout.SPA_MIX_TIP_X")
                        && screen.contains("ContainerLayout.SPA_TANK_TIP_X"),
                "the original's two tooltip boxes must be the hover boxes");
    }

    @Test
    void theMagicBoxPageIsAMenuRebindWithSyncedState() throws Exception {
        assertEquals(2, MagicBoxMenu.BUTTON_PAGE_PREV, "button 1 stays the original sort");
        assertEquals(3, MagicBoxMenu.BUTTON_PAGE_NEXT);
        assertEquals(0, MagicBoxMenu.DATA_PAGE);
        assertEquals(1, MagicBoxMenu.DATA_BOX_SLOTS,
                "the client can't flood-fill the cluster itself, so the size is synced");
        final String menu = readSource("src/main/java/com/jonnyutah12/thaumcraftclassic/menus/MagicBoxMenu.java");
        assertTrue(menu.contains("new Slot(this.box, start + i")
                        && menu.contains("this.slots.set(i, rebound)"),
                "the rebind swaps the bound slots to the new page's box-slot window "
                        + "(review fix 2026-12-18: the first port rewrote Slot#index — the "
                        + "menu position — which 1.21.1 item access never reads; the swap "
                        + "is the same clear-and-rebind the original performed)");
        assertTrue(menu.contains("ContainerLayout.MAGIC_BOX_PAGE_SLOTS"),
                "the page size is the original's 3 rows of 9");
        assertTrue(menu.contains("ContainerLayout.clampPage"),
                "the window clamps to the box's page range");
        final String screen = readSource("src/main/java/com/jonnyutah12/thaumcraftclassic/client/MagicBoxScreen.java");
        assertTrue(screen.contains("MagicBoxMenu.BUTTON_PAGE_PREV")
                        && screen.contains("MagicBoxMenu.BUTTON_PAGE_NEXT"),
                "the arrows submit the page buttons");
        assertTrue(screen.contains("menu.getPageCount()") && screen.contains("menu.getCurrentPage()"),
                "the counter is synced state, not a client guess");
        assertEquals("1/3", MagicBoxScreen.pageLabel(0, 3).getString());
        assertEquals("8/8", MagicBoxScreen.pageLabel(7, 8).getString());
    }

    @Test
    void theTrunkStayControlIsDrawnClickedAndSynced() throws Exception {
        assertEquals(1, TrunkMenu.BUTTON_TOGGLE_STAY, "the original stay button id");
        assertEquals(0, TrunkMenu.DATA_STAY, "the stay flag ships in the menu's data");
        final String menu = readSource("src/main/java/com/jonnyutah12/thaumcraftclassic/menus/TrunkMenu.java");
        assertTrue(menu.contains("trunk.trunkStay()") && menu.contains("addDataSlots(data)"),
                "the server reads the host and the flag syncs to the client");
        final String screen = readSource("src/main/java/com/jonnyutah12/thaumcraftclassic/client/TrunkScreen.java");
        assertTrue(screen.contains("menu.isStaying()"),
                "the stay control draws from the synced flag");
        assertTrue(screen.contains("TrunkMenu.BUTTON_TOGGLE_STAY"),
                "the click submits the stay-toggle menu button");
        assertTrue(TrunkScreen.inStayButtonBox(9, 10) && !TrunkScreen.inStayButtonBox(10, 0),
                "the original's inclusive row-10 edge, verbatim");
        assertTrue(langKeyIsShipped(TrunkScreen.STAY_ON_KEY) && langKeyIsShipped(TrunkScreen.STAY_OFF_KEY),
                "the two mode texts ship in en_us.json");
    }

    // ---------------------------------------------------- harness helpers

    private static void collectDeclaredMenuTypes(final String relativePath, final String simpleCatalogName,
                                                 final Map<String, String> into) throws Exception {
        final String source = readSource(relativePath);
        final Matcher matcher = Pattern.compile(
                        "DeferredHolder<MenuType<\\?>, MenuType<([\\w]+)>>\\s+([A-Z_0-9]+)\\s*=\\s*"
                                + "MENUS\\.register\\(\\s*\"([a-z_0-9]+)\"")
                .matcher(source);
        while (matcher.find()) {
            into.put(simpleCatalogName + "." + matcher.group(2), matcher.group(3));
        }
    }

    private static boolean langKeyIsShipped(final String key) throws Exception {
        try (InputStream in = MenuTypeScreenCoverageTest.class
                .getResourceAsStream("/assets/thaumcraft/lang/en_us.json")) {
            assertNotNull(in, "en_us.json must be on the test classpath");
            final JsonObject lang = JsonParser.parseReader(
                    new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            return lang.has(key) && !lang.get(key).getAsString().isBlank();
        }
    }

    /** The repo root, off the content-mapping path the build passes to tests. */
    private static String readSource(final String relativePath) throws Exception {
        final Path csv = Path.of(System.getProperty("tc.contentMappingFile", ""));
        final Path repoRoot = csv.getParent().getParent();
        final Path source = repoRoot.resolve(relativePath);
        assertTrue(Files.isRegularFile(source), "expected " + source);
        return Files.readString(source, StandardCharsets.UTF_8);
    }
}
