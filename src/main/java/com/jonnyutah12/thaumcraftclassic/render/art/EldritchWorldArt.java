package com.jonnyutah12.thaumcraftclassic.render.art;

import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * The eldritch trio's world-art plan (TC-M7-01-r7b / t_990609a0): every number
 * the three deferred tile renderers replay, transcribed from the originals
 * ({@code TileEldritchLockRenderer} / {@code TileEldritchNothingRenderer} /
 * {@code TileEldritchPortalRenderer} under {@code reference/decompiled/}) and
 * pinned here so the unit arm can re-check the arithmetic without a client.
 *
 * <p>The five sheets are direct resource paths — {@code textures/misc/} and
 * {@code textures/models/} are not block-atlas materials, so they bind through
 * entity-family render types the way {@code FocalManipulatorWorldArt} binds
 * the wandtable sheet (D-004 overlay rows 795/809/811/856/905 of
 * {@code docs/asset-mapping.csv}). The two per-face icons
 * ({@code block/deco_2}, {@code block/deco_3}) ARE block-atlas sprites — the
 * lock's facing-side icon swap rides them.</p>
 *
 * <p>{@code Direction.from3DDataValue} maps the tile's {@code facing} byte
 * directly: 1.7.10 {@code ForgeDirection} and 1.21.1 {@code Direction} share
 * the 0=DOWN..5=EAST ordinal order.</p>
 */
public final class EldritchWorldArt {

    // ------------------------------------------------------------- textures

    /** {@code TileEldritchLockRenderer.java:29} / {@code NothingRenderer} t1. */
    public static final ResourceLocation TUNNEL_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/misc/tunnel.png");
    /** The originals' t2 — the animated field sheet (paired .mcmeta). */
    public static final ResourceLocation PARTICLE_FIELD_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/misc/particlefield.png");
    /** The originals' t3 — the far-view single-tile stand-in. */
    public static final ResourceLocation PARTICLE_FIELD32_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/misc/particlefield32.png");
    /** {@code TileEldritchLockRenderer.java:53} — the tunnel-cube sheet (64x64). */
    public static final ResourceLocation CUBE_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/models/eldritch_cube.png");
    /** {@code TileEldritchPortalRenderer.java:16} — the 16-frame portal strip. */
    public static final ResourceLocation PORTAL_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/misc/eldritch_portal.png");

    /** The lock's facing-side icon ({@code BlockEldritch.java:39} insIcon[3]). */
    public static final ResourceLocation DECO_2_SPRITE =
            ResourceLocation.fromNamespaceAndPath("thaumcraft", "block/deco_2");
    /** The lock's other-side icon ({@code BlockEldritch.java:40} insIcon[4]). */
    public static final ResourceLocation DECO_3_SPRITE =
            ResourceLocation.fromNamespaceAndPath("thaumcraft", "block/deco_3");

    // ---------------------------------------------------------------- shared

    /** The originals' {@code inrange} gate: player distance squared &lt; 512. */
    public static final double INRANGE_DISTANCE_SQ = 512.0;

    /** The client tick period: the original tiles ticked at 20 Hz. */
    public static final long TICK_INTERVAL_MS = 50L;

    // ------------------------------------------------------------------ lock

    /**
     * The original's {@code new ModelCube(0)} ({@code ModelCube.java:14-21}):
     * a 16x16x16 box at origin (-8,-8,-8) on a 64x64 sheet — the legacy
     * {@code ModelRenderer.addBox} unwrap through {@link LegacyBoxArt}. The
     * {@code mirror = true} the constructor sets after {@code addBox} is the
     * Techne-exporter artifact {@code LegacyBoxArt} documents as inert.
     */
    public static final LegacyBoxArt.PartBox CUBE_BOX =
            LegacyBoxArt.legacyBox(0, 0, -8, -8, -8, 16, 16, 16, 64, 64);

    /**
     * The original's render box ({@code TileEldritchLock.java:41-44}):
     * (-2.25, -2.25, -2.25) to (+3.25, +3.25, +3.25) — the cell inflated 2.25.
     */
    public static final double LOCK_RENDER_INFLATE = 2.25;

    /** The four column rotations ({@code TileEldritchLockRenderer.java:57}). */
    public static final int CUBE_COLUMN_ROTATIONS = 4;

    /** The column step height: {@code 0.25 + 0.5 * a} ({@code :63}). */
    public static float cubeColumnHeight(final int a) {
        return 0.25F + 0.5F * a;
    }

    /**
     * The column depth limit ({@code :61}): {@code a < 5 - (count + u*5) / 20}
     * with the original's Java integer division — a disarmed lock (count -1)
     * truncates toward zero and still draws four cubes per rotation.
     */
    public static int cubeColumnLimit(final int count, final int u) {
        return 5 - (count + u * 5) / 20;
    }

