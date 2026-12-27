package com.jonnyutah12.thaumcraftclassic.blocks;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;

/**
 * Wooden device (content-mapping.csv {@code thaumcraft:blockwoodendevice}).
 *
 * <p>Original: {@code thaumcraft.common.blocks.BlockWoodenDevice} — one block
 * id, metadata 0-8. Physical properties are the original's: wood material,
 * hardness 2.5, resistance 10.0, wood step sound. Meta map per
 * docs/catalog-triage.md: 0 bellows, 1 sensor (arcane ear), 2-3 arcane
 * pressure plate, 4 bore base, 5 bore, 6 greatwood planks, 7 silverwood
 * planks, 8 banner (TileBanner is TC-M6-04d's, supplied through
 * {@link DeviceTileFactory}).</p>
 *
 * <p>Flammability per the original: the plank metas (6, 7) are flammable
 * (20/5), everything else is not — implemented via the {@code neoforge:flammable}
 * block property on the plank variants is not state-aware in 1.21.1, so the
 * fire behaviour is carried by {@link #isFlammablePlank} and wired into the
 * fire tick helper (see {@code BlockDeviceFire}); until that lands the
 * planks are not fire-spreadable (noted in the handoff).</p>
 *
 * <p>BD-58 (TC-M7-01-r6, t_9686c508): two variants carry a dynamic look the
 * original read from the tile inside its icon hooks, published here as block
 * state properties the tiles write — {@link #ACTIVE} for the arcane ear and
 * {@link #SETTING} for the arcane pressure plate.</p>
 */
public class BlockWoodenDevice extends BlockDeviceBase implements DeviceDynamicState {

    public static final int MAX_VARIANT = 8;

    public static final int VARIANT_SENSOR = 1;
    public static final int VARIANT_PLATE = 2;
    public static final int VARIANT_PLATE_POWERED = 3;
    public static final int VARIANT_PLANKS_GREATWOOD = 6;
    public static final int VARIANT_PLANKS_SILVERWOOD = 7;
    public static final int VARIANT_BANNER = 8;

    private static final IntegerProperty VARIANT = IntegerProperty.create("variant", 0, MAX_VARIANT);

    /**
     * BD-58: the arcane ear's ringing look (variant 1 only). The original's
     * {@code BlockWoodenDeviceRenderer.java:189-194} set
     * {@code renderState = 1} while {@code TileSensor.redstoneSignal > 0}, and
     * the icon hook ({@code BlockWoodenDevice.java:110-127}) then answered
     * {@code iconAEar[3] = arcaneeartopon} for the top face instead of
     * {@code iconAEar[4] = arcaneeartopoff}; the four sides answer
     * {@code iconAEar[0] = arcaneearsideon} in both states, so only the top
     * swaps. The port's ear tile is {@code TileSensor} (landed), whose
     * {@code redstoneSignal} field and 10-tick {@code pulse()} are the live
     * analogue of that condition; the note-event producer that calls
     * {@code pulse()} rides its own content lane (recorded in BD-58).
     */
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

    /**
     * BD-58: the arcane pressure plate's detection setting (variants 2/3).
     * The original's world-icon hook ({@code BlockWoodenDevice.java:138-146})
     * answered {@code iconAPPlate[tile.setting]} — {@code applate1/2/3} for
     * settings 0/1/2 ({@code :65-67}; {@code TileArcanePressurePlate.setting}
     * 0 = everyone, 1 = everyone but the owner, 2 = owner only). The port's
     * plate tile carries the same {@code setting} byte; the wand-click
     * producer that cycles it (original {@code BlockWoodenDevice.java:352-354})
     * rides the plate's behaviour lane (recorded in BD-58).
     */
    public static final IntegerProperty SETTING = IntegerProperty.create("setting", 0, 2);

    public BlockWoodenDevice() {
        super(VARIANT, BlockBehaviour.Properties.of()
                .mapColor(MapColor.WOOD)
                .strength(2.5F, 10.0F)
                .sound(SoundType.WOOD));
        // A fresh ear is silent and a fresh plate triggers on everything:
        // the original's fresh tile has redstoneSignal == 0 and setting == 0
        // (TileSensor.java:15, TileArcanePressurePlate.java:8).
        registerDefaultState(stateDefinition.any()
                .setValue(ACTIVE, false)
                .setValue(SETTING, 0));
    }

    /** The {@code variant}, {@code active} and {@code setting} properties; the
     * base cannot add them (its field is unset while the superclass constructor
     * runs). */
    @Override
    protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(VARIANT, ACTIVE, SETTING);
    }

    /** The plate's setting — the family's primary dynamic property. */
    @Override
    public net.minecraft.world.level.block.state.properties.Property<?> dynamicAppearanceProperty() {
        return SETTING;
    }

    /** Ear and plate each carry their own condition (see the interface). */
    @Override
    public java.util.Collection<? extends net.minecraft.world.level.block.state.properties.Property<?>>
            dynamicAppearanceProperties() {
        return java.util.List.of(ACTIVE, SETTING);
    }

    /** Original getFlammability/getFireSpreadSpeed: only the plank metas burn. */
    public boolean isFlammablePlank(final net.minecraft.world.level.block.state.BlockState state) {
        final int variant = variant(state);
        return variant == VARIANT_PLANKS_GREATWOOD || variant == VARIANT_PLANKS_SILVERWOOD;
    }
}
