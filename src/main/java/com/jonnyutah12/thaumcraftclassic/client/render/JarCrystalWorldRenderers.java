package com.jonnyutah12.thaumcraftclassic.client.render;

import com.jonnyutah12.thaumcraftclassic.blocks.BlockCrystal;
import com.jonnyutah12.thaumcraftclassic.render.art.CrystalWorldArt;
import com.jonnyutah12.thaumcraftclassic.render.art.JarWorldArt;
import com.jonnyutah12.thaumcraftclassic.tiles.TileCrystal;
import com.jonnyutah12.thaumcraftclassic.tiles.TileJarFillable;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;

/**
 * The slice-4 world-side {@link BlockEntityRenderer} art: the jar's fluid +
 * aspect-filter label (D-024 scene 1) and the crystal's seeded shard cluster
 * (D-024 scene 2). Both read their visual state from the tile every frame
 * through the {@link JarWorldArt}/{@link CrystalWorldArt} plans — this class
 * holds no visual state of its own, which is what the sibling card's
 * mutation-proof GameTests mutate.
 *
 * <p><b>Texture binding.</b> Only the fluid icon lives in a stock atlas
 * ({@code textures/block/} is scanned by the vanilla blocks atlas), so it is
 * drawn as an atlas sprite through an entity-family render type bound to
 * {@link TextureAtlas#LOCATION_BLOCKS} — the pattern vanilla's own
 * {@code ConduitRenderer} uses. The label, the aspect icon and the crystal
 * sheet live under {@code textures/models/} and {@code textures/aspects/},
 * which no stock atlas scans; they bind as direct resource paths through
 * entity-family render types ({@code TextureStateShard} →
 * {@code TextureManager.getTexture} → a lazily-loaded {@code SimpleTexture}),
 * the same mechanism the GUI aspect blits already rely on. The unmerged
 * salvage at {@code 376d2ce} resolved those sprites through the blocks atlas
 * and would have rendered missing-texture quads; this file does not.</p>
 *
 * <p><b>Recorded blend deviations (for the BD-58 row, docs card
 * {@code t_f8616fa1}).</b> The original draws the label plate, the aspect icon
 * and the crystal additively ({@code glBlendFunc(770, 771)} = SRC_ALPHA, ONE:
 * {@code TileJarRenderer.java:72}/{@code :82} via {@code UtilsFX.drawTag},
 * {@code TileCrystalRenderer.java:50-52}). 1.21.1 has no stock additive
 * sprite render type and {@code RenderType.create} is package-private
 * (measured on the decompiled sources), so those layers blend like
 * translucency instead; the fluid keeps the original's no-blend state
 * ({@code entityCutout} = NO_TRANSPARENCY, matching
 * {@code TileJarRenderer.renderLiquid}, which never enables GL_BLEND).</p>
 *
 * <p><b>Recorded model simplification (fidelity note).</b> The crystal shards
 * are drawn as cubes of the original's per-axis scale extents centred on the
 * shard anchor, with the seeded yaw/pitch. {@code ModelCrystal}'s fixed
 * 0.7071-rad X/Z tilt, its (0, 32, 0) rotation point and its mirror flag
 * ({@code ModelCrystal.java:14-17}) are not reproduced — the 1.7.10
 * {@code ModelRenderer} transform stack is not reconstructable from the
 * available sources, the per-shard seeded angles (:54-55) carry the visible
 * tilt, and the unmerged salvage made the same simplification. The per-face
 * UV cells of the 64x32 sheet ARE reproduced (pixel-verified 4x2 unwrap;
 * {@link CrystalWorldArt} documents the layout).</p>
 */
public final class JarCrystalWorldRenderers {

    /**
     * The jar's fluid + label renderer, registered for both
     * {@code TILE_JAR} and {@code TILE_JAR_VOID} — the original's
     * {@code TileJarRenderer} served every {@code TileJarFillable} through one
     * class ({@code TileJarRenderer.java:47-86}), and the port's void jar is a
     * subclass of the fillable tile. The brain/node branches
     * ({@code TileJarRenderer.java:33-38}, :45-46) are not shipped in the port
     * and stay out of slice 4 (D-024).
     */
    public static final class JarTer<T extends TileJarFillable> implements BlockEntityRenderer<T> {

