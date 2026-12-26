package com.jonnyutah12.thaumcraftclassic.gametest;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import com.jonnyutah12.thaumcraftclassic.blocks.BlockVariantNames;
import com.jonnyutah12.thaumcraftclassic.blocks.VariantBlockItem;
import com.jonnyutah12.thaumcraftclassic.blocks.VariantStateItems;
import com.jonnyutah12.thaumcraftclassic.items.ItemLootBag;
import com.jonnyutah12.thaumcraftclassic.registration.ModDataComponents;
import com.jonnyutah12.thaumcraftclassic.registration.ModRegistration;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.IntStream;

/**
 * Localization audit (TC-LOC-s / t_a2a74726): the shipped content must never
 * render as a raw translation key.
 *
 * <p>Two directions, both against the live registries of the gameTestServer
 * (the only place the real id set exists):</p>
 * <ol>
 *   <li>{@link #everyRegisteredNameHasAnEntry}: every registered block, item
 *       (including the per-meta name keys the multi-meta item classes emit
 *       from {@code getName(ItemStack)}), menu, entity type and creative tab
 *       under {@code thaumcraft} has an entry in
 *       {@code assets/thaumcraft/lang/en_us.json}.</li>
 *   <li>{@link #noDeadLangEntries}: the reverse direction — every key in the
 *       file maps to shipped content, i.e. to a live registration, to a
 *       translation key the shipped code passes to
 *       {@code Component.translatable}, or to a documented exception below.</li>
 *   <li>{@link #megaBlockVariantsCarryTheirOwnLabels} (TC-M7-01b): the
 *       multi-variant mega-block families resolve a per-variant key
 *       ({@code block.thaumcraft.<id>.<meta>}, the original's
 *       {@code tile.<id>.<meta>.name}) from the stack's {@code variant} value,
 *       so a variant never renders the family's meta-0 label.</li>
 * </ol>
 *
 * <p>Each run also writes {@code build/lang-audit.txt} (next to
 * {@code docs/content-mapping.csv}'s project root) with the required/missing/
 * dead key sets, so the gap list is inspectable without reading the failure
 * message.</p>
 */
@GameTestHolder(ThaumcraftClassic.MOD_ID)
@PrefixGameTestTemplate(false)
public final class LocalizationGameTest {

    /**
     * Registry ids that are test fixtures, not shipped content: registered
     * only when the run config sets {@code -Dthaumcraft.testprobe=true}, and
     * never in a release build, so they carry no lang entry by design.
     */
    private static final List<String> TEST_FIXTURE_ID_PREFIXES = List.of("test_probe", "test_aspect_source");

