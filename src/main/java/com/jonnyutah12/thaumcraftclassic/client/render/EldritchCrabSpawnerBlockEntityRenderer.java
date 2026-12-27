package com.jonnyutah12.thaumcraftclassic.client.render;

import com.jonnyutah12.thaumcraftclassic.render.art.EldritchShellWorldArt;
import com.jonnyutah12.thaumcraftclassic.tiles.TileEldritchCrabSpawner;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.joml.Vector3f;

/**
 * The Crusted Opening's vent shell (TC-M7-01-r9 / t_4b74e109): the
 * {@code TileEldritchCrabSpawnerRenderer} the original registered on
 * {@code TileEldritchCrabSpawner} ({@code ClientProxy.java:482}). Variant 9's
 * static crust cube is the faithful base art (TC-M7-01-r4); this BER adds the
 * {@code crabvent.obj} shell on top, exactly as the original layered it.
 *
 * <p>The original loaded {@code crabvent.obj} and drew it whole
 * ({@code renderAll}, {@code TileEldritchCrabSpawnerRenderer.java:28}) over
 * {@code textures/models/crabvent.png}, centred in the cell and rotated by
 * the tile's {@code facing} ({@code :32-47}: DOWN +90 X, UP -90 X, NORTH
 * 180 Y, SOUTH none, WEST -90 Y, EAST +90 Y — the model's default faces
 * SOUTH). The port replays that stack over
 * {@link EldritchShellWorldArt#CRAB_VENT_TRIANGLES} on the {@code
 * entityCutout} type (the original drew with no blend). The venting smoke
 * puffs are client particles — TC-M7-02 territory, not this shell.</p>
 */
@OnlyIn(Dist.CLIENT)
public final class EldritchCrabSpawnerBlockEntityRenderer
        implements BlockEntityRenderer<TileEldritchCrabSpawner> {

    public EldritchCrabSpawnerBlockEntityRenderer(final BlockEntityRendererProvider.Context context) {
        // The plan reads the tile every frame; the context is unused.
    }

    @Override
    public void render(final TileEldritchCrabSpawner tile, final float partialTick, final PoseStack pose,
            final MultiBufferSource buffers, final int packedLight, final int packedOverlay) {
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        final float[] rot = EldritchShellWorldArt.crabVentRotationDegrees(tile.getFacing());
        if (rot[3] != 0.0F) {
            pose.mulPose(Axis.of(new Vector3f(rot[0], rot[1], rot[2])).rotationDegrees(rot[3]));
        }
        final VertexConsumer consumer =
                buffers.getBuffer(RenderType.entityCutout(EldritchShellWorldArt.CRAB_VENT_TEXTURE));
        for (int tri = 0; tri < EldritchShellWorldArt.CRAB_VENT_TRIANGLES.length;
                tri += EldritchShellWorldArt.FLOATS_PER_TRIANGLE) {
            triangle(consumer, pose, EldritchShellWorldArt.CRAB_VENT_TRIANGLES, tri,
                    packedLight, packedOverlay);
        }
        pose.popPose();
    }

    /** One baked triangle (the CrystalizerBlockEntityRenderer helper shape). */
    private static void triangle(final VertexConsumer consumer, final PoseStack pose,
            final float[] tris, final int at, final int light, final int overlay) {
        final float x0 = tris[at], y0 = tris[at + 1], z0 = tris[at + 2];
        final float x1 = tris[at + 5], y1 = tris[at + 6], z1 = tris[at + 7];
        final float x2 = tris[at + 10], y2 = tris[at + 11], z2 = tris[at + 12];
        final float e1x = x1 - x0, e1y = y1 - y0, e1z = z1 - z0;
        final float e2x = x2 - x0, e2y = y2 - y0, e2z = z2 - z0;
        float nx = e1y * e2z - e1z * e2y;
        float ny = e1z * e2x - e1x * e2z;
        float nz = e1x * e2y - e1y * e2x;
        final float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (len > 1.0E-6F) {
            nx /= len;
            ny /= len;
            nz /= len;
        }
        final PoseStack.Pose p = pose.last();
        vertex(consumer, p, x0, y0, z0, tris[at + 3], tris[at + 4], nx, ny, nz, light, overlay);
        vertex(consumer, p, x1, y1, z1, tris[at + 8], tris[at + 9], nx, ny, nz, light, overlay);
        vertex(consumer, p, x2, y2, z2, tris[at + 13], tris[at + 14], nx, ny, nz, light, overlay);
    }

    private static void vertex(final VertexConsumer consumer, final PoseStack.Pose pose,
            final float x, final float y, final float z, final float u, final float v,
            final float nx, final float ny, final float nz, final int light, final int overlay) {
        consumer.addVertex(pose, x, y, z)
                .setUv(u, v)
                .setColor(255, 255, 255, 255)
                .setLight(light)
                .setOverlay(0)
                .setNormal(pose, nx, ny, nz);
    }

    /** The original's render box: the cell inflated 1 ({@code TileEldritchCrabSpawner.java:126-130}). */
    @Override
    public AABB getRenderBoundingBox(final TileEldritchCrabSpawner tile) {
        return new AABB(tile.getBlockPos()).inflate(EldritchShellWorldArt.CRAB_SPAWNER_RENDER_INFLATE);
    }
}
