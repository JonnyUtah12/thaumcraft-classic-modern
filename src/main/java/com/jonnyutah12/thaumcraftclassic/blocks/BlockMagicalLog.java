package com.jonnyutah12.thaumcraftclassic.blocks;

import com.jonnyutah12.thaumcraftclassic.aspect.Aspect;
import com.jonnyutah12.thaumcraftclassic.aspect.AspectList;
import com.jonnyutah12.thaumcraftclassic.aspect.IEssentiaContainerItem;
import com.jonnyutah12.thaumcraftclassic.items.ItemWispEssence;
import com.jonnyutah12.thaumcraftclassic.world.WorldMagicData;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

import javax.annotation.Nullable;

/**
 * The magical wood family (content-mapping.csv row
 * {@code Thaumcraft:blockMagicalLog} → {@code thaumcraft:blockmagicallog},
 * original {@code thaumcraft.common.blocks.BlockMagicalLog}; TC-M5-05c —
 * the tree milestone's trunk block, rows {@code worldgen.greatwood_trees} /
 * {@code worldgen.silverwood_trees}).
 *
 * <p>The original is a {@code BlockRotatedPillar} whose metadata carries
 * {@code variant | orientation << 2} with {@code woodType = {greatwood,
 * silverwood, silverwoodknot}} (BlockMagicalLog.java:26) — the vanilla-log
 * meta layout, so {@code limitToValidMetadata(md) = md & 3} is the variant
 * and the orientation bits are the axis. 1.21.1 carries the same split as
 * {@link RotatedPillarBlock}'s {@code axis} property plus this class's
 * {@link #VARIANT}: metas 0/1/2 are vertical, 5/6 east-west, 9/10
 * north-south (the metas the generators actually place; the bark metas 3/7/11
 * exist in the original's meta space but nothing places them, exactly as
 * vanilla 1.21.1 dropped bark from its own log states).</p>
 *
 * <p>The original's properties, transcribed: {@code Material.wood} with
 * hardness 2.5 and the wood step sound ({@code func_149711_c(2.5F)},
 * {@code func_149672_a(field_149766_f)}), flammability 5 / fire spread 5
 * ({@code getFlammability}/{@code getFireSpreadSpeed}, lines 137-144), and
 * the knot's glow: {@code getLightValue} returns 7 when {@code (md & 2) == 2}
 * — i.e. for variant 2, the silverwood knot (lines 106-111).</p>
 *
 * <p><b>The knot is a node carrier.</b> The original gives variant 2 a
 * {@code TileNode} ({@code hasTileEntity}/{@code createTileEntity}, lines
 * 113-120) and its {@code harvestBlock} (lines 76-92) drops one
 * wisp-essence-per-{@code amount/10+1} for every aspect with amount ≥ 5 on
 * that tile, each essence carrying the aspect at amount 2. The port stores
 * node records in {@link WorldMagicData} instead of tiles (the TC-M5-01
 * design, {@code NodeGeneration.createNodeAt}), so {@link #playerDestroy}
 * reads the record at the broken cell — the same data, the port's carrier.
 * The knot's drop remap ({@code damageDropped}: {@code (md & 3) == 2 ? 1 :
 * md & 3} — a knot breaks into a silverwood log) is the loot table.</p>
 *
 * <p>Deviations, both mechanism twins recorded in
 * {@code docs/BEHAVIORAL_DEVIATIONS.md}: the original's {@code breakBlock}
 * manually set the decay bit on every block within ±4 (lines 55-74);
 * 1.21.1's {@code LeavesBlock} decay is driven by neighbour updates with a
 * distance property (radius 7), so the log ships no notify code and the
 * leaves' own {@code updateShape} propagation replaces the one-shot scan.
 * The knot's client destroy burst ({@code addDestroyEffects}, lines 122-127)
 * is the particle lane's row, not this class's.</p>
 */
public class BlockMagicalLog extends RotatedPillarBlock {

    /** The original's {@code woodType} metas verbatim (D-001): 0 greatwood, 1 silverwood, 2 knot. */
    public static final IntegerProperty VARIANT = IntegerProperty.create("variant", 0, 2);

