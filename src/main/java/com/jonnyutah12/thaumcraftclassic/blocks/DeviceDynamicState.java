package com.jonnyutah12.thaumcraftclassic.blocks;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

/**
 * A device block whose <b>appearance</b> depends on live tile data (BD-58,
 * t_065502ba).
 *
 * <h2>Why the look is a block state property</h2>
 * The 1.7.10 originals picked these faces from the tile inside their
 * connected-texture hook, which has no 1.21.1 equivalent — a blockstate JSON
 * maps state&nbsp;→&nbsp;model and cannot read a block entity. The port
 * therefore mirrors the original's <em>observable condition</em> into one
 * block state property per block, and the tile writes it. That keeps the whole
 * appearance in the shipped JSON (a model per state, sprites from
 * {@code docs/asset-mapping.csv}, D-004/D-005) and leaves no renderer to port:
 * <ul>
 *   <li>{@link BlockMetalDevice#CHARGED} — the growth/fertility lamp faces
 *     swap to their lit sprites while the lamp runs
 *     ({@code BlockMetalDevice.java:117-155}: {@code charges > 0} picks
 *     {@code lamp_grow_top}/{@code lamp_grow_side} and
 *     {@code lamp_fert_top}/{@code lamp_fert_side}, the {@code *_off} pair
 *     otherwise), and the light level follows
 *     ({@code BlockMetalDevice.java:792-815}: 15 charged, 8 uncharged);</li>
 *   <li>{@link BlockLifter#POWERED} — the levitator draws its
 *     {@code animatedglow} shell while it is pushing, i.e. unpowered
 *     ({@code BlockLifterRenderer.java:50-89}: the bottom + four side glow
 *     faces, with the full-bright {@code bb = 180} while
 *     {@code !tile.gettingPower()}).</li>
 *   <li>{@code BlockWoodenDevice.ACTIVE} — the arcane ear's top face swaps
 *     {@code arcaneeartopoff} → {@code arcaneeartopon} while the ear is
 *     ringing ({@code BlockWoodenDevice.java:110-127} answers
 *     {@code iconAEar[3]} for {@code renderState == 1}, which
 *     {@code BlockWoodenDeviceRenderer.java:189-194} sets only while
 *     {@code TileSensor.redstoneSignal > 0}; the sides answer
 *     {@code iconAEar[0]} in both states, so only the top swaps), and
 *     {@code BlockWoodenDevice.SETTING} — the arcane pressure plate draws
 *     {@code iconAPPlate[tile.setting]} ({@code BlockWoodenDevice.java:138-146},
 *     {@code applate1/2/3} for settings 0/1/2) — both added by
 *     TC-M7-01-r6 (t_9686c508).</li>
 * </ul>
 *
 * <h2>The condition the tile reports</h2>
 * The original's growth/fertility lamps count <em>vis charges</em>
 * ({@code TileArcaneLampGrowth.charges}, {@code TileArcaneLampFertility.charges});
 * the port's lamp tiles run off essentia and have no vis charge field
 * (the vis drain is documented as deferred in {@link TileArcaneLamp}), so the
 * port's live analogue of {@code charges > 0} is {@code use > 0} — the lamp is
 * armed and burning. That mapping is a BD-58 cell, not a silent substitution.
 *
 * <p>Implementing blocks are enumerated by the coverage probe through the live
 * registry, so a block that gains a dynamic look is gated without touching the
 * test's expected set.</p>
 */
public interface DeviceDynamicState {

    /** The property whose value the tile drives to change the block's look. */
    Property<?> dynamicAppearanceProperty();

    /**
     * Every appearance property the block's tiles drive. Blocks with a single
     * dynamic look keep the one-property {@link #dynamicAppearanceProperty()};
     * a family block whose <em>different variants</em> each carry their own
     * dynamic look overrides this — {@code BlockWoodenDevice} publishes
     * {@code active} for the arcane ear (variant 1) and {@code setting} for
     * the arcane pressure plate (variants 2/3), one condition per variant
     * (TC-M7-01-r6, t_9686c508). The coverage probe enumerates this set, so
     * every added property is gated the same way the first one is.
     */
    default java.util.Collection<? extends Property<?>> dynamicAppearanceProperties() {
        return java.util.List.of(dynamicAppearanceProperty());
    }

    /**
     * Publish {@code value} on the state at {@code pos} when it differs, so the
     * client re-renders and the blockstate picks the matching model.
     *
     * <p>{@link Block#UPDATE_CLIENTS} only: the neighbours do not react to a
     * pure appearance change, and writing the state of the <em>same</em> block
     * keeps the block entity (its inventory and fields) — {@code LevelChunk#setBlockState}
     * runs the remove/place hooks only when the block changes, which is the
     * vanilla pattern the lit furnace/copper bulbs use. Light changes are
     * re-checked by that same call.</p>
     */
    static <T extends Comparable<T>> void sync(final BlockEntity tile, final Property<T> property, final T value) {
        final Level level = tile.getLevel();
        if (level == null || level.isClientSide) {
            return;
        }
        final BlockPos pos = tile.getBlockPos();
        final BlockState state = level.getBlockState(pos);
        if (!state.is(tile.getBlockState().getBlock()) || !state.hasProperty(property)
                || state.getValue(property).equals(value)) {
            return;
        }
        level.setBlock(pos, state.setValue(property, value), Block.UPDATE_CLIENTS);
    }
}
