package com.jonnyutah12.thaumcraftclassic.client.model;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;

/**
 * Registers the cosmetic-variety geometry loaders (TC-M7-01-r8, t_c30969c2):
 * {@code thaumcraft:warded_glass} ({@link WardedGlassGlyphModel}, the 47-frame
 * glyph variety) and {@code thaumcraft:totem_stages} ({@link TotemStagesModel},
 * the obsidian-totem stage sprites — added by the card's totem group).
 *
 * <p><b>Bus.</b> {@code ModelEvent.RegisterGeometryLoaders} fires on the <b>mod</b>
 * bus — the attribute is explicit because FML's default is the game bus (D-023 rule
 * 6, same rule {@code TaintFibresModelRegistration} follows). <b>Dist.</b> CLIENT —
 * geometry loaders are client classes (D-024 bus rule 3).</p>
 */
@EventBusSubscriber(modid = ThaumcraftClassic.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class CosmeticVarietyModelRegistration {

    @SubscribeEvent
    public static void onRegisterGeometryLoaders(final ModelEvent.RegisterGeometryLoaders event) {
        event.register(ResourceLocation.fromNamespaceAndPath(ThaumcraftClassic.MOD_ID, "warded_glass"),
                new WardedGlassGlyphModel());
        event.register(ResourceLocation.fromNamespaceAndPath(ThaumcraftClassic.MOD_ID, "totem_stages"),
                new TotemStagesModel());
    }
}
