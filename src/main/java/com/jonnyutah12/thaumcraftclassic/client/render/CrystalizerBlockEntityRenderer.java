package com.jonnyutah12.thaumcraftclassic.client.render;

import com.jonnyutah12.thaumcraftclassic.client.fx.TcEffects;
import com.jonnyutah12.thaumcraftclassic.client.fx.TcFxPlans;
import com.jonnyutah12.thaumcraftclassic.render.art.CrystalizerWorldArt;
import com.jonnyutah12.thaumcraftclassic.tiles.TileEssentiaCrystalizer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/**
 * The essentia crystallizer's {@code BlockEntityRenderer} (TC-M7-01-r7 /
 * t_b53c8766 — the spinning-crystal-emitter draw the machine card deferred
 * here).
 *
 * <p>The original {@code TileEssentiaCrystalizerRenderer} (:30-57) drew the
 * {@code crystalizer.obj} housing whole over {@code crystalizer.png}, then
 * four copies of the {@code vis_relay.obj} {@code Crystal} part over
 * {@code vis_relay.png}: each quarter-turn about the model Z, offset
 * {@code (0.34, 0, 1.2125)} at scale 0.75, spun by {@code spin + spinInc *
 * partialTick} about Z, tinted by the tile's lerped aspect colour and pulsed
 * through the lightmap unit. The port replays that stack over
 * {@link CrystalizerWorldArt}'s baked triangle lists; the glow pulse rides
 * the vertex colour instead of the lightmap (the art class records the
 * translation), and the clock is the level's game time plus the partial tick
 * where the original read the render-view entity's age.</p>
 *
 * <p>The vent burst is the tile's own client branch (the original drew one
 * vent mote per client tick while {@code venting} ran,
 * TileEssentiaCrystalizer.java:279-299). The tile keeps the countdown; this
 * renderer — the only per-frame driver 1.21.1 offers (the focal-manipulator
 * precedent, gated to the original's 20 Hz cadence) — spawns the mote through
 * {@link TcFxPlans#vent} (the {@code FXVent} port) with the geometry from
 * {@link CrystalizerWorldArt#ventGeometry}.</p>
 */
@OnlyIn(Dist.CLIENT)
public final class CrystalizerBlockEntityRenderer implements BlockEntityRenderer<TileEssentiaCrystalizer> {

    /** The original's tick period: the client branch ran once per game tick. */
    private static final long TICK_INTERVAL_MS = 50L;

    /** The {@code FXVent} ctor's setHeading spread literal (FXVent.java:35 → setHeading(..., 0.125F, 5.0F)). */
    private static final double VENT_SPREAD = 5.0;

    private long lastTickMs = 0L;

    public CrystalizerBlockEntityRenderer(final BlockEntityRendererProvider.Context context) {
        // The plan reads the tile every frame; the context is unused.
    }

    @Override
    public void render(final TileEssentiaCrystalizer tile, final float partialTick, final PoseStack pose,
            final MultiBufferSource buffers, final int packedLight, final int packedOverlay) {
        final long now = System.currentTimeMillis();
        boolean ventThisTick = false;
        if (now - lastTickMs >= TICK_INTERVAL_MS) {
            lastTickMs = now;
            // The original decrements and draws in the same tick: capture the
            // pre-decrement state, tick, then spawn when the counter was live.
            ventThisTick = tile.venting > 0;
            tile.clientTick();
        }
        if (ventThisTick) {
            spawnVent(tile);
        }
        final Level level = tile.getLevel();
        final float ticks = (level == null ? 0.0F : (float) level.getGameTime()) + partialTick;

        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        final double[] rot = CrystalizerWorldArt.orientationRotation(tile.facing);
        if (rot[3] != 0.0) {
            pose.mulPose(Axis.of(new org.joml.Vector3f((float) rot[0], (float) rot[1], (float) rot[2]))
                    .rotationDegrees((float) rot[3]));
        }
        pose.translate(0.0F, 0.0F, (float) CrystalizerWorldArt.HOUSING_AXIS_SHIFT);

        final VertexConsumer housing =
                buffers.getBuffer(RenderType.entityCutout(CrystalizerWorldArt.HOUSING_TEXTURE));
        for (int tri = 0; tri < CrystalizerWorldArt.HOUSING_TRIANGLES.length;
                tri += CrystalizerWorldArt.FLOATS_PER_TRIANGLE) {
            triangle(housing, pose, CrystalizerWorldArt.HOUSING_TRIANGLES, tri,
                    255, 255, 255, packedLight);
        }

        final VertexConsumer crystal =
                buffers.getBuffer(RenderType.entityTranslucent(CrystalizerWorldArt.CRYSTAL_TEXTURE));
        for (int q = 0; q < 4; q++) {
            pose.pushPose();
            pose.scale(CrystalizerWorldArt.CRYSTAL_SCALE, CrystalizerWorldArt.CRYSTAL_SCALE,
                    CrystalizerWorldArt.CRYSTAL_SCALE);
            final float glow = CrystalizerWorldArt.glow(ticks, q);
            final int r = Mth.clamp((int) (tile.cr * glow * 255.0F), 0, 255);
            final int g = Mth.clamp((int) (tile.cg * glow * 255.0F), 0, 255);
            final int b = Mth.clamp((int) (tile.cb * glow * 255.0F), 0, 255);
            pose.mulPose(Axis.ZP.rotationDegrees(90.0F * q));
            pose.translate(CrystalizerWorldArt.CRYSTAL_OFFSET_X, 0.0F, CrystalizerWorldArt.CRYSTAL_OFFSET_Z);
            pose.mulPose(Axis.ZP.rotationDegrees(tile.spin + tile.spinInc * partialTick));
            for (int tri = 0; tri < CrystalizerWorldArt.CRYSTAL_TRIANGLES.length;
                    tri += CrystalizerWorldArt.FLOATS_PER_TRIANGLE) {
                triangle(crystal, pose, CrystalizerWorldArt.CRYSTAL_TRIANGLES, tri, r, g, b, packedLight);
            }
            pose.popPose();
        }
        pose.popPose();
    }

