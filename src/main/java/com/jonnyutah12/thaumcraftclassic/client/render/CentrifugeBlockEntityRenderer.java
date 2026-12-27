package com.jonnyutah12.thaumcraftclassic.client.render;

import com.jonnyutah12.thaumcraftclassic.render.art.CentrifugeWorldArt;
import com.jonnyutah12.thaumcraftclassic.tiles.TileCentrifuge;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/**
 * The centrifuge's {@code BlockEntityRenderer} (TC-M7-01-r7 / t_b53c8766 —
 * the spinning-top draw the machine card deferred here).
 *
 * <p>The original {@code TileCentrifugeRenderer} (TileCentrifugeRenderer.java:
 * 14-24) bound {@code textures/models/centrifuge.png}, translated to the
 * block centre, drew the static housing ({@code Top} + {@code Bottom}), then
 * rotated by the tile's {@code rotation} about Y and drew the spinny bit.
 * The port replays that stack over {@link CentrifugeWorldArt}'s baked boxes —
 * including the original's lack of partial-tick interpolation on the spin
 * (the rotation is read verbatim, so the top steps at 20 Hz exactly like the
 * original's tick-rate animation).</p>
 *
 * <p>The spin state itself is the tile's own {@code clientTick()} (the
 * original's client branch, ported by the machine card); like the focal
 * manipulator, 1.21.1 has no client block-entity ticker, so this renderer's
 * per-frame hook drives it — gated to the original's 20 Hz tick cadence on a
 * 50 ms wall clock (the {@code FocalManipulatorBlockEntityRenderer}
 * precedent) so the ramp keeps its tick-rate meaning at any frame rate.</p>
 */
@OnlyIn(Dist.CLIENT)
public final class CentrifugeBlockEntityRenderer implements BlockEntityRenderer<TileCentrifuge> {

    /** The original's tick period: the client branch ran once per game tick. */
    private static final long TICK_INTERVAL_MS = 50L;

    private long lastTickMs = 0L;

    public CentrifugeBlockEntityRenderer(final BlockEntityRendererProvider.Context context) {
        // The plan reads the tile every frame; the context is unused.
    }

    @Override
    public void render(final TileCentrifuge tile, final float partialTick, final PoseStack pose,
            final MultiBufferSource buffers, final int packedLight, final int packedOverlay) {
        final long now = System.currentTimeMillis();
        if (now - lastTickMs >= TICK_INTERVAL_MS) {
            lastTickMs = now;
            tile.clientTick();
        }
        final VertexConsumer consumer =
                buffers.getBuffer(RenderType.entityCutout(CentrifugeWorldArt.CENTRIFUGE_TEXTURE));
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        for (final var box : CentrifugeWorldArt.STATIC_BOXES) {
            MachineBoxTessellation.box(pose, consumer, box, packedLight, packedOverlay);
        }
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(tile.rotation));
        for (final var box : CentrifugeWorldArt.SPIN_BOXES) {
            MachineBoxTessellation.box(pose, consumer, box, packedLight, packedOverlay);
        }
        pose.popPose();
        pose.popPose();
    }
}
