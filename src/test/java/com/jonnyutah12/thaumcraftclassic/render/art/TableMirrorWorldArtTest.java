package com.jonnyutah12.thaumcraftclassic.render.art;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * BD-58 slice 4 (t_9a611ffb): the table + mirror world-art plans are the
 * original's arithmetic, and every {@code thaumcraft:} sprite they name is a
 * published {@code docs/asset-mapping.csv} row (D-005 / the published-sprite
 * contract). D-024 routes the table as a published block state (no TER) and the
 * mirror pane + portal as a TER; these probes pin both plans' formulas at exact
 * values so a drift names itself, and pin the sprite contract over the plan
 * sources.
 *
 * <p>The mirror formulas are the 1.7.10 {@code TileMirrorRenderer}'s: the pane
 * swap and standoff ({@code :617-629}), the instability jitter
 * ({@code :578-582}). The table formulas are {@code TileTableRenderer}'s: the
 * cloth gate {@code md < 6} ({@code :22}) and the pair-placed 90° yaw
 * ({@code :27-29}). The spa has no plan here — D-024 scene 6 routes it to placed
 * fluid blocks (no renderer) — and the armourer's stand is declined (phantom
 * citations, no block in the port), pinned below.</p>
 *
 * <p>Unit tests run from the project dir, so the source scans resolve from the
 * repo root found by walking up (the shape {@code DeviceTintRegistrationTest}
 * records; a cwd-relative path reads nothing under Gradle).</p>
 */
class TableMirrorWorldArtTest {

    // --------------------------------------------------------------- mirror

    @Test
    void mirrorPaneSwapsWithTheLink() {
        // TileMirrorRenderer.java:617-629: the linked branch draws the
        // mirrorpanetrans quad (:621), the unlinked branch the mirrorpane quad
        // (:629), both at the 0.02F + jitter standoff (:620, :628).
        final var linked = MirrorWorldArt.plan(true, 0.0F);
        final var unlinked = MirrorWorldArt.plan(false, 0.0F);
        assertEquals(MirrorWorldArt.PANE_TRANSPARENT_SPRITE, linked.paneSprite(),
                "linked draws mirrorpanetrans (:621)");
        assertEquals(MirrorWorldArt.PANE_SPRITE, unlinked.paneSprite(), "unlinked draws mirrorpane (:629)");
        assertEquals(0.02F, unlinked.paneOffset(), 1.0E-5F, "the pane standoff is 0.02F (:628)");
        assertEquals(0.02F + MirrorWorldArt.jitter(50, 1.0F),
                MirrorWorldArt.plan(true, MirrorWorldArt.jitter(50, 1.0F)).paneOffset(), 1.0E-5F,
                "a live link's pane rides the instability jitter (:620 standoff, :578-581 jitter)");
        assertEquals(MirrorWorldArt.TUNNEL_SPRITE, linked.tunnelSprite(),
                "a linked mirror draws the tunnel layer (:27)");
        assertEquals(MirrorWorldArt.FIELD_SPRITE, linked.fieldSprite(),
                "a linked mirror draws the particlefield layer (:28)");
        assertEquals(null, unlinked.tunnelSprite(), "an unlinked mirror draws no portal tunnel");
        assertEquals(null, unlinked.fieldSprite(), "an unlinked mirror draws no particlefield");
    }

    @Test
    void mirrorJitterIsInstabilityOverTenThousand() {
        // TileMirrorRenderer.java:578-581: random * instability / 10000.
        assertEquals(0.005F, MirrorWorldArt.jitter(50, 1.0F), 1.0E-6F);
        assertEquals(0.0F, MirrorWorldArt.jitter(0, 1.0F), 1.0E-6F, "no instability, no jitter");
        assertEquals(0.0F, MirrorWorldArt.jitter(-5, 1.0F), 1.0E-6F, "a negative instability clamps to none");
        assertTrue(MirrorWorldArt.jitter(9000, 0.3F) < 9000 / 10000.0F, "the random scales it down");
    }

    @Test
    void mirrorPortalInsetIsTheOriginalsPointThreeOneTwoFive() {
        // TileMirrorRenderer.java:41 — p = 0.1875F, the portal quad's inset.
        assertEquals(0.1875F, MirrorWorldArt.PORTAL_INSET, 1.0E-6F,
                "the portal inset is 0.1875F (:41)");
    }

    // ----------------------------------------------------------------- table

