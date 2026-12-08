package com.jonnyutah12.thaumcraftclassic.client.render;

import com.jonnyutah12.thaumcraftclassic.items.foci.ItemFocus;
import com.jonnyutah12.thaumcraftclassic.render.art.FocalManipulatorWorldArt;
import com.jonnyutah12.thaumcraftclassic.tiles.TileFocalManipulator;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/**
 * The focal manipulator's {@code BlockEntityRenderer} (TC-M7-04-m3-d FX card,
 * t_672932c2 — the row BD-156 cited as "a TC-M7 renderer card" that had no open
 * card; this card is it — and the device renderer model pass, t_5de4f4f3).
 *
 * <p>1.21.1 moved both of the original tile's client seams onto the renderer:
 * the culling box rides {@code IBlockEntityRendererExtension#getRenderBoundingBox}
 * (the BER frustum test at ClientHooks.java:949 consumes it; vanilla's
 * BannerRenderer.java:152-156 is the two-block precedent), and the per-tick
 * client behaviour has no ticker to ride (measured: ClientLevel carries no
 * block-entity ticker path, and BlockDeviceBase's ticker is server-only), so
 * this renderer's per-frame {@code render} hook drives the tile's
 * {@link TileFocalManipulator#clientTick()}, which self-gates the original's
 * 20-per-second particle stream on a 50 ms wall clock. BD-159 records the
 * translation; the stream's spawn geometry is
 * {@code TcFxPlans.focalManipulatorStream} (the original's
 * TileFocalManipulator.java:107-129 draw order).</p>
 *
 * <p><b>The model pass (t_5de4f4f3).</b> The original's
 * {@code TileFocalManipulatorRenderer} (TileFocalManipulatorRenderer.java:24-50)
 * drew two things on top of the device block, and this renderer now draws both
 * (BD-156's row names the draw; the FX card scoped it out, this card lands
 * it):</p>
 * <ol>
 *   <li><b>The table</b> — the {@code ModelArcaneWorkbench} geometry at the
 *   block's top centre, bound to {@code textures/models/wandtable.png}
 *   (:26-31). The port's geometry already exists as the baked element model
 *   {@code models/item/tilearcaneworkbench.json} (t_3b8cd6dd — the same six
 *   boxes over the same 128x64 unwrap, the TER's translate y+1.0 + 180-about-X
 *   placement already folded into y-up block space), so the renderer tessellates
 *   {@link FocalManipulatorWorldArt#TABLE_BOXES} directly — the card's
 *   "the device renderer can ride that shape" route — over the original's own
 *   wandtable binding via the direct-path entity render type
 *   ({@code JarWorldArt.LABEL_TEXTURE}'s mechanism; the sheet is a published
 *   asset-mapping row, ARR-overlay D-004, so the code-only jar draws missingno
 *   like every other unshipped pixel).</li>
 *   <li><b>The spinning focus</b> — when slot 0 holds a focus (:32-49), the
 *   original rendered a fresh {@code EntityItem} at the same anchor rotated
 *   {@code ticks % 360} about Y with {@code hoverStart =
 *   MathHelper.sin(ticks / 14.0F) * 0.2F + 0.2F}. 1.21.1 has no EntityItem to
 *   ride, so the port draws the stack through {@code ItemRenderer.renderStatic}
 *   ({@code RenderGolemBase}'s world-space item precedent, the
 *   {@code ItemDisplayContext.FIXED} context) with the original's spin and the
 *   bob read as a height above the table top — the
 *   {@code FocalManipulatorWorldArt} javadoc records the reading and the clock
 *   substitution (the level's game time for the render-view entity's age).</li>
 * </ol>
 *
 * <p>The draw order follows the original: the particle stream rides the frame
 * hook (the original's tile-side {@code updateEntity} branch), then the table,
 * then the focus. The table draws at the block's own light (the BER's
 * {@code packedLight}) so it stays coherent with the device block beneath it;
 * the original's fixed-function TER ran without a GL lightmap, which the port's
 * stance does not reproduce.</p>
 */
