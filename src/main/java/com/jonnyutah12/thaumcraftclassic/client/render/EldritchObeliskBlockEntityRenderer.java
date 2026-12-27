package com.jonnyutah12.thaumcraftclassic.client.render;

import com.jonnyutah12.thaumcraftclassic.render.art.EldritchShellWorldArt;
import com.jonnyutah12.thaumcraftclassic.render.art.EldritchWorldArt;
import com.jonnyutah12.thaumcraftclassic.tiles.TileEldritchObelisk;
import com.jonnyutah12.thaumcraftclassic.world.outerlands.OuterLands;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/**
 * The eldritch obelisk's column renderer (TC-M7-01-r9 / t_4b74e109): the
 * 535-line {@code TileEldritchObeliskRenderer} the original registered on
 * {@code TileEldritchObelisk} ({@code ClientProxy.java:483}). Variant 1 of
 * blockEldritch ships the air blockstate by design (TC-M7-01-r4), so this BER
 * is the obelisk's whole look: four tunnel planes around the column, four
 * {@code obelisk_side} quads, and the cap OBJ drawn twice (bottom and top),
 * all riding the bob {@code sin((playerTicks + partialTick) / 10) * 0.1 +
 * 0.1} at {@code y + 1 + bob} (ObeliskRenderer.java:45-47).
 *
 * <p><b>The tunnel reduction.</b> The original's four {@code drawPlane*}
 * functions stack 16 GL-texgen parallax layers per face (tunnel.png alpha,
 * particlefield.png additive {@code glBlendFunc(1,1)}, per-layer random
 * tints, a wall-clock texture scroll). The port reduces each face to the two
 * published sheets drawn as flat full-bright quads at the original's plane
 * positions (offsets 0.01/0.99, spanning {@code y+1+bob..y+4+bob}) — the
 * mirror portal's reduction, BD-58 class, exactly the reduction
 * {@code EldritchLockBlockEntityRenderer} shipped for the lock's identical
 * {@code drawPlane*} code in r7b. Beyond the original's 512 {@code inrange}
 * gate (the same {@code func_70092_e} squared-distance call, :44) every face
 * collapses to the original's else-branch: one grey {@code particlefield32}
 * quad — the obelisk's else-branch alpha is 1.0 (the lock's was 180), so the
 * tint here is grey 128 at full alpha.</p>
 *
 * <p><b>The light.</b> The original set the lightmap unit from the cell five
 * above the tile ({@code :65}: {@code y + 5}) for the lit pass (sides + caps;
 * the planes drew with lighting off). The port samples
 * {@code getMaxLocalRawBrightness} at {@code y + 5} and packs it into both
 * channels (the {@code JarCrystalWorldRenderers} pack(channel, channel)
 * precedent — 1.21.1 has no live lightmap unit).</p>
 *
 * <p><b>The outer swap.</b> {@code dimensionId == Config.dimensionOuterId}
 * swaps {@code obelisk_side}/{@code obelisk_cap} to their {@code _2} sheets
 * ({@code :69-72}) via {@link OuterLands#isOuterLands(Level)}.</p>
 */
@OnlyIn(Dist.CLIENT)
public final class EldritchObeliskBlockEntityRenderer implements BlockEntityRenderer<TileEldritchObelisk> {

    public EldritchObeliskBlockEntityRenderer(final BlockEntityRendererProvider.Context context) {
        // The plan reads the tile every frame; the context is unused.
    }

