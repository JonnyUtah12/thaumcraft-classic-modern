package com.jonnyutah12.thaumcraftclassic.assets;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Guards the BD-58 slice-4 atlas copy (build.gradle copyOriginalAtlasSprites,
 * t_d340ad1d): the cloth sheet and the mirror's portal pair are block-atlas
 * sprites in the port, but the original ships them outside {@code
 * textures/block/}, so the build copies them whole-file into the published
 * block directory and the models/plans address them there.
 *
 * <p>Three links are pinned. (1) The committed cloth model must address the
 * copied sprite ({@code thaumcraft:block/table}) and every face UV must fit
 * the baker's 16-unit grid — FaceBakery divides model UVs by 16 and maps
 * [0,16] onto the whole sprite cell, so a UV above 16 samples outside the
 * sprite into neighbouring atlas texels. The landed slice-4 model carried raw
 * pixel numbers (up to [32, 30]) that sampled empty sheet regions; that is
 * the regression this probe makes impossible. (2) The published copies must be
 * byte-for-byte the original files — no re-encode, no invented texels (D-004).
 * (3) The cloth sheet source must be at least 64x32, the size the ModelTable
 * boxes' canonical ModelRenderer rectangles reach.</p>
 *
 * <p>Links 2 and 3 need the overlay tree, so they assumption-skip on CI
 * (no {@code reference/} checkout), matching {@link
 * ParticleSpriteSlicingTest}. Link 1 reads committed JSON and runs
 * everywhere.</p>
 */
class AtlasSpriteCopyTest {

    /** The copy map, kept in step with {@code originalAtlasSpriteCopies} in build.gradle. */
    private static final String[][] COPIES = {
            {"table", "model", "models/table.png"},
            {"tunnel", "misc", "misc/tunnel.png"},
            {"particlefield", "misc", "misc/particlefield.png"},
    };

    /**
     * Link 1, runs everywhere: the shipped cloth model names the copied sprite
     * and stays inside the baker grid on every face.
     */
    @Test
    void clothModelNamesTheCopiedSpriteAndStaysInsideTheBakerGrid() throws IOException {
        final Path root = repoRoot();
        final Path model = root.resolve(
                "src/main/resources/assets/thaumcraft/models/block/blocktable_cloth.json");
        assertTrue(Files.isRegularFile(model), "cloth model missing: " + model);
        final JsonObject root0 = JsonParser.parseString(Files.readString(model)).getAsJsonObject();
        assertEquals("thaumcraft:block/table",
                root0.getAsJsonObject("textures").get("cloth").getAsString(),
                "the cloth must address the build-time atlas copy at textures/block/table.png "
                        + "(copyOriginalAtlasSprites) — models/table is not a block-atlas material");
        int faces = 0;
        for (final JsonElement element : root0.getAsJsonArray("elements")) {
            final JsonObject faces0 = element.getAsJsonObject().getAsJsonObject("faces");
            for (final String face : faces0.keySet()) {
                final JsonArray uv = faces0.getAsJsonObject(face).getAsJsonArray("uv");
                for (int i = 0; i < uv.size(); i++) {
                    final double v = uv.get(i).getAsDouble();
                    assertTrue(v >= 0.0 && v <= 16.0, "face " + face + " uv[" + i + "] = " + v
                            + " is outside the baker's [0,16] grid: FaceBakery divides model UVs by"
                            + " 16 and maps [0,16] onto the whole sprite cell, so a value above 16"
                            + " samples OUTSIDE the copied sheet into neighbouring atlas texels."
                            + " The original's pixel rectangles go in divided by 4 (x) and 2 (y)"
                            + " of the 64x32 sheet — see the model's __comment.");
                    faces++;
                }
            }
        }
        assertTrue(faces >= 24, "expected the four ModelTable boxes (24 faces), saw " + faces);
    }

    /**
     * Link 2, overlay-only: every published copy is byte-identical to its
     * source in the original tree (and the paired .mcmeta rides along).
     */
    @Test
    void publishedCopiesAreByteIdenticalToTheirSources() throws IOException {
        final Path out = Path.of(System.getProperty("tc.originalAtlasSpritesDir", ""))
                .resolve("assets/thaumcraft/textures/block");
        Assumptions.assumeTrue(Files.isDirectory(out),
                "atlas copy not generated (no overlay tree) — CI gates the copy through "
                        + "checkAssetPathsOverlayJar on the fixture jar");
        for (final String[] copy : COPIES) {
            final Path source = sourceDir(copy[1]).resolve(copy[2].substring(copy[2].indexOf('/') + 1));
            assertTrue(Files.isRegularFile(source), "copy source missing: " + source);
            final Path published = out.resolve(copy[0] + ".png");
            assertTrue(Files.isRegularFile(published),
                    "copyOriginalAtlasSprites did not publish " + published);
            assertArrayEquals(Files.readAllBytes(source), Files.readAllBytes(published),
                    copy[0] + ": the published sprite is not the original file byte-for-byte "
                            + "(no re-encode is allowed — D-004 ships the original texels)");
            final Path sourceMcmeta = Path.of(source + ".mcmeta");
            if (Files.isRegularFile(sourceMcmeta)) {
                assertTrue(Files.isRegularFile(Path.of(published + ".mcmeta")),
                        copy[0] + ": the source carries a .mcmeta the copy dropped");
                assertArrayEquals(Files.readAllBytes(sourceMcmeta),
                        Files.readAllBytes(Path.of(published + ".mcmeta")),
                        copy[0] + ": the published .mcmeta is not the original bytes");
            }
        }
    }

    /**
     * Link 3, overlay-only: the cloth sheet source meets the UV contract the
     * copy task states — at least 64x32, the size the ModelTable boxes'
     * canonical rectangles reach.
     */
    @Test
    void clothSheetSourceMeetsTheUvContract() throws IOException {
        final Path sheet = sourceDir("model").resolve("table.png");
        Assumptions.assumeTrue(Files.isRegularFile(sheet),
                "no overlay tree — the copy task states the same contract at build time");
        final BufferedImage image = ImageIO.read(sheet.toFile());
        assertTrue(image != null, "cannot decode " + sheet);
        assertTrue(image.getWidth() >= 64 && image.getHeight() >= 32,
                sheet + " is " + image.getWidth() + "x" + image.getHeight()
                        + "; blocktable_cloth.json addresses the ModelTable boxes' pixel"
                        + " rectangles which reach (64, 32) on the original sheet — the source"
                        + " (and the CI fixture) must carry at least that size");
    }

    private static Path sourceDir(final String which) {
        final String property = "model".equals(which)
                ? "tc.originalModelTexturesDir" : "tc.originalMiscTexturesDir";
        return Path.of(System.getProperty(property, ""));
    }

    private static Path repoRoot() {
        final String wired = System.getProperty("tc.repoRootDir", "");
        Assumptions.assumeTrue(!wired.isEmpty(), "tc.repoRootDir not wired — run through ./gradlew test");
        return Path.of(wired);
    }
}
