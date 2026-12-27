package com.jonnyutah12.thaumcraftclassic.blocks;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.HashMap;
import java.util.Map;

/**
 * Shared helper for the multi-variant catalog blocks (TC-M6-04b and later
 * catalog cards; the convention is pinned in the {@code ITEM_META} javadoc of
 * {@link com.jonnyutah12.thaumcraftclassic.registration.ModDataComponents}):
 * original block metadata lives in an {@code IntegerProperty} named
 * {@code variant}, and multi-meta block items carry the placed state through
 * the vanilla {@code minecraft:block_state} component
 * ({@link BlockItemStateProperties}).
 *
 * <p>Recipe JSONs address variants the same way: results carry
 * {@code "components": {"minecraft:block_state": {"variant": "N"}}} and
 * ingredients match them with a {@code {"type": "neoforge:components",
 * "items": …, "components": …}} custom ingredient (NeoForge's own
 * {@code DataComponentIngredient}, dispatched on {@code type} by
 * {@code CraftingHelper.makeIngredientMapCodec()}). Block
 * classes call {@link #variantComponent(BlockState)} from
 * {@code getCloneItemStack} so drops and pick-block preserve the variant.</p>
 */
public final class VariantStateItems {

    /** The property name every multi-variant catalog block uses (D-001: original meta values verbatim). */
    public static final String VARIANT_PROPERTY = "variant";

    /**
     * The {@code minecraft:block_state} component value carrying this state's
     * {@code variant} property, for {@code stack.set(DataComponents.BLOCK_STATE, …)}.
     */
    public static BlockItemStateProperties variantComponent(final BlockState state) {
        final Property<?> variant = state.getBlock().getStateDefinition().getProperty(VARIANT_PROPERTY);
        if (variant == null) {
            return BlockItemStateProperties.EMPTY;
        }
        final Map<String, String> properties = new HashMap<>();
        properties.put(VARIANT_PROPERTY, name(state, variant));
        return new BlockItemStateProperties(properties);
    }

    private static <T extends Comparable<T>> String name(final BlockState state, final Property<T> property) {
        return property.getName(state.getValue(property));
    }

    /** Convenience: attach the variant component to a fresh block-item stack. */
    public static ItemStack withVariant(final ItemStack stack, final BlockState state) {
        stack.set(net.minecraft.core.component.DataComponents.BLOCK_STATE, variantComponent(state));
        final Integer variant = variantOf(stack);
        if (variant != null) {
            // BD-17: mirror the variant into the 1.21.1 appearance component so
            // a dropped / pick-blocked stack of a per-meta family (e.g.
            // BlockCosmeticOpaque's side-0 faces) draws its own variant's art
            // through the family's model overrides. The authoritative
            // thaumcraft:item_meta is written by the same call (D-018).
            com.jonnyutah12.thaumcraftclassic.items.ItemMetaAppearance.mirror(stack, variant);
        }
        return stack;
    }

    /**
     * The original-metadata value a stack carries: the {@code variant} entry
     * of its {@code minecraft:block_state} component (placed-state stacks:
     * pick-block, drops, recipe results, {@code /give} with components),
     * falling back to the {@code thaumcraft:item_meta} component (the
     * multi-meta item convention, so a stack built by code that only tags the
     * meta resolves too). Null when the stack carries neither, or when the
     * carried value is not a number.
     */
    @javax.annotation.Nullable
    public static Integer variantOf(final ItemStack stack) {
        final BlockItemStateProperties component =
                stack.get(net.minecraft.core.component.DataComponents.BLOCK_STATE);
        final String carried = component == null ? null : component.properties().get(VARIANT_PROPERTY);
        if (carried != null) {
            try {
                return Integer.valueOf(carried);
            } catch (NumberFormatException notANumber) {
                return null;
            }
        }
        return stack.get(com.jonnyutah12.thaumcraftclassic.registration.ModDataComponents.ITEM_META.get());
    }

    /**
     * Merge the stack's variant into a placement state (vanilla
     * {@code BlockItem} ignores the components when placing; variant items
     * must apply them themselves via {@code getPlacementState}). The
     * {@code minecraft:block_state} component wins when present (placed-state
     * stacks: pick-block, drops, recipe results); a stack without it falls
     * back to {@code thaumcraft:item_meta} through {@link #variantOf} — the
     * original's damage=meta placement, so a creative-tab stack (the
     * {@code tabMetas} enumeration ships ITEM_META-only stacks) places its
     * own meta, exactly as the original's damage-carrying tab stacks did.
     * Unknown properties and out-of-range values are skipped by the
     * component's own {@code apply}, so a family without the {@code variant}
     * property still places the plain state.
     */
    public static BlockState applyVariant(final BlockState placement, final ItemStack stack) {
        final BlockItemStateProperties component =
                stack.get(net.minecraft.core.component.DataComponents.BLOCK_STATE);
        if (component != null && !component.isEmpty()) {
            return component.apply(placement);
        }
        final Integer meta = variantOf(stack);
        if (meta == null) {
            return placement;
        }
        return new BlockItemStateProperties(Map.of(VARIANT_PROPERTY, Integer.toString(meta)))
                .apply(placement);
    }

    private VariantStateItems() {
    }
}
