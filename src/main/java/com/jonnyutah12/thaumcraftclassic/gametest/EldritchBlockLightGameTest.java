package com.jonnyutah12.thaumcraftclassic.gametest;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import com.jonnyutah12.thaumcraftclassic.blocks.BlockEldritch;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogEldritchRealm;
import com.jonnyutah12.thaumcraftclassic.world.outerlands.EldritchRealmValues;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.LightLayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * t_0f4912d4: blockEldritch carries the original's per-meta light. The
 * original's {@code BlockEldritch.getLightValue} (reference
 * {@code thaumcraft/thaumcraft/common/blocks/BlockEldritch.java:111-120})
 * self-lights the eldritch structures — the Outer Lands ships no skylight
 * ({@code data/thaumcraft/dimension_type/outerlands.json},
 * {@code has_skylight = false}), so that table is the ONLY light the
 * structures have. The port pinned the table in
 * {@link EldritchRealmValues#light(int)} but never wired it into the block's
 * {@code Properties.lightLevel}, so every lit client pass rendered black:
 * the obelisk BER samples the cell five above its tile (the column top's
 * neighbour — 7 in the original, 0 in the unwired port) and the cap/altar
 * shells ride their own cell (8 vs 0). The alpha.10 playtest saw exactly
 * that: the full-bright tunnel planes glowed while the column's sides and
 * head cap rendered untextured-black ("the top of the obelisk is still
 * missing textures").
 *
 * <ol>
 *   <li>{@link #everyVariantCarriesTheOriginalsEmission} — each of the eleven
 *       placed variants reports the original's emission on its state.</li>
 *   <li>{@link #theColumnSelfLightsTheObelisksSampleCell} — the faithful
 *       column (obelisk + four obelisk tops) lights its own cells and the
 *       cell the obelisk BER samples, through the live light engine.</li>
 * </ol>
 */
@GameTestHolder(ThaumcraftClassic.MOD_ID)
@PrefixGameTestTemplate(false)
public final class EldritchBlockLightGameTest {

    private EldritchBlockLightGameTest() {
    }

    /** The original's getLightValue table, metas 0..10 (BlockEldritch.java:111-120). */
    private static final int[] ORIGINAL_LIGHT = {8, 8, 8, 8, 12, 12, 5, 12, 5, 4, 0};

    /**
     * The claim shape of {@code EldritchObeliskGameTest.plantObelisk}: clear
     * the cell AND de-entitle it before planting (setBlock over a standing
     * block entity KEEPS that entity; docs/testing.md#deferred-chunkgen-stamps-pad-cells).
     */
    private static void plant(final GameTestHelper helper, final BlockPos rel, final int variant) {
        final ServerLevel level = helper.getLevel();
        final BlockPos abs = helper.absolutePos(rel);
        final BlockState standing = level.getBlockState(abs);
        if (!standing.is(Blocks.STRUCTURE_BLOCK) && (!standing.isAir() || level.getBlockEntity(abs) != null)) {
            ThaumcraftClassic.LOGGER.info("[t_0f4912d4] light plant cell {} held {} ({}) — cleared"
                            + " before planting", rel, standing, level.getBlockEntity(abs));
        }
        helper.setBlock(rel, Blocks.AIR);
        level.removeBlockEntity(abs);
        helper.setBlock(rel, CatalogEldritchRealm.BLOCK_ELDRITCH.get().defaultBlockState()
                .setValue(BlockEldritch.VARIANT, variant));
    }

    @GameTest(template = "empty")
    public static void everyVariantCarriesTheOriginalsEmission(final GameTestHelper helper) {
        final int count = EldritchRealmValues.ELDRITCH_VARIANT_COUNT;
        for (int variant = 0; variant < count; variant++) {
            // A 4x3 floor grid keeps every cell inside the pad.
            final BlockPos rel = new BlockPos(variant % 4, 0, variant / 4);
            plant(helper, rel, variant);
            final BlockState placed = helper.getLevel().getBlockState(helper.absolutePos(rel));
            helper.assertTrue(placed.is(CatalogEldritchRealm.BLOCK_ELDRITCH.get())
                            && placed.getValue(BlockEldritch.VARIANT) == variant,
                    "variant " + variant + " did not plant at rel " + rel + ", got " + placed);
            helper.assertTrue(placed.getLightEmission() == ORIGINAL_LIGHT[variant],
                    "blockEldritch variant " + variant + " must emit the original's light "
                            + ORIGINAL_LIGHT[variant] + " (BlockEldritch.java:111-120), got "
                            + placed.getLightEmission());
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theColumnSelfLightsTheObelisksSampleCell(final GameTestHelper helper) {
        final ServerLevel level = helper.getLevel();
        // The faithful centre column: obelisk (meta 1) with the four obelisk
        // tops (meta 2) above it — the ring generator's j+3 .. j+7 shape.
        plant(helper, BlockPos.ZERO, EldritchRealmValues.ELDRITCH_OBELISK);
        for (int y = 1; y <= 4; y++) {
            plant(helper, new BlockPos(0, y, 0), EldritchRealmValues.ELDRITCH_OBELISK_TOP);
        }
        plant(helper, new BlockPos(2, 0, 2), EldritchRealmValues.ELDRITCH_CAP);
        // The light engine settles its propagation on the next server ticks
        // (setBlock marks the section; the queue drains on the tick), so the
        // reads run after two ticks.
        helper.runAfterDelay(2, () -> {
            // The obelisk's own cell carries its emission (the capstone/altar
            // BERs ride their own cell the same way).
            final BlockPos obeliskAbs = helper.absolutePos(BlockPos.ZERO);
            helper.assertTrue(level.getBrightness(LightLayer.BLOCK, obeliskAbs) == 8,
                    "the obelisk cell must hold its own light 8 — the original's meta-1 emission");
            // The obelisk BER's light sample: the cell five above the tile
            // (EldritchShellWorldArt.OBELISK_LIGHT_SAMPLE_Y), one neighbour off
            // the light-8 column top — 8 minus the propagation step is 7.
            final BlockPos sample = helper.absolutePos(new BlockPos(0, 5, 0));
            helper.assertTrue(level.getBrightness(LightLayer.BLOCK, sample) == 7,
                    "the cell five above the obelisk must receive 7 from the column top — the"
                            + " light the obelisk BER packs for the sides and both caps; the"
                            + " unwired port sat at 0 and rendered them black (t_0f4912d4)");
            // And the capstone cell (the ring pillars' meta 3) self-lights at 8.
            helper.assertTrue(level.getBrightness(
                            LightLayer.BLOCK, helper.absolutePos(new BlockPos(2, 0, 2))) == 8,
                    "the capstone cell must hold the original's meta-3 light 8 — the cap BER's"
                            + " shell rides the dispatcher's packedLight at this cell");
            helper.succeed();
        });
    }
}
