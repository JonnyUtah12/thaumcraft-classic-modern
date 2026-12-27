package com.jonnyutah12.thaumcraftclassic.client.render;

import com.jonnyutah12.thaumcraftclassic.render.art.EldritchWorldArt;
import com.jonnyutah12.thaumcraftclassic.tiles.TileEldritchNothing;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.joml.Matrix4f;

/**
 * The eldritch nothing shell's world renderer (TC-M7-01-r7b / t_990609a0 —
 * the tile-driven art BD-62 deferred; the block ships an air blockstate, so
 * this is the shell's only look). Per {@code TileEldritchNothingRenderer}:
 * every face whose neighbour is not opaque gets the tunnel window — the
 * tunnel sheet alpha-blended under the additive particlefield sheet, both
 * full-bright — and beyond the original's 512-block {@code inrange} gate the
 * face collapses to a single grey {@code particlefield32} quad.
 *
 * <p><b>The reduction.</b> The original drew 16 GL-texgen parallax layers per
 * face (tunnel at alpha 0.1 and 8x texgen tiling, particlefield additive at
 * 2x, then 14 tunnel layers with per-layer random tints and a
 * {@code System.currentTimeMillis} scroll). The port draws the two published
 * sheets once per face at the original's plane position — the mirror portal's
 * reduction, BD-58 class: the parallax scroll, the per-layer random tints and
 * the texgen tiling are the recorded deltas (direct-path sheets clamp, so the
 * texgen tiling has no render-type equivalent).</p>
 *
 * <p><b>The deferral phrase.</b> BD-62's r4 text calls this "the shell's
 * 5-cell render box + meta-0 sparkle trail". The original's render box is the
 * cell itself ({@code TileEldritchNothing.java:14-17}) and the "sparkle" is
 * the additive particlefield layer on the exposed (meta 1) shell — the port
 * implements the original and records the phrase as imprecise.</p>
 */
@OnlyIn(Dist.CLIENT)
public final class EldritchNothingBlockEntityRenderer implements BlockEntityRenderer<TileEldritchNothing> {

    public EldritchNothingBlockEntityRenderer(final BlockEntityRendererProvider.Context context) {
        // The plan reads the world every frame; the context is unused.
    }

    @Override
    public void render(final TileEldritchNothing tile, final float partialTick, final PoseStack pose,
            final MultiBufferSource buffers, final int packedLight, final int packedOverlay) {
        if (tile.getLevel() == null) {
            return;
        }
        // The original's inrange gate: the player's distance squared < 512
        // (TileEldritchNothingRenderer.java:31).
        final var player = Minecraft.getInstance().player;
        final boolean inrange = player != null && player.distanceToSqr(
                tile.getBlockPos().getX() + 0.5, tile.getBlockPos().getY() + 0.5,
                tile.getBlockPos().getZ() + 0.5) < EldritchWorldArt.INRANGE_DISTANCE_SQ;
        for (final Direction direction : Direction.values()) {
            final var neighbourPos = tile.getBlockPos().relative(direction);
            final BlockState neighbour = tile.getLevel().getBlockState(neighbourPos);
            // The original's per-face gate: !isOpaqueCube on the neighbour
            // (TileEldritchNothingRenderer.java:32-55); isSolidRender is the
            // 1.21.1 answer the lane already uses for that check.
            if (neighbour.isSolidRender(tile.getLevel(), neighbourPos)) {
                continue;
            }
            drawFace(pose, buffers, direction, inrange);
        }
    }

    /**
     * One exposed face: the plane sits on the boundary shared with the
     * non-opaque neighbour (the original's 0.0/1.0 offsets), spanning the
     * cell's 1x1 footprint, single-sided toward the neighbour as the
     * original's winding was.
     */
    private void drawFace(final PoseStack pose, final MultiBufferSource buffers,
            final Direction direction, final boolean inrange) {
        final float p = EldritchWorldArt.shellPlaneCoordinate(direction);
        final float[][] corners = corners(direction);
        final Matrix4f matrix = pose.last().pose();
        if (!inrange) {
            // The far-view stand-in: one particlefield32 quad, grey 0.5,
            // alpha 180 (the original's else-branch).
            final VertexConsumer consumer =
                    buffers.getBuffer(RenderType.entityTranslucentCull(EldritchWorldArt.PARTICLE_FIELD32_TEXTURE));
            emitNewEntity(consumer, matrix, pose, corners, direction,
                    0.0F, 0.0F, 1.0F, 1.0F, LightTexture.FULL_BRIGHT,
                    EldritchWorldArt.FIELD32_TINT, EldritchWorldArt.FIELD32_TINT,
                    EldritchWorldArt.FIELD32_TINT, EldritchWorldArt.FIELD32_ALPHA);
            return;
        }
        final VertexConsumer tunnel =
                buffers.getBuffer(RenderType.entityTranslucentCull(EldritchWorldArt.TUNNEL_TEXTURE));
        emitNewEntity(tunnel, matrix, pose, corners, direction,
                0.0F, 0.0F, 1.0F, 1.0F, LightTexture.FULL_BRIGHT, 255, 255, 255, 255);
        final VertexConsumer field = buffers.getBuffer(EldritchRenderTypes.particleFieldAdditive());
        emitAdditive(field, matrix, corners);
    }

    /** The four corners of the cell face on {@code direction}'s boundary. */
    private static float[][] corners(final Direction direction) {
        return switch (direction) {
            case DOWN -> new float[][] {{0, 0, 1}, {1, 0, 1}, {1, 0, 0}, {0, 0, 0}};
            case UP -> new float[][] {{0, 1, 0}, {1, 1, 0}, {1, 1, 1}, {0, 1, 1}};
            case NORTH -> new float[][] {{1, 0, 0}, {0, 0, 0}, {0, 1, 0}, {1, 1, 0}};
            case SOUTH -> new float[][] {{0, 0, 1}, {1, 0, 1}, {1, 1, 1}, {0, 1, 1}};
            case WEST -> new float[][] {{0, 0, 1}, {0, 0, 0}, {0, 1, 0}, {0, 1, 1}};
            case EAST -> new float[][] {{1, 0, 0}, {1, 0, 1}, {1, 1, 1}, {1, 1, 0}};
        };
    }

    private static void emitNewEntity(final VertexConsumer consumer, final Matrix4f matrix,
            final PoseStack pose, final float[][] corners, final Direction normal,
            final float u0, final float v0, final float u1, final float v1,
            final int light, final int r, final int g, final int b, final int a) {
        final float[] us = {u0, u1, u1, u0};
        final float[] vs = {v1, v1, v0, v0};
        for (int corner = 0; corner < 4; corner++) {
            final float[] c = corners[corner];
            consumer.addVertex(matrix, c[0], c[1], c[2])
                    .setUv(us[corner], vs[corner])
                    .setColor(r, g, b, a)
                    .setLight(light)
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setNormal(pose.last(), normal.getStepX(), normal.getStepY(), normal.getStepZ());
        }
    }

    private static void emitAdditive(final VertexConsumer consumer, final Matrix4f matrix,
            final float[][] corners) {
        final float[] us = {0.0F, 1.0F, 1.0F, 0.0F};
        final float[] vs = {1.0F, 1.0F, 0.0F, 0.0F};
        for (int corner = 0; corner < 4; corner++) {
            final float[] c = corners[corner];
            consumer.addVertex(matrix, c[0], c[1], c[2])
                    .setColor(255, 255, 255, 255)
                    .setUv(us[corner], vs[corner])
                    .setLight(LightTexture.FULL_BRIGHT);
        }
    }
}
