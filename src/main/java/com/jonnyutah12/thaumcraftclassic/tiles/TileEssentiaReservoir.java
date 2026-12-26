package com.jonnyutah12.thaumcraftclassic.tiles;

import com.jonnyutah12.thaumcraftclassic.aspect.Aspect;
import com.jonnyutah12.thaumcraftclassic.aspect.AspectList;
import com.jonnyutah12.thaumcraftclassic.aspect.EssentiaTransportHelper;
import com.jonnyutah12.thaumcraftclassic.aspect.IAspectSource;
import com.jonnyutah12.thaumcraftclassic.aspect.IEssentiaTransport;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogEssentiaTransport;
import com.jonnyutah12.thaumcraftclassic.sound.ModSounds;
import com.jonnyutah12.thaumcraftclassic.wands.IWandable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.awt.Color;

/**
 * The essentia reservoir (content-mapping.csv {@code thaumcraft:tileessentiareservoir})
 * — the transport family's bulk store (TC-M4-07-r).
 *
 * <p>Original: {@code thaumcraft.common.tiles.TileEssentiaReservoir} (282 L, a
 * {@code TileThaumcraft} implementing {@code IAspectSource + IWandable +
 * IEssentiaTransport}). It holds an {@link AspectList} up to
 * {@link ReservoirLogic#MAX_AMOUNT} 256 vis in any mix (the research page's
 * "dynamically reshaping compartments" that prevent mixing), connects through
 * the one {@code facing} face (default {@code DOWN}), and every fifth tick
 * pulls one unit out of the connectable tile across that face while there is
 * room (189-254). Unlike the crystallizer it <em>can</em> hand essentia back:
 * {@code canOutputTo} is the facing face too (141-143), so a tube line
 * equalises through it — the tube's pull reads the reservoir's contents through
 * the face-less {@code getEssentiaType} query (170-172), the same UNKNOWN
 * fallback the original's equalise pass used.</p>
 *
 * <p>The arithmetic is {@link ReservoirLogic} (unit-tested); this class applies
 * the results, persists under the original NBT keys ({@code Aspects} list +
 * byte {@code face}) and touches the world. The read wipes the whole list when
 * its {@code visSize()} exceeds {@code maxAmount} (41-43) — reproduced.</p>
 *
 * <p>Landed since (TC-M7-01-r7c / t_2868091e): the renderer — the OBJ shell,
 * the fill liquid, the facing rotation — and the render hook that drives
 * {@link #clientTick()} at the original's once-per-tick cadence. Measured
 * against the client branch below (196-232), the earlier deferral had called
 * the stress cue particles: it is not — the stress cue is the fill-gated
 * creak and the tint lerp toward the rotating display aspect, both carried
 * by {@link #clientTick()}. The break spill rides the shipped flux seam
 * ({@code FluxModel.FluxSource.RESERVOIR_OVERFLOW_*}, design record
 * docs/architecture/flux.md: the original's scattered goo/gas block placements
 * are the port's per-chunk flux quanta).</p>
 */
