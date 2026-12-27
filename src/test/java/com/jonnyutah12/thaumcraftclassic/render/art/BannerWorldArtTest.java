package com.jonnyutah12.thaumcraftclassic.render.art;

import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * TC-M7-01-r7e (t_11f1443a): the hanging banner plan pins the original
 * {@code TileBannerRenderer} matrix stack, the {@code ModelBanner} boxes and
 * the {@code BlockWoodenDeviceItem} facing maps line by line.
 */
class BannerWorldArtTest {

    @Test
    void textureChoiceMatchesOriginal() {
        // :19-22 — cultist art only when the tile carries neither aspect nor colour.
        assertTrue(BannerWorldArt.drawsCultist(false, -1));
        assertFalse(BannerWorldArt.drawsCultist(true, -1));
        assertFalse(BannerWorldArt.drawsCultist(false, 0));
        assertFalse(BannerWorldArt.drawsCultist(false, 15));
    }

    @Test
    void facingYawMatchesOriginal() {
        // :30 — glRotatef(facing * 360 / 16).
        assertEquals(0.0F, BannerWorldArt.facingYawDegrees(0));
        assertEquals(90.0F, BannerWorldArt.facingYawDegrees(4));
        assertEquals(180.0F, BannerWorldArt.facingYawDegrees(8));
        assertEquals(270.0F, BannerWorldArt.facingYawDegrees(12));
    }

    @Test
    void wallAndPoleFacingMatchOriginalItem() {
        // BlockWoodenDeviceItem.java:97-116 — side 2 -> 8, 3 -> 0, 4 -> 4,
        // 5 -> 12 (ForgeDirection ordinals = 1.21.1 Directions); pole facing
        // MathHelper.floor((yaw+180)*16/360 + 0.5) & 15.
        assertEquals(8, BannerWorldArt.wallFacingFor(Direction.NORTH));
        assertEquals(0, BannerWorldArt.wallFacingFor(Direction.SOUTH));
        assertEquals(4, BannerWorldArt.wallFacingFor(Direction.WEST));
        assertEquals(12, BannerWorldArt.wallFacingFor(Direction.EAST));
        assertEquals(8, BannerWorldArt.poleFacingFor(0.0F));
        assertEquals(12, BannerWorldArt.poleFacingFor(90.0F));
        assertEquals(4, BannerWorldArt.poleFacingFor(-90.0F));
        assertEquals(0, BannerWorldArt.poleFacingFor(180.0F));
    }

    @Test
    void swayLawMatchesOriginal() {
        // :52-54 — rx = (0.005 + 0.005*sin(f3*PI*0.02)) * PI, f3 = x*7+y*9+z*13+t.
        assertEquals(0.005F * Math.PI, BannerWorldArt.swayRadians(0, 0, 0, 0, 0.0F), 1e-6);
        // The sway stays in [0, 0.01*PI] and varies with position.
        final double max = 0.01F * Math.PI;
        double a = -1;
        double b = -1;
        for (int t = 0; t < 2000; t += 7) {
            final double v = BannerWorldArt.swayRadians(3, 64, -9, t, 0.5F);
            assertTrue(v >= 0.0 && v <= max + 1e-6, "sway out of band: " + v);
            if (a < 0) {
                a = v;
            }
            b = v;
        }
        assertTrue(Math.abs(a - b) > 1e-9, "the sway must move with time");
    }

    @Test
    void emblemFiguresMatchOriginal() {
        // :57-65 — translate(0,0,0.05001), scale 0.0375, drawTag(-8, 4) whose
        // quad spans (x, y)..(x+16, y+16) px, alpha 0.75; counter-sway -rx*2.
        assertEquals(0.05001F, BannerWorldArt.EMBLEM_Z);
        assertEquals(0.0375F, BannerWorldArt.EMBLEM_SCALE);
        assertEquals(-8.0F, BannerWorldArt.EMBLEM_X0_PX);
        assertEquals(4.0F, BannerWorldArt.EMBLEM_Y0_PX);
        assertEquals(8.0F, BannerWorldArt.EMBLEM_X1_PX);
        assertEquals(20.0F, BannerWorldArt.EMBLEM_Y1_PX);
        assertEquals(0.75F, BannerWorldArt.EMBLEM_ALPHA);
        assertEquals(-180.0F, BannerWorldArt.emblemCounterSwayDegrees((float) (Math.PI / 2)), 1e-3);
    }

    @Test
    void modelBoxesMatchModelBanner() {
        // ModelBanner.java — texSize 128x64, render scale 0.0625.
        // Pole: addBox(0,0,-1, 2,31,2) at rotation point (-1,-7,-2), UV (62,0).
        assertEquals(0.0F, BannerWorldArt.POLE.box().from()[0], 1e-6);
        assertEquals(2.0F / 16.0F, BannerWorldArt.POLE.box().to()[0], 1e-6);
        assertEquals(31.0F / 16.0F, BannerWorldArt.POLE.box().to()[1], 1e-6);
        assertEquals(-1.0F, BannerWorldArt.POLE.rotationPoint()[0]);
        assertEquals(-7.0F, BannerWorldArt.POLE.rotationPoint()[1]);
        assertEquals(-2.0F, BannerWorldArt.POLE.rotationPoint()[2]);
        // Cloth: addBox(-7,0,-0.5, 14,28,1) at rotation point (0,-5,0).
        assertEquals(-7.0F / 16.0F, BannerWorldArt.CLOTH.box().from()[0], 1e-6);
        assertEquals(7.0F / 16.0F, BannerWorldArt.CLOTH.box().to()[0], 1e-6);
        assertEquals(28.0F / 16.0F, BannerWorldArt.CLOTH.box().to()[1], 1e-6);
        assertEquals(-5.0F, BannerWorldArt.CLOTH.rotationPoint()[1]);
        // Beam: addBox(-7,-7,-1, 14,2,2).
        assertEquals(2.0F / 16.0F, BannerWorldArt.BEAM.box().to()[1] - BannerWorldArt.BEAM.box().from()[1], 1e-6);
        // Tabs at x -5 and 3, 2px wide.
        assertEquals(-5.0F / 16.0F, BannerWorldArt.TAB_LEFT.box().from()[0], 1e-6);
        assertEquals(3.0F / 16.0F, BannerWorldArt.TAB_RIGHT.box().from()[0], 1e-6);
        // Wall shift (TileBannerRenderer.java:36).
        assertEquals(-0.4125F, BannerWorldArt.WALL_TRANSLATE_Z);
    }

    @Test
    void directSheetPathsArePublished() {
        // asset-mapping rows 876-877.
        assertEquals("thaumcraft:textures/models/banner_cultist.png",
                BannerWorldArt.CULTIST_TEXTURE.toString());
        assertEquals("thaumcraft:textures/models/banner_blank.png",
                BannerWorldArt.BLANK_TEXTURE.toString());
    }
}
