package com.jonnyutah12.thaumcraftclassic.client;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;

/**
 * The focal manipulator GUI's two sparkle streams
 * (GuiFocalManipulator.java:166-173, :200-216, :285-305, :372-394) as pure
 * math — the TC-M7-04-m3-d FX card's (t_672932c2) answer to BD-158's deferral.
 *
 * <p><b>The original's two systems.</b> The <b>drain</b> stream emits from the
 * progress bar's leading edge while a craft drains: per aspect per frame a
 * {@code rand.nextInt(66) == 0} roll (:166) spawns one sparkle at
 * {@code (48 + start, 92)} (:167-168) with the velocity
 * {@code ((46 + rank * 16 - x) / 9, (38 - y) / 9)} (:169-170) — nine frame
 * steps land it on the applied-icon row at {@code (46 + rank * 16, 38)} —
 * tinted the aspect's own colour (:172). The <b>idle</b> stream runs above the
 * rank-th applied icon whenever {@code rank > 0} (:200-202): every
 * {@code size > 0 ? 10 : 500} milliseconds plus {@code rand(200)} (:202), at
 * {@code (42 + rank * 16 + rand(12), 34 + rand(12))} (:207-208), motionless
 * (:209-210), in the bluish-white {@code (0.5 + r * 0.4, 1 - r * 0.4,
 * 1 - r * 0.4)} (:211-213).</p>
 *
 * <p><b>The frame walk</b> (:285-305, :471-493): every sparkle starts at
 * frame 0 with {@code nextframe = now + 50}; each elapsed 50 ms advances one
 * frame and steps the position by the motion, and a sparkle is removed once
 * its frame reaches 9 — nine drawn frames (0..8) over ~450 ms. The original
 * keyed the live sparkles in a {@code HashMap} by the spawn millisecond
 * (:42, :171-172, :203-204), so two sparkles spawned in the same millisecond
 * overwrite each other — the original's own quirk, reproduced by the screen's
 * {@code HashMap.put(this.time, …)} field shape.</p>
 *
 * <p><b>The draw</b> (:372-394): an 8x8 pixel quad (±4 around the sparkle) of
 * the v=0.4375 sheet row — {@code u = frame / 16} over a 16 px cell
 * ({@code 0.0624375 * 256 = 16}), {@code v = 0.4375..0.5} — tinted
 * {@code (r, g, b)} at alpha {@code 0.9}. The port draws the same cell through
 * the build-time slicer's {@code sparkle_<frame>.png} frames (cells 112..120,
 * the row the tile's {@code drawGenericParticles(…, 112, 9, 1, …)} indexes
 * too) behind the {@code ScreenPanel.drawSprite} bytes gate; the compositing
 * deviation (the original's {@code glBlendFunc(770, 1)} additive over
 * 1.21.1's translucent-only GUI path — the BD-54 family) and the code-only
 * jar's stand-in (this class's {@link #standInTint}) are recorded in BD-158's
 * row.</p>
 */
public final class FocalSparkles {

    // ---- the drain stream (:166-173) ----

    /** The original's per-aspect-per-frame roll: {@code nextInt(66) == 0} (:166). */
    public static final int DRAIN_CHANCE = 66;
    /** The spawn x's base: {@code 48 + start}, the bar's leading edge (:167). */
    public static final int DRAIN_SPAWN_X = 48;
    /** The spawn y: {@code 92.0F} (:168). */
    public static final int DRAIN_SPAWN_Y = 92;
    /** The flight target's x base: {@code 46 + rank * 16} (:169). */
    public static final int DRAIN_TARGET_X_BASE = 46;
    /** The flight target's x pitch: the applied-icon row's 16 px pitch (:169). */
    public static final int DRAIN_TARGET_X_PITCH = 16;
    /** The flight target's y: {@code 38.0F} (:170). */
    public static final int DRAIN_TARGET_Y = 38;
    /** The flight divides by 9 — the sparkle covers the distance in nine frame steps (:169-170). */
    public static final int DRAIN_FLIGHT_STEPS = 9;

    // ---- the idle stream (:200-216) ----

