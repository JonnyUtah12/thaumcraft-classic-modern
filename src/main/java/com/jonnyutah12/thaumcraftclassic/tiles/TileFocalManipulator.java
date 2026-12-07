package com.jonnyutah12.thaumcraftclassic.tiles;

import com.jonnyutah12.thaumcraftclassic.aspect.Aspect;
import com.jonnyutah12.thaumcraftclassic.aspect.AspectCombinations;
import com.jonnyutah12.thaumcraftclassic.aspect.AspectList;
import com.jonnyutah12.thaumcraftclassic.api.foci.FocusUpgradeType;
import com.jonnyutah12.thaumcraftclassic.api.foci.FocusUpgrades;
import com.jonnyutah12.thaumcraftclassic.visnet.VisNetHandler;
import com.jonnyutah12.thaumcraftclassic.blocks.BlockDeviceBase;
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
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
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
 * TileFocalManipulator.java:172-176), paid in {@code 8 * rank} XP
 * (XP_MULT, :150) and in the upgrade's aspect cost reduced to primals
 * (:178-185). Every 5th tick the tile drains up to 100 vis per aspect from the
 * vis network (:81-96); when the ledger hits zero the focus receives the
 * upgrade (:99-104).</p>
 *
 * <p>Deviations: BD-152 (the client {@code reset} flag / GUI-refresh path is
 * not ported — the 1.21.1 screen reads the menu's data slots instead) and
 * BD-153 (state reaches the 1.21.1 screen over a {@code ContainerData}
 * channel; the original screen read the tile fields directly). The original's
 * per-render particle stream (client branch, :107-129) and
 * {@code getRenderBoundingBox} belong to the renderer lane (TC-M7).</p>
 */
public class TileFocalManipulator extends BlockEntity
        implements WorldlyContainer, BlockDeviceBase.TickingDeviceTile, MenuProvider,
        BlockDeviceBase.DeviceUseTile {

    /** Original {@code XP_MULT} (TileFocalManipulator.java:24). */
    public static final int XP_MULT = 8;
    /** Original {@code VIS_MULT} (TileFocalManipulator.java:25). */
    public static final int VIS_MULT = 200;

    // Original fields (TileFocalManipulator.java:18-22); the client-only
    // `reset` flag is not ported (BD-152).
    public AspectList aspects = new AspectList();
    public int size = 0;
    public int upgrade = -1;
    public int rank = -1;
    int ticks = 0;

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
     * Original {@code startCraft} (TileFocalManipulator.java:140-203): the rank
     * is one past the last filled upgrade slot; the price is {@code rank * 8}
     * XP (:150-151) and {@code 200 * 2^(rank-1)} of each of the upgrade's cost
     * aspects (:172-182), reduced to primals (:184).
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
            if (p.totalExperience < xp) {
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
                if (!p.isCreative()) {
                    p.giveExperiencePoints(-xp);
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
     * GUI's reset flag, not ported — BD-152).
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
        // + the per-device suffix the port ships as the full key (BD-153).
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

    // --- NBT (original read/writeCustomNBT, TileFocalManipulator.java:32-50) ---

    @Override
    protected void saveAdditional(final CompoundTag tag, final HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        this.aspects.writeToNBT(tag, AspectList.NBT_TAG);
        tag.putInt("size", this.size);
        tag.putInt("upgrade", this.upgrade);
        tag.putInt("rank", this.rank);
        final ListTag items = new ListTag();
        for (int i = 0; i < this.itemStacks.length; i++) {
            if (this.itemStacks[i] != null && !this.itemStacks[i].isEmpty()) {
                final CompoundTag entry = new CompoundTag();
                entry.putByte("Slot", (byte) i);
                entry.put("Item", this.itemStacks[i].save(registries));
                items.add(entry);
            }
        }
        tag.put("Items", items);
    }

    @Override
    public void loadAdditional(final CompoundTag tag, final HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.aspects = new AspectList();
        this.aspects.readFromNBT(tag, AspectList.NBT_TAG);
        this.size = tag.getInt("size");
        this.upgrade = tag.getInt("upgrade");
        this.rank = tag.getInt("rank");
        this.itemStacks[0] = ItemStack.EMPTY;
        for (final Tag entry : tag.getList("Items", Tag.TAG_COMPOUND)) {
            final CompoundTag item = (CompoundTag) entry;
            if ((item.getByte("Slot") & 255) == 0 && item.contains("Item", Tag.TAG_COMPOUND)) {
                this.itemStacks[0] = ItemStack.parseOptional(registries, item.getCompound("Item"));
            }
        }
    }
}