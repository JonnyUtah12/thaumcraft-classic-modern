package com.jonnyutah12.thaumcraftclassic.client.render;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogDevices;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogEssentiaTransport;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogFurniture;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogTaint;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * The machine BER registrations (TC-M7-01-r7 / t_b53c8766 — the deferred
 * tile-renderer surface: centrifuge, essentia crystallizer, arcane bellows).
 *
 * <p><b>Bus.</b> {@code EntityRenderersEvent.RegisterRenderers} fires on the
 * <b>mod</b> bus — the attribute is explicit because FML's default is the game
 * bus (D-023 rule 6). <b>Dist.</b> CLIENT — the renderers are client classes;
 * loading them on a dedicated or the game-test server is the classloading
 * hazard {@code ModClientScreens} records (D-024 bus rule 3). The precedent
 * is {@code FocalManipulatorBlockEntityRenderers}.</p>
 */
@EventBusSubscriber(modid = ThaumcraftClassic.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class MachineBlockEntityRenderers {

    @SubscribeEvent
    public static void onRegisterRenderers(final EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(CatalogEssentiaTransport.TILE_CENTRIFUGE.get(),
                CentrifugeBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(CatalogEssentiaTransport.TILE_CRYSTALIZER.get(),
                CrystalizerBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(CatalogDevices.TILE_BELLOWS.get(),
                BellowsBlockEntityRenderer::new);
        // TC-M7-01-r7a (t_91d6536d): the tube family's tile-driven art — one
        // renderer serves all six tube tile types (valve wheel, buffer choke
        // markers, oneway aimed rod, run-extension overhang, vent mote).
        event.registerBlockEntityRenderer(CatalogEssentiaTransport.TILE_TUBE.get(),
                TubeFamilyBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(CatalogEssentiaTransport.TILE_TUBE_VALVE.get(),
                TubeFamilyBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(CatalogEssentiaTransport.TILE_TUBE_FILTER.get(),
                TubeFamilyBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(CatalogEssentiaTransport.TILE_TUBE_BUFFER.get(),
                TubeFamilyBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(CatalogEssentiaTransport.TILE_TUBE_RESTRICT.get(),
                TubeFamilyBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(CatalogEssentiaTransport.TILE_TUBE_ONEWAY.get(),
                TubeFamilyBlockEntityRenderer::new);
        // TC-M7-01-r7c (t_2868091e): the essentia reservoir's tile-driven art —
        // OBJ shell + fill liquid, and the 50ms-gated clientTick that drives the
        // creak and the tint lerp.
        event.registerBlockEntityRenderer(CatalogEssentiaTransport.TILE_RESERVOIR.get(),
                ReservoirBlockEntityRenderer::new);
        // TC-M7-01-r7d (t_8e43612a): the ethereal bloom's growth art — wisp
        // strip, crystal capacitor and the stalk/leaf quads, all scaled by the
        // tile's growthCounter (the r3 block-side seed cross stays the stand-in).
        event.registerBlockEntityRenderer(CatalogTaint.BLOOM.get(),
                EtherealBloomBlockEntityRenderer::new);
        // TC-M7-01-r7e (t_11f1443a): the hanging banner — pole/beam/tabs/cloth
        // with the position-seeded sway, colour tint and the aspect emblem
        // (the r7 banner half; the r7 note that the 16 colours "ride the banner
        // item" was a misread — the original appended them to this block item).
        event.registerBlockEntityRenderer(CatalogFurniture.TILE_BANNER.get(),
                BannerBlockEntityRenderer::new);
        // TC-M7-01-r7e (t_11f1443a): the research table's scribe-kit half of the
        // original TER — inkwell + the tablequill 3D-item quad, gated on slot 0
        // holding an IScribeTools (the r6 ride named by BD-58/BD-62).
        event.registerBlockEntityRenderer(CatalogFurniture.TILE_RESEARCH_TABLE.get(),
                ResearchTableBlockEntityRenderer::new);
    }

    private MachineBlockEntityRenderers() {
    }
}
