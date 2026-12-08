package com.jonnyutah12.thaumcraftclassic.tiles;

import com.jonnyutah12.thaumcraftclassic.aspect.Aspect;
import com.jonnyutah12.thaumcraftclassic.aspect.AspectCombinations;
import com.jonnyutah12.thaumcraftclassic.aspect.AspectList;
import com.jonnyutah12.thaumcraftclassic.api.foci.FocusUpgradeType;
import com.jonnyutah12.thaumcraftclassic.api.foci.FocusUpgrades;
import com.jonnyutah12.thaumcraftclassic.visnet.VisNetHandler;
import com.jonnyutah12.thaumcraftclassic.blocks.BlockDeviceBase;
import com.jonnyutah12.thaumcraftclassic.client.fx.TcEffects;
import com.jonnyutah12.thaumcraftclassic.client.fx.TcFxPlans;
import com.jonnyutah12.thaumcraftclassic.foci.FocusUpgradeList;
import com.jonnyutah12.thaumcraftclassic.items.foci.ItemFocus;
import com.jonnyutah12.thaumcraftclassic.menus.FocalManipulatorMenu;
import com.jonnyutah12.thaumcraftclassic.player.ModAttachments;
import com.jonnyutah12.thaumcraftclassic.player.PlayerKnowledgeData;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogFurniture;
import com.jonnyutah12.thaumcraftclassic.research.ResearchManager;
import com.jonnyutah12.thaumcraftclassic.sound.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

import javax.annotation.Nullable;

/**
 * Focal manipulator (content-mapping.csv {@code thaumcraft:tilefocalmanipulator},
 * hosted on blockstonedevice variant 13; the GUI window gui_id 20 is
 * {@code thaumcraft:gui_focal_manupulator}).
 *
 * <p>Original: {@code thaumcraft.common.tiles.TileFocalManipulator}
 * (reference/decompiled/thaumcraft/thaumcraft/common/tiles/TileFocalManipulator.java).
 * One focus slot; a button press starts a 200-vis-per-rank-doubling upgrade
 * craft ({@code VIS_MULT} 200 at rank 1, doubled per extra rank,
 * TileFocalManipulator.java:172-176), paid in {@code 8 * rank} XP LEVELS
 * ({@code XP_MULT}, :150-151 — the gate reads {@code field_71068_ca}, which
 * reference/mcp-mappings/fields_1.7.10_mcp_stable_11.csv names
 * {@code experienceLevel}, "The current experience level the player is on")
 * and in the upgrade's aspect cost reduced to primals (:178-185). Every 5th
 * tick the tile drains up to 100 vis per aspect from the vis network
 * (:81-96); when the ledger hits zero the focus receives the upgrade
 * (:99-104).</p>
 *
 * <p>Deviations: BD-156 (the client {@code reset} flag / GUI-refresh path is
 * not ported — the 1.21.1 screen reads the menu's data slots instead) and
 * BD-157 (state reaches the 1.21.1 screen over a {@code ContainerData}
 * channel; the original screen read the tile fields directly). The original's
 * per-render particle stream (client branch, :107-129) and
 * {@code getRenderBoundingBox} (:52-57) landed with the TC-M7 FX card
 * (t_672932c2): {@link #clientTick()} carries the stream behind
 * {@link #STREAM_INTERVAL_MS}, {@link #focalRenderBoundingBox} carries the
 * box, and the device's {@code BlockEntityRenderer} drives both — BD-159
 * records the seam translation (1.21.1's client has no block-entity ticker,
 * and the culling seam moved onto the renderer).</p>
 */
