package com.jonnyutah12.thaumcraftclassic.render.art;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/**
 * Pins {@link JarWorldArt}'s formulas to {@code TileJarRenderer.java} and
 * enforces the published-sprite contract (D-005) over the slice-4 sources.
 *
 * <p>The plan adapter {@code plan(TileJarFillable)} cannot be constructed in
 * the unit harness (the catalog's deferred holders are unbound without a
 * bootstrapped registry), so the live tile-data mutation proof belongs to the
 * sibling card's GameTests ({@code t_9b8c0c39}), which place a real jar on the
 * server and mutate the tile. What is pinned here: every pure formula, and
 * every sprite literal the scene names.</p>
 */
class JarWorldArtTest {

    // ------------------------------------------------- fluid height (:110-112)

    @Test
    void fluidTopAtZeroIsTheBase() {
        assertEquals(JarWorldArt.FLUID_BASE_Y, JarWorldArt.fluidTop(0, 64), 1.0e-6F);
    }

    @Test
    void fluidTopAtHalfFillsHalfTheColumn() {
        // amount/max * 0.625 + 0.0625 = 0.5 * 0.625 + 0.0625 = 0.375
        assertEquals(0.375F, JarWorldArt.fluidTop(32, 64), 1.0e-6F);
    }

    @Test
    void fluidTopAtFullStaysInsideTheStack() {
        // 1.0 * 0.625 + 0.0625 = 0.6875 — under the shipped stack's glass
        assertEquals(0.6875F, JarWorldArt.fluidTop(64, 64), 1.0e-6F);
    }

    @Test
    void fluidTopGuardsADivisorOfZero() {
        assertEquals(JarWorldArt.FLUID_BASE_Y, JarWorldArt.fluidTop(5, 0), 1.0e-6F);
    }

    @Test
    void fluidGateMatchesTheOriginalAmountGreaterThanZero() {
        // TileJarRenderer.java:48
        assertFalse(JarWorldArt.fluidVisible(0));
        assertTrue(JarWorldArt.fluidVisible(1));
        assertTrue(JarWorldArt.fluidVisible(64));
    }

    // ------------------------------------------------- facing switch (:54-63)

    @Test
    void facingRotationsMatchTheOriginalSwitch() {
        assertEquals(0, JarWorldArt.facingRotationDegrees(2)); // north, the default
        assertEquals(180, JarWorldArt.facingRotationDegrees(3));
        assertEquals(270, JarWorldArt.facingRotationDegrees(4));
        assertEquals(90, JarWorldArt.facingRotationDegrees(5));
        assertEquals(0, JarWorldArt.facingRotationDegrees(0));
        assertEquals(0, JarWorldArt.facingRotationDegrees(1));
    }

    // ------------------------------------------------- crooked tilt (:65)

    @Test
    void tiltCyclesThroughFourDegrees() {
        // ("" .hashCode() == 0): (0 + x + 0) % 4 - 2 cycles -2, -1, 0, 1
        assertEquals(-2, JarWorldArt.tiltDegrees("", 0, 0));
        assertEquals(-1, JarWorldArt.tiltDegrees("", 1, 0));
        assertEquals(0, JarWorldArt.tiltDegrees("", 2, 0));
        assertEquals(1, JarWorldArt.tiltDegrees("", 3, 0));
        assertEquals(-2, JarWorldArt.tiltDegrees("", 4, 0));
    }

    @Test
    void tiltIsDeterministicAndCyclesWithX() {
        final int first = JarWorldArt.tiltDegrees("aer", 7, 2);
        assertEquals(first, JarWorldArt.tiltDegrees("aer", 7, 2));
        // A whole 4-step in x (or in facing) leaves the tilt unchanged (mod 4),
        // which pins the (hash + x + facing) % 4 - 2 structure of :65.
        assertEquals(first, JarWorldArt.tiltDegrees("aer", 11, 2));
        assertEquals(first, JarWorldArt.tiltDegrees("aer", 7, 6));
        assertEquals(first, JarWorldArt.tiltDegrees("aer", 7, -2));
    }

