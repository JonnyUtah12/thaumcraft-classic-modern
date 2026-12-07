package com.jonnyutah12.thaumcraftclassic.items;

import com.jonnyutah12.thaumcraftclassic.aspect.Aspect;
import com.jonnyutah12.thaumcraftclassic.aspect.AspectList;
import com.jonnyutah12.thaumcraftclassic.aspect.EssentiaContainer;
import com.jonnyutah12.thaumcraftclassic.registration.ModDataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.Set;

/**
 * BD-17 (t_af3c986a) — the item-level colour table: which layer of which
 * stack gets tinted with what, transcribed from the original's
 * {@code Item.getColorFromItemStack(ItemStack, int pass)}.
 *
 * <p>1.7.10 called that method for the inventory/hand render of an item; the
 * 1.21.1 equivalent is a client item colour handler keyed by item, asked once
 * per render layer ({@link
 * com.jonnyutah12.thaumcraftclassic.client.ItemMetaClient} is the mod-bus
 * subscriber that wires this table to the item-colour event). Keeping the maths
 * here — pure,
 * server-loadable, no registry and no client — is what lets
 * {@code ItemMetaTintTest} assert the original's numbers without a client.</p>
 *
 * <h2>Scope: the three artifact families that carry a recorded colour half</h2>
 * The expected-set artifact ({@code gametest/PerMetaAppearanceExpectations})
 * measures nine appearance families; three of them tint rather than swap
 * sprites, and those three are exactly this table:
 * <ul>
 *   <li>{@code itemshard} — {@code ItemShard.getColorFromItemStack}
 *       ({@code reference/decompiled/.../items/ItemShard.java:37-38}):
 *       {@code md == 6 ? super (untinted) : BlockCustomOreItem.colors[md + 1]},
 *       every pass. The six plain shards (metas 0-5) share the one shard sprite
 *       and are told apart ONLY by this tint, so the tint is what makes each
 *       meta render distinctly; the balanced shard (meta 6) is the original's
 *       untinted meta.</li>
 *   <li>{@code itemessence} — {@code ItemEssence.getColorFromItemStack}
 *       ({@code reference/decompiled/.../items/ItemEssence.java:57-63}, the
 *       port's {@link ItemPhial}): {@code meta != 0 && pass != 0} then
 *       {@code meta == 1 && aspect != null ? aspect colour : white}, else white.
 *       The phial glass (layer 0) is never tinted; the essence overlay (layer 1)
 *       of the FILLED phial carries the stack's first aspect. This is the card's
 *       fifth family — the per-aspect tint of the overlay icon.</li>
 *   <li>{@code itemresource} — {@code ItemResource.getColorFromItemStack}
 *       ({@code reference/decompiled/.../items/ItemResource.java:88-90}):
 *       {@code pass == 1 && md == 13 && aspect != null ? aspect colour : white}.
 *       Meta 13 (the jar label) is the one meta with two render passes
 *       ({@code getRenderPasses}, {@code ItemResource.java:78-79}); the aspect
 *       band rides the {@code label_over} overlay layer (pass 1).</li>
 * </ul>
 *
 * <p>The original also tinted with <em>block-level</em> colour
 * ({@code BlockCandle}/{@code BlockCrystal.colorMultiplier}, the ore variants'
 * {@code getRenderType}) — those are the block render's question, not the item
 * render's, and they ride the blockstates/block-models card, not this one. The
 * other original {@code getColorFromItemStack} bodies among the shipped items
 * (the bauble blanks' primal rings, the cycling crystal/wisp/mana-bean essences)
 * belong to families the artifact does not measure as appearance families, so
 * they are deliberately NOT here.</p>
 */
public final class ItemMetaTints {

    /**
     * The original's {@code BlockCustomOreItem.colors} array, verbatim. The
     * reference writes it in decimal ({@code reference/decompiled/.../blocks/
     * BlockCustomOreItem.java:8}: {@code {16777215, 16777086, 16727041, 37119,
     * 40960, 15650047, 5592439}}); the hex here is the same seven numbers.
     */
    static final int[] ORE_COLORS = {
            0xFFFFFF, 0xFFFF7E, 0xFF3C01, 0x0090FF, 0x00A000, 0xEECCFF, 0x555577};

    /** The original's untinted colour ({@code 16777215}). */
    static final int WHITE = 0xFFFFFF;

    /** The balanced shard's meta — the original's {@code md == 6} test. */
    static final int META_SHARD_BALANCED = 6;

    /** The jar label's meta — the original's {@code md == 13} test. */
    static final int META_JAR_LABEL = ItemResource.META_JAR_LABEL;

    /** The ids this table colours (the gates' expected set). */
    private static final Set<String> TINTED = Set.of("itemshard", "itemessence", "itemresource");

    private ItemMetaTints() {
    }

    /** Does the original colour this item at all? */
    public static boolean hasTint(final String idPath) {
        return TINTED.contains(idPath);
    }

    public static Set<String> tintedIds() {
        return TINTED;
    }

    /** The tint of layer {@code layer} of {@code stack}, by registry id path. */
    public static int color(final String idPath, final ItemStack stack, final int layer) {
        return color(idPath, storedMeta(stack), firstAspect(stack), layer);
    }

    /** The tint of a live stack, id resolved from the item registry. */
    public static int color(final Item item, final ItemStack stack, final int layer) {
        final ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        return color(id.getPath(), stack, layer);
    }

    /**
     * The tint maths, pure: meta and first aspect in, colour out. The
     * server-free unit test drives this directly (no registry, no stack, no
     * client); the client handler reaches it through the stack form.
     */
    public static int color(final String idPath, final int storedMeta, final Aspect firstAspect,
                            final int layer) {
        switch (idPath) {
            case "itemshard":
                // ItemShard.getColorFromItemStack: md == 6 ? super : colors[md + 1]
                return storedMeta == META_SHARD_BALANCED ? WHITE : ORE_COLORS[storedMeta + 1];
            case "itemessence": {
                // ItemEssence.getColorFromItemStack: the phial glass (layer 0) and
                // the empty phial (meta 0) are never tinted; the filled phial's
                // overlay layer (layer 1) wears the first aspect's colour.
                if (layer == 0 || storedMeta != ItemPhial.META_FILLED) {
                    return WHITE;
                }
                return firstAspect == null ? WHITE : firstAspect.getColor();
            }
            case "itemresource": {
                // ItemResource.getColorFromItemStack: pass 1 of md 13 (the
                // label_over overlay band) wears the first aspect's colour.
                if (layer != 1 || storedMeta != META_JAR_LABEL) {
                    return WHITE;
                }
                return firstAspect == null ? WHITE : firstAspect.getColor();
            }
            default:
                return WHITE;
        }
    }

    /** The stack's {@code thaumcraft:item_meta}, the same read the labels use. */
    static int storedMeta(final ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.ITEM_META.get(), 0);
    }

    /**
     * The first aspect of a container stack — the original's
     * {@code getAspects(stack).getAspects()[0]} on an {@code IEssentiaContainerItem},
     * read through the same {@code essentia_container} component so no item
     * instance (and no registry) is needed.
     */
    static Aspect firstAspect(final ItemStack stack) {
        final EssentiaContainer container = stack.get(ModDataComponents.ESSENTIA_CONTAINER.get());
        if (container == null || container.isEmpty()) {
            return null;
        }
        final AspectList aspects = container.toAspectList();
        if (aspects == null || aspects.getAspects() == null || aspects.getAspects().isEmpty()) {
            return null;
        }
        return aspects.getAspects().get(0);
    }
}