    @Test
    void tableClothIsGatedToVariantsZeroThroughFive() {
        // TileTableRenderer.java:22 — the cloth draws for md < 6 only; the
        // research-table parts (2-5 are cloth, 6-13 are not) and the
        // deconstruction/workbench metas (14/15) never draw it.
        for (int v = 0; v <= TableWorldArt.CLOTH_LAST_VARIANT; v++) {
            assertTrue(TableWorldArt.drawsCloth(v), "variant " + v + " draws the cloth (md < 6, :22)");
        }
        for (int v = TableWorldArt.CLOTH_LAST_VARIANT + 1; v <= 15; v++) {
            assertFalse(TableWorldArt.drawsCloth(v), "variant " + v + " draws no cloth (md >= 6, :22)");
        }
        assertFalse(TableWorldArt.drawsCloth(-1), "a negative variant draws nothing");
        assertEquals(5, TableWorldArt.CLOTH_LAST_VARIANT, "the gate is md < 6, so the last cloth variant is 5");
    }

    @Test
    void tableClothYawIsNinetyOnThePairPlacedVariant() {
        // TileTableRenderer.java:27-29 — metadata 1 (the pair-placed cloth) gets
        // one extra 90° Y rotation; every other variant keeps the base.
        assertEquals(90, TableWorldArt.clothYaw(TableWorldArt.PAIR_PLACEMENT_VARIANT),
                "the pair-placed variant 1 rotates 90° about Y (:27-29)");
        for (int v : new int[]{0, 2, 3, 4, 5, 6, 14, 15}) {
            assertEquals(0, TableWorldArt.clothYaw(v), "variant " + v + " keeps the base yaw");
        }
        assertEquals(TableWorldArt.PAIR_PLACEMENT_VARIANT, 1, "the pair-placed variant is metadata 1");
    }

    @Test
    void tablePlanCarriesTheClothSpriteAndGate() {
        // The plan is the formula the blockstate encodes (D-024 scene 3: a
        // published block state, no TER). The cloth sheet is the block-atlas
        // publication of the published models/table row
        // (TileTableRenderer.java:24; t_bd90fb69).
        final var cloth = TableWorldArt.plan(0);
        assertTrue(cloth.cloth(), "variant 0 carries the cloth");
        assertEquals(TableWorldArt.CLOTH_SPRITE, cloth.sprite(),
                "the cloth binds the atlas publication of models/table (:24)");
        assertEquals(0, cloth.yawDeg(), "variant 0 has no extra yaw");
        final var paired = TableWorldArt.plan(1);
        assertEquals(90, paired.yawDeg(), "variant 1 (pair-placed) carries the 90° yaw");
        final var noCloth = TableWorldArt.plan(14);
        assertFalse(noCloth.cloth(), "the deconstruction table (14) carries no cloth");
    }

    @Test
    void tableClothSpriteIsThePublishedBlockAtlasRow() {
        // The sheet the block atlas collects: the build-time atlas publication
        // copy of the original's textures/models/table.png row (t_bd90fb69 —
        // 1.21.1's block atlas scans only textures/block|item/, so the cloth
        // model names thaumcraft:block/table; TileTableRenderer.java:24 bound
        // the original's textures/models/table.png).
        assertEquals("thaumcraft", TableWorldArt.CLOTH_SPRITE.getNamespace());
        assertEquals("block/table", TableWorldArt.CLOTH_SPRITE.getPath(),
                "the cloth sheet is the published textures/block/table.png atlas row "
                        + "of the textures/models/table.png original (TileTableRenderer.java:24)");
    }

    // -------------------------------------------------- published sprites