    // ------------------------------------------------- published sprites (D-005)

    private static final Pattern PATH_LITERAL =
            Pattern.compile("\"((?:textures/)?(?:block|item|misc|models|aspects)/[A-Za-z0-9_./-]+)\"");

    private static final List<String> SCENE_SOURCES = List.of(
            "src/main/java/com/jonnyutah12/thaumcraftclassic/render/art/JarWorldArt.java",
            "src/main/java/com/jonnyutah12/thaumcraftclassic/render/art/CrystalWorldArt.java",
            "src/main/java/com/jonnyutah12/thaumcraftclassic/client/render/JarCrystalWorldRenderers.java",
            "src/main/java/com/jonnyutah12/thaumcraftclassic/client/render/JarCrystalBlockEntityRenderers.java");

    private static final List<String> UNPUBLISHED_SPRITES = List.of("ironwood", "metalplate", "goldplate");

    @Test
    void everyQuotedSpriteLiteralIsAPublishedAssetMappingRow() throws Exception {
        final Set<String> published = publishedNewAssets();
        final Pattern png = Pattern.compile("\\.png$");
        final Pattern spriteId = Pattern.compile("^(?:block|item)/[A-Za-z0-9_]+$");
        int checked = 0;
        for (final String relative : SCENE_SOURCES) {
            final String source = Files.readString(repoRoot().resolve(relative), StandardCharsets.UTF_8);
            final Matcher matcher = PATH_LITERAL.matcher(source);
            while (matcher.find()) {
                final String literal = matcher.group(1);
                final boolean isFile = png.matcher(literal).find();
                final boolean isSpriteId = spriteId.matcher(literal).matches();
                if (!isFile && !isSpriteId) {
                    continue; // directory prefixes in javadoc, not sprite references
                }
                final String resolved = isFile ? literal : "textures/" + literal + ".png";
                assertTrue(published.contains(resolved),
                        relative + " names " + literal + " which is not a published docs/asset-mapping.csv new_asset row");
                checked++;
            }
        }
        assertTrue(checked >= 3, "expected at least the fluid, label and crystal sprites to be scanned, got " + checked);
    }

    @Test
    void noUnpublishedSpriteNameAppearsInTheSliceFourSources() throws Exception {
        for (final String relative : SCENE_SOURCES) {
            final String source = Files.readString(repoRoot().resolve(relative), StandardCharsets.UTF_8)
                    .toLowerCase(java.util.Locale.ROOT);
            for (final String sprite : UNPUBLISHED_SPRITES) {
                assertFalse(source.contains(sprite),
                        relative + " mentions the unpublished sprite name " + sprite + " (D-005)");
            }
        }
    }

    // ------------------------------------------------- harness

    /** The new_asset column of every docs/asset-mapping.csv row, quote-aware. */
    private static Set<String> publishedNewAssets() throws Exception {
        final Set<String> assets = new HashSet<>();
        for (final String line : Files.readAllLines(repoRoot().resolve("docs/asset-mapping.csv"),
                StandardCharsets.UTF_8)) {
            final List<String> fields = splitCsvLine(line);
            if (fields.size() >= 2) {
                assets.add(fields.get(1));
            }
        }
        assertFalse(assets.isEmpty(), "asset-mapping.csv parsed to zero rows");
        return assets;
    }

    private static List<String> splitCsvLine(final String line) {
        final List<String> fields = new ArrayList<>();
        final StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            final char c = line.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        current.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    current.append(c);
                }
            } else if (c == '"') {
                inQuotes = true;
            } else if (c == ',') {
                fields.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        fields.add(current.toString());
        return fields;
    }

    private static Path repoRoot() {
        final Path csv = Path.of(System.getProperty("tc.contentMappingFile", ""));
        final Path root = csv.getParent() == null ? Path.of(".") : csv.getParent().getParent();
        assertTrue(Files.isDirectory(root), "expected the repo root at " + root);
        return root;
    }
}