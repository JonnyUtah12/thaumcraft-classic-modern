package com.jonnyutah12.thaumcraftclassic.render.art;

import net.minecraft.core.Direction;

/**
 * Pure plan for the warded-glass glyph variety (TC-M7-01-r8, t_c30969c2) —
 * the modern equivalent of the original's connected-texture icon selection
 * {@code BlockCosmeticOpaque#getIcon(IBlockAccess, x, y, z, side)}
 * (reference {@code BlockCosmeticOpaque.java:86-134}) over
 * {@code UtilsFX.connectedTextureRefByID} (reference {@code UtilsFX.java:49-...}).
 *
 * <p>The original registered all 47 {@code warded_glass_N} icons and, for every
 * face of a meta-2 (warded glass) block, built an 8-bit mask of the cells that
 * are themselves warded glass in the face's plane, then looked the mask up in a
 * 256-entry table to pick which glyph frame to draw. The mask layouts are
 * transcribed verbatim, including the original's own axis choices per face
 * (sides 2/3 sample the x/y plane at the block's own z; sides 4/5 the y/z plane
 * at the block's own x) — bug-compatible on purpose, because the glyph pattern
 * the player sees is defined by exactly those layouts.</p>
 */
public final class WardedGlassWorldArt {

    /** The original's 47 glyph frames ({@code wardedGlassIcon}, :34). */
    public static final int GLYPH_COUNT = 47;

    /**
     * The original's {@code UtilsFX.connectedTextureRefByID}, verbatim: the 8-bit
     * face mask indexes this table and the value indexes the 47 glyph frames.
     */
    public static final int[] CONNECTED_TEXTURE_REF = {
        0, 0, 6, 6, 0, 0, 6, 6, 3, 3, 19, 15, 3, 3, 19, 15,
        1, 1, 18, 18, 1, 1, 13, 13, 2, 2, 23, 31, 2, 2, 27, 14,
        0, 0, 6, 6, 0, 0, 6, 6, 3, 3, 19, 15, 3, 3, 19, 15,
        1, 1, 18, 18, 1, 1, 13, 13, 2, 2, 23, 31, 2, 2, 27, 14,
        4, 4, 5, 5, 4, 4, 5, 5, 17, 17, 22, 26, 17, 17, 22, 26,
        16, 16, 20, 20, 16, 16, 28, 28, 21, 21, 46, 42, 21, 21, 43, 38,
        4, 4, 5, 5, 4, 4, 5, 5, 9, 9, 30, 12, 9, 9, 30, 12,
        16, 16, 20, 20, 16, 16, 28, 28, 25, 25, 45, 37, 25, 25, 40, 32,
        0, 0, 6, 6, 0, 0, 6, 6, 3, 3, 19, 15, 3, 3, 19, 15,
        1, 1, 18, 18, 1, 1, 13, 13, 2, 2, 23, 31, 2, 2, 27, 14,
        0, 0, 6, 6, 0, 0, 6, 6, 3, 3, 19, 15, 3, 3, 19, 15,
        1, 1, 18, 18, 1, 1, 13, 13, 2, 2, 23, 31, 2, 2, 27, 14,
        4, 4, 5, 5, 4, 4, 5, 5, 17, 17, 22, 26, 17, 17, 22, 26,
        7, 7, 24, 24, 7, 7, 10, 10, 29, 29, 44, 41, 29, 29, 39, 33,
        4, 4, 5, 5, 4, 4, 5, 5, 9, 9, 30, 12, 9, 9, 30, 12,
        7, 7, 24, 24, 7, 7, 10, 10, 8, 8, 36, 35, 8, 8, 34, 11,
    };

    private WardedGlassWorldArt() {
    }

    /** Cell predicate the mask walks — true when the cell holds warded glass. */
    @FunctionalInterface
    public interface GlassCell {
        boolean isWardedGlass(int x, int y, int z);
    }

    /** The original's {@code idBuilder -> wardedGlassIcon[ref]} lookup (:129-132). */
    public static int glyphIndex(final int faceMask) {
        return CONNECTED_TEXTURE_REF[faceMask & 0xFF];
    }

