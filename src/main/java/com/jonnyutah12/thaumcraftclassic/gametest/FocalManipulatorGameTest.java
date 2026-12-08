package com.jonnyutah12.thaumcraftclassic.gametest;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import com.jonnyutah12.thaumcraftclassic.aspect.Aspect;
import com.jonnyutah12.thaumcraftclassic.aspect.AspectList;
import com.jonnyutah12.thaumcraftclassic.api.foci.FocusUpgrades;
import com.jonnyutah12.thaumcraftclassic.items.foci.ItemFocus;
import com.jonnyutah12.thaumcraftclassic.menus.FocalManipulatorMenu;
import com.jonnyutah12.thaumcraftclassic.player.ModAttachments;
import com.jonnyutah12.thaumcraftclassic.player.PlayerKnowledgeData;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogDevices;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogFoci;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogFurniture;
import com.jonnyutah12.thaumcraftclassic.tiles.TileFocalManipulator;
import com.jonnyutah12.thaumcraftclassic.visnet.IVisNode;
import com.jonnyutah12.thaumcraftclassic.visnet.VisNetHandler;
import com.jonnyutah12.thaumcraftclassic.visnet.VisNodeBase;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/**
 * TC-M6-05-tile (t_0d5e85b6) acceptance: the focal manipulator's block/tile
 * binding, the 1.7.10 container contract, the craft rules and the end-to-end
 * vis-drain completion. Every expected value below is the ORIGINAL's literal
 * from {@code reference/decompiled}, cited by file:line in each message — the
 * port's constants are the mutation surface, never the expectation.
 *
 * <p>Tick driving follows the lane idiom (the BaubleGameTest pattern): the
 * probe calls {@code tile.serverTick()} directly, one call per device tick;
 * the level is not ticked mid-probe.</p>
 */