    /**
     * Every {@code thaumcraft:} sprite constant the table + mirror plans name
     * must be a published row of {@code docs/asset-mapping.csv} (D-005). The
     * scan reads the two plan sources this card owns and matches each
     * {@code fromNamespaceAndPath("thaumcraft", "X/Y")} against the CSV's
     * published target (a {@code textures/blocks/} source row publishes a
     * {@code textures/block/} target in 1.21.1, so either column matches).
     */
    @Test
    void everyThaumcraftSpriteNamedByTheArtIsAPublishedRow() throws IOException {
        final Path csv = findRepoRoot().resolve("docs/asset-mapping.csv");
        assumeTrue(Files.isRegularFile(csv), "docs/asset-mapping.csv missing — running outside the repo");
        final List<String> rows = Files.readAllLines(csv, StandardCharsets.UTF_8);

        final Pattern constant = Pattern.compile(
                "fromNamespaceAndPath\\(\\s*\"thaumcraft\"\\s*,\\s*\"([a-z0-9_]+/[a-z0-9_]+)\"\\s*\\)");
        int checked = 0;
        for (final String plan : List.of("MirrorWorldArt.java", "TableWorldArt.java")) {
            final Path source = findRepoRoot()
                    .resolve("src/main/java/com/jonnyutah12/thaumcraftclassic/render/art/" + plan);
            assumeTrue(Files.isRegularFile(source), plan + " missing");
            final Matcher matcher = constant.matcher(Files.readString(source, StandardCharsets.UTF_8));
            while (matcher.find()) {
                final String path = matcher.group(1);
                final String target = "textures/" + path + ".png";
                final boolean published = rows.stream().anyMatch(
                        row -> row.startsWith(target + ",") || row.contains("," + target + ","));
                assertTrue(published, plan + " names the sprite path " + path
                        + " which has no published row " + target + " (D-005 / published-sprite contract)");
                checked++;
            }
        }
        // mirrorpane, mirrorpanetrans, tunnel, particlefield (mirror) + table (cloth).
        assertTrue(checked >= 5,
                "the scan must find the five sprite constants (pane, panetrans, tunnel, field, table); "
                        + "checked " + checked);
    }

    /**
     * The acceptance criterion: the unpublished sprite set ({@code ironwood},
     * {@code metalplate}, {@code goldplate} — no asset-mapping row at all) is
     * named by none of this card's render art.
     */
    @Test
    void noUnpublishedSpriteIsNamedByTheArt() throws IOException {
        final Path artDir = findRepoRoot()
                .resolve("src/main/java/com/jonnyutah12/thaumcraftclassic/render/art");
        assumeTrue(Files.isDirectory(artDir), "render/art missing");
        try (final var files = Files.list(artDir)) {
            for (final Path source : files.toList()) {
                final String text = Files.readString(source, StandardCharsets.UTF_8).toLowerCase();
                for (final String unpublished : List.of("ironwood", "metalplate", "goldplate")) {
                    assertFalse(text.contains(unpublished),
                            source.getFileName() + " names the unpublished sprite '" + unpublished
                                    + "' (no asset-mapping row; D-005 forbids it)");
                }
            }
        }
    }

    // ------------------------------------------------------------- declines

    /**
     * The armourer's stand is declined (D-024 scene 4): the card's
     * {@code BlockArmourersStandRenderer} / {@code BlockEntityDummyRenderer}
     * citations are phantoms and the port ships no such block. The decline must
     * not grow a plan class or a registration.
     */
    @Test
    void armourerStandDeclinesBecauseTheReferenceHasNoRenderer() throws IOException {
        final Path artDir = findRepoRoot()
                .resolve("src/main/java/com/jonnyutah12/thaumcraftclassic/render/art");
        assumeTrue(Files.isDirectory(artDir), "render/art missing");
        try (final var files = Files.list(artDir)) {
            assertTrue(files.noneMatch(p -> {
                final String n = p.getFileName().toString().toLowerCase();
                return n.contains("armature") || n.contains("armour") || n.contains("dummy")
                        || n.contains("mannequin");
            }), "the declined armourer's-stand scene must not grow a plan class");
        }
        final Path registration = findRepoRoot()
                .resolve("src/main/java/com/jonnyutah12/thaumcraftclassic/client/render/"
                        + "MirrorBlockEntityRenderers.java");
        assumeTrue(Files.isRegularFile(registration), "the mirror registration must ship");
        final String source = Files.readString(registration, StandardCharsets.UTF_8).toLowerCase();
        // The decline lives in the javadoc, never in a registerBlockEntityRenderer call.
        for (final String line : source.lines().filter(l -> l.contains("registerblockentityrenderer")).toList()) {
            assertFalse(line.contains("armature") || line.contains("armour") || line.contains("dummy")
                            || line.contains("mannequin"),
                    "the registration must register no armourer's-stand scene: the reference has no "
                            + "armourer/dummy renderer to port (D-024 scene 4); line = " + line);
        }
    }

    // ---------------------------------------------------------------- plumbing

    static Path findRepoRoot() {
        Path dir = Path.of("").toAbsolutePath();
        while (dir != null && !Files.isDirectory(dir.resolve("src/main/java"))) {
            dir = dir.getParent();
        }
        assumeTrue(dir != null, "no repo root found from the test working dir");
        return dir;
    }
}