package com.jonnyutah12.thaumcraftclassic.tiles;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Transcription-table test for the original's {@code TileResearchTable.recalculateBonus()}
 * (reference {@code thaumcraft/common/tiles/TileResearchTable.java:188-303}) — the
 * passive bonus-aspect generation TC-M3-fu ports into
 * {@code tiles/TileResearchTable#recalculateBonus}.
 *
 * <p>Every branch of the original — the dark-sky ENTROPY ambient roll, the three
 * altitude AIR rolls, the ±8 crystal/ore/Material scan, and the bookshelf/jar
 * random-aspect branch — is pinned twice: once as a regex into the decompiled
 * reference source (so the transcription cannot drift from the original), and
 * once as a regex into the ported source (so the port cannot drift from the
 * transcription). The reference arm skips when the reference tree is absent,
 * exactly like {@code TaintRulesParityTest}; the ported-source arm always runs.
 * The branch table itself (aspect, block+meta, probability, guard) is the
 * {@link #BRANCHES} array, each row citing the original's line.</p>
 */
class ResearchTableBonusTranscriptionTest {

    /** The original's tile, relative to {@code reference/decompiled} (the decompiled
     *  tree nests the package under a {@code thaumcraft/} source root). */
    private static final String REF_TABLE =
            "thaumcraft/thaumcraft/common/tiles/TileResearchTable.java";
    /** The ported tile, relative to the repo root. */
    private static final String PORT_TABLE =
            "src/main/java/com/jonnyutah12/thaumcraftclassic/tiles/TileResearchTable.java";

    /**
     * The transcription table: one row per branch of the original's
     * recalculateBonus(), as {@code {description, reference-regex, port-regex}}.
     * Each regex pins the branch's block+meta (or Material) condition, its
     * probability and the aspect it merges; {@code .*?} gaps stand for the
     * original's guard chain (the {@code getAmount(...) < 1} test where the
     * branch has one) and for decompiler line wraps.
     */
    private static final String[][] BRANCHES = {
        // B1 (:189-194) ENTROPY ambient — night + dark + covered, 1/20, STACKS (no guard).
        {"ENTROPY ambient: !isDaytime + light<4 + !canBlockSeeTheSky, 1/20, stacks",
            "func_72935_r\\(\\).*?func_72957_l.*?< 4.*?func_72937_j.*?nextInt\\(20\\) == 0.*?merge\\(Aspect\\.ENTROPY, 1\\)",
            "isDay\\(\\).*?getRawBrightness.*?< 4.*?canSeeSky.*?rand\\.nextInt\\(20\\) == 0.*?merge\\(entropy, 1\\)"},
        // B2-B4 (:196-208) altitude AIR — three 1/20 rolls above 0.5/0.66/0.75, STACKS.
        {"altitude AIR at > 0.5 x actual height, 1/20",
            "func_72940_L\\(\\) \\* 0\\.5F.*?nextInt\\(20\\) == 0.*?merge\\(Aspect\\.AIR, 1\\)",
            "ORIGINAL_WORLD_HEIGHT \\* 0\\.5F.*?rand\\.nextInt\\(20\\) == 0.*?merge\\(air, 1\\)"},
        {"altitude AIR at > 0.66 x actual height, 1/20",
            "func_72940_L\\(\\) \\* 0\\.66F.*?nextInt\\(20\\) == 0.*?merge\\(Aspect\\.AIR, 1\\)",
            "ORIGINAL_WORLD_HEIGHT \\* 0\\.66F.*?rand\\.nextInt\\(20\\) == 0.*?merge\\(air, 1\\)"},
        {"altitude AIR at > 0.75 x actual height, 1/20",
            "func_72940_L\\(\\) \\* 0\\.75F.*?nextInt\\(20\\) == 0.*?merge\\(Aspect\\.AIR, 1\\)",
            "ORIGINAL_WORLD_HEIGHT \\* 0\\.75F.*?rand\\.nextInt\\(20\\) == 0.*?merge\\(air, 1\\)"},
        // B5 scan (:210-302) — ore/crystal/Material branches, each getAmount-guarded + return.
        {"scan: blockCustomOre md 1 -> AIR 1/20",
            "blockCustomOre && md == 1.*?getAmount\\(Aspect\\.AIR\\) < 1.*?nextInt\\(20\\) == 0.*?merge\\(Aspect\\.AIR, 1\\)",
            "isOre && oreMd == 1.*?getAmount\\(air\\) < 1.*?rand\\.nextInt\\(20\\) == 0.*?merge\\(air, 1\\)"},
        {"scan: blockCrystal md 0 -> AIR 1/10",
            "blockCrystal && md == 0.*?getAmount\\(Aspect\\.AIR\\) < 1.*?nextInt\\(10\\) == 0.*?merge\\(Aspect\\.AIR, 1\\)",
            "isCrystal && crystalMd == 0.*?getAmount\\(air\\) < 1.*?rand\\.nextInt\\(10\\) == 0.*?merge\\(air, 1\\)"},
        {"scan: blockCrystal md 1 -> FIRE 1/10",
            "blockCrystal && md == 1.*?getAmount\\(Aspect\\.FIRE\\) < 1.*?nextInt\\(10\\) == 0.*?merge\\(Aspect\\.FIRE, 1\\)",
            "isCrystal && crystalMd == 1.*?getAmount\\(fire\\) < 1.*?rand\\.nextInt\\(10\\) == 0.*?merge\\(fire, 1\\)"},
        {"scan: Material ground -> EARTH 1/20",
            "Material\\.field_151578_c.*?getAmount\\(Aspect\\.EARTH\\) < 1.*?nextInt\\(20\\) == 0.*?merge\\(Aspect\\.EARTH, 1\\)",
            "matGround\\).*?getAmount\\(earth\\) < 1.*?rand\\.nextInt\\(20\\) == 0.*?merge\\(earth, 1\\)"},
        {"scan: blockCustomOre md 4 -> EARTH 1/20",
            "blockCustomOre && md == 4.*?getAmount\\(Aspect\\.EARTH\\) < 1.*?nextInt\\(20\\) == 0.*?merge\\(Aspect\\.EARTH, 1\\)",
            "isOre && oreMd == 4.*?getAmount\\(earth\\) < 1.*?rand\\.nextInt\\(20\\) == 0.*?merge\\(earth, 1\\)"},
        {"scan: blockCrystal md 3 -> EARTH 1/10",
            "blockCrystal && md == 3.*?getAmount\\(Aspect\\.EARTH\\) < 1.*?nextInt\\(10\\) == 0.*?merge\\(Aspect\\.EARTH, 1\\)",
            "isCrystal && crystalMd == 3.*?getAmount\\(earth\\) < 1.*?rand\\.nextInt\\(10\\) == 0.*?merge\\(earth, 1\\)"},
        {"scan: Material water -> WATER 1/15",
            "Material\\.field_151586_h.*?getAmount\\(Aspect\\.WATER\\) < 1.*?nextInt\\(15\\) == 0.*?merge\\(Aspect\\.WATER, 1\\)",
            "matWater\\).*?getAmount\\(water\\) < 1.*?rand\\.nextInt\\(15\\) == 0.*?merge\\(water, 1\\)"},
        {"scan: blockCustomOre md 3 -> WATER 1/20",
            "blockCustomOre && md == 3.*?getAmount\\(Aspect\\.WATER\\) < 1.*?nextInt\\(20\\) == 0.*?merge\\(Aspect\\.WATER, 1\\)",
            "isOre && oreMd == 3.*?getAmount\\(water\\) < 1.*?rand\\.nextInt\\(20\\) == 0.*?merge\\(water, 1\\)"},
        {"scan: blockCrystal md 2 -> WATER 1/10",
            "blockCrystal && md == 2.*?getAmount\\(Aspect\\.WATER\\) < 1.*?nextInt\\(10\\) == 0.*?merge\\(Aspect\\.WATER, 1\\)",
            "isCrystal && crystalMd == 2.*?getAmount\\(water\\) < 1.*?rand\\.nextInt\\(10\\) == 0.*?merge\\(water, 1\\)"},
        {"scan: blockCustomOre md 5 -> ORDER 1/20",
            "blockCustomOre && md == 5.*?getAmount\\(Aspect\\.ORDER\\) < 1.*?nextInt\\(20\\) == 0.*?merge\\(Aspect\\.ORDER, 1\\)",
            "isOre && oreMd == 5.*?getAmount\\(order\\) < 1.*?rand\\.nextInt\\(20\\) == 0.*?merge\\(order, 1\\)"},
        {"scan: blockCrystal md 4 -> ORDER 1/10",
            "blockCrystal && md == 4.*?getAmount\\(Aspect\\.ORDER\\) < 1.*?nextInt\\(10\\) == 0.*?merge\\(Aspect\\.ORDER, 1\\)",
            "isCrystal && crystalMd == 4.*?getAmount\\(order\\) < 1.*?rand\\.nextInt\\(10\\) == 0.*?merge\\(order, 1\\)"},
        {"scan: blockCustomOre md 6 -> ENTROPY 1/20",
            "blockCustomOre && md == 6.*?getAmount\\(Aspect\\.ENTROPY\\) < 1.*?nextInt\\(20\\) == 0.*?merge\\(Aspect\\.ENTROPY, 1\\)",
            "isOre && oreMd == 6.*?getAmount\\(entropy\\) < 1.*?rand\\.nextInt\\(20\\) == 0.*?merge\\(entropy, 1\\)"},
        // crystal md 5 -> ENTROPY 1/10: the guard is inline in the else-if condition
        // (the decompile wraps it across lines), so pin the ENTROPY+1/10+merge combo.
        {"scan: blockCrystal md 5 -> ENTROPY 1/10 (guard inline)",
            "getAmount\\(Aspect\\.ENTROPY\\) < 1.*?nextInt\\(10\\) == 0.*?merge\\(Aspect\\.ENTROPY, 1\\)",
            "crystalMd == 5.*?getAmount\\(entropy\\) < 1.*?rand\\.nextInt\\(10\\) == 0.*?merge\\(entropy, 1\\)"},
        // ORDER fallback: the else of the circuits/piston-Material guard (:284).
        {"scan: ORDER fallback for circuits/piston-Material blocks, 1/20",
            "Material\\.field_151594_q && bm != Material\\.field_76233_E.*?getAmount\\(Aspect\\.ORDER\\) < 1.*?nextInt\\(20\\) == 0.*?merge\\(Aspect\\.ORDER, 1\\)",
            "!matPiston\\).*?getAmount\\(order\\) < 1.*?rand\\.nextInt\\(20\\) == 0.*?merge\\(order, 1\\)"},
        // fire/lava-Material or ore md 2 -> FIRE 1/20: the else of the branch-3 guard (:288).
        {"scan: fire/lava-Material or ore md 2 -> FIRE 1/20",
            "Material\\.field_151581_o && bm != Material\\.field_151587_i.*?getAmount\\(Aspect\\.FIRE\\) < 1.*?nextInt\\(20\\) == 0.*?merge\\(Aspect\\.FIRE, 1\\)",
            "!matFire && !matLava.*?getAmount\\(fire\\) < 1.*?rand\\.nextInt\\(20\\) == 0.*?merge\\(fire, 1\\)"},
        // B6 (:294-300) bookshelf 1/300 + jar md 1 1/200 -> one uniformly random aspect.
        {"bookshelf -> random aspect 1/300",
            "Blocks\\.field_150342_X.*?nextInt\\(300\\) == 0.*?nextInt\\(aspects\\.length\\)], 1\\)",
            "Blocks\\.BOOKSHELF.*?rand\\.nextInt\\(300\\) == 0.*?rand\\.nextInt\\(aspects\\.size\\(\\)\\)\\), 1\\)"},
        {"jar md 1 -> random aspect 1/200",
            "blockJar && md == 1.*?nextInt\\(200\\) == 0.*?nextInt\\(aspects\\.length\\)], 1\\)",
            "getValue\\(BlockJar\\.VARIANT\\) == 1.*?rand\\.nextInt\\(200\\) == 0.*?rand\\.nextInt\\(aspects\\.size\\(\\)\\)\\), 1\\)"},
    };

    @Test
    void everyBranchIsPresentInTheOriginalSource() throws IOException {
        final Path root = referenceRoot();
        assumeTrue(root != null,
                "the reference tree (reference/decompiled) is not present on this build");
        final String source = Files.readString(root.resolve(REF_TABLE), StandardCharsets.UTF_8);
        final List<String> missing = new ArrayList<>();
        for (final String[] branch : BRANCHES) {
            if (!source.matches("(?s).*" + branch[1] + ".*")) {
                missing.add(branch[0]);
            }
        }
        assertTrue(missing.isEmpty(),
                "branches not found in " + REF_TABLE + " (the port would drift from the original): "
                        + missing);
    }

    @Test
    void thePortedSourceImplementsEveryBranch() throws IOException {
        final String source = Files.readString(portedSource(), StandardCharsets.UTF_8);
        final List<String> missing = new ArrayList<>();
        for (final String[] branch : BRANCHES) {
            if (!source.matches("(?s).*" + branch[2] + ".*")) {
                missing.add(branch[0]);
            }
        }
        assertTrue(missing.isEmpty(),
                "branches not found in the ported " + PORT_TABLE + " (the port drifted from the "
                        + "transcription): " + missing);
    }

    @Test
    void theTranscriptionTableCoversEveryPrimalAndProbability() {
        final String joined = String.join("\n", Arrays.stream(BRANCHES)
                .map(b -> b[0]).toArray(String[]::new));
        for (final String primal : new String[]{"AIR", "FIRE", "WATER", "EARTH", "ORDER", "ENTROPY"}) {
            assertTrue(joined.contains(primal), "the transcription table never mentions " + primal);
        }
        assertTrue(joined.contains("1/20") && joined.contains("1/10") && joined.contains("1/15")
                && joined.contains("1/300") && joined.contains("1/200"),
                "the transcription table is missing an original probability bound");
        assertTrue(BRANCHES.length >= 21,
                "the transcription table lost a branch (expected >= 21, got " + BRANCHES.length + ")");
    }

    /** {@code reference/decompiled} under the repo root, or null when absent. */
    private static Path referenceRoot() {
        final List<Path> candidates = new ArrayList<>();
        final String property = System.getProperty("tc.referenceDecompiledDir", "");
        if (!property.isBlank()) {
            candidates.add(Path.of(property));
        }
        final String repoRoot = System.getProperty("tc.repoRootDir", "");
        if (!repoRoot.isBlank()) {
            final Path root = Path.of(repoRoot);
            candidates.add(root.resolve("../reference/decompiled").normalize());
            candidates.add(root.resolve("reference/decompiled").normalize());
        }
        candidates.add(Path.of("../reference/decompiled").toAbsolutePath().normalize());
        candidates.add(Path.of("../../reference/decompiled").toAbsolutePath().normalize());
        candidates.add(Path.of("../../../reference/decompiled").toAbsolutePath().normalize());
        for (final Path candidate : candidates) {
            if (Files.isDirectory(candidate)) {
                return candidate;
            }
        }
        return null;
    }

    /** The ported tile source, resolved off the wired repo root. */
    private static Path portedSource() {
        final String repoRoot = System.getProperty("tc.repoRootDir", "");
        if (!repoRoot.isBlank()) {
            final Path candidate = Path.of(repoRoot).resolve(PORT_TABLE).normalize();
            if (Files.isRegularFile(candidate)) {
                return candidate;
            }
        }
        final Path fallback = Path.of(PORT_TABLE).toAbsolutePath().normalize();
        if (!Files.isRegularFile(fallback)) {
            throw new UncheckedIOException(new IOException("missing ported source " + fallback));
        }
        return fallback;
    }
}