        public JarTer(final BlockEntityRendererProvider.Context context) {
            // The plan reads the tile every frame; the context is unused.
        }

        @Override
        public void render(final T tile, final float partialTick, final PoseStack pose,
                final MultiBufferSource buffers, final int packedLight, final int packedOverlay) {
            final JarWorldArt.Plan plan = JarWorldArt.plan(tile);
            if (plan.fluidVisible()) {
                renderFluid(tile, plan, pose, buffers, packedLight, packedOverlay);
            }
            if (plan.labelVisible()) {
                renderLabel(tile, plan, pose, buffers, packedOverlay);
            }
        }

        /**
         * The contained fluid: the box
         * {@code (0.25, 0.0625, 0.25)-(0.75, 0.0625 + amount/max*0.625, 0.75)}
         * tessellated with the animatedglow icon on all six faces, tinted with
         * the held aspect's colour and drawn unlit at
         * {@code max(200, light-at-cell)} brightness
         * ({@code TileJarRenderer.java:103-137}).
         */
        private void renderFluid(final T tile, final JarWorldArt.Plan plan, final PoseStack pose,
                final MultiBufferSource buffers, final int packedLight, final int packedOverlay) {
            final TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS)
                    .apply(JarWorldArt.FLUID_ATLAS_SPRITE);
            final VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutout(TextureAtlas.LOCATION_BLOCKS));
            final float[] spriteUv = {sprite.getU0(), sprite.getV0(), sprite.getU1(), sprite.getV1()};
            final int color = plan.fluidColor();
            // bright = max(200, light-at-cell) (:118-123) → channel floor 11,
            // raised by the cell's own light; the original's single brightness
            // value lands on both lightmap axes.
            final int cellChannel = Math.max(JarWorldArt.FLUID_LIGHT_FLOOR,
                    Math.max(LightTexture.block(packedLight), LightTexture.sky(packedLight)));
            final int light = LightTexture.pack(cellChannel, cellChannel);
            box(pose, consumer, spriteUv, spriteUv, spriteUv, spriteUv, spriteUv, spriteUv,
                    JarWorldArt.FLUID_MIN_XZ, JarWorldArt.FLUID_BASE_Y, JarWorldArt.FLUID_MIN_XZ,
                    JarWorldArt.FLUID_MAX_XZ, plan.fluidTop(), JarWorldArt.FLUID_MAX_XZ,
                    color >> 16 & 0xFF, color >> 8 & 0xFF, color & 0xFF, 255,
                    light, packedOverlay);
        }

        /**
         * The aspect-filter label: the plate quad plus the aspect tag icon, in
         * the original's frame (translate to the cell centre, flip about X —
         * {@code TileJarRenderer.java:42-43}), rotated by the tile's facing
         * (:54-63) and jittered by the crooked tilt (:65-70). The plate is a
         * 0.5-scale quad of {@code textures/models/label.png} (:72); the icon
         * is the aspect's tag image at the 0.021 pixel scale, tinted with the
         * filter's colour, flipped about Y (:74-83, {@code UtilsFX.drawTag}).
         * The original draws both additively; the port blends them like
         * translucency (class javadoc). {@code entityTranslucent} is
         * NO_CULL, matching the original's {@code glDisable(GL_CULL_FACE)}
         * (:41) around the whole jar render, so single-sided emission suffices.
         */
        private void renderLabel(final T tile, final JarWorldArt.Plan plan, final PoseStack pose,
                final MultiBufferSource buffers, final int packedOverlay) {
            pose.pushPose();
            pose.translate(0.5, JarWorldArt.FRAME_OFFSET_Y, 0.5);
            pose.mulPose(Axis.XP.rotationDegrees(180.0F));
            pose.mulPose(Axis.YP.rotationDegrees(plan.facingDegrees()));
            // The plate (:66-73).
            pose.pushPose();
            pose.translate(0.0, JarWorldArt.LABEL_OFFSET_Y, JarWorldArt.LABEL_OFFSET_Z);
            pose.mulPose(Axis.ZP.rotationDegrees(plan.tiltDegrees()));
            quadFace(pose, buffers.getBuffer(RenderType.entityTranslucent(JarWorldArt.LABEL_TEXTURE)),
                    0.0F, 0.0F, 1.0F, 1.0F,
                    -JarWorldArt.LABEL_QUAD_HALF, -JarWorldArt.LABEL_QUAD_HALF, 0.0F,
                    JarWorldArt.LABEL_QUAD_HALF, JarWorldArt.LABEL_QUAD_HALF, 0.0F,
                    Direction.SOUTH, LightTexture.FULL_BRIGHT, packedOverlay,
                    255, 255, 255, 255);
            pose.popPose();
            // The aspect tag icon (:74-83).
            pose.pushPose();
            pose.translate(0.0, JarWorldArt.LABEL_OFFSET_Y, JarWorldArt.ICON_OFFSET_Z);
            pose.mulPose(Axis.ZP.rotationDegrees(plan.tiltDegrees()));
            pose.scale(JarWorldArt.ICON_SCALE, JarWorldArt.ICON_SCALE, JarWorldArt.ICON_SCALE);
            pose.mulPose(Axis.YP.rotationDegrees(180.0F));
            final int color = plan.filterColor();
            quadFace(pose, buffers.getBuffer(RenderType.entityTranslucent(tile.aspectFilter.getImage())),
                    0.0F, 0.0F, 1.0F, 1.0F,
                    -JarWorldArt.ICON_HALF_PX, -JarWorldArt.ICON_HALF_PX, 0.0F,
                    JarWorldArt.ICON_HALF_PX, JarWorldArt.ICON_HALF_PX, 0.0F,
                    Direction.SOUTH, LightTexture.FULL_BRIGHT, packedOverlay,
                    color >> 16 & 0xFF, color >> 8 & 0xFF, color & 0xFF, 255);
            pose.popPose();
            pose.popPose();
        }
    }

    /**
     * The crystal's shard-cluster renderer, registered for
     * {@code TILE_CRYSTAL} (variants 0-6; variant 7's eldritch crystal is not
     * shipped — {@link CrystalWorldArt#drawsCluster} guards the scene). The
     * cluster is drawn at the orientation pivot of the tile's own
     * {@code orientation} field ({@code TileCrystalRenderer.java:20-39}),
     * shard-by-shard with the seeded yaw/pitch and scale (:54-56), tinted
     * per variant (:73-77, :93-96) and self-illuminated at the 210*shade
     * lightmap override (:57-60).
     */
    public static final class CrystalTer implements BlockEntityRenderer<TileCrystal> {

        public CrystalTer(final BlockEntityRendererProvider.Context context) {
            // The plan reads the tile every frame; the context is unused.
        }

        @Override
        public void render(final TileCrystal tile, final float partialTick, final PoseStack pose,
                final MultiBufferSource buffers, final int packedLight, final int packedOverlay) {
            final int variant = tile.getBlockState().getValue(BlockCrystal.VARIANT);
            if (!CrystalWorldArt.drawsCluster(variant)) {
                return;
            }
            final List<CrystalWorldArt.Shard> shards = CrystalWorldArt.shards(variant, tile.getBlockPos());
            final CrystalWorldArt.Placement placement = CrystalWorldArt.placement(tile.getOrientation());
            final VertexConsumer consumer =
                    buffers.getBuffer(RenderType.entityTranslucent(CrystalWorldArt.CRYSTAL_TEXTURE));
            final long gameTime = tile.getLevel() == null ? 0L : tile.getLevel().getGameTime();
            pose.pushPose();
            pose.translate(placement.dx(), placement.dy(), placement.dz());
            pose.mulPose(Axis.XP.rotationDegrees(placement.rotXDegrees()));
            pose.mulPose(Axis.YP.rotationDegrees(placement.rotYDegrees()));
            pose.mulPose(Axis.ZP.rotationDegrees(placement.rotZDegrees()));
            for (int index = 0; index < shards.size(); index++) {
                final CrystalWorldArt.Shard shard = shards.get(index);
                final int tint = index == 0
                        ? CrystalWorldArt.mainTint(variant)
                        : CrystalWorldArt.satelliteTint(variant, index);
                final int channel = CrystalWorldArt.lightChannel(
                        CrystalWorldArt.shade(shard.shadeSeedInt(), shard.shadeSeedFloat(), gameTime));
                final int light = LightTexture.pack(channel, channel);
                pose.pushPose();
                pose.mulPose(Axis.YP.rotationDegrees(shard.yawDegrees()));
                pose.mulPose(Axis.XP.rotationDegrees(shard.pitchDegrees()));
                // The shard cube: the original scales the 1-block ModelRenderer
                // box per axis (:56), so the extents ARE the scale values; the
                // cube is centred on the shard anchor (class javadoc).
                final float hx = shard.scaleX() * 0.5F;
                final float hy = shard.scaleY() * 0.5F;
                final float hz = shard.scaleZ() * 0.5F;
                box(pose, consumer,
                        CrystalWorldArt.UV_UP, CrystalWorldArt.UV_DOWN, CrystalWorldArt.UV_SOUTH,
                        CrystalWorldArt.UV_NORTH, CrystalWorldArt.UV_WEST, CrystalWorldArt.UV_EAST,
                        -hx, -hy, -hz, hx, hy, hz,
                        tintChannel(tint >> 16 & 0xFF), tintChannel(tint >> 8 & 0xFF),
                        tintChannel(tint & 0xFF), 255,
                        light, packedOverlay);
                pose.popPose();
            }
            pose.popPose();
        }

        /** The original's /220 tint overdrive, clamped where GL clamps (:45-47). */
        private static int tintChannel(final int component) {
            return Math.min(255, component * 255 / CrystalWorldArt.TINT_DIVISOR);
        }
    }

    // ------------------------------------------------------------- geometry

    /**
     * An axis-aligned box, one UV rect per face ({@code u0, v0, u1, v1} with
     * v0 at the rect top). Each face is emitted on its own plane with the
     * outward normal and the winding 1.21.1 culls correctly for, so a culled
     * render type keeps the visible sides; the UV mapping puts the rect's top
     * edge on the face's top edge (1.21.1's v=0-is-top convention — the
     * 1.7.10 fixed-function pairing is flipped and is not reproduced).
     */
    private static void box(final PoseStack pose, final VertexConsumer consumer,
            final float[] uvUp, final float[] uvDown, final float[] uvSouth,
            final float[] uvNorth, final float[] uvWest, final float[] uvEast,
            final float x0, final float y0, final float z0,
            final float x1, final float y1, final float z1,
            final int r, final int g, final int b, final int a,
            final int light, final int overlay) {
        quadFace(pose, consumer, uvSouth[0], uvSouth[1], uvSouth[2], uvSouth[3],
                x0, y0, z0, x1, y1, z0, Direction.SOUTH, light, overlay, r, g, b, a);
        quadFace(pose, consumer, uvNorth[0], uvNorth[1], uvNorth[2], uvNorth[3],
                x0, y0, z1, x1, y1, z1, Direction.NORTH, light, overlay, r, g, b, a);
        quadFace(pose, consumer, uvEast[0], uvEast[1], uvEast[2], uvEast[3],
                x1, y0, z0, x1, y1, z1, Direction.EAST, light, overlay, r, g, b, a);
        quadFace(pose, consumer, uvWest[0], uvWest[1], uvWest[2], uvWest[3],
                x0, y0, z0, x0, y1, z1, Direction.WEST, light, overlay, r, g, b, a);
        quadFace(pose, consumer, uvUp[0], uvUp[1], uvUp[2], uvUp[3],
                x0, y1, z0, x1, y1, z1, Direction.UP, light, overlay, r, g, b, a);
        quadFace(pose, consumer, uvDown[0], uvDown[1], uvDown[2], uvDown[3],
                x0, y0, z1, x1, y0, z0, Direction.DOWN, light, overlay, r, g, b, a);
    }

    /**
     * One quad on the plane whose corners span the given extents, facing
     * {@code normal}, wound counter-clockwise seen from that side.
     */
    private static void quadFace(final PoseStack pose, final VertexConsumer consumer,
            final float u0, final float v0, final float u1, final float v1,
            final float x0, final float y0, final float z0,
            final float x1, final float y1, final float z1,
            final Direction normal, final int light, final int overlay,
            final int r, final int g, final int b, final int a) {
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
                    .setColor(r, g, b, a)
                    .setLight(light)
                    .setOverlay(overlay)
                    .setNormal(pose.last(), normal.getStepX(), normal.getStepY(), normal.getStepZ());
        }
    }

    private JarCrystalWorldRenderers() {
    }
}