package com.jonnyutah12.thaumcraftclassic.tiles;

import com.jonnyutah12.thaumcraftclassic.aspect.Aspect;
import com.jonnyutah12.thaumcraftclassic.aspect.AspectList;
import com.jonnyutah12.thaumcraftclassic.blocks.BlockDeviceBase;
import com.jonnyutah12.thaumcraftclassic.blocks.BlockStoneDevice;
import com.jonnyutah12.thaumcraftclassic.blocks.DeviceDynamicState;
import com.jonnyutah12.thaumcraftclassic.items.ItemResource;
import com.jonnyutah12.thaumcraftclassic.menus.AlchemyFurnaceMenu;
import com.jonnyutah12.thaumcraftclassic.menus.AlchemyFurnaceView;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogDevices;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogResources;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.particles.ParticleTypes;

import javax.annotation.Nullable;

/**
 * The stone alchemical furnace (content-mapping.csv
 * {@code thaumcraft:tilealchemyfurnace}) — the producer tile of
 * {@code blockstonedevice} variant 0: it burns fuel, smelts aspect-bearing
 * inputs into a vis tank, and publishes the two lit appearances the shipped
 * blockstate selects its models with.
 *
 * <p>Original: {@code thaumcraft.common.tiles.TileAlchemyFurnace}. The
 * behaviour is ported cell for cell: a 2-slot inventory with a 64-stack limit
 * (input 0, fuel 1); the burn clock counts down and relights from the fuel
 * slot only while something can smelt (the original's
 * {@code furnaceBurnTime == 0 && canSmelt()} ignition gate,
 * {@code TileAlchemyFurnace.java:261-277}); fuel burn time is the vanilla
 * furnace's table ({@code TileEntityFurnace.getItemBurnTime} →
 * {@link ItemStack#getBurnTime(RecipeType)}), and burning <em>alumentum</em>
 * (itemresource meta 0, {@code :266-269}) sets {@code speedBoost}; the cook
 * cycle runs {@code furnaceCookTime} against {@code smeltTime}
 * ({@code :279-290}); an input smelts when its essentia
 * (object tags + the container bonus the port already ships as
 * {@link TileCrucible#absorbedTags}) fits under the vis cap —
 * {@code vs > maxVis - vis} refuses ({@code :302-323}) — and the cook costs
 * {@link AlchemyFurnaceLogic#smeltTimeFor} ticks; smelting adds the input's
 * essentia to the tank, recomputes {@code vis = aspects.visSize()} and
 * consumes one input ({@code :327-340}).</p>
 *
 * <h2>The two lit appearances (BD-58)</h2>
 * The original picked its icons from the tile inside its render hook
 * ({@code BlockStoneDevice.java:152-176}), gating the two lit sprites
 * <b>independently</b>: the top face answers {@code al_furnace_top_filled}
 * while {@code vis > 0}, the horizontal faces answer {@code al_furnace_front_on}
 * while {@code isBurning()}. The port mirrors each condition into its own
 * block state property — {@link BlockStoneDevice#BURNING} and
 * {@link BlockStoneDevice#FILLED} — through the {@link DeviceDynamicState}
 * seam, and the blockstate names a model per combination. The burn light
 * (12 while burning, {@code BlockStoneDevice.java:214-226}) rides the same
 * property: the block's {@code lightLevel} reads {@code BURNING}, and the
 * state write re-checks the light. The original's {@code randomDisplayTick}
 * smoke + flame while burning ({@code BlockStoneDevice.java:195-212}) rides
 * {@link BlockDeviceBase.DeviceDisplayTickTile}.</p>
 *
 * <h2>Not in this slice (named, with their lanes)</h2>
 * <ul>
 *   <li>the alembic distribution loop (original {@code updateEntity}
 *       {@code :213-259}: every 40 ticks — 20 with {@code speedBoost} — push
 *       aspects up into {@code TileAlembic} columns above the furnace):
 *       {@code TileAlembic} is not ported, so the tank keeps its aspects until
 *       that lane lands. {@link #takeRandomAspect} and
 *       {@link #takeFromContainer} are ported so the alembic card only wires
 *       its own tile; {@code speedBoost} is carried and saved meanwhile.</li>
 *   <li>the hopper-facing {@code ISidedInventory} rules (bottom = fuel, sides
 *       = input, {@code :356-372}): the port's device tiles expose no item
 *       handler to hoppers yet — the same convention as
 *       {@link TileArcaneFurnace}; the lane that gives devices handlers wires
 *       these slots then.</li>
 *   <li>the window's fire rail and vis column: the state they draw is now
 *       live here, but the drawing rides the GUI lane (BD-50).</li>
 *   <li>the original's {@code CustomName}: the port keys GUI titles by gui id
 *       ({@code container.thaumcraft.gui_alchemy_furnace}), the convention
 *       {@link TileArcaneFurnace} set.</li>
 * </ul>
 */
