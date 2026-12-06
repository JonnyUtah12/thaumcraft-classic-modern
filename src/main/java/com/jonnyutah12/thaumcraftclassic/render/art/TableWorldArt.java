package com.jonnyutah12.thaumcraftclassic.render.art;

import net.minecraft.resources.ResourceLocation;

/**
 * The table's cloth as a data plan (BD-58 slice 4, t_9a611ffb, route D-024
 * scene 3: a published block state + port-authored model, NO renderer).
 *
 * <p>1.7.10 drew the table — cloth, legs and crossbar — per frame inside
 * {@code thaumcraft.client.renderers.tile.TileTableRenderer}: it binds the
 * published {@code models/table.png} ({@code :24}), moves the pivot to
 * {@code (x + 0.5, y + 1.0, z + 0.5)}, rotates the model 180° about X
 * ({@code :25-26}) — the boxes are authored hanging from the top, so the flip
 * stands them up — and rotates a further 90° about Y for metadata 1
 * ({@code :27-29}), the pair-placed cloth. It draws this for
 * {@code md < 6} only ({@code :22}): the research-table and deconstruction
 * metas get no cloth. The geometry is the four boxes of
 * {@code ModelTable.java:12-39} (top 16x4x16, two 4x8x4 legs, a 16x4x8
 * crossbar) on a 64x32 sheet. The sheet reaches the port's block atlas as
 * {@code textures/block/table.png} — the build-time atlas publication copy of
 * the original's {@code textures/models/table.png} (t_bd90fb69).</p>
 *
 * <p><b>D-024 route: a static model, no renderer.</b> Nothing in that draw
 * reads live data — the metadata is the only input, and 1.21.1 publishes the
 * metadata as a block state. The shipped {@code
 * models/block/blocktable_cloth.json} carries the same four boxes with the
 * original's UV rectangles, and the {@code blocktable} blockstate names it for
 * variants 0..5 (the original's {@code md < 6} gate,
 * {@code TileTableRenderer.java:22}), with {@code "y": 90} on variant 1 for
 * the original's second rotation. That is why the table has no
 * {@code BlockEntityRenderer}: a renderer here would re-draw a state-driven
 * shape every frame for free. The research-table contents the original drew
 * (inkwell + notes, {@code BlockTableRenderer.java:20-23}) are item-side
 * appearance — BD-17 / t_f04c44fb, out of slice-4 scope.</p>
 *
 * <p>This plan is the formula the blockstate encodes; it exists so the gate
 * and the yaw are pinned by a unit test without a client. The blockstate JSON
 * is the renderer — there is no TER consuming this class.</p>
 *
 * <p>Server-safe: ints in, sprite id and rotation out.</p>
 */
public final class TableWorldArt {

    /** The cloth's sheet: the original's table texture
     * ({@code TileTableRenderer.java:24} binds {@code textures/models/table.png}).
     * 1.21.1's block atlas collects only {@code textures/block|item/}, so the
     * overlay copies the sheet to {@code textures/block/table.png} at build
     * time (build.gradle {@code blockAtlasPublications}, t_bd90fb69) and
     * {@code blocktable_cloth.json} names the block-atlas id
     * {@code thaumcraft:block/table}; the published row for the copy is the
     * {@code textures/models/table.png -> textures/block/table.png} atlas row
     * of {@code docs/asset-mapping.csv}. */
    public static final ResourceLocation CLOTH_SPRITE =
            ResourceLocation.fromNamespaceAndPath("thaumcraft", "block/table");

    /** The original draws the cloth for metadata 0..5 only ({@code :22}). */
    public static final int CLOTH_LAST_VARIANT = 5;

    /** The pair-placed cloth's extra 90° yaw ({@code TileTableRenderer.java:27-29}). */
    public static final int PAIR_PLACEMENT_YAW = 90;

    /** The pair-placed variant that carries the extra yaw. */
    public static final int PAIR_PLACEMENT_VARIANT = 1;

    /**
     * Does this table variant get the cloth? The original's TER gate is
     * {@code md < 6} ({@code TileTableRenderer.java:22}); variants 14/15 (the
     * deconstruction table and arcane workbench) never draw it.
     */
    public static boolean drawsCloth(final int variant) {
        return variant >= 0 && variant <= CLOTH_LAST_VARIANT;
    }

    /** The cloth's yaw for a variant: 90° on the pair-placed variant 1, else 0. */
    public static int clothYaw(final int variant) {
        return variant == PAIR_PLACEMENT_VARIANT ? PAIR_PLACEMENT_YAW : 0;
    }

    /** What one table variant says to draw: the cloth, its yaw, its sprite. */
    public static Plan plan(final int variant) {
        return new Plan(drawsCloth(variant), clothYaw(variant), CLOTH_SPRITE);
    }

    /** @param cloth does the variant's blockstate key carry the cloth model */
    public record Plan(boolean cloth, int yawDeg, ResourceLocation sprite) {
    }

    private TableWorldArt() {
    }
}