package com.jonnyutah12.thaumcraftclassic.render.art;

/**
 * The research table's scribe-kit art plan (TC-M7-01-r7e, the r6 ride named by
 * BD-58/BD-62: {@code tablequill}). Pure numbers — the original
 * {@code TileResearchTableRenderer} matrix stack and the
 * {@code ModelResearchTable} inkwell box, transcribed line by line; the BER
 * replays them through {@code MachineBoxTessellation}.
 *
 * <p>The original drew the whole table from {@code textures/models/restable.png}
 * (top, legs, crossbar); the port ships that geometry as the static
 * {@code blocktable_cloth} model (D-024 scene 3), so only the tile-driven half
 * rides here: the inkwell and the quill, both gated on slot 0 holding an
 * {@code IScribeTools} item ({@code TileResearchTableRenderer.java:48}).</p>
 */
public final class ResearchTableWorldArt {

    /** The quill sprite — the original's {@code BlockTable.iconQuill}
     * ({@code textures/blocks/tablequill.png}, asset-mapping row 379). */
    public static final net.minecraft.resources.ResourceLocation QUILL_SPRITE =
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("thaumcraft", "block/tablequill");

    /** The table sheet the inkwell box lives on — {@code :33} bindTexture. */
    public static final net.minecraft.resources.ResourceLocation RESTABLE_TEXTURE =
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/models/restable.png");

    /** The table anchor: {@code glTranslatef(x+0.5, y+1.0, z+0.5)} then
     * {@code glRotatef(180, 1,0,0)} ({@code :34-35}); the BER local origin is
     * the block corner, so only the +0.5/+1.0/+0.5 and the X flip remain. */
    public static final float TABLE_ANCHOR_Y = 1.0F;
    public static final float TABLE_FLIP_X_DEG = 180.0F;

    /**
     * The original's meta switch ({@code :36-45}): md 2 rotates 270, md 3
     * rotates 90, md 4 rotates 180, every other meta (the port's research-table
     * base variant 5 included) keeps 0.
     */
    public static float tableYawDegrees(final int variant) {
        return switch (variant) {
            case 2 -> 270.0F;
            case 3 -> 90.0F;
            case 4 -> 180.0F;
            default -> 0.0F;
        };
    }

    /**
     * The inkwell box — {@code ModelResearchTable.Inkwell}: texture origin
     * (0, 44) on the 128x64 sheet, {@code addBox(0,0,0, 3,2,3)} at rotation
     * point {@code (-6, -2, 3)} ({@code ModelResearchTable.java:56-60}).
     * Drawn additive ({@code renderInkwell}'s {@code glBlendFunc(770, 771)}).
     */
    public static final LegacyBoxArt.PartBox INKWELL =
            LegacyBoxArt.legacyBox(0, 44, -6.0F, -2.0F, 3.0F, 3.0F, 2.0F, 3.0F, 128, 64);

    // The quill stack (TileResearchTableRenderer.java:51-54, 61):
    // rotY(-90), rotX(180), translate(-0.17, 0.1, -0.15), rotY(15), scale 0.5.
    public static final float QUILL_ROT_Y1_DEG = -90.0F;
    public static final float QUILL_ROT_X_DEG = 180.0F;
    public static final float QUILL_TRANSLATE_X = -0.17F;
    public static final float QUILL_TRANSLATE_Y = 0.1F;
    public static final float QUILL_TRANSLATE_Z = -0.15F;
    public static final float QUILL_ROT_Y2_DEG = 15.0F;
    public static final float QUILL_SCALE = 0.5F;

    /**
     * The 3D-item quad's plane offset — {@code ItemRenderer.renderItem}'s z
     * argument ({@code :63}, {@code 0.025F}). The quad spans one unit in x and
     * y (the original passed the icon's 16px width/height; the port's
     * established normalisation, {@code TubeFamilyBlockEntityRenderer}
     * valve plate, divides by 16) and carries the sprite mirrored in U:
     * {@code renderItem}'s vertex table puts {@code maxU} at x=0 and
     * {@code minU} at x=width (f1=getMaxU f2=getMinV f3=getMinU f4=getMaxV,
     * the r7d-resolved IIcon table).
     */
    public static final float QUILL_PLATE_Z = 0.025F;

    private ResearchTableWorldArt() {
    }
}