    /**
     * The width oscillation ({@code :64-67}): {@code sin((clock + a*10 +
     * u*20)/20) * 0.1}, halved and lifted by 0.2 on the first and last step.
     * The original's clock is the client player's {@code ticksExisted +
     * partialTick} ({@code :51}) — a per-player animation phase, not the
     * tile's fuse count.
     */
    public static float cubeWidth(final float clock, final int a, final int u) {
        float w = Mth.sin((clock + a * 10 + u * 20) / 20.0F) * 0.1F;
        if (a == 1 || a == 4) {
            w = w / 2.0F + 0.2F;
        }
        return w;
    }

    /** The tablet's standoff from the block centre ({@code :80}). */
    public static final float TABLET_OFFSET = 0.525F;
    /** The tablet's height above the block bottom ({@code :80}). */
    public static final float TABLET_Y = 0.285F;

    /**
     * The tablet's yaw ({@code :81-92}): NORTH 180, WEST 270, EAST 90,
     * everything else (SOUTH, DOWN, UP) 0.
     */
    public static float tabletYawDegrees(final int facing) {
        return switch (facing) {
            case 2 -> 180.0F;
            case 4 -> 270.0F;
            case 5 -> 90.0F;
            default -> 0.0F;
        };
    }

    /**
     * The lock's tunnel plane ({@code :106-123}): drawn only for the four
     * horizontal facings, at the block CENTRE on the facing axis (every
     * {@code drawPlane*} in this renderer uses {@code offset = 0.5F}),
     * spanning -2..+3 on the two axes across the plane — a 5x5 window
     * sticking out two cells around the lock.
     */
    public static final float LOCK_PLANE_AXIS_CENTER = 0.5F;
    public static final float LOCK_PLANE_MIN = -2.0F;
    public static final float LOCK_PLANE_MAX = 3.0F;

    /** True when the facing selects a tunnel plane (the original's switch). */
    public static boolean lockHasTunnelPlane(final int facing) {
        return facing >= 2 && facing <= 5;
    }

    // ---------------------------------------------------------------- nothing

    /**
     * The shell plane coordinate along {@code d}: the original draws each
     * exposed face's plane on the boundary shared with the non-opaque
     * neighbour ({@code TileEldritchNothingRenderer} offsets 0.0 for the
     * -axis neighbours, 1.0 for the +axis ones).
     */
    public static float shellPlaneCoordinate(final Direction d) {
        return switch (d) {
            case DOWN, NORTH, WEST -> 0.0F;
            case UP, SOUTH, EAST -> 1.0F;
        };
    }

    /** The far-view field quad's grey tint ({@code NothingRenderer} else-branch). */
    public static final int FIELD32_TINT = 128;
    /** The far-view field quad's alpha ({@code tessellator.setAlpha(180)}). */
    public static final int FIELD32_ALPHA = 180;

    // ----------------------------------------------------------------- portal

    /** The strip's frame count ({@code TileEldritchPortalRenderer.java:53}). */
    public static final int PORTAL_FRAME_COUNT = 16;
    /** The per-frame UV step ({@code :55}). */
    public static final float PORTAL_FRAME_U_STEP = 0.0625F;
    /** The frame clock divisor: {@code nanoTime / 50_000_000} ({@code :27-28}). */
    public static final long PORTAL_FRAME_NANOS = 50_000_000L;
    /** The open-animation cap ({@code :30-31}, the client counter tops out at 30). */
    public static final int PORTAL_OPEN_CAP = 30;
    /** The plane's alpha ({@code :44 setAlpha(220)}). */
    public static final int PORTAL_ALPHA = 220;

    /** {@code :31-33}: {@code e = (int) min(5, opencount + f)}; {@code scale = e/5}. */
    public static float portalScale(final int opencount, final float partialTick) {
        return (int) Math.min(5.0F, opencount + partialTick) / 5.0F;
    }

    /** {@code :30-34}: {@code c = (int) min(30, opencount + f)}; {@code scaley = c/30}. */
    public static float portalScaleY(final int opencount, final float partialTick) {
        return (int) Math.min(30.0F, opencount + partialTick) / 30.0F;
    }

    /** {@code :53}: {@code frame = (int)(nanoTime / 50_000_000) % 16}. */
    public static int portalFrame(final long nanoTime) {
        return (int) (nanoTime / PORTAL_FRAME_NANOS) % PORTAL_FRAME_COUNT;
    }

    /** {@code :54}: the frame's left UV edge. */
    public static float portalFrameU0(final int frame) {
        return frame / (float) PORTAL_FRAME_COUNT;
    }

    private EldritchWorldArt() {
    }
}
