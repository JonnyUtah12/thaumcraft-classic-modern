package com.jonnyutah12.thaumcraftclassic.client.render;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogEldritchRealm;
import com.jonnyutah12.thaumcraftclassic.items.ItemEldritchObject;
import com.jonnyutah12.thaumcraftclassic.render.art.EldritchWorldArt;
import com.jonnyutah12.thaumcraftclassic.tiles.TileEldritchLock;
import com.jonnyutah12.thaumcraftclassic.world.outerlands.EldritchRealmValues;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.joml.Vector3f;

import java.util.WeakHashMap;

/**
 * The eldritch lock's world renderer (TC-M7-01-r7b / t_990609a0 — the
 * tile-driven art BD-62 deferred): the tunnel-cube column, the floating Runed
 * Tablet, the facing-side {@code deco_2} icon and the 5x5 tunnel window, per
 * {@code TileEldritchLockRenderer.java:41-124}.
 *
 * <p><b>Per-face icon.</b> The original swapped the block's faces through
 * {@code BlockEldritch.getIconForFace} (meta 8: {@code deco_2} on the side the
 * tile faces, {@code deco_3} on every other side, {@code BlockEldritch.java:91-104}).
 * The port ships the static model as the {@code deco_3} cube (the original's
 * other-side answer) and this renderer draws the {@code deco_2} quad on the
 * facing side just outside the block face — the mirror pane's standoff
 * pattern, the same class of tile-driven face art the valve wheel precedent
 * put on the BER instead of the blockstate.</p>
 *
 * <p><b>The client fuse.</b> The original's {@code updateTick} ran on both
 * sides, so the client kept its own {@code count} copy ({@code TileEldritchLock.java:40-48});
 * 1.21.1 has no client BE ticker, so the render hook drives
 * {@link TileEldritchLock#clientTick()} at the original's 20 Hz cadence (the
 * crystallizer/tube-family precedent). The pump sound stays the server
 * ticker's (already shipped) — the original's client-local {@code playSound}
 * was the same audio the server broadcast.</p>
 *
 * <p><b>The tunnel window.</b> The original's 16-layer GL-texgen parallax
 * reduces to the two published sheets drawn as flat full-bright quads at the
 * original's plane position (block centre on the facing axis, -2..+3 across)
 * — the mirror portal's reduction, BD-58 class; the parallax scroll, the
 * per-layer random tints and the texgen projection are the recorded deltas.
 * Beyond the original's 512 {@code inrange} gate the window collapses to the
 * original's else-branch: one grey {@code particlefield32} quad.
 * The tablet rides {@code ItemRenderer.renderStatic} FIXED (the focal
 * manipulator's world-item route) instead of the original's
 * {@code EntityItem + RenderItem.customEntityItem3d} cube draw.</p>
 */
@OnlyIn(Dist.CLIENT)
public final class EldritchLockBlockEntityRenderer implements BlockEntityRenderer<TileEldritchLock> {

    /** Per-tile wall-clock stamp of the last driven client tick (tube-family gate). */
    private final WeakHashMap<TileEldritchLock, Long> lastTickMs = new WeakHashMap<>();

    /** The original's cached {@code ItemStack(itemEldritchObject, 1, 2)} (:46-48). */
    private ItemStack tabletStack;

    public EldritchLockBlockEntityRenderer(final BlockEntityRendererProvider.Context context) {
        // The plan reads the tile every frame; the context is unused.
    }