    /** Meta 2: the silverwood knot — the node carrier, glow 7, drops silverwood. */
    public static final int VARIANT_KNOT = 2;
    /** Meta 1: silverwood — the knot's drop target (the original's damageDropped remap). */
    public static final int VARIANT_SILVERWOOD = 1;

    /** {@code getFlammability}/{@code getFireSpreadSpeed} of the original (both 5). */
    public static final int FLAMMABILITY = 5;
    public static final int FIRE_SPREAD_SPEED = 5;

    /** The original's {@code getLightValue} for the knot ({@code (md & 2) == 2 → 7}). */
    public static final int KNOT_LIGHT = 7;

    public BlockMagicalLog(final Properties props) {
        super(props.lightLevel(state -> lightFor(state.getValue(VARIANT))));
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(AXIS, net.minecraft.core.Direction.Axis.Y)
                .setValue(VARIANT, 0));
    }

    /** The original's per-meta light: variant 2 (knot) glows 7, the logs do not glow. */
    public static int lightFor(final int variant) {
        return variant == VARIANT_KNOT ? KNOT_LIGHT : 0;
    }

    /**
     * The original's {@code damageDropped} (line 94-96): a knot breaks into a
     * silverwood log, every other variant drops itself. Exposed as a pure
     * function so the loot table and the probe read one rule.
     */
    public static int dropVariantFor(final int variant) {
        return variant == VARIANT_KNOT ? VARIANT_SILVERWOOD : variant;
    }

    @Override
    protected void createBlockStateDefinition(final StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(VARIANT);
    }

    @Override
    public int getFlammability(final BlockState state, final net.minecraft.world.level.BlockGetter level,
                                final BlockPos pos, final net.minecraft.core.Direction face) {
        return FLAMMABILITY;
    }

    @Override
    public int getFireSpreadSpeed(final BlockState state, final net.minecraft.world.level.BlockGetter level,
                                  final BlockPos pos, final net.minecraft.core.Direction face) {
        return FIRE_SPREAD_SPEED;
    }

    /**
     * The original's {@code harvestBlock} essence branch (BlockMagicalLog.java:76-92):
     * breaking a knot whose cell carries a node with aspects drops, per aspect
     * with amount ≥ 5, {@code amount/10 + 1} wisp essences each carrying that
     * aspect at amount 2. The original read the aspects off the knot's
     * {@code TileNode}; the port reads the {@link WorldMagicData} record the
     * node pipeline stores at the same cell (TC-M5-01 design).
     */
    @Override
    public void playerDestroy(final Level level, final Player player, final BlockPos pos,
                              final BlockState state, @Nullable final BlockEntity te, final ItemStack tool) {
        super.playerDestroy(level, player, pos, state, te, tool);
        if (!(level instanceof ServerLevel server)
                || state.getValue(VARIANT) != VARIANT_KNOT) {
            return;
        }
        dropKnotEssence(server, pos);
    }

    /** The essence roll, split out so the probe can drive it without a player. */
    public static void dropKnotEssence(final ServerLevel level, final BlockPos pos) {
        final WorldMagicData data = WorldMagicData.get(level);
        for (final WorldMagicData.Node node : data.getNodes(new net.minecraft.world.level.ChunkPos(pos))) {
            if (node.x() != pos.getX() || node.y() != pos.getY() || node.z() != pos.getZ()) {
                continue;
            }
            for (final Map.Entry<String, Integer> aspect : node.aspects().entrySet()) {
                final int amount = aspect.getValue();
                if (amount < 5) {
                    continue;
                }
                final Aspect resolved = Aspect.getAspect(aspect.getKey());
                if (resolved == null) {
                    continue;
                }
                for (int a = 0; a <= amount / 10; a++) {
                    final ItemStack essence = new ItemStack(
                            com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogResources.ITEM_WISP_ESSENCE.get());
                    ((IEssentiaContainerItem) essence.getItem())
                            .setAspects(essence, new AspectList().add(resolved, 2));
                    popResource(level, pos, essence);
                }
            }
            return; // the original read the one tile at the cell
        }
    }
}
