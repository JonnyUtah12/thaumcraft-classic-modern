package com.jonnyutah12.thaumcraftclassic.client.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import org.joml.Matrix4f;

/**
 * The beacon-beam quad vertex chain shared by the two portal renderers
 * ({@code RenderCultistPortal} and {@code EldritchPortalBlockEntityRenderer}).
 *
 * <p><b>Why this exists (crash-2026-12-28_10.14.31).</b> Placing the cultist
 * portal spawn egg crashed the client the moment the entity rendered:
 * {@code IllegalStateException: Missing elements in vertex: Normal} from
 * {@code BufferBuilder.endLastVertex}. Measured against the exact runtime:
 * {@code RenderType.beaconBeam} on MC 1.21.1 / NeoForge 21.1.259 is created
 * with {@code DefaultVertexFormat.BLOCK} — elements Position, Color, UV0,
 * UV2, Normal plus padding — and a vertex that omits the Normal fails the
 * format check. Vanilla's own beacon-beam writer ({@code BeaconRenderer
 * .addVertex}) sets position, color, uv, light and {@code setNormal(pose, 0,
 * 1, 0)}; the port's renderers had omitted the normal, so the first in-world
 * draw of either portal crashed. Headless game tests cannot see this (no
 * client render pass), which is why it reached the playtest jar.
 *
 * <p>The normal is format satisfaction only — the beacon-beam shader is an
 * unlit additive pass and never reads it — so the vanilla constant
 * {@code (0, 1, 0)} is used verbatim.
 */
public final class BeaconQuadVertex {

    private BeaconQuadVertex() {
    }

    /**
     * Writes one beacon-beam quad vertex: position, opaque-white color at
     * {@code alpha}, texture coordinates, full-bright light, and the normal
     * the BLOCK format requires. Mirrors {@code BeaconRenderer.addVertex}
     * call-for-call.
     */
    public static void write(final VertexConsumer buffer, final Matrix4f matrix,
            final float x, final float y, final float z,
            final float u, final float v, final int alpha) {
        buffer.addVertex(matrix, x, y, z)
                .setColor(255, 255, 255, alpha) // glColor4f(1,1,1,alpha)
                .setUv(u, v)
                .setLight(LightTexture.FULL_BRIGHT) // the tessellator drew unlit
                .setNormal(0.0F, 1.0F, 0.0F); // BLOCK format requires it; shader ignores it (vanilla: 0,1,0)
    }
}