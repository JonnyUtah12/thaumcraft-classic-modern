package com.jonnyutah12.thaumcraftclassic.client;

import com.jonnyutah12.thaumcraftclassic.tiles.TileFocalManipulator;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.PositionalRandomFactory;
import net.minecraft.world.phys.AABB;
import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * TC-M7-04-m3-d FX card (t_672932c2): the focal manipulator GUI's sparkle
 * streams as pure math. Every expected value is the ORIGINAL's literal from
 * {@code reference/decompiled/thaumcraft/thaumcraft/client/gui/
 * GuiFocalManipulator.java} (cited by line in each message) — the port's
 * constants are the mutation surface, never the expectation.
 *
 * <p>The scripted {@link StubRandom} is what makes the roll gates and the draw
 * order pin-able: it answers {@code nextInt}/{@code nextFloat} from queued
 * values and records every call, so a test reads the original's evaluation
 * order directly instead of inferring it from one seeded stream.</p>
 */
class FocalSparklesTest {

    /** A scripted RandomSource: queued answers + a recorded call log. */
    private static final class StubRandom implements RandomSource {
        final List<String> calls = new ArrayList<>();
        private final ArrayDeque<Integer> ints = new ArrayDeque<>();
        private final ArrayDeque<Float> floats = new ArrayDeque<>();

        StubRandom withInts(final int... values) {
            for (final int v : values) {
                ints.add(v);
            }
            return this;
        }

        StubRandom withFloats(final float... values) {
            for (final float v : values) {
                floats.add(v);
            }
            return this;
        }

        @Override
        public RandomSource fork() {
            throw new UnsupportedOperationException("the sparkle math never forks");
        }

        @Override
        public PositionalRandomFactory forkPositional() {
            throw new UnsupportedOperationException("the sparkle math never forks positionally");
        }

        @Override
        public void setSeed(final long seed) {
            throw new UnsupportedOperationException("the sparkle math never reseeds");
        }

        @Override
        public int nextInt() {
            calls.add("nextInt");
            return ints.removeFirst();
        }

        @Override
        public int nextInt(final int bound) {
            calls.add("nextInt:" + bound);
            return ints.removeFirst();
        }

        @Override
        public long nextLong() {
            calls.add("nextLong");
            return 0;
        }

        @Override
        public boolean nextBoolean() {
            calls.add("nextBoolean");
            return false;
        }

        @Override
        public float nextFloat() {
            calls.add("nextFloat");
            return floats.removeFirst();
        }

        @Override
        public double nextDouble() {
            calls.add("nextDouble");
            return 0;
        }

        @Override
        public double nextGaussian() {
            calls.add("nextGaussian");
            return 0;
        }
    }

    // ---------------------------------------------------------------- rolls + cadence

    @Test
    void drainRollIsTheOriginalsOneInSixtySix() {
        // GuiFocalManipulator.java:166 — `world.rand.nextInt(66) == 0`.
        final StubRandom hit = new StubRandom().withInts(0);
        assertTrue(FocalSparkles.drainRoll(hit), "nextInt(66) == 0 rolls a drain sparkle (:166)");
        assertEquals(List.of("nextInt:66"), hit.calls, "the roll is exactly one nextInt(66) draw (:166)");

        final StubRandom miss = new StubRandom().withInts(65);
        assertFalse(FocalSparkles.drainRoll(miss), "nextInt(66) == 65 does not roll");
        assertEquals(FocalSparkles.DRAIN_CHANCE, 66, "the denominator is the original's 66 (:166)");
    }

    @Test
    void idleDeadlineIsCraftingTenIdleFiveHundredPlusRandTwoHundred() {
        // GuiFocalManipulator.java:202 — `time + (size > 0 ? 10 : 500) + rand.nextInt(200)`.
        final StubRandom crafting = new StubRandom().withInts(150);
        assertEquals(1000 + 10 + 150, FocalSparkles.idleDeadline(1000, true, crafting),
                "a crafting device re-arms at +10 ms + rand(200) (:202)");
        assertEquals(List.of("nextInt:200"), crafting.calls, "the jitter is one nextInt(200) draw (:202)");

        final StubRandom idle = new StubRandom().withInts(150);
        assertEquals(1000 + 500 + 150, FocalSparkles.idleDeadline(1000, false, idle),
                "an idle window re-arms at +500 ms + rand(200) (:202)");

        // :201 — `nextSparkle < time` is the due test, and the field starts at 0 (:37).
        assertTrue(FocalSparkles.idleDue(1000, 0), "the original's nextSparkle starts at 0 (:37), so the first frame is due");
        assertFalse(FocalSparkles.idleDue(1000, 1000), "the deadline is strict-less-than (:201)");
        assertFalse(FocalSparkles.idleDue(1000, 1001), "a future deadline is not due");
    }

    // ---------------------------------------------------------------- drain geometry

