package com.jonnyutah12.thaumcraftclassic.client.render;

import com.jonnyutah12.thaumcraftclassic.blocks.BlockMirror;
import com.jonnyutah12.thaumcraftclassic.render.art.MirrorWorldArt;
import com.jonnyutah12.thaumcraftclassic.tiles.TileMirror;
import com.jonnyutah12.thaumcraftclassic.tiles.TileMirrorEssentia;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.joml.Matrix4f;

/**
 * The mirror's world tile-entity renderer (BD-58 slice 4, t_9a611ffb, route
 * D-024 scene 5: the frame is a shipped static model, the pane + portal are a
 * TER riding the tile's link state).
 *
 * <p>1.7.10 registered <b>one</b> {@code TileMirrorRenderer} for <b>both</b>
 * mirror tile classes ({@code ClientProxy.java:496-498}); this renderer binds
 * to {@link BlockEntity} and reads the link from whichever mirror it is handed,
 * so the port mirrors that one-renderer-for-both design. {@code
 * TileMirror}/{@code TileMirrorEssentia} are siblings (both extend
 * {@code BlockEntity}, as in the reference); {@code instability} is a
 * {@code TileMirror} field only, so an essentia mirror never jitters.</p>
 *
 * <p>Every visual value comes from {@link MirrorWorldArt}'s plan, which reads
 * the live tile: {@code isLinkValidSimple()} swaps the pane
 * ({@code mirrorpanetrans} linked / {@code mirrorpane} unlinked,
 * {@code TileMirrorRenderer.java:619-629}), {@code instability} drives the
 * pane jitter ({@code :578-582}), and the facing ({@code meta % 6}) orients
 * the quads. The 16-layer GL-texgen portal parallax is reduced to the two real
 * published textures drawn as quads at the original's inset
 * ({@code p = 0.1875F}, {@code :41}); BD-58 records the parallax + blend
 * deltas.</p>
 *
 * <p><b>Sprite publication (D-004 / the block atlas).</b> The pane sprites are
 * under {@code textures/block/}, so 1.21.1's block-atlas directory source
 * publishes them automatically and they resolve here. The portal sprites are
 * the original's {@code misc/tunnel} + {@code misc/particlefield} sheets,
 * which are NOT block materials on their own: the overlay's build-time
 * block-atlas publication copy (build.gradle {@code blockAtlasPublications},
 * t_bd90fb69; paired {@code docs/asset-mapping.csv} atlas rows) lands them at
 * {@code textures/block/tunnel.png} + {@code textures/block/particlefield.png}
 * (+ its .mcmeta), and {@link MirrorWorldArt} names those ids. {@link
 * #isMissing} still guards every lookup: the code-only jar carries no textures
 * at all, so every sprite resolves to the missing sprite there and the portal
 * is skipped rather than drawn as missingno. The pane always draws when its
 * sprite resolves; the portal draws only when both of its sprites resolve.</p>
 *
 * <p>Light: the panes and portal ride {@link LightTexture#FULL_BRIGHT}, the
 * 1.21.1 form of the original's fullbright overlay pass. Double-sided emission
 * re-emits the corners reversed — the 1.21.1 answer to the original's
 * {@code glDisable(GL_CULL_FACE)} around these quads.</p>
 */
@OnlyIn(Dist.CLIENT)
public final class MirrorBlockEntityRenderer implements BlockEntityRenderer<BlockEntity> {

    /** Packed fullbright for the overlay-style layers. */
    private static final int FULL_BRIGHT = LightTexture.FULL_BRIGHT;

    public MirrorBlockEntityRenderer(final BlockEntityRendererProvider.Context context) {
        // The plan reads the tile every frame; the context is unused.
    }