public class TileFocalManipulator extends BlockEntity
        implements WorldlyContainer, BlockDeviceBase.TickingDeviceTile, MenuProvider,
        BlockDeviceBase.DeviceUseTile {

    /** Original {@code XP_MULT} (TileFocalManipulator.java:24). */
    public static final int XP_MULT = 8;
    /** Original {@code VIS_MULT} (TileFocalManipulator.java:25). */
    public static final int VIS_MULT = 200;
    /**
     * The device stream's cadence gate: the original's client branch fires
     * once per client tick (TileFocalManipulator.java:107 — {@code updateEntity}
     * runs at 20 ticks/second), and 1.21.1's client has no block-entity ticker
     * to reproduce it on (measured: ClientLevel carries no ticker path;
     * BlockDeviceBase's ticker is server-only), so
     * {@code FocalManipulatorBlockEntityRenderer} drives {@link #clientTick()}
     * per frame and this wall-clock gate restores the original's 20-per-second
     * rate. BD-159 records the translation.
     */
    public static final int STREAM_INTERVAL_MS = 50;

    // Original fields (TileFocalManipulator.java:18-22); the client-only
    // `reset` flag is not ported (BD-156).
    public AspectList aspects = new AspectList();
    public int size = 0;
    public int upgrade = -1;
    public int rank = -1;
    int ticks = 0;

    /**
     * The client-side stream gate's last emission (milliseconds, wall clock —
     * the same clock the original's GUI sparkle streams ran on,
     * GuiFocalManipulator.java:123). Transient client state: never persisted,
     * the original's client tile carried none because its tick WAS the cadence.
     */
    private long lastStreamMs = 0;

    private final ItemStack[] itemStacks = new ItemStack[1];

    public TileFocalManipulator(final BlockPos pos, final BlockState state) {
        super(CatalogFurniture.TILE_FOCAL_MANIPULATOR.get(), pos, state);
        this.itemStacks[0] = ItemStack.EMPTY;
    }

    /**
     * Original server tick branch ({@code func_145845_h},
     * TileFocalManipulator.java:73-137): every 5th tick drain the ledger from
     * the vis network, complete (with the {@code craftfail} sound) when the
     * focus vanished, apply the upgrade (with the {@code wand} sound) when the
     * ledger empties with a focus in place.
     */
    @Override
    public void serverTick() {
        boolean complete = false;
        if (this.rank < 0) {
            this.rank = 0;
        }
        this.ticks++;
        if (this.ticks % 5 == 0) {
            if (this.size > 0 && (this.aspects.visSize() <= 0 || this.getItem(0).isEmpty())) {
                complete = true;
                this.level.playSound(null, this.worldPosition.getX(), this.worldPosition.getY(),
                        this.worldPosition.getZ(), ModSounds.CRAFTFAIL.get(), SoundSource.BLOCKS, 0.33F, 1.0F);
            }
            if (this.size > 0) {
                for (final Aspect aspect : this.aspects.getAspectsSortedAmount()) {
                    final int drain = VisNetHandler.drainVis(this.level.dimension(), this.worldPosition, aspect,
                            Math.min(100, this.aspects.getAmount(aspect)));
                    if (drain > 0) {
                        this.aspects.reduce(aspect, drain);
                        setChanged();
                    }
                }
                if (this.aspects.visSize() <= 0 && !this.getItem(0).isEmpty()) {
                    complete = true;
                    final ItemFocus focus = (ItemFocus) this.getItem(0).getItem();
                    focus.applyUpgrade(this.getItem(0), FocusUpgrades.byId(this.upgrade), this.rank);
                    this.level.playSound(null, this.worldPosition.getX(), this.worldPosition.getY(),
                            this.worldPosition.getZ(), ModSounds.WAND.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
                }
            }
        }
        if (complete) {
            this.size = 0;
            this.rank = -1;
            this.aspects = new AspectList();
            setChanged();
        }
    }

    /**
     * The original's client tick branch (TileFocalManipulator.java:107-129):
     * while a craft is in flight ({@code size > 0}) the client streams one
     * generic sparkle over the device per tick. 1.21.1's client has no
     * block-entity ticker (measured — BD-159), so the device's
     * {@code FocalManipulatorBlockEntityRenderer} drives this method per frame
     * and the {@link #STREAM_INTERVAL_MS} gate restores the original's
     * 20-per-second cadence. The spawn geometry is {@link TcFxPlans}'s pure
     * plan (seeded-testable); the client tile only learns {@code size} over
     * the {@link #getUpdateTag}/{@link #getUpdatePacket} sync below — the
     * platform's default empty update tag left every client tile permanently
     * idle (measured: BlockEntity.java:213-219).
     */
    public void clientTick() {
        if (this.level == null || this.size <= 0) {
            return;
        }
        final long now = System.currentTimeMillis();
        if (now - this.lastStreamMs >= STREAM_INTERVAL_MS) {
            this.lastStreamMs = now;
            TcEffects.spawn(this.level,
                    TcFxPlans.focalManipulatorStream(this.worldPosition, this.level.random));
        }
    }

    /**
     * The original's {@code getRenderBoundingBox} (TileFocalManipulator.java:52-57,
     * {@code @SideOnly(Side.CLIENT)}): the culling box stretched one block up
     * and down — {@code (x, y - 1, z)} to {@code (x + 1, y + 1, z + 1)}.
     * 1.21.1 moved the seam onto the renderer
     * ({@code IBlockEntityRendererExtension#getRenderBoundingBox}, consumed by
     * the BER frustum test at ClientHooks.java:949), so the box computation
     * lives here as a pure static and {@code FocalManipulatorBlockEntityRenderer}
     * delegates to it; the union of the block below and the block itself is
     * {@code AABB.encapsulatingFullBlocks(pos.below(), pos)} — the same
     * two-block form vanilla's BannerRenderer uses (BannerRenderer.java:152-156).
     */
    public static AABB focalRenderBoundingBox(final BlockPos pos) {
        return AABB.encapsulatingFullBlocks(pos.below(), pos);
    }

    /**
     * Original {@code startCraft} (TileFocalManipulator.java:140-203): the rank
     * is one past the last filled upgrade slot; the price is {@code rank * 8}
     * XP LEVELS (:150-151, the gate reads {@code field_71068_ca} =
     * {@code experienceLevel} per reference/mcp-mappings/
     * fields_1.7.10_mcp_stable_11.csv) and {@code 200 * 2^(rank-1)} of each of
     * the upgrade's cost aspects (:172-182), reduced to primals (:184).
     */
    public boolean startCraft(final int id, final Player p) {
        final ItemStack focusStack = this.getItem(0);
        if (this.size <= 0 && !focusStack.isEmpty() && focusStack.getItem() instanceof ItemFocus focus) {
            final FocusUpgradeList s = ItemFocus.upgrades(focusStack);
            this.rank = 1;
            while (this.rank <= 5 && s.ranks().get(this.rank - 1) != -1) {
                this.rank++;
            }
            final int xp = this.rank * XP_MULT;
            // Original :151 `if (p.field_71068_ca < xp)` — field_71068_ca is
            // experienceLevel (reference/mcp-mappings/fields_1.7.10_mcp_stable_11.csv),
            // so the gate reads the LEVEL, not the cumulative points.
            if (p.experienceLevel < xp) {
                return false;
            }
            final FocusUpgradeType[] ut = focus.getPossibleUpgradesByRank(focusStack, this.rank);
            if (ut == null) {
                return false;
            }
            boolean b = false;
            for (final FocusUpgradeType type : ut) {
                if (type.id() == id) {
                    b = true;
                    break;
                }
            }
            if (!b) {
                return false;
            }
            // Original: `id <= types.length - 1 && types[id] != null`
            // (TileFocalManipulator.java:169-170) — byId returns null for ids
            // the shipped table does not carry.
            final FocusUpgradeType type = FocusUpgrades.byId(id);
            final PlayerKnowledgeData knowledge = p.getData(ModAttachments.PLAYER_KNOWLEDGE);
            final boolean researchComplete = knowledge != null
                    && ResearchManager.isResearchComplete(knowledge, FocusUpgrades.VAMPIREBATS_RESEARCH);
            if (type != null && focus.canApplyUpgrade(focusStack, type, this.rank, researchComplete)) {
                int amt = VIS_MULT;
                for (int ax = 1; ax < this.rank; ax++) {
                    amt *= 2;
                }
                final AspectList tal = new AspectList();
                for (final Aspect as : type.cost().getAspects()) {
                    tal.add(as, amt);
                }
                this.aspects = AspectCombinations.reduceToPrimals(tal);
                this.size = this.aspects.visSize();
                this.upgrade = id;
                // Original :187-189 `if (!p.field_71075_bZ.field_75098_d) {
                // p.func_82242_a(-xp); }` — field_71075_bZ = capabilities and
                // field_75098_d = isCreativeMode (reference/mcp-mappings/
                // fields_1.7.10_mcp_stable_11.csv), and func_82242_a adjusts the
                // SAME level the :151 gate reads (the decompile's own consistency:
                // TileInfusionMatrix.java:426-427 pairs `field_71068_ca > 0` with
                // `func_82242_a(-1)`, which the port's TileInfusionMatrix maps to
                // `experienceLevel--`). 1.21.1's level-adjust seam is
                // Player#giveExperienceLevels (mcsources net/minecraft/world/
                // entity/player/Player.java:1763).
                if (!p.isCreative()) {
                    p.giveExperienceLevels(-xp);
                }
                setChanged();
                this.level.playSound(null, this.worldPosition.getX(), this.worldPosition.getY(),
                        this.worldPosition.getZ(), ModSounds.CRAFTSTART.get(), SoundSource.BLOCKS, 0.25F, 1.0F);
                return true;
            }
            return false;
        }
        return false;
    }

    /**
     * Original use gate (BlockStoneDevice.java:432-441, meta 13): empty-hand
     * use without sneaking opens gui 20 when FOCALMANIPULATION is researched,
     * and chats the red {@code tc.researchmissing} line otherwise.
     */
    @Override
    public InteractionResult useWithoutItem(final net.minecraft.server.level.ServerLevel level,
                                            final BlockPos pos, final ServerPlayer player) {
        if (player.isShiftKeyDown()) {
            // Original BlockStoneDevice.java:433 gates the gui-20 branch on
            // `!player.func_70093_af()` (isSneaking) and falls through to
            // BlockContainer.onBlockActivated — a no-op for an empty hand. The
            // port's BlockDeviceBase.useWithoutItem falls through to the tile's
            // MenuProvider for a NON-consuming DeviceUseTile result, so the
            // sneak arm consumes: the original's observable "no GUI while
            // sneaking" survives, and an empty hand sees no action either way.
            return InteractionResult.CONSUME;
        }
        if (hasResearchAccess(player)) {
            player.openMenu(this, pos);
            return InteractionResult.CONSUME;
        }
        player.displayClientMessage(
                Component.translatable("tc.researchmissing").withStyle(ChatFormatting.RED), false);
        return InteractionResult.CONSUME;
    }

    /** The original's {@code isResearchComplete(player, "FOCALMANIPULATION")} test. */
    public static boolean hasResearchAccess(final Player player) {
        final PlayerKnowledgeData knowledge = player.getData(ModAttachments.PLAYER_KNOWLEDGE);
        return knowledge != null
                && ResearchManager.isResearchComplete(knowledge, "FOCALMANIPULATION");
    }

    // --- WorldlyContainer (original ISidedInventory on TileThaumcraftInventory) ---

    @Override
    public int getContainerSize() {
        return 1;
    }

    @Override
    public ItemStack getItem(final int slot) {
        final ItemStack stack = this.itemStacks[0];
        return slot == 0 && stack != null ? stack : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItem(final int slot, final int count) {
        if (slot != 0 || this.itemStacks[0].isEmpty()) {
            return ItemStack.EMPTY;
        }
        final ItemStack current = this.itemStacks[0];
        final ItemStack removed = current.copy();
        if (current.getCount() <= count) {
            this.itemStacks[0] = ItemStack.EMPTY;
        } else {
            current.setCount(current.getCount() - count);
            removed.setCount(count);
        }
        setChanged();
        return removed;
    }

    @Override
    public ItemStack removeItemNoUpdate(final int slot) {
        if (slot == 0 && !this.itemStacks[0].isEmpty()) {
            final ItemStack removed = this.itemStacks[0];
            this.itemStacks[0] = ItemStack.EMPTY;
            setChanged();
            return removed;
        }
        return ItemStack.EMPTY;
    }

    @Override
    public boolean isEmpty() {
        return this.itemStacks[0].isEmpty();
    }

    @Override
    public void clearContent() {
        this.itemStacks[0] = ItemStack.EMPTY;
        setChanged();
    }

    /**
     * Original {@code func_75145_c}/{@code func_70299_a}
     * (TileFocalManipulator.java:63-71): replacing the focus's slot contents
     * clears the aspect ledger (the server branch; the client branch set the
     * GUI's reset flag, not ported — BD-156).
     */
    @Override
    public void setItem(final int slot, final ItemStack stack) {
        if (slot == 0) {
            this.itemStacks[0] = stack == null ? ItemStack.EMPTY : stack;
            this.aspects = new AspectList();
            setChanged();
        }
    }

    /** Original {@code isItemValidForSlot} (TileFocalManipulator.java:205-208). */
    @Override
    public boolean canPlaceItem(final int slot, final ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof ItemFocus;
    }

    @Override
    public int[] getSlotsForFace(final Direction side) {
        // TileThaumcraftInventory exposes its synced slot {0} from every side.
        return new int[]{0};
    }

    @Override
    public boolean canPlaceItemThroughFace(final int slot, final ItemStack stack, @Nullable final Direction side) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(final int slot, final ItemStack stack, final Direction side) {
        return true;
    }

    // --- MenuProvider ---

    @Override
    public Component getDisplayName() {
        // TileThaumcraftInventory.getInventoryName (:65): "container.thaumcraft"
        // + the per-device suffix the port ships as the full key (BD-157).
        return Component.translatable("container.thaumcraft.gui_focal_manupulator");
    }

    @Override
    public AbstractContainerMenu createMenu(final int id, final Inventory inventory, final Player player) {
        return new FocalManipulatorMenu(id, inventory, this, player);
    }

    public boolean stillValid(final Player player) {
        return this.level.getBlockEntity(this.worldPosition) == this
                && player.distanceToSqr(this.worldPosition.getCenter()) <= 64.0;
    }

    // --- NBT (original read/writeCustomNBT, TileFocalManipulator.java:32-50
    // + the TileThaumcraftInventory item pass, TileThaumcraftInventory.java:87-117) ---

    @Override
    protected void saveAdditional(final CompoundTag tag, final HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        // Original TileFocalManipulator.writeCustomNBT (:44-50): the aspect
        // ledger (AspectList.writeToNBT writes the "Aspects" list of
        // {key, amount} entries, AspectList.java:216-228) + size/upgrade/rank.
        this.aspects.writeToNBT(tag, AspectList.NBT_TAG);
        tag.putInt("size", this.size);
        tag.putInt("upgrade", this.upgrade);
        tag.putInt("rank", this.rank);
        // Original TileThaumcraftInventory.writeCustomNBT
        // (TileThaumcraftInventory.java:103-117): SYNCED slots persist under
        // "ItemsSynced" with the entry carrying the "Slot" byte and the item's
        // own fields written FLAT into the same compound (func_77955_b);
        // TileFocalManipulator's syncedSlots = {0} (TileFocalManipulator.java:29),
        // so the focus rides this key. (The non-synced "Items" pass at
        // :139-158 carries nothing for this tile: slot 0 is synced.) The item
        // payload's own key names are the platform's (1.21.1's id/count/
        // components vs 1.7.10's id/Count/Damage/tag); the container structure
        // — list key, Slot byte, flat entry — is the original's.
        final ListTag items = new ListTag();
        for (int i = 0; i < this.itemStacks.length; i++) {
            if (this.itemStacks[i] != null && !this.itemStacks[i].isEmpty()) {
                final CompoundTag entry = new CompoundTag();
                entry.putByte("Slot", (byte) i);
                // The original's `itemStacks[i].func_77955_b(nbttagcompound1)`
                // (TileThaumcraftInventory.java:109-110) writes the item's own
                // fields into the SAME compound beside "Slot". 1.21.1's
                // single-arg ItemStack#save (mcsources
                // net/minecraft/world/item/ItemStack.java:419) returns the
                // encoded compound and CompoundTag#merge (:544) lays it flat
                // beside "Slot". The four-arg save(registries, outputTag) seam
                // is NOT the equivalent: NeoForge's wrapEncodingExceptions
                // (neoforge-21.1.259-sources, net/neoforged/neoforge/common/
                // util/DataComponentUtil.java:22-29) uses the passed tag for
                // error logging only and returns a fresh tag — measured on a
                // game leg: that form left the entry without "id" and the
                // round-trip probe dropped the focus.
                final Tag saved = this.itemStacks[i].save(registries);
                if (saved instanceof final CompoundTag savedTag) {
                    entry.merge(savedTag);
                }
                items.add(entry);
            }
        }
        tag.put("ItemsSynced", items);
    }

    @Override
    public void loadAdditional(final CompoundTag tag, final HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.aspects = new AspectList();
        this.aspects.readFromNBT(tag, AspectList.NBT_TAG);
        this.size = tag.getInt("size");
        this.upgrade = tag.getInt("upgrade");
        this.rank = tag.getInt("rank");
        // Original TileThaumcraftInventory.readCustomNBT
        // (TileThaumcraftInventory.java:87-101): read the "ItemsSynced" list,
        // guard the entry's "Slot" byte against the inventory length, and load
        // the item from the SAME compound (1.7.10 ItemStack.func_77949_a reads
        // the flat entry; 1.21.1's ItemStack.parseOptional reads id/count/
        // components and ignores the "Slot" key beside them).
        this.itemStacks[0] = ItemStack.EMPTY;
        for (final Tag entry : tag.getList("ItemsSynced", Tag.TAG_COMPOUND)) {
            final CompoundTag item = (CompoundTag) entry;
            final int slot = item.getByte("Slot") & 255;
            if (slot >= 0 && slot < this.itemStacks.length && item.contains("id", Tag.TAG_STRING)) {
                this.itemStacks[slot] = ItemStack.parseOptional(registries, item);
            }
        }
    }

    // --- client sync (the device stream's state channel — t_672932c2) ---
    // The platform's defaults leave a client tile permanently idle:
    // BlockEntity.getUpdateTag returns an EMPTY tag and getUpdatePacket returns
    // null (BlockEntity.java:213-219, measured on 21.1.259), so without these
    // overrides a client-side TileFocalManipulator never learns size/upgrade/
    // rank/aspects and the renderer-driven stream (clientTick) could never
    // start. The TileInfusionMatrix shape (TileInfusionMatrix.java:662-671):
    // the full state rides the update tag, and the block-change path
    // (setChanged -> blockEntityChanged -> ChunkHolder's BER broadcast) carries
    // it to tracking clients mid-craft.

    @Override
    public CompoundTag getUpdateTag(final HolderLookup.Provider registries) {
        // The same bytes the original's client tile read: saveAdditional writes
        // the aspect ledger + size/upgrade/rank + the synced slot.
        return this.saveWithoutMetadata(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}