    /** The crafting cadence: {@code size > 0 ? 10 : …} ms (:202). */
    public static final int IDLE_CRAFTING_MS = 10;
    /** The idle cadence: {@code … : 500} ms (:202). */
    public static final int IDLE_IDLE_MS = 500;
    /** The cadence jitter: {@code + rand.nextInt(200)} ms (:202). */
    public static final int IDLE_JITTER_MS = 200;
    /** The spawn x's base: {@code 42 + rank * 16} (:207). */
    public static final int IDLE_SPAWN_X_BASE = 42;
    /** The spawn x's rank pitch (:207). */
    public static final int IDLE_SPAWN_X_PITCH = 16;
    /** The spawn y's base: {@code 34} (:208). */
    public static final int IDLE_SPAWN_Y_BASE = 34;
    /** The spawn jitter: {@code + rand.nextInt(12)} on both axes (:207-208). */
    public static final int IDLE_SPAWN_JITTER = 12;
    /** The idle colour's red floor: {@code 0.5 + r * 0.4} (:211). */
    public static final float IDLE_R_BASE = 0.5F;
    /** The idle colour's span: green/blue are {@code 1.0 - r * 0.4} (:212-213). */
    public static final float IDLE_COLOR_SPAN = 0.4F;

    // ---- the frame walk (:285-305, :491) ----

    /** The frame step: {@code nextframe = time + 50L} (:294, :491). */
    public static final int FRAME_MS = 50;
    /** The removal frame: {@code if (s.frame == 9) remove} (:299-300) — frames 0..8 draw. */
    public static final int LAST_FRAME = 9;

    // ---- the draw (:372-394) ----

    /** The quad's half-extent: vertices at ±4 around the sparkle (:386-389). */
    public static final int QUAD_HALF = 4;
    /** The quad size: the ±4 vertices span 8 px (:386-389). */
    public static final int QUAD_SIZE = QUAD_HALF * 2;
    /** The sparkle's alpha: {@code glColor4f(r, g, b, 0.9F)} (:376, :385) — (int)(0.9*255), the same constant the progress segments use. */
    public static final int ALPHA = 229;
    /** The sheet row: {@code v = 0.4375F} = 112/256 — row 7, the cells 112..120 the slicer publishes (:381). */
    public static final int SHEET_V = 112;
    /** The sheet cell: {@code 0.0624375F * 256 = 16} px (:380). */
    public static final int SHEET_CELL = 16;

    // ---- the code-only stand-in (the card's recorded choice) ----
    // The original composited ADDITIVELY (glBlendFunc(770, 1)); 1.21.1's only
    // GUI texturing path is translucent (the BD-54 family), so the code-only
    // jar — which carries no particle-sheet bytes (D-004) — stands the sparkle
    // in with a brighter tint at a reduced alpha: the additive look's stand-in
    // without a blend-mode change. The overlay path keeps the original's own
    // colour and alpha on the sprite.

    /** The stand-in's brightening: each channel mixed {@code 35 %} toward white. */
    public static final float STANDIN_BRIGHTEN = 0.35F;
    /** The stand-in's alpha: {@code 0.65} — reduced from the original's 0.9, the flat quad carries no sprite's soft edges. */
    public static final int STANDIN_ALPHA = 166;

    /**
     * One live sparkle: the original's inner class (GuiFocalManipulator.java:471-493)
     * as an immutable state — the screen owns the time-keyed map and applies
     * {@link #advance}.
     *
     * @param x         panel-relative x (the original's spawn coordinates are panel-relative)
     * @param y         panel-relative y
     * @param mx        x step per frame advance
     * @param my        y step per frame advance
     * @param r/g/b     the tint, floats in 0..1 (the original's glColor4f inputs)
     * @param frame     the current sheet frame, 0..8
     * @param nextframe the wall-clock ms at which the next frame advance fires
     */
    public record Sparkle(float x, float y, float mx, float my,
                          float r, float g, float b, int frame, long nextframe) {
    }

    private FocalSparkles() {
    }

    /** The drain stream's per-aspect-per-frame roll (:166). */
    public static boolean drainRoll(final RandomSource rand) {
        return rand.nextInt(DRAIN_CHANCE) == 0;
    }

    /**
     * One drain sparkle (:166-173): spawned at the progress bar's leading edge
     * ({@code 48 + start}, the x AFTER this frame's segment was added), flying
     * the applied-icon row in {@link #DRAIN_FLIGHT_STEPS} steps, tinted the
     * aspect's own colour.
     *
     * @param now        the frame's wall-clock ms (the original's {@code this.time}, :123)
     * @param leadingEdge the running segment offset after this aspect's segment (:165-167)
     * @param rank       the minigame rank (the flight target's x pitch)
     * @param aspectRgb  the drained aspect's {@code getColor()} int
     */
    public static Sparkle drainSparkle(final long now, final int leadingEdge, final int rank,
            final int aspectRgb) {
        final float x = DRAIN_SPAWN_X + leadingEdge;
        final float y = DRAIN_SPAWN_Y;
        final float mx = (DRAIN_TARGET_X_BASE + rank * DRAIN_TARGET_X_PITCH - x)
                / (float) DRAIN_FLIGHT_STEPS;
        final float my = (DRAIN_TARGET_Y - y) / (float) DRAIN_FLIGHT_STEPS;
        return new Sparkle(x, y, mx, my,
                channel(aspectRgb, 16), channel(aspectRgb, 8), channel(aspectRgb, 0),
                0, now + FRAME_MS);
    }

