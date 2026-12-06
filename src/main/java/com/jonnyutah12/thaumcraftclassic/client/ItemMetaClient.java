package com.jonnyutah12.thaumcraftclassic.client;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import com.jonnyutah12.thaumcraftclassic.items.ItemMetaTints;
import net.minecraft.client.color.item.ItemColor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

/**
 * BD-17 (t_af3c986a) — the client half of the per-meta appearance work for the
 * tinted families: the item colour handlers the original attached to its item
 * classes ({@code Item.getColorFromItemStack}).
 *
 * <p>The sprite half is data (the {@code overrides} arrays in
 * {@code models/item/*.json}, keyed on the {@code minecraft:custom_model_data}
 * mirror of {@code thaumcraft:item_meta} — see
 * {@link com.jonnyutah12.thaumcraftclassic.items.ItemMetaAppearance}), so
 * nothing has to be registered for it. Tinting is code: NeoForge 21.1 exposes
 * {@link RegisterColorHandlersEvent.Item} (mod bus, client only — the same
 * registration shape as {@code blocks/OreBlockColors}'s block-colour handler)
 * and the handler is asked per render layer, the same {@code (stack, pass)}
 * pair 1.7.10 passed to {@code getColorFromItemStack}. The maths lives in
 * {@link ItemMetaTints} (server-loadable) so {@code ItemMetaTintTest} can
 * assert the numbers without a client.</p>
 *
 * <p>The items are resolved from the live registry by id, so this class cannot
 * drift from the catalogue: an id the table colours that is not shipped logs a
 * warning and renders untinted rather than failing the boot.</p>
 */
@EventBusSubscriber(modid = ThaumcraftClassic.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ItemMetaClient {

    @SubscribeEvent
    public static void onRegisterItemColors(final RegisterColorHandlersEvent.Item event) {
        int registered = 0;
        for (final String path : ItemMetaTints.tintedIds()) {
            final ResourceLocation id =
                    ResourceLocation.fromNamespaceAndPath(ThaumcraftClassic.MOD_ID, path);
            if (!BuiltInRegistries.ITEM.containsKey(id)) {
                ThaumcraftClassic.LOGGER.warn("[BD-17] the tint table colours '{}' but that id is not "
                        + "registered — the entry is dead and the item renders untinted", path);
                continue;
            }
            final Item item = BuiltInRegistries.ITEM.get(id);
            final ItemColor color = (stack, layer) -> ItemMetaTints.color(path, stack, layer);
            event.register(color, item);
            registered++;
        }
        ThaumcraftClassic.LOGGER.info("[BD-17] item colour handlers registered for {} of {} tinted ids "
                        + "(the original's Item.getColorFromItemStack)",
                registered, ItemMetaTints.tintedIds().size());
    }

    private ItemMetaClient() {
    }
}