    @Override
    public void render(final TileEldritchObelisk tile, final float partialTick, final PoseStack pose,
            final MultiBufferSource buffers, final int packedLight, final int packedOverlay) {
        final var player = Minecraft.getInstance().player;
        // The original's animation clock (:46): the client player's
        // ticksExisted + partialTick.
        final float clock = player == null ? 0.0F : player.tickCount + partialTick;
        final float bob = EldritchShellWorldArt.obeliskBob(clock);
        // The original's inrange gate (:44): squared player distance < 512.
        final boolean inrange = player != null && player.distanceToSqr(
                tile.getBlockPos().getX() + 0.5, tile.getBlockPos().getY() + 0.5,
                tile.getBlockPos().getZ() + 0.5) < EldritchWorldArt.INRANGE_DISTANCE_SQ;
        final float columnBase = EldritchShellWorldArt.OBELISK_COLUMN_BASE_Y + bob;

        // Pass 1 — the four tunnel planes (original: lighting off, cull off).
        renderColumnPlanes(inrange, columnBase, pose, buffers);

        // Pass 2 — sides + caps, lit from the cell five above the tile.
        final Level level = tile.getLevel();
        int light = packedLight;
        if (level != null) {
            final int raw = level.getMaxLocalRawBrightness(
                    tile.getBlockPos().above(EldritchShellWorldArt.OBELISK_LIGHT_SAMPLE_Y));
            light = LightTexture.pack(raw, raw);
        }
        final boolean outer = level != null && OuterLands.isOuterLands(level);

        pose.pushPose();
        pose.translate(0.5, columnBase, 0.5);
        final VertexConsumer side = buffers.getBuffer(RenderType.entityTranslucent(
                outer ? EldritchShellWorldArt.SIDE_OUTER_TEXTURE : EldritchShellWorldArt.SIDE_TEXTURE));
        for (int a = 0; a < EldritchShellWorldArt.OBELISK_SIDES; a++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(a * 90.0F));
            pose.translate(0.0F, 0.0F, EldritchShellWorldArt.OBELISK_SIDE_STANDOFF);
            sideQuad(side, pose, light, packedOverlay);
            pose.popPose();
        }
        pose.popPose();

