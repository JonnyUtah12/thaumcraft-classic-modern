package com.jonnyutah12.thaumcraftclassic.client.render;

import com.jonnyutah12.thaumcraftclassic.aspect.Aspect;
import com.jonnyutah12.thaumcraftclassic.nodes.NodeModifier;
import com.jonnyutah12.thaumcraftclassic.nodes.NodeReveal;
import com.jonnyutah12.thaumcraftclassic.nodes.NodeType;
import com.jonnyutah12.thaumcraftclassic.render.art.NodeWorldArt;
import com.jonnyutah12.thaumcraftclassic.tiles.TileNode;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The reveal-gated node renderer (TC-M5-02-fu): the port of the original
 * {@code TileNodeRenderer.renderNode} (reference L32-170) onto the tile's
 * synced render state. Every constant lives in {@link NodeWorldArt}.
 *
 * <p><b>Reveal gate.</b> The original checked, in order: helmet-slot
 * {@code IRevealer.showNodes} (view distance 64, depth test off), else held
 * {@code ItemThaumometer} (view distance 48, depth test off, plus a view-cone
 * test the port drops — recorded). The port routes both branches through
 * {@link NodeReveal} so the goggles/thaumometer rules stay in one place; an
 * unrevealed viewer gets the original's faint magenta fallback strip
 * (alpha 0.1, scale 0.5) instead of the full effect.</p>
 *
 * <p><b>Billboard.</b> The original built the quad corners from
 * {@code ActiveRenderInfo} basis vectors and rotated them about the
 * viewer→node axis by {@code angle}; the port uses the modern equivalent —
 * camera-space corners rotated about the view axis, rotated into the world by
 * {@code camera.rotation()} (the {@code EldritchPortalBlockEntityRenderer}
 * idiom). Corner/UV pairing mirrors {@code UtilsFX.renderFacingStrip}
 * exactly: BL→(u1,v1), TL→(u1,v0), TR→(u0,v0), BR→(u0,v1).</p>
 */
public class NodeBlockEntityRenderer implements BlockEntityRenderer<TileNode> {

    public NodeBlockEntityRenderer(final BlockEntityRendererProvider.Context context) {
        // The camera is read at render time (Minecraft.getInstance()), so the
        // provider context is not retained — headless unit tests can construct
        // the renderer without a live client.
    }

    @Override
    public void render(final TileNode tile, final float partialTick, final PoseStack pose,
            final MultiBufferSource buffers, final int packedLight, final int packedOverlay) {
        final Minecraft minecraft = Minecraft.getInstance();
        final Player viewer = minecraft.player;
        if (viewer == null || tile.getLevel() == null) {
            return;
        }
        final ItemStack helmet = viewer.getItemBySlot(EquipmentSlot.HEAD);
        final ItemStack held = viewer.getItemInHand(InteractionHand.MAIN_HAND);
        final boolean helmetReveal = NodeReveal.revealsViaHelmet(helmet, viewer);
        final boolean reveal = helmetReveal || NodeReveal.isThaumometer(held);
        final double viewDistance = helmetReveal
                ? NodeWorldArt.VIEW_DISTANCE : NodeWorldArt.THAUMOMETER_VIEW_DISTANCE;

        final long nt = System.nanoTime();
        final int frame = NodeWorldArt.frame(nt, tile.getBlockPos().getX());
        final var aspects = tile.renderAspects();

        if (!aspects.isEmpty() && reveal) {
            final double distance = viewer.position().distanceTo(
                    Vec3.atCenterOf(tile.getBlockPos()));
            if (distance > viewDistance) {
                return; // original returns past the view distance (L50-52)
            }
            float alpha = NodeWorldArt.distanceAlpha(viewDistance, distance);
            alpha = NodeWorldArt.modifierAlpha(alpha,
                    NodeModifier.fromId(tile.renderModifier()), viewer.tickCount);

            final int aspectCount = aspects.size();
            int count = 0;
            float angle = 0.0F;
            for (final var entry : aspects.entrySet()) {
                final Aspect aspect = Aspect.getAspect(entry.getKey());
                if (aspect == null) {
                    continue;
                }
                float aspectAlpha = alpha;
                if (aspect.getBlend() == NodeWorldArt.BLEND_ONE) {
                    aspectAlpha *= NodeWorldArt.BLEND_ONE_ALPHA_BOOST;
                }
                final float scale = NodeWorldArt.aspectScale(viewer.tickCount, count,
                        entry.getValue(), 1.0F);
                angle = NodeWorldArt.aspectAngle(nt / NodeWorldArt.TIME_NANOS, count);
                stripQuad(buffers, pose, frame, 0, scale,
                        NodeWorldArt.aspectAlpha(aspectAlpha, aspectCount), angle,
                        aspect.getColor(), true);
                count++;
            }

            final NodeType type = NodeType.fromId(tile.renderNodeType());
            float typeScale = NodeWorldArt.typeScale(
                    NodeWorldArt.averageVis(aspects.values()), 1.0F)
                    * NodeWorldArt.typeScaleMultiplier(type);
            float typeAngle = angle;
            if (type == NodeType.UNSTABLE) {
                typeAngle = 0.0F; // original zeroes the angle for UNSTABLE (L129)
            }
            stripQuad(buffers, pose, frame, NodeWorldArt.typeStrip(type), typeScale,
                    alpha, typeAngle, NodeWorldArt.TYPE_COLOR, true);
        } else {
            // The original's else branch (L157-169): faint magenta strip,
            // depth test kept on.
            stripQuad(buffers, pose, frame, NodeWorldArt.FAINT_STRIP,
                    NodeWorldArt.FAINT_SCALE, NodeWorldArt.FAINT_ALPHA, 0.0F,
                    NodeWorldArt.FAINT_COLOR, false);
        }
    }

