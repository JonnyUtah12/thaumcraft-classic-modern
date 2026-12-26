package com.jonnyutah12.thaumcraftclassic.client.render;

import com.jonnyutah12.thaumcraftclassic.render.art.LegacyBoxArt;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.core.Direction;

/**
 * The shared box tessellation for the machine BERs (TC-M7-01-r7 /
 * t_b53c8766): the {@code FocalManipulatorBlockEntityRenderer} box/quadFace
 * pair, lifted so the centrifuge, crystallizer and bellows renderers draw
 * {@link LegacyBoxArt.PartBox} geometry through one code path. Each face is
 * one quad on its own plane with the outward normal and the winding 1.21.1
 * culls correctly for; the UV mapping puts the rect's top edge (v0, the
 * 1.21.1 v=0-is-top convention) on the face's top edge.
 */
public final class MachineBoxTessellation {

    private MachineBoxTessellation() {
    }

    /** Draw one legacy box (block-unit extents, per-face UV rects) white at the given light. */
    public static void box(final PoseStack pose, final VertexConsumer consumer,
            final LegacyBoxArt.PartBox part, final int light, final int overlay) {
        final float[] f = part.from();
        final float[] t = part.to();
        quadFace(pose, consumer, part.uvSouth(), f[0], f[1], f[2], t[0], t[1], f[2],
                Direction.SOUTH, light, overlay);
        quadFace(pose, consumer, part.uvNorth(), f[0], f[1], t[2], t[0], t[1], t[2],
                Direction.NORTH, light, overlay);
        quadFace(pose, consumer, part.uvEast(), t[0], f[1], f[2], t[0], t[1], t[2],
                Direction.EAST, light, overlay);
        quadFace(pose, consumer, part.uvWest(), f[0], f[1], f[2], f[0], t[1], t[2],
                Direction.WEST, light, overlay);
        quadFace(pose, consumer, part.uvUp(), f[0], t[1], f[2], t[0], t[1], t[2],
                Direction.UP, light, overlay);
        quadFace(pose, consumer, part.uvDown(), f[0], f[1], t[2], t[0], f[1], f[2],
                Direction.DOWN, light, overlay);
    }

    /** Draw one legacy box translated by its pixel-unit rotation-point pivot. */
    public static void part(final PoseStack pose, final VertexConsumer consumer,
            final LegacyBoxArt.Part part, final int light, final int overlay) {
        pose.pushPose();
        pose.translate(part.rotationPoint()[0] / 16.0F,
                part.rotationPoint()[1] / 16.0F,
                part.rotationPoint()[2] / 16.0F);
        box(pose, consumer, part.box(), light, overlay);
        pose.popPose();
    }

    /**
     * One quad on the plane whose corners span the given extents, facing
     * {@code normal}, wound counter-clockwise seen from that side (the
     * {@code FocalManipulatorBlockEntityRenderer.quadFace} table).
     */
    public static void quadFace(final PoseStack pose, final VertexConsumer consumer,
            final float[] uv, final float x0, final float y0, final float z0,
            final float x1, final float y1, final float z1,
            final Direction normal, final int light, final int overlay) {
        final float u0 = uv[0];
        final float v0 = uv[1];
        final float u1 = uv[2];
        final float v1 = uv[3];
        final float[][] corners = switch (normal) {
            case SOUTH -> new float[][] {{x0, y0, z0}, {x1, y0, z0}, {x1, y1, z0}, {x0, y1, z0}};
            case NORTH -> new float[][] {{x1, y0, z1}, {x0, y0, z1}, {x0, y1, z1}, {x1, y1, z1}};
            case EAST -> new float[][] {{x1, y0, z0}, {x1, y0, z1}, {x1, y1, z1}, {x1, y1, z0}};
            case WEST -> new float[][] {{x0, y0, z1}, {x0, y0, z0}, {x0, y1, z0}, {x0, y1, z1}};
            case UP -> new float[][] {{x0, y1, z0}, {x1, y1, z0}, {x1, y1, z1}, {x0, y1, z1}};
            case DOWN -> new float[][] {{x0, y0, z1}, {x1, y0, z1}, {x1, y0, z0}, {x0, y0, z0}};
        };
        final float[] us = {u0, u1, u1, u0};
        final float[] vs = {v1, v1, v0, v0};
        for (int corner = 0; corner < 4; corner++) {
            final float[] c = corners[corner];
            consumer.addVertex(pose.last(), c[0], c[1], c[2])
                    .setUv(us[corner], vs[corner])
                    .setColor(255, 255, 255, 255)
                    .setLight(light)
                    .setOverlay(overlay)
                    .setNormal(pose.last(), normal.getStepX(), normal.getStepY(), normal.getStepZ());
        }
    }
}