public class TileEssentiaReservoir extends BlockEntity
        implements IAspectSource, IWandable, IEssentiaTransport {

    /** Original {@code essentia} (line 19) — the stored mix. Reassigned on wipe/set, as the original. */
    public AspectList essentia = new AspectList();

    /** Original {@code maxAmount} (line 20). */
    public int maxAmount = ReservoirLogic.MAX_AMOUNT;

    /**
     * Original {@code facing} (line 21): the one face this reservoir connects
     * through, {@code ForgeDirection.DOWN} default — kept verbatim (D-001).
     */
    public Direction facing = Direction.DOWN;

    /** Original {@code count} (line 22): advances every tick, both sides. */
    int count = 0;

    /** Original client fields (23-32): the target colour, its per-tick ramp, and the current colour. */
    float tr = 1.0F;
    float tri = 0.0F;
    float tg = 1.0F;
    float tgi = 0.0F;
    float tb = 1.0F;
    float tbi = 0.0F;
    public float cr = 1.0F;
    public float cg = 1.0F;
    public float cb = 1.0F;

    /** Original {@code displayAspect} (line 32): the aspect the wand display currently shows. */
    @Nullable
    public Aspect displayAspect = null;

    public TileEssentiaReservoir(final BlockPos pos, final BlockState state) {
        super(CatalogEssentiaTransport.TILE_RESERVOIR.get(), pos, state);
    }

    // --- the machine pass (original func_145845_h, server half) -------------

    /**
     * Original {@code updateEntity} server branch (189-194): every fifth tick,
     * while there is room, run one fill pass.
     */
    public void serverTick() {
        count++;
        if (level != null && !level.isClientSide
                && ReservoirLogic.fillTick(count, essentia.visSize(), maxAmount)) {
            fillReservoir();
        }
    }

    /**
     * Original {@code fillReservoir()} (235-254): ask the tile across
     * {@code facing} for one unit of whatever it offers, under the original's
     * suction comparison (see {@link ReservoirLogic#planFill}).
     */
    void fillReservoir() {
        if (level == null) {
            return;
        }
        final BlockEntity te = EssentiaTransportHelper.getConnectableTile(level, worldPosition, facing);
        final Aspect ta = ReservoirLogic.planFill(facing, getSuctionAmount(facing),
                new TubeTransportLogic.Neighbour(facing,
                        te instanceof IEssentiaTransport ic ? ic : null));
        if (ta != null) {
            // The original: addToContainer(ta, ic.takeEssentia(ta, 1, opp)).
            addToContainer(ta, ((IEssentiaTransport) te)
                    .takeEssentia(ta, ReservoirLogic.FILL_PER_PASS, facing.getOpposite()));
        }
    }

    // --- the client display (original func_145845_h, client half) -----------

    /**
     * Original {@code updateEntity} client branch (196-232): while the
     * reservoir holds anything it rolls the creak (1 in {@code 500 - visSize}
     * ticks, pitch {@code 1.4 + rand·0.2}), turns the {@code displayAspect}
     * every twentieth tick through the stored aspects, and integrates the
     * current colour toward the display aspect's own at the stored ramp.
     *
     * <p>The driver landed with the renderer card (TC-M7-01-r7c): the
     * {@code ReservoirBlockEntityRenderer} calls this on the lane's 50ms gate
     * — the original's once-per-game-tick cadence. The computation is the
     * original's and is pinned headlessly by the probe.</p>
     */
    public void clientTick() {
        if (level == null) {
            return;
        }
        count++;
        final int vs = essentia.visSize();
        if (vs <= 0) {
            return;
        }
        if (ReservoirLogic.creakDue(vs, bound -> level.getRandom().nextInt(bound))) {
            level.playLocalSound(worldPosition.getX() + 0.5D, worldPosition.getY() + 0.5D,
                    worldPosition.getZ() + 0.5D, ModSounds.CREAK.get(), SoundSource.BLOCKS,
                    1.0F, 1.4F + level.getRandom().nextFloat() * 0.2F, false);
        }
        final int idx = ReservoirLogic.displayIndex(count, essentia.size());
        if (idx >= 0) {
            displayAspect = essentia.getAspects().get(idx);
            final Color c = new Color(displayAspect.getColor());
            tr = c.getRed() / 255.0F;
            tg = c.getGreen() / 255.0F;
            tb = c.getBlue() / 255.0F;
            tri = (cr - tr) / 20.0F;
            tgi = (cg - tg) / 20.0F;
            tbi = (cb - tb) / 20.0F;
        }
        if (displayAspect == null) {
            tr = tg = tb = 1.0F;
            tri = tgi = tbi = 0.0F;
        } else {
            cr = cr - tri;
            cg = cg - tgi;
            cb = cb - tbi;
        }
    }

    // --- IEssentiaTransport (the contract the network speaks) ---------------

    @Override
    public boolean isConnectable(final Direction face) {
        return face == facing;
    }

    @Override
    public boolean canInputFrom(final Direction face) {
        return face == facing;
    }

    @Override
    public boolean canOutputTo(final Direction face) {
        // 141-143: the same face — the reservoir both takes and gives, unlike
        // the crystallizer which never gives back.
        return face == facing;
    }

    @Override
    public void setSuction(@Nullable final Aspect aspect, final int amount) {
        // Original no-op (145-147).
    }

    @Override
    @Nullable
    public Aspect getSuctionType(final Direction loc) {
        return null;
    }

    @Override
    public int getSuctionAmount(final Direction loc) {
        return ReservoirLogic.suctionAmount(essentia.visSize(), maxAmount);
    }

    @Override
    public int getMinimumSuction() {
        return ReservoirLogic.MINIMUM_SUCTION;
    }

    @Override
    @Nullable
    public Aspect getEssentiaType(final Direction loc) {
        return ReservoirLogic.essentiaType(essentia, loc);
    }

    @Override
    public int getEssentiaAmount(final Direction loc) {
        return essentia.visSize();
    }

    @Override
    public int takeEssentia(@Nullable final Aspect aspect, final int amount, final Direction face) {
        // 179-182: face gate + all-or-nothing container take.
        return canOutputTo(face) && takeFromContainer(aspect, amount) ? amount : 0;
    }

    @Override
    public int addEssentia(@Nullable final Aspect aspect, final int amount, final Direction face) {
        // 184-187: face gate + container leftover.
        return canInputFrom(face) ? amount - addToContainer(aspect, amount) : 0;
    }

    @Override
    public boolean renderExtendedTube() {
        return false;
    }

    // --- the container surface (the original's IAspectContainer) ------------

    /** Original {@code getAspects()} (55-57): the live list, not a copy. */
    public AspectList getAspects() {
        return essentia;
    }

    /** Original {@code setAspects} (59-62): stores a copy. */
    public void setAspects(final AspectList aspects) {
        essentia = aspects.copy();
    }

    /**
     * Original {@code addToContainer(tt, am)} (64-85): fill to the room left,
     * hand back the leftover; the world is marked only when there was room.
     */
    public int addToContainer(@Nullable final Aspect tt, final int am) {
        final int visBefore = essentia.visSize();
        final int leftover = ReservoirLogic.addToContainer(essentia, maxAmount, tt, am);
        if (ReservoirLogic.addMarksDirty(maxAmount, visBefore)) {
            touch();
        }
        return leftover;
    }

    /** Original {@code takeFromContainer(tt, am)} (87-97): all-or-nothing. */
    public boolean takeFromContainer(@Nullable final Aspect tt, final int am) {
        if (ReservoirLogic.takeFromContainer(essentia, tt, am)) {
            touch();
            return true;
        }
        return false;
    }

    /** Original {@code takeFromContainer(AspectList)} (99-102): always false. */
    public boolean takeFromContainer(final AspectList ot) {
        return false;
    }

    public boolean doesContainerAccept(@Nullable final Aspect tag) {
        return true;
    }

    public boolean doesContainerContainAmount(@Nullable final Aspect tag, final int amt) {
        return essentia.getAmount(tag) >= amt;
    }

    public boolean doesContainerContain(final AspectList ot) {
        return ReservoirLogic.doesContainerContain(essentia, ot);
    }

    public int containerContains(@Nullable final Aspect tag) {
        return essentia.getAmount(tag);
    }

    // --- IAspectSource (what the port's consumers drain) --------------------

    @Override
    public int getAspectPoolSize() {
        return essentia.visSize();
    }

    @Override
    public boolean doesContain(@Nullable final Aspect aspect) {
        return essentia.getAmount(aspect) > 0;
    }

    @Override
    public int useAspect(@Nullable final Aspect aspect, final int amount) {
        return takeFromContainer(aspect, amount) ? amount : 0;
    }

    // --- IWandable (the face aim, TC-M4-07-f dispatch) ----------------------

    /**
     * Original {@code onWandRightClick} (256-268): the wand aims the
     * {@code facing} face — the clicked face itself while sneaking, the face
     * <em>opposite</em> otherwise — then cues the player and marks the tile.
     *
     * <p>{@code player.func_71038_i()} is the original's swing cue; the port
     * plays the swing animation (the {@code WandInteractionFeedback} reading).
     * The original plays no sound here — unlike the tube's face toggle — so the
     * port plays none either. The block consumes the click (the shipped
     * TC-M4-07-f posture).</p>
     */
    @Override
    public int onWandRightClick(final Level level, final ItemStack wandStack, final Player player,
                                final BlockPos pos, final Direction side, final int md) {
        facing = player.isCrouching() ? side : side.getOpposite();
        touch();
        player.swing(InteractionHand.MAIN_HAND);
        return 0;
    }

    @Override
    @Nullable
    public ItemStack onWandRightClick(final Level level, final ItemStack wandStack, final Player player) {
        return null;
    }

    @Override
    public void onUsingWandTick(final ItemStack wandStack, final Player player, final int count) {
    }

    @Override
    public void onWandStoppedUsing(final ItemStack wandStack, final Level level, final Player player,
                                   final int count) {
    }

    // --- world seams ---------------------------------------------------------

    /** Original {@code markDirtyForUpdate} + {@code markDirty} pair. */
    public void touch() {
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    // --- persistence (the original NBT keys) ---------------------------------

    @Override
    protected void saveAdditional(final CompoundTag tag, final HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        writeCustomNBT(tag);
    }

    @Override
    public void loadAdditional(final CompoundTag tag, final HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        readCustomNBT(tag);
    }

    /**
     * Original {@code readCustomNBT} (38-46): read the {@code Aspects} list,
     * wipe it whole when {@code visSize()} exceeds {@code maxAmount}, then read
     * the byte {@code face}. A missing key reads ordinal 0 — the port's
     * {@code DOWN}, the same answer as the field default (the crystalizer's
     * face-byte posture, D-001 ordinal space).
     */
    public void readCustomNBT(final CompoundTag tag) {
        essentia.readFromNBT(tag);
        if (ReservoirLogic.wipeOnRead(essentia.visSize(), maxAmount)) {
            essentia = new AspectList();
        }
        facing = TileTube.directionOr(tag.getByte("face"), Direction.DOWN);
    }

    /** Original {@code writeCustomNBT} (48-52): the {@code Aspects} list + byte {@code face}. */
    public void writeCustomNBT(final CompoundTag tag) {
        essentia.writeToNBT(tag);
        tag.putByte("face", (byte) facing.ordinal());
    }
}
