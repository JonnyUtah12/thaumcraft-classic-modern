package com.jonnyutah12.thaumcraftclassic.render.art;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jonnyutah12.thaumcraftclassic.blocks.BlockCrystal;
import com.jonnyutah12.thaumcraftclassic.blocks.BlockCustomOreItem;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

/**
 * Pins {@link CrystalWorldArt} to {@code TileCrystalRenderer.java}: the seeded
 * 1+5 shard cluster (:70-105), its consumption order, the per-variant tints
 * (:73-77, :93-96), the shade band (:43), the lightmap override (:57-60) and
 * the orientation pivots (:20-39). These are the numbers the sibling card's
 * mutation-proof GameTests will mutate against; every range here is derived
 * from the reference formulas, not from the implementation's own output.
 */
class CrystalWorldArtTest {

    private static final BlockPos POS = new BlockPos(3, 4, 5);

    // ------------------------------------------------- cluster shape (:80-101)

    @Test
    void clusterIsOneMainPlusFiveSatellites() {
        assertEquals(CrystalWorldArt.SHARD_COUNT, CrystalWorldArt.shards(0, POS).size());
        assertEquals(6, CrystalWorldArt.shards(BlockCrystal.VARIANT_MIXED, POS).size());
    }

    @Test
    void clusterIsDeterministicPerSeed() {
        assertEquals(CrystalWorldArt.shards(2, POS), CrystalWorldArt.shards(2, POS));
    }

    @Test
    void clusterIsSeedSensitive() {
        // seed = variant + x + y*z (:80) — moving the tile re-seeds everything
        assertNotEquals(CrystalWorldArt.shards(2, POS), CrystalWorldArt.shards(2, POS.offset(1, 0, 0)));
        assertNotEquals(CrystalWorldArt.shards(2, POS), CrystalWorldArt.shards(3, POS));
    }

    @Test
    void mainShardScaleRangesFollowTheFormulas() {
        // (0.15 + r*0.075) * 1.1, (0.5 + r*0.1) * 1.1, (0.15 + r*0.05) * 1.1 (:56, :90)
        for (int variant = 0; variant <= BlockCrystal.VARIANT_MIXED; variant++) {
            for (int x = 0; x < 8; x++) {
                final CrystalWorldArt.Shard main = CrystalWorldArt.shards(variant, new BlockPos(x, 1, 1)).get(0);
                assertTrue(main.scaleX() >= 0.165F - 1e-6F && main.scaleX() <= 0.2475F + 1e-6F,
                        "main sx out of band: " + main.scaleX());
                assertTrue(main.scaleY() >= 0.55F - 1e-6F && main.scaleY() <= 0.66F + 1e-6F,
                        "main sy out of band: " + main.scaleY());
                assertTrue(main.scaleZ() >= 0.165F - 1e-6F && main.scaleZ() <= 0.22F + 1e-6F,
                        "main sz out of band: " + main.scaleZ());
            }
        }
    }

    @Test
    void satelliteScaleRangesFollowTheFormulas() {
        // same base ranges at 0.8 (:56, :100)
        for (int a = 1; a < 6; a++) {
            final CrystalWorldArt.Shard sat = CrystalWorldArt.shards(1, POS).get(a);
            assertTrue(sat.scaleX() >= 0.12F - 1e-6F && sat.scaleX() <= 0.18F + 1e-6F, "sat sx out of band: " + sat.scaleX());
            assertTrue(sat.scaleY() >= 0.4F - 1e-6F && sat.scaleY() <= 0.48F + 1e-6F, "sat sy out of band: " + sat.scaleY());
            assertTrue(sat.scaleZ() >= 0.12F - 1e-6F && sat.scaleZ() <= 0.16F + 1e-6F, "sat sz out of band: " + sat.scaleZ());
        }
    }

    @Test
    void mainAnglesStayWithinFiveDegrees() {
        // (rand.nextFloat() - rand.nextFloat()) * 5 (:86-87)
        for (int variant = 0; variant <= BlockCrystal.VARIANT_MIXED; variant++) {
            final CrystalWorldArt.Shard main = CrystalWorldArt.shards(variant, POS).get(0);
            assertTrue(Math.abs(main.yawDegrees()) <= 5.0F, "main yaw out of band: " + main.yawDegrees());
            assertTrue(Math.abs(main.pitchDegrees()) <= 5.0F, "main pitch out of band: " + main.pitchDegrees());
        }
    }

    @Test
    void satelliteAnglesFollowTheSeededFormulas() {
        // angle1 = rand.nextInt(36) + 72*a; angle2 = 15 + rand.nextInt(15) (:98-99)
        final List<CrystalWorldArt.Shard> shards = CrystalWorldArt.shards(0, POS);
        for (int a = 1; a < 6; a++) {
            final CrystalWorldArt.Shard sat = shards.get(a);
            assertTrue(sat.yawDegrees() >= 72 * a && sat.yawDegrees() <= 72 * a + 35,
                    "satellite " + a + " yaw out of band: " + sat.yawDegrees());
            assertTrue(sat.pitchDegrees() >= 15 && sat.pitchDegrees() <= 29,
                    "satellite " + a + " pitch out of band: " + sat.pitchDegrees());
        }
    }

    @Test
    void shadeSeedsStayInsideTheConsumedRanges() {
        // rand.nextInt(10) + rand.nextFloat() consumed per shard (:43)
        for (final CrystalWorldArt.Shard shard : CrystalWorldArt.shards(4, POS)) {
            assertTrue(shard.shadeSeedInt() >= 0 && shard.shadeSeedInt() <= 9);
            assertTrue(shard.shadeSeedFloat() >= 0.0F && shard.shadeSeedFloat() < 1.0F);
        }
    }