    /**
     * The 8-bit neighbour mask for one face, bit weights 1,2,4,...,128 in the
     * original's {@code bitMatrix} order. {@code face} uses the modern ordinals,
     * which match the original's side numbers (DOWN 0, UP 1, NORTH 2, SOUTH 3,
     * WEST 4, EAST 5).
     */
    public static int faceMask(final Direction face, final int x, final int y, final int z,
            final GlassCell glass) {
        int mask = 0;
        switch (face) {
            // Original side 0/1: the eight cells around the column at the block's own y (:92-101).
            case DOWN, UP -> {
                if (glass.isWardedGlass(x - 1, y, z - 1)) mask |= 1;
                if (glass.isWardedGlass(x, y, z - 1)) mask |= 2;
                if (glass.isWardedGlass(x + 1, y, z - 1)) mask |= 4;
                if (glass.isWardedGlass(x - 1, y, z)) mask |= 8;
                if (glass.isWardedGlass(x + 1, y, z)) mask |= 16;
                if (glass.isWardedGlass(x - 1, y, z + 1)) mask |= 32;
                if (glass.isWardedGlass(x, y, z + 1)) mask |= 64;
                if (glass.isWardedGlass(x + 1, y, z + 1)) mask |= 128;
            }
            // Original side 2 (north): dx=+1 legs; side 3 (south): dx=-1 legs (:103-112).
            case NORTH -> {
                if (glass.isWardedGlass(x + 1, y + 1, z)) mask |= 1;
                if (glass.isWardedGlass(x, y + 1, z)) mask |= 2;
                if (glass.isWardedGlass(x - 1, y + 1, z)) mask |= 4;
                if (glass.isWardedGlass(x + 1, y, z)) mask |= 8;
                if (glass.isWardedGlass(x - 1, y, z)) mask |= 16;
                if (glass.isWardedGlass(x + 1, y - 1, z)) mask |= 32;
                if (glass.isWardedGlass(x, y - 1, z)) mask |= 64;
                if (glass.isWardedGlass(x - 1, y - 1, z)) mask |= 128;
            }
            case SOUTH -> {
                if (glass.isWardedGlass(x - 1, y + 1, z)) mask |= 1;
                if (glass.isWardedGlass(x, y + 1, z)) mask |= 2;
                if (glass.isWardedGlass(x + 1, y + 1, z)) mask |= 4;
                if (glass.isWardedGlass(x - 1, y, z)) mask |= 8;
                if (glass.isWardedGlass(x + 1, y, z)) mask |= 16;
                if (glass.isWardedGlass(x - 1, y - 1, z)) mask |= 32;
                if (glass.isWardedGlass(x, y - 1, z)) mask |= 64;
                if (glass.isWardedGlass(x + 1, y - 1, z)) mask |= 128;
            }
            // Original side 4 (west): dz=-1 legs; side 5 (east): dz=+1 legs (:114-123).
            case WEST -> {
                if (glass.isWardedGlass(x, y + 1, z - 1)) mask |= 1;
                if (glass.isWardedGlass(x, y + 1, z)) mask |= 2;
                if (glass.isWardedGlass(x, y + 1, z + 1)) mask |= 4;
                if (glass.isWardedGlass(x, y, z - 1)) mask |= 8;
                if (glass.isWardedGlass(x, y, z + 1)) mask |= 16;
                if (glass.isWardedGlass(x, y - 1, z - 1)) mask |= 32;
                if (glass.isWardedGlass(x, y - 1, z)) mask |= 64;
                if (glass.isWardedGlass(x, y - 1, z + 1)) mask |= 128;
            }
            case EAST -> {
                if (glass.isWardedGlass(x, y + 1, z + 1)) mask |= 1;
                if (glass.isWardedGlass(x, y + 1, z)) mask |= 2;
                if (glass.isWardedGlass(x, y + 1, z - 1)) mask |= 4;
                if (glass.isWardedGlass(x, y, z + 1)) mask |= 8;
                if (glass.isWardedGlass(x, y, z - 1)) mask |= 16;
                if (glass.isWardedGlass(x, y - 1, z + 1)) mask |= 32;
                if (glass.isWardedGlass(x, y - 1, z)) mask |= 64;
                if (glass.isWardedGlass(x, y - 1, z - 1)) mask |= 128;
            }
        }
        return mask;
    }

    /**
     * The original's {@code shouldSideBeRendered} ({@code :173-180}): a face is
     * culled only against the identical block+meta; every other neighbour keeps
     * its face unless it is a solid full cube (the modern default branch — the
     * original's cross-block raw-metadata coincidence is not state-addressable
     * in the port, and the dominant behaviour, render against everything but
     * identical glass, is preserved).
     */
    public static boolean faceVisible(final boolean sameBlockSameVariant,
            final boolean sameBlockOtherVariant, final boolean neighbourSolidRender) {
        if (sameBlockSameVariant) {
            return false;
        }
        if (sameBlockOtherVariant) {
            return true;
        }
        return !neighbourSolidRender;
    }
}
