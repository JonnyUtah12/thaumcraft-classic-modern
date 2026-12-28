package com.jonnyutah12.thaumcraftclassic.client.render;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * TC-M7-01-r9 (t_4b74e109): the eldritch shell renderers (cap/altar, obelisk,
 * crab-spawner vent) are wired where NeoForge 21.1 will actually call them.
 * The registration event cannot be observed on a dedicated server (the
 * game-test harness never fires {@code EntityRenderersEvent.RegisterRenderers}
 * — the {@code MachineBlockEntityRenderersTest} / {@code EldritchTrioRenderersTest}
 * records), so the wiring is asserted at the source level: the four new tile
 * types on the MOD-bus subscriber, the cap renderer's per-tile texture split
 * and eye branch, the obelisk's bob/inrange/light seams, and the vent's
 * facing rotation. The r7b trio test covers the three pre-existing tiles.
 */
class EldritchShellRenderersTest {

    private static Path repoRoot() {
        Path p = Path.of("").toAbsolutePath();
        while (p != null && !Files.isDirectory(p.resolve("src/main/java"))) {
            p = p.getParent();
        }
        return p;
    }

    private static Path main(String... parts) {
        Path p = repoRoot().resolve("src/main/java/com/jonnyutah12/thaumcraftclassic");
        for (final String part : parts) {
            p = p.resolve(part);
        }
        return p;
    }

    private static String read(String... parts) throws IOException {
        return Files.readString(main(parts), StandardCharsets.UTF_8);
    }

    @Test
    void shellRenderersAndPlanExist() {
        for (final String name : new String[] {"EldritchCapBlockEntityRenderer.java",
                "EldritchObeliskBlockEntityRenderer.java", "EldritchCrabSpawnerBlockEntityRenderer.java"}) {
            assertTrue(Files.isRegularFile(main("client", "render", name)),
                    "the renderer must ship: " + name);
        }
        assertTrue(Files.isRegularFile(main("render", "art", "EldritchShellWorldArt.java")),
                "the shell plan must ship");
    }

    @Test
    void subscriberRegistersTheFourShellTilesWithTheOriginalsTextures() throws IOException {
        final String source = read("client", "render", "EldritchBlockEntityRenderers.java");
        assertTrue(source.contains("TILE_ELDRITCH_ALTAR"), "the altar tile type must be registered");
        assertTrue(source.contains("TILE_ELDRITCH_CAP"), "the capstone tile type must be registered");
        assertTrue(source.contains("TILE_ELDRITCH_OBELISK"), "the obelisk tile type must be registered");
        assertTrue(source.contains("TILE_ELDRITCH_CRAB_SPAWNER"),
                "the crab-spawner tile type must be registered");
        // ClientProxy.java:480-481: the altar rides the cap_altar sheet, the
        // capstone the plain cap sheet — the same renderer class, two textures.
        assertTrue(source.contains("CAP_ALTAR_TEXTURE"),
                "the altar must bind obelisk_cap_altar.png (ClientProxy:480)");
        assertTrue(source.contains("EldritchShellWorldArt.CAP_TEXTURE"),
                "the capstone must bind obelisk_cap.png (ClientProxy:481)");
    }

    @Test
    void capRendererDrawsShellOuterSwapAndAltarEyes() throws IOException {
        assumeTrue(Files.isRegularFile(main("client", "render", "EldritchCapBlockEntityRenderer.java")),
                "renderer missing");
        final String source = read("client", "render", "EldritchCapBlockEntityRenderer.java");
        assertTrue(source.contains("CAP_TILT_DEGREES") && source.contains("entityCutout"),
                "the Cap part rides the baked triangles tilted -90 about X, unblended");
        assertTrue(source.contains("CAP_TRIANGLES"), "the shell is the baked Cap group");
        assertTrue(source.contains("OuterLands.isOuterLands") && source.contains("CAP_OUTER_TEXTURE"),
                "the outer-dimension swap picks obelisk_cap_2.png (TileEldritchCapRenderer:44-46)");
        assertTrue(source.contains("instanceof TileEldritchAltar") && source.contains("getEyes()"),
                "the eyes draw only on the altar tile with eyes > 0 (:55)");
        assertTrue(source.contains("eyeDrawCount"), "the eye loop count rides the plan's threshold");
        assertTrue(source.contains("OBJECT_EYE") && source.contains("renderStatic"),
                "the eye is the itemEldritchObject meta-0 stack on the world-item route");
        assertTrue(source.contains("EYE_YAW_STEP_DEGREES") && source.contains("EYE_TILT_DEGREES"),
                "the per-eye yaw/spin/tilt ride the plan");
    }

    @Test
    void obeliskRendererDrawsPlanesSidesCapsOnTheBob() throws IOException {
        assumeTrue(Files.isRegularFile(main("client", "render", "EldritchObeliskBlockEntityRenderer.java")),
                "renderer missing");
        final String source = read("client", "render", "EldritchObeliskBlockEntityRenderer.java");
        assertTrue(source.contains("obeliskBob"), "the whole column rides the sin bob (:45-47)");
        assertTrue(source.contains("INRANGE_DISTANCE_SQ"),
                "the 512 inrange gate decides parallax vs the particlefield32 stand-in (:44)");
        assertTrue(source.contains("PARTICLE_FIELD32_TEXTURE"),
                "out of range the planes collapse to the else-branch quad");
        assertTrue(source.contains("particleFieldAdditive"),
                "in range the field sheet rides the additive pass (glBlendFunc(1,1))");
        assertTrue(source.contains("TUNNEL_TEXTURE"), "in range the tunnel sheet alpha-blends under it");
        assertTrue(source.contains("OBELISK_LIGHT_SAMPLE_Y"),
                "the lit pass samples the cell five above the tile (:65)");
        assertTrue(source.contains("SIDE_TEXTURE") && source.contains("SIDE_OUTER_TEXTURE"),
                "the side sheet swaps to _2 in the outer dimension (:69-72)");
        assertTrue(source.contains("OBELISK_LOWER_CAP_TILT_DEGREES") && source.contains("CAP_TILT_DEGREES"),
                "the cap OBJ draws twice: +90 X at the base, -90 X at the top (:90, :96)");
        assertTrue(source.contains("OBELISK_RENDER_HEIGHT"),
                "the render box spans y..y+5 (TileEldritchObelisk.java:24-28)");
        assertTrue(source.contains("OBELISK_SIDE_STANDOFF"),
                "the side quads ride the rotated frame translated -0.5 on Z (:82)");
    }

    @Test
    void crabSpawnerRendererDrawsTheVentRotatedByFacing() throws IOException {
        assumeTrue(Files.isRegularFile(main("client", "render", "EldritchCrabSpawnerBlockEntityRenderer.java")),
                "renderer missing");
        final String source = read("client", "render", "EldritchCrabSpawnerBlockEntityRenderer.java");
        assertTrue(source.contains("CRAB_VENT_TRIANGLES") && source.contains("CRAB_VENT_TEXTURE"),
                "the vent shell is the baked crabvent.obj over crabvent.png (:27-28)");
        assertTrue(source.contains("crabVentRotationDegrees") && source.contains("getFacing()"),
                "the shell rotates by the tile's facing (:25, :32-47)");
        assertTrue(source.contains("entityCutout"),
                "the original drew unblended — the cutout type is the faithful match");
        assertTrue(source.contains("CRAB_SPAWNER_RENDER_INFLATE"),
                "the render box is the cell inflated 1 (TileEldritchCrabSpawner.java:126-130)");
    }
}
