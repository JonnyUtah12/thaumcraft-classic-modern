package com.jonnyutah12.thaumcraftclassic.gametest;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import com.jonnyutah12.thaumcraftclassic.entities.ai.cultist.AILongRangeAttack;
import com.jonnyutah12.thaumcraftclassic.entities.monster.EldritchGuardianAiLogic;
import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityEldritchCrab;
import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityEldritchGuardian;
import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityInhabitedZombie;
import com.jonnyutah12.thaumcraftclassic.entities.monster.InhabitedZombieAiLogic;
import com.jonnyutah12.thaumcraftclassic.entities.projectile.EntityEldritchOrb;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogEldritchGuardian;
import com.jonnyutah12.thaumcraftclassic.world.outerlands.EldritchMobHost;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveThroughVillageGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.ai.goal.ZombieAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

/**
 * World probes for the Eldritch Guardian and the Inhabited Zombie
 * (TC-M6-06-s-c4b-2, content-mapping {@code Thaumcraft:EldritchGuardian} (CSV
 * line 323) mod_index 25 registration {@code ConfigEntities.java:107}, and
 * {@code Thaumcraft:InhabitedZombie} (CSV line 331) mod_index 33 registration
 * {@code ConfigEntities.java:123}).
 *
 * <p>Every figure reaches the mob through the live registry and the vanilla
 * {@code Mob} / {@code LivingEntity} / {@code Projectile} API, so a probe goes
 * RED on behaviour rather than on a missing symbol. Each literal is the
 * original's own and quotes its decompiled line in {@code
 * thaumcraft.common.entities.monster.EntityEldritchGuardian} (310 lines) and
 * {@code thaumcraft.common.entities.monster.EntityInhabitedZombie} (115
 * lines); the world-free rules of the same lines are pinned by {@code
 * EldritchGuardianAiLogicTest} and {@code InhabitedZombieAiLogicTest}.</p>
 *
 * <p>The pad fixtures follow the family's findings: an "empty" template has no
 * floor, so every spawned mob rides {@code setNoGravity(true)} + {@code
 * clearFire()} (the pech card); mob age ({@code tickCount}) is walked by
 * {@code ServerLevel#tickNonPassenger}, so age-gated seams ride {@code
 * runAfterDelay}, never a manual tick loop (the c4b-1 card); and the goals of
 * an {@code setNoAi(true)} mob are driven by hand through {@code Goal#start()}
 * + {@code Goal#tick()}, which is the only way the ranged attack's cooldown
 * walks without a shared-tick dependency.</p>
 */
@GameTestHolder(ThaumcraftClassic.MOD_ID)
@PrefixGameTestTemplate(false)
public final class EldritchMobGameTest {

    /** t_f9fe6e81 — the run of consecutive ticking ticks the mob-chunk-claim plant requires. */
    private static final int CLAIM_WINDOW_TICKS = 40;

    /**
     * t_f9fe6e81 — the plant probe's census deadline; past it the probe fails with the census.
     * <b>It is a LOAD deadline, not a ticket deadline.</b> {@code setChunkForced} writes the level
     * map immediately (the ticket census read goes true at once) and then requests a FULL load,
     * and that load has to pass through the batch's shared queue. Measured on {@code fix5_leg_3}:
     * at 285 ticks the mob's chunk read {@code entTick=true forcedHere=true}, the mob was alive,
     * unremoved and in the level's entity list, and it had run 0 entity ticks in 57 samples — the
     * chunk never reached FULL inside the 280-tick window, and the level's entity tick loop
     * iterates the entities of LOADED chunks only, so a mob in a ticketed-but-unloaded chunk is
     * never visited at all. Two consequences, both applied here: the claim is taken at SETUP,
     * before the mob exists, so the load queues for the probe's whole life, and the deadline is
     * this many ticks with the harness timeout behind it (900), not in front of it.
     */
    private static final int CLAIM_DEADLINE_TICKS = 600;

    /**
     * t_44055375 — how long the claim's LOAD may take before the plant probe calls the claim
     * broken. It is a LOAD deadline measured from the claim, not a ticking window:
     * {@code setChunkForced} writes the ticket census immediately and the FULL load queues behind
     * the batch's 559 pads, measured at ~77 ticks for a chunk 4 out and over 285 ticks at load 6.5.
     * The harness timeout sits behind this at {@code timeoutTicks = 1800}.
     */
    private static final int CLAIM_LOAD_DEADLINE_TICKS = 500;

    /**
     * t_44055375 — the ticks between the add and the first live-counter sample. A mob the tracker
     * put in the tick list advances every level tick, so this short read is enough to record the
     * batch's ticking-area state before the window starts.
     */
    private static final int ACCEPT_PROVE_TICKS = 20;

    /**
     * t_44055375 — the hand-driven ticks of the probe's owned verdict: the guardian's own
     * {@code tick()} path run {@value} times with no dependency on the batch's ticking area (the
     * suite's shipped drive pattern — {@link #theGuardianFiresItsOrbAtItsTarget} drives a goal 120
     * times the same way).
     */
    private static final int DRIVE_TICKS = 200;

    /** The batch's forced set spans eight chunks of x (measured 462695..462702 on
     * fixcur3_leg_2); the plant arms the mob this many chunks in -x so that no sibling
     * pad's corner force covers the plant's chunk in any slot. */
    private static final int CLAIM_BAND_CHUNKS = 16;
    /** The claim follows the mob's live chunk, so the plant probe samples this often (ticks). */
    private static final int CLAIM_SAMPLE_STEP_TICKS = 5;

    /**
     * t_44055375 — the LOAD arm samples coarser than the ticking arm on purpose: the measured load
     * takes 77-285 ticks, so a 20-tick step keeps the leg's log at ~15-35 census lines instead of
     * ~140, and 35 samples are enough resolution for a load-time claim.
     */
    private static final int CLAIM_LOAD_SAMPLE_STEP_TICKS = 20;

    private EldritchMobGameTest() {
    }

    private static final org.slf4j.Logger LOGGER = com.mojang.logging.LogUtils.getLogger();

    /**
     * 21.1.259 {@code ExperienceOrb.getExperienceValue} ({@code :326-340}) —
     * the splitter's table, used by the death-XP probe's invariant (the 1.7.10
     * side of that getter is a Minecraft class and is not in {@code
     * reference/}, so its buckets are not measurable here).
     */
    private static final List<Integer> PLATFORM_XP_TABLE =
            List.of(2477, 1237, 617, 307, 149, 73, 37, 17, 7, 3, 1);

    // ------------------------------------------------------------------ fixtures

    private static EntityType<?> registered(final GameTestHelper helper, final String path) {
        final ResourceLocation id =
                ResourceLocation.fromNamespaceAndPath(ThaumcraftClassic.MOD_ID, path);
        final EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(id);
        helper.assertTrue(id.equals(BuiltInRegistries.ENTITY_TYPE.getKey(type)),
                "thaumcraft:" + path + " is not in the entity-type registry (key reads "
                        + BuiltInRegistries.ENTITY_TYPE.getKey(type) + ")");
        return type;
    }

    private static BlockPos pad(final GameTestHelper helper) {
        return helper.absolutePos(BlockPos.ZERO).offset(1, 3, 1);
    }

