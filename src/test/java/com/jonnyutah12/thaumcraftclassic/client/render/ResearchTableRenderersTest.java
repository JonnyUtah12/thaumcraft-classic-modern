package com.jonnyutah12.thaumcraftclassic.client.render;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * TC-M7-01-r7e (t_11f1443a): the research table scribe-kit BER is wired where
 * NeoForge 21.1 will call it, and the crucible basin-light correction is
 * recorded where the next reader will look. The registration event cannot be
 * observed on a dedicated server, so the wiring is asserted at the source
 * level (the {@code MachineBlockEntityRenderersTest} pattern).
 */
class ResearchTableRenderersTest {

    private static Path repoRoot() {
        Path p = Path.of("").toAbsolutePath();
        while (p != null && !Files.isDirectory(p.resolve("src/main/java"))) {
            p = p.getParent();
        }
        return p;
    }

    private static String read(String... parts) throws IOException {
        final StringBuilder sb = new StringBuilder("src/main/java/com/jonnyutah12/thaumcraftclassic/");
        for (final String part : parts) {
            sb.append(part).append('/');
        }
        final Path path = repoRoot().resolve(sb.substring(0, sb.length() - 1));
        assumeTrue(Files.isRegularFile(path), "source not present: " + path);
        return Files.readString(path, StandardCharsets.UTF_8);
    }

    @Test
    void scribeKitBerIsRegistered() throws IOException {
        final String subscriber = read("client", "render", "MachineBlockEntityRenderers.java");
        assertTrue(subscriber.contains("TILE_RESEARCH_TABLE"),
                "the research table BER must be registered on the machine subscriber");
        assertTrue(subscriber.contains("ResearchTableBlockEntityRenderer::new"),
                "the registration must name the scribe-kit renderer");
    }

    @Test
    void rendererReplaysOriginalGateAndStack() throws IOException {
        final String renderer = read("client", "render", "ResearchTableBlockEntityRenderer.java");
        // The original gate (:48): slot 0 non-null and an IScribeTools.
        assertTrue(renderer.contains("IScribeTools"), "the scribe-tool gate must ship");
        assertTrue(renderer.contains("getItem(0)"), "the gate must read slot 0");
        // The matrix stack constants (see ResearchTableWorldArtTest for values).
        assertTrue(renderer.contains("TABLE_ANCHOR_Y"), "the table anchor must ship");
        assertTrue(renderer.contains("QUILL_PLATE_Z"), "the quill plate plane must ship");
        // The quill quad carries the sprite U-mirrored (renderItem's vertex
        // table: maxU at x=0, minU at x=width).
        assertTrue(renderer.contains("getU1(), quill.getV0(), quill.getU0(), quill.getV1()"),
                "the quill quad must mirror U like ItemRenderer.renderItem");
        // The inkwell draws additive on restable.png; the quill on the block atlas.
        assertTrue(renderer.contains("inkwellAdditive()"), "the additive inkwell type must ship");
        assertTrue(renderer.contains("entityCutoutNoCull"), "the quill must draw on the block atlas");
    }

    @Test
    void inkwellRenderTypeIsAdditive() throws IOException {
        final String types = read("client", "render", "ResearchTableRenderTypes.java");
        assertTrue(types.contains("ADDITIVE_TRANSPARENCY"),
                "renderInkwell's glBlendFunc(770, 771) must map to additive transparency");
        assertTrue(types.contains("RESTABLE_TEXTURE"), "the direct restable.png sheet must bind");
        assertTrue(types.contains("NO_CULL"), "the legacy ModelRenderer drew with culling off");
    }

    @Test
    void crucibleBasinLightCorrectionIsRecorded() throws IOException {
        // The r6 "full-bright" label was a misread: setBrightness packs the
        // crucible's own cell lightmap, which the shipped static basin model
        // already reproduces. The correction must live on the tile.
        final String crucible = read("tiles", "TileCrucible.java");
        assertTrue(crucible.contains("Measured correction (TC-M7-01-r7e)"),
                "the crucible basin-light correction must be recorded on the tile");
        assertTrue(crucible.contains("getBlockBrightness"),
                "the correction must name the real brightness source");
        // And the basin surface it speaks about must still ship (r6 model).
        final Path model = repoRoot().resolve(
                "src/main/resources/assets/thaumcraft/models/block/blockmetaldevice_v0.json");
        assumeTrue(Files.isRegularFile(model), "the crucible model must ship");
        final String json = Files.readString(model, StandardCharsets.UTF_8);
        assertTrue(json.contains("1.968"), "the inset crucible5 basin walls must ship");
        assertTrue(json.contains("crucible6") || json.contains("floor"),
                "the crucible6 basin floor must ship");
    }
}
