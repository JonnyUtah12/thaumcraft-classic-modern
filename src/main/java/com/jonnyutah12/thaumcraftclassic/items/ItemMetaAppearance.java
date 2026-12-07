package com.jonnyutah12.thaumcraftclassic.items;

import com.jonnyutah12.thaumcraftclassic.registration.ModDataComponents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;

/**
 * BD-17 (t_af3c986a): the per-meta appearance mechanism for the four sprite
 * families the expected-set artifact measures
 * ({@code gametest/PerMetaAppearanceExpectations}: itemresource 19, itemshard
 * 7, itemnugget 15, blockcosmeticopaque 3).
 *
 * <h2>The mechanism, and why it is a model hook and not a registry hook</h2>
 * One registered id per family stays (D-018, {@code docs/porting-decisions.md}):
 * the original's metadata rides on the stack as the authoritative
 * {@code thaumcraft:item_meta} int component, and per-meta appearance is a
 * <b>model</b> question. 1.21.1 picks ONE baked model per item id, so the
 * family's base model ({@code models/item/<id>.json}) carries an
 * {@code overrides} array; each entry selects a per-meta model
 * ({@code models/itemmeta/<id>_<meta>.json}, drawn by
 * {@code scripts/generate_itemmeta_models.py} from the measured sprite table)
 * when the stack's appearance value matches.
 *
 * <h2>Why the predicate is {@code minecraft:custom_model_data}</h2>
 * A model override predicate can only name an item property 1.21.1 resolves
 * through {@code ItemProperties}. Measured against the 1.21.1 jar:
 * {@code ItemOverride$Deserializer} reads the override's {@code "predicate"}
 * key with {@code GsonHelper.getAsJsonObject} and parses each entry key with
 * {@code ResourceLocation.parse} against a float value — so the honored shape
 * is {@code {"predicate": {"custom_model_data": N}, "model": "..."}}, and a
 * predicate naming an unregistered component id (here {@code
 * thaumcraft:item_meta}) is dropped at load. {@code ItemProperties} registers
 * exactly one int-component-backed property, {@code
 * ResourceLocation.withDefaultNamespace("custom_model_data")}
 * ({@code ItemProperties.registerCustomModelData}, reading
 * {@code DataComponents.CUSTOM_MODEL_DATA}). So the mirror writes that vanilla
 * property from the authoritative component, and the overrides key on it.
 *
 * <p>{@link #mirror(ItemStack, int)} writes the authoritative
 * {@code thaumcraft:item_meta} (D-018) and the model selector
 * {@code minecraft:custom_model_data} in ONE call, and every meta-carrying
 * factory in the port calls it, so a label (which reads {@code item_meta}) can
 * never disagree with a sprite (which reads {@code custom_model_data}).</p>
 *
 * <p>The sprite table itself (which sprite each meta draws, cited to the
 * 4.2.3.5 {@code registerIcons}/{@code getIconFromDamage} lines) lives in
 * {@code scripts/generate_itemmeta_models.py}, the generator that emits the
 * per-meta models and the overrides arrays; this class is the runtime half
 * (the mirror) and the model-location contract both halves share.</p>
 */
public final class ItemMetaAppearance {

    private ItemMetaAppearance() {
    }

    /**
     * Record a metadata on a stack: the authoritative {@code
     * thaumcraft:item_meta} (D-018) and the model selector
     * {@code minecraft:custom_model_data} the family's {@code overrides}
     * arrays match, in one call, so a label and a sprite can never disagree.
     */
    public static ItemStack mirror(final ItemStack stack, final int meta) {
        stack.set(ModDataComponents.ITEM_META.get(), meta);
        stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(meta));
        return stack;
    }

    /**
     * The appearance a stack selects: the {@code custom_model_data} mirror the
     * overrides key on, falling back to the authoritative {@code item_meta}
     * (a stack written before the mirror existed, or by a path that only tags
     * the meta). Zero when the stack carries neither — the meta-0 art.
     */
    public static int appearanceValue(final ItemStack stack) {
        final CustomModelData mirror = stack.get(DataComponents.CUSTOM_MODEL_DATA);
        if (mirror != null) {
            return mirror.value();
        }
        final Integer meta = stack.get(ModDataComponents.ITEM_META.get());
        return meta == null ? 0 : meta;
    }

    /**
     * Where one meta's generated model lives, as a model id:
     * {@code thaumcraft:itemmeta/<id>_<meta>}. The generator writes the file
     * and the base model's override entry points here; keeping the location in
     * one place is what lets the runtime mirror and the generated data agree.
     */
    public static ResourceLocation modelPath(final String idPath, final int meta) {
        return ResourceLocation.fromNamespaceAndPath(
                com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic.MOD_ID,
                "itemmeta/" + idPath + "_" + meta);
    }
}