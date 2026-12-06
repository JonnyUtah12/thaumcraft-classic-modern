package com.jonnyutah12.thaumcraftclassic.client;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import com.jonnyutah12.thaumcraftclassic.aspect.Aspect;
import com.jonnyutah12.thaumcraftclassic.items.ItemJarFilledAppearance;
import com.jonnyutah12.thaumcraftclassic.items.ItemThaumometerAppearance;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogEssentiaStorage;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogTrinketsLoot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

/**
 * The colour handlers for the two items whose original appearance was drawn
 * from live data rather than a flat sprite (t_acdb5314, BD-17's renderer
 * clause).
 *
 * <h2>Filled jar — the liquid tint</h2>
 * The original tinted the jar item's liquid with the carried aspect's color:
 * {@code ItemJarFilledRenderer.java:43-46} fed the stack's single aspect into
 * a fake {@code TileJarFillable} and {@code TileJarRenderer.renderLiquid}
 * ({@code :114-116}) set the GL colour to {@code te.aspect.getColor()} before
 * drawing the {@code animatedglow} liquid box. The port's variant models carry
 * the liquid faces on tintindex {@value ItemJarFilledAppearance#TINT_LAYER},
 * and this handler resolves the same color off the stack's
 * {@code thaumcraft:essentia_container} — the original's tint, read from the
 * stack instead of a fake tile entity. An empty jar carries no aspect and the
 * original drew no visible liquid (level 0); its variant model carries no
 * liquid element, and the handler's white is the untinted sprite.
 *
 * <h2>Thaumometer — the reading tint</h2>
 * The original's screen drew the held scan's reading
 * ({@code ItemThaumometerRenderer}'s first-person branch,
 * {@code :137-150}). The port's reading variant model carries the screen
 * faces on tintindex {@value ItemThaumometerAppearance#TINT_LAYER}, and this
 * handler tints the display with the reading's aspect color
 * ({@link ItemThaumometerAppearance#readingTint}) — the screen taking the
 * reading's hue. Idle stacks resolve the idle model (no tintindex on its
 * screen), so the published animated screen draws as-is.
 *
 * <h2>Why the bus is spelled out</h2>
 * {@code RegisterColorHandlersEvent} fires on the <b>mod</b> bus during client
 * setup; the annotation's default is the <b>game</b> bus, so a subscriber that
 * omits {@code bus =} never runs and the item silently draws untinted — the
 * defect {@code DeviceTintRegistrationTest} pins for every colour subscriber
 * in the port. The items resolve through their catalog holders, so this class
 * cannot drift from the registration it tints.
 */
@EventBusSubscriber(modid = ThaumcraftClassic.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ItemAppearanceClient {

    /** White: the untinted sprite (the original's un-tinted draw, never a guess). */
    private static final int NO_TINT = 0xFFFFFF;

    private ItemAppearanceClient() {
    }

    @SubscribeEvent
    public static void registerItemColors(final RegisterColorHandlersEvent.Item event) {
        event.register(ItemAppearanceClient::jarLiquidTint,
                CatalogEssentiaStorage.ITEM_JAR_FILLED.get());
        event.register(ItemAppearanceClient::thaumometerScreenTint,
                CatalogTrinketsLoot.ITEM_THAUMOMETER.get());
    }

    /** The jar's liquid layer: the carried aspect's color, white when empty. */
    private static int jarLiquidTint(final ItemStack stack, final int tintIndex) {
        if (tintIndex != ItemJarFilledAppearance.TINT_LAYER) {
            return NO_TINT;
        }
        final Aspect aspect = ItemJarFilledAppearance.liquidAspect(stack);
        return aspect == null ? NO_TINT : aspect.getColor();
    }

    /** The thaumometer's screen layer: the reading's aspect color, white when idle. */
    private static int thaumometerScreenTint(final ItemStack stack, final int tintIndex) {
        if (tintIndex != ItemThaumometerAppearance.TINT_LAYER) {
            return NO_TINT;
        }
        return ItemThaumometerAppearance.readingTint(stack);
    }
}