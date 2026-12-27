package com.jonnyutah12.thaumcraftclassic.render.art;

/**
 * The hanging banner's art plan (TC-M7-01-r7e, the banner half of the r7 chain).
 * Pure numbers — the original {@code TileBannerRenderer} matrix stack and the
 * {@code ModelBanner} boxes, transcribed line by line; the BER replays them
 * through {@code MachineBoxTessellation}.
 *
 * <p>The original drew the whole banner from code (the ISMR declines meta 8 in
 * world, {@code BlockWoodenDeviceRenderer:231-236}); the port ships the variant
 * as the BD-62 woodplain stand-in cube and this plan draws the banner over
 * it.</p>
 */
public final class BannerWorldArt {

    /** {@code :19-22}: cultist art when the tile carries neither aspect nor
     * colour, blank art otherwise. Direct sheets (asset-mapping rows 876-877). */
    public static final net.minecraft.resources.ResourceLocation CULTIST_TEXTURE =
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/models/banner_cultist.png");
    public static final net.minecraft.resources.ResourceLocation BLANK_TEXTURE =
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/models/banner_blank.png");

    /** True for the cultist sheet ({@code :19}). */
    public static boolean drawsCultist(final boolean hasAspect, final int color) {
        return !hasAspect && color == -1;
    }

    /** The anchor ({@code :23-24}): translate(y+1.5) then rotX(180); then the
     * world gate ({@code :27-31}): rotY(180) + rotY(facing * 360/16). */
    public static final float ANCHOR_Y = 1.5F;
    public static final float FLIP_X_DEG = 180.0F;
    public static final float BASE_YAW_DEG = 180.0F;

    public static float facingYawDegrees(final int facing) {
        return facing * 360.0F / 16.0F;
    }

    /** Wall-mounted banners shift toward the wall ({@code :33-37}). */
    public static final float WALL_TRANSLATE_Z = -0.4125F;

    // ModelBanner boxes (all texSize 128x64, render scale 0.0625 = 1/16).
    /** Pole: addBox(0,0,-1, 2,31,2) at rotation point (-1,-7,-2), UV (62,0). */
    public static final LegacyBoxArt.Part POLE = new LegacyBoxArt.Part(
            LegacyBoxArt.legacyBox(62, 0, 0, 0, -1, 2, 31, 2, 128, 64), new float[] {-1, -7, -2});
    /** Beam: addBox(-7,-7,-1, 14,2,2), UV (30,0). */
    public static final LegacyBoxArt.Part BEAM = new LegacyBoxArt.Part(
            LegacyBoxArt.legacyBox(30, 0, -7, -7, -1, 14, 2, 2, 128, 64), new float[] {0, 0, 0});
    /** Tabs B1/B2: addBox(-5,-7.5,-1.5, 2,3,3) and (3,-7.5,-1.5, 2,3,3), UV (0,29). */
    public static final LegacyBoxArt.Part TAB_LEFT = new LegacyBoxArt.Part(
            LegacyBoxArt.legacyBox(0, 29, -5, -7.5F, -1.5F, 2, 3, 3, 128, 64), new float[] {0, 0, 0});
    public static final LegacyBoxArt.Part TAB_RIGHT = new LegacyBoxArt.Part(
            LegacyBoxArt.legacyBox(0, 29, 3, -7.5F, -1.5F, 2, 3, 3, 128, 64), new float[] {0, 0, 0});
    /** Cloth: addBox(-7,0,-0.5, 14,28,1) at rotation point (0,-5,0), UV (0,0). */
    public static final LegacyBoxArt.Part CLOTH = new LegacyBoxArt.Part(
            LegacyBoxArt.legacyBox(0, 0, -7, 0, -0.5F, 14, 28, 1, 128, 64), new float[] {0, -5, 0});

    /**
     * The sway ({@code :52-54}): {@code f3 = x*7 + y*9 + z*13 + worldTime +
     * partialTick} (worldTime = the day time, {@code getWorldTime()});
     * {@code rx = (0.005 + 0.005*sin(f3*PI*0.02)) * PI} radians, applied about
     * the cloth's rotation point.
     */
    public static float swayRadians(final double x, final double y, final double z,
            final double worldTime, final float partialTick) {
        final double f3 = x * 7 + y * 9 + z * 13 + worldTime + partialTick;
        return (float) ((0.005F + 0.005F * Math.sin(f3 * Math.PI * 0.02F)) * Math.PI);
    }

    // The aspect emblem (:57-65): translate(0,0,0.05001), scale 0.0375,
    // rotY(180), rotX(-rx*2 in degrees), UtilsFX.drawTag(-8, 4, aspect, 0, 0,
    // 0.0, 771, 0.75F, false) — drawTag's quad spans (x, y)..(x+16, y+16) px.
    public static final float EMBLEM_Z = 0.05001F;
    public static final float EMBLEM_SCALE = 0.0375F;
    public static final float EMBLEM_X0_PX = -8.0F;
    public static final float EMBLEM_Y0_PX = 4.0F;
    public static final float EMBLEM_X1_PX = 8.0F;
    public static final float EMBLEM_Y1_PX = 20.0F;
    public static final float EMBLEM_ALPHA = 0.75F;

    /** The emblem's counter-sway: rotX(-rx * 180/PI * 2) degrees ({@code :61}). */
    public static float emblemCounterSwayDegrees(final float swayRadians) {
        return -swayRadians * (180.0F / (float) Math.PI) * 2.0F;
    }

    /**
     * Wall-mount facing from the clicked side (original
     * {@code BlockWoodenDeviceItem.onItemUse}: side 2 -> 8, 3 -> 0, 4 -> 4,
     * 5 -> 12 in ForgeDirection ordinals; 1.21.1 Directions map the same).
     */
    public static int wallFacingFor(final net.minecraft.core.Direction face) {
        return switch (face) {
            case NORTH -> 8;
            case SOUTH -> 0;
            case WEST -> 4;
            case EAST -> 12;
            default -> 0;
        };
    }

    /** Pole-mount facing from the player yaw ({@code MathHelper.floor((yaw+180)
     * * 16/360 + 0.5) & 15}). */
    public static int poleFacingFor(final float playerYaw) {
        return (int) Math.floor((playerYaw + 180.0F) * 16.0F / 360.0F + 0.5) & 15;
    }

    private BannerWorldArt() {
    }
}
