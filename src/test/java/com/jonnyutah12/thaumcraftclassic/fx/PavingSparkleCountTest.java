package com.jonnyutah12.thaumcraftclassic.fx;

import com.jonnyutah12.thaumcraftclassic.client.fx.FxParticleCounts;
import com.jonnyutah12.thaumcraftclassic.client.fx.TcFxPlans;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * TC-M7-01-r7 (t_b53c8766): the paving stone of travel passes an explicit
 * count of 5 to {@code blockSparkle} (BlockCosmeticSolid.java:227), not the
 * packet's default 7 — the plan overload honours the caller's count through
 * the particle-setting gate.
 */
class PavingSparkleCountTest {

    @Test
    void explicitCountFlowsThroughTheParticleGate() {
        final BlockPos pos = new BlockPos(10, 64, 10);
        // ALL doubles the caller's count (particleCount: all → base * 2).
        assertEquals(10, TcFxPlans.blockSparkle(pos, 32768, 5,
                RandomSource.create(42L), FxParticleCounts.SETTING_ALL).size());
        // DECREASED takes the caller's count verbatim.
        assertEquals(5, TcFxPlans.blockSparkle(pos, 32768, 5,
                RandomSource.create(42L), FxParticleCounts.SETTING_DECREASED).size());
        // MINIMAL gates the whole burst away.
        assertEquals(0, TcFxPlans.blockSparkle(pos, 32768, 5,
                RandomSource.create(42L), FxParticleCounts.SETTING_MINIMAL).size());
    }

    @Test
    void defaultOverloadStillPassesSeven() {
        assertEquals(14, TcFxPlans.blockSparkle(new BlockPos(0, 0, 0), 32768,
                RandomSource.create(1L), FxParticleCounts.SETTING_ALL).size());
    }
}
