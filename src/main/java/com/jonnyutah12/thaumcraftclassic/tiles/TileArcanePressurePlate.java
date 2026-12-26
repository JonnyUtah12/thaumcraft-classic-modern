package com.jonnyutah12.thaumcraftclassic.tiles;

import com.jonnyutah12.thaumcraftclassic.blocks.BlockWoodenDevice;
import com.jonnyutah12.thaumcraftclassic.blocks.DeviceDynamicState;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogDevices;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Arcane pressure plate (content-mapping.csv {@code thaumcraft:tilearcanepressureplate},
 * hosted on blockWoodenDevice variants 2/3 — 2 unpowered, 3 powered, exactly
 * the original's metadata pair).
 *
 * <p>Original: {@code thaumcraft.common.tiles.TileArcanePressurePlate} — an
 * owned tile carrying only a {@code setting} byte: 0 triggers on everything,
 * 1 on everything except the owner (and guests), 2 on the owner (and guests)
 * only. The detection and power logic lives in the block
 * ({@code BlockWoodenDevice}), mirroring the original where the block, not
 * the tile, ran {@code setStateIfMobInteractsWithPlate}.</p>
 *
 * <p>BD-58 (TC-M7-01-r6, t_9686c508): the plate's {@code setting} also drives
 * its art — the original's world-icon hook answered
 * {@code iconAPPlate[tile.setting]} ({@code BlockWoodenDevice.java:138-146}),
 * so the port publishes it onto the blockstate via {@link #publishSetting()};
 * the blockstate keys map setting 0/1/2 to the {@code applate1/2/3} models.</p>
 */
public class TileArcanePressurePlate extends TileOwned {

    public byte setting = 0;

    public TileArcanePressurePlate(final BlockPos pos, final BlockState state) {
        super(CatalogDevices.TILE_ARCANE_PRESSURE_PLATE.get(), pos, state);
    }

    /** Original {@code canUpdate()=false}. */
    @Override
    public void serverTick() {
        // no-op, matching the original
    }

    /**
     * BD-58: publish the plate's stage onto the blockstate so the client
     * picks the matching {@code applate1/2/3} model — the port's stand-in for
     * the original re-querying {@code iconAPPlate[setting]} on every icon
     * request. Public as the tile's appearance-publish hook, the same shape as
     * {@link TileArcaneLamp#publishCharged()}; {@code DynamicBlockAppearance
     * GameTest} drives it directly.
     */
    public void publishSetting() {
        // Clamped: an out-of-range NBT byte must not throw inside setBlock —
        // the property's legal range is the original's three icon-array slots.
        DeviceDynamicState.sync(this, BlockWoodenDevice.SETTING, Math.max(0, Math.min(2, (int) setting)));
    }

    /**
     * Correct the blockstate from the loaded NBT: a plate saved at setting 2
     * must re-load into the {@code applate3} model (the original re-read the
     * tile inside its icon hook, so its state was always live). The server
     * side only — {@link DeviceDynamicState#sync} guards the client.
     */
    @Override
    public void onLoad() {
        super.onLoad();
        publishSetting();
    }

    @Override
    protected void saveAdditional(final CompoundTag tag, final HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putByte("setting", setting);
    }

    @Override
    public void loadAdditional(final CompoundTag tag, final HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        setting = tag.getByte("setting");
    }
}
