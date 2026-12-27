package com.jonnyutah12.thaumcraftclassic.gametest;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import com.jonnyutah12.thaumcraftclassic.blocks.BlockEldritch;
import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityEldritchGuardian;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogEldritchGuardian;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogEldritchRealm;
import com.jonnyutah12.thaumcraftclassic.tiles.TileEldritchObelisk;
import com.jonnyutah12.thaumcraftclassic.world.outerlands.EldritchRealmValues;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * t_8b84dcbf: the Eldritch Obelisk's buff pair — the original's
 * {@code TileEldritchObelisk.func_145845_h} (reference
 * {@code thaumcraft/thaumcraft/common/tiles/TileEldritchObelisk.java:34-51}).
 *
 * <p><b>SRG decode</b> ({@code reference/mcp-mappings/fields_1.7.10_mcp_stable_11.csv}):
 * {@code Potion.field_76420_g} is {@code damageBoost} (CSV line 3644) and
 * {@code Potion.field_76428_l} is {@code regeneration} (CSV line 3651). The
 * original buffs every {@code IEldritchMob} {@code EntityLivingBase} within
 * 6.0 that does <b>not</b> already carry regeneration: Strength + regeneration,
 * each {@code new PotionEffect(id, 40, 0, true)} — 40 ticks, amplifier 0,
 * ambient ({@code :41-44}). An earlier decode on this lane read the two fields
 * as slowness and weakness and the port shipped that debuff pair; this class
 * is the regression pin against the mis-decode.</p>
 *
 * <ol>
 *   <li>{@link #obeliskAppliesTheOriginalBuffPairToEldritchMobs} — a guardian
 *       (an {@code IEldritchMob}) two cells from a planted obelisk receives
 *       both buffs with the exact amplifier/duration/ambient triple, and the
 *       mis-decoded slowness/weakness pair is absent.</li>
 *   <li>{@link #obeliskSkipsMobsThatAlreadyCarryRegeneration} — the original's
 *       gate {@code !hasEffect(regeneration)} at {@code :41} skips the whole
 *       pair for a mob that already regenerates.</li>
 *   <li>{@link #obeliskLeavesNonEldritchEntitiesAlone} — a plain zombie inside
 *       the 6-cell box receives nothing and never enters the census.</li>
 * </ol>
 */
@GameTestHolder(ThaumcraftClassic.MOD_ID)
@PrefixGameTestTemplate(false)
public final class EldritchObeliskGameTest {

    private EldritchObeliskGameTest() {
    }

    /** The original's literals: {@code new PotionEffect(id, 40, 0, true)} at :43-44. */
    private static final int EFFECT_TICKS = 40;
    private static final int EFFECT_AMPLIFIER = 0;

    /**
     * Plant the obelisk (blockEldritch variant 1) on the pad corner and return
     * its tile. The plant cell is claimed — cleared and DE-ENTITIED — first:
     * the mod's own deferred chunk generation stamps eldritch-ring structures
     * into pad cells (docs/testing.md#deferred-chunkgen-stamps-pad-cells) and
     * {@code setBlock} over a standing block entity KEEPS that entity, so the
     * claim runs before the plant (the {@code claimCastCells} shape of
     * {@link EldritchRealmGameTest}).
     */
    private static TileEldritchObelisk plantObelisk(final GameTestHelper helper) {
        final ServerLevel level = helper.getLevel();
        final BlockPos abs = helper.absolutePos(BlockPos.ZERO);
        final BlockState standing = level.getBlockState(abs);
        if (!standing.is(Blocks.STRUCTURE_BLOCK) && (!standing.isAir() || level.getBlockEntity(abs) != null)) {
            ThaumcraftClassic.LOGGER.info("[t_8b84dcbf] obelisk plant cell held {} ({}) — cleared"
                            + " before planting", standing, level.getBlockEntity(abs));
        }
        helper.setBlock(BlockPos.ZERO, Blocks.AIR);
        level.removeBlockEntity(abs);
        final BlockState obelisk = CatalogEldritchRealm.BLOCK_ELDRITCH.get().defaultBlockState()
                .setValue(BlockEldritch.VARIANT, EldritchRealmValues.ELDRITCH_OBELISK);
        helper.setBlock(BlockPos.ZERO, obelisk);
        final BlockEntity tile = level.getBlockEntity(abs);
        helper.assertTrue(tile instanceof TileEldritchObelisk,
                "blockEldritch variant 1 must host a TileEldritchObelisk at rel (0,0,0) (abs "
                        + abs + "), got " + tile + " under state " + level.getBlockState(abs));
        return (TileEldritchObelisk) tile;
    }

    /**
     * The family's fixture shape (EldritchMobGameTest.spawn): pad-relative
     * placement, persistence immunity, and the harness chunk claim so the
     * obelisk's census — answered from the visible store — sees the mob even
     * in a grid slot whose pad corner sits at x mod 16 = 15
     * (docs/testing.md#mob-tick-claim-covers-mob-chunk).
     */
    private static <T extends Mob> T fixture(final GameTestHelper helper, final T mob,
                                             final int dx, final int dz) {
        final ServerLevel level = helper.getLevel();
        final BlockPos at = helper.absolutePos(BlockPos.ZERO).offset(dx, 1, dz);
        mob.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0.0F, 0.0F);
        mob.setNoGravity(true);
        mob.setPersistenceRequired();
        mob.clearFire();
        MobChunkClaim.claimMobChunk(level, mob);
        level.addFreshEntity(mob);
        return mob;
    }

    private static EntityEldritchGuardian guardian(final GameTestHelper helper,
                                                  final int dx, final int dz) {
        final ServerLevel level = helper.getLevel();
        final Entity spawned = CatalogEldritchGuardian.ELDRITCH_GUARDIAN.get().create(level);
        helper.assertTrue(spawned instanceof EntityEldritchGuardian,
                "thaumcraft:eldritchguardian did not create an EntityEldritchGuardian but " + spawned);
        return fixture(helper, (EntityEldritchGuardian) spawned, dx, dz);
    }

    /** Exact amp/duration/ambient pin for one buff — the original's literals. */
    private static void assertBuff(final GameTestHelper helper, final LivingEntity mob,
                                   final Holder<MobEffect> effect, final String name) {
        final MobEffectInstance instance = mob.getEffect(effect);
        helper.assertTrue(instance != null,
                name + " missing on the buffed IEldritchMob — the obelisk applies the"
                        + " SRG-decoded pair damageBoost + regeneration (TileEldritchObelisk.java:43-44)");
        helper.assertTrue(instance.getAmplifier() == EFFECT_AMPLIFIER,
                name + " amplifier must be the original's " + EFFECT_AMPLIFIER + ", got "
                        + instance.getAmplifier());
        helper.assertTrue(instance.getDuration() == EFFECT_TICKS,
                name + " duration must be the original's " + EFFECT_TICKS + " ticks, got "
                        + instance.getDuration());
        helper.assertTrue(instance.isAmbient(),
                name + " must carry the original's ambient flag — new PotionEffect(id, 40, 0, true)");
    }

    @GameTest(template = "empty")
    public static void obeliskAppliesTheOriginalBuffPairToEldritchMobs(final GameTestHelper helper) {
        final TileEldritchObelisk tile = plantObelisk(helper);
        final EntityEldritchGuardian guardian = guardian(helper, 2, 0);
        // The gate is "does not already carry regeneration" — start clean.
        guardian.removeAllEffects();
        helper.assertTrue(tile.eldritchMobsInRange().contains(guardian),
                "the obelisk's 6-cell census missed the guardian standing 2 cells away — "
                        + "the original's EntityUtils.getEntitiesInRange(..., 6.0) covers it");
        // counter starts at 0, so the first serverTick is a firing tick.
        tile.serverTick();
        assertBuff(helper, guardian, MobEffects.DAMAGE_BOOST, "damageBoost (Strength)");
        assertBuff(helper, guardian, MobEffects.REGENERATION, "regeneration");
        helper.assertTrue(guardian.getEffect(MobEffects.MOVEMENT_SLOWDOWN) == null
                        && guardian.getEffect(MobEffects.WEAKNESS) == null,
                "the obelisk applied the mis-decoded debuff pair (slowness/weakness) — the"
                        + " MCP decode says field_76420_g=damageBoost and field_76428_l=regeneration");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void obeliskSkipsMobsThatAlreadyCarryRegeneration(final GameTestHelper helper) {
        final TileEldritchObelisk tile = plantObelisk(helper);
        final EntityEldritchGuardian guardian = guardian(helper, 2, 0);
        // The original's gate at :41 — !hasEffect(Potion.field_76428_l =
        // regeneration): a mob that already regenerates is skipped ENTIRELY,
        // neither effect of the pair lands.
        guardian.removeAllEffects();
        guardian.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 0));
        tile.serverTick();
        helper.assertTrue(guardian.getEffect(MobEffects.DAMAGE_BOOST) == null,
                "the obelisk buffed a mob that already carried regeneration — the original's"
                        + " gate at :41 skips the whole pair");
        helper.assertTrue(guardian.getEffect(MobEffects.WEAKNESS) == null,
                "the mis-decoded weakness must never ride the obelisk");
        final MobEffectInstance regen = guardian.getEffect(MobEffects.REGENERATION);
        helper.assertTrue(regen != null && regen.getDuration() == 200,
                "the pre-existing regeneration must survive untouched, got "
                        + (regen == null ? "none" : regen.getDuration() + " ticks"));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void obeliskLeavesNonEldritchEntitiesAlone(final GameTestHelper helper) {
        final TileEldritchObelisk tile = plantObelisk(helper);
        final ServerLevel level = helper.getLevel();
        final Zombie zombie = EntityType.ZOMBIE.create(level);
        helper.assertTrue(zombie != null, "the fixture zombie could not be created");
        fixture(helper, zombie, -2, 0);
        tile.serverTick();
        helper.assertTrue(zombie.getEffect(MobEffects.DAMAGE_BOOST) == null
                        && zombie.getEffect(MobEffects.REGENERATION) == null,
                "a plain zombie inside the obelisk's 6-cell box received a buff — the"
                        + " original's census is IEldritchMob-filtered, never players or plain mobs");
        helper.assertTrue(tile.eldritchMobsInRange().stream().noneMatch(entrants -> entrants == zombie),
                "the census must filter non-eldritch living entities out");
        helper.succeed();
    }
}