    /**
     * Lang keys the shipped code passes to {@code Component.translatable} that
     * are not derived from a registry id. Deliberate exceptions to the
     * no-dead-keys rule; the value provenance for each is in the TC-LOC-s
     * commit note (all preserve the original Thaumcraft 4.2.3.5 wording).
     */
    private static final Map<String, String> CODE_AUTHORED_KEYS = Map.ofEntries(
            // getDisplayName() of the four shipped container block entities —
            // the title the client shows for the open menu.
            Map.entry("container.thaumcraft.chesthungry", "TileChestHungry.getDisplayName"),
            Map.entry("container.thaumcraft.deconstructiontable", "TileDeconstructionTable.getDisplayName"),
            Map.entry("container.thaumcraft.magicbox", "TileMagicBox.getDisplayName"),
            Map.entry("container.thaumcraft.spa", "TileSpa.getDisplayName"),
            // BOOK-1 (t_1e6b18cc): the containerless book screen's own title —
            // ThaumonomiconScreen.TITLE_KEY. The browser has no Container
            // (GuiResearchBrowser.java:41) and no menu type, so no registry
            // derivation produces this key (BD-22).
            Map.entry("container.thaumcraft.thaumonomicon", "ThaumonomiconScreen.TITLE_KEY"),
            // t_ce3cc5ea: the hover harness window's title — the original's own
            // 1.7.10 key shape (InventoryHoverHarness.func_145825_b, lines 82-84),
            // never carried by the original's lang file; ItemHoverHarness.use
            // translates it (BD-152).
            Map.entry("container.hoverharness", "ItemHoverHarness.use window title (the original's InventoryHoverHarness title key)"),
            // stay/follow mode texts on the trunk screen's stay control
            Map.entry("container.thaumcraft.gui_trunk.stay_on", "TrunkScreen stay tooltip (TC-M7-04-m4)"),
            Map.entry("container.thaumcraft.gui_trunk.stay_off", "TrunkScreen follow tooltip (TC-M7-04-m4)"),
            // Screen readout rows (TC-M7-04-m1): the original GuiArcaneBore
            // draws hardcoded English strings (GuiArcaneBore:45-73); the port
            // localizes them, so the keys ride the code-translatable rule.
            Map.entry("gui.thaumcraft.arcane_bore.width", "ArcaneBoreScreen readout row"),
            Map.entry("gui.thaumcraft.arcane_bore.speed", "ArcaneBoreScreen readout row"),
            Map.entry("gui.thaumcraft.arcane_bore.other", "ArcaneBoreScreen readout row"),
            Map.entry("gui.thaumcraft.arcane_bore.native", "ArcaneBoreScreen readout row"),
            Map.entry("gui.thaumcraft.arcane_bore.fortune", "ArcaneBoreScreen readout row"),
            Map.entry("gui.thaumcraft.arcane_bore.silk", "ArcaneBoreScreen readout row"),
            // tooltip / action lines
            Map.entry("item.thaumcraft.itemlootbag.tooltip", "ItemLootBag.appendHoverText"),
            Map.entry("item.thaumcraft.trunkspawner.tooltip", "ItemTrunkSpawner.appendHoverText"),
            // TC-M6-08-s: the golem upgrade's own description line (original
            // item.ItemGolemUpgrade.<meta>.desc, ItemGolemUpgrade.appendHoverText)
            // and the advanced-golem tooltip label (original tc.adv).
            Map.entry("item.thaumcraft.itemgolemupgrade.0.desc", "ItemGolemUpgrade.appendHoverText"),
            Map.entry("item.thaumcraft.itemgolemupgrade.1.desc", "ItemGolemUpgrade.appendHoverText"),
            Map.entry("item.thaumcraft.itemgolemupgrade.2.desc", "ItemGolemUpgrade.appendHoverText"),
            Map.entry("item.thaumcraft.itemgolemupgrade.3.desc", "ItemGolemUpgrade.appendHoverText"),
            Map.entry("item.thaumcraft.itemgolemupgrade.4.desc", "ItemGolemUpgrade.appendHoverText"),
            Map.entry("item.thaumcraft.itemgolemupgrade.5.desc", "ItemGolemUpgrade.appendHoverText"),
            Map.entry("tc.adv", "ItemGolemPlacer tooltip (original tc.adv, advanced golems)"),
            Map.entry("item.thaumcraft.itemgolemupgrade.0", "ItemTrunkSpawner tooltip (TC-M6-06 trunk upgrades)"),
            Map.entry("item.thaumcraft.itemgolemupgrade.1", "ItemTrunkSpawner tooltip (TC-M6-06 trunk upgrades)"),
            Map.entry("item.thaumcraft.itemgolemupgrade.2", "ItemTrunkSpawner tooltip (TC-M6-06 trunk upgrades)"),
            Map.entry("item.thaumcraft.itemgolemupgrade.3", "ItemTrunkSpawner tooltip (TC-M6-06 trunk upgrades)"),
            Map.entry("item.thaumcraft.itemgolemupgrade.4", "ItemTrunkSpawner tooltip (TC-M6-06 trunk upgrades)"),
            Map.entry("item.thaumcraft.itemgolemupgrade.5", "ItemTrunkSpawner tooltip (TC-M6-06 trunk upgrades)"),
            Map.entry("item.capacity.text", "ItemAmuletVis capacity line (original key shape kept)"),
            Map.entry("item.thaumcraft.focus.cost1", "ItemFocus.appendHoverText cost line (original item.Focus.cost1), TC-M6-02"),
            Map.entry("item.thaumcraft.focus.cost2", "ItemFocus.appendHoverText cost line (original item.Focus.cost2), TC-M6-02"),
            Map.entry("item.ItemAmuletVis.text", "ItemAmuletVis helper line (original key shape kept)"),
            Map.entry("tc.discount", "ItemBaubleBlanks apprentice-ring tooltip"),
            Map.entry("tc.resonator1", "ItemResonator action bar"),
            Map.entry("tc.resonator2", "ItemResonator action bar"),
            Map.entry("tc.resonator3", "ItemResonator untyped-aspect label"),
            Map.entry("tc.handmirrorlinkedto", "ItemHandMirror link message"),
            Map.entry("tc.handmirrorlinked", "ItemHandMirror link message"),
            Map.entry("tc.handmirrorerror", "ItemHandMirror link message"),
            Map.entry("tc.researcherror", "ResearchManager knowledge-gate message"),
            // TC-M6-07-s: the robe/goggles tooltip line, the original's own key
            // (ItemRobeArmor.java:132-133, ItemGoggles.java:40-42), shipped verbatim.
            Map.entry("tc.visdiscount",
                    "ItemRobeArmor/ItemGoggles appendHoverText (the original's tc.visdiscount)"),
            // Eldritch Objects lore (ItemEldritchObject.addInformation, TC4:81-92)
            // and the lock's boss-room chat lines (TileEldritchLock:136/220/300/340).
            Map.entry("item.ItemEldritchObject.text.1", "ItemEldritchObject lore, meta 0"),
            Map.entry("item.ItemEldritchObject.text.2", "ItemEldritchObject lore, meta 1"),
            Map.entry("item.ItemEldritchObject.text.3", "ItemEldritchObject lore, meta 1 second line"),
            Map.entry("item.ItemEldritchObject.text.4", "ItemEldritchObject lore, meta 2"),
            Map.entry("item.ItemEldritchObject.text.5", "ItemEldritchObject lore, meta 3"),
            Map.entry("item.ItemEldritchObject.text.6", "ItemEldritchObject lore, meta 3 second line"),
            Map.entry("tc.boss.crimson", "EldritchBossRoomHost announce (original TileEldritchLock:300)"),
            Map.entry("tc.boss.golem", "EldritchBossRoomHost announce (original TileEldritchLock:220)"),
            Map.entry("tc.boss.taint", "EldritchBossRoomHost announce (original TileEldritchLock:340)"),
            Map.entry("tc.boss.warden", "EldritchBossRoomHost announce (original TileEldritchLock:136)"),
            // TC-M3-04-s-ii research notes (ItemResearchNotes): the discovery
            // family label (the original's item.discovery.name, metas 64+), the
            // two blank-note tooltip lines and the warp block — the last three
            // keep the original 1.7.10 key shape verbatim.
            Map.entry("item.thaumcraft.itemresearchnotes.discovery",
                    "ItemResearchNotes.getName discovery family"),
            Map.entry("item.researchnotes.unknown.1",
                    "ItemResearchNotes blank-note tooltip (original key shape kept)"),
            Map.entry("item.researchnotes.unknown.2",
                    "ItemResearchNotes blank-note tooltip (original key shape kept)"),
            Map.entry("tc.forbidden", "ItemResearchNotes warp tooltip"),
            Map.entry("tc.forbidden.level.1", "ItemResearchNotes warp tooltip level 1"),
            Map.entry("tc.forbidden.level.2", "ItemResearchNotes warp tooltip level 2"),
            Map.entry("tc.forbidden.level.3", "ItemResearchNotes warp tooltip level 3"),
            Map.entry("tc.forbidden.level.4", "ItemResearchNotes warp tooltip level 4"),
            Map.entry("tc.forbidden.level.5", "ItemResearchNotes warp tooltip level 5"),
            // TC-M3-04-s-v Thaumonomicon node interaction: the per-state hint
            // line the book draws under the hovered node, the 3 s note popup and
            // the prerequisite line. The keys are the original's verbatim
            // (GuiResearchBrowser.java:560, :614-618, :656-658, :717-726);
            // BookNoteRequest names them; the book screen (client) draws them.
            Map.entry("tc.research.getprim", "book-screen node hint (BookNoteRequest.KEY_GET_PRIM)"),
            Map.entry("tc.research.hasnote", "book-screen node hint (BookNoteRequest.KEY_HAS_NOTE)"),
            Map.entry("tc.research.shortprim", "book-screen node hint (BookNoteRequest.KEY_SHORT_PRIM)"),
            Map.entry("tc.research.purchase", "book-screen node hint (BookNoteRequest.KEY_PURCHASE)"),
            Map.entry("tc.research.short", "book-screen node hint (BookNoteRequest.KEY_SHORT)"),
            Map.entry("tc.researchmissing", "book-screen prerequisite hint (BookNoteRequest.KEY_MISSING)"),
            // t_a16c417d: the hover harness's own two lines — the outer-dimension
            // force-off chat (the original's EventHandlerEntity.java:226
            // StatCollector.translateToLocal("tc.break.fly"), en_US.lang:760) and
            // the toggle keybind name the vanilla key UI translates (the original's
            // KeyHandler.java:22 description string).
            Map.entry("tc.break.fly", "Hover outer-dimension force-off chat (original EventHandlerEntity.java:226)"),
            Map.entry("key.thaumcraft.hoverharness", "HoverKeyBindings.TOGGLE_HOVER name (vanilla key UI translates; original KeyHandler.java:22)"),
            Map.entry("tc.research.popup", "book-screen note popup (BookNoteRequest.popupMessage)"),
            // TC-M3-04-s-iii-b research-note menu: the two out-of-ink tooltip
            // lines (the original's TileResearchTable ink gate, keys verbatim
            // from en_US.lang) and the copy-cost header the RESEARCHDUPE plate
            // draws. All three are read by the note GUI, not by a registry id,
            // so they are code-authored like the container titles.
            Map.entry("tc.research.copy", "ResearchNoteMenu copy-cost header (GuiResearchTable)"),
            Map.entry("item.thaumcraft.wandcasting.iron", "ItemWandCasting.getName fragment (original item.Wand.iron.cap/.rod/.obj), TC-M6-01"),
            Map.entry("item.thaumcraft.wandcasting.gold", "ItemWandCasting.getName fragment (original item.Wand.gold.cap/.rod/.obj), TC-M6-01"),
            Map.entry("item.thaumcraft.wandcasting.copper", "ItemWandCasting.getName fragment (original item.Wand.copper.cap/.rod/.obj), TC-M6-01"),
            Map.entry("item.thaumcraft.wandcasting.silver", "ItemWandCasting.getName fragment (original item.Wand.silver.cap/.rod/.obj), TC-M6-01"),
            Map.entry("item.thaumcraft.wandcasting.thaumium", "ItemWandCasting.getName fragment (original item.Wand.thaumium.cap/.rod/.obj), TC-M6-01"),
            Map.entry("item.thaumcraft.wandcasting.void", "ItemWandCasting.getName fragment (original item.Wand.void.cap/.rod/.obj), TC-M6-01"),
            Map.entry("item.thaumcraft.wandcasting.wood", "ItemWandCasting.getName fragment (original item.Wand.wood.cap/.rod/.obj), TC-M6-01"),
            Map.entry("item.thaumcraft.wandcasting.greatwood", "ItemWandCasting.getName fragment (original item.Wand.greatwood.cap/.rod/.obj), TC-M6-01"),
            Map.entry("item.thaumcraft.wandcasting.silverwood", "ItemWandCasting.getName fragment (original item.Wand.silverwood.cap/.rod/.obj), TC-M6-01"),
            Map.entry("item.thaumcraft.wandcasting.obsidian", "ItemWandCasting.getName fragment (original item.Wand.obsidian.cap/.rod/.obj), TC-M6-01"),
            Map.entry("item.thaumcraft.wandcasting.blaze", "ItemWandCasting.getName fragment (original item.Wand.blaze.cap/.rod/.obj), TC-M6-01"),
            Map.entry("item.thaumcraft.wandcasting.ice", "ItemWandCasting.getName fragment (original item.Wand.ice.cap/.rod/.obj), TC-M6-01"),
            Map.entry("item.thaumcraft.wandcasting.bone", "ItemWandCasting.getName fragment (original item.Wand.bone.cap/.rod/.obj), TC-M6-01"),
            Map.entry("item.thaumcraft.wandcasting.reed", "ItemWandCasting.getName fragment (original item.Wand.reed.cap/.rod/.obj), TC-M6-01"),
            Map.entry("item.thaumcraft.wandcasting.quartz", "ItemWandCasting.getName fragment (original item.Wand.quartz.cap/.rod/.obj), TC-M6-01"),
            Map.entry("item.thaumcraft.wandcasting.primal", "ItemWandCasting.getName fragment (original item.Wand.primal.cap/.rod/.obj), TC-M6-01"),
            Map.entry("item.thaumcraft.wandcasting.wand", "ItemWandCasting.getName fragment (original item.Wand.wand.cap/.rod/.obj), TC-M6-01"),
            Map.entry("item.thaumcraft.wandcasting.sceptre", "ItemWandCasting.getName fragment (original item.Wand.sceptre.cap/.rod/.obj), TC-M6-01"),
            Map.entry("item.thaumcraft.wandcasting.staff", "ItemWandCasting.getName fragment (original item.Wand.staff.cap/.rod/.obj), TC-M6-01"),
            Map.entry("tc.boss.enrage", "EntityTaintacleGiant enrage announcement — the key is "
                    + "TaintacleGiantAiLogic.ENRAGE_LANG_KEY, the original's "
                    + "StatCollector.translateToLocal(\"tc.boss.enrage\") at "
                    + "EntityTaintacleGiant.java:122 (en_US.lang:761)"),
            // TC-M3-04-s-iv-b (research-page recipe body): the station label the original
            // printed centred above the ingredient grid of a crafting page, verbatim key and
            // wording (GuiResearchRecipe.java:821-823 shaped / :887-890 shapeless). Read on
            // this tree by recipes/RecipePageDisplay; the page-body draw into the unified book
            // screen is the half this landing does not ship (BD-64).
            Map.entry("recipe.type.workbench",
                    "RecipePageDisplay.station().labelKey() (original GuiResearchRecipe.java:821-823 key)"),
            Map.entry("recipe.type.crucible",
                    "ThaumonomiconScreen.renderCrucibleBody (original GuiResearchRecipe.java:969 key)"),
            Map.entry("recipe.type.arcane",
                    "ThaumonomiconScreen.renderArcaneBody (original GuiResearchRecipe.java:648 key)"),
            // BOOK-R3b (t_7f1ec44b): the infusion and infusion-enchantment page
            // bodies. The station labels and the instability family are the
            // original's keys (GuiResearchRecipe.java:1162/:1166/:1355/:1359);
            // the XP line's " levels" suffix was hardcoded in the original's
            // code (:1366), so the port keys it.
            Map.entry("recipe.type.infusion",
                    "ThaumonomiconScreen.renderInfusionBody (original GuiResearchRecipe.java:1162 key)"),
            Map.entry("recipe.type.infusionenchantment",
                    "ThaumonomiconScreen.renderInfusionEnchantmentBody (original GuiResearchRecipe.java:1355 key)"),
            Map.entry("tc.inst",
                    "ThaumonomiconScreen.renderInfusionBody/renderInfusionEnchantmentBody instability line (original GuiResearchRecipe.java:1166/:1359 key)"),
            Map.entry("tc.inst.0", "instability line level word (original GuiResearchRecipe.java:1166 key family)"),
            Map.entry("tc.inst.1", "instability line level word (original GuiResearchRecipe.java:1166 key family)"),
            Map.entry("tc.inst.2", "instability line level word (original GuiResearchRecipe.java:1166 key family)"),
            Map.entry("tc.inst.3", "instability line level word (original GuiResearchRecipe.java:1166 key family)"),
            Map.entry("tc.inst.4", "instability line level word (original GuiResearchRecipe.java:1166 key family)"),
            Map.entry("tc.inst.5", "instability line level word (original GuiResearchRecipe.java:1166 key family)"),
            Map.entry("gui.thaumcraft.infusion_enchantment.levels",
                    "ThaumonomiconScreen.renderInfusionEnchantmentBody XP line (original hardcoded ' levels' suffix, GuiResearchRecipe.java:1366)"),
            Map.entry("recipe.type.workbenchshapeless",
                    "RecipePageDisplay.station().labelKey() (original GuiResearchRecipe.java:887-890 key)"),
            // Arcane workbench GUI (TC-M7-04-m2): the vis notice the original
            // hardcoded as "Insufficient vis" (GuiArcaneWorkbench.java:105) and
            // the wand-slot hint the port added where the original drew an
            // unlabelled slot.
            Map.entry("container.thaumcraft.gui_arcane_workbench",
                    "TileArcaneWorkbench.getDisplayName — the open menu's title (TC-M7-04-m2)"),
            Map.entry("container.thaumcraft.research_table_from_table",
                    "TC-M7-04-m2b UI-only research-table line: the slot under the combine "
                            + "plate names its source (no content id)"),
            Map.entry("container.thaumcraft.insufficient_vis",
                    "GuiArcaneWorkbench insufficient-vis notice"),
            Map.entry("container.thaumcraft.wand_slot_hint",
                    "ArcaneWorkbenchScreen wand-slot tooltip"),
            // Research table GUI (TC-M7-04-m2b): the menu title key is the menu
            // type's own id, the "from the table" line marks the tile's bonus
            // pool (the original showed that state as a second, dimmer tag), and
            // the two out-of-ink lines are the original's verbatim strings at the
            // original's key shape (GuiResearchTable.java:213-228).
            Map.entry("container.thaumcraft.gui_research_table",
                    "TileResearchTable.getDisplayName — the open menu's title (TC-M7-04-m2b)"),
            Map.entry("tile.researchtable.noink.0",
                    "ResearchTableScreen out-of-ink notice (original key shape kept)"),
            Map.entry("tile.researchtable.noink.1",
                    "ResearchTableScreen out-of-ink notice (original key shape kept)"),
            // TC-M6-06-s-c3-a: the pech names itself by type (the original's
            // func_70005_c_, EntityPech.java:70-80) — the wand pech is the
            // Mage, the bow pech the Stalker. Only type 0 is the registry
            // key, so these two ride the override.
            Map.entry("entity.thaumcraft.pech.1",
                    "EntityPech.getDisplayName, type 1 (original entity.Thaumcraft.Pech.1.name, :72)"),
            Map.entry("entity.thaumcraft.pech.2",
                    "EntityPech.getDisplayName, type 2 (original entity.Thaumcraft.Pech.2.name, :74)"),
            // t_1a83f0db: the warp-event chat lines the wired arms send
            // (WarpEvents.java:241 / :321 / :175), keys and wording verbatim
            // from the original en_US.lang.
            Map.entry("warp.text.6", "WarpEvents.spawnMist chat line (WarpEvents.java:241, warp.text.6)"),
            Map.entry("warp.text.7", "WarpEvents.suddenlySpiders chat line (WarpEvents.java:321, warp.text.7)"),
            Map.entry("warp.text.14", "WarpEvents sticky-relief chat line (WarpEvents.java:175, warp.text.14)"),
            // TC-M7-04-m3-d (t_8225c22f): the focal manipulator window's own lines —
            // the three wandtable tooltips and the twenty-one upgrades' name/text card.
            // The foci card (TC-M6-03-s) deferred these keys with the GUI; no registry
            // id derives any of them.
            Map.entry("wandtable.text1", "FocalManipulatorScreen tooltip (original en_US.lang:665, GuiFocalManipulator.java:84)"),
            Map.entry("wandtable.text2", "FocalManipulatorScreen tooltip (original en_US.lang:666, GuiFocalManipulator.java:92)"),
            Map.entry("wandtable.text3", "FocalManipulatorScreen tooltip (original en_US.lang:667, GuiFocalManipulator.java:101)"),
            Map.entry("focus.upgrade.alchemistsfire.name", "FocalManipulatorScreen upgrade card name (original en_US.lang:622, FocusUpgradeType.nameKey())"),
            Map.entry("focus.upgrade.alchemistsfire.text", "FocalManipulatorScreen upgrade card text (original en_US.lang:623, FocusUpgradeType.textKey())"),
            Map.entry("focus.upgrade.alchemistsfrost.name", "FocalManipulatorScreen upgrade card name (original en_US.lang:624, FocusUpgradeType.nameKey())"),
            Map.entry("focus.upgrade.alchemistsfrost.text", "FocalManipulatorScreen upgrade card text (original en_US.lang:625, FocusUpgradeType.textKey())"),
            Map.entry("focus.upgrade.architect.name", "FocalManipulatorScreen upgrade card name (original en_US.lang:600, FocusUpgradeType.nameKey())"),
            Map.entry("focus.upgrade.architect.text", "FocalManipulatorScreen upgrade card text (original en_US.lang:601, FocusUpgradeType.textKey())"),
            Map.entry("focus.upgrade.batbombs.name", "FocalManipulatorScreen upgrade card name (original en_US.lang:612, FocusUpgradeType.nameKey())"),
            Map.entry("focus.upgrade.batbombs.text", "FocalManipulatorScreen upgrade card text (original en_US.lang:613, FocusUpgradeType.textKey())"),
            Map.entry("focus.upgrade.chainlightning.name", "FocalManipulatorScreen upgrade card name (original en_US.lang:604, FocusUpgradeType.nameKey())"),
            Map.entry("focus.upgrade.chainlightning.text", "FocalManipulatorScreen upgrade card text (original en_US.lang:605, FocusUpgradeType.textKey())"),
            Map.entry("focus.upgrade.devilbats.name", "FocalManipulatorScreen upgrade card name (original en_US.lang:614, FocusUpgradeType.nameKey())"),
            Map.entry("focus.upgrade.devilbats.text", "FocalManipulatorScreen upgrade card text (original en_US.lang:615, FocusUpgradeType.textKey())"),
            Map.entry("focus.upgrade.dowsing.name", "FocalManipulatorScreen upgrade card name (original en_US.lang:632, FocusUpgradeType.nameKey())"),
            Map.entry("focus.upgrade.dowsing.text", "FocalManipulatorScreen upgrade card text (original en_US.lang:633, FocusUpgradeType.textKey())"),
            Map.entry("focus.upgrade.earthshock.name", "FocalManipulatorScreen upgrade card name (original en_US.lang:606, FocusUpgradeType.nameKey())"),
            Map.entry("focus.upgrade.earthshock.text", "FocalManipulatorScreen upgrade card text (original en_US.lang:607, FocusUpgradeType.textKey())"),
            Map.entry("focus.upgrade.enlarge.name", "FocalManipulatorScreen upgrade card name (original en_US.lang:596, FocusUpgradeType.nameKey())"),
            Map.entry("focus.upgrade.enlarge.text", "FocalManipulatorScreen upgrade card text (original en_US.lang:597, FocusUpgradeType.textKey())"),
            Map.entry("focus.upgrade.extend.name", "FocalManipulatorScreen upgrade card name (original en_US.lang:598, FocusUpgradeType.nameKey())"),
            Map.entry("focus.upgrade.extend.text", "FocalManipulatorScreen upgrade card text (original en_US.lang:599, FocusUpgradeType.textKey())"),
            Map.entry("focus.upgrade.fireball.name", "FocalManipulatorScreen upgrade card name (original en_US.lang:608, FocusUpgradeType.nameKey())"),
            Map.entry("focus.upgrade.fireball.text", "FocalManipulatorScreen upgrade card text (original en_US.lang:609, FocusUpgradeType.textKey())"),
            Map.entry("focus.upgrade.firebeam.name", "FocalManipulatorScreen upgrade card name (original en_US.lang:610, FocusUpgradeType.nameKey())"),
            Map.entry("focus.upgrade.firebeam.text", "FocalManipulatorScreen upgrade card text (original en_US.lang:611, FocusUpgradeType.textKey())"),
            Map.entry("focus.upgrade.frugal.name", "FocalManipulatorScreen upgrade card name (original en_US.lang:592, FocusUpgradeType.nameKey())"),
            Map.entry("focus.upgrade.frugal.text", "FocalManipulatorScreen upgrade card text (original en_US.lang:593, FocusUpgradeType.textKey())"),
            Map.entry("focus.upgrade.iceboulder.name", "FocalManipulatorScreen upgrade card name (original en_US.lang:620, FocusUpgradeType.nameKey())"),
            Map.entry("focus.upgrade.iceboulder.text", "FocalManipulatorScreen upgrade card text (original en_US.lang:621, FocusUpgradeType.textKey())"),
            Map.entry("focus.upgrade.nightshade.name", "FocalManipulatorScreen upgrade card name (original en_US.lang:626, FocusUpgradeType.nameKey())"),
            Map.entry("focus.upgrade.nightshade.text", "FocalManipulatorScreen upgrade card text (original en_US.lang:627, FocusUpgradeType.textKey())"),
            Map.entry("focus.upgrade.potency.name", "FocalManipulatorScreen upgrade card name (original en_US.lang:590, FocusUpgradeType.nameKey())"),
            Map.entry("focus.upgrade.potency.text", "FocalManipulatorScreen upgrade card text (original en_US.lang:591, FocusUpgradeType.textKey())"),
            Map.entry("focus.upgrade.scattershot.name", "FocalManipulatorScreen upgrade card name (original en_US.lang:618, FocusUpgradeType.nameKey())"),
            Map.entry("focus.upgrade.scattershot.text", "FocalManipulatorScreen upgrade card text (original en_US.lang:619, FocusUpgradeType.textKey())"),
            Map.entry("focus.upgrade.seeker.name", "FocalManipulatorScreen upgrade card name (original en_US.lang:630, FocusUpgradeType.nameKey())"),
            Map.entry("focus.upgrade.seeker.text", "FocalManipulatorScreen upgrade card text (original en_US.lang:631, FocusUpgradeType.textKey())"),
            Map.entry("focus.upgrade.silktouch.name", "FocalManipulatorScreen upgrade card name (original en_US.lang:628, FocusUpgradeType.nameKey())"),
            Map.entry("focus.upgrade.silktouch.text", "FocalManipulatorScreen upgrade card text (original en_US.lang:629, FocusUpgradeType.textKey())"),
            Map.entry("focus.upgrade.treasure.name", "FocalManipulatorScreen upgrade card name (original en_US.lang:594, FocusUpgradeType.nameKey())"),
            Map.entry("focus.upgrade.treasure.text", "FocalManipulatorScreen upgrade card text (original en_US.lang:595, FocusUpgradeType.textKey())"),
            Map.entry("focus.upgrade.vampirebats.name", "FocalManipulatorScreen upgrade card name (original en_US.lang:616, FocusUpgradeType.nameKey())"),
            Map.entry("focus.upgrade.vampirebats.text", "FocalManipulatorScreen upgrade card text (original en_US.lang:617, FocusUpgradeType.textKey())"),
            // t_cf05544b (BOOK-3b scope 1): the display keys of the two stub
            // entries the original registered without strings
            // (ConfigResearch.java:212/:276). ItemResearchNotes.appendHoverText
            // translatable()s them dynamically out of the shipped graph
            // (entry.nameKey()/textKey(), :372-373), so no literal code site
            // names them; the original en_US.lang defines no string for either
            // key, so the port authors the four under D-016 — the one family in
            // this map whose values are NOT the original's wording.
            Map.entry("tc.research_name.CAP_iron",
                    "ItemResearchNotes note tooltip, CAP_iron stub entry (D-016 port-authored)"),
            Map.entry("tc.research_text.CAP_iron",
                    "ItemResearchNotes note tooltip, CAP_iron stub entry (D-016 port-authored)"),
            Map.entry("tc.research_name.ROD_wood",
                    "ItemResearchNotes note tooltip, ROD_wood stub entry (D-016 port-authored)"),
            Map.entry("tc.research_text.ROD_wood",
                    "ItemResearchNotes note tooltip, ROD_wood stub entry (D-016 port-authored)"));

