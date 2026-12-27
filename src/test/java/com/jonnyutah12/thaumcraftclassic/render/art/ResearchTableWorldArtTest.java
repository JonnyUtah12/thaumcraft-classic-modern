package com.jonnyutah12.thaumcraftclassic.render.art;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * TC-M7-01-r7e (t_11f1443a): the research table scribe-kit plan pins the
 * original {@code TileResearchTableRenderer} matrix stack and the
 * {@code ModelResearchTable} inkwell box line by line (the r6 ride named by
 * BD-58/BD-62).
 */
class ResearchTableWorldArtTest {

    @Test
    void metaSwitchMatchesOriginal() {
        // TileResearchTableRenderer.java:36-45: case 2 -> 270, case 3 -> 90,
        // case 4 -> 180, default 0 (the port's research-table base variant 5).
        assertEquals(270.0F, ResearchTableWorldArt.tableYawDegrees(2));
        assertEquals(90.0F, ResearchTableWorldArt.tableYawDegrees(3));
        assertEquals(180.0F, ResearchTableWorldArt.tableYawDegrees(4));
        assertEquals(0.0F, ResearchTableWorldArt.tableYawDegrees(5));
        assertEquals(0.0F, ResearchTableWorldArt.tableYawDegrees(0));
    }

    @Test
    void inkwellBoxMatchesModelResearchTable() {
        // ModelResearchTable.java:56-60: texture origin (0, 44) on the 128x64
        // sheet, addBox(0,0,0, 3,2,3) at rotation point (-6, -2, 3).
        final LegacyBoxArt.PartBox inkwell = ResearchTableWorldArt.INKWELL;
        assertEquals(-6.0F / 16.0F, inkwell.from()[0], 1e-6);
        assertEquals(-2.0F / 16.0F, inkwell.from()[1], 1e-6);
        assertEquals(3.0F / 16.0F, inkwell.from()[2], 1e-6);
        assertEquals(-3.0F / 16.0F, inkwell.to()[0], 1e-6);
        assertEquals(0.0F, inkwell.to()[1], 1e-6);
        assertEquals(6.0F / 16.0F, inkwell.to()[2], 1e-6);
        // Legacy addBox UV layout (u=0, v=44, w=3, h=2, d=3, 128x64 sheet):
        // the north face rect is (u+d, v+d) .. (u+d+w, v+d+h).
        assertEquals(3.0F / 128.0F, inkwell.uvNorth()[0], 1e-6);
        assertEquals(47.0F / 64.0F, inkwell.uvNorth()[1], 1e-6);
        assertEquals(6.0F / 128.0F, inkwell.uvNorth()[2], 1e-6);
        assertEquals(49.0F / 64.0F, inkwell.uvNorth()[3], 1e-6);
    }

    @Test
    void quillStackMatchesOriginal() {
        // TileResearchTableRenderer.java:51-54, 61-63.
        assertEquals(-90.0F, ResearchTableWorldArt.QUILL_ROT_Y1_DEG);
        assertEquals(180.0F, ResearchTableWorldArt.QUILL_ROT_X_DEG);
        assertEquals(-0.17F, ResearchTableWorldArt.QUILL_TRANSLATE_X);
        assertEquals(0.1F, ResearchTableWorldArt.QUILL_TRANSLATE_Y);
        assertEquals(-0.15F, ResearchTableWorldArt.QUILL_TRANSLATE_Z);
        assertEquals(15.0F, ResearchTableWorldArt.QUILL_ROT_Y2_DEG);
        assertEquals(0.5F, ResearchTableWorldArt.QUILL_SCALE);
        assertEquals(0.025F, ResearchTableWorldArt.QUILL_PLATE_Z);
    }

    @Test
    void spriteAndTexturePaths() {
        // The quill is a block-atlas sprite (asset-mapping row 379); the
        // inkwell sheet is the direct restable.png (row 988).
        assertEquals("thaumcraft:block/tablequill", ResearchTableWorldArt.QUILL_SPRITE.toString());
        assertEquals("thaumcraft:textures/models/restable.png",
                ResearchTableWorldArt.RESTABLE_TEXTURE.toString());
    }

    @Test
    void tableAnchorIsTopCentre() {
        // :34-35 — translate(x+0.5, y+1.0, z+0.5) then rotX(180).
        assertEquals(1.0F, ResearchTableWorldArt.TABLE_ANCHOR_Y);
        assertEquals(180.0F, ResearchTableWorldArt.TABLE_FLIP_X_DEG);
    }

    @Test
    void planCarriesNoState() {
        // The art plan is pure numbers: exactly the constants pinned above.
        java.util.Arrays.stream(ResearchTableWorldArt.class.getDeclaredFields())
                .forEach(f -> {
                    org.junit.jupiter.api.Assertions.assertTrue(
                            java.lang.reflect.Modifier.isStatic(f.getModifiers()),
                            f + " must be static");
                    org.junit.jupiter.api.Assertions.assertTrue(
                            java.lang.reflect.Modifier.isFinal(f.getModifiers()),
                            f + " must be final");
                });
    }
}
