package com.jonnyutah12.thaumcraftclassic.client.render;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogDevices;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * The vis node host's BER registration (TC-M5-02-fu).
 *
 * <p><b>Bus.</b> {@code EntityRenderersEvent.RegisterRenderers} fires on the
 * <b>mod</b> bus — the attribute is explicit because FML's default is the game
 * bus (D-023 rule 6). <b>Dist.</b> CLIENT — the renderer is a client class;
 * loading it on a dedicated or the game-test server is the classloading hazard
 * {@code ModClientScreens} records (D-024 bus rule 3). The precedent is
 * {@code EldritchBlockEntityRenderers}.</p>
 */
@EventBusSubscriber(modid = ThaumcraftClassic.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class NodeBlockEntityRenderers {

    @SubscribeEvent
    public static void onRegisterRenderers(final EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(CatalogDevices.TILE_NODE.get(),
                NodeBlockEntityRenderer::new);
    }

    private NodeBlockEntityRenderers() {
    }
}