    /**
     * Base name keys of the multi-meta items whose {@code getName} always
     * returns the per-meta key. They are not dead: vanilla reads
     * {@code item.<ns>.<path>} as the description id for tooltips built
     * outside {@code getName} (creative-tab tooltips, {@code /give} feedback),
     * so they stay in the file as the documented fallback.
     */
    private static final Set<String> META_DRIVEN_ITEMS = Set.of(
            "itemresource", "itemshard", "itemnugget", "itemlootbag", "itembaubleblanks",
            "itemamuletvis", "itemamuletrunic", "itemringrunic", "itemgirdlerunic",
            "itemeldritchobject",
            "itemgolemplacer", "itemgolemcore", "itemgolemupgrade", "itemgolemdecoration");

    private LocalizationGameTest() {
    }

    // ------------------------------------------------------------------ probes

    @GameTest(template = "empty")
    public static void everyRegisteredNameHasAnEntry(final GameTestHelper helper) {
        final JsonObject lang = loadLang(helper);
        final Set<String> required = requiredKeys(helper);
        final Set<String> missing = new TreeSet<>();
        for (final String key : required) {
            if (!lang.has(key)) {
                missing.add(key);
            }
        }
        writeAudit(helper, required, missing, Set.of());

        ThaumcraftClassic.LOGGER.info("[TC-LOC-s] {} registry-derived keys required, {} missing",
                required.size(), missing.size());
        helper.assertTrue(missing.isEmpty(),
                "en_us.json is missing " + missing.size() + " of " + required.size()
                        + " registry-derived keys: " + preview(missing));
        helper.succeed();
    }