    /**
     * The original's per-tick vent mote (TileEssentiaCrystalizer.java:
     * 279-299): the cell centre jittered ±0.1 per axis, half a block toward
     * the face opposite the input, thrown along that opposite axis at 1/4
     * with a ±0.1 jitter — white, through the {@code FXVent} port.
     */
    private void spawnVent(final TileEssentiaCrystalizer tile) {
        final Level level = tile.getLevel();
        if (level == null) {
            return;
        }
        final RandomSource rand = level.getRandom();
        final double[] g = CrystalizerWorldArt.ventGeometry(
                tile.getBlockPos().getX() + 0.5, tile.getBlockPos().getY() + 0.5,
                tile.getBlockPos().getZ() + 0.5, tile.facing,
                CrystalizerWorldArt.ventJitter(rand.nextFloat()),
                CrystalizerWorldArt.ventJitter(rand.nextFloat()),
                CrystalizerWorldArt.ventJitter(rand.nextFloat()),
                CrystalizerWorldArt.ventJitter(rand.nextFloat()),
                CrystalizerWorldArt.ventJitter(rand.nextFloat()),
                CrystalizerWorldArt.ventJitter(rand.nextFloat()));
        TcEffects.spawn(level, TcFxPlans.vent(g[0], g[1], g[2], g[3], g[4], g[5],
                VENT_SPREAD, rand));
    }

    /**
     * One baked triangle: nine floats (three vertices of {@code x, y, z, u,
     * v}) at the given tint and lightmap, with the flat face normal from the
     * vertex cross product (the OBJ shells are flat-shaded quads/tris).
     */
    private static void triangle(final VertexConsumer consumer, final PoseStack pose,
            final float[] tris, final int at,
            final int r, final int g, final int b, final int light) {
        final float x0 = tris[at], y0 = tris[at + 1], z0 = tris[at + 2];
        final float x1 = tris[at + 5], y1 = tris[at + 6], z1 = tris[at + 7];
        final float x2 = tris[at + 10], y2 = tris[at + 11], z2 = tris[at + 12];
        // Cross product of the two edge vectors, normalized — the flat normal.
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
        vertex(consumer, p, x0, y0, z0, tris[at + 3], tris[at + 4], nx, ny, nz, r, g, b, light);
        vertex(consumer, p, x1, y1, z1, tris[at + 8], tris[at + 9], nx, ny, nz, r, g, b, light);
        vertex(consumer, p, x2, y2, z2, tris[at + 13], tris[at + 14], nx, ny, nz, r, g, b, light);
    }

    private static void vertex(final VertexConsumer consumer, final PoseStack.Pose pose,
            final float x, final float y, final float z, final float u, final float v,
            final float nx, final float ny, final float nz,
            final int r, final int g, final int b, final int light) {
        consumer.addVertex(pose, x, y, z)
                .setUv(u, v)
                .setColor(r, g, b, 255)
                .setLight(light)
                .setOverlay(0)
                .setNormal(pose, nx, ny, nz);
    }
}