    /** The idle stream's due test: {@code nextSparkle < time} (:201). */
    public static boolean idleDue(final long now, final long nextSparkle) {
        return nextSparkle < now;
    }

    /**
     * The idle stream's next deadline (:202): {@code time + (crafting ? 10 : 500)
     * + rand.nextInt(200)}. The original's field starts at 0, so the first due
     * frame spawns immediately.
     */
    public static long idleDeadline(final long now, final boolean crafting, final RandomSource rand) {
        return now + (crafting ? IDLE_CRAFTING_MS : IDLE_IDLE_MS) + rand.nextInt(IDLE_JITTER_MS);
    }

    /**
     * One idle sparkle (:203-215): above the rank-th applied icon, motionless,
     * in the bluish-white roll. The draw order is the original's argument
     * evaluation order: x jitter, y jitter, red, green, blue.
     */
    public static Sparkle idleSparkle(final RandomSource rand, final long now, final int rank) {
        final float x = IDLE_SPAWN_X_BASE + rank * IDLE_SPAWN_X_PITCH
                + rand.nextInt(IDLE_SPAWN_JITTER);
        final float y = IDLE_SPAWN_Y_BASE + rand.nextInt(IDLE_SPAWN_JITTER);
        final float r = IDLE_R_BASE + rand.nextFloat() * IDLE_COLOR_SPAN;
        final float g = 1.0F - rand.nextFloat() * IDLE_COLOR_SPAN;
        final float b = 1.0F - rand.nextFloat() * IDLE_COLOR_SPAN;
        return new Sparkle(x, y, 0.0F, 0.0F, r, g, b, 0, now + FRAME_MS);
    }

    /**
     * One frame-walk step (:292-297): frame + 1, the position steps by the
     * motion, and the next advance is {@code now + 50 ms}.
     */
    public static Sparkle advance(final Sparkle sparkle, final long now) {
        return new Sparkle(sparkle.x + sparkle.mx, sparkle.y + sparkle.my,
                sparkle.mx, sparkle.my, sparkle.r, sparkle.g, sparkle.b,
                sparkle.frame + 1, now + FRAME_MS);
    }

    /** The removal test: {@code frame == 9} (:299-300). */
    public static boolean expired(final Sparkle sparkle) {
        return sparkle.frame() == LAST_FRAME;
    }

    /**
     * The overlay path's tint: the sparkle's own colour at the original's 0.9
     * alpha (:376, :385) — the same colour and alpha the original's
     * glColor4f/tessellator set; only the compositing mode differs (BD-158's
     * row records the translucent path).
     */
    public static int tint(final Sparkle sparkle) {
        return (ALPHA << 24) | (to255(sparkle.r) << 16) | (to255(sparkle.g) << 8) | to255(sparkle.b);
    }

    /**
     * The code-only jar's stand-in tint: the sparkle's colour mixed
     * {@link #STANDIN_BRIGHTEN} toward white at {@link #STANDIN_ALPHA} — the
     * additive look's stand-in (the card's recorded choice), the flat quad
     * standing in for the sprite's soft edges.
     */
    public static int standInTint(final Sparkle sparkle) {
        return (STANDIN_ALPHA << 24)
                | (brighten(to255(sparkle.r)) << 16)
                | (brighten(to255(sparkle.g)) << 8)
                | brighten(to255(sparkle.b));
    }

    /**
     * The frame's sprite: the build-time slicer's cell
     * ({@code assets/thaumcraft/textures/particle/sparkle_<frame>.png}, cells
     * 112..120 of the original's v=0.4375 row — the same strip
     * {@code particles/sparkle.json} names and the tile's stream indexes).
     */
    public static ResourceLocation sprite(final int frame) {
        return ResourceLocation.fromNamespaceAndPath(ThaumcraftClassic.MOD_ID,
                "textures/particle/sparkle_" + frame + ".png");
    }

    private static float channel(final int rgb, final int shift) {
        return ((rgb >> shift) & 0xFF) / 255.0F;
    }

    private static int to255(final float v) {
        return Math.round(v * 255.0F) & 0xFF;
    }

    private static int brighten(final int v) {
        return v + Math.round((255 - v) * STANDIN_BRIGHTEN);
    }
}