    /**
     * TC-M7-01b / t_f40bbc0d: the mega-block families must name themselves per
     * variant. The original rendered {@code tile.<id>.<meta>.name} for each
     * metadata value; 1.21.1 has no per-state block display name, so
     * {@link com.jonnyutah12.thaumcraftclassic.blocks.VariantBlockItem} reads
     * the stack's {@code variant} value and resolves the per-variant key from
     * {@link BlockVariantNames}. This probe drives the real
     * {@code Item.getName(ItemStack)} path — the one tooltips, {@code /give}
     * feedback and container names go through — for every declared (block,
     * meta) pair, in both variant carriers, and proves the label is the
     * variant's own and not the family's meta-0 label.
     */
    @GameTest(template = "empty")
    public static void megaBlockVariantsCarryTheirOwnLabels(final GameTestHelper helper) {
        final JsonObject lang = loadLang(helper);
        int checked = 0;
        int distinctFromBase = 0;
        for (final String path : BlockVariantNames.paths()) {
            final ResourceLocation id = ResourceLocation.fromNamespaceAndPath(ThaumcraftClassic.MOD_ID, path);
            final Block block = BuiltInRegistries.BLOCK.get(id);
            helper.assertTrue(block != net.minecraft.world.level.block.Blocks.AIR
                            && BuiltInRegistries.BLOCK.containsKey(id),
                    "block variant family " + id + " is declared in BlockVariantNames but not registered");
            final Item item = BuiltInRegistries.ITEM.get(id);
            helper.assertTrue(item instanceof BlockItem blockItem && blockItem.getBlock() == block,
                    "the same-id item of " + id + " must be a BlockItem of that block, got "
                            + BuiltInRegistries.ITEM.getKey(item));
            helper.assertTrue(item instanceof VariantBlockItem,
                    id + " carries named variants, so its item must be a VariantBlockItem (the per-variant "
                            + "names only resolve through that class)");

            final String baseKey = block.getDescriptionId();
            final String baseLabel = labelOf(lang, baseKey, id.getPath() + " base label");
            for (final int meta : BlockVariantNames.metasOf(path)) {
                final String expected = BlockVariantNames.key(path, meta);
                helper.assertTrue(lang.has(expected) && !lang.get(expected).getAsString().isEmpty(),
                        expected + " is declared for " + BlockVariantNames.legacyKey(path, meta)
                                + " but is not shipped in en_us.json");

                // The two carriers a variant stack ships with: the vanilla
                // block_state component (pick-block, drops, recipe results,
                // /give with components) and the ported ITEM_META component.
                final ItemStack stateStack = new ItemStack(item);
                stateStack.set(net.minecraft.core.component.DataComponents.BLOCK_STATE,
                        new BlockItemStateProperties(
                                java.util.Map.of(VariantStateItems.VARIANT_PROPERTY, Integer.toString(meta))));
                final ItemStack metaStack = new ItemStack(item);
                metaStack.set(ModDataComponents.ITEM_META.get(), meta);
                for (final ItemStack stack : java.util.List.of(stateStack, metaStack)) {
                    final String key = translatableKeyOf(item.getName(stack));
                    helper.assertTrue(expected.equals(key),
                            "meta " + meta + " of " + id + " names itself \"" + key + "\"; the original ships "
                                    + BlockVariantNames.legacyKey(path, meta) + ", ported as " + expected);
                }

                final String label = lang.get(expected).getAsString();
                if (!label.equals(baseLabel)) {
                    // The observed defect: every blockStoneDevice meta read
                    // "Alchemical Furnace" (the meta-0 label), so an Arcane
                    // Bore pedestal looked like a furnace. A variant the
                    // original named differently must not resolve to the base.
                    final String plainKey = translatableKeyOf(item.getName(stateStack));
                    helper.assertTrue(!baseKey.equals(plainKey),
                            "meta " + meta + " of " + id + " is \"" + label + "\" in the original but still "
                                    + "resolves to the family's base key " + baseKey);
                    distinctFromBase++;
                }
                checked++;
            }

            // A stack that carries no variant keeps the plain block key — the
            // documented fallback vanilla uses for component-less stacks.
            helper.assertTrue(baseKey.equals(translatableKeyOf(item.getName(new ItemStack(item)))),
                    id + " must keep the plain block key for a stack with no variant component");
        }
        ThaumcraftClassic.LOGGER.info("[TC-M7-01b] {} declared mega-block variants across {} families "
                        + "resolve their own labels ({} differ from the family's base label)",
                checked, BlockVariantNames.paths().size(), distinctFromBase);
        helper.assertTrue(checked >= 100,
                "expected the declared mega-block families to be probed in full, checked " + checked);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void noDeadLangEntries(final GameTestHelper helper) {
        final JsonObject lang = loadLang(helper);
        final Set<String> required = requiredKeys(helper);
        final Set<String> dead = new TreeSet<>();
        for (final String key : lang.keySet()) {
            if (required.contains(key) || CODE_AUTHORED_KEYS.containsKey(key)) {
                continue;
            }
            final String path = key.substring(key.lastIndexOf('.') + 1);
            if (isTestFixture(path)) {
                continue;
            }
            // The base key of a multi-meta item is the documented vanilla
            // fallback (getName returns the per-meta key, which is in
            // `required`): keep the base key in the file.
            final String baseId = metaDrivenBaseId(key);
            if (key.equals("item.thaumcraft." + baseId) && META_DRIVEN_ITEMS.contains(baseId)) {
                continue;
            }
            dead.add(key);
        }
        writeAudit(helper, required, Set.of(), dead);

        helper.assertTrue(dead.isEmpty(),
                "en_us.json carries " + dead.size() + " keys that map to no shipped content "
                        + "(registration, code translatable, or documented exception): " + preview(dead));
        helper.succeed();
    }

    // ------------------------------------------------------------------ helpers

    /** Every translation key the live registries make reachable, plus the keys the code passes to translatable(). */
    private static Set<String> requiredKeys(final GameTestHelper helper) {
        final Set<String> keys = new LinkedHashSet<>();

        for (final Block block : BuiltInRegistries.BLOCK) {
            final ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
            if (eligible(id)) {
                keys.add(block.getDescriptionId());
            }
        }

        for (final Item item : BuiltInRegistries.ITEM) {
            final ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
            if (!eligible(id)) {
                continue;
            }
            if (item instanceof BlockItem blockItem) {
                // 1.21.1 shows the owning block's key for a block item; the
                // same-id block item contract makes this the shipped label.
                keys.add(blockItem.getBlock().getDescriptionId());
            }
            for (final int meta : metasOf(item)) {
                final ItemStack stack = new ItemStack(item);
                stack.set(ModDataComponents.ITEM_META.get(), meta);
                final String key = translatableKeyOf(item.getName(stack));
                if (key != null) {
                    keys.add(key);
                }
            }
        }

        for (final var menu : BuiltInRegistries.MENU) {
            final ResourceLocation id = BuiltInRegistries.MENU.getKey(menu);
            if (eligible(id)) {
                keys.add("container.thaumcraft." + id.getPath());
            }
        }

        for (final EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            final ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
            if (eligible(id)) {
                keys.add("entity.thaumcraft." + id.getPath());
            }
        }

        // TC-M5-05c-fu3 (t_9aff3edb): villager professions are built-in code
        // entries; vanilla labels them through Villager.getTypeName's
        // composition (Villager.java:758-763) — entity.minecraft.villager
        // [.<ns>].<path> — so the audit walks the family through the same
        // composition the game itself uses (CatalogVillagerProfessions
        // .displayNameKey), not a hand-copied key shape.
        for (final net.minecraft.world.entity.npc.VillagerProfession profession
                : BuiltInRegistries.VILLAGER_PROFESSION) {
            final ResourceLocation id = BuiltInRegistries.VILLAGER_PROFESSION.getKey(profession);
            if (eligible(id)) {
                keys.add(com.jonnyutah12.thaumcraftclassic.registration.catalog
                        .CatalogVillagerProfessions.displayNameKey(id));
            }
        }

        for (final CreativeModeTab tab : BuiltInRegistries.CREATIVE_MODE_TAB) {
            final ResourceLocation id = BuiltInRegistries.CREATIVE_MODE_TAB.getKey(tab);
            if (eligible(id)) {
                keys.add("itemGroup.thaumcraft." + id.getPath());
            }
        }

        // 1.21.1 enchantments are datapack entries, so their live set only
        // exists on this server: each one is labelled by enchantment.<ns>.<path>
        // (the payload's `description` translate key), read from the level's
        // dynamic registry provider — the same accessor
        // RegistrationGameTest.DATAPACK_KINDS resolves kind=enchantment rows.
        final Registry<Enchantment> enchantments =
                helper.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT);
        for (final ResourceLocation id : enchantments.keySet()) {
            if (eligible(id)) {
                keys.add("enchantment." + id.getNamespace() + "." + id.getPath());
            }
        }

        keys.addAll(CODE_AUTHORED_KEYS.keySet());

        // TC-M6-04f-s: the fluid types (NeoForge's static registry) label
        // themselves through FluidType.Properties.descriptionId, and the
        // damage types (datapack registry) label their death message as
        // death.attack.<message_id> — both families are shipped content,
        // so the audit walks them like the vanilla static registries above.
        for (final net.neoforged.neoforge.fluids.FluidType fluidType
                : net.neoforged.neoforge.registries.NeoForgeRegistries.FLUID_TYPES) {
            final ResourceLocation id = net.neoforged.neoforge.registries.NeoForgeRegistries.FLUID_TYPES.getKey(fluidType);
            if (eligible(id)) {
                keys.add(fluidType.getDescriptionId());
            }
        }
        final net.minecraft.core.Registry<net.minecraft.world.damagesource.DamageType> damageTypes =
                helper.getLevel().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE);
        for (final ResourceLocation id : damageTypes.keySet()) {
            if (eligible(id)) {
                final String msgId = damageTypes.get(id).msgId();
                // DeathMessageTypes appends ".player" when the attacking
                // entity is a player and ".item" when a cause item is
                // present, so all three key shapes are reachable for every
                // shipped type (the originals ship taint[.player],
                // dissolve[.player] and swarm[.item] strings).
                keys.add("death.attack." + msgId);
                keys.add("death.attack." + msgId + ".player");
                keys.add("death.attack." + msgId + ".item");
            }
        }

