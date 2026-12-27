package com.jonnyutah12.thaumcraftclassic.blocks;

import com.jonnyutah12.thaumcraftclassic.items.PerMetaTabContent;
import net.minecraft.world.level.block.Block;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Block item for {@link BlockTable} (content-mapping.csv row
 * {@code thaumcraft:blockTable}, item_class=BlockTableItem).
 *
 * <p>The original registered an {@code ItemBlock} per device block whose only
 * logic was the creative-tab meta listing; the sub-kind names came from the
 * {@code tile.<id>.<meta>.name} keys (e.g. {@code tile.blockTable.0.name=Table}, {@code .14.name=Deconstruction Table}, {@code .15.name=Arcane Worktable}). TC-M7-01b restores
 * those names through {@link VariantBlockItem}, which reads the stack's
 * {@code variant} value; the creative-tab listing is {@link #tabMetas()} — the original's
 * {@code getSubBlocks} meta set, landed by TC-M7-01-r7 (t_b53c8766).</p>
 *
 * <p>The original named metas 0, 1, 14 and 15 only (its {@code tile.blockTable.research.name} key has no metadata of its own), so the other twelve variants keep the base label.</p>
 */
public class BlockTableItem extends VariantBlockItem implements PerMetaTabContent {

    /** The original's {@code getSubBlocks} meta set ({@code BlockTable.java}); the
     * {@link LinkedHashSet} keeps the original's tab display order verbatim. */
    public static final Set<Integer> TAB_METAS = Collections.unmodifiableSet(
            new LinkedHashSet<>(java.util.Arrays.asList(0, 14, 15)));

    @Override
    public Set<Integer> tabMetas() {
        return TAB_METAS;
    }

    public BlockTableItem(final Block block, final Properties properties) {
        super(block, properties);
    }
}