    @Override
    public void render(final BlockEntity tile, final float partialTick, final PoseStack pose,
            final MultiBufferSource buffers, final int packedLight, final int packedOverlay) {
        // One renderer serves BOTH tile classes (ClientProxy.java:496-498), so
        // it binds to BlockEntity and reads the link from whichever mirror it
        // was handed. instability is a TileMirror field only (TileMirrorEssentia
        // has no such field in the reference), so an essentia mirror never jitters.
        final boolean linked;
        final int instability;
        if (tile instanceof TileMirror mirror) {
            linked = mirror.isLinkValidSimple();
            instability = mirror.instability;
        } else if (tile instanceof TileMirrorEssentia essentia) {
            linked = essentia.isLinkValidSimple();
            instability = 0;
        } else {
            return;
        }

        final float jitter = tile.getLevel() == null ? 0.0F
                : MirrorWorldArt.jitter(instability, tile.getLevel().random.nextFloat());
        final MirrorWorldArt.Plan plan = MirrorWorldArt.plan(linked, jitter);
        final Direction facing = BlockMirror.facingFor(
                tile.getBlockState().getValue(BlockMirror.VARIANT));

        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(facing.getRotation());

        if (linked) {
            // The portal box, centred, inset p = 0.1875; tunnel on the four
            // sides, particlefield top + bottom, fullbright
            // (TileMirrorRenderer.java:41-60). The portal sprites are the
            // original's misc/ sheets, published under textures/block/ by the
            // build-time atlas copy (t_bd90fb69) so the block atlas resolves
            // them; the missing-sprite guard still skips the portal on a
            // code-only jar (no textures at all) rather than draw missingno.
            final TextureAtlasSprite tunnel = sprite(plan.tunnelSprite());
            final TextureAtlasSprite field = sprite(plan.fieldSprite());
            if (!isMissing(tunnel) && !isMissing(field)) {
                final float a = MirrorWorldArt.PORTAL_INSET - 0.5F;
                final float b = 0.5F - MirrorWorldArt.PORTAL_INSET;
                final VertexConsumer tunnelBuf = buffers.getBuffer(RenderType.translucent());
                quadFace(pose, tunnelBuf, tunnel, a, a, b, b, b, b,
                        Direction.SOUTH, FULL_BRIGHT, 0, true);
                quadFace(pose, tunnelBuf, tunnel, a, a, a, b, b, a,
                        Direction.NORTH, FULL_BRIGHT, 0, true);
                quadFace(pose, tunnelBuf, tunnel, b, a, a, b, b, b,
                        Direction.EAST, FULL_BRIGHT, 0, true);
                quadFace(pose, tunnelBuf, tunnel, a, a, a, a, b, b,
                        Direction.WEST, FULL_BRIGHT, 0, true);
                final VertexConsumer fieldBuf = buffers.getBuffer(RenderType.translucent());
                quadFace(pose, fieldBuf, field, a, b, a, b, b, b,
                        Direction.UP, FULL_BRIGHT, 0, true);
                quadFace(pose, fieldBuf, field, a, a, a, b, a, b,
                        Direction.DOWN, FULL_BRIGHT, 0, true);
            }
        }

        // The pane quad at the 0.02 (+ jitter) standoff from the facing face
        // (TileMirrorRenderer.java:617-629), centred on the cell. The pane is a
        // block/ texture, so it resolves from the block atlas; guard anyway so a
        // code-only jar never draws missingno.
        final TextureAtlasSprite pane = sprite(plan.paneSprite());
        if (!isMissing(pane)) {
            final VertexConsumer paneBuf = buffers.getBuffer(RenderType.translucent());
            quadFace(pose, paneBuf, pane,
                    -0.5F, -0.5F, plan.paneOffset(),
                    0.5F, 0.5F, plan.paneOffset(), Direction.SOUTH,
                    FULL_BRIGHT, packedOverlay, true);
        }
        pose.popPose();
    }

    /**
     * A sprite from the block atlas. 1.21.1 exposes the atlas as a lookup
     * function ({@code Minecraft#getTextureAtlas}); every sprite id here is a
     * published {@code docs/asset-mapping.csv} row (D-005).
     */
    private static TextureAtlasSprite sprite(final ResourceLocation id) {
        return Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(id);
    }

    /** True when the atlas resolved the id to its missing-texture sprite. */
    private static boolean isMissing(final TextureAtlasSprite sprite) {
        return sprite.contents().name().equals(MissingTextureAtlasSprite.getLocation());
    }

    /**
     * An axis-aligned quad facing {@code normal}, corners given in the current
     * space, white. {@code doubleSided} re-emits the corners reversed with a
     * flipped normal — the 1.21.1 answer to the original's
     * {@code glDisable(GL_CULL_FACE)} around these quads.
     */
    private static void quadFace(final PoseStack pose, final VertexConsumer consumer,
            final TextureAtlasSprite sprite,
            final float x0, final float y0, final float z0,
            final float x1, final float y1, final float z1,
            final Direction normal, final int light, final int overlay, final boolean doubleSided) {
        final Matrix4f matrix = pose.last().pose();
        final float u0 = sprite.getU0();
        final float u1 = sprite.getU1();
        final float v0 = sprite.getV0();
        final float v1 = sprite.getV1();
        // Corners wound counter-clockwise seen from the side `normal` points at
        // (1.21.1 culls back faces), UVs mapped to the sprite rect.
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
        for (int side = 0; side < (doubleSided ? 2 : 1); side++) {
            final boolean flipped = side == 1;
            for (int corner = 0; corner < 4; corner++) {
                final int at = flipped ? 3 - corner : corner;
                final float[] c = corners[at];
                consumer.addVertex(matrix, c[0], c[1], c[2])
                        .setUv(us[corner], vs[corner])
                        .setColor(255, 255, 255, 255)
                        // 1.21.1's block format carries the lightmap as the UV2
                        // pair (block, sky) and the overlay as its own attribute.
                        .setUv2(light & 0xFFFF, light >> 16 & 0xFFFF)
                        .setOverlay(overlay)
                        .setNormal(pose.last(),
                                flipped ? -normal.getStepX() : normal.getStepX(),
                                flipped ? -normal.getStepY() : normal.getStepY(),
                                flipped ? -normal.getStepZ() : normal.getStepZ());
            }
        }
    }
}