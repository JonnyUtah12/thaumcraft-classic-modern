package com.jonnyutah12.thaumcraftclassic.blocks;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.LootParams;
import java.util.List;

/**
 * Stone device (content-mapping.csv {@code thaumcraft:blockstonedevice}).
 *
 * <p>Original: {@code thaumcraft.common.blocks.BlockStoneDevice} — one block
 * id, metadata 0-14 selecting the sub-kind. Physical properties are the
 * original's: rock material, hardness 3.0, resistance 25.0, stone step sound,
 * full cube. The meta-to-tile map is the binding one from
 * docs/catalog-triage.md; only meta 0 (basic alchemical furnace) is owned by
 * TC-M6-04c, the rest are supplied by their feature cards through
 * {@link DeviceTileFactory}.</p>
 *
 * <p>Dynamic light and lit looks: the original lit meta 0 to 12 while the
 * alchemical furnace was burning and swapped its front/top sprites from live
 * tile data ({@code BlockStoneDevice.java:152-176}, {@code :214-226}). The
 * tile publishes the two independent conditions — {@link #BURNING} (lit front
 * {@code al_furnace_front_on} + light 12) and {@link #FILLED} (filled top
 * {@code al_furnace_top_filled} while the vis tank holds vis) — through the
 * {@link DeviceDynamicState} seam (BD-58, card t_b60333c9); the blockstate
 * names a model per combination. Static light covers meta 2 (runic matrix,
 * 10).</p>
 */
public class BlockStoneDevice extends BlockDeviceBase implements DeviceDynamicState {

    public static final int MAX_VARIANT = 14;

    /** Meta 0: basic alchemical furnace (this card's TileAlchemyFurnace). */
    public static final int VARIANT_ALCHEMY_FURNACE = 0;
    public static final int VARIANT_RUNIC_MATRIX = 2;
    /** The original drops the cosmetic-solid block for the two plain pillars. */
    public static final int VARIANT_PILLAR_A = 3;
    public static final int VARIANT_PILLAR_B = 4;

    /**
     * The furnace fire: the horizontal faces answer {@code al_furnace_front_on}
     * and the block emits light 12 while set (original {@code isBurning()}
     * gates, {@code BlockStoneDevice.java:166-170}, {@code :214-226}).
     */
    public static final BooleanProperty BURNING = BooleanProperty.create("burning");
    /**
     * The vis tank holds vis: the top face answers {@code al_furnace_top_filled}
     * while set (original {@code vis > 0} gate, {@code BlockStoneDevice.java:156-162}).
     * Independent of {@link #BURNING} — the original gated the two lit sprites
     * separately, so the port publishes two booleans, not one ACTIVE bit.
     */
    public static final BooleanProperty FILLED = BooleanProperty.create("filled");

    private static final IntegerProperty VARIANT = IntegerProperty.create("variant", 0, MAX_VARIANT);

    public BlockStoneDevice() {
        super(VARIANT, BlockBehaviour.Properties.of()
                .mapColor(MapColor.STONE)
                .strength(3.0F, 25.0F)
                .sound(SoundType.STONE)
                .lightLevel(state -> state.getValue(VARIANT) == VARIANT_RUNIC_MATRIX ? 10
                        : state.getValue(VARIANT) == VARIANT_ALCHEMY_FURNACE
                                && state.getValue(BURNING) ? 12 : 0));
        // A fresh device is cold and its tank is empty. The base registered the
        // default from stateDefinition.any(), and any() answers TRUE for a
        // BooleanProperty (measured on 21.1.259: BooleanProperty's values are
        // ImmutableSet.of(true, false)), which would place a lit front with
        // light 12 on a furnace that never burned. Pin both dynamic
        // properties to false — the BlockMetalDevice.java:73 /
        // BlockWoodenDevice.java:83 precedent.
        registerDefaultState(stateDefinition.any()
                .setValue(VARIANT, 0)
                .setValue(BURNING, false)
                .setValue(FILLED, false));
    }

    /** The {@code variant} property this block carries; the base cannot add it
     * (its field is unset while the superclass constructor runs). */
    @Override
    protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(VARIANT, BURNING, FILLED);
    }

    @Override
    public net.minecraft.world.level.block.state.properties.Property<?> dynamicAppearanceProperty() {
        return BURNING;
    }

    @Override
    public java.util.Collection<? extends net.minecraft.world.level.block.state.properties.Property<?>>
    dynamicAppearanceProperties() {
        return java.util.List.of(BURNING, FILLED);
    }

    /**
     * Original {@code getItemDropped}: metas 3 and 4 (infusion pillars) drop
     * the cosmetic-solid block instead of themselves. blockCosmeticSolid is
     * owned by TC-M6-04b; the lookup is by id so the drop starts working the
     * moment that block registers, with no compile dependency between cards.
     */
    @Override
    public java.util.List<net.minecraft.world.item.ItemStack> getDrops(final BlockState state,
            final net.minecraft.world.level.storage.loot.LootParams.Builder builder) {
        final int variant = variant(state);
        if (variant == VARIANT_PILLAR_A || variant == VARIANT_PILLAR_B) {
            final Item cosmetic = BuiltInRegistries.ITEM
                    .get(ResourceLocation.fromNamespaceAndPath("thaumcraft", "blockcosmeticsolid"));
            if (cosmetic != Items.AIR) {
                return java.util.List.of(new net.minecraft.world.item.ItemStack(cosmetic));
            }
        }
        return super.getDrops(state, builder);
    }
}
