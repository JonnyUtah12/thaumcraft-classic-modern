package com.jonnyutah12.thaumcraftclassic.blocks;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

import javax.annotation.Nullable;

/**
 * The magical leaves family (content-mapping.csv row
 * {@code Thaumcraft:blockMagicalLeaves} → {@code thaumcraft:blockmagicalleaves},
 * original {@code thaumcraft.common.blocks.BlockMagicalLeaves}; TC-M5-05c —
 * the tree milestone's canopy block).
 *
 * <p>The original is a plain {@code Block} with {@code leafType = {greatwood,
 * silverwood}} keyed in bit 0 of the metadata, the vanilla leaf decay bits at
 * 4 (check) and 8 (decay), {@code Material.leaves} with hardness 0.2 and
 * light opacity 1, {@code setTickRandomly(true)} (its {@code func_149675_a(true)},
 * the same call vanilla's own {@code BlockLeaves} constructor makes), and the
 * silverwood glow: {@code getLightValue} returns 7 when {@code (md & 1) == 1}
 * — silverwood leaves shine (BlockMagicalLeaves.java:96-99).</p>
 *
 * <p>1.21.1's twin is {@link LeavesBlock}: the distance/persistent/waterlogged
 * properties replace the decay-bit pair, the decay scan runs from
 * {@code updateShape}/{@code randomTick} with a radius-7 distance rule instead
 * of the original's radius-4 flood fill triggered by the log's one-shot
 * {@code breakBlock} notify, and NeoForge keeps the shear hook the original
 * implemented by hand ({@code IShearable}, inherited here). The radius and
 * propagation differences are the recorded deviation (see
 * {@code BlockMagicalLog}'s javadoc and the BD row this card mints).</p>
 *
 * <p>What the original adds over vanilla and is transcribed here: the
 * silverwood glow (per-variant {@code lightLevel}); the shear drop carrying
 * the variant (the original's {@code onSheared} returned
 * {@code new ItemStack(this, 1, md & 3)}); and the sapling chance drops —
 * the original's {@code dropBlockAsItem} override (lines 176-184) rolls a
 * greatwood sapling at 1-in-200 and a silverwood sapling at 1-in-250, gated
 * on the decay bits. 1.21.1 has no decay-bit state to gate on, so the chances
 * ship in the loot table (the vanilla-leaves twin's shape) — recorded in the
 * same BD row.</p>
 *
 * <p>Deferred to the asset lane (TC-M5-07, same deferral as the plant
 * family's icons): the greatwood leaf's biome-foliage tint and the
 * silverwood's fixed 0x8899AA tint (the original's {@code colorMultiplier}
 * pair), the {@code greatwoodleaveslow}/{@code silverwoodleaveslow}
 * fast-graphics icons, the drip-water particle and the silverwood sparkle
 * ({@code randomDisplayTick}, lines 165-175).</p>
 */
public class BlockMagicalLeaves extends LeavesBlock {

    /** The original's {@code leafType} metas verbatim (D-001): 0 greatwood, 1 silverwood. */
    public static final IntegerProperty VARIANT = IntegerProperty.create("variant", 0, 1);

    /** Meta 1: silverwood — glows 7 (the original's {@code getLightValue}). */
    public static final int VARIANT_SILVERWOOD = 1;

    /** The original's {@code getLightValue} for silverwood leaves. */
    public static final int SILVERWOOD_LIGHT = 7;

    public BlockMagicalLeaves(final Properties props) {
        super(props.lightLevel(state -> lightFor(state.getValue(VARIANT))));
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(VARIANT, 0)
                .setValue(DISTANCE, 7)
                .setValue(PERSISTENT, false));
    }

    /** The original's per-meta light: silverwood (meta 1) glows 7, greatwood does not glow. */
    public static int lightFor(final int variant) {
        return variant == VARIANT_SILVERWOOD ? SILVERWOOD_LIGHT : 0;
    }

    @Override
    protected void createBlockStateDefinition(final StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(VARIANT);
    }

    /**
     * The original's {@code onSheared} (lines 199-204): shearing drops the
     * leaf block carrying its variant. NeoForge's inherited default drops a
     * meta-less stack, which for this family would always be greatwood.
     */
    @Override
    public List<ItemStack> onSheared(@Nullable final Player player, final ItemStack item,
                                     final Level level, final BlockPos pos) {
        final BlockState state = level.getBlockState(pos);
        return List.of(VariantStateItems.withVariant(new ItemStack(this), state));
    }
}