    @Override
    public void render(final TileEldritchLock tile, final float partialTick, final PoseStack pose,
            final MultiBufferSource buffers, final int packedLight, final int packedOverlay) {
        final long now = System.currentTimeMillis();
        final Long stamp = lastTickMs.get(tile);
        if (stamp == null || now - stamp >= EldritchWorldArt.TICK_INTERVAL_MS) {
            lastTickMs.put(tile, now);
            tile.clientTick();
        }
        final Direction facing = Direction.from3DDataValue(tile.getFacing());
        // The original's animation clock: the client player's ticksExisted +
        // partialTick (TileEldritchLockRenderer.java:51) — a per-player phase.
        final float clock = Minecraft.getInstance().player == null
                ? 0.0F : Minecraft.getInstance().player.tickCount + partialTick;

        renderCubeColumn(tile, clock, facing, pose, buffers, packedLight, packedOverlay);
        if (tile.count >= 0) {
            renderTablet(tile, facing, pose, buffers, packedLight, packedOverlay);
        }
        renderFacingIcon(facing, pose, buffers, packedLight, packedOverlay);
        if (EldritchWorldArt.lockHasTunnelPlane(tile.getFacing())) {
            // The original's inrange gate (TileEldritchLockRenderer.java:45):
            // beyond it every drawPlane* collapses to one grey particlefield32
            // quad instead of the 16-layer parallax pass.
            final var player = Minecraft.getInstance().player;
            final boolean inrange = player != null && player.distanceToSqr(
                    tile.getBlockPos().getX() + 0.5, tile.getBlockPos().getY() + 0.5,
                    tile.getBlockPos().getZ() + 0.5) < EldritchWorldArt.INRANGE_DISTANCE_SQ;
            renderTunnelWindow(facing, inrange, pose, buffers);
        }
    }

