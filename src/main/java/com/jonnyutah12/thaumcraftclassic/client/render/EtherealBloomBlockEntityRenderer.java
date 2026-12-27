package com.jonnyutah12.thaumcraftclassic.client.render;

import com.jonnyutah12.thaumcraftclassic.render.art.EtherealBloomWorldArt;
import com.jonnyutah12.thaumcraftclassic.render.art.LegacyBoxArt;
import com.jonnyutah12.thaumcraftclassic.tiles.TileEtherealBloom;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The ethereal bloom's growth art (TC-M7-01-r7d, t_8e43612a) — the port of
 * {@code TileEtherealBloomRenderer} (reference {@code :25-124}), the TER the
 * bloom tile (meta 4 of {@code blockcustomplant}) drove in the original.
 *
 * <p>One growth animation over the tile's {@code growthCounter} (the tile's
 * {@code tick()} runs on both sides, so the counter advances client-side and
 * the BER just reads it, plus the frame's partial tick): a camera-facing wisp
 * strip from the {@code nodes.png} sheet cycling 32 frames off the tile's
 * {@code counter}, a scaled crystal-capacitor cube, two rings of four leaf
 * quads and a four-quad stalk, the later stages entering as the counter
 * crosses 33 and 66. The GL states split into the three render types in
 * {@link EtherealBloomRenderTypes}; the matrix stacks are reproduced verbatim
 * (the original's {@code rotX(180)} flips and per-quad {@code rotY(90a)}), as
 * is the {@code renderQuadCenteredFromIcon} corner/UV table — with the SRG
 * names resolved (f1=maxU, f2=minV, f3=minU, f4=maxV), the leaf/stalk quads
 * carry the icon mirrored, which the {@code rotX(180)} then flips back.</p>
 *
 * <p>The block-side stand-in r3 shipped (the {@code purifier_seed} cross)
 * stays: the original's block-side {@code getIcon} answers {@code blank} for
 * meta 4 precisely because this TER is the in-world art.</p>
 */
public final class EtherealBloomBlockEntityRenderer implements BlockEntityRenderer<TileEtherealBloom> {

    /** The {@code ModelCube}: one 16^3 box at (-8,-8,-8) on a 64x32 sheet. */
    static final LegacyBoxArt.PartBox CAPACITOR_BOX = LegacyBoxArt.legacyBox(
            0, 0, -8, -8, -8, 16, 16, 16,
            EtherealBloomWorldArt.CAPACITOR_TEX_W, EtherealBloomWorldArt.CAPACITOR_TEX_H);

    private static final Quaternionf X_FLIP = Axis.XP.rotationDegrees(180.0F);
    private static final Quaternionf Y_45 = Axis.YP.rotationDegrees(45.0F);
    private static final Quaternionf[] Y_90 = {
        Axis.YP.rotationDegrees(0.0F),
        Axis.YP.rotationDegrees(90.0F),
        Axis.YP.rotationDegrees(180.0F),
        Axis.YP.rotationDegrees(270.0F),
    };

    public EtherealBloomBlockEntityRenderer(final BlockEntityRendererProvider.Context context) {
        // The plan reads the tile every frame; the context is unused.
    }

    @Override
    public void render(final TileEtherealBloom tile, final float partialTick, final PoseStack pose,
            final MultiBufferSource buffers, final int packedLight, final int packedOverlay) {
        final float[] s = EtherealBloomWorldArt.scales(tile.getGrowthCounter(), partialTick);
        final float scale1 = s[0];
        final float scale2 = s[1];
        final float scale3 = s[2];
        final float scale4 = s[3];

        // --- wisp strip (:63-73): camera-facing square at (0.5, scale1, 0.5),
        // additive, no depth test, colour 0xAAAAFF, brightness 220.
        pose.pushPose();
        pose.translate(0.5F, scale1, 0.5F);
        final Quaternionf camera = Minecraft.getInstance().getEntityRenderDispatcher().camera.rotation();
        final Matrix4f matrix = pose.last().pose();
        final VertexConsumer strip = buffers.getBuffer(EtherealBloomRenderTypes.nodeStrip());
        final int frame = Math.floorMod(tile.getCounter(), EtherealBloomWorldArt.STRIP_FRAMES);
        final float u0 = EtherealBloomWorldArt.stripU0(frame);
        final float u1 = EtherealBloomWorldArt.stripU1(frame);
        final float v0 = EtherealBloomWorldArt.stripV0();
        final float v1 = EtherealBloomWorldArt.stripV1();
        final float half = scale1;
        // The original's corner/UV table (UtilsFX.renderFacingStrip):
        // v1(-r-u)->(u1,v1) v2(-r+u)->(u1,v0) v3(r+u)->(u0,v0) v4(r-u)->(u0,v1).
        stripCorner(strip, matrix, camera, -half, -half, u1, v1);
        stripCorner(strip, matrix, camera, -half, half, u1, v0);
        stripCorner(strip, matrix, camera, half, half, u0, v0);
        stripCorner(strip, matrix, camera, half, -half, u0, v1);
        pose.popPose();

        // --- crystal capacitor (:74-79): additive inherited, depth restored,
        // translate(0.5 - scale4/8, scale1 - scale4/6, 0.5 - scale4/8),
        // scale(scale4/4, scale4/3, scale4/4), tinted with the strip's colour
        // and brightness (both inherited through the tessellator).
        pose.pushPose();
        pose.translate(0.5F - scale4 / 8.0F, scale1 - scale4 / 6.0F, 0.5F - scale4 / 8.0F);
        pose.scale(scale4 / 4.0F, scale4 / 3.0F, scale4 / 4.0F);
        MachineBoxTessellation.box(pose, buffers.getBuffer(EtherealBloomRenderTypes.crystalCapacitor()),
                CAPACITOR_BOX, EtherealBloomWorldArt.stripLight(), 0,
                EtherealBloomRenderTypes.STRIP_R / 255.0F,
                EtherealBloomRenderTypes.STRIP_G / 255.0F,
                EtherealBloomRenderTypes.STRIP_B / 255.0F);
        pose.popPose();

        // --- foliage (:80-120): plain alpha blend over the block atlas,
        // brightness 200, culling on.
        final VertexConsumer foliage = buffers.getBuffer(EtherealBloomRenderTypes.foliage());
        final TextureAtlasSprite leaves = Minecraft.getInstance()
                .getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(EtherealBloomRenderTypes.LEAVES_SPRITE);
        final TextureAtlasSprite stalk = Minecraft.getInstance()
                .getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(EtherealBloomRenderTypes.STALK_SPRITE);
        final int light = EtherealBloomWorldArt.foliageLight();

        // First leaf ring: centre (0.5, 0.25, 0.5), rotX(180), four quads
        // scale(scale3, scale1, scale3) at rotY(90a).
        pose.pushPose();
        pose.translate(0.5F, 0.25F, 0.5F);
        pose.mulPose(X_FLIP);
        for (int a = 0; a < 4; a++) {
            pose.pushPose();
            pose.scale(scale3, scale1, scale3);
            pose.mulPose(Y_90[a]);
            centeredQuad(foliage, pose, leaves, light);
            pose.popPose();
        }
        pose.popPose();

        // Second leaf ring: centre (0.5, 0.6, 0.5), rotY(45) + rotX(180),
        // four quads scale(scale4, scale1*0.7, scale4) at rotY(90a).
        pose.pushPose();
        pose.translate(0.5F, 0.6F, 0.5F);
        pose.mulPose(Y_45);
        pose.mulPose(X_FLIP);
        for (int a = 0; a < 4; a++) {
            pose.pushPose();
            pose.scale(scale4, scale1 * 0.7F, scale4);
            pose.mulPose(Y_90[a]);
            centeredQuad(foliage, pose, leaves, light);
            pose.popPose();
        }
        pose.popPose();

        // Stalk: centre (0.5, 0.5, 0.5), rotX(180), four quads raised by
        // (1-scale1)/2 and scaled (scale2, scale1, scale2) at rotY(90a).
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(X_FLIP);
        for (int a = 0; a < 4; a++) {
            pose.pushPose();
            pose.translate(0.0F, (1.0F - scale1) / 2.0F, 0.0F);
            pose.scale(scale2, scale1, scale2);
            pose.mulPose(Y_90[a]);
            centeredQuad(foliage, pose, stalk, light);
            pose.popPose();
        }
        pose.popPose();
    }

    /** One strip corner: the camera-space offset rotated into the world (the
     * {@code EldritchPortalBlockEntityRenderer.corner} pattern). */
    private static void stripCorner(final VertexConsumer consumer, final Matrix4f matrix,
            final Quaternionf camera, final float sx, final float sy, final float u, final float v) {
        final Vector3f off = camera.transform(new Vector3f(sx, sy, 0.0F));
        consumer.addVertex(matrix, off.x(), off.y(), off.z())
                .setColor(EtherealBloomRenderTypes.STRIP_R, EtherealBloomRenderTypes.STRIP_G,
                        EtherealBloomRenderTypes.STRIP_B, 255)
                .setUv(u, v)
                .setLight(EtherealBloomWorldArt.stripLight());
    }

    /**
     * The {@code UtilsFX.renderQuadCenteredFromIcon} quad (reference
     * {@code UtilsFX.java:686-716}): the unit XY quad with the icon's UV —
     * with the SRG names resolved ({@code f1=getMaxU f2=getMinV f3=getMinU
     * f4=getMaxV}) the table is {@code (-.5,.5)->(uMax,vMax)},
     * {@code (.5,.5)->(uMin,vMax)}, {@code (.5,-.5)->(uMin,vMin)},
     * {@code (-.5,-.5)->(uMax,vMin)} — the icon mirrored; the caller's
     * {@code rotX(180)} flips it back upright. Emitted in the original's
     * vertex order so the culling behaviour matches.
     */
    private static void centeredQuad(final VertexConsumer consumer, final PoseStack pose,
            final TextureAtlasSprite sprite, final int light) {
        final float uMin = sprite.getU0();
        final float uMax = sprite.getU1();
        final float vMin = sprite.getV0();
        final float vMax = sprite.getV1();
        final Matrix4f matrix = pose.last().pose();
        vertex(consumer, matrix, -0.5F, 0.5F, uMax, vMax, light);
        vertex(consumer, matrix, 0.5F, 0.5F, uMin, vMax, light);
        vertex(consumer, matrix, 0.5F, -0.5F, uMin, vMin, light);
        vertex(consumer, matrix, -0.5F, -0.5F, uMax, vMin, light);
    }

    private static void vertex(final VertexConsumer consumer, final Matrix4f matrix,
            final float x, final float y, final float u, final float v, final int light) {
        consumer.addVertex(matrix, x, y, 0.0F)
                .setColor(255, 255, 255, 255)
                .setUv(u, v)
                .setLight(light);
    }
}
