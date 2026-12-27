package com.jonnyutah12.thaumcraftclassic.client.render;

import com.jonnyutah12.thaumcraftclassic.render.art.BellowsWorldArt;
import com.jonnyutah12.thaumcraftclassic.tiles.TileBellows;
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
 * The arcane bellows' {@code BlockEntityRenderer} (TC-M7-01-r7 / t_b53c8766 —
 * the inflating-bag draw the machine card deferred here).
 *
 * <p>The original {@code TileBellowsRenderer} (:36-77) bound
 * {@code textures/models/bellows.png}, applied the orientation transform,
 * then drew the bag squeezed by {@code (inflation + 0.1) / 2} and the planks
 * spread by {@code tscale = 0.125 + inflation * 0.875}, with the middle plank
 * and nozzle at their fixed pivots. The port replays that stack verbatim over
 * {@link BellowsWorldArt}'s baked boxes (the item-frame branch has no BER
 * counterpart — the art class records it). The original enabled GL blending
 * for the draw; the port uses the cutout entity type like every other direct
 * machine sheet here (the texture is opaque, the blend was a no-op).</p>
 *
 * <p>The inflation state is the tile's own {@code clientTick()} (the
 * original's client branch); this renderer drives it per frame, gated to the
 * original's 20 Hz tick cadence (the focal-manipulator precedent).</p>
 */
@OnlyIn(Dist.CLIENT)
public final class BellowsBlockEntityRenderer implements BlockEntityRenderer<TileBellows> {

    /** The original's tick period: the client branch ran once per game tick. */
    private static final long TICK_INTERVAL_MS = 50L;

    private long lastTickMs = 0L;

    public BellowsBlockEntityRenderer(final BlockEntityRendererProvider.Context context) {
        // The plan reads the tile every frame; the context is unused.
    }

    @Override
    public void render(final TileBellows tile, final float partialTick, final PoseStack pose,
            final MultiBufferSource buffers, final int packedLight, final int packedOverlay) {
        final long now = System.currentTimeMillis();
        if (now - lastTickMs >= TICK_INTERVAL_MS) {
            lastTickMs = now;
            tile.clientTick();
        }
        final VertexConsumer consumer =
                buffers.getBuffer(RenderType.entityCutout(BellowsWorldArt.BELLOWS_TEXTURE));
        pose.pushPose();
        // The original's translateFromOrientation origin (:21) — the BER space
        // is already block-relative, so (x+0.5, y-0.5, z+0.5) is (0.5, -0.5, 0.5).
        pose.translate(0.5F, -0.5F, 0.5F);
        final double[] t = BellowsWorldArt.orientationTransform(tile.orientation);
        pose.translate((float) t[0], (float) t[1], (float) t[2]);
        if (t[6] != 0.0) {
            pose.mulPose(Axis.of(new org.joml.Vector3f((float) t[3], (float) t[4], (float) t[5]))
                    .rotationDegrees((float) t[6]));
        }
        pose.translate(0.0F, 1.0F, 0.0F);

        final float inflation = tile.inflation;
        final float tscale = BellowsWorldArt.plankSpan(inflation);

        // The bag (:54-59): outer squeeze, pivot overridden to (0, 0.5, 0).
        pose.pushPose();
        pose.scale(0.5F, BellowsWorldArt.bagYScale(inflation), 0.5F);
        MachineBoxTessellation.part(pose, consumer,
                new com.jonnyutah12.thaumcraftclassic.render.art.LegacyBoxArt.Part(
                        BellowsWorldArt.BAG.box(), BellowsWorldArt.BAG_RENDER_PIVOT),
                packedLight, packedOverlay);
        pose.popPose();

        // The top plank (:61-63) and bottom plank (:64-69) — each translate
        // pair nets back to the base origin, replayed in order.
        pose.translate(0.0F, -tscale / 2.0F + 0.5F, 0.0F);
        MachineBoxTessellation.part(pose, consumer, BellowsWorldArt.TOP_PLANK, packedLight, packedOverlay);
        pose.translate(0.0F, tscale / 2.0F - 0.5F, 0.0F);

        pose.translate(0.0F, tscale / 2.0F - 0.5F, 0.0F);
        MachineBoxTessellation.part(pose, consumer, BellowsWorldArt.BOTTOM_PLANK, packedLight, packedOverlay);
        pose.translate(0.0F, -tscale / 2.0F + 0.5F, 0.0F);

        // model.render(): middle plank + nozzle at their fixed pivots (:70).
        MachineBoxTessellation.part(pose, consumer, BellowsWorldArt.MIDDLE_PLANK, packedLight, packedOverlay);
        MachineBoxTessellation.part(pose, consumer, BellowsWorldArt.NOZZLE, packedLight, packedOverlay);
        pose.popPose();
    }
}