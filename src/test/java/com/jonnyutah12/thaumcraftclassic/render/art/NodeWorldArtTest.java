package com.jonnyutah12.thaumcraftclassic.render.art;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jonnyutah12.thaumcraftclassic.nodes.NodeModifier;
import com.jonnyutah12.thaumcraftclassic.nodes.NodeType;
import java.util.List;
import net.minecraft.util.Mth;
import org.junit.jupiter.api.Test;

/**
 * Pins the vis node art plan (TC-M5-02-fu): every number the reveal-gated
 * renderer replays, re-checked arithmetically against the original
 * {@code TileNodeRenderer} formulas (the {@code EldritchWorldArtTest}
 * pattern — headless cannot prove pixels, so the math is the proof).
 */
class NodeWorldArtTest {

    @Test
    void sheetConstantsMatchTheOriginal() {
        assertEquals(32, NodeWorldArt.FRAMES, "frames (TileNodeRenderer L47)");
        assertEquals(64.0, NodeWorldArt.VIEW_DISTANCE, "default view distance (L178)");
        assertEquals(48.0, NodeWorldArt.THAUMOMETER_VIEW_DISTANCE, "thaumometer view distance (L197)");
        assertEquals("textures/misc/nodes.png", NodeWorldArt.NODES_TEXTURE.getPath());
        assertEquals("thaumcraft", NodeWorldArt.NODES_TEXTURE.getNamespace());
    }

    @Test
    void frameAndUvWindowMath() {
        // (nt / 40ms + x) % 32 (L79/L164)
        assertEquals(4, NodeWorldArt.frame(40_000_000L, 3));
        assertEquals(0, NodeWorldArt.frame(40_000_000L * 31L + 40_000_000L, 0), "wraps at 32");
        assertEquals(4.0F / 32.0F, NodeWorldArt.frameU0(4), 1e-6);
        assertEquals(5.0F / 32.0F, NodeWorldArt.frameU1(4), 1e-6);
        assertEquals(6.0F / 32.0F, NodeWorldArt.stripV0(6), 1e-6);
        assertEquals(7.0F / 32.0F, NodeWorldArt.stripV1(6), 1e-6);
    }

    @Test
    void typeStripMap() {
        // The switch at L122-142: NORMAL keeps the initialised 1.
        assertEquals(1, NodeWorldArt.typeStrip(NodeType.NORMAL));
        assertEquals(6, NodeWorldArt.typeStrip(NodeType.UNSTABLE));
        assertEquals(2, NodeWorldArt.typeStrip(NodeType.DARK));
        assertEquals(5, NodeWorldArt.typeStrip(NodeType.TAINTED));
        assertEquals(4, NodeWorldArt.typeStrip(NodeType.PURE));
        assertEquals(3, NodeWorldArt.typeStrip(NodeType.HUNGRY));
        assertEquals(0.75F, NodeWorldArt.typeScaleMultiplier(NodeType.HUNGRY), 1e-6,
                "HUNGRY shrinks its strip 0.75 (L140)");
        assertEquals(1.0F, NodeWorldArt.typeScaleMultiplier(NodeType.NORMAL), 1e-6);
    }

    @Test
    void distanceAndModifierAlphas() {
        assertEquals(0.75F, NodeWorldArt.distanceAlpha(64.0, 16.0), 1e-6);
        assertEquals(0.0F, NodeWorldArt.distanceAlpha(64.0, 64.0), 1e-6);
        assertEquals(1.5F, NodeWorldArt.modifierAlpha(1.0F, NodeModifier.BRIGHT, 0), 1e-6);
        assertEquals(0.66F, NodeWorldArt.modifierAlpha(1.0F, NodeModifier.PALE, 0), 1e-6);
        assertEquals(1.0F, NodeWorldArt.modifierAlpha(1.0F, null, 0), 1e-6,
                "no modifier passes through");
        final float fading = NodeWorldArt.modifierAlpha(1.0F, NodeModifier.FADING, 7);
        assertEquals(Mth.sin(7 / 3.0F) * 0.25F + 0.33F, fading, 1e-6,
                "FADING sin(ticks/3)*0.25+0.33 (L64)");
    }

    @Test
    void perAspectStripMath() {
        // scale = sin(ticks/(14-count))*0.25 + 0.5; scale = 0.2 + scale*amount/50 (L96-97)
        assertEquals(0.7F, NodeWorldArt.aspectScale(0.0F, 0, 50, 1.0F), 1e-6);
        assertEquals(0.25F, NodeWorldArt.aspectScale(0.0F, 0, 5, 1.0F), 1e-6);
        assertEquals(1.4F, NodeWorldArt.aspectScale(0.0F, 0, 50, 2.0F), 1e-6, "size scales it");
        // angle = (time % (5000+500*count)) / (5000+500*count) * 2PI (L99)
        assertEquals(0.0F, NodeWorldArt.aspectAngle(5000L, 0), 1e-4);
        assertEquals((float) (Math.PI), NodeWorldArt.aspectAngle(2500L, 0), 1e-4);
        assertEquals(0.0F, NodeWorldArt.aspectAngle(5500L, 1), 1e-4, "period shifts with count");
        // alpha / max(1, size/2) (L101)
        assertEquals(1.0F, NodeWorldArt.aspectAlpha(1.0F, 1), 1e-6);
        assertEquals(2.0F / 3.0F, NodeWorldArt.aspectAlpha(1.0F, 3), 1e-6);
    }

    @Test
    void typeStripScaleAndAverage() {
        assertEquals(15.0F, NodeWorldArt.averageVis(List.of(10, 20)), 1e-6);
        assertEquals(0.0F, NodeWorldArt.averageVis(List.of()), 1e-6);
        assertEquals(0.3F, NodeWorldArt.typeScale(30.0F, 1.0F), 1e-6, "0.1 + avg/150 (L115)");
        assertEquals(0.6F, NodeWorldArt.typeScale(30.0F, 2.0F), 1e-6);
    }

    @Test
    void faintFallbackConstants() {
        // The invisible-node else branch (L165-166): magenta, alpha 0.1, scale 0.5, strip 1.
        assertEquals(1, NodeWorldArt.FAINT_STRIP);
        assertEquals(0.5F, NodeWorldArt.FAINT_SCALE, 1e-6);
        assertEquals(0.1F, NodeWorldArt.FAINT_ALPHA, 1e-6);
        assertEquals(0xFF00FF, NodeWorldArt.FAINT_COLOR);
        assertEquals(0xFF00FF, NodeWorldArt.TYPE_COLOR, "the type strip tints magenta (L143)");
    }

    @Test
    void blendOneBoostMatchesTheOriginalMarker() {
        assertEquals(771, NodeWorldArt.BLEND_ONE, "GL_ONE is the original's blend marker (L84)");
        assertEquals(1.5F, NodeWorldArt.BLEND_ONE_ALPHA_BOOST, 1e-6);
        assertTrue(NodeWorldArt.TIME_NANOS == 5_000_000L, "slow clock nt/5000000 (L72)");
        assertTrue(NodeWorldArt.FRAME_NANOS == 40_000_000L, "frame clock nt/40000000 (L79)");
    }
}
