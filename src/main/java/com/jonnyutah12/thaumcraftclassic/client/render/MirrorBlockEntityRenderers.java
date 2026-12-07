package com.jonnyutah12.thaumcraftclassic.client.render;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogFurniture;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * The mirror's {@code BlockEntityRenderer} registration (BD-58 slice 4,
 * t_9a611ffb, route D-024 scene 5).
 *
 * <p><b>Bus.</b> {@code EntityRenderersEvent.RegisterRenderers} fires on the
 * <b>mod</b> bus — the attribute is explicit because FML's default is the game
 * bus, the seat where {@code OreBlockColors} sat silently dead (D-023 rule 6,
 * t_065502ba); a subscriber missing {@code bus = Bus.MOD} never runs. The port
 * precedent is {@code ModEntityRenderers.java:84}. <b>Dist.</b> {@code CLIENT}
 * — the renderer is a client class; loading it on a dedicated server or the
 * game-test server is the classloading hazard {@code ModClientScreens} records.
 * D-024's bus rule requires {@code Dist.CLIENT} for every TER.</p>
 *
 * <p><b>One renderer, both tile classes.</b> The original registers a single
 * {@code TileMirrorRenderer} for {@code TileMirror} and {@code TileMirrorEssentia}
 * ({@code ClientProxy.java:496-498}); the port binds
 * {@link MirrorBlockEntityRenderer} (which reads the link from whichever mirror
 * it is handed) to both {@code TILE_MIRROR} and {@code TILE_MIRROR_ESSENTIA}.</p>
 *
 * <p><b>Scenes this card does NOT register (D-024).</b> The table is a
 * published block state + port-authored model, no TER (D-024 scene 3). The spa
 * water is placed fluid blocks drawn by the platform's fluid renderer, no TER
 * (D-024 scene 6 — this overrides the unmerged salvage's spa-TER idea). The
 * armourer's stand is declined: its citations are phantoms and the port ships no
 * such block (D-024 scene 4). The jar + crystal TERs are the sibling card
 * t_cf6613be's scope.</p>
 */
@EventBusSubscriber(modid = ThaumcraftClassic.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class MirrorBlockEntityRenderers {

    @SubscribeEvent
    public static void onRegisterRenderers(final EntityRenderersEvent.RegisterRenderers event) {
        // The mirrors: pane swap + portal, one renderer for both tile classes
        // (ClientProxy.java:496-498). The renderer binds to BlockEntity, so the
        // provider's type parameter resolves to BlockEntity for both tile types.
        event.registerBlockEntityRenderer(CatalogFurniture.TILE_MIRROR.get(),
                MirrorBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(CatalogFurniture.TILE_MIRROR_ESSENTIA.get(),
                MirrorBlockEntityRenderer::new);
    }

    private MirrorBlockEntityRenderers() {
    }
}