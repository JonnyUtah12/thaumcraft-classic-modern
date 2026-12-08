package com.jonnyutah12.thaumcraftclassic.client.render;

import com.jonnyutah12.thaumcraftclassic.tiles.TileFocalManipulator;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/**
 * The focal manipulator's {@code BlockEntityRenderer} (TC-M7-04-m3-d FX card,
 * t_672932c2 — the row BD-156 cited as "a TC-M7 renderer card" that had no open
 * card; this card is it).
 *
 * <p>1.21.1 moved both of the original tile's client seams onto the renderer:
 * the culling box rides {@code IBlockEntityRendererExtension#getRenderBoundingBox}
 * (the BER frustum test at ClientHooks.java:949 consumes it; vanilla's
 * BannerRenderer.java:152-156 is the two-block precedent), and the per-tick
 * client behaviour has no ticker to ride (measured: ClientLevel carries no
 * block-entity ticker path, and BlockDeviceBase's ticker is server-only), so
 * this renderer's per-frame {@code render} hook drives the tile's
 * {@link TileFocalManipulator#clientTick()}, which self-gates the original's
 * 20-per-second particle stream on a 50 ms wall clock. BD-159 records the
 * translation; the stream's spawn geometry is
 * {@code TcFxPlans.focalManipulatorStream} (the original's
 * TileFocalManipulator.java:107-129 draw order).</p>
 *
 * <p><b>What this renderer does NOT draw.</b> The original's
 * {@code TileFocalManipulatorRenderer} drew the {@code ModelArcaneWorkbench}
 * table model plus the focus item spinning above it
 * ({@code renderTileEntityAt}, TileFocalManipulatorRenderer.java:24-50); that
 * model pass is out of this card's scope (the card carries the particle stream
 * + the culling box) and stays named in BD-156's row. The device itself keeps
 * rendering as its plain block — this renderer adds no geometry, so registering
 * it changes nothing on screen except the culling box and the stream.</p>
 */
@OnlyIn(Dist.CLIENT)
public final class FocalManipulatorBlockEntityRenderer
        implements BlockEntityRenderer<TileFocalManipulator> {

    public FocalManipulatorBlockEntityRenderer(final BlockEntityRendererProvider.Context context) {
        // No model pass on this card (the class javadoc); the stream rides the
        // frame hook, so the context is unused.
    }

    @Override
    public void render(final TileFocalManipulator tile, final float partialTick,
            final PoseStack pose, final MultiBufferSource buffers,
            final int packedLight, final int packedOverlay) {
        // The original's client tick branch (TileFocalManipulator.java:107-129):
        // the stream the crafting device emitted every client tick. The tile
        // self-gates the cadence (STREAM_INTERVAL_MS) and the size > 0 rule;
        // Level#addParticle is the platform spawn seam (a no-op on a dedicated
        // server, real on the client — TcEffects' documented contract).
        tile.clientTick();
    }

    /**
     * The original's {@code getRenderBoundingBox} (TileFocalManipulator.java:52-57):
     * the culling box stretched one block up and down. The computation is the
     * tile's pure static so the unit and game arms can pin it without a client.
     */
    @Override
    public AABB getRenderBoundingBox(final TileFocalManipulator tile) {
        return TileFocalManipulator.focalRenderBoundingBox(tile.getBlockPos());
    }
}