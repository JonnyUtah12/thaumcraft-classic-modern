package com.jonnyutah12.thaumcraftclassic.blocks;

import com.jonnyutah12.thaumcraftclassic.items.PerMetaTabContent;
import net.minecraft.world.level.block.Block;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Block item for {@link BlockWoodenDevice} (content-mapping.csv row
 * {@code thaumcraft:blockWoodenDevice}, item_class=BlockWoodenDeviceItem).
 *
 * <p>The original registered an {@code ItemBlock} per device block whose only
 * logic was the creative-tab meta listing; the sub-kind names came from the
 * {@code tile.<id>.<meta>.name} keys (e.g. {@code tile.blockWoodenDevice.0.name=Arcane Bellows}, {@code .4.name=Arcane Bore Base}, {@code .5.name=Arcane Bore}). TC-M7-01b restores
 * those names through {@link VariantBlockItem}, which reads the stack's
 * {@code variant} value; the creative-tab listing is {@link #tabMetas()} — the original's
 * {@code getSubBlocks} meta set, landed by TC-M7-01-r7 (t_b53c8766).</p>
 *
 * <p>Meta 3 carries no original name key, so that variant keeps the base label — the sparse set is declared in {@link BlockVariantNames}.</p>
 */
public class BlockWoodenDeviceItem extends VariantBlockItem implements PerMetaTabContent {

    /** The original's {@code getSubBlocks} meta set ({@code BlockWoodenDevice.java}); the
     * {@link LinkedHashSet} keeps the original's tab display order verbatim. */
    public static final Set<Integer> TAB_METAS = Collections.unmodifiableSet(
            new LinkedHashSet<>(java.util.Arrays.asList(0, 1, 2, 4, 5, 6, 7, 8)));

    @Override
    public Set<Integer> tabMetas() {
        return TAB_METAS;
    }

    public BlockWoodenDeviceItem(final Block block, final Properties properties) {
        super(block, properties);
    }
}