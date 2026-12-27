package com.jonnyutah12.thaumcraftclassic.client.render;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import org.joml.Matrix4f;
import org.junit.jupiter.api.Test;

/**
 * Regression pin for crash-2026-12-28_10.14.31 (cultist portal spawn egg →
 * client crash "Rendering entity in world"): {@code RenderType.beaconBeam} on
 * MC 1.21.1 / NeoForge 21.1.259 is created with {@code DefaultVertexFormat
 * .BLOCK} — elements Position, Color, UV0, UV2, Normal plus padding — and
 * {@code BufferBuilder} throws {@code IllegalStateException: Missing elements
 * in vertex: Normal} for a vertex that omits the normal. The port's two
 * beacon-beam renderers omitted it; vanilla's own writer
 * ({@code BeaconRenderer.addVertex}) sets position, color, uv, light and
 * {@code setNormal(pose, 0, 1, 0)}.
 *
 * <p>This probe drives the shared chain against a real BLOCK-format buffer:
 * the second {@code addVertex} runs {@code endLastVertex} on the first — the
 * exact crash path from the report. Mutation proof: dropping the
 * {@code setNormal} line from {@link BeaconQuadVertex#write} reddens this test
 * with the crash's own exception.
 */
class BeaconQuadVertexTest {

    private static BufferBuilder blockBuffer() {
        return new BufferBuilder(new ByteBufferBuilder(4096), VertexFormat.Mode.QUADS,
                DefaultVertexFormat.BLOCK);
    }

    @Test
    void beaconQuadVertexCompletesEveryBlockFormatElement() {
        final BufferBuilder buffer = blockBuffer();
        final Matrix4f identity = new Matrix4f();
        // one full quad; vertex 2's addVertex validates vertex 1 (the crash path)
        BeaconQuadVertex.write(buffer, identity, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 255);
        BeaconQuadVertex.write(buffer, identity, 1.0F, 0.0F, 0.0F, 1.0F, 0.0F, 255);
        BeaconQuadVertex.write(buffer, identity, 1.0F, 1.0F, 0.0F, 1.0F, 1.0F, 255);
        BeaconQuadVertex.write(buffer, identity, 0.0F, 1.0F, 0.0F, 0.0F, 1.0F, 255);
        assertDoesNotThrow(buffer::buildOrThrow,
                "the beacon-beam BLOCK format requires every element — a vertex missing "
                        + "Normal crashes entity/chunk rendering (crash-2026-12-28_10.14.31)");
    }
}