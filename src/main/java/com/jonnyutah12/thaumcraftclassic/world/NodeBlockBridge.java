package com.jonnyutah12.thaumcraftclassic.world;

import com.jonnyutah12.thaumcraftclassic.blocks.BlockAiry;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogDevices;
import com.jonnyutah12.thaumcraftclassic.tiles.TileNode;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The block half of a vis node (TC-M5-02-fu): the original's node was a real
 * blockairy meta-0 block carrying {@code TileNode} —
 * {@code ThaumcraftWorldGenerator.createNodeAt} (reference L405-418) placed the
 * block, took its tile and wrote the node fields into it. TC-M5-01 stored only
 * the {@code WorldMagicData.Node} record; this bridge materialises the block at
 * the record's position so the node is a physical, right-clickable presence.
 *
 * <p>Placement guard: the original set the block unconditionally when the cell
 * existed (chunk-generation timing meant the cell was usually air). The modern
 * deferred pipeline runs after full chunk/structure generation, so an
 * unconditional overwrite could delete a village floor or a structure wall;
 * the port places only into an air or replaceable cell and records the guard
 * as a deviation. The record stays the simulation's source of truth either
 * way: a node whose cell was not placeable still simulates, it just has no
 * block until the cell frees up (the tick driver re-checks on every chunk
 * load).</p>
 */
public final class NodeBlockBridge {

    private NodeBlockBridge() {
    }

    /** The node block state (blockairy variant 0 — the original's meta 0). */
    public static BlockState nodeBlock() {
        return CatalogDevices.BLOCK_AIRY.get().withVariant(BlockAiry.VARIANT_NODE);
    }

    /**
     * Place the node block at the record position when the cell is free
     * (air or replaceable). Returns whether a block was placed.
     */
    public static boolean place(final ServerLevel level, final BlockPos pos) {
        final BlockState current = level.getBlockState(pos);
        if (current.is(CatalogDevices.BLOCK_AIRY.get())) {
            return false; // already a blockairy cell (variant 0 or not — never clobber a sibling device)
        }
        if (!level.isEmptyBlock(pos) && !current.canBeReplaced()) {
            return false;
        }
        if (!level.setBlock(pos, nodeBlock(), 3)) {
            return false;
        }
        // Same-tick render state: Level.tickBlockEntities defers BlockEntity#onLoad
        // to the NEXT tick, so a tile created here would otherwise show empty
        // render state until the following tick (probes and any same-tick reader
        // would race it). onLoad still covers chunk reloads; this covers placement.
        if (level.getBlockEntity(pos) instanceof TileNode tile) {
            tile.refreshFromRecord(level);
        }
        return true;
    }

    /** True when this cell holds the node block (blockairy variant 0). */
    public static boolean isNodeBlock(final BlockState state) {
        return state.is(CatalogDevices.BLOCK_AIRY.get())
                && state.getValue(CatalogDevices.BLOCK_AIRY.get().variantProperty())
                        == BlockAiry.VARIANT_NODE;
    }

    /**
     * Remove the node block when its record died (original TileNode L749-758:
     * the death spiral removed the tile and its block). Only ever clears a
     * variant-0 blockairy cell, never another device sharing the block id.
     */
    public static void removeIfNode(final ServerLevel level, final BlockPos pos) {
        if (isNodeBlock(level.getBlockState(pos))) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        }
    }
}
