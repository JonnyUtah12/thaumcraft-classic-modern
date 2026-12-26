package com.jonnyutah12.thaumcraftclassic.registration.catalog;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import com.jonnyutah12.thaumcraftclassic.blocks.BlockMagicalLeaves;
import com.jonnyutah12.thaumcraftclassic.blocks.BlockMagicalLeavesItem;
import com.jonnyutah12.thaumcraftclassic.blocks.BlockMagicalLog;
import com.jonnyutah12.thaumcraftclassic.blocks.BlockMagicalLogItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * TC-M5-05c catalog holder: the magical wood family — greatwood/silverwood
 * logs and the silverwood knot ({@code thaumcraft:blockmagicallog}) and the
 * greatwood/silverwood leaves ({@code thaumcraft:blockmagicalleaves}).
 *
 * <p>These are the blocks the tree generators of the same card place
 * ({@code worldgen.greatwood_trees} / {@code worldgen.silverwood_trees});
 * the blocks ship as their own content-mapping rows (D-001: ids and metas
 * verbatim), so the trees cannot land without them. Per the catalog-triage
 * ownership rules this card registers its content in its own holder and adds
 * exactly one wiring line in {@code ModRegistration.init}.</p>
 *
 * <p>Properties twins: the log is the original's {@code Material.wood} with
 * hardness 2.5 and the wood step sound (BlockMagicalLog.java:30-34); the
 * leaves are the original's {@code Material.leaves} with hardness 0.2 and the
 * grass step sound (BlockMagicalLeaves.java:26-32 — {@code Material.leaves}
 * carries the grass sound in 1.7.10, and 1.21.1's own leaves use it too).
 * The knot's glow and the silverwood leaf glow ride per-state
 * {@code lightLevel} in the block classes.</p>
 */
public final class CatalogMagicalWood {

    private static final DeferredRegister.Blocks BLOCKS =
            DeferredRegister.createBlocks(ThaumcraftClassic.MOD_ID);
    private static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(ThaumcraftClassic.MOD_ID);

    /** Attach this card's holders to the mod bus (single wiring line). */
    public static void init(final IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
    }

    /**
     * thaumcraft:blockmagicallog — greatwood / silverwood / silverwood knot,
     * the original's {@code woodType} metas in the {@code variant} property
     * (see {@link BlockMagicalLog}).
     */
    public static final DeferredBlock<BlockMagicalLog> BLOCK_MAGICAL_LOG =
            BLOCKS.register("blockmagicallog", () -> new BlockMagicalLog(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(2.5F)
                    .sound(SoundType.WOOD)));

    /** Block item under the block id; the tab lists metas 0/1 (the original's getSubItems). */
    public static final DeferredItem<BlockMagicalLogItem> BLOCK_MAGICAL_LOG_ITEM =
            ITEMS.register("blockmagicallog",
                    () -> new BlockMagicalLogItem(BLOCK_MAGICAL_LOG.get(), new Item.Properties()));

    /**
     * thaumcraft:blockmagicalleaves — greatwood / silverwood leaves, the
     * original's {@code leafType} metas in the {@code variant} property
     * (see {@link BlockMagicalLeaves}).
     */
    public static final DeferredBlock<BlockMagicalLeaves> BLOCK_MAGICAL_LEAVES =
            BLOCKS.register("blockmagicalleaves", () -> new BlockMagicalLeaves(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.PLANT)
                    .noOcclusion()
                    .randomTicks()
                    .strength(0.2F)
                    .sound(SoundType.GRASS)));

    /** Block item under the block id; the tab lists metas 0/1 (the original's getSubItems). */
    public static final DeferredItem<BlockMagicalLeavesItem> BLOCK_MAGICAL_LEAVES_ITEM =
            ITEMS.register("blockmagicalleaves",
                    () -> new BlockMagicalLeavesItem(BLOCK_MAGICAL_LEAVES.get(), new Item.Properties()));

    private CatalogMagicalWood() {
    }
}
