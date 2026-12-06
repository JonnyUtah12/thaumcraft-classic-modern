package com.jonnyutah12.thaumcraftclassic.render.art;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import com.jonnyutah12.thaumcraftclassic.aspect.Aspect;
import com.jonnyutah12.thaumcraftclassic.tiles.TileJarFillable;
import net.minecraft.resources.ResourceLocation;

/**
 * The jar's world-side art plan: the contained fluid and the aspect-filter
 * label, exactly as {@code TileJarRenderer.renderLiquid} (:103-137) and the
 * label block (:52-85) draw them. D-024 scene 1 routes the jar as
 * "stack static (shipped) + fluid/label TER": the two-box stack is the
 * published model SPINE-4 already ships ({@code blockjar.json} variant=0..3),
 * and this class is the data source the {@code BlockEntityRenderer} reads —
 * never constants.
 *
 * <p><b>Server-safe by design.</b> Only common-code imports (the tile, the
 * aspect, {@link ResourceLocation}); no client classes. That is what lets the
 * mutation-proof GameTests (sibling card {@code t_9b8c0c39}) read the same
 * plan the renderer reads, on the dedicated server where no client exists.</p>
 *
 * <p><b>Sprite contract (D-005).</b> Both sprites this scene names are
 * published {@code docs/asset-mapping.csv} rows: the fluid icon is the atlas
 * sprite {@code thaumcraft:block/animatedglow} (row 204, the local overlay's
 * {@code textures/block/animatedglow.png}; the original registers it at
 * {@code BlockJar.java:59} and binds it from the block atlas at
 * {@code TileJarRenderer.java:124-125}), and the label plate is
 * {@code thaumcraft:textures/models/label.png} (row 964,
 * {@code TileJarRenderer.java:72}). No unpublished sprite is named.</p>
 */
public final class JarWorldArt {

    /**
     * The fluid icon, as a blocks-atlas sprite id. The vanilla blocks atlas
     * scans {@code textures/block/} across every namespace, so the overlay's
     * {@code textures/block/animatedglow.png} resolves here; the original
     * draws the same icon through {@link net.minecraft.client.renderer.texture.TextureMap}
     * ({@code TileJarRenderer.java:125}).
     */
    public static final ResourceLocation FLUID_ATLAS_SPRITE =
            ResourceLocation.fromNamespaceAndPath(ThaumcraftClassic.MOD_ID, "block/animatedglow");

    /**
     * The label plate texture, as a direct resource path (it lives under
     * {@code textures/models/}, which no stock atlas scans, so the TER binds
     * it directly — the same mechanism the GUI aspect blits already use).
     */
    public static final ResourceLocation LABEL_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(ThaumcraftClassic.MOD_ID, "textures/models/label.png");

    // ------------------------------------------------------------ geometry

    /** Fluid box XZ inset: {@code renderBlocks.func_147782_a(0.25, ..., 0.25, 0.75, ..., 0.75)} (:112). */
    public static final float FLUID_MIN_XZ = 0.25F;
    /** Fluid box far XZ corner (:112). */
    public static final float FLUID_MAX_XZ = 0.75F;
    /** Fluid box floor, block-local Y (:112). */
    public static final float FLUID_BASE_Y = 0.0625F;
    /** Fill-per-unit: {@code level = amount / maxAmount * 0.625F} (:110). */
    public static final float FILL_PER_UNIT = 0.625F;
    /**
     * The fluid's lightmap channel floor. The original draws the fluid
     * unlit ({@code glDisable(GL_LIGHTING)} = 2896, :109) at
     * {@code bright = max(200, light-at-cell)} (:118-123); 200/255 of the
     * 0-15 lightmap scale floors at channel 11.
     */
    public static final int FLUID_LIGHT_FLOOR = 11;

