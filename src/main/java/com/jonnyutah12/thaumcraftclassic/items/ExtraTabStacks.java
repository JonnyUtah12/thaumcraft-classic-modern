package com.jonnyutah12.thaumcraftclassic.items;

import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * A tab item whose original {@code getSubBlocks} appended stacks that are not
 * plain per-meta entries — component-carrying variants of an already-listed
 * meta (TC-M7-01-r7e, t_11f1443a). The 1.21.1 form of the original's loop
 * bodies that added, e.g., sixteen meta-8 banner stacks each carrying an NBT
 * {@code color} byte ({@code BlockWoodenDevice.getSubBlocks}).
 *
 * <p>{@link com.jonnyutah12.thaumcraftclassic.registration.ModCreativeTabs}
 * outputs these after the {@link PerMetaTabContent} expansion, keeping the
 * original's add-order (metas first, then the extra stacks).</p>
 */
public interface ExtraTabStacks {

    /** The extra stacks, in the original's add-order. */
    List<ItemStack> extraTabStacks();
}
