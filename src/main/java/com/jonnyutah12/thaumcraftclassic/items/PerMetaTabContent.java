package com.jonnyutah12.thaumcraftclassic.items;

import java.util.Set;

/**
 * A multi-meta item whose creative-tab entry is a function of the stack's
 * {@code thaumcraft:item_meta} (D-018): the tab enumerates one
 * component-carrying stack per declared meta — the 1.21.1 form of the
 * original's {@code getSubItems}, the method 1.7.10 populated tabs through
 * (a class without the override fell to the {@code Item} default: a single
 * meta-0 stack).
 *
 * <p>{@link com.jonnyutah12.thaumcraftclassic.registration.ModCreativeTabs}'
 * {@code displayItems} generator expands every shipped implementer into one
 * stack per declared meta, and {@code PerMetaTextGameTest}
 * (t_d9ff8c69, BD-17) gates the expansion against the artifact's derived
 * {@code tabMetas} — the metas the original's own {@code getSubItems} lists
 * ({@code scripts/derive_per_meta_expectations.py} parses them from the
 * 4.2.3.5 tree; the implementer declares the same set and the gate compares
 * the two, so a drift in either direction reddens by name).</p>
 *
 * <p>Residual recorded (BD-17 lane): the original's {@code ItemShard}
 * (ItemShard.java:42-46: metas 0-6), {@code ItemNugget} (ItemNugget.java:49-76:
 * the 15 sparse metas) and {@code ItemEssence} (ItemEssence.java:71-79: meta 0
 * + meta 1 per aspect) also list their metas in the tab; those families' tab
 * expansion belongs to the appearance card (t_af3c986a), which owns their
 * per-meta mechanisms.</p>
 */
public interface PerMetaTabContent {

    /**
     * The metas this item enumerates in the creative tab — the original's
     * {@code getSubItems} set for the class, one entry per meta.
     */
    Set<Integer> tabMetas();
}