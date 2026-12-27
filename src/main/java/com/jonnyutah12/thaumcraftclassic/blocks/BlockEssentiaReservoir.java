package com.jonnyutah12.thaumcraftclassic.blocks;

import com.jonnyutah12.thaumcraftclassic.items.ItemResonator;
import com.jonnyutah12.thaumcraftclassic.registration.ModDataComponents;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogEssentiaTransport;
import com.jonnyutah12.thaumcraftclassic.tiles.ReservoirLogic;
import com.jonnyutah12.thaumcraftclassic.tiles.TileEssentiaReservoir;
import com.jonnyutah12.thaumcraftclassic.wands.IWandable;
import com.jonnyutah12.thaumcraftclassic.world.FluxEvents;
import com.jonnyutah12.thaumcraftclassic.world.FluxModel;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;

import javax.annotation.Nullable;

/**
 * The essentia reservoir block (content-mapping.csv
 * {@code thaumcraft:blockEssentiaReservoir} → {@code thaumcraft:blockessentiareservoir},
 * TC-M4-07-r).
 *
 * <p>Original: {@code thaumcraft.common.blocks.BlockEssentiaReservoir} (114 L,
 * a {@code BlockContainer}). Ported from the block: the material properties —
 * {@code Material.rock} with hardness 2.0 / resistance 17.0 and the metal step
 * sound ({@code BlockEssentiaReservoir.java:22-26}, the same
 * {@code field_151573_f}/{@code field_149777_j} pair the landed {@link BlockTube}
 * reads as metal), the non-opaque full-cube bounds (26), the comparator read
 * {@code floor(visSize / maxAmount * 14) + (visSize > 0 ? 1 : 0)} (71-83), and
 * the break spill (85-113): a reservoir broken with 16+ vis in it scatters
 * meta-8 flux — goo below the broken cell, gas at or above it — one block per
 * 16 stored vis (plus the original's extra {@code q++ >= sz} placement), in a
 * ±5 scatter over at most 50 attempts.</p>
 *
 * <p>The spill rides the shipped flux seam: the port models the original's
 * flux-block scatter as per-chunk flux quanta
 * ({@link FluxModel.FluxSource#RESERVOIR_OVERFLOW_GROUND}/{@code _AIR}, 8
 * quanta per meta-8 placement — the design record
 * {@code docs/architecture/flux.md} row "Reservoir overflow" cites exactly
 * this call site, {@code BlockEssentiaReservoir.java:99-101}). Each landed
 * placement adds its quanta to the chunk containing the scatter cell, the
 * same per-placement attribution the node-converter explosion site uses.</p>
 *
 * <p>The wand dispatch (TC-M4-07-f posture, as {@link BlockTube}): the original's
 * {@code ItemWandCasting.onItemUseFirst} asked this tile as {@code IWandable},
 * so a wand right-click aims the reservoir's {@code facing} face through
 * {@link TileEssentiaReservoir#onWandRightClick}; the click is consumed.</p>
 *
 * <p>The block art landed on TC-M7-01-r1 (t_3ddab480): the blockstate draws
 * the original's block-driven box — W2..W14 with the block's registered
 * {@code essentiareservoir} sprite
 * ({@code BlockEssentiaReservoirRenderer.renderWorldBlock:23-31}). The
 * tile-driven art (the OBJ shell, the fill liquid and the creak/tint stress
 * cue) landed on TC-M7-01-r7c (t_2868091e) as the reservoir BER, and the
 * block's {@code getRenderBlockPass} 1 alpha-pass ({@code :31-41},
 * {@code :55-57}) rides the model's NeoForge {@code render_type:
 * "translucent"} hint — the answer the warded glass ships (BD-62 closed for
 * this block).
 * The original's {@code breakBlock} record cue ({@code playRecord(null, …)},
 * {@code :91}) is a no-op and is not ported.</p>
 */
public class BlockEssentiaReservoir extends Block implements EntityBlock {

