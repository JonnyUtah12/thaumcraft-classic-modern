package com.jonnyutah12.thaumcraftclassic.render.art;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import com.jonnyutah12.thaumcraftclassic.blocks.BlockCrystal;
import com.jonnyutah12.thaumcraftclassic.blocks.BlockCustomOreItem;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * The crystal's world-side art plan: the 1+5 seeded shard cluster of
 * {@code TileCrystalRenderer.func_147500_a} (:70-105). D-024 scene 2 routes
 * the crystal as a TER — the original's own inventory-model renderer refuses
 * world drawing ({@code BlockCrystalRenderer.renderWorldBlock} returns false,
 * {@code BlockCrystalRenderer.java:31-33}), so no model can express this art.
 * This class is the data source the {@code BlockEntityRenderer} reads — every
 * number traces to the reference, and the plan is pure so the mutation-proof
 * GameTests (sibling card {@code t_9b8c0c39}) can pin it on the server.
 *
 * <p><b>Server-safe by design.</b> Only common-code imports; no client
 * classes.</p>
 *
 * <p><b>Sprite contract (D-005).</b> The only sprite this scene names is
 * {@code thaumcraft:textures/models/crystal.png} — published
 * {@code docs/asset-mapping.csv} row 894, bound directly by the original at
 * {@code TileCrystalRenderer.java:79}. No unpublished sprite is named.</p>
 *
 * <p><b>Seed.</b> {@code new Random(metadata + x + y*z)}
 * ({@code TileCrystalRenderer.java:80}) — the variant rides in the blockstate
 * (the port's {@link TileCrystal} carries only the orientation), so the
 * renderer hands the blockstate's {@code VARIANT} value in. The per-shard
 * consumption order is preserved exactly (angles at the call site, then the
 * shade pair, then the three scale draws), so every shard keeps the original's
 * numbers for a given seed.</p>
 */
public final class CrystalWorldArt {

    /** The shard texture, as a direct resource path (row 894; bound at :79). */
    public static final ResourceLocation CRYSTAL_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(ThaumcraftClassic.MOD_ID, "textures/models/crystal.png");

    /** One main shard (:81-91) plus five satellites (:93-101). */
    public static final int SHARD_COUNT = 6;
    /** The main shard's size multiplier ({@code TileCrystalRenderer.java:90}). */
    public static final float MAIN_SIZE = 1.1F;
    /** The satellites' size multiplier ({@code TileCrystalRenderer.java:100}). */
    public static final float SAT_SIZE = 0.8F;
    /** The lightmap brightness ceiling: {@code (int)(210.0F * shade)} (:57). */
    public static final int LIGHTMAP_BRIGHTNESS = 210;
    /** Shade band base ({@code ... * 0.075F + 0.925F}, :43). */
    public static final float SHADE_BASE = 0.925F;
    /** Shade band amplitude (:43). */
    public static final float SHADE_AMPLITUDE = 0.075F;
    /**
     * The tint divisor: the original divides each colour channel by 220, not
     * 255 ({@code TileCrystalRenderer.java:45-47}) — an overdrive the GL
     * clamps at 1.0; the port clamps the same way.
     */
    public static final int TINT_DIVISOR = 220;

    // ------------------------------------------------------------- UV cells
    //
    // The 64x32 sheet is the standard 1.7.10 cube unwrap (verified against
    // the pixels: art in row0 cols 1-2 and row1 cols 0-3, corners empty;
    // ModelCrystal.java:10-15 declares the 64x32 sheet and the (0,0) offset).
    // Each cell is {u0, v0, u1, v1} with v0 at the cell top. The four side
    // cells carry near-identical grey art (measured), so the direction→cell
    // assignment is cosmetic; the original's mirror flag
    // (ModelCrystal.java:16) flips u per face and is not reproduced.

    /** Top face cell (row 0, col 1). */
    public static final float[] UV_UP = {0.25F, 0.0F, 0.5F, 0.5F};
    /** Bottom face cell (row 0, col 2). */
    public static final float[] UV_DOWN = {0.5F, 0.0F, 0.75F, 0.5F};
    /** Front/south side cell (row 1, col 1). */
    public static final float[] UV_SOUTH = {0.25F, 0.5F, 0.5F, 1.0F};
    /** Back/north side cell (row 1, col 3). */
    public static final float[] UV_NORTH = {0.75F, 0.5F, 1.0F, 1.0F};
    /** West side cell (row 1, col 0). */
    public static final float[] UV_WEST = {0.0F, 0.5F, 0.25F, 1.0F};
    /** East side cell (row 1, col 2). */
    public static final float[] UV_EAST = {0.5F, 0.5F, 0.75F, 1.0F};

    /**
     * One shard: the seeded orientation ({@code glRotatef} yaw about Y then
     * pitch about X, :54-55), the per-axis scale (:56), and the shade pulse's
     * two consumed randoms (:43 — {@code rand.nextInt(10)} and
     * {@code rand.nextFloat()}). The pulse itself is time-based and computed
     * by the renderer from {@link #shade}; the plan keeps only the seeds, so
     * it stays deterministic and pure.
     */
    public record Shard(
            float yawDegrees,
            float pitchDegrees,
            float scaleX,
            float scaleY,
            float scaleZ,
            int shadeSeedInt,
            float shadeSeedFloat) {
    }

    /**
     * The orientation pivot: translate + rotate that places the shard cluster
     * against the supporting face ({@code translateFromOrientation},
     * {@code TileCrystalRenderer.java:20-39}). The reference's ForgeDirection
     * ordinals and 1.21.1's {@link Direction} ordinals agree (DOWN=0 …
     * EAST=5).
     */
    public record Placement(float dx, float dy, float dz, float rotXDegrees, float rotYDegrees, float rotZDegrees) {
    }

    private CrystalWorldArt() {
    }

    /**
     * The cluster guard: variants 0-6 carry {@code TileCrystal}
     * ({@code BlockCrystal.java:149}); variant 7's {@code TileEldritchCrystal}
     * is not shipped (TC-M6-04f), and the original's tint indexing
     * ({@code colors[md + 1]}, :76) would run off the seven-entry array at 7.
     */
    public static boolean drawsCluster(final int variant) {
        return variant >= 0 && variant <= BlockCrystal.VARIANT_MIXED;
    }

    /**
     * The main shard's tint (:73-77): variant 6 (mixed) keeps
     * {@code colors[5]}; every other variant takes {@code colors[variant + 1]}
     * — index 0 of the port's {@link BlockCustomOreItem#COLORS} is the unused
     * white entry, exactly as in the original.
     */
    public static int mainTint(final int variant) {
        if (variant == BlockCrystal.VARIANT_MIXED) {
            return BlockCustomOreItem.COLORS[5];
        }
        return BlockCustomOreItem.COLORS[Mth.clamp(variant + 1, 0, BlockCustomOreItem.COLORS.length - 1)];
    }

    /**
     * A satellite's tint (:93-96): inside the mixed variant the satellites
     * cycle {@code colors[a == 5 ? 6 : a]} for a = 1..5; every other variant
     * keeps the main tint.
     */
    public static int satelliteTint(final int variant, final int satelliteIndex) {
        if (variant == BlockCrystal.VARIANT_MIXED) {
            return BlockCustomOreItem.COLORS[satelliteIndex == 5 ? 6 : satelliteIndex];
        }
        return BlockCustomOreItem.COLORS[Mth.clamp(variant + 1, 0, BlockCustomOreItem.COLORS.length - 1)];
    }

    /**
     * The cluster for a seed, in the original's consumption order: the main
     * shard's two angle pairs (:86-87), then per shard the shade pair (:43)
     * and the three scale draws (:56). Satellites a = 1..5 draw
     * {@code angle1 = rand.nextInt(36) + 72*a} and
     * {@code angle2 = 15 + rand.nextInt(15)} (:98-99).
     */
    public static List<Shard> shards(final int variant, final BlockPos pos) {
        final Random rand = new Random(variant + pos.getX() + pos.getY() * pos.getZ());
        final List<Shard> out = new ArrayList<>(SHARD_COUNT);
        final float mainYaw = (rand.nextFloat() - rand.nextFloat()) * 5.0F;
        final float mainPitch = (rand.nextFloat() - rand.nextFloat()) * 5.0F;
        out.add(shard(rand, mainYaw, mainPitch, MAIN_SIZE));
        for (int a = 1; a < SHARD_COUNT; a++) {
            final float yaw = rand.nextInt(36) + 72 * a;
            final float pitch = 15 + rand.nextInt(15);
            out.add(shard(rand, yaw, pitch, SAT_SIZE));
        }
        return out;
    }

    private static Shard shard(final Random rand, final float yaw, final float pitch, final float size) {
        final int shadeSeedInt = rand.nextInt(10);
        final float shadeSeedFloat = rand.nextFloat();
        final float sx = (0.15F + rand.nextFloat() * 0.075F) * size;
        final float sy = (0.5F + rand.nextFloat() * 0.1F) * size;
        final float sz = (0.15F + rand.nextFloat() * 0.05F) * size;
        return new Shard(yaw, pitch, sx, sy, sz, shadeSeedInt, shadeSeedFloat);
    }

    /**
     * The per-frame shade pulse: {@code cos((ticks + seedInt) / (5 + seedFloat))
     * * 0.075 + 0.925} ({@code TileCrystalRenderer.java:43}, band [0.85, 1.0]).
     * The original clocks the local player's {@code ticksExisted}; the port
     * clocks the level's game time — the same tick clock the renderer can read
     * without a player reference, and the pulse is a ±0.075 shimmer either way.
     */
    public static float shade(final int shadeSeedInt, final float shadeSeedFloat, final long gameTime) {
        return SHADE_BASE + SHADE_AMPLITUDE
                * Mth.cos((gameTime + shadeSeedInt) / (5.0F + shadeSeedFloat));
    }

    /**
     * The lightmap channel for a shade value. The original overrides the
     * lightmap with {@code (int)(210 * shade)} (:57-60) — a self-illuminated
     * crystal that ignores world light; on the port's 0-15 channel scale that
     * is {@code brightness * 15 / 255}, band [10, 12]. The renderer packs the
     * channel onto both lightmap axes (the original's second coordinate is
     * 1.7.10 lightmap-axis encoding with no portable counterpart).
     */
    public static int lightChannel(final float shade) {
        final int brightness = (int) (LIGHTMAP_BRIGHTNESS * shade);
        return Mth.clamp(brightness * 15 / 255, 0, 15);
    }

    /**
     * The orientation pivot, verbatim from {@code translateFromOrientation}
     * ({@code TileCrystalRenderer.java:20-39}).
     */
    public static Placement placement(final Direction orientation) {
        return switch (orientation) {
            case DOWN -> new Placement(0.5F, 1.3F, 0.5F, 180.0F, 0.0F, 0.0F);
            case UP -> new Placement(0.5F, -0.3F, 0.5F, 0.0F, 0.0F, 0.0F);
            case NORTH -> new Placement(0.5F, 0.5F, 1.3F, -90.0F, 0.0F, 0.0F);
            case SOUTH -> new Placement(0.5F, 0.5F, -0.3F, 90.0F, 0.0F, 0.0F);
            case WEST -> new Placement(1.3F, 0.5F, 0.5F, 0.0F, 0.0F, 90.0F);
            case EAST -> new Placement(-0.3F, 0.5F, 0.5F, 0.0F, 0.0F, -90.0F);
        };
    }
}