package com.jonnyutah12.thaumcraftclassic.render.art;

/**
 * Pure plan for the obsidian-totem stage sprites (TC-M7-01-r8, t_c30969c2) —
 * the modern equivalent of the original's {@code BlockCosmeticSolid}
 * {@code getIcon(IBlockAccess, x, y, z, side)} branch for metas 0 and 8
 * (reference {@code BlockCosmeticSolid.java:104-115}).
 *
 * <p>Verbatim law for a totem piece's side faces: if the cell above is another
 * totem piece (same block, meta 0 or 8) the face draws the shaded base; else if
 * the cell below is a totem piece the face draws one of the four stage sprites,
 * picked by the original's position hash {@code 2 + abs((side + x%4 + z%4 + y%4)
 * % 4)} into the icon array (Java's sign-carrying {@code %} included); a lone
 * piece draws the plain base.</p>
 */
public final class TotemStagesWorldArt {

    /** Which of the six side-face sprites the original would pick. */
    public enum SideSprite {
        /** {@code obsidiantotembase} — a piece standing alone. */
        BASE,
        /** {@code obsidiantotembaseshaded} — a piece with another piece above it. */
        SHADED,
        /** {@code obsidiantotem1..4} — the top piece of a stack, position-seeded. */
        STAGE_1, STAGE_2, STAGE_3, STAGE_4
    }

    private static final SideSprite[] STAGES = {
        SideSprite.STAGE_1, SideSprite.STAGE_2, SideSprite.STAGE_3, SideSprite.STAGE_4
    };

    private TotemStagesWorldArt() {
    }

    /**
     * The original's stage pick {@code Math.abs((side + x % 4 + z % 4 + y % 4) % 4)}
     * ({@code :109}) — {@code side} is the 1.7.10 side number, identical to the
     * modern {@code Direction#get3DDataValue()} for NORTH..EAST (2..5).
     */
    public static int stageIndex(final int side3d, final int x, final int y, final int z) {
        return Math.abs((side3d + x % 4 + z % 4 + y % 4) % 4);
    }

    /** The original's md 0/8 side-face branch, in its original test order. */
    public static SideSprite sideSprite(final boolean aboveIsTotemPiece, final boolean belowIsTotemPiece,
            final int side3d, final int x, final int y, final int z) {
        if (aboveIsTotemPiece) {
            return SideSprite.SHADED;
        }
        if (belowIsTotemPiece) {
            return STAGES[stageIndex(side3d, x, y, z)];
        }
        return SideSprite.BASE;
    }
}
