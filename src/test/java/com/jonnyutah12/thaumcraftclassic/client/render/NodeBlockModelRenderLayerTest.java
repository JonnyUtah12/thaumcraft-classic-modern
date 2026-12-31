package com.jonnyutah12.thaumcraftclassic.client.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.jonnyutah12.thaumcraftclassic.blocks.BlockAiry;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/**
 * The blockairy block model must not render in the solid layer (TC-fu,
 * alpha.10 playtest: "the nodes are just a black box").
 *
 * <p><b>The defect.</b> {@code blockairy_airy.json} is a {@code cube_all}
 * over the fully transparent {@code thaumcraft:block/blank} sprite (the
 * overlay-only blank, {@code docs/asset-mapping.csv} row 217). A block model
 * with no {@code render_type} lands in the SOLID layer, and 1.21.1's
 * {@code rendertype_solid.fsh} has NO alpha discard — every transparent
 * pixel writes its RGB (0,0,0) and the block renders as a black cube. That
 * is the black box the vis node (blockairy variant 0) showed in game; the
 * BER strips were drawing fine on top of it.</p>
 *
 * <p><b>The fix.</b> {@code "render_type": "cutout"} — the cutout shader
 * discards {@code alpha < 0.1}, the SAME threshold the 1.7.10 terrain pass
 * used ({@code glAlphaFunc(GL_GREATER, 0.1F)} — the state
 * {@code TileNodeRenderer} restores at L154/L168), so the blank cube
 * disappears exactly as it did in the original and the node's whole look
 * comes from the reveal-gated BER again.</p>
 *
 * <p>The three arms pin the whole chain the defect broke: the blockstate
 * routes every variant through the airy model, the model declares the cutout
 * layer over the blank sprite, and the blank sprite really is fully
 * transparent (the premise the cutout discard relies on).</p>
 */
class NodeBlockModelRenderLayerTest {

    private static final String BLOCKSTATE =
            "src/main/resources/assets/thaumcraft/blockstates/blockairy.json";
    private static final String AIRY_MODEL =
            "src/main/resources/assets/thaumcraft/models/block/blockairy_airy.json";

    @Test
    void blockairyBlockstateRoutesEveryVariantThroughTheAiryModel() throws Exception {
        final JsonObject variants = JsonParser
                .parseString(Files.readString(repoRoot().resolve(BLOCKSTATE)))
                .getAsJsonObject().getAsJsonObject("variants");
        final List<String> missing = new ArrayList<>();
        for (int v = 0; v <= BlockAiry.MAX_VARIANT; v++) {
            final String key = "variant=" + v;
            if (!variants.has(key)
                    || !"thaumcraft:block/blockairy_airy".equals(
                            variants.getAsJsonObject(key).get("model").getAsString())) {
                missing.add(key);
            }
        }
        assertTrue(missing.isEmpty(),
                "every blockairy variant must map to the airy model, missing/misrouted: " + missing);
    }

    @Test
    void airyModelDeclaresCutoutOverTheBlankSprite() throws Exception {
        final JsonObject model = JsonParser
                .parseString(Files.readString(repoRoot().resolve(AIRY_MODEL)))
                .getAsJsonObject();
        assertEquals("minecraft:block/cube_all", model.get("parent").getAsString(),
                "the airy model stays the original's blank cube_all");
        assertEquals("thaumcraft:block/blank",
                model.getAsJsonObject("textures").get("all").getAsString(),
                "the cube must stay textured with the blank sprite");
        // The tooth: without render_type the cube_all lands in the SOLID layer,
        // whose shader has no alpha discard — the transparent blank writes
        // black and every blockairy cell (vis node included) renders a black
        // cube. cutout discards alpha < 0.1, the original's alpha-test bound.
        assertTrue(model.has("render_type"),
                "blockairy_airy.json must declare a render_type: a transparent texture in the"
                        + " default SOLID layer renders as a black cube (rendertype_solid.fsh has"
                        + " no discard) — the alpha.10 node black box");
        assertEquals("cutout", model.get("render_type").getAsString(),
                "cutout discards alpha < 0.1 — the same bound as the original's"
                        + " glAlphaFunc(GL_GREATER, 0.1F) terrain alpha test");
    }

    @Test
    void blankSpriteIsFullyTransparent() throws Exception {
        // The premise arm: cutout invisibility depends on the overlay's blank
        // being alpha 0 everywhere. The sprite is overlay-only (D-004), so this
        // reads the reference tree and assumption-skips where there is none.
        final Path blank = referenceBlank();
        assumeTrue(blank != null,
                "no reference asset tree (CI has none) — blank.png transparency premise skipped");
        final BufferedImage img = ImageIO.read(blank.toFile());
        assertTrue(img.getColorModel().hasAlpha(), "blank.png must carry an alpha channel");
        int nonTransparent = 0;
        for (int x = 0; x < img.getWidth(); x++) {
            for (int y = 0; y < img.getHeight(); y++) {
                if ((img.getRGB(x, y) >>> 24) != 0) {
                    nonTransparent++;
                }
            }
        }
        assertEquals(0, nonTransparent,
                "every blank.png pixel must be fully transparent — a visible pixel would now"
                        + " render (cutout keeps alpha >= 0.1) where the original discarded all");
    }

    // ------------------------------------------------------------------ harness

    /** The overlay source's blank sprite (original plural {@code blocks/} layout). */
    private static Path referenceBlank() {
        for (Path p = repoRoot(); p != null; p = p.getParent()) {
            final Path candidate =
                    p.resolve("reference/assets/thaumcraft/textures/blocks/blank.png");
            if (Files.isRegularFile(candidate)) {
                return candidate;
            }
        }
        return null;
    }

    /**
     * Repo root off the wired content-mapping property — {@code :test}'s cwd is
     * NOT the project dir, and a cwd-relative path skips this contract vacuously.
     */
    private static Path repoRoot() {
        final Path csv = Path.of(System.getProperty("tc.contentMappingFile", ""));
        final Path root = csv.getParent() == null ? Path.of(".") : csv.getParent().getParent();
        assertTrue(Files.isDirectory(root), "expected the repo root at " + root);
        return root;
    }
}
