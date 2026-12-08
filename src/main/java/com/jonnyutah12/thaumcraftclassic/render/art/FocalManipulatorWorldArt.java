package com.jonnyutah12.thaumcraftclassic.render.art;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import java.util.List;
import net.minecraft.resources.ResourceLocation;

/**
 * The focal manipulator device's world-art plan (t_5de4f4f3 — the original
 * {@code TileFocalManipulatorRenderer}'s model pass, TileFocalManipulatorRenderer.java:24-50,
 * the draw the TC-M7 FX card t_672932c2 scoped out of the device renderer).
 *
 * <p><b>The table.</b> The original drew {@code ModelArcaneWorkbench} at
 * {@code (x + 0.5, y + 1.0, z + 0.5)} rotated 180° about X, bound to
 * {@code textures/models/wandtable.png} (:26-31 — note the focal device binds
 * wandtable, NOT the arcane workbench's own worktable; the two 128x64 sheets
 * share the unwrap layout and differ in the table-top pixels). The port's
 * geometry already exists as the baked element model
 * {@code models/item/tilearcaneworkbench.json} (t_3b8cd6dd): the same six
 * boxes — top 16x8x16, base 16x4x16, four 4x4x4 corner legs — with the 1.7.10
 * {@code ModelBox} unwrap over the 128x64 sheet in the 1.21.1 uv convention,
 * and the TER's own placement (translate y+1.0, rotate 180 about X) already
 * folded into the y-up block-space coordinates
 * ({@code PortedRendererItemModelsTest}'s javadoc records the conversion:
 * {@code item = (model+8, 16-model_y, 8-model_z)}). The 180-about-X turn is
 * orientation-neutral on this arrangement — the legs sit at all four corners
 * and both slabs are full-footprint — so the renderer draws the port's y-up
 * boxes directly at their /16 block coordinates; the original's y-down
 * {@code ModelRenderer} space + X180 is a fixed-function artifact the port's
 * established stance does not reproduce (the JarCrystal box helper's
 * "1.7.10 fixed-function pairing is flipped and is not reproduced").</p>
 *
 * <p><b>The spinning focus.</b> The original, when slot 0 holds an
 * {@code ItemFocusBasic} (:32-49): {@code ticks = renderViewEntity.ticksExisted
 * + partialTick} (:32, field_71451_h = renderViewEntity, field_70173_aa =
 * ticksExisted per reference/mcp-mappings), translated to the same anchor,
 * rotated {@code ticks % 360} about Y (:34), and rendered a fresh
 * {@code EntityItem} at (0,0,0) whose {@code hoverStart} (field_70290_d) was
 * set to {@code MathHelper.sin(ticks / 14.0F) * 0.2F + 0.2F} (:36) before
 * {@code RenderManager.renderEntityStatic}. 1.21.1 has no EntityItem to ride
 * (the card's own note: the BER draws the item through {@code ItemRenderer} /
 * the pose stack), so the port reads {@code hoverStart} — MCP-names
 * "The EntityItem's random initial float height"
 * (fields_1.7.10_mcp_stable_11.csv:2147) — as a HEIGHT offset: the focus
 * hovers {@code sin(ticks/14)*0.2+0.2} blocks (0.0..0.4, period 2π·14 ≈ 87.96
 * ticks) above the table top. The original's 1.7.10 float-PHASE consumption of
 * the field (the dropped-item bob feeds {@code hoverStart} into
 * {@code sin((age+partial)/k + hoverStart)}) has no BER counterpart and is not
 * reproduced; the height reading is the card's recorded interpretation. The
 * spin clock rides the level's game time (the port's client-side animation
 * clock, {@code JarCrystalWorldRenderers.CrystalTer}'s precedent) instead of
 * the render-view entity's age — both a 20-per-second tick clock, and the
 * phase origin is unobservable.</p>
 *
 * <p><b>Texture binding.</b> {@code textures/models/} is scanned by no stock
 * atlas, so the table binds as a direct resource path through an entity-family
 * render type — the {@code JarWorldArt.LABEL_TEXTURE} /
 * {@code CrystalWorldArt.CRYSTAL_TEXTURE} mechanism
 * ({@code TextureStateShard} → {@code TextureManager.getTexture} → a
 * lazily-loaded {@code SimpleTexture}). The sheet is a published
 * {@code docs/asset-mapping.csv} row (line 1075, ARR-overlay, D-004): the
 * overlay build resolves it, the code-only jar draws missingno like every
 * other unshipped pixel.</p>
 *
 * <p>No client classes, by design (the {@code JarWorldArt} contract): every
 * value here is a plain literal or a pure function, so the unit arms pin the
 * original's math and the geometry against the baked JSON without a client.</p>
 */