        // TC-M6-04f-m: the biomes (datapack registry) label themselves
        // through vanilla's "biome.<namespace>.<path>" key — the Eldritch
        // biome is shipped content (the original's biome.Eldritch display
        // name), so the audit walks the family like the ones above.
        final net.minecraft.core.Registry<net.minecraft.world.level.biome.Biome> biomes =
                helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        for (final ResourceLocation id : biomes.keySet()) {
            if (eligible(id)) {
                keys.add("biome." + id.getNamespace() + "." + id.getPath());
            }
        }
        return keys;
    }

    /**
     * The original-metadata domain of a shipped item: the class's own
     * {@code META_COUNT} (contiguous metas) or {@code VALID_METAS} (sparse
     * damage values), walking up the class hierarchy the way the item classes
     * declare them. {@link ItemLootBag} keeps its rarity metas on the shared
     * ITEM_META component with no bound constant, so it is named explicitly.
     */
    private static int[] metasOf(final Item item) {
        if (item instanceof BlockItem blockItem) {
            // A multi-variant block item names every state its block can be
            // in (TC-M7-01b): the original-metadata domain is the block's own
            // `variant` property range, not a class constant.
            final net.minecraft.world.level.block.state.properties.Property<?> variant =
                    blockItem.getBlock().getStateDefinition()
                            .getProperty(VariantStateItems.VARIANT_PROPERTY);
            if (variant instanceof IntegerProperty range) {
                return range.getPossibleValues().stream().mapToInt(Integer::intValue).sorted().toArray();
            }
        }
        for (Class<?> c = item.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            final Integer count = staticInt(c, "META_COUNT");
            if (count != null) {
                return IntStream.range(0, count).toArray();
            }
            final Set<?> valid = staticSet(c, "VALID_METAS");
            if (valid != null) {
                return valid.stream().mapToInt(v -> (Integer) v).toArray();
            }
        }
        if (item instanceof ItemLootBag) {
            return new int[] {0, 1, 2};
        }
        return new int[] {0};
    }

    private static Integer staticInt(final Class<?> type, final String name) {
        try {
            final Field field = type.getDeclaredField(name);
            return java.lang.reflect.Modifier.isStatic(field.getModifiers()) ? field.getInt(null) : null;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    private static Set<?> staticSet(final Class<?> type, final String name) {
        try {
            final Field field = type.getDeclaredField(name);
            return java.lang.reflect.Modifier.isStatic(field.getModifiers())
                    && field.get(null) instanceof Set<?> set ? set : null;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    /** The shipped string of a key, with the audit failing loudly when it is absent. */
    private static String labelOf(final JsonObject lang, final String key, final String what) {
        final var entry = lang.get(key);
        if (entry == null || !entry.isJsonPrimitive() || entry.getAsString().isEmpty()) {
            throw new AssertionError(what + " has no en_us.json entry: " + key);
        }
        return entry.getAsString();
    }

    /** The key of a pure translatable component, or null when the name is not a lang key. */
    private static String translatableKeyOf(final Component component) {
        return component.getContents() instanceof TranslatableContents contents ? contents.getKey() : null;
    }

    /** {@code item.thaumcraft.itemresource.5} -> {@code itemresource}. */
    private static String metaDrivenBaseId(final String key) {
        final String[] parts = key.split("\\.");
        return parts.length >= 3 ? parts[2] : key;
    }

    private static boolean eligible(final ResourceLocation id) {
        return ThaumcraftClassic.MOD_ID.equals(id.getNamespace()) && !isTestFixture(id.getPath());
    }

    private static boolean isTestFixture(final String path) {
        return TEST_FIXTURE_ID_PREFIXES.stream().anyMatch(path::startsWith);
    }

    private static String preview(final Set<String> keys) {
        final List<String> list = new ArrayList<>(keys);
        final int shown = Math.min(list.size(), 40);
        return list.subList(0, shown) + (list.size() > shown ? " …(+" + (list.size() - shown) + " more)" : "");
    }

    /** The lang file as shipped in the mod's own resources. */
    private static JsonObject loadLang(final GameTestHelper helper) {
        String text = null;
        try (InputStream in = LocalizationGameTest.class.getResourceAsStream("/assets/"
                + ThaumcraftClassic.MOD_ID + "/lang/en_us.json")) {
            if (in != null) {
                text = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        if (text == null) {
            final String csv = System.getProperty("tc.contentMappingFile", "");
            helper.assertTrue(!csv.isEmpty(), "tc.contentMappingFile must be set by the gameTestServer run config");
            final Path file = Path.of(csv).toAbsolutePath().getParent().getParent()
                    .resolve("src/main/resources/assets/" + ThaumcraftClassic.MOD_ID + "/lang/en_us.json");
            helper.assertTrue(Files.isRegularFile(file), "en_us.json not found on the classpath or at " + file);
            try {
                text = Files.readString(file);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
        final var parsed = JsonParser.parseString(text);
        helper.assertTrue(parsed.isJsonObject(), "en_us.json must be a JSON object");
        return parsed.getAsJsonObject();
    }

    /** Diagnostic artifact: build/lang-audit.txt with the full key sets. */
    private static void writeAudit(final GameTestHelper helper, final Set<String> required,
                                   final Set<String> missing, final Set<String> dead) {
        final String csv = System.getProperty("tc.contentMappingFile", "");
        if (csv.isEmpty()) {
            return;
        }
        final Path audit = Path.of(csv).toAbsolutePath().getParent().getParent().resolve("build/lang-audit.txt");
        try {
            Files.createDirectories(audit.getParent());
            final StringBuilder sb = new StringBuilder();
            sb.append("# TC-LOC-s lang audit (generated by LocalizationGameTest; not a build input)\n");
            sb.append("# required=").append(required.size())
                    .append(" missing=").append(missing.size())
                    .append(" dead=").append(dead.size())
                    .append(" probeEnabled=").append(Boolean.getBoolean(ModRegistration.TEST_PROBE_PROPERTY))
                    .append('\n');
            sb.append("\n[required]\n");
            required.forEach(k -> sb.append(k).append('\n'));
            sb.append("\n[missing]\n");
            missing.forEach(k -> sb.append(k).append('\n'));
            sb.append("\n[dead]\n");
            dead.forEach(k -> sb.append(k).append('\n'));
            Files.writeString(audit, sb.toString());
        } catch (IOException e) {
            ThaumcraftClassic.LOGGER.warn("[TC-LOC-s] could not write the lang audit file", e);
        }
    }

}
