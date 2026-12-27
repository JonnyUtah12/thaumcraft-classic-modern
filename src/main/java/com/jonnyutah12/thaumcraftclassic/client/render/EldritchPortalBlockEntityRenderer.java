package com.jonnyutah12.thaumcraftclassic.client.render;

import com.jonnyutah12.thaumcraftclassic.render.art.EldritchWorldArt;
import com.jonnyutah12.thaumcraftclassic.tiles.TileEldritchPortal;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.WeakHashMap;

/**
 * The eldritch portal's world renderer (TC-M7-01-r7b / t_990609a0 — the
 * tile-driven art BD-62 deferred; the block ships an air blockstate, so this
 * plane is the portal's only look). Per {@code TileEldritchPortalRenderer}:
 * a camera-facing quad at the cell centre, the 16-frame
 * {@code eldritch_portal.png} strip cycling at 20 fps, sized by the client's
 * open counter — {@code scale = min(5, opencount + f)/5}, {@code scaley =
 * min(30, opencount + f)/30} — alpha 220, no depth write.
 *
 * <p>The billboard rides {@code camera.rotation()} + camera-space corners
 * exactly as {@code RenderCultistPortal} does for the cultist boss's
 * billboard (the same ActiveRenderInfo v1..v4 family), and the no-depth-write
 * alpha blend rides {@code RenderType.beaconBeam} like that precedent. The
 * original's {@code glColor4f(1,0,1)} magenta never reached the rasteriser —
 * the tessellator set its own white — so the quad is white.</p>
 *
 * <p><b>The client open counter.</b> The original incremented
 * {@code opencount} toward 30 in the tile's client branch
 * ({@code TileEldritchPortal.java:46-48}); 1.21.1 has no client BE ticker, so
 * the render hook drives {@link TileEldritchPortal#clientTick()} at the
 * original's 20 Hz cadence (the crystallizer/tube-family precedent). The
 * same branch's {@code thaumcraft:evilportal} sparkle every 250 ticks is an
 * unported particle and rides the FX lane (recorded in the tile's javadoc).</p>
 */
@OnlyIn(Dist.CLIENT)
public final class EldritchPortalBlockEntityRenderer implements BlockEntityRenderer<TileEldritchPortal> {

    /** Per-tile wall-clock stamp of the last driven client tick (tube-family gate). */
    private final WeakHashMap<TileEldritchPortal, Long> lastTickMs = new WeakHashMap<>();

    public EldritchPortalBlockEntityRenderer(final BlockEntityRendererProvider.Context context) {
        // The plan reads the tile every frame; the context is unused.
    }

    @Override
    public void render(final TileEldritchPortal tile, final float partialTick, final PoseStack pose,
            final MultiBufferSource buffers, final int packedLight, final int packedOverlay) {
        if (tile.getLevel() == null) {
            return;
        }
        final long now = System.currentTimeMillis();
        final Long stamp = lastTickMs.get(tile);
        if (stamp == null || now - stamp >= EldritchWorldArt.TICK_INTERVAL_MS) {
            lastTickMs.put(tile, now);
            tile.clientTick();
        }
        final float scale = EldritchWorldArt.portalScale(tile.opencount, partialTick);
        final float scaley = EldritchWorldArt.portalScaleY(tile.opencount, partialTick);
        final float u0 = EldritchWorldArt.portalFrameU0(EldritchWorldArt.portalFrame(System.nanoTime()));
        final float u1 = u0 + EldritchWorldArt.PORTAL_FRAME_U_STEP;

        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        // The corners are built in camera space and rotated into the world by
        // camera.transform (the RenderCultistPortal pattern) — the pose stays
        // unrotated so the matrix keeps its block-relative translation.
        final Quaternionf camera = Minecraft.getInstance().getEntityRenderDispatcher().camera.rotation();
        final Matrix4f matrix = pose.last().pose();
        final VertexConsumer consumer = buffers.getBuffer(EldritchRenderTypes.portalPlane());
        // The original's corner/UV table (TileEldritchPortalRenderer.java:60-69):
        // v1 (-s,-sy)->(u0,1), v2 (-s,sy)->(u1,1), v3 (s,sy)->(u1,0),
        // v4 (s,-sy)->(u0,0) — the frame rides the quad rotated 90 degrees.
        corner(consumer, matrix, camera, -scale, -scaley, u0, 1.0F);
        corner(consumer, matrix, camera, -scale, scaley, u1, 1.0F);
        corner(consumer, matrix, camera, scale, scaley, u1, 0.0F);
        corner(consumer, matrix, camera, scale, -scaley, u0, 0.0F);
        pose.popPose();
    }

    private static void corner(final VertexConsumer consumer, final Matrix4f matrix,
            final Quaternionf camera, final float sx, final float sy, final float u, final float v) {
        final Vector3f off = camera.transform(new Vector3f(sx, sy, 0.0F));
        // The shared beacon-beam chain — including the Normal the BLOCK format
        // requires (crash-2026-12-28_10.14.31); see BeaconQuadVertex.
        BeaconQuadVertex.write(consumer, matrix, off.x(), off.y(), off.z(), u, v,
                EldritchWorldArt.PORTAL_ALPHA);
    }

    /** The original's render box: the cell inflated 1 ({@code TileEldritchPortal.java:26-30}). */
    @Override
    public AABB getRenderBoundingBox(final TileEldritchPortal tile) {
        return new AABB(tile.getBlockPos()).inflate(1.0);
    }
}