    /**
     * One billboard strip quad: camera-space corners rotated about the view
     * axis by {@code angle}, UV window = frame column x strip row on the
     * 32x32 sheet, corner/UV pairing per {@code UtilsFX.renderFacingStrip}.
     */
    private void stripQuad(final MultiBufferSource buffers, final PoseStack pose,
            final int frame, final int strip, final float scale, final float alpha,
            final float angle, final int color, final boolean revealed) {
        final Quaternionf camera =
                Minecraft.getInstance().getEntityRenderDispatcher().camera.rotation();
        final float cos = Mth.cos(angle);
        final float sin = Mth.sin(angle);
        final float u0 = NodeWorldArt.frameU0(frame);
        final float u1 = NodeWorldArt.frameU1(frame);
        final float v0 = NodeWorldArt.stripV0(strip);
        final float v1 = NodeWorldArt.stripV1(strip);
        final int a = Math.clamp((int) (alpha * 255.0F), 0, 255);
        final int r = (color >> 16) & 0xFF;
        final int g = (color >> 8) & 0xFF;
        final int b = color & 0xFF;

        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        final Matrix4f matrix = pose.last().pose();
        final VertexConsumer consumer = buffers.getBuffer(
                revealed ? NodeRenderTypes.nodeStripReveal() : NodeRenderTypes.nodeStripFaint());
        // Camera-space corners (BL, TL, TR, BR) rotated about the view axis,
        // then into the world by camera.rotation() — the renderFacingStrip
        // corner/UV table: BL->(u1,v1) TL->(u1,v0) TR->(u0,v0) BR->(u0,v1).
        corner(consumer, matrix, camera, cos, sin, -scale, -scale, u1, v1, r, g, b, a);
        corner(consumer, matrix, camera, cos, sin, -scale, scale, u1, v0, r, g, b, a);
        corner(consumer, matrix, camera, cos, sin, scale, scale, u0, v0, r, g, b, a);
        corner(consumer, matrix, camera, cos, sin, scale, -scale, u0, v1, r, g, b, a);
        pose.popPose();
    }

    private static void corner(final VertexConsumer consumer, final Matrix4f matrix,
            final Quaternionf camera, final float cos, final float sin,
            final float sx, final float sy, final float u, final float v,
            final int r, final int g, final int b, final int a) {
        final float rx = sx * cos - sy * sin;
        final float ry = sx * sin + sy * cos;
        final Vector3f off = camera.transform(new Vector3f(rx, ry, 0.0F));
        consumer.addVertex(matrix, off.x(), off.y(), off.z())
                .setUv(u, v)
                .setColor(r, g, b, a)
                .setLight(LightTexture.FULL_BRIGHT); // tessellator drew unlit (220)
    }

    /** The original TESR drew at the cell centre; keep the box tight. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox(final TileNode tile) {
        return new net.minecraft.world.phys.AABB(tile.getBlockPos()).inflate(1.0);
    }
}
