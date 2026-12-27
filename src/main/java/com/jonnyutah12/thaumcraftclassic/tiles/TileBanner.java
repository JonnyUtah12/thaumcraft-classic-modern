package com.jonnyutah12.thaumcraftclassic.tiles;

import com.jonnyutah12.thaumcraftclassic.aspect.Aspect;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogFurniture;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Hanging banner (content-mapping.csv {@code thaumcraft:tilebanner}, hosted on
 * blockWoodenDevice variant 8 — the original's metadata 8).
 *
 * <p>Original: {@code thaumcraft.common.tiles.TileBanner}. Purely decorative
 * state: facing, dye colour, an optional aspect emblem and a wall-mounted
 * flag; the original never ticks. The aspect is drawn by the renderer
 * (TC-M7-01-r7e: {@code BannerBlockEntityRenderer}, the r7 banner half);
 * the fields are the data contract it reads. The fields sync to clients
 * through {@link #getUpdateTag} (the chunk-load twin of the original's
 * chunk-packet NBT) and {@link #getUpdatePacket} (the placement/interaction
 * push the original got free from 1.7.10's both-sides item use).</p>
 */
public class TileBanner extends BlockEntity {

    private byte facing = 0;
    private byte color = -1;
    private Aspect aspect = null;
    private boolean onWall = false;

    public TileBanner(final BlockPos pos, final BlockState state) {
        super(CatalogFurniture.TILE_BANNER.get(), pos, state);
    }

    @Override
    public net.minecraft.nbt.CompoundTag getUpdateTag(final HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    public byte getFacing() {
        return this.facing;
    }

    public void setFacing(final byte face) {
        this.facing = face;
        setChanged();
    }

    public boolean getWall() {
        return this.onWall;
    }

    public void setWall(final boolean wall) {
        this.onWall = wall;
        setChanged();
    }

    public Aspect getAspect() {
        return this.aspect;
    }

    public void setAspect(final Aspect aspect) {
        this.aspect = aspect;
    }

    public byte getColor() {
        return this.color;
    }

    public void setColor(final byte color) {
        this.color = color;
    }

    @Override
    protected void saveAdditional(final CompoundTag tag, final HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putByte("facing", this.facing);
        tag.putByte("color", this.getColor());
        tag.putString("aspect", this.getAspect() == null ? "" : this.getAspect().getTag());
        tag.putBoolean("wall", this.onWall);
    }

    @Override
    public void loadAdditional(final CompoundTag tag, final HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.facing = tag.getByte("facing");
        this.setColor(tag.getByte("color"));
        final String as = tag.getString("aspect");
        this.aspect = as != null && !as.isEmpty() ? Aspect.getAspect(as) : null;
        this.onWall = tag.getBoolean("wall");
    }
}