public final class FocalManipulatorWorldArt {

    /**
     * The table's texture — the original's own binding for THIS device
     * (TileFocalManipulatorRenderer.java:26 {@code bindTexture("textures/models/wandtable.png")};
     * NOT the arcane workbench's worktable — the sheets differ in the
     * table-top pixels, measured 1090/8192 px). Direct resource path (no
     * stock atlas scans {@code textures/models/}), published asset-mapping
     * row 1075 (ARR-overlay, D-004).
     */
    public static final ResourceLocation WANDTABLE_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(ThaumcraftClassic.MOD_ID, "textures/models/wandtable.png");

    /**
     * The six table boxes, the port's baked element model
     * ({@code models/item/tilearcaneworkbench.json}) in block coordinates
     * (16-grid / 16) with each face's unwrap rect normalized by 16 (the
     * 1.21.1 uv convention: the sheet is addressed on a 16x16 grid, so
     * uv/16 is the 0..1 sheet coordinate; v=0 is the sheet top). The
     * {@code FocalManipulatorWorldArtTest} re-derives every rectangle from
     * the JSON itself, so this list cannot drift from the baked model.
     */
    public static final List<TableBox> TABLE_BOXES = List.of(
            // top 16x8x16: ModelArcaneWorkbench.Top addBox(0,0,0,16,8,16), texture (0,0)
            new TableBox("top",
                    new float[] {0.0F, 0.5F, 0.0F}, new float[] {1.0F, 1.0F, 1.0F},
                    new float[] {0.125F, 0.0F, 0.25F, 0.25F},      // up    json [2,0,4,4]
                    new float[] {0.25F, 0.0F, 0.375F, 0.25F},      // down  json [4,0,6,4]
                    new float[] {0.375F, 0.25F, 0.5F, 0.375F},     // south json [6,4,8,6]
                    new float[] {0.125F, 0.25F, 0.25F, 0.375F},    // north json [2,4,4,6]
                    new float[] {0.0F, 0.25F, 0.125F, 0.375F},     // west  json [0,4,2,6]
                    new float[] {0.25F, 0.25F, 0.375F, 0.375F}),   // east  json [4,4,6,6]
            // base 16x4x16: Base addBox(0,0,0,16,4,16), texture (0,32)
            new TableBox("base",
                    new float[] {0.0F, 0.0F, 0.0F}, new float[] {1.0F, 0.25F, 1.0F},
                    new float[] {0.125F, 0.5F, 0.25F, 0.75F},      // up    json [2,8,4,12]
                    new float[] {0.25F, 0.5F, 0.375F, 0.75F},      // down  json [4,8,6,12]
                    new float[] {0.375F, 0.75F, 0.5F, 0.8125F},    // south json [6,12,8,13]
                    new float[] {0.125F, 0.75F, 0.25F, 0.8125F},   // north json [2,12,4,13]
                    new float[] {0.0F, 0.75F, 0.125F, 0.8125F},    // west  json [0,12,2,13]
                    new float[] {0.25F, 0.75F, 0.375F, 0.8125F}),  // east  json [4,12,6,13]
            // legs 4x4x4 at texture (72,0), :29-52 — all four share the unwrap
            new TableBox("leg1",
                    new float[] {0.6875F, 0.25F, 0.6875F}, new float[] {0.9375F, 0.5F, 0.9375F},
                    new float[] {0.59375F, 0.0F, 0.625F, 0.0625F},
                    new float[] {0.625F, 0.0F, 0.65625F, 0.0625F},
                    new float[] {0.65625F, 0.0625F, 0.6875F, 0.125F},
                    new float[] {0.59375F, 0.0625F, 0.625F, 0.125F},
                    new float[] {0.5625F, 0.0625F, 0.59375F, 0.125F},
                    new float[] {0.625F, 0.0625F, 0.65625F, 0.125F}),
            new TableBox("leg2",
                    new float[] {0.0625F, 0.25F, 0.0625F}, new float[] {0.3125F, 0.5F, 0.3125F},
                    new float[] {0.59375F, 0.0F, 0.625F, 0.0625F},
                    new float[] {0.625F, 0.0F, 0.65625F, 0.0625F},
                    new float[] {0.65625F, 0.0625F, 0.6875F, 0.125F},
                    new float[] {0.59375F, 0.0625F, 0.625F, 0.125F},
                    new float[] {0.5625F, 0.0625F, 0.59375F, 0.125F},
                    new float[] {0.625F, 0.0625F, 0.65625F, 0.125F}),
            new TableBox("leg3",
                    new float[] {0.6875F, 0.25F, 0.0625F}, new float[] {0.9375F, 0.5F, 0.3125F},
                    new float[] {0.59375F, 0.0F, 0.625F, 0.0625F},
                    new float[] {0.625F, 0.0F, 0.65625F, 0.0625F},
                    new float[] {0.65625F, 0.0625F, 0.6875F, 0.125F},
                    new float[] {0.59375F, 0.0625F, 0.625F, 0.125F},
                    new float[] {0.5625F, 0.0625F, 0.59375F, 0.125F},
                    new float[] {0.625F, 0.0625F, 0.65625F, 0.125F}),
            new TableBox("leg4",
                    new float[] {0.0625F, 0.25F, 0.6875F}, new float[] {0.3125F, 0.5F, 0.9375F},
                    new float[] {0.59375F, 0.0F, 0.625F, 0.0625F},
                    new float[] {0.625F, 0.0F, 0.65625F, 0.0625F},
                    new float[] {0.65625F, 0.0625F, 0.6875F, 0.125F},
                    new float[] {0.59375F, 0.0625F, 0.625F, 0.125F},
                    new float[] {0.5625F, 0.0625F, 0.59375F, 0.125F},
                    new float[] {0.625F, 0.0625F, 0.65625F, 0.125F}));

