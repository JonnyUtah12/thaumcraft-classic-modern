package com.jonnyutah12.thaumcraftclassic.client.model;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;

/**
 * Registers the {@code thaumcraft:taint_fibres} geometry loader (TC-M7-01-r7d,
 * t_8e43612a) so the five taint-fibres block models can bake their dynamic
 * overlay geometry (see {@link TaintFibresModel}).
 *
 * <p><b>Bus.</b> {@code ModelEvent.RegisterGeometryLoaders} fires on the <b>mod</b>
 * bus — the attribute is explicit because FML's default is the game bus (D-023 rule
 * 6, same rule the BER subscriber follows). <b>Dist.</b> CLIENT — geometry loaders
 * are client classes; loading them on a dedicated or the game-test server is the
 * classloading hazard {@code ModClientScreens} records (D-024 bus rule 3).</p>
 */
@EventBusSubscriber(modid = ThaumcraftClassic.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class TaintFibresModelRegistration {

    @SubscribeEvent
    public static void onRegisterGeometryLoaders(final ModelEvent.RegisterGeometryLoaders event) {
        event.register(ResourceLocation.fromNamespaceAndPath(ThaumcraftClassic.MOD_ID, "taint_fibres"),
                new TaintFibresModel());
    }
}