        final ResourceLocation capTex =
                outer ? EldritchShellWorldArt.CAP_OUTER_TEXTURE : EldritchShellWorldArt.CAP_TEXTURE;
        final VertexConsumer cap = buffers.getBuffer(RenderType.entityTranslucent(capTex));
        // The lower cap (:88-93): y + 1 + bob, glRotated(90, 1, 0, 0).
        pose.pushPose();
        pose.translate(0.5, columnBase, 0.5);
        pose.mulPose(Axis.XP.rotationDegrees(EldritchShellWorldArt.OBELISK_LOWER_CAP_TILT_DEGREES));
        triangles(cap, pose, EldritchShellWorldArt.CAP_TRIANGLES, light, packedOverlay);
        pose.popPose();
        // The top cap (:94-98): y + 4 + bob, glRotated(90, -1, 0, 0).
        pose.pushPose();
        pose.translate(0.5, EldritchShellWorldArt.OBELISK_TOP_CAP_Y + bob, 0.5);
        pose.mulPose(Axis.XP.rotationDegrees(EldritchShellWorldArt.CAP_TILT_DEGREES));
        triangles(cap, pose, EldritchShellWorldArt.CAP_TRIANGLES, light, packedOverlay);
        pose.popPose();
    }

    /**
     * The four column planes ({@code :50-53}: ZNeg, ZPos, XNeg, XPos at
     * {@code y + 1 + bob}, height 3). In range: the tunnel sheet alpha-blends
     * under the additive particlefield sheet, both full-bright, visible from
     * both sides (the original's {@code glDisable(GL_CULL_FACE)}). Out of
     * range: the original's else-branch — one grey particlefield32 quad.
     */
    private void renderColumnPlanes(final boolean inrange, final float y0, final PoseStack pose,
            final MultiBufferSource buffers) {
        final float neg = EldritchShellWorldArt.OBELISK_PLANE_NEG_OFFSET;
        final float pos = EldritchShellWorldArt.OBELISK_PLANE_POS_OFFSET;
        final float top = y0 + EldritchShellWorldArt.OBELISK_PLANE_HEIGHT;
        drawPlane(pose, buffers, inrange, Direction.AXIS_Z, neg, 0.0F, 1.0F, y0, top);
        drawPlane(pose, buffers, inrange, Direction.AXIS_Z, pos, 0.0F, 1.0F, y0, top);
        drawPlane(pose, buffers, inrange, Direction.AXIS_X, neg, 0.0F, 1.0F, y0, top);
        drawPlane(pose, buffers, inrange, Direction.AXIS_X, pos, 0.0F, 1.0F, y0, top);
    }

    /** Local stand-in for the axis choice (keeps the helper signature short). */
    private enum Direction { AXIS_X, AXIS_Z }

    private void drawPlane(final PoseStack pose, final MultiBufferSource buffers, final boolean inrange,
            final Direction axis, final float along, final float acrossLo, final float acrossHi,
            final float yLo, final float yHi) {
        final float x0 = axis == Direction.AXIS_Z ? acrossLo : along;
        final float x1 = axis == Direction.AXIS_Z ? acrossHi : along;
        final float z0 = axis == Direction.AXIS_Z ? along : acrossLo;
        final float z1 = axis == Direction.AXIS_Z ? along : acrossHi;
        pose.pushPose();
        if (!inrange) {
            // The original's else-branch (:183-196 etc.): one particlefield32
            // quad, grey 0.5, alpha 1.0, lighting off (full-bright).
            final VertexConsumer far =
                    buffers.getBuffer(RenderType.entityTranslucent(EldritchWorldArt.PARTICLE_FIELD32_TEXTURE));
            quadDoubleSided(pose, far, x0, yLo, z0, x1, yHi, z1, axis,
                    LightTexture.FULL_BRIGHT, EldritchShellWorldArt.OBELISK_FIELD32_TINT,
                    EldritchShellWorldArt.OBELISK_FIELD32_TINT, EldritchShellWorldArt.OBELISK_FIELD32_TINT,
                    EldritchShellWorldArt.OBELISK_FIELD32_ALPHA);
            pose.popPose();
            return;
        }
        final VertexConsumer tunnel =
                buffers.getBuffer(RenderType.entityTranslucent(EldritchWorldArt.TUNNEL_TEXTURE));
        quadDoubleSided(pose, tunnel, x0, yLo, z0, x1, yHi, z1, axis,
                LightTexture.FULL_BRIGHT, 255, 255, 255, 255);
        final VertexConsumer field = buffers.getBuffer(EldritchRenderTypes.particleFieldAdditive());
        quadAdditive(pose, field, x0, yLo, z0, x1, yHi, z1, axis);
        pose.popPose();
    }

    /**
     * The column side quad ({@code renderSide(3)}: {@code :519-534}): x
     * -0.5..0.5, y 0..h, z 0, uv (0..1, 0..1), blend 770/771, lit. Emitted in
     * the rotated frame with the outward normal (0, 0, -1) — the original's
     * winding ({@code (-0.5,h), (0.5,h), (0.5,0), (-0.5,0)}) faces -Z, which
     * the per-side Y rotations carry to the column's outside.
     */
    private void sideQuad(final VertexConsumer consumer, final PoseStack pose,
            final int light, final int overlay) {
        final float w = EldritchShellWorldArt.OBELISK_SIDE_HALF_WIDTH;
        final float h = EldritchShellWorldArt.OBELISK_PLANE_HEIGHT;
        final PoseStack.Pose p = pose.last();
        vertex(consumer, p, -w, h, 0.0F, 0.0F, 1.0F, light, overlay);
        vertex(consumer, p, w, h, 0.0F, 1.0F, 1.0F, light, overlay);
        vertex(consumer, p, w, 0.0F, 0.0F, 1.0F, 0.0F, light, overlay);
        vertex(consumer, p, -w, 0.0F, 0.0F, 0.0F, 0.0F, light, overlay);
    }

    /** One baked triangle (the CrystalizerBlockEntityRenderer helper shape). */
    private void triangles(final VertexConsumer consumer, final PoseStack pose,
            final float[] tris, final int light, final int overlay) {
        for (int tri = 0; tri < tris.length; tri += EldritchShellWorldArt.FLOATS_PER_TRIANGLE) {
            final float x0 = tris[tri], y0 = tris[tri + 1], z0 = tris[tri + 2];
            final float x1 = tris[tri + 5], y1 = tris[tri + 6], z1 = tris[tri + 7];
            final float x2 = tris[tri + 10], y2 = tris[tri + 11], z2 = tris[tri + 12];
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
            vertexN(consumer, p, x0, y0, z0, tris[tri + 3], tris[tri + 4], nx, ny, nz, light, overlay);
            vertexN(consumer, p, x1, y1, z1, tris[tri + 8], tris[tri + 9], nx, ny, nz, light, overlay);
            vertexN(consumer, p, x2, y2, z2, tris[tri + 13], tris[tri + 14], nx, ny, nz, light, overlay);
        }
    }

    // ------------------------------------------------------------- quad math

    /**
     * One axis-aligned quad, emitted twice (forward + reversed winding) — the
     * r7b lock window's answer to the original's {@code glDisable(GL_CULL_FACE)}
     * around the {@code drawPlane*} block.
     */
    private void quadDoubleSided(final PoseStack pose, final VertexConsumer consumer,
            final float x0, final float y0, final float z0, final float x1, final float y1, final float z1,
            final Direction axis, final int light, final int r, final int g, final int b, final int a) {
        final float[][] corners = {{x0, y0, z0}, {x1, y0, z1}, {x1, y1, z1}, {x0, y1, z0}};
        final float[] us = {0.0F, 1.0F, 1.0F, 0.0F};
        final float[] vs = {1.0F, 1.0F, 0.0F, 0.0F};
        final org.joml.Matrix4f matrix = pose.last().pose();
        final float[] n = axis == Direction.AXIS_Z ? new float[] {0, 0, 1} : new float[] {1, 0, 0};
        for (int side = 0; side < 2; side++) {
            for (int corner = 0; corner < 4; corner++) {
                final int at = side == 1 ? 3 - corner : corner;
                final float[] c = corners[at];
                consumer.addVertex(matrix, c[0], c[1], c[2])
                        .setUv(us[corner], vs[corner])
                        .setColor(r, g, b, a)
                        .setLight(light)
                        .setOverlay(OverlayTexture.NO_OVERLAY)
                        .setNormal(pose.last(),
                                side == 1 ? -n[0] : n[0], side == 1 ? -n[1] : n[1], side == 1 ? -n[2] : n[2]);
            }
        }
    }

    /** The additive particlefield quad (POSITION_COLOR_TEX_LIGHTMAP format). */
    private void quadAdditive(final PoseStack pose, final VertexConsumer consumer,
            final float x0, final float y0, final float z0, final float x1, final float y1, final float z1,
            final Direction axis) {
        final float[][] corners = {{x0, y0, z0}, {x1, y0, z1}, {x1, y1, z1}, {x0, y1, z0}};
        final float[] us = {0.0F, 1.0F, 1.0F, 0.0F};
        final float[] vs = {1.0F, 1.0F, 0.0F, 0.0F};
        final org.joml.Matrix4f matrix = pose.last().pose();
        for (int side = 0; side < 2; side++) {
            for (int corner = 0; corner < 4; corner++) {
                final int at = side == 1 ? 3 - corner : corner;
                final float[] c = corners[at];
                consumer.addVertex(matrix, c[0], c[1], c[2])
                        .setColor(255, 255, 255, 255)
                        .setUv(us[corner], vs[corner])
                        .setLight(LightTexture.FULL_BRIGHT);
            }
        }
    }

    private static void vertex(final VertexConsumer consumer, final PoseStack.Pose pose,
            final float x, final float y, final float z, final float u, final float v,
            final int light, final int overlay) {
        consumer.addVertex(pose, x, y, z)
                .setUv(u, v)
                .setColor(255, 255, 255, 255)
                .setLight(light)
                .setOverlay(overlay)
                .setNormal(pose, 0.0F, 0.0F, -1.0F);
    }

    private static void vertexN(final VertexConsumer consumer, final PoseStack.Pose pose,
            final float x, final float y, final float z, final float u, final float v,
            final float nx, final float ny, final float nz, final int light, final int overlay) {
        consumer.addVertex(pose, x, y, z)
                .setUv(u, v)
                .setColor(255, 255, 255, 255)
                .setLight(light)
                .setOverlay(overlay)
                .setNormal(pose, nx, ny, nz);
    }

    /** The original's render box: the cell inflated to y+5 ({@code TileEldritchObelisk.java:24-28}). */
    @Override
    public AABB getRenderBoundingBox(final TileEldritchObelisk tile) {
        final var p = tile.getBlockPos();
        return new AABB(p.getX(), p.getY(), p.getZ(),
                p.getX() + 1.0, p.getY() + EldritchShellWorldArt.OBELISK_RENDER_HEIGHT, p.getZ() + 1.0);
    }
}
