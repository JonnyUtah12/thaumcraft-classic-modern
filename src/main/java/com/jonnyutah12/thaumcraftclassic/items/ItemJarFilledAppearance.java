package com.jonnyutah12.thaumcraftclassic.items;

import com.jonnyutah12.thaumcraftclassic.aspect.Aspect;
import com.jonnyutah12.thaumcraftclassic.aspect.AspectList;
import com.jonnyutah12.thaumcraftclassic.aspect.EssentiaContainer;
import com.jonnyutah12.thaumcraftclassic.registration.ModDataComponents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;

import javax.annotation.Nullable;

/**
 * The filled-jar item's state-driven appearance (t_acdb5314, the jar clause of
 * BD-17's renderer gap).
 *
 * <h2>What the original drew</h2>
 * The jar item was never flat art. {@code ItemJarFilledRenderer}
 * (4.2.3.5 {@code client/renderers/tile/ItemJarFilledRenderer.java:31-63})
 * built a fake {@code TileJarFillable} from the stack's single aspect and
 * amount ({@code aspects.getAspects()[0]}, {@code :43-46} — the same
 * single-aspect assumption the tile enforces) and rendered the jar block plus
 * its liquid through the tile renderer, switching to {@code TileJarFillableVoid}
 * on metadata 3 ({@code :38-41}). The liquid is
 * {@code TileJarRenderer.renderLiquid}
 * ({@code client/renderers/tile/TileJarRenderer.java:103-133}): level =
 * {@code amount / maxAmount * 0.625} blocks (maxAmount 64,
 * {@code common/tiles/TileJarFillable.java:16}), the box x/z [0.25, 0.75] and
 * y [0.0625, 0.0625 + level], tinted with {@code te.aspect.getColor()}
 * ({@code :114-116}) and drawn with the {@code animatedglow} icon
 * ({@code common/blocks/BlockJar.java:59}).
 *
 * <h2>The port's realization</h2>
 * This lane does not add a live item renderer; the appearance is a baked-model
 * selection driven by the stack's own components, so the state rides the data
 * instead of a TESR. {@link #mirror} writes a {@code minecraft:custom_model_data}
 * key — {@code (isVoid ? 8 : 0) + fillBucket} — at every point the jar item is
 * created or refilled; {@code models/item/blockjarfilleditem.json} carries the
 * overrides and {@code models/itemmeta/blockjarfilleditem_<key>.json} carries
 * the geometry: the jar's own block elements (warded or void, per the original's
 * metadata) plus the liquid box at the bucket's height, its faces on
 * tintindex {@value #TINT_LAYER} so the client color handler can tint them
 * with {@link #liquidAspect}'s color — the original's
 * {@code aspect.getColor()} tint, resolved through the stack rather than a
 * fake tile entity.
 *
 * <p>The fill level is the original's continuous formula quantized to quarters
 * of the 64-unit capacity: bucket {@code b} tops the liquid at
 * {@code 1 + 2.5b} px, which is the original's own full-jar top
 * ({@code 0.0625 + 0.625} blocks = 11 px). The quantization, the missing
 * brightness-200+ glow of the original's liquid draw, and the label icon are
 * recorded deviations, not silently dropped.</p>
 */
public final class ItemJarFilledAppearance {

    /** The original's jar capacity ({@code TileJarFillable.java:16 maxAmount = 64}). */
    public static final int MAX_AMOUNT = 64;

    /** Fill buckets: quarters of capacity (the original's level was continuous). */
    public static final int FILL_BUCKETS = 4;

    /** The void-jar offset in the variant key (the original's metadata 3 draws the void glass). */
    public static final int VOID_OFFSET = 8;

    /** The tint layer the liquid faces carry (tintindex in the model JSONs). */
    public static final int TINT_LAYER = 1;

    private ItemJarFilledAppearance() {
    }

    /**
     * The fill bucket 0..4 for an amount — the original's continuous
     * {@code amount / maxAmount} level quantized to quarters (bucket 0 = the
     * original's zero-height liquid box: no liquid element in the model).
     */
    public static int bucketOf(final int amount) {
        if (amount <= 0) {
            return 0;
        }
        return Math.min(FILL_BUCKETS, (amount + MAX_AMOUNT / FILL_BUCKETS - 1) / (MAX_AMOUNT / FILL_BUCKETS));
    }

    /**
     * The stack's variant key: the void offset plus the fill bucket. The same
     * value the model overrides match on, derived only from components the
     * stack already carries.
     */
    public static int variantOf(final ItemStack stack) {
        final int meta = ItemJarFilled.storedMeta(stack);
        final EssentiaContainer contents = stack.get(ModDataComponents.ESSENTIA_CONTAINER.get());
        final int amount = contents == null ? 0 : contents.amounts().values().stream().mapToInt(Integer::intValue).sum();
        return (meta == ItemJarFilled.META_VOID ? VOID_OFFSET : 0) + bucketOf(amount);
    }

    /**
     * Record the stack's current variant on its {@code minecraft:custom_model_data}
     * mirror, so the client's model resolution follows the components. Called
     * wherever a jar item is created or refilled — the mirror is a cache of
     * the components, never the source of truth.
     */
    public static ItemStack mirror(final ItemStack stack) {
        stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(variantOf(stack)));
        return stack;
    }

    /**
     * The aspect the liquid is tinted with — the original's single carried
     * aspect ({@code aspects.getAspects()[0]},
     * {@code ItemJarFilledRenderer.java:43-46}), null when the jar carries
     * nothing (the original then drew no visible liquid: level 0).
     */
    @Nullable
    public static Aspect liquidAspect(final ItemStack stack) {
        final EssentiaContainer contents = stack.get(ModDataComponents.ESSENTIA_CONTAINER.get());
        if (contents == null || contents.isEmpty()) {
            return null;
        }
        final AspectList aspects = contents.toAspectList();
        return aspects.size() == 0 ? null : aspects.getAspects().get(0);
    }
}