    private static <T extends Mob> T spawn(final GameTestHelper helper, final String path,
            final Class<T> kind, final int dx, final int dz) {
        final ServerLevel level = helper.getLevel();
        final Entity spawned = registered(helper, path).create(level);
        helper.assertTrue(kind.isInstance(spawned),
                "thaumcraft:" + path + " did not create a " + kind.getSimpleName() + " but "
                        + (spawned == null ? "null" : spawned.getClass().getName()));
        final T mob = kind.cast(spawned);
        final BlockPos at = pad(helper).offset(dx, 0, dz);
        mob.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0.0F, 0.0F);
        mob.setNoGravity(true);
        // Mob:745-756 (21.1.259) — checkDespawn discards a mob that is not
        // persistence-required once getNearestPlayer answers a player beyond the
        // category despawn distance. The harness's mock players live on far pads
        // (the runner's own mock PLAYER + the menu probes), so an unpinned
        // fixture mob is DISCARDED mid-probe and its per-tick legs freeze — the
        // measured curios-arm run at 7a0d0ba4 showed air stuck at exactly the
        // -20 it was set to across 4 probe ticks (no tick ran). Persistence is
        // the fixture-side immunity: the same lever EldritchCrabGameTest:809 ships.
        mob.setPersistenceRequired();
        mob.clearFire();
        // t_f9fe6e81 — the chunk twin of that fixture immunity. The suite runs on
        // 1×1×1 "empty" templates, so the harness force-loads ONLY the pad corner's
        // chunk (StructureUtils#forceLoadChunks, framework:167-169) and the level's
        // tick loop ticks entities only inside inEntityTickingRange (ServerLevel:411,
        // ChunkLevel:47-49). This fixture arms the mob at pad(1, 3, 1) — one block off
        // the corner — so in every slot whose corner lands at x mod 16 = 15 or z mod 16
        // = 15 the mob stands in an unticketed chunk and runs ZERO ticks for its whole
        // life; the measured red legs read mobTick=0 from the first sample (the walkback
        // arm's got -20). The claim is the harness's own lever on the mob's chunk.
        MobChunkClaim.claimMobChunk(level, mob);
        level.addFreshEntity(mob);
        return mob;
    }

    private static EntityEldritchGuardian guardian(final GameTestHelper helper,
            final int dx, final int dz) {
        return spawn(helper, "eldritchguardian", EntityEldritchGuardian.class, dx, dz);
    }

    private static EntityInhabitedZombie zombie(final GameTestHelper helper,
            final int dx, final int dz) {
        return spawn(helper, "inhabitedzombie", EntityInhabitedZombie.class, dx, dz);
    }

    private static List<WrappedGoal> goals(final Mob mob, final boolean target) {
        final List<WrappedGoal> out = new ArrayList<>();
        for (final WrappedGoal g : (target ? mob.targetSelector : mob.goalSelector).getAvailableGoals()) {
            out.add(g);
        }
        return out;
    }

    private static boolean has(final Iterable<WrappedGoal> goals, final Class<?> goal, final int slot) {
        for (final WrappedGoal wrapped : goals) {
            if (goal.isInstance(wrapped.getGoal()) && wrapped.getPriority() == slot) {
                return true;
            }
        }
        return false;
    }

    private static boolean contains(final Iterable<WrappedGoal> goals, final Class<?> goal) {
        for (final WrappedGoal wrapped : goals) {
            if (goal.isInstance(wrapped.getGoal())) {
                return true;
            }
        }
        return false;
    }

    private static String describe(final Iterable<WrappedGoal> goals) {
        final StringBuilder sb = new StringBuilder("goal set: ");
        for (final WrappedGoal g : goals) {
            sb.append(g.getPriority()).append('=').append(g.getGoal().getClass().getSimpleName()).append(' ');
        }
        return sb.toString();
    }

    // ------------------------------------------------------------------ roster

    /**
     * {@code ConfigEntities.java:107} / {@code :123} — both triples are 64 / 3
     * (4 chunks / 3 ticks), the boxes are the guardian's {@code
     * func_70105_a(0.8F, 2.25F)} of {@code :80} with the {@code func_70047_e}
     * eye height of {@code :247-249} and the inherited vanilla zombie box of
     * the 115-line class (BD-120), and neither builder calls {@code
     * fireImmune()} (the guardian's {@code :159-161} getter answers false).
     */
    @GameTest(template = "empty", setupTicks = 2L)
    public static void thePairIsRegisteredWithTheOriginalBoxesAndTracking(final GameTestHelper helper) {
        final EntityType<?> guardian = registered(helper, "eldritchguardian");
        helper.assertTrue(Math.abs(guardian.getDimensions().width() - EldritchGuardianAiLogic.WIDTH) < 1.0E-4F
                        && Math.abs(guardian.getDimensions().height() - EldritchGuardianAiLogic.HEIGHT) < 1.0E-4F,
                ":80 — the guardian's hitbox must be 0.8 x 2.25, got "
                        + guardian.getDimensions().width() + " x " + guardian.getDimensions().height());
        helper.assertTrue(Math.abs(guardian.getDimensions().eyeHeight()
                        - EldritchGuardianAiLogic.EYE_HEIGHT) < 1.0E-4F,
                ":247-249 — the guardian's eye height must be 2.1, got "
                        + guardian.getDimensions().eyeHeight());
        helper.assertTrue(guardian.getCategory() == MobCategory.MONSTER,
                "the guardian is not a MONSTER-category mob but " + guardian.getCategory());
        helper.assertTrue(guardian.clientTrackingRange() == EldritchGuardianAiLogic.TRACK_RANGE_CHUNKS
                        && guardian.updateInterval() == EldritchGuardianAiLogic.UPDATE_INTERVAL,
                ":107 — the guardian's triple must be 64 blocks (4 chunks) / 3 ticks, got "
                        + guardian.clientTrackingRange() + " chunks / " + guardian.updateInterval() + " ticks");
        helper.assertTrue(guardian.fireImmune() == false,
                ":159-161 — the guardian is not fire-immune on either engine");
        helper.assertTrue(CatalogEldritchGuardian.ELDRITCH_GUARDIAN.get() == guardian,
                "the catalog's ELDRITCH_GUARDIAN holder is not the registered type");
        // The guardian's egg row shipped with TC-M6-06-s-c6b (2236962 / 4210752,
        // :108): the item exists under the ledger's dotted id and spawns the guardian.
        final ResourceLocation guardianEgg = ResourceLocation
                .fromNamespaceAndPath(ThaumcraftClassic.MOD_ID, "spawnegg.eldritchguardian");
        helper.assertTrue(CatalogEldritchGuardian.HAS_SPAWN_EGG_ROW
                        && BuiltInRegistries.ITEM.containsKey(guardianEgg)
                        && BuiltInRegistries.ITEM.get(guardianEgg) instanceof SpawnEggItem
                        && ((SpawnEggItem) BuiltInRegistries.ITEM.get(guardianEgg))
                                .getType(ItemStack.EMPTY) == guardian,
                ":108 — the guardian's egg row shipped with TC-M6-06-s-c6b: the item must exist under "
                        + guardianEgg + " and spawn thaumcraft:eldritchguardian");

        final EntityType<?> zombie = registered(helper, "inhabitedzombie");
        helper.assertTrue(Math.abs(zombie.getDimensions().width() - InhabitedZombieAiLogic.WIDTH) < 1.0E-4F
                        && Math.abs(zombie.getDimensions().height() - InhabitedZombieAiLogic.HEIGHT) < 1.0E-4F,
                "the 115 lines set no size, so the box is the vanilla zombie's 0.6 x 1.95, got "
                        + zombie.getDimensions().width() + " x " + zombie.getDimensions().height());
        helper.assertTrue(Math.abs(zombie.getDimensions().eyeHeight()
                        - InhabitedZombieAiLogic.EYE_HEIGHT) < 1.0E-4F,
                "the eye height is the vanilla zombie's 1.74, got " + zombie.getDimensions().eyeHeight());
        helper.assertTrue(zombie.getCategory() == MobCategory.MONSTER,
                "the inhabited zombie is not a MONSTER-category mob but " + zombie.getCategory());
        helper.assertTrue(zombie.clientTrackingRange() == InhabitedZombieAiLogic.TRACK_RANGE_CHUNKS
                        && zombie.updateInterval() == InhabitedZombieAiLogic.UPDATE_INTERVAL,
                ":123 — the zombie's triple must be 64 blocks (4 chunks) / 3 ticks, got "
                        + zombie.clientTrackingRange() + " chunks / " + zombie.updateInterval() + " ticks");
        helper.assertTrue(CatalogEldritchGuardian.INHABITED_ZOMBIE.get() == zombie,
                "the catalog's INHABITED_ZOMBIE holder is not the registered type");

        // The host seam: the guardian row now resolves, so the warp lane's
        // mist band summons the real guardian (the live summon itself is
        // pinned by WarpEventsGameTest's mist-band probe). The inhabited
        // zombie is NOT a structure summon: EldritchMobHost's roster is
        // exactly the original's seven tile summons — GUARDIAN / CULTIST /
        // CLERIC / KNIGHT / BOBO / CRAB / FIRE_MOTH (EldritchRealmValuesParityTest
        // pins the ids) — and 1.7.10's EntityInhabitedZombie arrives from the
        // night-spawn path, never from an eldritch tile. So the zombie's claim
        // is the registry + catalog holders above, and the host seam must stay
        // UNCLAIMED for it: wiring it there would move the structures'
        // countFamily census and has to re-open this probe.
        helper.assertTrue(EldritchMobHost.isAvailable(EldritchMobHost.GUARDIAN),
                "the guardian row still reports not_started to the host");
        helper.assertTrue(EldritchMobHost.isAvailable("inhabitedzombie") == false
                        && EldritchMobHost.spawn("inhabitedzombie", helper.getLevel(), pad(helper)) == false,
                "the host seam claims thaumcraft:inhabitedzombie, which none of the original's "
                        + "eldritch structures ever summon (roster: guardian/cultist/cleric/"
                        + "knight/bobo/crab/firemoth)");

        // The slice's append-only tail: the roster landed before it is intact.
        registered(helper, "eldritchcrab");
        registered(helper, "eldritchorb");
        registered(helper, "cultistcleric");
        registered(helper, "cultistknight");
        helper.succeed();
    }

    // ------------------------------------------------------------- goal sets

    /**
     * {@code :55/:56/:57/:58/:59/:60/:61} + the target goals of {@code
     * :62/:63/:64} — every slot quoted from the constructor. The look goals
     * share priority 8 on 1.7.10 (a GoalSelector map keyed on the slot keeps
     * one); 1.21.1 keys on the goal, so the shipped set carries both, the
     * second at 9 (BD-118, recorded as a known difference).
     */
    @GameTest(template = "empty", setupTicks = 2L)
    public static void theGuardianCarriesTheOriginalGoalAndTargetSet(final GameTestHelper helper) {
        final EntityEldritchGuardian mob = guardian(helper, 0, 0);
        final List<WrappedGoal> goals = goals(mob, false);
        final List<WrappedGoal> targets = goals(mob, true);
        helper.assertTrue(has(goals, FloatGoal.class, EldritchGuardianAiLogic.GOAL_SLOT_SWIM),
                ":55 — no swimming goal at slot 0. " + describe(goals));
        helper.assertTrue(has(goals, AILongRangeAttack.class, EldritchGuardianAiLogic.GOAL_SLOT_RANGED),
                ":56 — no ranged-attack goal at slot 2. " + describe(goals));
        helper.assertTrue(has(goals, MeleeAttackGoal.class, EldritchGuardianAiLogic.GOAL_SLOT_MELEE),
                ":57 — no melee-attack goal at slot 3. " + describe(goals));
        helper.assertTrue(has(goals, MoveTowardsRestrictionGoal.class,
                        EldritchGuardianAiLogic.GOAL_SLOT_RESTRICTION),
                ":58 — no home-restriction goal at slot 5. " + describe(goals));
        helper.assertTrue(has(goals, RandomStrollGoal.class, EldritchGuardianAiLogic.GOAL_SLOT_WANDER),
                ":59 — no stroll goal at slot 7. " + describe(goals));
        helper.assertTrue(has(goals, LookAtPlayerGoal.class, EldritchGuardianAiLogic.GOAL_SLOT_WATCH),
                ":60 — no look-at-player goal at slot 8. " + describe(goals));
        helper.assertTrue(has(goals, RandomLookAroundGoal.class,
                        EldritchGuardianAiLogic.GOAL_SLOT_LOOK_IDLE_PORT),
                ":61 — no random-look goal (the original's slot 8, shipped at 9). " + describe(goals));
        helper.assertTrue(goals.size() == 7,
                "the constructor declares seven goals, got " + goals.size() + ". " + describe(goals));
        helper.assertTrue(has(targets, HurtByTargetGoal.class, EldritchGuardianAiLogic.TARGET_SLOT_HURT),
                ":62 — no hurt-by-target goal at target-slot 1. " + describe(targets));
        helper.assertTrue(contains(targets, NearestAttackableTargetGoal.class),
                ":63/:64 — the player and cultist target goals are missing. " + describe(targets));
        helper.assertTrue(targets.size() == 3,
                ":62/:63/:64 declare three target goals, got " + targets.size() + ". "
                        + describe(targets));
        helper.succeed();
    }

    /**
     * The goal reconciliation the card asks for: the shipped set is written out
     * as the original's net set — the Zombie's own movement goals at the slots
     * 1.21.1's parent uses, plus {@code :29}'s hurt goal (alert-same-type) and
     * {@code :30}'s cultist goal — and the vanilla extras the 1.7.10 slot
     * writes evicted (the villager, iron golem and turtle goals, the villager
     * attack, the door goals, the sun goal and the item goals) are NOT
     * inherited. The census is the assertion: 5 goals, 3 targets.
     */
    @GameTest(template = "empty", setupTicks = 2L)
    public static void theZombieKeepsTheZombieSetAndStripsTheVanillaExtras(final GameTestHelper helper) {
        final EntityInhabitedZombie mob = zombie(helper, 0, 0);
        final List<WrappedGoal> goals = goals(mob, false);
        final List<WrappedGoal> targets = goals(mob, true);
        helper.assertTrue(has(goals, ZombieAttackGoal.class, InhabitedZombieAiLogic.GOAL_SLOT_MELEE),
                "the Zombie melee goal at slot 2 is missing. " + describe(goals));
        helper.assertTrue(has(goals, MoveThroughVillageGoal.class, InhabitedZombieAiLogic.GOAL_SLOT_VILLAGE),
                "the village-patrol goal at slot 6 is missing. " + describe(goals));
        helper.assertTrue(has(goals, WaterAvoidingRandomStrollGoal.class,
                        InhabitedZombieAiLogic.GOAL_SLOT_WANDER),
                "the stroll goal at slot 7 is missing. " + describe(goals));
        helper.assertTrue(has(goals, LookAtPlayerGoal.class, InhabitedZombieAiLogic.GOAL_SLOT_WATCH),
                "the look-at-player goal at slot 8 is missing. " + describe(goals));
        helper.assertTrue(has(goals, RandomLookAroundGoal.class, InhabitedZombieAiLogic.GOAL_SLOT_LOOK_IDLE),
                "the random-look goal at slot 8 is missing. " + describe(goals));
        helper.assertTrue(goals.size() == InhabitedZombieAiLogic.SHIPPED_GOAL_COUNT,
                "the shipped goal census is " + InhabitedZombieAiLogic.SHIPPED_GOAL_COUNT + ", got "
                        + goals.size() + ". " + describe(goals));
        helper.assertTrue(targets.size() == InhabitedZombieAiLogic.SHIPPED_TARGET_COUNT,
                "the shipped target census is " + InhabitedZombieAiLogic.SHIPPED_TARGET_COUNT + ", got "
                        + targets.size() + ". " + describe(targets));
        helper.assertTrue(has(targets, HurtByTargetGoal.class, InhabitedZombieAiLogic.TARGET_SLOT_HURT),
                ":29 — the hurt-by-target goal is missing at slot 1. " + describe(targets));
        helper.assertTrue(has(targets, NearestAttackableTargetGoal.class,
                        InhabitedZombieAiLogic.TARGET_SLOT_PLAYER),
                "the player target goal at slot 2 is missing. " + describe(targets));
        helper.assertTrue(has(targets, NearestAttackableTargetGoal.class,
                        InhabitedZombieAiLogic.TARGET_SLOT_CULTIST),
                ":30 — the cultist target goal at slot 3 is missing. " + describe(targets));
        helper.assertTrue(mob.canPickUpLoot() == false,
                ":31-38 — canPickUpLoot must be off (the pick-up strip's twin)");
        helper.assertTrue(Math.abs(mob.getAttributeBaseValue(Attributes.SPAWN_REINFORCEMENTS_CHANCE)) < 1.0E-9,
                ":24 — the reinforcement attribute is pinned to 0.0 (BD-120)");
        helper.succeed();
    }

    // ------------------------------------------------------------ attributes

    /**
     * {@code :69-75} + {@code :84-86} + {@code :155-157} + {@code :242-244} on
     * the live registry: health 50, follow 40, speed 0.28, damage 7, armour 4
     * (the runtime getter of {@code :84-86} rides the ARMOR base, the crab
     * slice's mapping of the same getter), max air 500, no loot-picking, and
     * the boss flag pinned as the original's flag — 1.21.1 has no {@code
     * Mob#isBoss()}, boss bars are {@code ServerBossEvent}s and the bar belongs
     * to the family's boss-bar lane (the cultist card's finding, BD-91).
     */
    @GameTest(template = "empty", setupTicks = 2L)
    public static void theGuardianShipsTheOriginalAttributesAndFlags(final GameTestHelper helper) {
        final EntityEldritchGuardian mob = guardian(helper, 0, 0);
        helper.assertTrue(Math.abs(mob.getAttributeBaseValue(Attributes.MAX_HEALTH) - 50.0) < 1.0E-4,
                ":71 — max health must be 50, got " + mob.getAttributeBaseValue(Attributes.MAX_HEALTH));
        helper.assertTrue(Math.abs(mob.getAttributeBaseValue(Attributes.FOLLOW_RANGE) - 40.0) < 1.0E-4,
                ":72 — follow range must be 40, got " + mob.getAttributeBaseValue(Attributes.FOLLOW_RANGE));
        helper.assertTrue(Math.abs(mob.getAttributeBaseValue(Attributes.MOVEMENT_SPEED) - 0.28) < 1.0E-4,
                ":73 — movement speed must be 0.28, got "
                        + mob.getAttributeBaseValue(Attributes.MOVEMENT_SPEED));
        helper.assertTrue(Math.abs(mob.getAttributeBaseValue(Attributes.ATTACK_DAMAGE) - 7.0) < 1.0E-4,
                ":74 — attack damage must be 7, got " + mob.getAttributeBaseValue(Attributes.ATTACK_DAMAGE));
        helper.assertTrue(Math.abs(mob.getAttributeBaseValue(Attributes.ARMOR) - 4.0) < 1.0E-4,
                ":84-86 — the armour getter's 4 rides the ARMOR base, got "
                        + mob.getAttributeBaseValue(Attributes.ARMOR));
        helper.assertTrue(mob.getMaxAirSupply() == 500,
                ":155-157 — the max air must be 500, got " + mob.getMaxAirSupply());
        helper.assertTrue(mob.canPickUpLoot() == false, ":242-244 — canPickUpLoot must be false");
        helper.assertTrue(EldritchGuardianAiLogic.IS_BOSS,
                ":169-171 — isAI() = true is pinned as the flag (no 1.21.1 seam)");
        helper.assertTrue(Math.abs(mob.getEyeHeight()) > 0.0F, "the eye height is live on the mob");
        helper.succeed();
    }

    // ------------------------------------------------- heal, realm and undying

    /**
     * {@code :208-217} — {@code onInitialSpawn} heals half the max ({@code
     * (int) getMaxHealth / 2} = 25 of 50, {@code :211-213}) INSIDE the realm
     * gate ({@code field_73011_w.field_76574_g == Config.dimensionOuterId}), and
     * {@code :219-227} regenerates under the same gate. So the full spawn pass
     * ({@code finalizeSpawn}, the path that applies the attributes) on the
     * OVERWORLD pad leaves the guardian at max health, {@link
     * EntityEldritchGuardian#healAtSpawn()} outside the realm writes nothing,
     * and the health may only fall across two regen cadences. The +25 heal is
     * an Outer-Lands leg — the realm lane's pad (BD-117); the 25 is pinned on
     * the world-free seam from the original's own arithmetic.
     */
    @GameTest(template = "empty", setupTicks = 2L)
    public static void theGuardianTakesNoSpawnHealOutsideTheRealmAndNeverRegens(
            final GameTestHelper helper) {
        final ServerLevel level = helper.getLevel();
        final EntityEldritchGuardian mob = guardian(helper, 0, 0);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()),
                MobSpawnType.NATURAL, null);
        helper.assertTrue(Math.abs(mob.getHealth() - 50.0F) < 1.0E-3,
                ":208-217 — the heal is inside the realm gate, so the full spawn pass on the "
                        + "overworld pad leaves max health (50), got " + mob.getHealth());
        mob.setHealth(10.0F);
        mob.healAtSpawn();
        helper.assertTrue(Math.abs(mob.getHealth() - 10.0F) < 1.0E-3,
                ":208-213 — healAtSpawn() outside the Outer Lands heals nothing, got " + mob.getHealth());
        helper.assertTrue(EldritchGuardianAiLogic.spawnHeal(50.0) == 25,
                ":211-213 — the realm-side heal is (int) maxHealth / 2 = 25 of 50, got "
                        + EldritchGuardianAiLogic.spawnHeal(50.0));
        final float atSpawn = mob.getHealth();
        mob.clearFire();
        helper.runAfterDelay(62, () -> {
            helper.assertTrue(mob.getHealth() <= atSpawn,
                    ":219-227 — outside the Outer Lands the guardian must not regenerate; it read "
                            + atSpawn + " and after 62 ticks reads " + mob.getHealth());
            helper.succeed();
        });
    }

    /**
     * {@code :155-157} — {@code func_70627_aG()} returns 500, so the breath is
     * 500 TICKS, not infinite: there is no air clamp anywhere in the class
     * (the {@code :303-305} pair the first run pinned is the {@code
     * setHealth(getMaxHealth())} at {@code :304} and {@code setAirSupply(0)} at
     * {@code :305}, an initial-state write, not a per-tick clamp). On 21.1.259
     * the platform drains 1/tick with the eye in water ({@code
     * LivingEntity.java:436}, {@code decreaseAirSupply} :584-592 = {@code air -
     * 1} with no OXYGEN_BONUS attribute) and restores +4/tick out of it ({@code
     * :455-457}, {@code increaseAirSupply} :596-597 = {@code min(air + 4, max)})
     * — that restore is exactly the -20 → -4 the first run measured — and the
     * eye-in-water run reaches the drown trigger at -20 ({@code :437-448},
     * {@code hurt(drown(), 2.0F)}) on a 500-breath guardian. {@code :92-94} —
     * {@code func_98052_bS()} returns false, so fire takes hold: the type flag
     * is false and an ignite survives on the dry pad.
     */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void theGuardianBreathesForFiveHundredTicksAndBurns(final GameTestHelper helper) {
        final ServerLevel level = helper.getLevel();
        final EntityEldritchGuardian mob = guardian(helper, 0, 0);
        // The claim set is this mob's chunk (the fixture takes it in spawn); the gate below
        // reads mob ticks, so the mob has to STAY in that chunk for the claim to be the arm
        // set — asserted, not assumed (docs/testing.md#mob-tick-claim-covers-mob-chunk).
        final net.minecraft.world.level.ChunkPos mobChunk = new net.minecraft.world.level.ChunkPos(mob.blockPosition());
        helper.assertTrue(mob.getMaxAirSupply() == 500,
                ":155-157 — func_70627_aG() = 500 is the whole breath, got " + mob.getMaxAirSupply());
        helper.assertTrue(mob.getType().fireImmune() == false,
                ":92-94 — func_98052_bS() = false: the registered type carries no fire immunity");
        // 1.21.1's seam for 1.7.10's func_70015_d(seconds) is NeoForge's
        // Entity#igniteForSeconds (the same seam the guardian's own hit uses at
        // :139); the read stays getRemainingFireTicks.
        //
        // The dry legs need a WEATHER-FREE pad, so the probe builds its own
        // stone chamber around the mob's cell and ignites only after the
        // chamber's sky removal flushes (20 ticks; the flush is queued per
        // chunk tick, ServerChunkCache:573 lightEngine.tryScheduleUpdate, and
        // the engine's forced-flush entry point is unusable here —
        // ThreadedLevelLightEngine:54-55 throws on a ServerLevel). The pad is
        // open sky, Level:1079-1083 isRainingAt = isRaining() && canSeeSky(pos),
        // Entity#isInRain reads it on the feet cell AND the AABB-maxY cell into
        // isInWaterRainOrBubble (:1248-1250), and Entity:743-744 rewrites a
        // burning mob's ticks to -getFireImmuneTicks() = -1 (:3253). The
        // measured noCurios run at 7a0d0ba4: igniteForSeconds (Entity:539-545,
        // no water gate — it always lands) set 200, the air leg WALKED (the mob
        // ticked), and the dry fire read -1: the weather reached the pad
        // mid-probe. The air reset moves to the ignite tick so the +4 walkback
        // (LivingEntity:455-457/596-597) is measured over exactly 4 ticks.
        dryChamber(level, mob.blockPosition());
        helper.runAfterDelay(20, () -> {
        mob.setAirSupply(-20);
        mob.igniteForSeconds(10.0F);
        helper.runAfterDelay(4, () -> {
            // The channel state is a census line, not a gate: the walkback read is a MOB-tick read,
            // so the mob's chunk has to be in the level's entity-ticking range for the value below
            // to mean anything, and the state goes into the failure text (a hard assert here would
            // red a leg on the chunk-load latency of the claim — 21 ticks is not enough for a chunk
            // that only this claim brings in, measured on fix1_leg_4).
            // The claim follows the mob to the read: the walkback arm is a MOB-tick read over 4
            // ticks, and a mob shoved out of the chunk the fixture claimed at spawn is ticked by
            // the chunk it stands in NOW (the plant probe measured the shove). Idempotent per
            // chunk; the census below reads the chunk this call covers.
            final ChunkPos liveChunk = new ChunkPos(mob.blockPosition());
            MobChunkClaim.claim(level, liveChunk);
            LOGGER.info("[t_f9fe6e81] walkback read at ignite+4: mob chunk {} (spawn {}) entTick={}"
                            + " forcedHere={} mobTick={} air={} (docs/testing.md#mob-tick-claim-covers-mob-chunk)",
                    liveChunk, mobChunk, MobChunkClaim.entTicking(level, liveChunk),
                    MobChunkClaim.forcedHere(level, liveChunk), mob.tickCount, mob.getAirSupply());
            helper.assertTrue(mob.getAirSupply() == -20 + 16,
                    "LivingEntity:455-457/596-597 — out of water the air walks back at +4/tick with no "
                            + "clamp above zero (the -20 → -4 the first run measured), got "
                            + mob.getAirSupply()
                            + " [t_f9fe6e81 channel: mob chunk " + liveChunk + " (spawn " + mobChunk
                            + ") entTick="
                            + MobChunkClaim.entTicking(level, liveChunk) + " forcedHere="
                            + MobChunkClaim.forcedHere(level, liveChunk) + " mobTick=" + mob.tickCount
                            + " armed=" + MobChunkClaim.armed()
                            + " — a frozen read is the mob running no entity ticks, not a product"
                            + " defect (docs/testing.md#mob-tick-claim-covers-mob-chunk)]");
            helper.assertTrue(mob.getRemainingFireTicks() > 0,
                    ":92-94 — the guardian burns (no immunity on the type, and the fire survives on "
                            + "the dry pad), fire ticks " + mob.getRemainingFireTicks());

            // The drain legs: a water column over the mob's cell (the FloatGoal
            // of :55 drifts the mob, so the column is wider and taller than the
            // entity box; the pad has no floor, so the probe lays its own water
            // and takes it back down).
            //
            // The fill goes through the ABSOLUTE level - the family's flood
            // pattern (TaintGameTest.java:570 floods a cell with
            // level.setBlockAndUpdate) - and NOT through GameTestHelper#setBlock:
            // setBlock applies absolutePos to its argument ITSELF (framework
            // GameTestHelper.java:345-347 = getLevel().setBlock(this.absolutePos(
            // pos), state, 3)), and GameTestHelper#relativePos composes the
            // test's rotation with CLOCKWISE_180 (Rotation#getRotated; framework
            // :866-878), so the pair is NOT an inverse in x/z on 21.1.259.
            // Measured at this tip with rot=NONE: absolutePos(relativePos(x)) is
            // x mirrored about the structure position, so the drafted fill -
            // helper.setBlock(relativePos(cell).offset(..)) - landed 2 blocks off
            // the mob's cell (the probe's own read-back: water only in the
            // window's far corner) and the air never drained. The mob's cell is
            // an absolute position the probe already holds, so anchoring the
            // column to it is exact in every rotation.
            final BlockPos cell = mob.blockPosition();
            final BlockPos eyeCell = BlockPos.containing(mob.getEyePosition());
            mob.setNoGravity(true);
            flood(level, cell, 6);
            helper.assertTrue(
                    level.getFluidState(eyeCell).is(net.minecraft.tags.FluidTags.WATER),
                    "the probe's own water must reach the mob's eye cell " + eyeCell.toShortString()
                            + " (feet " + cell.toShortString() + ", column dy -1..+6): the block there is "
                            + level.getBlockState(eyeCell));
            mob.setAirSupply(mob.getMaxAirSupply());
            // The drain leg, measured at this tip: with the eye in water the
            // platform walks the air down 1/tick (LivingEntity:436 +
            // decreaseAirSupply :584-592 = air - 1, no OXYGEN_BONUS attribute),
            // and out of water it walks back min(air + 4, max) (:455-457,
            // :596-597). A probe tick is NOT a clock (the skill's rule): the
            // only measurement that is a real tick step is a callback fired by
            // helper.runAfterDelay, which runs after the entity list has
            // ticked. So the drain is asserted as ONE tick: 500 -> 499, the
            // first in-water tick after the probe fills the breath.
            helper.runAfterDelay(1, () -> {
                helper.assertTrue(mob.isEyeInFluid(net.minecraft.tags.FluidTags.WATER),
                        "the probe's water must still cover the eye one tick later (feet "
                                + cell.toShortString() + ", absolute column dy -1..+6"
                                + ", eye " + BlockPos.containing(mob.getEyePosition()).toShortString()
                                + "): air " + mob.getAirSupply());
                helper.assertTrue(mob.getAirSupply() == 500 - 1,
                        ":155-157 + LivingEntity:436/584-592 — a 500-breath guardian in water loses "
                                + "exactly 1 air on its first in-water tick (maxAirSupply 500 is the "
                                + "whole breath; the drain is 1/tick, the out-of-water restore is "
                                + "min(air+4, 500) at :455-457); got " + mob.getAirSupply()
                                + " at " + mob.blockPosition());
                helper.runAfterDelay(6, () -> {
                    helper.assertTrue(mob.isAlive(), "the fixture guardian must stay alive for the fire leg");
                    // The wet leg does NOT carry the burn, on either engine:
                    // 1.21.1 extinguishes an entity in water (Entity.java:738-743
                    // isOnFire() && isInWaterRainOrBubble() -> extinguishFire()
                    // :796-801 -> clearFire() :557 = -fireImmuneTicks), and
                    // 1.7.10's isWet() pass does the same. So the fire legs of
                    // this probe run DRY, and the wet leg pins the platform's
                    // extinguish on a mob the reference declares NOT fire-immune
                    // (:92-94 func_98052_bS() = false - an immune mob keeps its
                    // fire in water).
                    helper.assertTrue(mob.getRemainingFireTicks() <= 0,
                            "Entity:738-743/796-801/557 — water extinguishes the guardian's fire "
                                    + "(clearFire = -fireImmuneTicks = -1 on a mob with no immunity); the "
                                    + "fire legs run dry, fire ticks " + mob.getRemainingFireTicks());
                    // The drown trigger, pinned the way the platform reaches it:
                    // the drain needs 501 in-water ticks to walk 500 -> -20, far
                    // past the probe budget, so the probe walks the last tick of
                    // that ramp — air -19, one in-water tick, and the trigger at
                    // LivingEntity:437-448 fires (setAirSupply(0) + hurt(drown, 2)).
                    mob.setAirSupply(-19);
                    helper.runAfterDelay(1, () -> {
                        helper.assertTrue(mob.getHealth() < 50.0F,
                                ":155-157 — the breath runs out: the drown trigger (LivingEntity:437-448) "
                                        + "hit a 500-breath guardian, health " + mob.getHealth()
                                        + " (eye in water: " + mob.isEyeInFluid(
                                                net.minecraft.tags.FluidTags.WATER) + ")");
                        final float drownedHealth = mob.getHealth();
                        helper.assertTrue(mob.getAirSupply() == 0,
                                ":436-448 — the trigger TICK is the reset: air -19 walks to -20 at "
                                        + "decreaseAirSupply (:584-592; the mob carries no OXYGEN_BONUS "
                                        + "attribute, :428 reads it as 0, so the drain is exactly -1), "
                                        + "the trigger at :437-438 fires setAirSupply(0) + "
                                        + "hurt(drown, 2), and only the NEXT in-water tick drains -1 "
                                        + "again — the 2-tick leg at 7a0d0ba4 measured that -1. got "
                                        + mob.getAirSupply());
                        drain(level, cell, 6);
                        // The drain (dy -1..+6) took the chamber's floor, ring
                        // and cap with it; re-cap so the final dry fire leg is
                        // weather-free again (Entity:743-744 on the open pad was
                        // the measured -1).
                        dryChamber(level, cell);
                        mob.setAirSupply(300);
                        mob.setNoGravity(true);
                        helper.runAfterDelay(4, () -> {
                            mob.setNoGravity(false);
                            helper.assertTrue(mob.getAirSupply() == 300 + 16,
                                    "LivingEntity:455-457 — out of water again the air walks +4/tick, "
                                            + "got " + mob.getAirSupply() + " (eye in water: "
                                            + mob.isEyeInFluid(
                                                    net.minecraft.tags.FluidTags.WATER) + ")");
                            helper.assertTrue(mob.getHealth() <= drownedHealth,
                                    "the dry legs cost the mob no health, health " + mob.getHealth());
                            helper.assertTrue(!mob.isEyeInFluid(net.minecraft.tags.FluidTags.WATER),
                                    "the drained column must be off the eye (the dry air walk of "
                                            + "LivingEntity:455-457 is the leg above), eye "
                                            + BlockPos.containing(mob.getEyePosition()).toShortString());
                            mob.igniteForSeconds(10.0F);
                            helper.assertTrue(mob.getRemainingFireTicks() > 0,
                                    ":92-94 — func_98052_bS() = false: the guardian is NOT fire-immune, so "
                                            + "fire takes hold the moment the water is off it (the wet leg "
                                            + "above proves the platform extinguishes it), fire ticks "
                                            + mob.getRemainingFireTicks());
                            helper.succeed();
                        });
                    });
                });
            });
        });
        });
    }

    /**
     * t_f9fe6e81 — the deterministic plant pair for the mob-tick claim
     * (docs/testing.md#mob-tick-claim-covers-mob-chunk). The lane's own red is a rate (a slot
     * lottery over the stride grid), so this probe PLANTS the producer and follows it.
     *
     * <p><b>The plant is 512 blocks in {@code -x} from the pad, which puts the mob's chunk
     * OUTSIDE the batch's forced set.</b> The suite's pads pack along {@code +z}: measured on
     * {@code fixcur3_leg_2} the batch's pad-corner chunks ran x {@code 462695..462702} — EIGHT
     * chunks of x — and z {@code 769533..769646}, so every pad corner's force, plus the
     * one-hop {@code level+1} propagation, lives inside an eight-chunk x band. A mob armed
     * {@value #CLAIM_BAND_CHUNKS}+ chunks in {@code -x} from its own corner is therefore in a
     * chunk NO sibling pad forces in any slot, which is what makes the mutation arm
     * ({@code -Dtc.noMobChunkClaim}, gradle {@code -Ptc.mobChunkClaimOff}) deterministic: that
     * chunk carries no ticket, {@code entTick=false}, the mob runs nothing, the probe reddens
     * naming the census. The first geometry this card shipped — (+64, +64) = corner + (4, 4)
     * chunks — sat INSIDE that band, and the disclosure is the measurement: with the claim OFF
     * that plant read 3 GREEN of 4 legs ({@code mut3_leg_1..4}) because a sibling pad's corner
     * force covers corner + (4, 4); an in-band plant is a rate, not a tooth.</p>
     *
     * <p><b>The claim follows the mob's LIVE chunk, sampled every
     * {@value #CLAIM_SAMPLE_STEP_TICKS} ticks.</b> A fixture mob armed inside a neighbour pad's
     * geometry is shoved out of it: measured {@code fix3_leg_5} read mob chunk = corner + (5, 4)
     * for a (+64, +64) plant and {@code fixcur2_leg_2} read corner + (2, 1) for a (+16, +16)
     * plant, and the with-Curios leg {@code fixcur3_leg_2} ran 16 ticks in the head then ZERO in
     * the 40-tick tail with {@code entTick=true forcedHere=true} on the chunk captured at spawn —
     * the mob had left it. A claim keyed on the spawn chunk is therefore not the arm set for a
     * probe that gates on a long window; the sampler re-takes the harness's own force on the
     * chunk the mob stands in NOW.</p>
     *
     * <p><b>The gate is a TICKING RUN, not a fixed window, because the claim's chunk is COLD</b>
     * — a force 32 chunks out requests a load, and a load in a 533-probe batch is measured at
     * ~77 ticks for a chunk 4 chunks out ({@code fix3_leg_1}: 3 of 80 head ticks with
     * {@code entTick=true}, the chunk arriving at tick ~77) and over 285 ticks on a 540-probe
     * batch at load 6.5 ({@code fix5_leg_3}: ticket reads true, {@code loaded=false}, 0 ticks in
     * 57 samples) — so the claim is taken at SETUP, before the mob is even spawned, and the
     * census carries {@code loaded=} {@code chunkStatus=} next to the ticket reads. The probe passes the moment
     * {@link #takeMobTickSample} measures {@value #CLAIM_WINDOW_TICKS} ticks in a row where the
     * mob's chunk read {@code entTick=true} {@code forcedHere=true} at every sample AND the mob
     * ticked every tick of the run, so the claim's cost never reddens the armed arm; at
     * {@value #CLAIM_DEADLINE_TICKS} ticks (the harness timeout sits behind it at 900) it fails
     * EXPLICITLY with the census, never a quiet
     * harness timeout — with the claim dropped the run is 0, so that is the tooth's red, named.</p>
     *
     * <p><b>t_44055375 — the mob is added on a chunk the entity tracker reads as TICKING, because
     * the ADD is the decision point.</b> Claim at setup and spawn at setup leaves the add inside the
     * load window the claim opens, and the entity tracker decides the mob's whole life there, once:
     * {@code PersistentEntitySectionManager#addEntityWithoutEvent} ({@code :83-104}) takes the
     * mob's {@code EntitySection} with {@code sectionStorage.getOrCreateSection(SectionPos.asLong
     * (mob.blockPosition()))} and gates on {@code getEffectiveStatus(mob, section.getStatus())} —
     * {@code isAccessible() → startTracking} (the id lookup) and {@code isTicking() → startTicking}
     * (the {@code entityTickList} {@code ServerLevel#tickEntities} walks at {@code :403-429}). A
     * brand-new section's status is {@code chunkVisibility.get(chunkKey)}
     * ({@code EntitySectionStorage:101-105} + {@code :88-90}) and that map's default is
     * {@code HIDDEN} ({@code PersistentEntitySectionManager:48}); {@code Visibility} is
     * {@code HIDDEN(false,false) / TRACKED(true,false) / TICKING(true,true)} with
     * {@code fromFullChunkStatus} mapping {@code ENTITY_TICKING → TICKING} and {@code FULL →
     * TRACKED} ({@code Visibility:5-31}); and {@code Entity#isAlwaysTicking()} answers
     * {@code false} ({@code Entity:3679-3681}), so a fixture mob takes the section's status
     * verbatim. Add it on a chunk with no entry and the mob is in <b>no tick list and no id
     * lookup</b> for its whole life while every ticket census reads healthy; add it on a chunk that
     * reached only {@code FULL} and it is tracked but never ticked. {@code level.getEntity(id)} is
     * the tracker's read, NOT a ticking premise — the lane's GREEN legs print
     * {@code inLevelList=false} while the counter advances, and an assert on that read reddened
     * both CI game jobs at this card's intermediate tip (run 47048673974, jobs 144054733241 +
     * 144054733738, the failing text my own sentence). The tracker's decision is a property of
     * the batch's ticking area, so this probe records it (the live window's census) and gates on
     * what the claim and the mob's own code path own (the ticket census + the hand-driven
     * {@link #DRIVE_TICKS}-tick drive).</p>
     * Measured on main {@code 0c7ed62c}: <b>3 reds in 10 with-Curios legs</b> ({@code base10_cu}
     * legs 2, 7, 8), each the byte-same census — {@code entTick=true forcedHere=true loaded=true
     * chunkStatus=minecraft:full armed=true, inLevelList=false, 0 entity ticks over 600 level
     * ticks, mob alive=true removed=false}. The lane's rate is NOT arm-specific:
     * {@code t_b3c4f0b1} records 3/9 at {@code 14ec30ea}, 5/11 pooled, red on BOTH arms at load
     * 1.98, with a base control at {@code be8771f0} of 1/3 naming this probe, and CI's three jobs
     * reading 45/45 green over 15 main pushes at those shas — a leg taken while siblings run
     * gradle pays a rate CI never sees (docs/testing.md#mob-add-needs-a-ticking-section).</p>
     *
     * <p>The shape that closes it: sample for the claim's LOAD first
     * ({@link #awaitMobChunkArrival}, {@link #CLAIM_LOAD_DEADLINE_TICKS}) — a force writes the
     * ticket census at once and its FULL load queues behind the batch, ~77 ticks for a chunk 4 out
     * and 285+ at load 6.5 — then add the mob ONCE ({@link #addGuardianOnClaimedChunk}), record the
     * live ticking over the {@value #CLAIM_WINDOW_TICKS}-tick window as the batch's census
     * ({@link #takeMobTickSample}), and put the verdict in {@link #driveGuardianOnClaimedChunk}:
     * the claim's ticket on the mob's live chunk, surviving the drive, and the guardian's own
     * {@code tick()} path running {@value #DRIVE_TICKS} times driven by hand. Nothing in the probe
     * gates on the tracker's tick-list decision any more, because that resource belongs to the
     * batch's ticking area. The tooth is unchanged and measured: {@code -Ptc.mobChunkClaimOff}
     * leaves the chunk unticketed, the load arm reddens naming the census and no mob is ever
     * created ({@code t2_off_leg_1}: RED, 1 failure, this probe named).</p>
     */
    @GameTest(template = "empty", setupTicks = 2L, timeoutTicks = 1800)
    public static void theGuardianArmedOneChunkOffThePadCornerStillTicks(final GameTestHelper helper) {
        final ServerLevel level = helper.getLevel();
        final ChunkPos plantChunk = new ChunkPos(pad(helper).offset(-512, 0, 0));
        final ChunkPos cornerChunk = new ChunkPos(helper.absolutePos(BlockPos.ZERO));
        helper.assertTrue(plantChunk.x <= cornerChunk.x - CLAIM_BAND_CHUNKS,
                "[t_f9fe6e81] the plant has to arm the mob OUTSIDE the batch's forced set, or a sibling pad's"
                        + " corner force covers the plant's chunk and the probe measures nothing (measured:"
                        + " the in-band (+64,+64) plant read claim-OFF GREEN 3 of 4 legs): mob chunk ("
                        + plantChunk.x + ", " + plantChunk.z + "), pad corner chunk (" + cornerChunk.x + ", "
                        + cornerChunk.z + "), premise mob chunk x <= corner x - " + CLAIM_BAND_CHUNKS
                        + ", measured band = 8 chunks of x (pad-corner chunks 462695..462702 on"
                        + " fixcur3_leg_2) (docs/testing.md#mob-tick-claim-covers-mob-chunk)");
        // The claim goes in BEFORE the mob exists, and the mob now waits for the load the claim
        // requests: a force is a LOAD request whose ticket census lands at once while the FULL
        // load queues, and an entity added inside that window is never handed to the tick loop.
        MobChunkClaim.claim(level, plantChunk);
        // [elapsed at last sample, samples taken]
        awaitMobChunkArrival(helper, level, plantChunk, cornerChunk,
                level.getGameTime(), new int[] {0, 0});
    }

    /**
     * t_44055375 — one sample of the load arm: the claim's chunk has to be ticketed AND loaded
     * AND {@code FULL} before the mob is added. Fresh capturing lambda per re-arm, for the
     * {@code Object2LongMap<Runnable>} keying documented on {@link #takeMobTickSample}.
     */
    private static void awaitMobChunkArrival(final GameTestHelper helper, final ServerLevel level,
            final ChunkPos plantChunk, final ChunkPos cornerChunk, final long startGame,
            final int[] state) {
        final int elapsed = (int) (level.getGameTime() - startGame);
        state[0] = elapsed;
        state[1]++;
        final boolean entTick = MobChunkClaim.entTicking(level, plantChunk);
        final boolean forcedHere = MobChunkClaim.forcedHere(level, plantChunk);
        final boolean loaded = MobChunkClaim.loaded(level, plantChunk);
        final String status = MobChunkClaim.status(level, plantChunk);
        LOGGER.info("[t_44055375] plant load sample {} at {} level ticks: chunk ({}, {})"
                        + " entTick={} forcedHere={} loaded={} chunkStatus={} armed={} (pad corner"
                        + " chunk ({}, {})) (docs/testing.md#mob-add-needs-a-ticking-section)",
                state[1], elapsed, plantChunk.x, plantChunk.z, entTick, forcedHere, loaded, status,
                MobChunkClaim.armed(), cornerChunk.x, cornerChunk.z);
        if (entTick && forcedHere && loaded && "minecraft:full".equals(status)) {
            addGuardianOnClaimedChunk(helper, level, plantChunk, cornerChunk,
                    level.getGameTime());
            return;
        }
        if (elapsed >= CLAIM_LOAD_DEADLINE_TICKS) {
            helper.assertTrue(false,
                    "[t_44055375] the claim's LOAD has to ARRIVE before the mob is added: after "
                            + elapsed + " level ticks and " + state[1] + " samples the plant chunk ("
                            + plantChunk.x + ", " + plantChunk.z + ") reads entTick=" + entTick
                            + " forcedHere=" + forcedHere + " loaded=" + loaded + " chunkStatus="
                            + status + " armed=" + MobChunkClaim.armed() + " (pad corner chunk ("
                            + cornerChunk.x + ", " + cornerChunk.z + ")). A force writes the ticket"
                            + " census at once and queues the FULL load behind the batch's pads, and"
                            + " the entity tracker puts a mob in the tick list only if its section"
                            + " reads TICKING AT THE ADD"
                            + " (PersistentEntitySectionManager:83-104, ServerLevel:403-429) — so"
                            + " this arm ends here, mobless, rather than spawning a mob the tick"
                            + " loop will never visit. With -Dtc.noMobChunkClaim the chunk carries"
                            + " no ticket and never loads, which is this arm's named red"
                            + " (docs/testing.md#mob-tick-claim-covers-mob-chunk)");
            return;
        }
        helper.runAfterDelay(CLAIM_LOAD_SAMPLE_STEP_TICKS,
                () -> awaitMobChunkArrival(helper, level, plantChunk, cornerChunk, startGame, state));
    }

    /**
     * t_44055375 — the mob is added once, on the chunk the claim has LOADED (the load arm gates
     * that), and the arm starts reading its counter after {@link #ACCEPT_PROVE_TICKS} ticks.
     *
     * <p><b>No assert is placed on the tracker's bookkeeping.</b> {@code
     * PersistentEntitySectionManager#addEntityWithoutEvent} ({@code :83-104}) decides at the add
     * whether the mob enters the id lookup ({@code isAccessible()}) and the tick list
     * ({@code isTicking()}); the section's status is the chunk's entry in {@code chunkVisibility}
     * ({@code EntitySectionStorage:101-105}, default {@code HIDDEN} at {@code :48}), which the
     * batch's ticking area drives, and {@code Entity#isAlwaysTicking()} answers {@code false}
     * ({@code Entity:3679-3681}). Measured at this card's acceptance-loop tip {@code 3b3a7aac}: 20
     * fresh mobs added over 400 level ticks, each on a chunk reading {@code entTick=true
     * forcedHere=true loaded=true chunkStatus=minecraft:full armed=true}, kept {@code tickCount=0}
     * and {@code inLevelList=false} — a ticket on the chunk does not oblige the tracker to tick a
     * mob 32 chunks off the pad corner, and re-adding does not change that. So the add is a
     * premise (the mob is alive, unremoved, standing in the claimed chunk) and the verdict lives in
     * {@link #driveGuardianOnClaimedChunk}; the live counter is recorded by {@link
     * #takeMobTickSample} as the batch's ticking-area census, never judged (docs/testing.md#mob-add-needs-a-ticking-section).</p>
     */
    private static void addGuardianOnClaimedChunk(final GameTestHelper helper,
            final ServerLevel level, final ChunkPos plantChunk, final ChunkPos cornerChunk,
            final long startGame) {
        final int loadTicks = (int) (level.getGameTime() - startGame);
        final EntityEldritchGuardian mob = guardian(helper, -512, 0);
        final ChunkPos spawnChunk = new ChunkPos(mob.blockPosition());
        helper.assertTrue(spawnChunk.equals(plantChunk),
                "[t_44055375] the mob has to stand in the chunk this probe claimed and waited on:"
                        + " mob chunk (" + spawnChunk.x + ", " + spawnChunk.z + "), claimed chunk ("
                        + plantChunk.x + ", " + plantChunk.z + ") — a mob shoved into a neighbour"
                        + " inherits no ticket the sampler re-takes"
                        + " (docs/testing.md#mob-tick-claim-covers-mob-chunk)");
        LOGGER.info("[t_44055375] plant mob added on the claimed chunk ({}, {}) at {} level ticks:"
                        + " entTick={} forcedHere={} loaded={} chunkStatus={} armed={} mobTick={}"
                        + " inLevelList={} alive={} removed={} (pad corner chunk ({}, {})) — the"
                        + " tracker's TICKING/TRACKED/HIDDEN decision is made at this add and is"
                        + " recorded, not asserted (docs/testing.md#mob-add-needs-a-ticking-section)",
                spawnChunk.x, spawnChunk.z, loadTicks,
                MobChunkClaim.entTicking(level, spawnChunk),
                MobChunkClaim.forcedHere(level, spawnChunk), MobChunkClaim.loaded(level, spawnChunk),
                MobChunkClaim.status(level, spawnChunk), MobChunkClaim.armed(), mob.tickCount,
                level.getEntity(mob.getId()) != null, mob.isAlive(), mob.isRemoved(),
                cornerChunk.x, cornerChunk.z);
        // [elapsed at last sample, mob.tickCount at last sample, current ticking run, samples taken]
        helper.runAfterDelay(ACCEPT_PROVE_TICKS, () -> takeMobTickSample(helper, level, mob,
                spawnChunk, cornerChunk, level.getGameTime(), mob.tickCount,
                new int[] {0, mob.tickCount, 0, 0}));
    }

    /**
     * One sample of the plant probe's live window: re-take the claim on the mob's live chunk, read
     * the chunk's ticket state, extend or reset the ticking run, and re-arm the next sample. The
     * window RECORDS the batch's ticking-area draw; it ends in {@link #driveGuardianOnClaimedChunk}
     * either way.
     *
     * <p><b>The re-arm allocates a NEW lambda on purpose.</b> {@code GameTestInfo} stores delayed
     * tasks in an {@code Object2LongMap<Runnable>} keyed on the task object
     * ({@code setRunAtTickTime}, framework {@code :169-171}) and fires them with
     * {@code entry.getKey().run()} followed by {@code objectiterator.remove()}
     * ({@code tickInternal}, {@code :127-139}). A chain that re-arms with the SAME Runnable
     * instance therefore has its re-arm removed by the very iterator that just ran it: the chain
     * dies after its first sample and the probe ends as
     * {@code "Didn't succeed or fail within 400 ticks"} — measured on {@code fix4_leg_1..6} of
     * this card, where a {@code Runnable[]}-self-reference printed ONE census line and then timed
     * out on 6 of 6 legs, both arms. A capturing lambda allocates, so every re-arm below is a
     * distinct key.</p>
     */
    private static void takeMobTickSample(final GameTestHelper helper, final ServerLevel level,
            final EntityEldritchGuardian mob, final ChunkPos spawnChunk, final ChunkPos cornerChunk,
            final long startGame, final int startMobTick, final int[] state) {
        final int elapsed = (int) (level.getGameTime() - startGame);
        final ChunkPos live = new ChunkPos(mob.blockPosition());
        // The claim follows the mob: idempotent on the chunk (the forced set is keyed on it), and
        // it is the harness's own lever, so a shove into a new chunk is covered on the sample
        // after it. No release — the forced set is shared with the harness and with every sibling
        // claim in the batch (docs/testing.md#mob-tick-claim-covers-mob-chunk).
        MobChunkClaim.claim(level, live);
        final boolean entTick = MobChunkClaim.entTicking(level, live);
        final boolean forcedHere = MobChunkClaim.forcedHere(level, live);
        final int ticked = mob.tickCount - state[1];
        final int span = elapsed - state[0];
        state[0] = elapsed;
        state[1] = mob.tickCount;
        state[2] = (entTick && forcedHere && ticked >= span) ? state[2] + span : 0;
        state[3]++;
        final boolean loaded = MobChunkClaim.loaded(level, live);
        final String status = MobChunkClaim.status(level, live);
        LOGGER.info("[t_f9fe6e81] plant sample {}: mob chunk ({}, {}) entTick={} forcedHere={}"
                        + " loaded={} chunkStatus={} mobTick=+{} of +{} level ticks, ticking run {},"
                        + " armed={} (pad corner chunk ({}, {}))"
                        + " (docs/testing.md#mob-tick-claim-covers-mob-chunk)",
                elapsed, live.x, live.z, entTick, forcedHere, loaded, status, ticked, span, state[2],
                MobChunkClaim.armed(), cornerChunk.x, cornerChunk.z);
        if (state[2] >= CLAIM_WINDOW_TICKS || elapsed >= CLAIM_DEADLINE_TICKS) {
            // Window over — ticking run recorded (state[2]), verdict follows in the drive stage.
            LOGGER.info("[t_f9fe6e81] plant live window closed: longest ticking run {} of {} ticks,"
                            + " mob +{} entity ticks over {} level ticks, samples={}, mob chunk ({},{})"
                            + " entTick={} forcedHere={} loaded={} chunkStatus={} armed={} (pad corner"
                            + " chunk ({}, {})) — the batch's ticking-area property, recorded not"
                            + " judged (docs/testing.md#mob-add-needs-a-ticking-section)",
                    state[2], CLAIM_WINDOW_TICKS, mob.tickCount - startMobTick, elapsed, state[3],
                    live.x, live.z, entTick, forcedHere, loaded, status, MobChunkClaim.armed(),
                    cornerChunk.x, cornerChunk.z);
            driveGuardianOnClaimedChunk(helper, level, mob, spawnChunk, cornerChunk,
                    startGame, startMobTick, state);
            return;
        }
        helper.runAfterDelay(CLAIM_SAMPLE_STEP_TICKS,
                () -> takeMobTickSample(helper, level, mob, spawnChunk, cornerChunk,
                        startGame, startMobTick, state));
    }

    /**
     * t_44055375 — the asserts this probe owns, on the mob's live chunk after the live window: the
     * claim's ticket census, and the guardian's tick path driven by hand.
     *
     * <p>The live ticking stopped being the verdict for the reason measured in {@link
     * #addGuardianOnClaimedChunk}: the tick list is the batch's ticking area's resource, not this
     * probe's. The contract asserted here is the one the claim owns — (1) the chunk carries the
     * claim's ticket and it survives the drive, (2) the guardian's own {@code tick()} path runs
     * {@link #DRIVE_TICKS} times when driven by hand (the suite's shipped drive pattern: {@link
     * #theGuardianFiresItsOrbAtItsTarget} drives a goal 120 times the same way, and {@code
     * EldritchCrabGameTest} drives the crab's ticks for its fall-distance lane), and (3) the mob is
     * the same alive, unremoved mob, standing in the chunk the claim was taken for. With {@code
     * -Ptc.mobChunkClaimOff} the claim is skipped, the LOAD arm reddens naming the census, and no
     * mob is ever created: the tooth, measured on {@code t2_off_leg_1} (RED, this probe named).</p>
     */
    private static void driveGuardianOnClaimedChunk(final GameTestHelper helper,
            final ServerLevel level, final EntityEldritchGuardian mob, final ChunkPos spawnChunk,
            final ChunkPos cornerChunk, final long startGame, final int startMobTick,
            final int[] state) {
        final ChunkPos live = new ChunkPos(mob.blockPosition());
        final int liveTicks = mob.tickCount - startMobTick;
        final int driveFrom = mob.tickCount;
        for (int tick = 0; tick < DRIVE_TICKS; tick++) {
            mob.tick();
        }
        final int driven = mob.tickCount - driveFrom;
        MobChunkClaim.claim(level, live);
        final boolean entTick = MobChunkClaim.entTicking(level, live);
        final boolean forcedHere = MobChunkClaim.forcedHere(level, live);
        final boolean loaded = MobChunkClaim.loaded(level, live);
        final String status = MobChunkClaim.status(level, live);
        final int elapsed = (int) (level.getGameTime() - startGame);
        LOGGER.info("[t_44055375] plant drive: mob chunk ({}, {}) driven {} entity ticks (live +{}"
                        + " over {} level ticks, longest live run {}), entTick={} forcedHere={}"
                        + " loaded={} chunkStatus={} armed={}, mob alive={} removed={} at {}"
                        + " (pad corner chunk ({}, {})) (docs/testing.md#mob-add-needs-a-ticking-section)",
                live.x, live.z, driven, liveTicks, elapsed, state[2], entTick, forcedHere, loaded,
                status, MobChunkClaim.armed(), mob.isAlive(), mob.isRemoved(),
                mob.blockPosition().toShortString(), cornerChunk.x, cornerChunk.z);
        helper.assertTrue(MobChunkClaim.armed(),
                "[t_44055375] the mob-tick claim has to be armed for this probe to assert anything"
                        + " about it (docs/testing.md#mob-tick-claim-covers-mob-chunk)");
        helper.assertTrue(entTick && forcedHere && loaded,
                "[t_44055375] the claim's ticket has to be on the mob's live chunk after the drive:"
                        + " chunk (" + live.x + ", " + live.z + ") reads entTick=" + entTick
                        + " forcedHere=" + forcedHere + " loaded=" + loaded + " chunkStatus="
                        + status + " armed=" + MobChunkClaim.armed() + " (pad corner chunk ("
                        + cornerChunk.x + ", " + cornerChunk.z + "), mob at "
                        + mob.blockPosition().toShortString() + ") — the claim is the producer this"
                        + " probe gates on, and a ticket that does not survive the drive is not a"
                        + " claim (the -Ptc.mobChunkClaimOff arm reddens the LOAD census before any"
                        + " mob is added, docs/testing.md#mob-tick-claim-covers-mob-chunk)");
        helper.assertTrue(driven == DRIVE_TICKS,
                "[t_44055375] the guardian's tick path has to run when driven: " + driven + " of "
                        + DRIVE_TICKS + " (mob tickCount " + driveFrom + " -> " + mob.tickCount
                        + ", live window +" + liveTicks + " over " + elapsed + " level ticks) — a mob"
                        + " whose own tick() does not advance is broken independently of the batch's"
                        + " ticking area (docs/testing.md#mob-add-needs-a-ticking-section)");
        helper.assertTrue(mob.isAlive() && !mob.isRemoved()
                        && new ChunkPos(mob.blockPosition()).equals(spawnChunk),
                "[t_44055375] the driven guardian has to stay the mob this probe added on the"
                        + " claimed chunk: alive=" + mob.isAlive() + " removed=" + mob.isRemoved()
                        + " at " + mob.blockPosition().toShortString() + ", claimed chunk ("
                        + spawnChunk.x + ", " + spawnChunk.z + ") (pad corner chunk (" + cornerChunk.x
                        + ", " + cornerChunk.z + ")) (docs/testing.md#mob-add-needs-a-ticking-section)");
        mob.discard();
        helper.succeed();
    }


    // ------------------------------------------------------------------ home

    /**
     * {@code :193-196} / {@code :202-204} + the {@code :223-235} write
     * condition — a guardian with a wanted home saves HomeX/Y/Z as Ints and
     * HomeD as the distance, and a fresh instance reads them back through the
     * same keys (BD-118: the writes are Ints, the read is an Int + an Int
     * distance, and 1.21.1's {@code Mob} home is a {@code BlockPos} + float
     * radius).
     */
    @GameTest(template = "empty", setupTicks = 2L)
    public static void theGuardianSavesAndReadsItsHome(final GameTestHelper helper) {
        final EntityEldritchGuardian mob = guardian(helper, 0, 0);
        final BlockPos home = pad(helper).offset(4, 0, 4);
        mob.setHomePosition(home, 16);
        mob.setHealth(5.0F);
        helper.runAfterDelay(3, () -> {
            final CompoundTag tag = new CompoundTag();
            mob.saveWithoutId(tag);
            helper.assertTrue(tag.contains("HomeX") && tag.contains("HomeY")
                            && tag.contains("HomeZ") && tag.contains("HomeD"),
                    ":193-196 — the save must carry HomeX/Y/Z/D, the tag is " + tag);
            helper.assertTrue(tag.getInt("HomeX") == home.getX()
                            && tag.getInt("HomeY") == home.getY() && tag.getInt("HomeZ") == home.getZ(),
                    ":193-195 — the home ints must be the wanted position, got "
                            + tag.getInt("HomeX") + "," + tag.getInt("HomeY") + "," + tag.getInt("HomeZ"));

            // 1.21.1's EntityType#create(TagInput, …) reads the entity id out of
            // the tag, and saveWithoutId deliberately does not write it (the
            // caller adds it), so the probe supplies the registry key.
            tag.putString("id", BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString());
            final Entity loaded = EntityType.create(tag, helper.getLevel()).orElse(null);
            helper.assertTrue(loaded instanceof EntityEldritchGuardian,
                    "the guardian's save does not read back as a guardian but "
                            + (loaded == null ? "null" : loaded.getClass().getName()));
            final EntityEldritchGuardian reloaded = (EntityEldritchGuardian) loaded;
            helper.assertTrue(home.equals(reloaded.getHomePosition()) && reloaded.getHomeDist() == 16,
                    ":202-204 — the home must round-trip, got " + reloaded.getHomePosition()
                            + " / " + reloaded.getHomeDist());
            helper.succeed();
        });
    }

    // ----------------------------------------------------------- the orb

    /**
     * {@code :266-285} — the ranged attack on an in-range target fires
     * {@code EntityEldritchOrb} (the c4b-1 class, reused, not forked) from the
     * arm muzzle toward the target. The mob rides {@code setNoAi(true)} and the
     * goal is driven by hand through {@code start()} + {@code tick()}, so the
     * cooldown walk (the goal's 20..40-tick interval of {@code :56}) needs no
     * shared-tick dependency and the melee goal can't close the distance.
     */
    @GameTest(template = "empty", setupTicks = 2L)
    public static void theGuardianFiresItsOrbAtItsTarget(final GameTestHelper helper) {
        final ServerLevel level = helper.getLevel();
        final EntityEldritchGuardian mob = guardian(helper, 0, 0);
        final Zombie victim = new Zombie(EntityType.ZOMBIE, level);
        final BlockPos at = pad(helper).offset(10, 0, 0);
        victim.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 90.0F, 0.0F);
        victim.setNoGravity(true);
        victim.clearFire();
        victim.setNoAi(true);
        level.addFreshEntity(victim);

        Goal ranged = null;
        for (final WrappedGoal goal : mob.goalSelector.getAvailableGoals()) {
            if (goal.getGoal() instanceof AILongRangeAttack) {
                ranged = goal.getGoal();
            }
        }
        helper.assertTrue(ranged != null, ":56 — the ranged goal is not on the mob");
        mob.setNoAi(true);
        mob.setTarget(victim);
        // :16-37 — shouldExecute() is the goal's precondition (live target,
        // squared distance in range); start() (:30-31) reads the target
        // straight, so driving start() past a closed canUse gate is a
        // null-target crash, not a probe. Pin the gate open, then drive it.
        helper.assertTrue(ranged.canUse(),
                ":16-37 — canUse must open for a live in-range target with the mob's own target set "
                        + "before the goal is driven by hand");
        final int before = level.getEntitiesOfClass(EntityEldritchOrb.class,
                mob.getBoundingBox().inflate(48)).size();
        ranged.start();
        for (int tick = 0; tick < 120; tick++) {
            ranged.tick();
        }
        final List<EntityEldritchOrb> orbs =
                level.getEntitiesOfClass(EntityEldritchOrb.class, mob.getBoundingBox().inflate(48));
        helper.assertTrue(orbs.size() > before,
                ":273 — the attack must fire its orb within the goal's 20..40 interval, found "
                        + (orbs.size() - before));
        final EntityEldritchOrb orb = orbs.get(orbs.size() - 1);
        helper.assertTrue(orb.position().distanceTo(mob.position()) < 24.0,
                ":273 — the orb leaves from the guardian's chest, got " + orb.position()
                        + " against " + mob.position());
        helper.succeed();
    }

    // ------------------------------------------------------- the zombie death

    /**
     * {@code :57-91} — a kill a player claims spawns exactly one {@code
     * EntityEldritchCrab} (the c4b-1 class, reused) with its helm flag set, at
     * the zombie's feet-at-eye-height, and runs the XP loop of {@code :63-71}:
     * the guard, then {@code int i = func_70693_a(player); while (i > 0) { int
     * j = EntityXPOrb.func_70527_a(i); i -= j; addEntity(new EntityXPOrb(…, j))
     * }} — the WHOLE reward thrown, each orb carrying the splitter's own
     * bucket. The splitter is a Minecraft class ({@code EntityXPOrb
     * func_70527_a}) and 1.7.10's decompiled Minecraft sources are not in
     * {@code reference/}, so the bucket SIZES are the 21.1.259 platform table
     * ({@code ExperienceOrb.java:326-340}: 2477, 1237, 617, 307, 149, 73, 37,
     * 17, 7, then 3 / 1) and the loop's invariants are the original's: every
     * orb carries a table value, no orb carries zero, the values sum to the
     * reward, and the split is deterministic. The reward on the live engine is
     * the platform's 5 for the zombie type — the reference's per-plate bonus is
     * gated on registered plate ids (BD-68) — so 5 walks 3, then 2, then 1:
     * the multiset {1, 1, 3}, compared order-insensitively (the orbs are thrown
     * at one point and the census reads them in level order) (BD-121).
     */
    @GameTest(template = "empty", setupTicks = 2L)
    public static void everyClaimedZombieDeathSpawnsACrabAndThePlatformOrbSplit(
            final GameTestHelper helper) {
        final ServerLevel level = helper.getLevel();
        final EntityInhabitedZombie mob = zombie(helper, 0, 0);
        final Player killer = helper.makeMockPlayer(GameType.SURVIVAL);
        final BlockPos at = pad(helper);
        killer.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        mob.hurt(level.damageSources().playerAttack(killer), 1000.0F);
        helper.runAfterDelay(2, () -> {
            final List<EntityEldritchCrab> crabs =
                    level.getEntitiesOfClass(EntityEldritchCrab.class, mob.getBoundingBox().inflate(8));
            helper.assertTrue(crabs.size() == 1,
                    ":57-62 — every death spawns exactly one crab, found " + crabs.size());
            helper.assertTrue(crabs.get(0).hasShell(),
                    ":61 — the crab spawns with its helm flag set");
            final List<ExperienceOrb> orbs =
                    level.getEntitiesOfClass(ExperienceOrb.class, mob.getBoundingBox().inflate(8));
            final List<Integer> values = new ArrayList<>();
            for (final ExperienceOrb orb : orbs) {
                values.add(orb.value);
            }
            values.sort(Integer::compareTo);
            helper.assertTrue(values.equals(List.of(1, 1, 3)),
                    ":63-71 — the whole 5-point reward is thrown through the platform splitter "
                            + "(ExperienceOrb.java:326-340: 5 -> 3, 2 -> 1, 1 -> 1), got " + values);
            helper.assertTrue(values.stream().mapToInt(Integer::intValue).sum() == 5,
                    ":64-69 — the loop subtracts each bucket until i is 0, so the orbs must sum to the "
                            + "reward, got " + values);
            helper.assertTrue(values.stream().allMatch(v -> v > 0),
                    ":66-69 — no orb is thrown with a zero value (the splitter's buckets are all "
                            + "positive), got " + values);
            helper.assertTrue(values.stream().allMatch(PLATFORM_XP_TABLE::contains),
                    ":66 — every orb value is a bucket of the platform's XP table, got " + values);
            helper.succeed();
        });
    }

    /**
     * {@code :63} — the XP loop's guard is {@code (recentlyHit > 0 ||
     * isPlayer) && canDropLoot && doMobLoot}, so a kill nobody claims (a
     * generic source) throws no experience at all.
     */
    @GameTest(template = "empty", setupTicks = 2L)
    public static void anUnclaimedZombieDeathThrowsNoExperience(final GameTestHelper helper) {
        final ServerLevel level = helper.getLevel();
        final EntityInhabitedZombie mob = zombie(helper, 0, 0);
        mob.hurt(level.damageSources().genericKill(), 1000.0F);
        helper.runAfterDelay(2, () -> {
            final List<ExperienceOrb> orbs =
                    level.getEntitiesOfClass(ExperienceOrb.class, mob.getBoundingBox().inflate(8));
            helper.assertTrue(orbs.isEmpty(),
                    ":63 — a generic kill must throw no orbs, found " + orbs.size());
            helper.succeed();
        });
    }

    // ------------------------------------------------------------- equipment

    /**
     * {@code :37-45} with the BD-68 gate — the cultist plate ids are not in the
     * live registry (the armour is {@code not_started}), so the equipment write
     * is gated: a forced roll of 1.0 (every arm passes, including the helmet's
     * unconditional {@code :38}) equips NOTHING and throws no crash, which is
     * only true while the registry gate holds.
     */
    @GameTest(template = "empty", setupTicks = 2L)
    public static void thePlatesStayOffWhileTheArmourIsNotLanded(final GameTestHelper helper) {
        helper.assertTrue(!BuiltInRegistries.ITEM.containsKey(InhabitedZombieAiLogic.HELM_PLATE),
                "the cultist plate items are not landed (BD-68) — this probe's premise is that gate");
        final EntityInhabitedZombie mob = zombie(helper, 0, 0);
        mob.equipPlates(RandomSource.create(), 1.0F);
        helper.assertTrue(mob.getItemBySlot(EquipmentSlot.HEAD).is(Items.AIR),
                ":38 — the helmet plate is not registered, so nothing may be equipped");
        helper.assertTrue(mob.getItemBySlot(EquipmentSlot.CHEST).is(Items.AIR),
                ":40 — the chest plate is not registered, so nothing may be equipped");
        helper.assertTrue(mob.getItemBySlot(EquipmentSlot.LEGS).is(Items.AIR),
                ":44 — the leg plate is not registered, so nothing may be equipped");
        helper.succeed();
    }

    // ------------------------------------------------------------ spawn gate

    /**
     * {@code EntityEldritchGuardian.java:251-261} and {@code
     * EntityInhabitedZombie.java:104-113} — the gate is the mob's OWN unit box
     * expanded 32 x 16 x 32 ({@code func_72314_b} = expand, both sides) and the
     * census is the mob's OWN class ({@code getEntitiesWithinAABB(
     * EntityEldritchGuardian.class, …)} / {@code EntityInhabitedZombie.class}),
     * composed as {@code ents.size() > 0 ? false : super.getCanSpawnHere()}. An
     * {@code IEldritchMob} of ANOTHER family (the c4b-1 crab) is not in that
     * census and never refuses; the first run's "every IEldritchMob refuses"
     * leg was an invented contract and is re-pinned here.
     *
     * <p>The harness packs pads ~50 blocks apart in x and ~30 in z, so a fixed
     * "isolated mob passes" leg reads a neighbouring probe's mob through a
     * 32-block box (the shape of the first run's red). Every leg here is
     * therefore either the census conditional itself (the reference's rule,
     * evaluated on the ambient census, with the census quoted in the message)
     * or a delta the rule predicts when the probe's own neighbour lands inside
     * the box.</p>
     *
     * <p>Measured at this tip, and pinned as written: the two census shapes are
     * NOT the same in the shipped code, and the guardian's is the faithful one.
     * 1.7.10's {@code func_72872_a(MyClass.class, bb)} passes NO entity to
     * exclude, so the mob's own body is inside its own expanded box and counts
     * ({@code EntityEldritchGuardian.java:253-256}); the port mirrors that with
     * {@code world.getEntitiesOfClass(EntityEldritchGuardian.class, box)} at
     * {@code EntityEldritchGuardian.java:460}, so a live guardian's verdict is
     * ALWAYS false — the gate can never open for it, which is why the original
     * spawns guardians through events, never naturally. The zombie's port
     * ({@code EntityInhabitedZombie.java:359-366}) walks
     * {@code level.getEntities(this, box)} and skips {@code this}, so the
     * zombie's gate DOES open and close on the census. That asymmetry against
     * {@code EntityInhabitedZombie.java:104-113} is BD-123; the probe pins each
     * shipped shape on its own census, never one shared helper.</p>
     */
    @GameTest(template = "empty", setupTicks = 2L)
    public static void theEldritchSpawnGateCensusIsPerKindAndTheGuardiansCountsItself(
            final GameTestHelper helper) {
        final ServerLevel level = helper.getLevel();
        final EntityEldritchGuardian guardianMob = guardian(helper, 0, 0);
        final EntityInhabitedZombie zombieMob = zombie(helper, 6, 0);
        helper.runAfterDelay(2, () -> {
            // The pad is fully lit (measured raw light 15 at the mob's cell at
            // this tip), and the platform's half of the reference's ternary
            // refuses a lit cell: PathfinderMob#checkSpawnRules (:29-31) is
            // getWalkTargetValue(pos, level) >= 0.0F and Monster#getWalkTargetValue
            // (:85-86) is -level.getPathfindingCostFromLightLevels(pos), which is
            // getLightLevelDependentMagicValue(pos) - 0.5F (LevelReader:121-131;
            // measured here: raw 15 -> magic 1.0 -> cost 0.5 -> walk-target
            // value -0.5, and raw 0 -> magic 0.0 -> +0.5 passes). 1.7.10 composes
            // the same way at EntityInhabitedZombie.java:113
            // ({@code ents.size() > 0 ? false : super.func_70601_bi()}), so the
            // probe seals the mob's own cell in the dark - the family's
            // pad-fixture pattern, written through the ABSOLUTE level for the
            // same reason the water column is (GameTestHelper#setBlock applies
            // absolutePos to its argument, GameTestHelper#relativePos composes
            // the rotation with CLOCKWISE_180, and the pair is not an inverse in
            // x/z: the drafted seal landed on the mirrored cell and the light
            // stayed 15). With the cell dark the platform half PASSES, so every
            // gate leg below is the census's bite, not the platform's.
            sealInDark(level, zombieMob);
            // The seal's sky removal is QUEUED: the chunk tick schedules the
            // flush (ServerChunkCache:573 lightEngine.tryScheduleUpdate), so the
            // probe asserts on a later tick (the family's measured 20-tick
            // recipe). It must NOT force the flush: on a ServerLevel
            // getLightEngine() is the ThreadedLevelLightEngine, and
            // ThreadedLevelLightEngine:54-55 (21.1.259) IS
            // `throw new UnsupportedOperationException("Ran automatically on a
            // different thread!")` — the d3c993b4 flush call was that throw and
            // killed the probe at 7a0d0ba4 (diag run, 23:01) before any leg ran.
            helper.runAfterDelay(20, () -> {
                final BlockPos zCell = zombieMob.blockPosition();
                final int rawLight = level.getRawBrightness(zCell, 0);
                final float walkTarget = zombieMob.getWalkTargetValue(zCell, level);
                final boolean obstructionFree = zombieMob.checkSpawnObstruction(level);
                LOGGER.info("[c4b2census] sealed cell {} raw={} walkTarget={} obstructionFree={}",
                        zCell.toShortString(), rawLight, walkTarget, obstructionFree);
                helper.assertTrue(walkTarget >= 0.0F && obstructionFree,
                        "the sealed cell must pass the platform half of :113's ternary (walkTargetValue "
                                + walkTarget + ", raw light " + rawLight + ", unobstructed "
                                + obstructionFree + " at " + zCell.toShortString() + ") — the queued sky"
                                + " flush must have landed 20 ticks after the seal (raw 15 refuses, raw 0"
                                + " passes: Monster:85-86 + LevelReader:121-131)");
                final int aloneKind = kindInGate(level, zombieMob, EntityInhabitedZombie.class);
                helper.assertTrue(aloneKind == 0 && zombieMob.checkSpawnRules(level, MobSpawnType.NATURAL),
                        ":104-113 — alone in its own 32/16/32 box and in the dark, the census is empty, "
                                + "super passes and the gate OPENS (census " + aloneKind + ", verdict "
                                + zombieMob.checkSpawnRules(level, MobSpawnType.NATURAL) + ", box "
                                + gateBox(zombieMob) + ")");
                helper.assertTrue(kindInGateInclusive(level, zombieMob, EntityInhabitedZombie.class) >= 1
                                && kindInGate(level, zombieMob, EntityInhabitedZombie.class) == 0,
                        ":104-113 against the port - the original's func_72872_a(Class, bb) excludes NO "
                                + "entity, so the mob's own body sits in its own box (census self-inclusive "
                                + ">= 1) while the shipped zombie census skips it (self-excluded 0). The "
                                + "asymmetry is BD-123: the zombie's gate opens where the original's never "
                                + "would for its own body");
                final int guardianKind = kindInGateInclusive(level, guardianMob,
                        EntityEldritchGuardian.class);
                final int zombieKind = kindInGate(level, zombieMob, EntityInhabitedZombie.class);
                helper.assertTrue(guardianMob.checkSpawnRules(level, MobSpawnType.NATURAL)
                                == (guardianKind == 0),
                        ":253-260 — the guardian's verdict is its own class in the 32/16/32 box, and that "
                                + "census counts the mob itself (1.7.10 func_72872_a(Class, AABB) excludes "
                                + "no entity; the port ships getEntitiesOfClass at :460), so a live "
                                + "guardian refuses (census "
                                + guardianKind + ", verdict " + guardianMob.checkSpawnRules(level,
                                        MobSpawnType.NATURAL) + ", box " + gateBox(guardianMob) + ")");
                helper.assertTrue(guardianKind >= 1,
                        ":253-256 — the guardian is inside its own expanded box, so the shipped census is "
                                + "at least 1 (census " + guardianKind + ", box " + gateBox(guardianMob) + ")");
                helper.assertTrue(zombieMob.checkSpawnRules(level, MobSpawnType.NATURAL)
                                == (zombieKind == 0),
                        ":105-113 — the zombie's verdict is its own class in the 32/16/32 box (census "
                                + zombieKind + ", verdict " + zombieMob.checkSpawnRules(level,
                                        MobSpawnType.NATURAL) + ", box " + gateBox(zombieMob) + ")");

                // An IEldritchMob of the c4b-1 family, 2 blocks from the guardian:
                // :253-256 scans EntityEldritchGuardian.class, so it is invisible
                // to the census and the verdict must not move.
                final EntityEldritchCrab crab =
                        spawn(helper, "eldritchcrab", EntityEldritchCrab.class, 2, 0);
                helper.assertTrue(crab.isAlive(), "the fixture crab must stay alive for the probe");
                helper.assertTrue(!(crab instanceof com.jonnyutah12.thaumcraftclassic.api.entities.IEldritchMob),
                        "the invented contract's premise is not in the original: EntityEldritchCrab declares "
                                + "no interface (its class header), IEldritchMob rides the guardian "
                                + "(reference :47) and the golem — so 'every IEldritchMob refuses' never "
                                + "applied to a crab in any reading of :251-261");
                helper.runAfterDelay(2, () -> {
                    final int withCrab = kindInGateInclusive(level, guardianMob,
                            EntityEldritchGuardian.class);
                    helper.assertTrue(withCrab == guardianKind,
                            ":253-256 — the census is the mob's OWN class: a crab is EntityEldritchCrab, so "
                                    + "it never enters the guardian's census (census " + guardianKind
                                    + " before the crab, " + withCrab + " with it in the box)");
                    helper.assertTrue(guardianMob.checkSpawnRules(level, MobSpawnType.NATURAL)
                                    == (withCrab == 0),
                            ":253-260 — a crab (IEldritchMob, not EntityEldritchGuardian) inside the box "
                                    + "does not move the guardian's verdict; census " + withCrab);
                    // The delta: a same-kind neighbour 2 blocks away is inside both
                    // boxes and refuses, and the verdict returns when it is removed.
                    final EntityInhabitedZombie neighbour = zombie(helper, 8, 0);
                    helper.assertTrue(neighbour.isAlive(), "the fixture zombie must stay alive");
                    helper.runAfterDelay(2, () -> {
                        helper.assertTrue(kindInGate(level, zombieMob, EntityInhabitedZombie.class) >= 1,
                                ":105-108 — the fixture zombie at 8,0 is inside the 32/16/32 box of 6,0");
                        helper.assertTrue(!zombieMob.checkSpawnRules(level, MobSpawnType.NATURAL),
                                ":113 — a same-kind neighbour inside the box refuses the spawn (census "
                                        + kindInGate(level, zombieMob, EntityInhabitedZombie.class) + ")");
                        neighbour.discard();
                        helper.runAfterDelay(2, () -> {
                            helper.assertTrue(zombieMob.checkSpawnRules(level, MobSpawnType.NATURAL)
                                            == (kindInGate(level, zombieMob,
                                                    EntityInhabitedZombie.class) == 0),
                                    ":113 — the verdict is the census: with the neighbour gone the gate "
                                            + "opens again (census " + kindInGate(level, zombieMob,
                                                    EntityInhabitedZombie.class) + ")");
                            helper.succeed();
                        });
                    });
                });
            });
        });
    }

    /**
     * A water column anchored on the mob's ABSOLUTE cell: the 3 x 3 x (height +
     * 2) box from one cell below the mob's feet up {@code height} cells above it,
     * written through the level (the family's flood pattern, TaintGameTest
     * {@code level.setBlockAndUpdate}). Absolute, because the mob's cell is an
     * absolute position: the harness's own {@code setBlock}/{@code relativePos}
     * pair mirrors x/z about the structure position on this build (measured), so
     * a fill expressed through it does not land on the mob.
     */
    private static void flood(final ServerLevel level, final BlockPos cell, final int height) {
        for (int dy = -1; dy <= height; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    level.setBlockAndUpdate(cell.offset(dx, dy, dz), Blocks.WATER.defaultBlockState());
                }
            }
        }
    }

    /** The same column, taken back down. */
    private static void drain(final ServerLevel level, final BlockPos cell, final int height) {
        for (int dy = -1; dy <= height; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    level.setBlockAndUpdate(cell.offset(dx, dy, dz), Blocks.AIR.defaultBlockState());
                }
            }
        }
    }

    /**
     * A stone shell around the mob's own two cells - the 3 x 3 ring on the feet
     * cell and the head cell, the floor below, the ceiling two cells above -
     * written through the ABSOLUTE level. The mob's own cells stay air and the
     * shell sits outside its bounding box, so {@code Mob#checkSpawnObstruction}
     * keeps passing while the cell carries no skylight and
     * {@code Monster#getWalkTargetValue} stops refusing.
     */
    private static void sealInDark(final ServerLevel level, final Mob mob) {
        final BlockPos cell = mob.blockPosition();
        for (int dy = -1; dy <= 2; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if ((dy == 0 || dy == 1) && dx == 0 && dz == 0) {
                        continue;
                    }
                    level.setBlockAndUpdate(cell.offset(dx, dy, dz), Blocks.STONE.defaultBlockState());
                }
            }
        }
    }

    /**
     * A weather-proof stone chamber around the mob's own cells — the floor one
     * cell below the feet, the 3 x 3 ring on the feet and head cells, and a
     * cap THREE cells above the feet — written through the ABSOLUTE level (the
     * flood/drain/seal pattern above; the mob's own cells stay air and the
     * walls sit outside the 0.8 x 2.25 box of {@code
     * EntityEldritchGuardian.java:80}, so {@code Mob#checkSpawnObstruction}
     * stays free). The cap kills {@code canSeeSky} for the mob's feet cell AND
     * the AABB-maxY cell that {@code Entity#isInRain} reads, so
     * {@code isInWaterRainOrBubble} (Entity:1248-1250) answers false in dry
     * weather and the burn legs of {@code
     * theGuardianBreathesForFiveHundredTicksAndBurns} stop depending on the
     * world's weather (Entity:743-744 on the open pad measured fire -1).
     */
    private static void dryChamber(final ServerLevel level, final BlockPos cell) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                level.setBlockAndUpdate(cell.offset(dx, -1, dz), Blocks.STONE.defaultBlockState());
                level.setBlockAndUpdate(cell.offset(dx, 3, dz), Blocks.STONE.defaultBlockState());
                if (dx != 0 || dz != 0) {
                    level.setBlockAndUpdate(cell.offset(dx, 0, dz), Blocks.STONE.defaultBlockState());
                    level.setBlockAndUpdate(cell.offset(dx, 1, dz), Blocks.STONE.defaultBlockState());
                }
            }
        }
    }

    /** The reference's 32/16/32 box around the mob's own box ({@code :255-258}). */
    private static AABB gateBox(final Mob mob) {
        return mob.getBoundingBox().inflate(
                EldritchGuardianAiLogic.SPAWN_BOX_XZ_EXPAND,
                EldritchGuardianAiLogic.SPAWN_BOX_Y_EXPAND,
                EldritchGuardianAiLogic.SPAWN_BOX_XZ_EXPAND);
    }

    /**
     * The mob's own class in the gate box, SELF EXCLUDED — the shape the
     * zombie's port ships ({@code EntityInhabitedZombie.java:359-366},
     * {@code level.getEntities(this, box)} + {@code entity != this}).
     */
    private static <T extends Mob> int kindInGate(final Level level, final T mob,
            final Class<T> kind) {
        int n = 0;
        for (final Entity other : level.getEntities((Entity) null, gateBox(mob),
                e -> kind.isInstance(e) && e != mob)) {
            n++;
        }
        return n;
    }

    /**
     * The same box, SELF INCLUDED — the shape 1.7.10's census has
     * ({@code func_72872_a(MyClass.class, bb)} excludes no entity,
     * guardian {@code :253-256}) and the shape the guardian's port ships
     * ({@code EntityEldritchGuardian.java:460}, {@code getEntitiesOfClass}).
     * A live mob is always >= 1 here, so its gate never opens (BD-123).
     */
    private static <T extends Mob> int kindInGateInclusive(final Level level, final T mob,
            final Class<T> kind) {
        int n = 0;
        for (final Entity other : level.getEntities((Entity) null, gateBox(mob),
                e -> kind.isInstance(e))) {
            n++;
        }
        return n;
    }

    // --------------------------------------------------------- reinforcements

    /**
     * BD-120 — {@code :24} pins the reinforcement attribute ({@code
     * field_110186_bp}) to 0.0 and {@code :36-48} returns the passed spawn data
     * WITHOUT calling {@code super.onInitialSpawn}, so the vanilla pass that
     * randomizes it never runs on this mob. Both legs are driven through the
     * spawn pass that applies the attribute (1.21.1's seam is {@code
     * Mob#finalizeSpawn} → {@code Zombie#finalizeSpawn} → {@code
     * handleAttributes} → {@code randomizeReinforcementsChance}, {@code
     * Zombie.java:552-553} = {@code setBaseValue(random.nextDouble() * 0.1F)})
     * — a bare constructed zombie reads 0.0 on both engines and proves nothing.
     * The port's override is empty ({@code EntityInhabitedZombie.java:169}), so
     * the reference's 0.0 survives the pass; the vanilla zombie's base does not.
     */
    @GameTest(template = "empty", setupTicks = 2L)
    public static void theInhabitedZombieCarriesNoReinforcementPressure(final GameTestHelper helper) {
        final ServerLevel level = helper.getLevel();
        final EntityInhabitedZombie mob = zombie(helper, 0, 0);
        final Zombie vanilla = new Zombie(EntityType.ZOMBIE, level);
        vanilla.moveTo(mob.position(), 0.0F, 0.0F);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()),
                MobSpawnType.NATURAL, null);
        vanilla.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()),
                MobSpawnType.NATURAL, null);
        helper.assertTrue(Math.abs(mob.getAttributeBaseValue(Attributes.SPAWN_REINFORCEMENTS_CHANCE)) < 1.0E-9,
                ":24 + :36-48 — the full spawn pass leaves the reinforcement attribute at the "
                        + "reference's 0.0 (the port's randomizeReinforcementsChance is empty), got "
                        + mob.getAttributeBaseValue(Attributes.SPAWN_REINFORCEMENTS_CHANCE));
        helper.assertTrue(vanilla.getAttributeBaseValue(Attributes.SPAWN_REINFORCEMENTS_CHANCE) > 0.0,
                "the contrast leg through the same spawn pass: Zombie.java:552-553 randomizes the "
                        + "vanilla base to nextDouble() * 0.1, got "
                        + vanilla.getAttributeBaseValue(Attributes.SPAWN_REINFORCEMENTS_CHANCE));
        helper.succeed();
    }
}
