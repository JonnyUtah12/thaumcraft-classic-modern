package com.jonnyutah12.thaumcraftclassic.items;

import com.jonnyutah12.thaumcraftclassic.aspect.Aspect;
import com.jonnyutah12.thaumcraftclassic.registration.ModDataComponents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;

import javax.annotation.Nullable;

/**
 * The thaumometer's state-driven dial appearance (t_acdb5314, the
 * thaumometer clause of BD-17's renderer gap).
 *
 * <h2>What the original drew</h2>
 * The original's scanner was a live 3D device, not a sprite:
 * {@code ItemThaumometerRenderer} (4.2.3.5
 * {@code client/renderers/item/ItemThaumometerRenderer.java}) bound
 * {@code textures/models/scanner.png} and rendered the {@code scanner.obj}
 * wavefront model, then drew the screen as an animated
 * {@code textures/models/scanscreen.png} quad with a flickering grey tint
 * ({@code :125-136}), and in the first-person branch re-ran {@code doScan}
 * each frame to draw the current reading's aspects over the screen
 * ({@code :137-150}). The port shipped none of that: a flat compass sprite
 * (SPINE-3's stand-in for the original's blank icon).
 *
 * <h2>The port's realization</h2>
 * This lane does not add a live item renderer; the dial state is a baked-model
 * selection plus a tint, driven by the stack's own components. While the
 * client-side scan loop holds a valid target, {@code ItemThaumometer} writes
 * the target's primary aspect tag onto the stack as
 * {@code thaumcraft:scan_reading} and mirrors the variant key
 * ({@code minecraft:custom_model_data}: 0 idle, 1 reading);
 * {@code models/item/itemthaumometer.json} is the idle scanner (body + screen,
 * screen as published) and its override selects
 * {@code models/itemmeta/itemthaumometer_reading.json}, whose screen faces
 * carry tintindex {@value #TINT_LAYER} so the client color handler tints the
 * display with the reading's aspect color — the original's screen drawing the
 * reading, approximated as the display taking the reading's hue. The screen
 * texture is the original's own animated sprite, so the flicker rides along.
 *
 * <p>The scanner's hexagonal body is approximated by box elements (baked
 * models cannot express the OBJ's hexagonal prism without stepping it into
 * boxes — the same approximation the lane's shape models use), and the
 * original's additive grey screen tint + per-aspect tag icons are recorded
 * deviations, not silently dropped.</p>
 */
public final class ItemThaumometerAppearance {

    /** White: the untinted (published) screen — the original's idle display. */
    public static final int NO_TINT = 0xFFFFFF;

    /** The dial variant key: 0 idle, 1 reading. */
    public static final int VARIANT_IDLE = 0;
    public static final int VARIANT_READING = 1;

    /** The tint layer the reading model's screen faces carry (tintindex in the model JSON). */
    public static final int TINT_LAYER = 1;

    private ItemThaumometerAppearance() {
    }

    /**
     * The stack's dial variant: 1 while a reading is carried, 0 otherwise.
     * Derived only from the component, never from a mirror that could drift.
     */
    public static int variantOf(final ItemStack stack) {
        return stack.get(ModDataComponents.SCAN_READING.get()) == null ? VARIANT_IDLE : VARIANT_READING;
    }

    /** Record the variant on the stack's {@code minecraft:custom_model_data} mirror. */
    public static ItemStack mirror(final ItemStack stack) {
        stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(variantOf(stack)));
        return stack;
    }

    /**
     * The scan loop's write: record the reading (the primary aspect's tag of
     * the validated target) and mirror the variant. The original's screen drew
     * the scanned target's aspects; the port carries the primary one so the
     * dial can show the reading without a live renderer.
     */
    public static ItemStack setReading(final ItemStack stack, final String aspectTag) {
        stack.set(ModDataComponents.SCAN_READING.get(), aspectTag);
        return mirror(stack);
    }

    /** The scan loop's stop: drop the reading and mirror back to idle. */
    public static ItemStack clearReading(final ItemStack stack) {
        stack.remove(ModDataComponents.SCAN_READING.get());
        return mirror(stack);
    }

    /**
     * The screen tint for the current reading: the reading's aspect color
     * (the original's screen drew the reading's aspects; the port's display
     * takes their hue), white when idle or when the tag no longer resolves —
     * the published screen, never a guess.
     */
    public static int readingTint(final ItemStack stack) {
        final String tag = stack.get(ModDataComponents.SCAN_READING.get());
        if (tag == null) {
            return NO_TINT;
        }
        final Aspect aspect = Aspect.getAspect(tag);
        return aspect == null ? NO_TINT : aspect.getColor();
    }

    /** The reading's aspect, or null when idle / unresolvable. */
    @Nullable
    public static Aspect readingAspect(final ItemStack stack) {
        final String tag = stack.get(ModDataComponents.SCAN_READING.get());
        return tag == null ? null : Aspect.getAspect(tag);
    }
}