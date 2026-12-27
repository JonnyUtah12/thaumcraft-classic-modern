package com.jonnyutah12.thaumcraftclassic.client.render;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import com.jonnyutah12.thaumcraftclassic.render.art.EldritchShellWorldArt;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogEldritchRealm;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogOuterLands;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * The eldritch family's BER registrations (TC-M7-01-r7b / t_990609a0 — the
 * deferred tile-renderer surface BD-62 carried: lock tunnel/tablet +
 * facing-side icon, nothing shell, portal plane; extended by TC-M7-01-r9 /
 * t_4b74e109 with the shells behind blockEldritch variants 0/1/3/9 — altar,
 * obelisk, capstone and the crab-spawner vent — whose air blockstates ship
 * no art by design, TC-M7-01-r4).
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
        // TC-M7-01-r9: the cap OBJ shell rides BOTH tiles with the original's
        // per-tile texture (ClientProxy.java:480-481) — the altar draws the
        // eyes too (TileEldritchCapRenderer.java:55).
        event.registerBlockEntityRenderer(CatalogEldritchRealm.TILE_ELDRITCH_ALTAR.get(),
                ctx -> new EldritchCapBlockEntityRenderer(ctx, EldritchShellWorldArt.CAP_ALTAR_TEXTURE));
        event.registerBlockEntityRenderer(CatalogEldritchRealm.TILE_ELDRITCH_CAP.get(),
                ctx -> new EldritchCapBlockEntityRenderer(ctx, EldritchShellWorldArt.CAP_TEXTURE));
        event.registerBlockEntityRenderer(CatalogEldritchRealm.TILE_ELDRITCH_OBELISK.get(),
                EldritchObeliskBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(CatalogEldritchRealm.TILE_ELDRITCH_CRAB_SPAWNER.get(),
                EldritchCrabSpawnerBlockEntityRenderer::new);
    }

    private EldritchBlockEntityRenderers() {
    }
}