public class TileAlchemyFurnace extends BlockEntity
        implements BlockDeviceBase.TickingDeviceTile, BlockDeviceBase.DeviceDisplayTickTile,
        AlchemyFurnaceView, MenuProvider {

    /** Original {@code furnaceItemStacks.length}: input 0, fuel 1. */
    public static final int SLOTS = 2;
    /** Slot 0: the aspect-bearing input. */
    public static final int SLOT_INPUT = 0;
    /** Slot 1: the fuel. */
    public static final int SLOT_FUEL = 1;

    private final ItemStack[] items = new ItemStack[SLOTS];

    /** Original {@code aspects}: the vis tank. */
    public final AspectList aspects = new AspectList();
    /** Original {@code vis}: cached {@code aspects.visSize()}. */
    public int vis = 0;
    /** Original {@code smeltTime}: the current cook duration. */
    public int smeltTime = AlchemyFurnaceLogic.BASE_SMELT_TICKS;
    /** Original {@code furnaceBurnTime}. */
    public int furnaceBurnTime = 0;
    /** Original {@code currentItemBurnTime}: the fuel's full burn, for the GUI rail. */
    public int currentItemBurnTime = 0;
    /** Original {@code furnaceCookTime}. */
    public int furnaceCookTime = 0;
    /** Original {@code bellows}: facing-bellows count, -1 until first scan. */
    public int bellows = -1;
    /** Original {@code speedBoost}: set when the fuel that lit the fire was alumentum. */
    public boolean speedBoost = false;
    /** Original {@code count}: the distribution cadence counter (rides the deferred alembic loop). */
    int count = 0;

    public TileAlchemyFurnace(final BlockPos pos, final BlockState state) {
        super(CatalogDevices.TILE_ALCHEMY_FURNACE.get(), pos, state);
        // The original used null for empty slots; the port uses EMPTY so every
        // read is null-free (the TileArcaneFurnace convention).
        for (int i = 0; i < this.items.length; i++) {
            this.items[i] = ItemStack.EMPTY;
        }
    }

    // --- the tick -----------------------------------------------------------

    @Override
    public void serverTick() {
        final boolean wasBurning = this.furnaceBurnTime > 0;
        boolean dirty = false;
        this.count++;
        if (this.furnaceBurnTime > 0) {
            this.furnaceBurnTime--;
        }
        if (this.level == null || this.level.isClientSide) {
            return;
        }

        if (this.bellows < 0) {
            getBellows();
        }

        // The original's alembic distribution loop (:213-259) is deferred with
        // TileAlembic — see the class doc; the tank keeps its aspects meanwhile.

        if (this.furnaceBurnTime == 0 && canSmelt()) {
            this.currentItemBurnTime = this.furnaceBurnTime = burnTimeOf(this.items[SLOT_FUEL]);
            if (this.furnaceBurnTime > 0) {
                dirty = true;
                this.speedBoost = false;
                final ItemStack fuel = this.items[SLOT_FUEL];
                if (!fuel.isEmpty()) {
                    if (isAlumentum(fuel)) {
                        this.speedBoost = true;
                    }
                    fuel.shrink(1);
                    if (fuel.isEmpty()) {
                        this.items[SLOT_FUEL] = fuel.getCraftingRemainingItem();
                    }
                }
            }
        }

        if (isBurning() && canSmelt()) {
            this.furnaceCookTime++;
            if (this.furnaceCookTime >= this.smeltTime) {
                this.furnaceCookTime = 0;
                smeltItem();
                dirty = true;
            }
        } else {
            this.furnaceCookTime = 0;
        }

        if (wasBurning != (this.furnaceBurnTime > 0)) {
            // The original's burn-transition markBlockRangeForRenderUpdate (:291-294);
            // the port's render update is the state write below.
            dirty = true;
        }

        publishAppearance();
        if (dirty) {
            setChanged();
        }
    }

    /**
     * Mirror the original's two independent icon gates into the two block
     * state properties: {@code BURNING} drives the lit front
     * ({@code al_furnace_front_on}) and the light, {@code FILLED} the filled
     * top ({@code al_furnace_top_filled}) while the tank holds vis.
     */
    private void publishAppearance() {
        DeviceDynamicState.sync(this, BlockStoneDevice.BURNING, isBurning());
        DeviceDynamicState.sync(this, BlockStoneDevice.FILLED, this.vis > 0);
    }

    /** Original {@code isBurning()}: {@code furnaceBurnTime > 0}. */
    public boolean isBurning() {
        return this.furnaceBurnTime > 0;
    }

    /** Original {@code getBellows()}: count bellows facing this block on all six sides. */
    public void getBellows() {
        if (this.level != null) {
            this.bellows = TileBellows.getBellows(this.level, this.worldPosition, Direction.values());
        }
    }

    /**
     * Original {@code canSmelt()} (:302-323): the input must carry essentia,
     * its vis must fit under the tank cap, and the cook duration is the
     * bellows-accelerated formula.
     */
    public boolean canSmelt() {
        if (this.items[SLOT_INPUT].isEmpty()) {
            return false;
        }
        final AspectList al = TileCrucible.absorbedTags(this.items[SLOT_INPUT]);
        if (al == null || al.size() == 0) {
            return false;
        }
        final int vs = al.visSize();
        if (vs > AlchemyFurnaceLogic.MAX_VIS - this.vis) {
            return false;
        }
        this.smeltTime = AlchemyFurnaceLogic.smeltTimeFor(vs, this.bellows);
        return true;
    }

    /** Original {@code smeltItem()} (:327-340): pour the input's essentia into the tank. */
    public void smeltItem() {
        if (!canSmelt()) {
            return;
        }
        AspectList al = TileCrucible.absorbedTags(this.items[SLOT_INPUT]);
        if (al == null) {
            return;
        }
        for (final Aspect a : al.getAspects()) {
            this.aspects.add(a, al.getAmount(a));
        }
        this.vis = this.aspects.visSize();
        this.items[SLOT_INPUT].shrink(1);
        if (this.items[SLOT_INPUT].isEmpty()) {
            this.items[SLOT_INPUT] = ItemStack.EMPTY;
        }
        setChanged();
    }

    /**
     * Original {@code takeRandomAspect}: hand one random aspect (minus the
     * excluded ones) to a caller and drop the tank by one. The caller is the
     * deferred {@code TileAlembic}; the seam ships now so that card wires only
     * its own tile.
     */
    @Nullable
    public Aspect takeRandomAspect(final AspectList exclude) {
        if (this.aspects.size() > 0) {
            final AspectList temp = this.aspects.copy();
            if (exclude.size() > 0) {
                for (final Aspect a : exclude.getAspects()) {
                    temp.remove(a);
                }
            }
            if (temp.size() > 0) {
                final java.util.List<Aspect> keys = temp.getAspects();
                final Aspect tag = keys.get(this.level.random.nextInt(keys.size()));
                this.aspects.remove(tag, 1);
                this.vis--;
                return tag;
            }
        }
        return null;
    }

    /** Original {@code takeFromContainer}: drain {@code amount} of one aspect from the tank. */
    public boolean takeFromContainer(final Aspect tag, final int amount) {
        if (this.aspects.getAmount(tag) >= amount) {
            this.aspects.remove(tag, amount);
            this.vis -= amount;
            return true;
        }
        return false;
    }

    // --- the lit display ------------------------------------------------------

    @Override
    public void deviceDisplayTick(final RandomSource rand) {
        // Original BlockStoneDevice.randomDisplayTick (:195-212): while the
        // furnace burns, smoke + flame rise off all four faces.
        if (this.level == null || !this.level.isClientSide || !isBurning()) {
            return;
        }
        final double cx = this.worldPosition.getX() + 0.5;
        final double cy = this.worldPosition.getY() + 0.2 + rand.nextFloat() * 5.0 / 16.0;
        final double cz = this.worldPosition.getZ() + 0.5;
        final double off = 0.52;
        final double jitter = rand.nextFloat() * 0.5 - 0.25;
        for (final boolean flame : new boolean[]{false, true}) {
            final var type = flame ? ParticleTypes.FLAME : ParticleTypes.SMOKE;
            this.level.addParticle(type, cx - off, cy, cz + jitter, 0.0, 0.0, 0.0);
            this.level.addParticle(type, cx + off, cy, cz + jitter, 0.0, 0.0, 0.0);
            this.level.addParticle(type, cx + jitter, cy, cz - off, 0.0, 0.0, 0.0);
            this.level.addParticle(type, cx + jitter, cy, cz + off, 0.0, 0.0, 0.0);
        }
    }

    // --- fuel -----------------------------------------------------------------

    /** The original's {@code TileEntityFurnace.getItemBurnTime} in 1.21.1 shape. */
    public static int burnTimeOf(final ItemStack stack) {
        return stack.isEmpty() ? 0 : stack.getBurnTime(RecipeType.SMELTING);
    }

    /**
     * The original's alumentum test: {@code new ItemStack(ConfigItems.itemResource, 1, 0)}
     * ({@code :266-269}) — itemresource meta 0, the port's
     * {@link ItemResource#META_ALUMENTUM}.
     */
    public static boolean isAlumentum(final ItemStack stack) {
        return stack.is(CatalogResources.ITEM_RESOURCE.get())
                && ItemResource.storedMeta(stack) == ItemResource.META_ALUMENTUM;
    }

    // --- the window -----------------------------------------------------------

    @Override
    public Component getDisplayName() {
        // The original opened gui_id 9 on this tile (BlockStoneDevice
        // func_149727_a, meta 0); the port keys GUI titles by gui id.
        return Component.translatable("container.thaumcraft.gui_alchemy_furnace");
    }

    @Override
    public AbstractContainerMenu createMenu(final int windowId, final Inventory playerInventory,
                                            final Player player) {
        return new AlchemyFurnaceMenu(windowId, playerInventory, this);
    }

    @Override
    public boolean canSmeltStack(final ItemStack stack) {
        // The original's SlotLimitedHasAspects + canPlaceItem slot-0 rule:
        // the stack must carry essentia (getObjectTags + getBonusTags — the
        // port's absorbedTags pair).
        if (stack.isEmpty()) {
            return false;
        }
        final AspectList al = TileCrucible.absorbedTags(stack);
        return al != null && al.size() > 0;
    }

    /** Original {@code isItemFuel}: the vanilla furnace's fuel table. */
    @Override
    public boolean isItemFuel(final ItemStack stack) {
        return burnTimeOf(stack) > 0;
    }

    @Override
    public int getFurnaceCookTime() {
        return this.furnaceCookTime;
    }

    @Override
    public void setFurnaceCookTime(final int value) {
        this.furnaceCookTime = value;
    }

    @Override
    public int getFurnaceMaxCookTime() {
        return this.smeltTime;
    }

    @Override
    public void setFurnaceMaxCookTime(final int value) {
        this.smeltTime = value;
    }

    @Override
    public boolean stillValid(final Player player) {
        // Original func_70300_a: same BE still at the position, within 64 blocks.
        return this.level.getBlockEntity(this.worldPosition) == this
                && player.distanceToSqr(this.worldPosition.getX() + 0.5,
                this.worldPosition.getY() + 0.5, this.worldPosition.getZ() + 0.5) <= 64.0;
    }

    // --- the inventory ----------------------------------------------------------

    @Override
    public boolean isEmpty() {
        for (final ItemStack item : this.items) {
            if (!item.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public int getContainerSize() {
        return SLOTS;
    }

    @Override
    public int getMaxStackSize() {
        // Original func_70297_j_: 64.
        return 64;
    }

    @Override
    public ItemStack getItem(final int slot) {
        return slot >= 0 && slot < this.items.length ? this.items[slot] : ItemStack.EMPTY;
    }

    @Override
    public void setItem(final int slot, final ItemStack stack) {
        if (slot >= 0 && slot < this.items.length) {
            this.items[slot] = stack == null ? ItemStack.EMPTY : stack;
        }
    }

    @Override
    public ItemStack removeItem(final int slot, final int count) {
        final ItemStack stack = getItem(slot);
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        final ItemStack taken = stack.split(count);
        if (stack.isEmpty()) {
            this.items[slot] = ItemStack.EMPTY;
        }
        setChanged();
        return taken;
    }

    @Override
    public ItemStack removeItemNoUpdate(final int slot) {
        final ItemStack stack = getItem(slot);
        this.items[slot] = ItemStack.EMPTY;
        return stack;
    }

    @Override
    public void clearContent() {
        for (int i = 0; i < this.items.length; i++) {
            this.items[i] = ItemStack.EMPTY;
        }
    }

    @Override
    public boolean canPlaceItem(final int slot, final ItemStack stack) {
        // Original func_94041_b: slot 0 takes anything with essentia, slot 1 takes fuel.
        if (slot == SLOT_INPUT) {
            return canSmeltStack(stack);
        }
        return slot == SLOT_FUEL && isItemFuel(stack);
    }

    // --- NBT ---------------------------------------------------------------------

    @Override
    protected void saveAdditional(final CompoundTag tag, final HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        // The original's writeCustomNBT (:98-105) + writeInternalNBT (:140-155)
        // keys, one tag in 1.21.1.
        tag.putShort("BurnTime", (short) this.furnaceBurnTime);
        tag.putShort("Vis", (short) this.vis);
        tag.putBoolean("speedBoost", this.speedBoost);
        tag.putShort("CookTime", (short) this.furnaceCookTime);
        final ListTag items = new ListTag();
        for (int i = 0; i < this.items.length; i++) {
            if (!this.items[i].isEmpty()) {
                final CompoundTag itemTag = (CompoundTag) this.items[i].save(registries);
                itemTag.putByte("Slot", (byte) i);
                items.add(itemTag);
            }
        }
        tag.put("Items", items);
        this.aspects.writeToNBT(tag);
    }

    @Override
    public void loadAdditional(final CompoundTag tag, final HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.furnaceBurnTime = tag.getShort("BurnTime");
        this.vis = tag.getShort("Vis");
        this.speedBoost = tag.getBoolean("speedBoost");
        this.furnaceCookTime = tag.getShort("CookTime");
        for (int i = 0; i < this.items.length; i++) {
            this.items[i] = ItemStack.EMPTY;
        }
        final ListTag items = tag.getList("Items", Tag.TAG_COMPOUND);
        for (int i = 0; i < items.size(); i++) {
            final CompoundTag itemTag = items.getCompound(i);
            final int slot = itemTag.getByte("Slot");
            if (slot >= 0 && slot < this.items.length) {
                this.items[slot] = ItemStack.parseOptional(registries, itemTag);
            }
        }
        this.currentItemBurnTime = burnTimeOf(this.items[SLOT_FUEL]);
        this.aspects.readFromNBT(tag);
        this.vis = this.aspects.visSize();
    }
}