    public BlockEssentiaReservoir() {
        super(Properties.of()
                .mapColor(MapColor.METAL)
                .noOcclusion()
                .strength(2.0F, 17.0F)
                .sound(SoundType.METAL));
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
        return new TileEssentiaReservoir(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(final Level level, final BlockState state,
                                                                  final BlockEntityType<T> type) {
        if (level.isClientSide) {
            // The client half (the wand display fields + the creak) waits for
            // the renderer card's ticker — the crystallizer's posture.
            return null;
        }
        return (lvl, pos, st, be) -> {
            if (be instanceof TileEssentiaReservoir reservoir) {
                reservoir.serverTick();
            }
        };
    }

    /**
     * Original {@code onBlockActivated} has no hand or item branch for this
     * block — the only interaction is the wand/resonator dispatch the original's
     * {@code ItemWandCasting}/{@code ItemResonator} {@code onItemUseFirst} ran
     * against the {@code IWandable} tile (TC-M4-07-f posture, as {@link BlockTube}).
     */
    @Override
    protected ItemInteractionResult useItemOn(final ItemStack stack, final BlockState state, final Level level,
                                              final BlockPos pos, final Player player, final InteractionHand hand,
                                              final BlockHitResult hitResult) {
        if (isWandItem(stack) && level.getBlockEntity(pos) instanceof IWandable wandable) {
            wandable.onWandRightClick(level, stack, player, pos, hitResult.getDirection(), 0);
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    /** The two stacks that carried the original's wand dispatch (the {@link BlockTube} reading). */
    private static boolean isWandItem(final ItemStack stack) {
        return !stack.isEmpty()
                && (stack.getOrDefault(ModDataComponents.VIS_POOL.get(), null) != null
                || stack.getItem() instanceof ItemResonator);
    }

    /** Original {@code hasComparatorInputOverride} (71-73): true for the block. */
    @Override
    protected boolean hasAnalogOutputSignal(final BlockState state) {
        return true;
    }

    /** Original {@code getComparatorInputOverride} (75-83): the fill level on the wire. */
    @Override
    protected int getAnalogOutputSignal(final BlockState state, final Level level, final BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof TileEssentiaReservoir reservoir) {
            return ReservoirLogic.comparatorSignal(reservoir.essentia.visSize(), reservoir.maxAmount);
        }
        return 0;
    }

    /**
     * Original {@code breakBlock} (85-113): a reservoir broken with essentia in
     * it scatters flux — see the class doc for the seam. 1.21.1 has no
     * {@code breakBlock}; the hook with the original's semantics (fires on any
     * removal of the block, tile still alive) is {@code onRemove} with the
     * block-identity guard — the tile is read <em>before</em> {@code super}
     * strips it. The original's {@code blockExists} gate (97) is the port's
     * {@link Level#isLoaded}; the medium rule (98-102) is
     * {@link ReservoirLogic#spillIsGoo}.
     */
    @Override
    protected void onRemove(final BlockState state, final Level level, final BlockPos pos,
                            final BlockState newState, final boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && !level.isClientSide && level instanceof ServerLevel serverLevel
                && level.getBlockEntity(pos) instanceof TileEssentiaReservoir reservoir) {
            final int sz = reservoir.essentia.visSize() / ReservoirLogic.SPILL_VIS_PER_BLOCK;
            if (sz > 0) {
                int q = 0;
                for (int a = 0; a < ReservoirLogic.SPILL_ATTEMPTS; a++) {
                    final int xx = pos.getX() + level.getRandom().nextInt(ReservoirLogic.SPILL_RADIUS)
                            - level.getRandom().nextInt(ReservoirLogic.SPILL_RADIUS);
                    final int yy = pos.getY() + level.getRandom().nextInt(ReservoirLogic.SPILL_RADIUS)
                            - level.getRandom().nextInt(ReservoirLogic.SPILL_RADIUS);
                    final int zz = pos.getZ() + level.getRandom().nextInt(ReservoirLogic.SPILL_RADIUS)
                            - level.getRandom().nextInt(ReservoirLogic.SPILL_RADIUS);
                    final BlockPos at = new BlockPos(xx, yy, zz);
                    if (level.isLoaded(at)) {
                        FluxEvents.addFlux(serverLevel, at,
                                ReservoirLogic.spillIsGoo(yy, pos.getY())
                                        ? FluxModel.FluxSource.RESERVOIR_OVERFLOW_GROUND
                                        : FluxModel.FluxSource.RESERVOIR_OVERFLOW_AIR,
                                1);
                        if (q++ >= sz) {
                            break;
                        }
                    }
                }
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
