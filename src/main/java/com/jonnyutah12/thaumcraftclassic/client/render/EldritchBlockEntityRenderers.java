package com.jonnyutah12.thaumcraftclassic.client.render;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogEldritchRealm;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogOuterLands;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * The eldritch trio's BER registrations (TC-M7-01-r7b / t_990609a0 — the
 * deferred tile-renderer surface BD-62 carried: lock tunnel/tablet +
 * facing-side icon, nothing shell, portal plane).
 *
 * <p><b>Bus.</b> {@code EntityRenderersEvent.RegisterRenderers} fires on the
 * <b>mod</b> bus — the attribute is explicit because FML's default is the game
 * bus (D-023 rule 6). <b>Dist.</b> CLIENT — the renderers are client classes;
 * loading them on a dedicated or the game-test server is the classloading
 * hazard {@code ModClientScreens} records (D-024 bus rule 3). The precedent
 * is {@code MachineBlockEntityRenderers}.</p>
 */
@EventBusSubscriber(modid = ThaumcraftClassic.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class EldritchBlockEntityRenderers {

    @SubscribeEvent
    public static void onRegisterRenderers(final EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(CatalogEldritchRealm.TILE_ELDRITCH_LOCK.get(),
                EldritchLockBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(CatalogEldritchRealm.TILE_ELDRITCH_NOTHING.get(),
                EldritchNothingBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(CatalogOuterLands.TILE_ELDRITCH_PORTAL.get(),
                EldritchPortalBlockEntityRenderer::new);
    }

    private EldritchBlockEntityRenderers() {
    }
}