    @Test
    void drainSparkleIsTheLeadingEdgeFlyingTheIconRowInNineSteps() {
        // GuiFocalManipulator.java:166-173: x = 48 + start (the leading edge
        // AFTER this frame's segment, :165-167), y = 92.0F (:168), the velocity
        // ((46 + rank * 16 - x) / 9, (38 - y) / 9) (:169-170), the aspect's own
        // colour (:172).
        final FocalSparkles.Sparkle s = FocalSparkles.drainSparkle(1000, 10, 2, 0x10E0E0);
        assertEquals(58.0F, s.x(), 0.0F, "x = 48 + start (:167)");
        assertEquals(92.0F, s.y(), 0.0F, "y = 92.0F (:168)");
        // rank 2 -> target x = 46 + 32 = 78; (78 - 58) / 9 = 20/9.
        assertEquals((46 + 2 * 16 - 58) / 9.0F, s.mx(), 0.0F, "mx = (46 + rank*16 - x) / 9 (:169)");
        assertEquals((38 - 92) / 9.0F, s.my(), 0.0F, "my = (38 - y) / 9 (:170)");
        // Nine steps land it on (46 + rank*16, 38) — the applied-icon row.
        assertEquals(78.0F, s.x() + s.mx() * 9, 0.001F, "nine frame steps cover the flight (:169)");
        assertEquals(38.0F, s.y() + s.my() * 9, 0.001F, "nine frame steps cover the flight (:170)");
        // The aspect's colour, channel-exact: 0x10E0E0 -> (16, 224, 224)/255.
        assertEquals(16 / 255.0F, s.r(), 0.0F, "the tint is the aspect's red channel (:172)");
        assertEquals(224 / 255.0F, s.g(), 0.0F, "the tint is the aspect's green channel (:172)");
        assertEquals(224 / 255.0F, s.b(), 0.0F, "the tint is the aspect's blue channel (:172)");
        assertEquals(0, s.frame(), "a fresh sparkle starts at frame 0 (:487)");
        assertEquals(1050, s.nextframe(), "the first advance is now + 50 ms (:491)");
    }

    // ---------------------------------------------------------------- idle geometry

    @Test
    void idleSparkleIsTheOriginalsIconRowRollInDrawOrder() {
        // GuiFocalManipulator.java:203-215: x = 42 + rank * 16 + rand(12)
        // (:207), y = 34 + rand(12) (:208), motion (0, 0) (:209-210),
        // r = 0.5 + rand*0.4 (:211), g = 1 - rand*0.4 (:212), b = 1 - rand*0.4
        // (:213) — evaluated left to right, so the draw order is x jitter,
        // y jitter, red, green, blue.
        final StubRandom rand = new StubRandom().withInts(5, 7).withFloats(0.5F, 0.5F, 0.5F);
        final FocalSparkles.Sparkle s = FocalSparkles.idleSparkle(rand, 1000, 3);
        assertEquals(List.of("nextInt:12", "nextInt:12", "nextFloat", "nextFloat", "nextFloat"),
                rand.calls, "the draw order is the original's argument order (:207-213)");
        assertEquals(42 + 3 * 16 + 5, s.x(), 0.0F, "x = 42 + rank*16 + rand(12) (:207)");
        assertEquals(34 + 7, s.y(), 0.0F, "y = 34 + rand(12) (:208)");
        assertEquals(0.0F, s.mx(), 0.0F, "the idle sparkle does not move (:209)");
        assertEquals(0.0F, s.my(), 0.0F, "the idle sparkle does not move (:210)");
        assertEquals(0.5F + 0.5F * 0.4F, s.r(), 0.0F, "r = 0.5 + rand*0.4 (:211)");
        assertEquals(1.0F - 0.5F * 0.4F, s.g(), 0.0F, "g = 1 - rand*0.4 (:212)");
        assertEquals(1.0F - 0.5F * 0.4F, s.b(), 0.0F, "b = 1 - rand*0.4 (:213)");
        assertEquals(1050, s.nextframe(), "the first advance is now + 50 ms (:491)");
    }

    // ---------------------------------------------------------------- frame walk

    @Test
    void frameWalkStepsFiftyMsAndExpiresAtNine() {
        // GuiFocalManipulator.java:292-303: an elapsed nextframe advances one
        // frame, steps the position by the motion and re-arms at +50 ms; the
        // sparkle is removed once its frame reaches 9 (:299-300).
        final FocalSparkles.Sparkle base =
                new FocalSparkles.Sparkle(10.0F, 20.0F, 1.5F, -2.0F, 0.5F, 0.5F, 0.5F, 0, 1050);
        final FocalSparkles.Sparkle step = FocalSparkles.advance(base, 1100);
        assertEquals(11.5F, step.x(), 0.0F, "the position steps by the motion (:295-296)");
        assertEquals(18.0F, step.y(), 0.0F, "the position steps by the motion (:295-296)");
        assertEquals(1, step.frame(), "the frame advances (:293)");
        assertEquals(1150, step.nextframe(), "the next advance re-arms at +50 ms (:294)");

        FocalSparkles.Sparkle walk = base;
        for (int i = 0; i < 8; i++) {
            walk = FocalSparkles.advance(walk, 1000 + 50L * (i + 1));
        }
        assertEquals(8, walk.frame(), "frames 0..8 draw — eight advances land on 8 (:299)");
        assertFalse(FocalSparkles.expired(walk), "frame 8 is still alive (:299)");
        walk = FocalSparkles.advance(walk, 1450);
        assertEquals(9, walk.frame(), "the ninth advance reaches frame 9 (:299)");
        assertTrue(FocalSparkles.expired(walk), "frame 9 is removed (:299-300)");
        assertEquals(FocalSparkles.LAST_FRAME, 9, "the removal frame is the original's 9 (:299)");
        assertEquals(FocalSparkles.FRAME_MS, 50, "the frame step is the original's 50 ms (:294, :491)");
    }