@OnlyIn(Dist.CLIENT)
public final class FocalManipulatorBlockEntityRenderer
        implements BlockEntityRenderer<TileFocalManipulator> {

    public FocalManipulatorBlockEntityRenderer(final BlockEntityRendererProvider.Context context) {
        // The plan reads the tile every frame; the context is unused.
    }

    @Override
    public void render(final TileFocalManipulator tile, final float partialTick, final PoseStack pose,
            final MultiBufferSource buffers, final int packedLight, final int packedOverlay) {
        // The original's client tick branch (TileFocalManipulator.java:107-129):
        // the stream the crafting device emitted every client tick. The tile
        // self-gates the cadence (STREAM_INTERVAL_MS) and the size > 0 rule;
        // Level#addParticle is the platform spawn seam (a no-op on a dedicated
        // server, real on the client — TcEffects' documented contract).
        tile.clientTick();
        renderTable(pose, buffers, packedLight, packedOverlay);
        renderFocus(tile, partialTick, pose, buffers, packedLight, packedOverlay);
    }

    /**
     * The original's table pass (TileFocalManipulatorRenderer.java:26-31):
     * {@code ModelArcaneWorkbench.renderAll()} at the block's top centre over
     * {@code textures/models/wandtable.png}. The port rides the baked element
     * model's geometry ({@link FocalManipulatorWorldArt#TABLE_BOXES}, the
     * {@code models/item/tilearcaneworkbench.json} boxes in block coordinates)
     * — the 180-about-X turn is orientation-neutral on the arrangement (the
     * legs sit at all four corners, both slabs full-footprint), so the boxes
     * draw directly at their /16 coordinates. The sheet is a direct resource
     * path (no stock atlas scans {@code textures/models/}), bound through the
     * entity-family render type the jar label + crystal shard already use;
     * {@code entityCutout} keeps the table opaque and culled, matching the
     * original's no-blend draw.
     */
    private void renderTable(final PoseStack pose, final MultiBufferSource buffers,
            final int packedLight, final int packedOverlay) {
        final VertexConsumer consumer =
                buffers.getBuffer(RenderType.entityCutout(FocalManipulatorWorldArt.WANDTABLE_TEXTURE));
        for (final FocalManipulatorWorldArt.TableBox tableBox : FocalManipulatorWorldArt.TABLE_BOXES) {
            box(pose, consumer,
                    tableBox.uvUp(), tableBox.uvDown(), tableBox.uvSouth(),
                    tableBox.uvNorth(), tableBox.uvWest(), tableBox.uvEast(),
                    tableBox.from()[0], tableBox.from()[1], tableBox.from()[2],
                    tableBox.to()[0], tableBox.to()[1], tableBox.to()[2],
                    255, 255, 255, 255, packedLight, packedOverlay);
        }
    }

    /**
     * The original's focus pass (TileFocalManipulatorRenderer.java:32-49): the
     * slot-0 focus rendered at the table-top anchor, rotated
     * {@code ticks % 360} about Y (:34), bobbing {@code sin(ticks/14)*0.2+0.2}
     * blocks (:36 — the {@code hoverStart} reading the art class records). The
     * original gated on {@code getStackInSlot(0).getItem() instanceof
     * ItemFocusBasic} (:32); the port's slot-0 gate is focus-only by the
     * container contract, and the {@link ItemFocus} check keeps the original's
     * own gate visible. The item rides {@code ItemRenderer.renderStatic} —
     * 1.21.1's world-space item route ({@code RenderGolemBase.java:335-336}'s
     * precedent, the {@code ItemDisplayContext.FIXED} context) — the
     * {@code EntityItem} + {@code RenderManager.renderEntityStatic} pair has no
     * BER counterpart.
     */
    private void renderFocus(final TileFocalManipulator tile, final float partialTick, final PoseStack pose,
            final MultiBufferSource buffers, final int packedLight, final int packedOverlay) {
        final ItemStack focus = tile.getItem(0);
        if (focus.isEmpty() || !(focus.getItem() instanceof ItemFocus)) {
            return;
        }
        final long gameTime = tile.getLevel() == null ? 0L : tile.getLevel().getGameTime();
        final float ticks = FocalManipulatorWorldArt.focusTicks(gameTime, partialTick);
        pose.pushPose();
        // The original's anchor (x + 0.5, y + 1.0, z + 0.5) (:33) — the table
        // top — with the bob as a height above it; the spin turns the item about
        // the same anchor (:34).
        pose.translate(0.5F, 1.0F + FocalManipulatorWorldArt.focusHoverHeight(ticks), 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(FocalManipulatorWorldArt.focusSpinDegrees(ticks)));
        Minecraft.getInstance().getItemRenderer().renderStatic(focus, ItemDisplayContext.FIXED,
                packedLight, OverlayTexture.NO_OVERLAY, pose, buffers, tile.getLevel(), 0);
        pose.popPose();
    }

    /**
     * The original's {@code getRenderBoundingBox} (TileFocalManipulator.java:52-57):
     * the culling box stretched one block up and down. The computation is the
     * tile's pure static so the unit and game arms can pin it without a client.
     */
    @Override
    public AABB getRenderBoundingBox(final TileFocalManipulator tile) {
        return TileFocalManipulator.focalRenderBoundingBox(tile.getBlockPos());
    }

    // ------------------------------------------------------------- geometry
    // The JarCrystalWorldRenderers box tessellation, per-face unwrap rects from
    // the art plan: each face on its own plane with the outward normal and the
    // winding 1.21.1 culls correctly for; the UV mapping puts the rect's top
    // edge (v0, the 1.21.1 v=0-is-top convention) on the face's top edge.

    /**
     * An axis-aligned box, one UV rect per face ({@code u0, v0, u1, v1} with
     * v0 at the rect top), white, at the given lightmap.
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
}