    /** Label plate quad scale: {@code renderQuadCenteredFromTexture(..., 0.5F, ...)} (:72) — half-extent 0.25. */
    public static final float LABEL_QUAD_HALF = 0.25F;
    /** Label plate offset in the label frame: {@code glTranslatef(0.0F, -0.4F, 0.315F)} (:67). */
    public static final float LABEL_OFFSET_Y = -0.4F;
    /** Label plate standoff (:67). */
    public static final float LABEL_OFFSET_Z = 0.315F;
    /** Aspect-icon standoff — one milli-block in front of the plate (:75). */
    public static final float ICON_OFFSET_Z = 0.316F;
    /** Aspect-icon pixel scale: {@code glScaled(0.021, ...)} (:80). */
    public static final float ICON_SCALE = 0.021F;
    /**
     * The icon quad's half-extent in pre-scale pixels: {@code drawTag(-8, -8, ...)}
     * (:82) spans (-8, 8)..(8, -8) — ±8 px, i.e. ±0.168 blocks after the 0.021 scale.
     */
    public static final float ICON_HALF_PX = 8.0F;

    /** The label frame's own placement in the jar frame: translate to the cell centre (:42) then flip (:43). */
    public static final float FRAME_OFFSET_Y = 0.01F;

    /**
     * One frame's derived jar art. {@link #plan(TileJarFillable)} fills it
     * from the tile every frame — the renderer holds no visual state of its
     * own, which is the mutation-proof seam the sibling GameTests mutate.
     */
    public record Plan(
            boolean fluidVisible,
            float fluidTop,
            int fluidColor,
            boolean labelVisible,
            int filterColor,
            float facingDegrees,
            float tiltDegrees) {
    }

    private JarWorldArt() {
    }

    /**
     * The original's fluid gate: {@code if (((TileJarFillable)tile).amount > 0)}
     * ({@code TileJarRenderer.java:48}).
     */
    public static boolean fluidVisible(final int amount) {
        return amount > 0;
    }

    /**
     * The fluid surface height, block-local Y:
     * {@code level = amount / maxAmount * 0.625F} on a base of
     * {@code 0.0625} ({@code TileJarRenderer.java:110-112}). At full (64/64)
     * the surface reaches 0.6875, inside the shipped stack's glass.
     */
    public static float fluidTop(final int amount, final int maxAmount) {
        if (maxAmount <= 0) {
            return FLUID_BASE_Y;
        }
        return FLUID_BASE_Y + ((float) amount / (float) maxAmount) * FILL_PER_UNIT;
    }

    /**
     * The label's facing rotation about Y ({@code TileJarRenderer.java:54-63}):
     * facing 3 (south) → 180°, 4 (west) → 270°, 5 (east) → 90°, everything
     * else (including the default 2 = north) → 0°.
     */
    public static int facingRotationDegrees(final int facing) {
        return switch (facing) {
            case 3 -> 180;
            case 4 -> 270;
            case 5 -> 90;
            default -> 0;
        };
    }

    /**
     * The crooked-label jitter, verbatim from {@code TileJarRenderer.java:65}:
     * {@code (aspectFilter.getTag().hashCode() + xCoord + facing) % 4 - 2}
     * degrees about Z. The port ships the original's default-on behaviour —
     * the original gates this on {@code Config.crooked} which defaults to
     * {@code true} ({@code Config.java:98}) and the port has no config system.
     * Java's remainder keeps the sign of the dividend, so a negative tag hash
     * can push the tilt outside [-2, 1] exactly as it does in the original.
     */
    public static int tiltDegrees(final String filterTag, final int xCoord, final int facing) {
        return (filterTag.hashCode() + xCoord + facing) % 4 - 2;
    }

    /**
     * The per-frame read of the tile. Fluid colour follows
     * {@code TileJarRenderer.java:114-116}: the aspect's colour when present,
     * the frame's white ({@code glColor4f(1,1,1,1)} at :44) when the jar holds
     * an amount without an aspect.
     */
    public static Plan plan(final TileJarFillable tile) {
        final Aspect filter = tile.aspectFilter;
        final Aspect held = tile.aspect;
        return new Plan(
                fluidVisible(tile.amount),
                fluidTop(tile.amount, tile.maxAmount()),
                held == null ? 0xFFFFFF : held.getColor(),
                filter != null,
                filter == null ? 0xFFFFFF : filter.getColor(),
                facingRotationDegrees(tile.facing),
                filter == null ? 0 : tiltDegrees(filter.getTag(), tile.getBlockPos().getX(), tile.facing));
    }
}