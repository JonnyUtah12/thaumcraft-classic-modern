package com.jonnyutah12.thaumcraftclassic.blocks;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;

import javax.annotation.Nullable;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.LevelReader;

/**
 * TC cosmetic opaque block (content-mapping.csv {@code thaumcraft:blockcosmeticopaque}).
 *
 * <p>Original: {@code thaumcraft.common.blocks.BlockCosmeticOpaque} — one block
 * id, metadata 0 amber block, 1 amber bricks, 2 warded glass. The metas move
 * verbatim to a {@code variant} property (D-001, same convention as
 * {@link BlockCustomOre}). Physical properties are the original's: hardness
 * 1.5, resistance 5.0, stone step sound.</p>
 *
 * <p>Warded glass (variant 2) keeps the original's special cases: unbreakable
 * by hand (original returned hardness -1 while {@code Config.wardedStone} is
 * on, which is the shipped default — the config toggle is TC-M6 territory and
 * is not re-honored here), explosion resistance 999 (the original's
 * {@code getExplosionResistance} override; its {@code onBlockExploded} no-op
 * is redundant against 999 and not ported), and a {@code TileOwned} host —
 * the tile itself is TC-M6-04c's row and is supplied through
 * {@link DeviceTileFactory}; this class only provides the hook.</p>
 *
 * <p>Client-side scope notes (TC-M7-01): the 47-frame connected-texture
 * warded-glass icon selection ({@code getIcon} bit-matrix +
 * {@code UtilsFX.connectedTextureRefByID}) landed in TC-M7-01-r8 (t_c30969c2)
 * as the {@code thaumcraft:warded_glass} loader model
 * ({@code client/model/WardedGlassGlyphModel} over the pure plan
 * {@code render/art/WardedGlassWorldArt}) — the blockstate pairing is
 * unchanged, the model file {@code blockcosmeticopaque_v2} names the 47
 * published glyph frames and picks the face frame from the transcribed mask
 * law. The ward hit-effect particles still have no 1.21.1 equivalent (FX lane
 * territory). The original's per-meta light opacity (3 for the amber variants)
 * is not state-addressable in 1.21.1 and is left to the blockstate models;
 * the block keeps its opaque occlusion flags, so a face against a solid full
 * cube culls as the shipped static model did.</p>
 */
public class BlockCosmeticOpaque extends Block implements VariantDevice, EntityBlock {

    /** Original blockCosmeticOpaque metadata, verbatim 0-2 (see class javadoc). */
    public static final IntegerProperty VARIANT = IntegerProperty.create("variant", 0, 2);

    public static final int VARIANT_AMBER_BLOCK = 0;
    public static final int VARIANT_AMBER_BRICKS = 1;
    public static final int VARIANT_WARDED_GLASS = 2;

    public BlockCosmeticOpaque() {
        super(Properties.of()
                .mapColor(MapColor.COLOR_ORANGE)
                .strength(1.5F, 5.0F)
                .sound(SoundType.STONE));
        registerDefaultState(stateDefinition.any().setValue(VARIANT, VARIANT_AMBER_BLOCK));
    }

    @Override
    public int variant(final BlockState state) {
        return state.getValue(VARIANT);
    }

    @Override
    protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(VARIANT);
    }

    /**
     * NOTE (no 1.21.x hook): the original's per-meta {@code getBlockHardness}
     * — warded glass unbreakable (-1), pale/dark glass 0.0, amber 1.5 — has no
     * state-addressable equivalent, so {@code destroyTime} 1.5 from the
     * properties applies to every meta. Same deferral as the mana-pod row.
     */
    /** Original {@code getExplosionResistance}: 999 for warded glass. */
    @Override
    public float getExplosionResistance(final BlockState state, final BlockGetter level, final BlockPos pos, final Explosion explosion) {
        return variant(state) == VARIANT_WARDED_GLASS ? 999.0F : super.getExplosionResistance(state, level, pos, explosion);
    }

    /**
     * Warded glass is a {@code TileOwned} host (original
     * {@code createTileEntity}); the tile class is TC-M6-04c's and registers
     * its supplier through {@link DeviceTileFactory}.
     */
    @Nullable
    @Override
    public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
        return DeviceTileFactory.create(state, pos);
    }

    /** Preserve the variant through drops / pick-block (see {@link VariantStateItems}). */
    @Override
    public ItemStack getCloneItemStack(final LevelReader level, final BlockPos pos, final BlockState state) {
        return VariantStateItems.withVariant(super.getCloneItemStack(level, pos, state), state);
    }
}
