package com.jonnyutah12.thaumcraftclassic.gametest;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import com.jonnyutah12.thaumcraftclassic.blocks.BlockCosmeticSolid;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogDecorativeBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * TC-M4-fu (t_cce98bb5): the Paving Stone of Travel contact effect — the
 * original's {@code BlockCosmeticSolid.func_149724_b} ({@code onEntityWalk},
 * reference {@code BlockCosmeticSolid.java:222-232}).
 *
 * <p><b>SRG decode</b> ({@code reference/mcp-mappings/fields_1.7.10_mcp_stable_11.csv}):
 * the original's {@code Potion.field_76424_c} is {@code moveSpeed} and
 * {@code Potion.field_76430_j} is {@code jump}; {@code field_76415_H} is the
 * potion {@code id}. So meta 2 grants <b>Speed II for 40 ticks</b>
 * ({@code amplifier 1}) and <b>Jump Boost I for 40 ticks</b>
 * ({@code amplifier 0}) — the literals the original passes verbatim at
 * {@code :230-231}. The original's nausea potion is {@code Potion.field_76431_k}
 * ({@code confusion}); the paving stone never references it. The client branch
 * is the original's {@code Thaumcraft.proxy.blockSparkle(world, x, y, z,
 * 32768, 5)} ({@code :227}) — a dedicated game-test server is never client-side
 * (D-005), so the sparkle plan itself is pinned at unit level by
 * {@code PavingSparkleCountTest} (TC-M7-01-r7).</p>
 *
 * <ol>
 *   <li>{@link #pavingOfTravelGrantsSpeedAndJumpOnTouch} — driving the real
 *       {@code stepOn} hook with a {@code Zombie} and a mock {@code Player}
 *       (the original's gate is {@code EntityLivingBase}, which covers both):
 *       both effects land with the exact amplifier/duration pair.</li>
 *   <li>{@link #otherCosmeticVariantsGrantNoContactEffect} — the gate is
 *       meta-2-only: every other variant of the family grants nothing.</li>
 *   <li>{@link #walkingThePavingStoneFiresTheStepHook} — the world path:
 *       {@code Entity#move} calls {@code block.stepOn} when the entity is
 *       {@code onGround} ({@code Entity.java:686}), so a zombie standing on
 *       the placed paving stone receives the effects without any probe
 *       driving the hook by hand.</li>
 *   <li>{@link #explosionResistanceMatchesTheOriginalMetaGroups} and
 *       {@link #pavingAndAncientStoneSuppressCreatureSpawning} — the two
 *       per-meta neighbour rules from the same original file
 *       ({@code getExplosionResistance :201-212}, {@code canCreatureSpawn
 *       :152-155}), pinned on the live registry instance.</li>
 * </ol>
 */
@GameTestHolder(ThaumcraftClassic.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PavingStoneOfTravelGameTest {

    private PavingStoneOfTravelGameTest() {
    }

    /** The original's literals: {@code new PotionEffect(moveSpeed.id, 40, 1)}
     *  and {@code new PotionEffect(jump.id, 40, 0)} (BlockCosmeticSolid.java:230-231). */
    private static final int SPEED_DURATION = 40;
    private static final int SPEED_AMPLIFIER = 1;
    private static final int JUMP_DURATION = 40;
    private static final int JUMP_AMPLIFIER = 0;

    private static BlockState pavingState(final int variant) {
        return CatalogDecorativeBlocks.BLOCK_COSMETIC_SOLID.get()
                .defaultBlockState()
                .setValue(BlockCosmeticSolid.VARIANT, variant);
    }

    /** Place the variant and drive the block's {@code stepOn} exactly the way
     *  {@code Entity#move} does when an entity walks onto it. */
    private static void driveStepOn(final GameTestHelper helper, final int variant,
                                    final LivingEntity entity) {
        final Block block = CatalogDecorativeBlocks.BLOCK_COSMETIC_SOLID.get();
        final BlockPos pos = new BlockPos(1, 1, 1);
        final BlockState state = pavingState(variant);
        helper.setBlock(pos, state);
        helper.assertBlockPresent(block, pos);
        block.stepOn(helper.getLevel(), pos, state, entity);
    }

    private static void assertTravelEffects(final GameTestHelper helper,
                                            final LivingEntity entity, final String who) {
        final MobEffectInstance speed = entity.getEffect(MobEffects.MOVEMENT_SPEED);
        final MobEffectInstance jump = entity.getEffect(MobEffects.JUMP);
        helper.assertTrue(speed != null,
                who + " stepping on the paving stone of travel got no Speed effect");
        helper.assertTrue(jump != null,
                who + " stepping on the paving stone of travel got no Jump Boost effect");
        helper.assertTrue(speed.getAmplifier() == SPEED_AMPLIFIER,
                "Speed amplifier must be the original's " + SPEED_AMPLIFIER
                        + " (Speed II), got " + speed.getAmplifier());
        helper.assertTrue(speed.getDuration() == SPEED_DURATION,
                "Speed duration must be the original's " + SPEED_DURATION + " ticks, got "
                        + speed.getDuration());
        helper.assertTrue(jump.getAmplifier() == JUMP_AMPLIFIER,
                "Jump Boost amplifier must be the original's " + JUMP_AMPLIFIER
                        + " (Jump I), got " + jump.getAmplifier());
        helper.assertTrue(jump.getDuration() == JUMP_DURATION,
                "Jump Boost duration must be the original's " + JUMP_DURATION
                        + " ticks, got " + jump.getDuration());
    }

    @GameTest(template = "empty")
    public static void pavingOfTravelGrantsSpeedAndJumpOnTouch(final GameTestHelper helper) {
        final ServerLevel level = (ServerLevel) helper.getLevel();
        final Zombie zombie = EntityType.ZOMBIE.create(level);
        helper.assertTrue(zombie != null, "the fixture zombie could not be created");
        driveStepOn(helper, BlockCosmeticSolid.VARIANT_PAVING_TRAVEL, zombie);
        assertTravelEffects(helper, zombie, "a zombie");

        // The original's gate is EntityLivingBase — a player qualifies too.
        final Player player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        driveStepOn(helper, BlockCosmeticSolid.VARIANT_PAVING_TRAVEL, player);
        assertTravelEffects(helper, player, "a player");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void otherCosmeticVariantsGrantNoContactEffect(final GameTestHelper helper) {
        final ServerLevel level = (ServerLevel) helper.getLevel();
        for (int variant = 0; variant <= 15; variant++) {
            if (variant == BlockCosmeticSolid.VARIANT_PAVING_TRAVEL) {
                continue;
            }
            final Zombie zombie = EntityType.ZOMBIE.create(level);
            driveStepOn(helper, variant, zombie);
            helper.assertTrue(
                    zombie.getEffect(MobEffects.MOVEMENT_SPEED) == null
                            && zombie.getEffect(MobEffects.JUMP) == null,
                    "variant " + variant + " must not grant the paving-of-travel effects");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void walkingThePavingStoneFiresTheStepHook(final GameTestHelper helper) {
        final ServerLevel level = (ServerLevel) helper.getLevel();
        // The vouched column is the structure block's own (x, z) — see
        // ZombieMobGameTest.MOB_CELL; the paving stone is the floor cell of
        // that column and the zombie stands on top of it.
        helper.setBlock(new BlockPos(0, 1, 0),
                pavingState(BlockCosmeticSolid.VARIANT_PAVING_TRAVEL));
        final Zombie zombie = EntityType.ZOMBIE.create(level);
        helper.assertTrue(zombie != null, "the fixture zombie could not be created");
        final BlockPos stand = helper.absolutePos(new BlockPos(0, 2, 0));
        zombie.moveTo(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, 0.0F, 0.0F);
        level.addFreshEntity(zombie);
        helper.succeedWhen(() -> {
            zombie.clearFire(); // the pad's fire hazard is fixture noise, not the effect
            helper.assertTrue(zombie.getEffect(MobEffects.MOVEMENT_SPEED) != null
                            && zombie.getEffect(MobEffects.JUMP) != null,
                    "the zombie standing on the placed paving stone never received the"
                            + " travel effects through the real Entity#move -> stepOn path");
        });
    }

    /**
     * The neighbour rule 1 — original {@code getExplosionResistance}
     * ({@code BlockCosmeticSolid.java:201-212}): {@code md <= 1 || md == 8}
     * (obsidian totem / tile / charged totem) → {@code 999.0F}; metas 4/6/7
     * (thaumium block / arcane stone / arcane bricks) → {@code 20.0F}; every
     * other meta falls through to the base resistance the port carries as
     * {@code strength(2.0F, 10.0F)} → {@code 10.0F}. (The original's
     * defensive {@code block != this → 20.0F} arm is meaningless on 1.21.1,
     * where the hook receives the block's own state.)
     *
     * <p>These rules are pinned here, not in {@code src/test}, because 1.21.1
     * {@code Block#<init>} takes an intrusive BLOCK-registry holder — a Block
     * cannot be constructed after the registry freezes, which it already is
     * when the unit-test JVM has booted the game classes. The live registry
     * instance is the honest seam.</p>
     */
    @GameTest(template = "empty")
    public static void explosionResistanceMatchesTheOriginalMetaGroups(final GameTestHelper helper) {
        final Block block = CatalogDecorativeBlocks.BLOCK_COSMETIC_SOLID.get();
        final ServerLevel level = (ServerLevel) helper.getLevel();
        final BlockPos pos = new BlockPos(1, 1, 1);
        for (int meta = 0; meta <= 15; meta++) {
            final float expected;
            if (meta <= 1 || meta == 8) {
                expected = 999.0F;
            } else if (meta == 4 || meta == 6 || meta == 7) {
                expected = 20.0F;
            } else {
                expected = 10.0F; // the base resistance from strength(2.0F, 10.0F)
            }
            final BlockState state = pavingState(meta);
            helper.setBlock(pos, state);
            // The port's override and NeoForge's default never dereference the
            // explosion argument, so null is the honest fixture here.
            final float actual = block.getExplosionResistance(state, level, pos, null);
            helper.assertTrue(actual == expected,
                    "meta " + meta + " explosion resistance must be " + expected + ", got " + actual);
        }
        helper.succeed();
    }

    /**
     * The neighbour rule 2 — original {@code canCreatureSpawn}
     * ({@code BlockCosmeticSolid.java:152-155}): metas 2/3/13 (paving of
     * travel, paving of warding, ancient stone 2) refuse creature spawns;
     * every other meta defers to vanilla. The port expresses the rule as the
     * {@code Properties.isValidSpawn} predicate (1.21.1 has no block-level
     * spawn hook), so the pin reads the predicate through the state.
     */
    @GameTest(template = "empty")
    public static void pavingAndAncientStoneSuppressCreatureSpawning(final GameTestHelper helper) {
        final ServerLevel level = (ServerLevel) helper.getLevel();
        final BlockPos pos = new BlockPos(1, 1, 1);
        for (int meta = 0; meta <= 15; meta++) {
            final boolean maySpawn = meta != 2 && meta != 3 && meta != 13;
            final BlockState state = pavingState(meta);
            helper.setBlock(pos, state);
            final boolean actual = state.isValidSpawn(level, pos, EntityType.ZOMBIE);
            helper.assertTrue(actual == maySpawn,
                    "meta " + meta + (maySpawn ? " must allow" : " must refuse")
                            + " creature spawning, predicate read " + actual);
        }
        helper.succeed();
    }
}