    // ------------------------------------------------- tints (:73-77, :93-96)

    @Test
    void mainTintIndexesColorsAtVariantPlusOne() {
        for (int variant = 0; variant <= 5; variant++) {
            assertEquals(BlockCustomOreItem.COLORS[variant + 1], CrystalWorldArt.mainTint(variant),
                    "main tint wrong for variant " + variant);
        }
        // the mixed variant's main shard keeps colors[5]
        assertEquals(BlockCustomOreItem.COLORS[5], CrystalWorldArt.mainTint(BlockCrystal.VARIANT_MIXED));
    }

    @Test
    void mixedSatellitesCycleColorsSkippingToSix() {
        // colors[a == 5 ? 6 : a] for a = 1..5 (:94-96)
        assertEquals(BlockCustomOreItem.COLORS[1], CrystalWorldArt.satelliteTint(BlockCrystal.VARIANT_MIXED, 1));
        assertEquals(BlockCustomOreItem.COLORS[2], CrystalWorldArt.satelliteTint(BlockCrystal.VARIANT_MIXED, 2));
        assertEquals(BlockCustomOreItem.COLORS[3], CrystalWorldArt.satelliteTint(BlockCrystal.VARIANT_MIXED, 3));
        assertEquals(BlockCustomOreItem.COLORS[4], CrystalWorldArt.satelliteTint(BlockCrystal.VARIANT_MIXED, 4));
        assertEquals(BlockCustomOreItem.COLORS[6], CrystalWorldArt.satelliteTint(BlockCrystal.VARIANT_MIXED, 5));
    }

    @Test
    void nonMixedSatellitesKeepTheMainTint() {
        for (int a = 1; a < 6; a++) {
            assertEquals(BlockCustomOreItem.COLORS[3], CrystalWorldArt.satelliteTint(2, a));
        }
    }

    // ------------------------------------------------- shade + lightmap (:43, :57-60)

    @Test
    void shadeStaysInsideTheBand() {
        for (long time = 0; time < 64; time += 7) {
            for (int seed = 0; seed < 10; seed++) {
                final float shade = CrystalWorldArt.shade(seed, seed / 10.0F, time);
                assertTrue(shade >= 0.85F - 1e-6F && shade <= 1.0F + 1e-6F,
                        "shade out of band at t=" + time + " seed=" + seed + ": " + shade);
            }
        }
    }

    @Test
    void lightChannelSpansTenToTwelve() {
        assertEquals(12, CrystalWorldArt.lightChannel(1.0F)); // (int)(210*1.0) * 15/255 = 12
        assertEquals(10, CrystalWorldArt.lightChannel(0.85F)); // (int)(210*0.85)=178 * 15/255 = 10
        for (float shade = 0.85F; shade <= 1.0F; shade += 0.01F) {
            final int channel = CrystalWorldArt.lightChannel(shade);
            assertTrue(channel >= 10 && channel <= 12, "channel out of band at shade " + shade + ": " + channel);
        }
    }

    // ------------------------------------------------- pivots (:20-39)

    @Test
    void placementsMatchTheReferenceVerbatim() {
        assertPlacement(Direction.DOWN, 0.5F, 1.3F, 0.5F, 180.0F, 0.0F, 0.0F);
        assertPlacement(Direction.UP, 0.5F, -0.3F, 0.5F, 0.0F, 0.0F, 0.0F);
        assertPlacement(Direction.NORTH, 0.5F, 0.5F, 1.3F, -90.0F, 0.0F, 0.0F);
        assertPlacement(Direction.SOUTH, 0.5F, 0.5F, -0.3F, 90.0F, 0.0F, 0.0F);
        assertPlacement(Direction.WEST, 1.3F, 0.5F, 0.5F, 0.0F, 0.0F, 90.0F);
        assertPlacement(Direction.EAST, -0.3F, 0.5F, 0.5F, 0.0F, 0.0F, -90.0F);
    }

    private static void assertPlacement(final Direction orientation, final float dx, final float dy, final float dz,
            final float rx, final float ry, final float rz) {
        final CrystalWorldArt.Placement placement = CrystalWorldArt.placement(orientation);
        assertEquals(dx, placement.dx(), 1e-6F, orientation + " dx");
        assertEquals(dy, placement.dy(), 1e-6F, orientation + " dy");
        assertEquals(dz, placement.dz(), 1e-6F, orientation + " dz");
        assertEquals(rx, placement.rotXDegrees(), 1e-6F, orientation + " rotX");
        assertEquals(ry, placement.rotYDegrees(), 1e-6F, orientation + " rotY");
        assertEquals(rz, placement.rotZDegrees(), 1e-6F, orientation + " rotZ");
    }

    // ------------------------------------------------- guard (:73-77, BlockCrystal.java:149)

    @Test
    void drawsClusterCoversVariantsZeroThroughMixed() {
        for (int variant = 0; variant <= BlockCrystal.VARIANT_MIXED; variant++) {
            assertTrue(CrystalWorldArt.drawsCluster(variant), "variant " + variant + " should draw");
        }
        assertFalse(CrystalWorldArt.drawsCluster(BlockCrystal.VARIANT_STRANGE));
        assertFalse(CrystalWorldArt.drawsCluster(-1));
    }
}