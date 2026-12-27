package com.jonnyutah12.thaumcraftclassic.tiles;

import com.jonnyutah12.thaumcraftclassic.aspect.Aspect;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogEssentiaStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

/**
 * The void jar (content-mapping.csv {@code thaumcraft:tilejar} variant 1 —
 * the original's {@code TileJarFillableVoid}, a blockJar metadata 1 tile).
 *
 * <p>Only the container rules differ from the warded jar, and they are the
 * original's overrides verbatim: {@code addToContainer} accepts anything of
 * the jar's own aspect (or fills an empty jar) with <b>no room check</b> and
 * clips the overflow to capacity, so a void jar swallows a whole tube push and
 * discards the excess; the suction it advertises is 32 (48 when labelled) and
 * never drops to 0, which is why a void jar on a tube run drains the line
 * instead of stalling it.</p>
 *
 * <p>Measured correction (TC-M7-01-r7e): an earlier note here claimed the
 * original had an {@code onEntityCollision} that dumps walkers' inventories
 * into the jar with a 100-tick eat delay. It does not. The original
 * {@code TileJarFillableVoid.java} is 49 lines and overrides only
 * {@code addToContainer}, the two suction hooks and the update tick
 * ({@code func_145845_h} → {@code fillJar()} every 5 ticks); a grep for
 * {@code onEntityCollision} across the whole decompiled tree returns zero
 * hits — the described behaviour is Thaumcraft 6's, not 4.2.3.5's. There is
 * no void-jar entity-collision FX to port; the r6 deferral list's
 * "void-jar FX" item closes as a no-op with this correction.</p>
 */
public class TileJarFillableVoid extends TileJarFillable {

    public TileJarFillableVoid(final BlockPos pos, final BlockState state) {
        super(CatalogEssentiaStorage.TILE_JAR_VOID.get(), pos, state);
    }

    @Override
    public boolean voidJar() {
        return true;
    }

    @Override
    public int getSuctionAmount(final net.minecraft.core.Direction face) {
        return JarStorageLogic.voidSuctionAmount(this.aspectFilter != null, this.amount, maxAmount());
    }

    @Override
    public int getMinimumSuction() {
        return JarStorageLogic.voidMinimumSuction(this.aspectFilter != null);
    }

    @Override
    public int takeEssentia(@Nullable final Aspect aspect, final int amount,
                            final net.minecraft.core.Direction face) {
        // The original void jar never outputs.
        return 0;
    }
}
