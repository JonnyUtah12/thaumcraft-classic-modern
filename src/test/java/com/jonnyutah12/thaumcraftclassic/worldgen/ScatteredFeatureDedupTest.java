package com.jonnyutah12.thaumcraftclassic.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

/**
 * Pins the scattered-feature dedup step (TC-M5-05c, the original's
 * {@code structureNode} map in ThaumcraftWorldGenerator.generateSurface:
 * 431-440): each feature centre gets exactly one node across the JVM; a chunk
 * overlapping only already-seen features contributes nothing (and its
 * wild-node roll proceeds).
 */
class ScatteredFeatureDedupTest {

    @Test
    void firstCentreWinsAndIsMarkedSeen() {
        final Set<BlockPos> seen = ConcurrentHashMap.newKeySet();
        final BlockPos a = new BlockPos(48, 70, 32);
        final BlockPos b = new BlockPos(112, 65, 96);
        assertEquals(a, AuraNodeChunkGen.firstUnseenCentre(List.of(a, b), seen));
        assertEquals(b, AuraNodeChunkGen.firstUnseenCentre(List.of(a, b), seen));
        assertNull(AuraNodeChunkGen.firstUnseenCentre(List.of(a, b), seen));
    }

    @Test
    void emptyCentresYieldNothing() {
        final Set<BlockPos> seen = ConcurrentHashMap.newKeySet();
        assertNull(AuraNodeChunkGen.firstUnseenCentre(List.of(), seen));
        assertTrue(seen.isEmpty());
    }
}
