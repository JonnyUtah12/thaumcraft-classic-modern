package com.jonnyutah12.thaumcraftclassic.client.render;

import com.jonnyutah12.thaumcraftclassic.items.ItemEldritchObject;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogEldritchRealm;
import com.jonnyutah12.thaumcraftclassic.render.art.EldritchShellWorldArt;
import com.jonnyutah12.thaumcraftclassic.tiles.TileEldritchAltar;
import com.jonnyutah12.thaumcraftclassic.world.outerlands.OuterLands;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.minecraft.util.Mth;

/**
 * The eldritch capstone/altar shell (TC-M7-01-r9 / t_4b74e109): the
 * {@code TileEldritchCapRenderer} the original registered on BOTH tiles
 * ({@code ClientProxy.java:480-481} — the altar with
 * {@code textures/models/obelisk_cap_altar.png}, the capstone with
 * {@code textures/models/obelisk_cap.png}). Variants 0 and 3 of blockEldritch
 * ship the air blockstate by design (TC-M7-01-r4: the original's ISMR returns
 * true WITHOUT drawing for metas 0-3), so this BER is their whole look.
 *
 * <p><b>The shell.</b> The original loaded {@code obelisk_cap.obj} and drew
 * only its {@code Cap} part ({@code TileEldritchCapRenderer.java:53}) at
 * {@code (x+0.5, y, z+0.5)} tilted {@code glRotated(90, -1, 0, 0)} (:52) —
 * the port replays that stack over {@link EldritchShellWorldArt#CAP_TRIANGLES}
 * on the {@code entityCutout} type (the original drew with no blend enabled).
 * The lightmap unit the original set from the tile's own cell (:40-43) is
 * exactly the {@code packedLight} the BER dispatcher hands over.</p>
 *
 * <p><b>The outer-dimension swap.</b> {@code dimensionId ==
 * Config.dimensionOuterId} swaps the sheet to {@code obelisk_cap_2.png}
 * (:44-46) — the port asks {@link OuterLands#isOuterLands(net.minecraft.world.level.Level)}.</p>
 *
 * <p><b>The altar eyes.</b> When the tile is a {@code TileEldritchAltar} with
 * {@code getEyes() > 0} the original drew one {@code EntityItem} of
 * {@code itemEldritchObject} meta 0 per eye (:55-76), each yawed
 * {@code a * 90} about Y, offset {@code (0.46, 0.2, 0)}, spun 90 about Y and
 * tilted 18 about the negated X. The port rides the r7b tablet route:
 * {@code ItemRenderer.renderStatic} in the FIXED display context instead of
 * the original's {@code RenderManager.renderEntity} of a phantom EntityItem
 * (the same recorded substitution as {@code EldritchLockBlockEntityRenderer}'s
 * Runed Tablet).</p>
 */
@OnlyIn(Dist.CLIENT)
public final class EldritchCapBlockEntityRenderer implements BlockEntityRenderer<BlockEntity> {

    /** The per-tile constructor arg ({@code ClientProxy.java:480-481}). */
    private final ResourceLocation texture;

    /** The original's cached eye stack ({@code :59}: meta 0, count 1). */
    private ItemStack eyeStack;

    public EldritchCapBlockEntityRenderer(final BlockEntityRendererProvider.Context context,
            final ResourceLocation texture) {
        this.texture = texture;
    }

    @Override
    public void render(final BlockEntity tile, final float partialTick, final PoseStack pose,
            final MultiBufferSource buffers, final int packedLight, final int packedOverlay) {
        // The original's tex2 swap (TileEldritchCapRenderer.java:44-46).
        ResourceLocation tex = this.texture;
        if (tile.getLevel() != null && OuterLands.isOuterLands(tile.getLevel())) {
            tex = EldritchShellWorldArt.CAP_OUTER_TEXTURE;
        }

        pose.pushPose();
        pose.translate(0.5, 0.0, 0.5);
        pose.mulPose(Axis.XP.rotationDegrees(EldritchShellWorldArt.CAP_TILT_DEGREES));
        final VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutout(tex));
        for (int tri = 0; tri < EldritchShellWorldArt.CAP_TRIANGLES.length;
                tri += EldritchShellWorldArt.FLOATS_PER_TRIANGLE) {
            triangle(consumer, pose, EldritchShellWorldArt.CAP_TRIANGLES, tri, packedLight, packedOverlay);
        }
        pose.popPose();

        // The altar eyes (:55): only the altar tile, only with eyes > 0.
        if (tile instanceof TileEldritchAltar altar) {
            final int eyes = EldritchShellWorldArt.eyeDrawCount(altar.getEyes());
            if (eyes > 0) {
                renderEyes(eyes, altar, pose, buffers, packedLight);
            }
        }
    }

    /**
     * The original's eye loop ({@code :65-75}): per eye {@code a}, yaw
     * {@code a * 90} about Y from the cell centre, translate
     * {@code (0.46, 0.2, 0)}, spin 90 about Y, tilt 18 about the negated X,
     * draw the item. The FIXED context lays the item exactly where the
     * original's EntityItem draw did (the r7b tablet precedent).
     */
    private void renderEyes(final int eyes, final TileEldritchAltar altar, final PoseStack pose,
            final MultiBufferSource buffers, final int packedLight) {
        if (eyeStack == null) {
            eyeStack = new ItemStack(CatalogEldritchRealm.ITEM_ELDRITCH_OBJECT.get());
            ItemEldritchObject.setStoredMeta(eyeStack,
                    com.jonnyutah12.thaumcraftclassic.world.outerlands.EldritchRealmValues.OBJECT_EYE);
        }
        pose.pushPose();
        pose.translate(0.5F, 0.0F, 0.5F);
        for (int a = 0; a < eyes; a++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(a * EldritchShellWorldArt.EYE_YAW_STEP_DEGREES));
            pose.translate(EldritchShellWorldArt.EYE_OFFSET_X, EldritchShellWorldArt.EYE_OFFSET_Y, 0.0F);
            pose.mulPose(Axis.YP.rotationDegrees(EldritchShellWorldArt.EYE_SPIN_DEGREES));
            pose.mulPose(Axis.XP.rotationDegrees(EldritchShellWorldArt.EYE_TILT_DEGREES));
            Minecraft.getInstance().getItemRenderer().renderStatic(eyeStack, ItemDisplayContext.FIXED,
                    packedLight, OverlayTexture.NO_OVERLAY, pose, buffers, altar.getLevel(), 0);
            pose.popPose();
        }
        pose.popPose();
    }

    /**
     * One baked triangle at the dispatcher's light, with the flat face normal
     * from the vertex cross product (the CrystalizerBlockEntityRenderer
     * helper shape — the OBJ shells are flat-shaded).
     */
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
        final float len = Mth.sqrt(nx * nx + ny * ny + nz * nz);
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
                .setOverlay(overlay)
                .setNormal(pose, nx, ny, nz);
    }
}