    /** The spin's wrap: the original's {@code glRotatef(ticks % 360.0F, 0, 1, 0)} (:34). */
    public static final float SPIN_MODULUS_DEGREES = 360.0F;
    /** The bob's angular period: the original's {@code ticks / 14.0F} (:36). */
    public static final float HOVER_PERIOD_TICKS = 14.0F;
    /** The bob's amplitude: the original's {@code * 0.2F} (:36). */
    public static final float HOVER_AMPLITUDE = 0.2F;
    /** The bob's base height: the original's {@code + 0.2F} (:36). */
    public static final float HOVER_BASE = 0.2F;

    /**
     * The original's focus clock (:32): {@code Minecraft.getMinecraft().renderViewEntity.ticksExisted
     * + partialTick} (field_71451_h = renderViewEntity, field_70173_aa =
     * ticksExisted). The port substitutes the level's game time — the
     * {@code CrystalTer}'s client-side animation clock — for the render-view
     * entity's age; both advance at 20 per second and the phase origin is
     * unobservable (nothing in the scene references an absolute tick).
     */
    public static float focusTicks(final long gameTimeTicks, final float partialTick) {
        return gameTimeTicks + partialTick;
    }

    /**
     * The original's spin (:34): {@code glRotatef(ticks % 360.0F, 0.0F, 1.0F, 0.0F)}
     * — degrees about Y, wrapped. One full turn per 360 ticks (18 s).
     */
    public static float focusSpinDegrees(final float ticks) {
        return ticks % SPIN_MODULUS_DEGREES;
    }

    /**
     * The original's bob (:36): {@code field_70290_d =
     * MathHelper.func_76126_a(ticks / 14.0F) * 0.2F + 0.2F} — {@code func_76126_a}
     * is {@code MathHelper.sin}. The port reads the {@code hoverStart} field
     * (MCP: "The EntityItem's random initial float height") as the height the
     * focus hovers above the table top: 0.0..0.4 blocks, period 2π·14 ≈ 87.96
     * ticks. The class javadoc records the reading.
     */
    public static float focusHoverHeight(final float ticks) {
        return (float) Math.sin(ticks / HOVER_PERIOD_TICKS) * HOVER_AMPLITUDE + HOVER_BASE;
    }

    /**
     * One table box: the element name (the baked JSON's own), the from/to
     * corners in block coordinates, and the six faces' unwrap rects
     * ({@code [u0, v0, u1, v1]}, v0 at the rect top — the 1.21.1
     * v=0-is-top convention the {@code JarCrystalWorldRenderers} box helper
     * consumes), all normalized to the 0..1 sheet coordinate.
     */
    public record TableBox(String name, float[] from, float[] to,
            float[] uvUp, float[] uvDown, float[] uvSouth,
            float[] uvNorth, float[] uvWest, float[] uvEast) {
    }

    private FocalManipulatorWorldArt() {
    }
}