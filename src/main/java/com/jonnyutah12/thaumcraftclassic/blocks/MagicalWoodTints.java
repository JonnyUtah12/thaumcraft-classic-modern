package com.jonnyutah12.thaumcraftclassic.blocks;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogMagicalWood;
import net.minecraft.client.color.block.BlockColor;
import net.minecraft.client.color.item.ItemColor;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.FoliageColor;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Block;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Item;

/**
 * The magical leaves' colour handlers (TC-M5-05c) — the twin of the original's
 * {@code colorMultiplier}/{@code getColorFromItemStack} pair on
 * {@code BlockMagicalLeaves} (BlockMagicalLeaves.java:71-95).
 *
 * <p>Greatwood leaves are a grayscale sprite tinted by the biome's foliage
 * colour: the original averaged the surrounding columns' foliage colour
 * ({@code func_149720_d}) in-world and fell back to
 * {@code ColorizerFoliage.getFoliageColorBasic()} for the icon — 1.21.1's
 * twins are {@link BiomeColors#getAverageFoliageColor} and
 * {@link FoliageColor#getDefaultColor()}, exactly the pair vanilla's own
 * leaves handler uses. Silverwood leaves carry the original's fixed
 * {@code 0x8899AA} tint (line 84) — but the ARR sprite
 * {@code silverwoodleaves.png} ships pre-tinted (measured: its opaque pixels
 * average a blue-grey, unlike greatwood's pure grey), so the silverwood model
 * carries no tintindex and the handlers return white for variant 1 to keep a
 * double tint from ever applying.</p>
 *
 * <p>{@code bus = EventBusSubscriber.Bus.MOD} is not decoration — the same
 * rule {@code OreBlockColors} records (BD-58): these events fire on the mod
 * bus during client setup.</p>
 */
@EventBusSubscriber(modid = ThaumcraftClassic.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class MagicalWoodTints {

    /** The original's silverwood leaf colour is baked into the ARR sprite; tint white. */
    public static final int SILVERWOOD_NO_TINT = 0xFFFFFF;

    /** The greatwood leaf handler (block side). */
    public static final BlockColor LEAVES_BLOCK = (state, level, pos, tintIndex) ->
            state.getValue(BlockMagicalLeaves.VARIANT) == BlockMagicalLeaves.VARIANT_SILVERWOOD
                    ? SILVERWOOD_NO_TINT
                    : level != null && pos != null
                            ? BiomeColors.getAverageFoliageColor(level, pos)
                            : FoliageColor.getDefaultColor();

    /** The leaves item handler: the original's per-meta {@code getColorFromItemStack}. */
    public static final ItemColor LEAVES_ITEM = (stack, layer) -> {
        final Integer variant = VariantStateItems.variantOf(stack);
        return variant != null && variant == BlockMagicalLeaves.VARIANT_SILVERWOOD
                ? SILVERWOOD_NO_TINT
                : FoliageColor.getDefaultColor();
    };

    @SubscribeEvent
    public static void onRegisterBlockColors(final Block event) {
        event.register(LEAVES_BLOCK, CatalogMagicalWood.BLOCK_MAGICAL_LEAVES.get());
    }

    @SubscribeEvent
    public static void onRegisterItemColors(final Item event) {
        event.register(LEAVES_ITEM, CatalogMagicalWood.BLOCK_MAGICAL_LEAVES_ITEM.get());
    }

    private MagicalWoodTints() {
    }
}
