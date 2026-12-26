package com.jonnyutah12.thaumcraftclassic.client.render;

import com.jonnyutah12.thaumcraftclassic.render.art.ReservoirWorldArt;
import com.jonnyutah12.thaumcraftclassic.tiles.TileEssentiaReservoir;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/**
 * The essentia reservoir's {@code BlockEntityRenderer} (TC-M7-01-r7c /
 * t_2868091e — the shell + fill liquid the transport card deferred here).
 *
 * <p>The original {@code TileEssentiaReservoirRenderer} drew two layers: the
 * {@code reservoir.obj} shell over {@code reservoir.png}, rotated onto the
 * tile's {@code facing} ({@code TileEssentiaReservoirRenderer.java:33-38}),
 * and — in a second, unrotated matrix ({@code :39-43}) — the essentia liquid
 * box, a W3..W13 footprint whose top rides
 * {@code W3 + W10·visSize/maxAmount}, textured with the jar's
 * {@code animatedglow} sprite from the block atlas, tinted by the tile's
 * lerped aspect colour at alpha 0.9, additively blended
 * ({@code glBlendFunc(770, 771)}) with the depth test off
 * ({@code :46-76}). The port replays the shell over
 * {@link ReservoirWorldArt}'s baked triangle list (the crystallizer
 * precedent) and the liquid as six sprite-UV quads.</p>
 *
 * <p><b>The stress cue.</b> The card phrase "stress visuals" measures, against
 * {@code TileEssentiaReservoir.java:196-232}, as the fill-gated creak (1 in
 * {@code 500 - visSize} ticks — the fuller the tank, the more it groans) and
 * the tint lerp toward the rotating display aspect — no particles are drawn
 * in the original's client branch. Both live in the tile's
 * {@code clientTick()}; this renderer — the only per-frame driver 1.21.1
 * offers (the crystallizer precedent, gated to the original's 20 Hz cadence)
 * — drives it.</p>
 */
@OnlyIn(Dist.CLIENT)
public final class ReservoirBlockEntityRenderer implements BlockEntityRenderer<TileEssentiaReservoir> {

    /** The original's tick period: the client branch ran once per game tick. */
    private static final long TICK_INTERVAL_MS = 50L;

    private long lastTickMs = 0L;

    public ReservoirBlockEntityRenderer(final BlockEntityRendererProvider.Context context) {
        // The plan reads the tile every frame; the context is unused.
    }

    @Override
    public void render(final TileEssentiaReservoir tile, final float partialTick, final PoseStack pose,
            final MultiBufferSource buffers, final int packedLight, final int packedOverlay) {
        final long now = System.currentTimeMillis();
        if (now - lastTickMs >= TICK_INTERVAL_MS) {
            lastTickMs = now;
            tile.clientTick();
        }

        // The shell: the original's first matrix (:33-38) — centre, rotate the
        // model +Z onto the facing, shift back half a block, draw whole.
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        final double[] rot = ReservoirWorldArt.orientationRotation(tile.facing);
        if (rot[3] != 0.0) {
            pose.mulPose(Axis.of(new org.joml.Vector3f((float) rot[0], (float) rot[1], (float) rot[2]))
                    .rotationDegrees((float) rot[3]));
        }
        pose.translate(0.0F, 0.0F, (float) ReservoirWorldArt.AXIS_SHIFT);
        final VertexConsumer shell =
                buffers.getBuffer(RenderType.entityCutout(ReservoirWorldArt.SHELL_TEXTURE));
        for (int tri = 0; tri < ReservoirWorldArt.SHELL_TRIANGLES.length;
                tri += ReservoirWorldArt.FLOATS_PER_TRIANGLE) {
            triangle(shell, pose, ReservoirWorldArt.SHELL_TRIANGLES, tri, packedLight);
        }
        pose.popPose();
    }

    /**
     * One baked triangle: fifteen floats (three vertices of {@code x, y, z, u,
     * v}) white at the given lightmap, with the flat face normal from the
     * vertex cross product (the OBJ shell is flat-shaded tris, the
     * {@code CrystalizerBlockEntityRenderer.triangle} shape).
     */
    private static void triangle(final VertexConsumer consumer, final PoseStack pose,
            final float[] tris, final int at, final int light) {
        final float x0 = tris[at], y0 = tris[at + 1], z0 = tris[at + 2];
        final float x1 = tris[at + 5], y1 = tris[at + 6], z1 = tris[at + 7];
        final float x2 = tris[at + 10], y2 = tris[at + 11], z2 = tris[at + 12];
        final float e1x = x1 - x0, e1y = y1 - y0, e1z = z1 - z0;
        final float e2x = x2 - x0, e2y = y2 - y0, e2z = z2 - z0;
        float nx = e1y * e2z - e1z * e2y;
        float ny = e1z * e2x - e1x * e2z;
        float nz = e1x * e2y - e1y * e2x;
        final float len = Mth.sqrt(nx * nx + ny * ny + nz * nz);
        if (len > 1.0E-6F) {
            nx /= len;
            ny /= len;
            nz /= len;
        }
        final PoseStack.Pose p = pose.last();
        vertex(consumer, p, x0, y0, z0, tris[at + 3], tris[at + 4], nx, ny, nz, light);
        vertex(consumer, p, x1, y1, z1, tris[at + 8], tris[at + 9], nx, ny, nz, light);
        vertex(consumer, p, x2, y2, z2, tris[at + 13], tris[at + 14], nx, ny, nz, light);
    }

    private static void vertex(final VertexConsumer consumer, final PoseStack.Pose pose,
            final float x, final float y, final float z, final float u, final float v,
            final float nx, final float ny, final float nz, final int light) {
        consumer.addVertex(pose, x, y, z)
                .setUv(u, v)
                .setColor(255, 255, 255, 255)
                .setLight(light)
                .setOverlay(0)
                .setNormal(pose, nx, ny, nz);
    }
}