    /**
     * The original's first pass ({@code :52-77}): four rotations about the
     * facing axis, each a column of {@code ModelCube} boxes stepping
     * {@code 0.25 + 0.5a} along the rotated +Y, width oscillating with the
     * player clock, the column shrinking as the fuse burns
     * ({@code a < 5 - (count + u*5)/20}). The sheet is a direct path; the
     * original rendered with GL lighting on, so the quads ride the tile's
     * world light (not full-bright).
     */
    private void renderCubeColumn(final TileEldritchLock tile, final float clock, final Direction facing,
            final PoseStack pose, final MultiBufferSource buffers,
            final int packedLight, final int packedOverlay) {
        final VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutout(EldritchWorldArt.CUBE_TEXTURE));
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        final Vector3f axis = new Vector3f(facing.getStepX(), facing.getStepY(), facing.getStepZ());
        for (int u = 0; u < EldritchWorldArt.CUBE_COLUMN_ROTATIONS; u++) {
            pose.pushPose();
            pose.mulPose(Axis.of(axis).rotationDegrees(90.0F * u));
            for (int a = 1; a < EldritchWorldArt.cubeColumnLimit(tile.count, u); a++) {
                pose.pushPose();
                pose.translate(0.0F, EldritchWorldArt.cubeColumnHeight(a), 0.0F);
                final float w = EldritchWorldArt.cubeWidth(clock, a, u);
                pose.scale(0.5F + w, 0.5F, 0.5F + w);
                MachineBoxTessellation.box(pose, consumer, EldritchWorldArt.CUBE_BOX,
                        packedLight, packedOverlay);
                pose.popPose();
            }
            pose.popPose();
        }
        pose.popPose();
    }

    /**
     * The original's tablet pass ({@code :78-104}, gated {@code count >= 0}):
     * the Runed Tablet floating at the facing side's anchor, yawed per facing,
     * no bob (the original's {@code hoverStart = 0}). The FIXED display
     * context lays the item flat exactly as the original's EntityItem draw
     * did; the {@code customEntityItem3d} cube treatment is the recorded
     * delta (the focal manipulator's focus is the same substitution).
     */
    private void renderTablet(final TileEldritchLock tile, final Direction facing,
            final PoseStack pose, final MultiBufferSource buffers,
            final int packedLight, final int packedOverlay) {
        if (tabletStack == null) {
            tabletStack = new ItemStack(CatalogEldritchRealm.ITEM_ELDRITCH_OBJECT.get());
            ItemEldritchObject.setStoredMeta(tabletStack, EldritchRealmValues.OBJECT_TABLET);
        }
        pose.pushPose();
        pose.translate(0.5F + facing.getStepX() * EldritchWorldArt.TABLET_OFFSET,
                EldritchWorldArt.TABLET_Y,
                0.5F + facing.getStepZ() * EldritchWorldArt.TABLET_OFFSET);
        pose.mulPose(Axis.YP.rotationDegrees(EldritchWorldArt.tabletYawDegrees(tile.getFacing())));
        Minecraft.getInstance().getItemRenderer().renderStatic(tabletStack, ItemDisplayContext.FIXED,
                packedLight, OverlayTexture.NO_OVERLAY, pose, buffers, tile.getLevel(), 0);
        pose.popPose();
    }

    /**
     * The facing-side {@code deco_2} quad — the original's
     * {@code getIconForFace} answer for the facing side, drawn just outside
     * the block face (the mirror pane's standoff). The static model ships
     * {@code deco_3} on every face, so the other five faces already answer
     * like the original.
     */
    private void renderFacingIcon(final Direction facing, final PoseStack pose,
            final MultiBufferSource buffers, final int packedLight, final int packedOverlay) {
        final TextureAtlasSprite sprite = Minecraft.getInstance()
                .getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(EldritchWorldArt.DECO_2_SPRITE);
        final VertexConsumer consumer = buffers.getBuffer(RenderType.translucent());
        final float s = 0.001F;
        switch (facing) {
            case DOWN -> quad(pose, consumer, sprite, 0.0F, -s, 0.0F, 1.0F, -s, 1.0F, facing, packedLight, packedOverlay);
            case UP -> quad(pose, consumer, sprite, 0.0F, 1.0F + s, 0.0F, 1.0F, 1.0F + s, 1.0F, facing, packedLight, packedOverlay);
            case NORTH -> quad(pose, consumer, sprite, 0.0F, 0.0F, -s, 1.0F, 1.0F, -s, facing, packedLight, packedOverlay);
            case SOUTH -> quad(pose, consumer, sprite, 0.0F, 0.0F, 1.0F + s, 1.0F, 1.0F, 1.0F + s, facing, packedLight, packedOverlay);
            case WEST -> quad(pose, consumer, sprite, -s, 0.0F, 0.0F, -s, 1.0F, 1.0F, facing, packedLight, packedOverlay);
            case EAST -> quad(pose, consumer, sprite, 1.0F + s, 0.0F, 0.0F, 1.0F + s, 1.0F, 1.0F, facing, packedLight, packedOverlay);
            default -> { }
        }
    }

    /**
     * The 5x5 tunnel window at the block centre on the facing axis
     * ({@code :106-123}: every {@code drawPlane*} here uses offset 0.5, so
     * the plane sits mid-block, spanning -2..+3 across). tunnel.png alpha-
     * blends under the additive particlefield sheet, both full-bright (the
     * original drew them with lighting off), visible from both sides — the
     * mirror's answer to the original's per-function winding.
     */
    private void renderTunnelWindow(final Direction facing, final boolean inrange,
            final PoseStack pose, final MultiBufferSource buffers) {
        pose.pushPose();
        final float c = EldritchWorldArt.LOCK_PLANE_AXIS_CENTER;
        final float lo = EldritchWorldArt.LOCK_PLANE_MIN;
        final float hi = EldritchWorldArt.LOCK_PLANE_MAX;
        final boolean axisZ = facing.getAxis() == Direction.Axis.Z;
        final Direction normal = axisZ ? Direction.SOUTH : Direction.EAST;
        final float x0 = axisZ ? lo : c;
        final float y0 = lo;
        final float z0 = axisZ ? c : lo;
        final float x1 = axisZ ? hi : c;
        final float y1 = hi;
        final float z1 = axisZ ? c : hi;
        if (!inrange) {
            // The original's else-branch: one particlefield32 quad, grey 0.5,
            // alpha 180, full-bright (the drawPlane* far-view stand-in).
            final VertexConsumer far =
                    buffers.getBuffer(RenderType.entityTranslucent(EldritchWorldArt.PARTICLE_FIELD32_TEXTURE));
            quadNewEntity(pose, far, 0.0F, 0.0F, 1.0F, 1.0F,
                    x0, y0, z0, x1, y1, z1, normal, LightTexture.FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY, false,
                    EldritchWorldArt.FIELD32_TINT, EldritchWorldArt.FIELD32_TINT,
                    EldritchWorldArt.FIELD32_TINT, EldritchWorldArt.FIELD32_ALPHA);
            pose.popPose();
            return;
        }
        final VertexConsumer tunnel = buffers.getBuffer(RenderType.entityTranslucent(EldritchWorldArt.TUNNEL_TEXTURE));
        final VertexConsumer field = buffers.getBuffer(EldritchRenderTypes.particleFieldAdditive());
        quadNewEntity(pose, tunnel, 0.0F, 0.0F, 1.0F, 1.0F,
                x0, y0, z0, x1, y1, z1, normal, LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY, false, 255, 255, 255, 255);
        quadAdditive(pose, field, x0, y0, z0, x1, y1, z1, normal);
        pose.popPose();
    }

    // ------------------------------------------------------------- geometry

    /**
     * A sprite-textured quad on the plane spanning the given extents, wound
     * counter-clockwise seen from {@code normal} (the mirror's quadFace table,
     * single-sided).
     */
    private static void quad(final PoseStack pose, final VertexConsumer consumer, final TextureAtlasSprite sprite,
            final float x0, final float y0, final float z0, final float x1, final float y1, final float z1,
            final Direction normal, final int light, final int overlay) {
        quadNewEntity(pose, consumer, sprite.getU0(), sprite.getV0(), sprite.getU1(), sprite.getV1(),
                x0, y0, z0, x1, y1, z1, normal, light, overlay, false, 255, 255, 255, 255);
    }

    /**
     * One textured quad on an axis plane in the entity vertex format, corners
     * wound counter-clockwise seen from {@code normal}; {@code doubleSided}
     * re-emits the corners reversed with a flipped normal (the mirror's
     * answer to the original's {@code glDisable(GL_CULL_FACE)}).
     */
    private static void quadNewEntity(final PoseStack pose, final VertexConsumer consumer,
            final float u0, final float v0, final float u1, final float v1,
            final float x0, final float y0, final float z0, final float x1, final float y1, final float z1,
            final Direction normal, final int light, final int overlay, final boolean doubleSided,
            final int r, final int g, final int b, final int a) {
        final float[][] corners = corners(normal, x0, y0, z0, x1, y1, z1);
        final float[] us = {u0, u1, u1, u0};
        final float[] vs = {v1, v1, v0, v0};
        final org.joml.Matrix4f matrix = pose.last().pose();
        for (int side = 0; side < (doubleSided ? 2 : 1); side++) {
            for (int corner = 0; corner < 4; corner++) {
                final int at = side == 1 ? 3 - corner : corner;
                final float[] c = corners[at];
                consumer.addVertex(matrix, c[0], c[1], c[2])
                        .setUv(us[corner], vs[corner])
                        .setColor(r, g, b, a)
                        .setLight(light)
                        .setOverlay(overlay)
                        .setNormal(pose.last(),
                                side == 1 ? -normal.getStepX() : normal.getStepX(),
                                side == 1 ? -normal.getStepY() : normal.getStepY(),
                                side == 1 ? -normal.getStepZ() : normal.getStepZ());
            }
        }
    }

    /**
     * The additive particlefield quad: the custom type's vertex format is
     * POSITION_COLOR_TEX_LIGHTMAP (no overlay/normal attributes), so the
     * double-sided pass is the reversed winding alone.
     */
    private static void quadAdditive(final PoseStack pose, final VertexConsumer consumer,
            final float x0, final float y0, final float z0, final float x1, final float y1, final float z1,
            final Direction normal) {
        final float[][] corners = corners(normal, x0, y0, z0, x1, y1, z1);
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

    private static float[][] corners(final Direction normal,
            final float x0, final float y0, final float z0, final float x1, final float y1, final float z1) {
        return switch (normal) {
            case SOUTH -> new float[][] {{x0, y0, z0}, {x1, y0, z0}, {x1, y1, z0}, {x0, y1, z0}};
            case NORTH -> new float[][] {{x1, y0, z1}, {x0, y0, z1}, {x0, y1, z1}, {x1, y1, z1}};
            case EAST -> new float[][] {{x1, y0, z0}, {x1, y0, z1}, {x1, y1, z1}, {x1, y1, z0}};
            case WEST -> new float[][] {{x0, y0, z1}, {x0, y0, z0}, {x0, y1, z0}, {x0, y1, z1}};
            case UP -> new float[][] {{x0, y1, z0}, {x1, y1, z0}, {x1, y1, z1}, {x0, y1, z1}};
            case DOWN -> new float[][] {{x0, y0, z1}, {x1, y0, z1}, {x1, y0, z0}, {x0, y0, z0}};
        };
    }

    /** The original's render box: the cell inflated 2.25 ({@code TileEldritchLock.java:41-44}). */
    @Override
    public AABB getRenderBoundingBox(final TileEldritchLock tile) {
        return new AABB(tile.getBlockPos()).inflate(EldritchWorldArt.LOCK_RENDER_INFLATE);
    }
}