@GameTestHolder(ThaumcraftClassic.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FocalManipulatorGameTest {

    private FocalManipulatorGameTest() {
    }

    private static net.minecraft.resources.ResourceLocation id(final String path) {
        return net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(ThaumcraftClassic.MOD_ID, path);
    }

    /** A vis source with an explicit store (the VisNetHandlerTest SourceNode shape). */
    private static final class ProbeSource extends VisNodeBase {
        private final BlockPos pos;
        private final Level level;
        private final AspectList store = new AspectList();

        ProbeSource(final Level level, final BlockPos pos) {
            this.level = level;
            this.pos = pos;
        }

        ProbeSource store(final Aspect aspect, final int amount) {
            store.add(aspect, amount);
            return this;
        }

        @Override
        public BlockPos getLocation() {
            return pos;
        }

        @Override
        public net.minecraft.resources.ResourceKey<Level> getNetworkDimension() {
            return level.dimension();
        }

        @Override
        public int getRange() {
            return 16;
        }

        @Override
        public boolean isSource() {
            return true;
        }

        @Override
        public byte getAttunement() {
            return -1; // all aspects
        }

        @Override
        public boolean isRemoved() {
            return false;
        }

        @Override
        public boolean isChunkLoaded() {
            return true;
        }

        @Override
        public int consumeVis(final Aspect aspect, final int vis) {
            final int taken = Math.min(store.getAmount(aspect), vis);
            if (taken > 0) {
                store.reduce(aspect, taken);
            }
            return taken;
        }
    }

    private static TileFocalManipulator placeFocal(final GameTestHelper helper) {
        final BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, CatalogDevices.BLOCK_STONE_DEVICE.get().withVariant(13));
        final TileFocalManipulator tile = (TileFocalManipulator) helper.getBlockEntity(pos);
        helper.assertTrue(CatalogDevices.BLOCK_STONE_DEVICE.get().variant(tile.getBlockState()) == 13,
                "the pad block must carry variant 13 (the original's meta 13 = TileFocalManipulator)");
        return tile;
    }

    private static ItemStack fireFocus() {
        return new ItemStack(CatalogFoci.item("fire").get());
    }

    /** Registrations, the variant-13 binding, the window title, the research gate. */
    @GameTest(template = "empty")
    public static void focalManipulatorIsRegisteredAndBound(final GameTestHelper helper) {
        helper.assertTrue(BuiltInRegistries.MENU.containsKey(id("gui_focal_manupulator")),
                "the menu type thaumcraft:gui_focal_manupulator (gui_id 20) must be registered");
        helper.assertTrue(BuiltInRegistries.BLOCK_ENTITY_TYPE.containsKey(id("tilefocalmanipulator")),
                "the block entity thaumcraft:tilefocalmanipulator must be registered");
        helper.assertTrue(
                net.minecraft.network.chat.Component.translatable("container.thaumcraft.gui_focal_manupulator")
                        .getString().equals("Focal Manipulator"),
                "the window title key must resolve (container.thaumcraft.gui_focal_manupulator)");

        final TileFocalManipulator tile = placeFocal(helper);
        helper.assertTrue(tile.getDisplayName().getString().equals("Focal Manipulator"),
                "the tile's display name is the window title");

        final Player gatee = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.assertTrue(!TileFocalManipulator.hasResearchAccess(gatee),
                "BlockStoneDevice.java:434: FOCALMANIPULATION unknown to a fresh player -> no access");
        PlayerKnowledgeData knowledge = gatee.getData(ModAttachments.PLAYER_KNOWLEDGE);
        gatee.setData(ModAttachments.PLAYER_KNOWLEDGE, knowledge.withResearchCompleted("FOCALMANIPULATION"));
        helper.assertTrue(TileFocalManipulator.hasResearchAccess(gatee),
                "BlockStoneDevice.java:434: researching FOCALMANIPULATION opens gui 20");
        helper.succeed();
    }

    /** The 1.7.10 container contract: 37 slots, the original anchors, the slot-0 class gate. */
    @GameTest(template = "empty")
    public static void containerContractMatchesTheOriginalSlots(final GameTestHelper helper) {
        final TileFocalManipulator tile = placeFocal(helper);
        final Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        final FocalManipulatorMenu menu = new FocalManipulatorMenu(0, player.getInventory(), tile, player);

        helper.assertTrue(menu.slots.size() == 37,
                "ContainerFocalManipulator.java:15-27: 1 focus slot + 27 grid + 9 hotbar = 37, got "
                        + menu.slots.size());
        final Slot focus = menu.getSlot(0);
        helper.assertTrue(focus.x == 88 && focus.y == 60,
                "ContainerFocalManipulator.java:17: the focus slot sits at 88,60, got " + focus.x + "," + focus.y);
        helper.assertTrue(focus.mayPlace(fireFocus()),
                "SlotLimitedByClass(ItemFocusBasic) accepts foci");
        helper.assertTrue(!focus.mayPlace(new ItemStack(Items.COBBLESTONE)),
                "SlotLimitedByClass(ItemFocusBasic) rejects everything else");
        final Slot gridFirst = menu.getSlot(1);
        helper.assertTrue(gridFirst.x == 16 && gridFirst.y == 151,
                "ContainerFocalManipulator.java:21: grid slot (0,0) sits at 16,151, got "
                        + gridFirst.x + "," + gridFirst.y);
        final Slot gridLast = menu.getSlot(27);
        helper.assertTrue(gridLast.x == 160 && gridLast.y == 187,
                "ContainerFocalManipulator.java:21: grid slot (8,2) sits at 160,187, got "
                        + gridLast.x + "," + gridLast.y);
        final Slot hotbar = menu.getSlot(28);
        helper.assertTrue(hotbar.x == 16 && hotbar.y == 209,
                "ContainerFocalManipulator.java:26: hotbar slot 0 sits at 16,209, got "
                        + hotbar.x + "," + hotbar.y);

        // BD-157 channel: size, rank, upgrade, vampbat flag, then 6 primal amounts.
        helper.assertTrue(menu.focalData().getCount() == 10,
                "the data channel is 4 tile fields + 6 primal amounts, got " + menu.focalData().getCount());
        helper.assertTrue(menu.focalData().get(0) == 0 && menu.focalData().get(2) == -1,
                "a fresh tile ships size 0 and upgrade -1 (TileFocalManipulator.java:19-20)");
        helper.succeed();
    }

    /**
     * The full craft path. Expected literals:
     * TileFocalManipulator.java:150-151 xp = rank * 8 LEVELS (field_71068_ca =
     * experienceLevel, reference/mcp-mappings/fields_1.7.10_mcp_stable_11.csv);
     * :172-176 amt = 200 * 2^(rank-1); :81 cadence %5; :90 drain cap
     * min(100, amount); :151/:187-189 the level gate and the level deduction
     * (func_82242_a adjusts the same level the gate reads). Primal expansions
     * from api/aspects/Aspect.java:
     * fames = {victus, vacuos} (:59), victus = {aqua, terra} (:29),
     * vacuos = {aer, perditio} (:23) -> frugal@200 = {aqua 200, terra 200, aer 200, perditio 200} = 800;
     * telum = {instrumentum, ignis} (:57), instrumentum = {humanus, ordo} (:55),
     * humanus = {bestia, cognitio} (:52), bestia = {motus, victus} (:47),
     * cognitio = {ignis, spiritus} (:50), motus = {aer, ordo} (:26),
     * spiritus = {victus, mortuus} (:37), mortuus = {victus, perditio} (:34)
     * -> potency@400 = {aqua 1200, terra 1200, ignis 800, aer 400, ordo 800, perditio 400} = 4800
     * (12 primal leaves x 400).
     */
    @GameTest(template = "empty")
    public static void focalCraftRunsEndToEndOnTheOriginalRules(final GameTestHelper helper) {
        final TileFocalManipulator tile = placeFocal(helper);
        final Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        // The :151 gate reads the LEVEL (field_71068_ca = experienceLevel), so
        // the test funds LEVELS, not points.
        player.experienceLevel = 100;
        final ItemStack focus = fireFocus();

        // --- startCraft gates (TileFocalManipulator.java:140-203) ---
        helper.assertTrue(!tile.startCraft(FocusUpgrades.FRUGAL.id(), player),
                ":141 an empty focus slot refuses the craft");
        tile.setItem(0, focus);
        helper.assertTrue(!tile.startCraft(FocusUpgrades.ENLARGE.id(), player),
                ":167-168 enlarge (id 3) is not in the fire tree's rank-1 row");
        helper.assertTrue(tile.rank == 1,
                ":144-148 a bare focus computes rank 1, got " + tile.rank);
        final Player pauper = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.assertTrue(!tile.startCraft(FocusUpgrades.FRUGAL.id(), pauper),
                ":151-152 xp levels 0 < rank*8 = 8 refuses the craft");
        final Player creative = helper.makeMockPlayer(GameType.CREATIVE);
        helper.assertTrue(!tile.startCraft(FocusUpgrades.FRUGAL.id(), creative),
                ":151 the xp gate reads the experience LEVEL (field_71068_ca); a fresh creative player carries 0");

        helper.assertTrue(tile.startCraft(FocusUpgrades.FRUGAL.id(), player),
                ":194 a rank-1 frugal press on a 100-level player starts the craft");
        helper.assertTrue(tile.size == 800,
                "Aspect.java:59+29+23: fames@200 reduces to 4 primals x 200 = 800, got " + tile.size);
        assertAspects(helper, tile, new int[]{200, 0, 200, 200, 0, 200},
                "frugal@200 -> aqua 200, terra 200, aer 200, perditio 200");
        helper.assertTrue(tile.upgrade == 1,
                "TileFocalManipulator.java:186 upgrade = the pressed id (frugal = 1), got " + tile.upgrade);
        helper.assertTrue(player.experienceLevel == 92,
                ":150-151+187-189 rank 1 costs exactly 8 XP LEVELS (func_82242_a(-xp) on the gated field): 100 - 8 = 92, got "
                        + player.experienceLevel);

        // --- completion with vis (TileFocalManipulator.java:81-104) ---
        final BlockPos tilePos = tile.getBlockPos();
        // Sources sit 2 above: inRange uses 0.0 as its out-of-range sentinel, so a
        // co-located source is skipped (VisNetHandler.inRange).
        final ProbeSource source = new ProbeSource(helper.getLevel(), tilePos.above(2));
        for (final String primal : new String[]{"aqua", "terra", "aer", "perditio"}) {
            source.store(Aspect.getAspect(primal), 4000);
        }
        VisNetHandler.addSource(helper.getLevel().dimension(), source);
        try {
            // cap 100 (/aspect) at cadence %5: two cadences drain 4x200.
            // The probe drives the tile's serverTick() directly, one call per
            // device tick — the ArcaneFurnaceBehaviourGameTest idiom (":76: the
            // tiles through serverTick() directly; no world tick is requested");
            // the tile's `ticks` counter starts at 0, so calls 5 and 10 are the
            // first two %5 cadences.
            ticks(tile, 10);
            helper.assertTrue(tile.size == 0,
                    ":90+81 cap 100 x 4 aspects per %5 cadence drains 800 in two cadences (tick 10), got "
                            + tile.size);
            helper.assertTrue(tile.rank == -1,
                    ":133 completion resets rank to -1, got " + tile.rank);
            helper.assertTrue(ItemFocus.upgrades(focus).ranks().equals(java.util.List.of(1, -1, -1, -1, -1)),
                    ":102 completion applies frugal (id 1) at rank 1, got " + ItemFocus.upgrades(focus).ranks());
            helper.assertTrue(player.experienceLevel == 92,
                    "completion takes no further XP, got " + player.experienceLevel);
        } finally {
            VisNetHandler.removeSource(helper.getLevel().dimension(), source);
        }

        // --- rank 2: potency (id 0) costs 16 XP and 2x aspects (:150, :174-176) ---
        helper.assertTrue(tile.startCraft(FocusUpgrades.POTENCY.id(), player),
                ":154 a focus with frugal in slot 0 computes rank 2 and the tree's rank-2 row carries potency");
        helper.assertTrue(tile.rank == 2, ":144-148 rank scans to 2, got " + tile.rank);

        // Cadence model from the decompile: amt = 200 doubled once at rank 2
        // (:172-176) = 400 per direct component (:178-182 tal = {telum:400}),
        // reduceToPrimals (:184) over the decompiled graph (Aspect.java:55,47,
        // 26,29,50,37,34,52,25): telum = tool + fire; tool = humanus + ordo;
        // humanus = bestia + cognitio; bestia = motus(aer,ordo) + victus
        // (aqua,terra); cognitio = ignis + spiritus; spiritus = victus +
        // mortuus; mortuus = victus + perditio. Primal multiplicities:
        // aqua 3, terra 3, ignis 2, aer 1, ordo 2, perditio 1 (12 leaves) ->
        // x400 = aqua 1200, terra 1200, ignis 800, aer 400, ordo 800,
        // perditio 400; visSize 4800 (:185). Ticks %5 drain min(100, amount)
        // per aspect (:90, :93).
        ticks(tile, 4); // tile ticks 11-14 drain nothing (:81)
        assertAspects(helper, tile, new int[]{1200, 800, 1200, 400, 800, 400},
                ":81 no drain before tile tick 5: telum x 400 = aqua 1200, ignis 800, "
                        + "terra 1200, aer 400, ordo 800, perditio 400");
        helper.assertTrue(tile.size == 4800,
                ":185 12 primal leaves x 400 = 4800, got " + tile.size);
        helper.assertTrue(player.experienceLevel == 76,
                ":150-151 rank 2 costs 16 XP LEVELS: 92 - 16 = 76, got " + player.experienceLevel);

        final ProbeSource bigSource = new ProbeSource(helper.getLevel(), tilePos.above(2));
        for (final String primal : new String[]{"aqua", "ignis", "terra", "aer", "ordo", "perditio"}) {
            bigSource.store(Aspect.getAspect(primal), 4000);
        }
        VisNetHandler.addSource(helper.getLevel().dimension(), bigSource);
        try {
            ticks(tile, 1); // first cadence
            assertAspects(helper, tile, new int[]{1100, 700, 1100, 300, 700, 300},
                    ":90 the first cadence drains cap 100 per aspect: 4800 - 600 = 4200");

            ticks(tile, 50); // cadences 2..11: 1100 drained per aspect (capped per entry)
            helper.assertTrue(tile.aspects.visSize() == 200,
                    ":90+99 eleven cadences drain 1100/aspect: only aqua+terra keep 100 each, got visSize "
                            + tile.aspects.visSize());
            helper.assertTrue(tile.size == 4800,
                    ":99+131-134 the drain loop never touches `size` (it is the original's in-progress "
                            + "flag, set at :185 and reset only at completion); got " + tile.size);
            helper.assertTrue(ItemFocus.upgrades(focus).ranks().equals(java.util.List.of(1, -1, -1, -1, -1)),
                    ":99 an unfinished rank-2 craft must not apply potency; the frugal from the completed "
                            + "rank-1 craft remains, got " + ItemFocus.upgrades(focus).ranks());

            ticks(tile, 5); // 12th cadence empties aqua/terra
            helper.assertTrue(tile.size == 0,
                    ":99 visSize hits 0 at the 12th cadence -> completion, got " + tile.size);
            helper.assertTrue(tile.rank == -1, ":133 the completion resets rank to -1, got " + tile.rank);
            helper.assertTrue(ItemFocus.upgrades(focus).ranks().equals(java.util.List.of(1, 0, -1, -1, -1)),
                    ":102 potency (id 0) lands in rank slot 2 (rank 2), got "
                            + ItemFocus.upgrades(focus).ranks());
        } finally {
            VisNetHandler.removeSource(helper.getLevel().dimension(), bigSource);
        }
        helper.succeed();
    }

    /** The craftfail arms: no vis keeps the craft open (:82); yanking the focus closes it (:82-85, :131-134). */
    @GameTest(template = "empty")
    public static void craftFailsWithoutVisAndWhenTheFocusVanishes(final GameTestHelper helper) {
        final TileFocalManipulator tile = placeFocal(helper);
        final Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.experienceLevel = 100;
        final ItemStack focus = fireFocus();
        tile.setItem(0, focus);
        helper.assertTrue(tile.startCraft(FocusUpgrades.FRUGAL.id(), player),
                "the craft starts (no vis source is registered for this probe)");
        ticks(tile, 25);
        helper.assertTrue(tile.size == 800,
                ":89-96 with no vis source nothing drains: the ledger stays at 800, got " + tile.size);
        helper.assertTrue(ItemFocus.upgrades(focus).ranks().equals(java.util.List.of(-1, -1, -1, -1, -1)),
                ":99 an un-drained craft must not apply the upgrade, got " + ItemFocus.upgrades(focus).ranks());

        tile.setItem(0, ItemStack.EMPTY);
        ticks(tile, 10);
        helper.assertTrue(tile.size == 0,
                ":82-85 an emptied focus slot completes the craft (craftfail arm), got size " + tile.size);
        helper.assertTrue(ItemFocus.upgrades(focus).ranks().equals(java.util.List.of(-1, -1, -1, -1, -1)),
                "the craftfail completion never upgrades the focus");
        helper.succeed();
    }

    /** NBT round-trip of the tile state (original read/writeCustomNBT, TileFocalManipulator.java:32-50). */
    @GameTest(template = "empty")
    public static void focalTileStateRoundTripsThroughNbt(final GameTestHelper helper) {
        final TileFocalManipulator tile = placeFocal(helper);
        final Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.experienceLevel = 100;
        final ItemStack focus = fireFocus();
        tile.setItem(0, focus);
        helper.assertTrue(tile.startCraft(FocusUpgrades.FRUGAL.id(), player), "the craft starts");

        final HolderLookup.Provider registries = helper.getLevel().registryAccess();
        final CompoundTag tag = tile.saveCustomOnly(registries);

        final BlockPos freshPos = new BlockPos(3, 1, 1);
        final TileFocalManipulator fresh = (TileFocalManipulator)
                CatalogFurniture.TILE_FOCAL_MANIPULATOR.get().create(freshPos,
                        CatalogDevices.BLOCK_STONE_DEVICE.get().withVariant(13));
        fresh.loadCustomOnly(tag, registries);
        helper.assertTrue(fresh.size == 800 && fresh.upgrade == 1 && fresh.rank == 1,
                ":38-40 size/upgrade/rank round-trip: got " + fresh.size + "/" + fresh.upgrade + "/" + fresh.rank);
        helper.assertTrue(fresh.aspects.visSize() == 800,
                ":37 the aspect ledger round-trips through the Aspects tag, got " + fresh.aspects.visSize());
        helper.assertTrue(fresh.getItem(0).getItem() == focus.getItem(),
                "the focus in slot 0 round-trips, got " + fresh.getItem(0));
        helper.succeed();
    }

    /**
     * TC-M7-04-m3-d (t_8225c22f): the screen's confirm click rides the
     * container's button channel with the selected UPGRADE ID —
     * {@code GuiFocalManipulator.func_73864_a} sends {@code this.selected}
     * (:320) and {@code ContainerFocalManipulator.func_75140_a} (:30-38) is
     * the handler the port ships as {@code clickMenuButton}. The handler
     * always reports "nothing happened" (:37), and the screen's preview math
     * must price the pressed upgrade exactly as the tile charges it
     * ({@code focalPreviewCost} runs the same {@code 200 * 2^(rank-1)} +
     * reduceToPrimals chain as {@code startCraft}, TileFocalManipulator.java:
     * 172-188) — frugal at rank 1 previews the 800 the end-to-end probe
     * measures on the ledger.
     */
    @GameTest(template = "empty")
    public static void theConfirmButtonSeamCarriesTheUpgradeIdToStartCraft(final GameTestHelper helper) {
        final TileFocalManipulator tile = placeFocal(helper);
        final Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        tile.setItem(0, fireFocus());
        final FocalManipulatorMenu menu = new FocalManipulatorMenu(0, player.getInventory(), tile, player);

        // The unfunded press: the :151 level gate refuses, nothing starts.
        final Player pauper = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.assertTrue(!menu.clickMenuButton(pauper, FocusUpgrades.FRUGAL.id()),
                ":37 the handler reports \"nothing happened\" even on a refusal");
        helper.assertTrue(tile.size == 0, "a refused press starts no craft, size=" + tile.size);

        // The funded press: the button id reaches startCraft and the craft opens.
        player.experienceLevel = 100;
        helper.assertTrue(!menu.clickMenuButton(player, FocusUpgrades.FRUGAL.id()),
                ":37 the handler's return value is unused — it always reports false");
        helper.assertTrue(tile.size > 0 && tile.upgrade == FocusUpgrades.FRUGAL.id(),
                ":31 the pressed id (frugal = 1) reached startCraft: size=" + tile.size
                        + " upgrade=" + tile.upgrade);

        // The screen's preview prices the same upgrade exactly as the ledger charges.
        final AspectList preview = com.jonnyutah12.thaumcraftclassic.client.ContainerLayout
                .focalPreviewCost(FocusUpgrades.FRUGAL, 1);
        helper.assertTrue(preview.visSize() == 800,
                "GuiFocalManipulator.java:334-346 the rank-1 preview is fames@200 reduced to "
                        + "4 primals x 200 = 800 (the same ledger focalCraftRunsEndToEnd measures), got "
                        + preview.visSize());
        assertPreviewAspects(helper, preview, new int[]{200, 0, 200, 200, 0, 200},
                "frugal@200 -> aqua 200, terra 200, aer 200, perditio 200");
        helper.succeed();
    }

    /**
     * TC-M7-04-m3-d (t_8225c22f): the BD-157 channel's write-back half. The
     * platform wraps every index in {@code DataSlot.forContainer}, whose
     * {@code set} delegates to {@code ContainerData.set} (measured on
     * 21.1.259's {@code DataSlot$1} bytecode), and the client's
     * {@code ClientPacketListener} routes every broadcast value through it —
     * so the menu's {@code set} writes the synced value into the CLIENT tile,
     * which {@code get} reads back (DeconstructionTableMenu's pattern). The
     * previous no-op dropped every broadcast client-side, which no server-side
     * probe could see. Primal slots REPLACE, never accumulate: a draining
     * ledger re-syncs the same slot (200 -> 100 -> 0) and
     * {@code AspectList#add} would double-count; value 0 keeps a zero entry
     * exactly as the tile's own drain ({@code AspectList#reduce}) leaves one.
     */
    @GameTest(template = "empty")
    public static void theDataChannelWriteBackSeamCarriesClientSyncValues(final GameTestHelper helper) {
        final TileFocalManipulator tile = placeFocal(helper);
        final Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        final FocalManipulatorMenu menu = new FocalManipulatorMenu(0, player.getInventory(), tile, player);
        final net.minecraft.world.inventory.ContainerData data = menu.focalData();

        data.set(0, 800);
        data.set(1, 1);
        data.set(2, FocusUpgrades.FRUGAL.id());
        helper.assertTrue(data.get(0) == 800 && data.get(1) == 1 && data.get(2) == 1,
                "the synced values land where get reads them: size=" + data.get(0)
                        + " rank=" + data.get(1) + " upgrade=" + data.get(2));
        helper.assertTrue(tile.size == 800 && tile.rank == 1 && tile.upgrade == 1,
                "the write-back reaches the tile the channel reads (the client mirror's mechanism)");

        // A drain re-sync: 200 -> 100 -> 0 replaces, and 0 keeps its entry.
        final Aspect aqua = Aspect.getAspect(FocalManipulatorMenu.PRIMAL_SLOTS[0]);
        data.set(4, 200);
        data.set(4, 100);
        helper.assertTrue(data.get(4) == 100 && tile.aspects.getAmount(aqua) == 100,
                "a re-synced slot replaces (add would double-count to 300), got " + data.get(4));
        data.set(4, 0);
        helper.assertTrue(data.get(4) == 0 && tile.aspects.getAmount(aqua) == 0,
                "the drained slot reads 0, got " + data.get(4));
        helper.assertTrue(tile.aspects.size() == 1 && menu.ledger().size() == 1,
                "the zero entry survives like AspectList#reduce leaves it (the screen's 0.0 row), "
                        + "ledger size=" + menu.ledger().size());
        helper.succeed();
    }

    /** Asserts a preview ledger against the expected amounts in the fixed primal order. */
    private static void assertPreviewAspects(final GameTestHelper helper, final AspectList preview,
                                             final int[] expected, final String provenance) {
        for (int i = 0; i < FocalManipulatorMenu.PRIMAL_SLOTS.length; i++) {
            final Aspect primal = Aspect.getAspect(FocalManipulatorMenu.PRIMAL_SLOTS[i]);
            helper.assertTrue(primal != null && preview.getAmount(primal) == expected[i],
                    provenance + ": " + FocalManipulatorMenu.PRIMAL_SLOTS[i] + " expected " + expected[i]
                            + ", got " + (primal == null ? "no aspect" : preview.getAmount(primal)));
        }
    }

    // ------------------------------------------------------- TC-M7-04-m3-d FX card (t_672932c2)

    /**
     * A scripted RandomSource for the draw-order pin: queued answers, recorded
     * calls. The original hands {@code drawGenericParticles} positional
     * arguments (TileFocalManipulator.java:108-128), evaluated left to right —
     * the order IS the fidelity claim, and a seeded stream alone cannot show it.
     */
    private static final class ScriptedRandom implements net.minecraft.util.RandomSource {
        final List<String> calls = new ArrayList<>();
        private final ArrayDeque<Integer> ints = new ArrayDeque<>();
        private final ArrayDeque<Float> floats = new ArrayDeque<>();

        ScriptedRandom withInts(final int... values) {
            for (final int v : values) {
                ints.add(v);
            }
            return this;
        }

        ScriptedRandom withFloats(final float... values) {
            for (final float v : values) {
                floats.add(v);
            }
            return this;
        }

        @Override
        public net.minecraft.util.RandomSource fork() {
            throw new UnsupportedOperationException();
        }

        @Override
        public net.minecraft.world.level.levelgen.PositionalRandomFactory forkPositional() {
            throw new UnsupportedOperationException();
        }

        @Override
        public void setSeed(final long seed) {
            throw new UnsupportedOperationException();
        }

        @Override
        public int nextInt() {
            calls.add("nextInt");
            return ints.removeFirst();
        }

        @Override
        public int nextInt(final int bound) {
            calls.add("nextInt:" + bound);
            return ints.removeFirst();
        }

        @Override
        public long nextLong() {
            calls.add("nextLong");
            return 0;
        }

        @Override
        public boolean nextBoolean() {
            calls.add("nextBoolean");
            return false;
        }

        @Override
        public float nextFloat() {
            calls.add("nextFloat");
            return floats.removeFirst();
        }

        @Override
        public double nextDouble() {
            calls.add("nextDouble");
            return 0;
        }

        @Override
        public double nextGaussian() {
            calls.add("nextGaussian");
            return 0;
        }
    }

    /**
     * TC-M7-04-m3-d FX card (t_672932c2): the device stream's spawn plan is
     * the original's client tick branch (TileFocalManipulator.java:107-129) —
     * one {@code FXGeneric} sparkle while {@code size > 0}, at
     * {@code (x + 0.5, y + 1.25, z + 0.5)} jittered {@code ±0.3} per axis
     * (:111-113), motion {@code (0, 0, 0)} (:114-116), the bluish-white roll
     * {@code (0.5 + r*0.4, 1 - r*0.4, 1 - r*0.4)} (:117-119), alpha {@code 0.8}
     * (:120), the v=0.4375 row's 9-frame strip (:122-124 — the {@code sparkle}
     * family's cells 112..120), age {@code 6 + rand(5)} (:125), delay {@code 0}
     * (:126), scale {@code 0.7 + r*0.4} (:127). The draw order pinned here is
     * the original's argument-evaluation order: six jitter floats, three colour
     * floats, the age int, the scale float.
     */
    @GameTest(template = "empty")
    public static void focalDeviceStreamPlanIsTheOriginalsGenericSparkle(final GameTestHelper helper) {
        final BlockPos pos = new BlockPos(7, 40, -3);
        // Jitter pairs (x, y, z) then the colour triple then the scale float;
        // the age int sits between the colour and the scale draws.
        final ScriptedRandom rand = new ScriptedRandom()
                .withFloats(0.75F, 0.25F,   // x: (0.75 - 0.25) * 0.3 = +0.15
                        0.5F, 0.125F,        // y: 0.375 * 0.3 = +0.1125
                        0.25F, 0.75F,        // z: -0.5 * 0.3 = -0.15
                        0.25F,               // r: 0.5 + 0.25 * 0.4 = 0.6
                        0.5F,                // g: 1 - 0.5 * 0.4 = 0.8
                        0.5F,                // b: 1 - 0.5 * 0.4 = 0.8
                        0.5F)                // scale: 0.7 + 0.5 * 0.4 = 0.9
                .withInts(2);                // age: 6 + 2 = 8
        final List<com.jonnyutah12.thaumcraftclassic.client.fx.ParticleSpawn> plan =
                com.jonnyutah12.thaumcraftclassic.client.fx.TcFxPlans.focalManipulatorStream(pos, rand);

        helper.assertTrue(plan.size() == 1,
                ":107-129 the client tick emits exactly one sparkle per tick, got " + plan.size());
        final com.jonnyutah12.thaumcraftclassic.client.fx.ParticleSpawn spawn = plan.get(0);
        helper.assertTrue(spawn.type() == com.jonnyutah12.thaumcraftclassic.registration.ModParticles.SPARCLE.get(),
                ":108-109 drawGenericParticles builds an FXGeneric — the port's thaumcraft:sparkle type");
        // The spawn point: (x + 0.5 + jitter, y + 1.25 + jitter, z + 0.5 + jitter).
        helper.assertTrue(Math.abs(spawn.x() - 7.65) < 1e-5 && Math.abs(spawn.y() - 41.3625) < 1e-4
                        && Math.abs(spawn.z() + 2.65) < 1e-5,
                ":111-113 the spawn sits at (x+0.5, y+1.25, z+0.5) ± the (nextF-nextF)*0.3 jitter, got "
                        + spawn.x() + "," + spawn.y() + "," + spawn.z());
        helper.assertTrue(spawn.vx() == 0.0 && spawn.vy() == 0.0 && spawn.vz() == 0.0,
                ":114-116 the motion is (0, 0, 0) — the sparkles hang where they spawn");
        final com.jonnyutah12.thaumcraftclassic.client.fx.TcSparkleOptions options =
                (com.jonnyutah12.thaumcraftclassic.client.fx.TcSparkleOptions) spawn.options();
        helper.assertTrue(options.alpha() == 0.8F, ":120 the alpha is 0.8, got " + options.alpha());
        helper.assertTrue(options.age() == 8, ":125 the age is 6 + nextInt(5) = 8, got " + options.age());
        helper.assertTrue(options.delay() == 0, ":126 the delay is 0, got " + options.delay());
        helper.assertTrue(Math.abs(options.scale() - 0.9F) < 1e-5,
                ":127 the scale is 0.7 + rand*0.4 = 0.9, got " + options.scale());
        // The colour: the original's floats (0.6, 0.8, 0.8); the port packs
        // them truncated to 0xRRGGBB — ±1 LSB for the float boundary.
        final int color = options.color();
        helper.assertTrue(Math.abs(((color >> 16) & 0xFF) - 0.6F * 255.0F) <= 1.0
                        && Math.abs(((color >> 8) & 0xFF) - 0.8F * 255.0F) <= 1.0
                        && Math.abs((color & 0xFF) - 0.8F * 255.0F) <= 1.0,
                ":117-119 the tint is (0.5+r*0.4, 1-r*0.4, 1-r*0.4) = (0.6, 0.8, 0.8), got 0x"
                        + Integer.toHexString(color));
        // The draw order: six jitter floats (x, y, z), three colour floats,
        // the age's nextInt(5), the scale float — the original's argument order.
        final List<String> expectedCalls = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            expectedCalls.add("nextFloat");
        }
        expectedCalls.add("nextInt:5");
        expectedCalls.add("nextFloat");
        helper.assertTrue(rand.calls.equals(expectedCalls),
                "the plan draws in the original's left-to-right argument order (:111-127), got " + rand.calls);

        // Determinism: the same seed reproduces the same burst.
        final List<com.jonnyutah12.thaumcraftclassic.client.fx.ParticleSpawn> a =
                com.jonnyutah12.thaumcraftclassic.client.fx.TcFxPlans.focalManipulatorStream(
                        pos, net.minecraft.util.RandomSource.create(12345));
        final List<com.jonnyutah12.thaumcraftclassic.client.fx.ParticleSpawn> b =
                com.jonnyutah12.thaumcraftclassic.client.fx.TcFxPlans.focalManipulatorStream(
                        pos, net.minecraft.util.RandomSource.create(12345));
        helper.assertTrue(a.equals(b), "a seeded RandomSource reproduces the burst exactly");
        helper.succeed();
    }

    /**
     * TC-M7-04-m3-d FX card (t_672932c2): the client-tile sync the renderer-
     * driven stream gates on. The platform's defaults ship an EMPTY update tag
     * and a null update packet (BlockEntity.java:213-219, measured), so without
     * the tile's overrides a client-side TileFocalManipulator never learns
     * {@code size} and {@code clientTick}'s stream could never start. The
     * TileInfusionMatrix shape (TileInfusionMatrix.java:662-671): the full
     * state rides the update tag, and the client applies it through
     * {@code loadWithComponents} (the {@code onDataPacket -> handleUpdateTag}
     * route).
     */
    @GameTest(template = "empty")
    public static void theClientTileSyncCarriesTheCraftState(final GameTestHelper helper) {
        final TileFocalManipulator tile = placeFocal(helper);
        final Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.experienceLevel = 100;
        tile.setItem(0, fireFocus());
        helper.assertTrue(tile.startCraft(FocusUpgrades.FRUGAL.id(), player), "the craft starts");

        final HolderLookup.Provider registries = helper.getLevel().registryAccess();
        final CompoundTag tag = tile.getUpdateTag(registries);
        helper.assertTrue(!tag.isEmpty(),
                "the platform default ships an EMPTY update tag (BlockEntity.java:217-219) — the tile's "
                        + "override must carry the state or the client tile stays idle forever");
        helper.assertTrue(tag.getInt("size") == 800 && tag.getInt("upgrade") == 1 && tag.getInt("rank") == 1,
                "the update tag carries the craft state the stream gates on: got " + tag.getInt("size")
                        + "/" + tag.getInt("upgrade") + "/" + tag.getInt("rank"));
        helper.assertTrue(tile.getUpdatePacket() != null,
                "the block-change path (setChanged -> blockEntityChanged -> ChunkHolder's BER broadcast) "
                        + "needs a non-null update packet to reach tracking clients mid-craft");

        // The client's apply route: a fresh tile loads the tag and learns the state.
        final TileFocalManipulator fresh = (TileFocalManipulator)
                CatalogFurniture.TILE_FOCAL_MANIPULATOR.get().create(new BlockPos(3, 1, 3),
                        CatalogDevices.BLOCK_STONE_DEVICE.get().withVariant(13));
        fresh.loadWithComponents(tag, registries);
        helper.assertTrue(fresh.size == 800 && fresh.upgrade == 1 && fresh.rank == 1,
                "the client tile the renderer drives learns the craft state: got " + fresh.size
                        + "/" + fresh.upgrade + "/" + fresh.rank);
        helper.succeed();
    }

    /**
     * Drives the tile's own {@code serverTick()} directly, N calls — the
     * lane's device-tick idiom (ArcaneFurnaceBehaviourGameTest.java:76: "the
     * tiles through {@code serverTick()} directly; no world tick is
     * requested"). 1.21.1's GameTestHelper has no synchronous tick-advance
     * seam, and the tile's drain math is a pure function of its call count.
     */
    private static void ticks(final TileFocalManipulator tile, final int n) {
        for (int i = 0; i < n; i++) {
            tile.serverTick();
        }
    }

    /** Asserts the tile ledger against the expected amounts in the fixed primal order. */
    private static void assertAspects(final GameTestHelper helper, final TileFocalManipulator tile,
                                      final int[] expected, final String provenance) {
        for (int i = 0; i < FocalManipulatorMenu.PRIMAL_SLOTS.length; i++) {
            final Aspect primal = Aspect.getAspect(FocalManipulatorMenu.PRIMAL_SLOTS[i]);
            helper.assertTrue(primal != null && tile.aspects.getAmount(primal) == expected[i],
                    provenance + ": " + FocalManipulatorMenu.PRIMAL_SLOTS[i] + " expected " + expected[i]
                            + ", got " + (primal == null ? "no aspect" : tile.aspects.getAmount(primal)));
        }
    }
}