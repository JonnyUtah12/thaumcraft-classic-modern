package com.jonnyutah12.thaumcraftclassic.client.render;

import com.jonnyutah12.thaumcraftclassic.blocks.DeviceTints;
import com.jonnyutah12.thaumcraftclassic.render.art.BannerWorldArt;
import com.jonnyutah12.thaumcraftclassic.tiles.TileBanner;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import org.joml.AxisAngle4f;
import org.joml.Quaternionf;

/**
 * The hanging banner's renderer (TC-M7-01-r7e). The original
 * {@code TileBannerRenderer} drew the whole banner from code — pole (unless
 * wall-mounted), beam, colour-tinted tabs and cloth with a position-seeded
 * sway, and the aspect emblem via {@code UtilsFX.drawTag}; the ISMR declined
 * meta 8 in world entirely. The plan is {@link BannerWorldArt}; the boxes go
 * through {@link MachineBoxTessellation} (the {@code ModelBanner} render scale
 * 0.0625 is the tessellation's pixel/16 convention).
 *
 * <p>Adaptations (the jar-label precedent, BD-58 slice 4): the emblem's
 * additive blend ({@code glBlendFunc(770, 771)}) draws as
 * {@code entityTranslucent} with the alpha folded into the colour, and the
 * direct sheets bind outside the block atlas like the jar's label plate.</p>
 */
public class BannerBlockEntityRenderer implements BlockEntityRenderer<TileBanner> {

    public BannerBlockEntityRenderer(final BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(final TileBanner tile, final float partialTick, final PoseStack pose,
            final MultiBufferSource buffers, final int packedLight, final int packedOverlay) {
        final boolean hasAspect = tile.getAspect() != null;
        final int color = tile.getColor();
        final net.minecraft.resources.ResourceLocation texture =
                BannerWorldArt.drawsCultist(hasAspect, color)
                        ? BannerWorldArt.CULTIST_TEXTURE : BannerWorldArt.BLANK_TEXTURE;
        final VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutoutNoCull(texture));

        pose.pushPose();
        // :23-31 — anchor, flip, world gate.
        pose.translate(0.5F, BannerWorldArt.ANCHOR_Y, 0.5F);
        pose.mulPose(new Quaternionf(new AxisAngle4f(
                (float) Math.toRadians(BannerWorldArt.FLIP_X_DEG), 1, 0, 0)));
        pose.mulPose(new Quaternionf(new AxisAngle4f(
                (float) Math.toRadians(BannerWorldArt.BASE_YAW_DEG), 0, 1, 0)));
        pose.mulPose(new Quaternionf(new AxisAngle4f(
                (float) Math.toRadians(BannerWorldArt.facingYawDegrees(tile.getFacing())), 0, 1, 0)));

        // :33-37 — pole unless wall-mounted (then shift toward the wall), beam.
        if (!tile.getWall()) {
            MachineBoxTessellation.part(pose, consumer, BannerWorldArt.POLE, packedLight, packedOverlay);
        } else {
            pose.translate(0.0, 0.0, BannerWorldArt.WALL_TRANSLATE_Z);
        }
        MachineBoxTessellation.part(pose, consumer, BannerWorldArt.BEAM, packedLight, packedOverlay);

        // :38-51 — colour tint on the tabs and cloth (Utils.colors[color]).
        float r = 1.0F;
        float g = 1.0F;
        float b = 1.0F;
        if (color != -1) {
            final int tint = DeviceTints.COLOURS[color];
            r = (tint >> 16 & 0xFF) / 255.0F;
            g = (tint >> 8 & 0xFF) / 255.0F;
            b = (tint & 0xFF) / 255.0F;
        }
        MachineBoxTessellation.box(pose, consumer, BannerWorldArt.TAB_LEFT.box(),
                packedLight, packedOverlay, r, g, b);
        MachineBoxTessellation.box(pose, consumer, BannerWorldArt.TAB_RIGHT.box(),
                packedLight, packedOverlay, r, g, b);

        // :52-54 — the sway about the cloth's rotation point (0,-5,0).
        final float sway = BannerWorldArt.swayRadians(tile.getBlockPos().getX(),
                tile.getBlockPos().getY(), tile.getBlockPos().getZ(),
                tile.getLevel() == null ? 0.0 : tile.getLevel().getDayTime() % 24000L, partialTick);
        pose.pushPose();
        pose.translate(BannerWorldArt.CLOTH.rotationPoint()[0] / 16.0F,
                BannerWorldArt.CLOTH.rotationPoint()[1] / 16.0F,
                BannerWorldArt.CLOTH.rotationPoint()[2] / 16.0F);
        pose.mulPose(new Quaternionf(new AxisAngle4f(sway, 1, 0, 0)));
        MachineBoxTessellation.box(pose, consumer, BannerWorldArt.CLOTH.box(),
                packedLight, packedOverlay, r, g, b);
        pose.popPose();

        // :57-65 — the aspect emblem: shift off the cloth, scale 0.0375, flip,
        // counter-sway, then drawTag's 16px quad at (-8, 4) tinted with the
        // aspect colour at alpha 0.75 (folded into the colour — the additive
        // blend has no 1.21.1 twin, the jar-label precedent).
        if (hasAspect) {
            pose.pushPose();
            pose.translate(0.0F, 0.0F, BannerWorldArt.EMBLEM_Z);
            pose.scale(BannerWorldArt.EMBLEM_SCALE, BannerWorldArt.EMBLEM_SCALE,
                    BannerWorldArt.EMBLEM_SCALE);
            pose.mulPose(new Quaternionf(new AxisAngle4f(
                    (float) Math.toRadians(BannerWorldArt.BASE_YAW_DEG), 0, 1, 0)));
            pose.mulPose(new Quaternionf(new AxisAngle4f(
                    (float) Math.toRadians(BannerWorldArt.emblemCounterSwayDegrees(sway)), 1, 0, 0)));
            final int aspectColor = tile.getAspect().getColor();
            final float a = BannerWorldArt.EMBLEM_ALPHA;
            MachineBoxTessellation.quadFace(pose,
                    buffers.getBuffer(RenderType.entityTranslucent(tile.getAspect().getImage())),
                    new float[] {0.0F, 0.0F, 1.0F, 1.0F},
                    BannerWorldArt.EMBLEM_X0_PX, BannerWorldArt.EMBLEM_Y0_PX, 0.0F,
                    BannerWorldArt.EMBLEM_X1_PX, BannerWorldArt.EMBLEM_Y1_PX, 0.0F,
                    net.minecraft.core.Direction.SOUTH, packedLight, packedOverlay,
                    (aspectColor >> 16 & 0xFF) / 255.0F * a,
                    (aspectColor >> 8 & 0xFF) / 255.0F * a,
                    (aspectColor & 0xFF) / 255.0F * a);
            pose.popPose();
        }
        pose.popPose();
    }
}