    // ---------------------------------------------------------------- draw tints

    @Test
    void overlayTintIsTheOriginalsColourAtTheOriginalsAlpha() {
        // GuiFocalManipulator.java:376, :385 — glColor4f(r, g, b, 0.9F) and the
        // per-vertex (r, g, b, 0.9). (int)(0.9 * 255) = 229, the same constant
        // the progress segments ship (ContainerLayout.FOCAL_SEGMENT_ALPHA).
        final FocalSparkles.Sparkle s =
                new FocalSparkles.Sparkle(0, 0, 0, 0, 1.0F, 0.5F, 0.0F, 0, 0);
        assertEquals(0xE5FF8000, FocalSparkles.tint(s),
                "alpha 0.9 -> 229 (0xE5), channels rounded (:376)");
        assertEquals(FocalSparkles.ALPHA, 229, "the sparkle alpha is the original's 0.9 (:376)");
        assertEquals(FocalSparkles.QUAD_HALF, 4, "the quad's vertices span ±4 px (:386-389)");
        assertEquals(FocalSparkles.QUAD_SIZE, 8, "the quad is 8x8 px (:386-389)");
        assertEquals(FocalSparkles.SHEET_V, 112, "the sheet row is v = 0.4375 = 112/256 (:381)");
        assertEquals(FocalSparkles.SHEET_CELL, 16, "the cell is 0.0624375 * 256 = 16 px (:380)");
    }

    @Test
    void codeOnlyStandInIsABrighterTintAtAReducedAlpha() {
        // The card's recorded choice (t_672932c2): the additive
        // glBlendFunc(770, 1) has no 1.21.1 GUI path (the BD-54 family), so the
        // code-only jar — no particle-sheet bytes (D-004) — stands the sparkle
        // in with a brighter tint at a reduced alpha.
        final FocalSparkles.Sparkle s =
                new FocalSparkles.Sparkle(0, 0, 0, 0, 0.0F, 0.0F, 0.0F, 0, 0);
        // Every channel 0 -> brighten(0) = 0 + round(255 * 0.35) = 89 (0x59).
        assertEquals(0xA6595959, FocalSparkles.standInTint(s),
                "alpha 0.65 -> 166 (0xA6); black brightens 35% toward white per channel");
        final FocalSparkles.Sparkle white =
                new FocalSparkles.Sparkle(0, 0, 0, 0, 1.0F, 1.0F, 1.0F, 0, 0);
        assertEquals(0xA6FFFFFF, FocalSparkles.standInTint(white),
                "white stays white under the brightening");
        assertTrue(FocalSparkles.STANDIN_ALPHA < FocalSparkles.ALPHA,
                "the stand-in's alpha is reduced from the original's 0.9");
    }

    @Test
    void spriteFramesAreTheSlicedCellsOfTheV04375Row() {
        // The frames the build-time slicer publishes from the original sheet's
        // v=0.4375 row (cells 112..120 — build.gradle's `sparkle` family), the
        // same strip particles/sparkle.json names and the tile's stream indexes
        // (drawGenericParticles(..., 112, 9, 1, ...), TileFocalManipulator.java:122-124).
        for (int frame = 0; frame < 9; frame++) {
            assertEquals("thaumcraft:textures/particle/sparkle_" + frame + ".png",
                    FocalSparkles.sprite(frame).toString(),
                    "frame " + frame + " is the sliced cell sparkle_" + frame);
        }
    }

    // ---------------------------------------------------------------- the tile half

    @Test
    void streamCadenceConstantIsTheOriginalsTwentyPerSecond() {
        // TileFocalManipulator.java:107 — the client branch fires once per
        // updateEntity tick (20/s); 1.21.1's client has no block-entity ticker
        // (BD-159), so the renderer-driven port self-gates on a 50 ms wall clock.
        assertEquals(50, TileFocalManipulator.STREAM_INTERVAL_MS,
                "the gate is the original's 20 ticks/second");
    }

    @Test
    void renderBoundingBoxIsTheOriginalsOneBlockUpAndDownStretch() {
        // TileFocalManipulator.java:52-57 — (x, y - 1, z) to (x + 1, y + 1, z + 1).
        final AABB box = TileFocalManipulator.focalRenderBoundingBox(new BlockPos(5, 64, -3));
        assertEquals(new AABB(5, 63, -3, 6, 65, -2), box,
                "the culling box spans the block below, the block and its top face (:54-56)");
    }
}