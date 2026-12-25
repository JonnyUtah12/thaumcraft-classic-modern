package com.jonnyutah12.thaumcraftclassic.client.entity;

import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityTaintChicken;
import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityTaintCow;
import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityTaintCreeper;
import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityTaintSheep;
import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityTaintSpider;
import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityTaintVillager;
import com.jonnyutah12.thaumcraftclassic.entities.monster.TaintCreeperAiLogic;
import com.jonnyutah12.thaumcraftclassic.entities.monster.TaintedAnimalAiLogic.ChickenFlap;
import net.minecraft.client.model.CowModel;
import net.minecraft.client.model.PigModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import static com.jonnyutah12.thaumcraftclassic.entities.monster.TaintedAnimalAiLogic.flapFallDamp;
import static com.jonnyutah12.thaumcraftclassic.entities.monster.TaintedAnimalAiLogic.flapStep;
import static com.jonnyutah12.thaumcraftclassic.entities.monster.TaintedAnimalAiLogic.wingRotation;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The TC-M7-03-s batch-1 slice (kanban {@code t_ad1ec513}): the tainted-animal
 * renderers — registration and figures. The shape is the sibling slice's
 * ({@code WispFirebatRendererRegistrationTest}, itself the boss/elite shape):
 * the seams are fired with the real {@link EntityRenderersEvent}s and the
 * pairs are followed into 1.21.1's own provider map
 * ({@code EntityRenderers.PROVIDERS}); every figure — shadow radii, texture
 * paths, the chicken's flap and wing laws — is pinned as data with reference
 * line citations. Rendered pixels are not provable in CI (dedicated-server
 * harness, D-005).
 *
 * <p>This file grows with the slice: the farm trio (chicken, cow, pig) is the
 * first commit; the sheep, the creeper, and the spider + villager follow.</p>
 */
class TaintAnimalRendererRegistrationTest {

    private static final float EPS = 1.0E-4F;
    /** Tolerance for figures the port evaluates through 1.21.1's quantised Mth.sin. */
    private static final float SIN_EPS = 1.0E-3F;

    // ------------------------------------------------- contract level

    @Test
    void theFarmRenderersAreMobRenderersOverTheVanillaModelTwins() {
        // The reference's three RenderLiving bases (RenderTaintChicken.java:11,
        // RenderTaintCow.java:10, RenderTaintPig.java:10) twin to MobRenderer,
        // and ClientProxy.java:443-446 hands each a vanilla model — the port
        // uses the platform's model twins: ChickenModel (via ModelTaintChicken,
        // which only re-fills the wing slot), CowModel, PigModel.
        assertEquals(MobRenderer.class, RenderTaintChicken.class.getSuperclass());
        assertEquals(EntityTaintChicken.class, typeArgument(RenderTaintChicken.class));
        assertEquals(ModelTaintChicken.class, modelArgument(RenderTaintChicken.class),
                "the chicken model is the platform geometry with the reference's wing law");
        assertEquals(MobRenderer.class, RenderTaintCow.class.getSuperclass());
        assertEquals(EntityTaintCow.class, typeArgument(RenderTaintCow.class));
        assertEquals(CowModel.class, modelArgument(RenderTaintCow.class),
                "ClientProxy.java:444 — new ModelCow()");
        assertEquals(MobRenderer.class, RenderTaintPig.class.getSuperclass());
        assertEquals(EntityTaintCow.Pig.class, typeArgument(RenderTaintPig.class));
        assertEquals(PigModel.class, modelArgument(RenderTaintPig.class),
                "ClientProxy.java:446 — new ModelPig()");
    }

    @Test
    void everyFarmRendererHasThePublicProviderConstructorTheEventDemands() throws Exception {
        for (final Class<?> renderer :
                List.of(RenderTaintChicken.class, RenderTaintCow.class, RenderTaintPig.class)) {
            final var ctor = renderer.getConstructor(EntityRendererProvider.Context.class);
            assertTrue(Modifier.isPublic(ctor.getModifiers()),
                    renderer.getSimpleName() + " must expose the (Context) provider ctor");
        }
    }

    // ------------------------------------------------- registry level

    @Test
    @SuppressWarnings("unchecked")
    void firingTheFarmSeamRoutesAllThreePairsIntoTheVanillaProviderMapAndBuildsThem()
            throws Exception {
        final Map<EntityType<?>, EntityRendererProvider<?>> providers = vanillaProviders();
        final EntityRenderersEvent.RegisterRenderers event =
                new EntityRenderersEvent.RegisterRenderers();
        // The harness's registries are frozen, so vanilla stand-ins ride the
        // seam (the sibling suite's shape) — and each stand-in is the mob's own
        // vanilla lineage: chicken for the chicken, cow for the cow, pig for
        // the pig.
        final EntityType<EntityTaintChicken> chicken =
                (EntityType<EntityTaintChicken>) (EntityType<?>) EntityType.CHICKEN;
        final EntityType<EntityTaintCow> cow =
                (EntityType<EntityTaintCow>) (EntityType<?>) EntityType.COW;
        final EntityType<EntityTaintCow.Pig> pig =
                (EntityType<EntityTaintCow.Pig>) (EntityType<?>) EntityType.PIG;

        ModEntityRenderers.registerTaintFarm(event, chicken, cow, pig);

        final Map<EntityType<?>, Class<?>> expected = Map.of(
                chicken, RenderTaintChicken.class,
                cow, RenderTaintCow.class,
                pig, RenderTaintPig.class);
        for (final Map.Entry<EntityType<?>, Class<?>> entry : expected.entrySet()) {
            assertTrue(providers.containsKey(entry.getKey()),
                    "the registration must land in EntityRenderers' own map: " + entry.getKey());
            assertInstanceOf(entry.getValue(), providers.get(entry.getKey()).create(bareContext()),
                    "the stored provider must build " + entry.getValue().getSimpleName());
        }
    }

    @Test
    void theHandlerCallsTheFarmSeamWithTheLiveHolders() throws IOException {
        final String wiring = readSource("client/entity/ModEntityRenderers.java");
        assertTrue(wiring.contains("registerTaintFarm(event, CatalogTaintMobs.TAINTED_CHICKEN.get(),"),
                "the production handler must pass the live thaumcraft:taintedchicken holder");
        assertTrue(wiring.contains("CatalogTaintMobs.TAINTED_COW.get(), CatalogTaintMobs.TAINTED_PIG.get())"),
                "the production handler must pass the live cow and pig holders");
        assertTrue(wiring.contains("event.registerEntityRenderer(chicken, RenderTaintChicken::new)"),
                "the seam pairs the chicken type with RenderTaintChicken::new");
        assertTrue(wiring.contains("event.registerEntityRenderer(cow, RenderTaintCow::new)"),
                "the seam pairs the cow type with RenderTaintCow::new");
        assertTrue(wiring.contains("event.registerEntityRenderer(pig, RenderTaintPig::new)"),
                "the seam pairs the pig type with RenderTaintPig::new");
    }

    @Test
    void theFarmClassesDoNotSelfRegisterOntoTheServerSide() throws IOException {
        for (final String file : List.of("client/entity/RenderTaintChicken.java",
                "client/entity/ModelTaintChicken.java", "client/entity/RenderTaintCow.java",
                "client/entity/RenderTaintPig.java")) {
            assertTrue(!readSource(file).contains("@EventBusSubscriber"),
                    file + " must not self-register; ModEntityRenderers owns the wiring");
        }
    }

    @Test
    void theFarmRenderersRegisterNoModelLayerBecauseTheySelfBakeVanillaGeometry()
            throws Exception {
        // The mind-spider hole: the chicken/cow/pig geometry is the platform's
        // own (ClientProxy.java:443-446 hands vanilla models), so the renderers
        // bake it in their ctors and registerLayers must carry nothing for
        // them — a mod registering vanilla's layer id would collide.
        final Map<ModelLayerLocation, Supplier<net.minecraft.client.model.geom.builders.LayerDefinition>>
                layers = vanillaLayerDefinitions();
        ModEntityRenderers.registerLayers(new EntityRenderersEvent.RegisterLayerDefinitions());
        final Set<String> farmLayers = layers.keySet().stream()
                .filter(location -> {
                    final String path = location.getModel().getPath();
                    return path.contains("taint_chicken") || path.contains("taint_cow")
                            || path.contains("taint_pig");
                })
                .map(String::valueOf)
                .collect(Collectors.toSet());
        assertEquals(Set.of(), farmLayers, "the farm trio bakes no mod-owned model layer");
    }

    // ------------------------------------------------- figures as data

    @Test
    void theFarmTexturesAreTheSheetsTheReferenceNames() {
        // D-004: paths only, never bytes.
        assertEquals("thaumcraft:textures/models/chicken.png",
                RenderTaintChicken.CHICKEN_TEXTURE.toString(),
                "RenderTaintChicken.java:12");
        assertEquals("thaumcraft:textures/models/cow.png",
                RenderTaintCow.COW_TEXTURE.toString(), "RenderTaintCow.java:12");
        assertEquals("thaumcraft:textures/models/pig.png",
                RenderTaintPig.PIG_TEXTURE.toString(), "RenderTaintPig.java:12");
        assertEquals(RenderTaintChicken.CHICKEN_TEXTURE,
                new RenderTaintChicken(bareContext()).getTextureLocation(null),
                "the getter names the sheet the draw binds");
        assertEquals(RenderTaintCow.COW_TEXTURE,
                new RenderTaintCow(bareContext()).getTextureLocation(null));
        assertEquals(RenderTaintPig.PIG_TEXTURE,
                new RenderTaintPig(bareContext()).getTextureLocation(null));
    }

    @Test
    void theFarmShadowRadiiAreTheProxyConstructorFigures() throws Exception {
        // ClientProxy.java:443 (0.3F), :444 (0.7F), :446 (0.7F).
        assertEquals(0.3F, RenderTaintChicken.SHADOW_RADIUS, EPS, "ClientProxy.java:443");
        assertEquals(0.7F, RenderTaintCow.SHADOW_RADIUS, EPS, "ClientProxy.java:444");
        assertEquals(0.7F, RenderTaintPig.SHADOW_RADIUS, EPS, "ClientProxy.java:446");
        assertEquals(0.3F, shadowRadiusOf(new RenderTaintChicken(bareContext())), EPS,
                "and the built renderer carries it");
        assertEquals(0.7F, shadowRadiusOf(new RenderTaintCow(bareContext())), EPS);
        assertEquals(0.7F, shadowRadiusOf(new RenderTaintPig(bareContext())), EPS);
    }

    @Test
    void noFarmRendererAddsAPassTheReferenceDoesNotHave() throws Exception {
        // None of the three reference classes adds a second model or a layer:
        // RenderTaintChicken's only hook is the wing slot (into the model),
        // the cow's and pig's classes are texture getters and super-only
        // pass-throughs.
        assertEquals(0, layersOf(new RenderTaintChicken(bareContext())).size());
        assertEquals(0, layersOf(new RenderTaintCow(bareContext())).size());
        assertEquals(0, layersOf(new RenderTaintPig(bareContext())).size());
    }

    // ------------------------------------------------- figures as data: chicken

    @Test
    void theWingRotationIsTheReferenceFormula() {
        // RenderTaintChicken.java:27-31 — (sin(lerp(angle)) + 1) * lerp(spread).
        assertEquals(0.0F, wingRotation(ChickenFlap.REST, 0.5F), EPS, "zero state draws no wing");
        final ChickenFlap mid = new ChickenFlap(
                (float) (Math.PI / 2), (float) (Math.PI / 2), 1.0F, 1.0F, 0.9F);
        assertEquals(2.0F, wingRotation(mid, 0.0F), SIN_EPS,
                "sin(PI/2) = 1 at full spread gives 2.0");
        final ChickenFlap lerp = new ChickenFlap((float) Math.PI, 0.0F, 1.0F, 0.0F, 0.9F);
        assertEquals(1.0F, wingRotation(lerp, 1.0F), SIN_EPS, "sin(PI) = 0 gives 1.0");
        // A hand-computed mid-frame sample: angle lerps 0 -> PI/2 at pt 0.5 = PI/4,
        // spread lerps 0.5 -> 1.0 at pt 0.5 = 0.75; (sin(PI/4) + 1) * 0.75 = 1.2803301.
        final ChickenFlap sample = new ChickenFlap((float) (Math.PI / 2), 0.0F, 1.0F, 0.5F, 0.9F);
        assertEquals(1.2803301F, wingRotation(sample, 0.5F), SIN_EPS);
    }

    @Test
    void theFlapStepIsTheReferenceStateMachine() {
        // EntityTaintChicken.func_70636_d lines 66-88, pinned at hand-worked
        // samples (the reference's own arithmetic, not a re-evaluation here).
        assertEquals(ChickenFlap.REST, flapStep(ChickenFlap.REST, true),
                "a grounded, still chicken stays still (lines 67-83)");
        // Airborne from rest: spread = clamp(0 + 4*0.3) = 1.0 (lines 69-74);
        // speed floors to 1.0 then decays to 0.9 (lines 75-78); angle += 0.9*2
        // = 1.8 (line 83).
        final ChickenFlap first = flapStep(ChickenFlap.REST, false);
        assertEquals(1.8F, first.angle(), EPS, "angle += speed * 2.0F");
        assertEquals(0.0F, first.angleO(), EPS, "angleO is last tick's angle");
        assertEquals(1.0F, first.spread(), EPS, "spread clamps to 1.0");
        assertEquals(0.0F, first.spreadO(), EPS);
        assertEquals(0.9F, first.speed(), EPS, "floor 1.0 then * 0.9");
        // Second airborne tick: spread stays clamped 1.0; speed floors again
        // (0.9 < 1 -> 1 -> 0.9); angle = 1.8 + 1.8 = 3.6.
        final ChickenFlap second = flapStep(first, false);
        assertEquals(3.6F, second.angle(), EPS);
        assertEquals(1.8F, second.angleO(), EPS);
        assertEquals(1.0F, second.spread(), EPS);
        assertEquals(0.9F, second.speed(), EPS);
        // Landing: spread steps down 1.0 - 0.3 = 0.7; speed decays 0.9 * 0.9 =
        // 0.81 (no floor on ground); angle = 3.6 + 1.62 = 5.22.
        final ChickenFlap landed = flapStep(second, true);
        assertEquals(5.22F, landed.angle(), EPS);
        assertEquals(0.7F, landed.spread(), EPS);
        assertEquals(0.81F, landed.speed(), EPS);
    }

    @Test
    void theFlapFallDampIsTheReferenceMotionLaw() {
        // func_70636_d lines 79-81: falling and airborne -> motionY * 0.9.
        assertEquals(-0.9D, flapFallDamp(-1.0D, false), EPS, "falling damp");
        assertEquals(-1.0D, flapFallDamp(-1.0D, true), EPS, "on the ground nothing damps");
        assertEquals(0.5D, flapFallDamp(0.5D, false), EPS, "rising nothing damps");
    }

    // ------------------------------------------------- figures as data: sheep

    @Test
    void theSheepRendererIsAMobRendererWithExactlyTheFleecePass() throws Exception {
        // RenderTaintSheep.java:17-21 adds the wool model as the second model
        // and nothing else — exactly one layer, over ModelTaintSheep.
        assertEquals(MobRenderer.class, RenderTaintSheep.class.getSuperclass());
        assertEquals(EntityTaintSheep.class, typeArgument(RenderTaintSheep.class));
        assertEquals(ModelTaintSheep.class, modelArgument(RenderTaintSheep.class));
        final RenderTaintSheep sheep = new RenderTaintSheep(bareContext());
        assertEquals(1, layersOf(sheep).size(),
                "the fleece pass is the reference's only second model (:25-33)");
    }

    @Test
    @SuppressWarnings("unchecked")
    void firingTheSheepSeamRoutesThePairIntoTheVanillaProviderMapAndBuildsIt() throws Exception {
        final Map<EntityType<?>, EntityRendererProvider<?>> providers = vanillaProviders();
        final EntityRenderersEvent.RegisterRenderers event =
                new EntityRenderersEvent.RegisterRenderers();
        final EntityType<EntityTaintSheep> sheep =
                (EntityType<EntityTaintSheep>) (EntityType<?>) EntityType.SHEEP;
        ModEntityRenderers.registerTaintSheep(event, sheep);
        assertTrue(providers.containsKey(sheep),
                "the registration must land in EntityRenderers' own map");
        assertInstanceOf(RenderTaintSheep.class, providers.get(sheep).create(bareContext()),
                "the stored provider must build RenderTaintSheep");
    }

    @Test
    void theHandlerCallsTheSheepSeamAndBothSheepLayersReachTheLayerMap() throws Exception {
        final String wiring = readSource("client/entity/ModEntityRenderers.java");
        assertTrue(wiring.contains("registerTaintSheep(event, CatalogTaintMobs.TAINTED_SHEEP.get())"),
                "the production handler must pass the live thaumcraft:taintedsheep holder");
        assertTrue(wiring.contains("event.registerEntityRenderer(sheep, RenderTaintSheep::new)"),
                "the seam pairs the sheep type with RenderTaintSheep::new");
        assertTrue(wiring.contains("event.registerLayerDefinition(ModelTaintSheep.LAYER, ModelTaintSheep::layer)"),
                "the body geometry is registered with the client's model set");
        assertTrue(wiring.contains("event.registerLayerDefinition(ModelTaintSheepWool.LAYER, ModelTaintSheepWool::layer)"),
                "the fleece geometry is registered with the client's model set");

        final Map<ModelLayerLocation, Supplier<net.minecraft.client.model.geom.builders.LayerDefinition>>
                layers = vanillaLayerDefinitions();
        ModEntityRenderers.registerLayers(new EntityRenderersEvent.RegisterLayerDefinitions());
        assertTrue(layers.containsKey(ModelTaintSheep.LAYER),
                "the body layer must reach 21.1's layer map: " + ModelTaintSheep.LAYER);
        assertTrue(layers.containsKey(ModelTaintSheepWool.LAYER),
                "the fleece layer must reach 21.1's layer map: " + ModelTaintSheepWool.LAYER);
        // ModelTaintSheep2/1 both render head + body + four legs and nothing else.
        final Set<String> bodyParts = Set.of("head", "body", "right_front_leg",
                "left_front_leg", "right_hind_leg", "left_hind_leg");
        assertEquals(bodyParts, childrenOf(layers.get(ModelTaintSheep.LAYER).get().bakeRoot()).keySet(),
                "ModelTaintSheep2.java:14-19 + the inherited quadruped legs");
        assertEquals(bodyParts, childrenOf(layers.get(ModelTaintSheepWool.LAYER).get().bakeRoot()).keySet(),
                "ModelTaintSheep1.java:14-35");
    }

    @Test
    void theSheepTexturesAndShadowAreTheReferenceFigures() throws Exception {
        // D-004: paths only, never bytes.
        assertEquals("thaumcraft:textures/models/sheep.png",
                RenderTaintSheep.SHEEP_TEXTURE.toString(), "RenderTaintSheep.java:13");
        assertEquals("thaumcraft:textures/models/sheep_fur.png",
                RenderTaintSheep.WOOL_TEXTURE.toString(), "RenderTaintSheep.java:26");
        assertEquals(RenderTaintSheep.SHEEP_TEXTURE,
                new RenderTaintSheep(bareContext()).getTextureLocation(null));
        assertEquals(0.7F, RenderTaintSheep.SHADOW_RADIUS, EPS, "ClientProxy.java:447");
        assertEquals(0.7F, shadowRadiusOf(new RenderTaintSheep(bareContext())), EPS,
                "and the built renderer carries it");
    }

    @Test
    void theSheepHeadLawsAreTheReferenceExpressions() {
        // EntityTaintSheep.func_44003_c (lines 112-121) — the growth ramp,
        // pinned at hand-worked samples.
        assertEquals(0.0F, ModelTaintSheep.headGrowth(0, 0.5F), EPS, "idle: no growth");
        assertEquals(1.0F, ModelTaintSheep.headGrowth(20, 0.0F), EPS, "mid-bite: full");
        assertEquals(0.5F, ModelTaintSheep.headGrowth(2, 0.0F), EPS, "ramp in: (2-0)/4");
        assertEquals(0.25F, ModelTaintSheep.headGrowth(2, 1.0F), EPS, "ramp in at pt 1");
        assertEquals(0.5F, ModelTaintSheep.headGrowth(38, 0.0F), EPS, "ramp out: -(38-40)/4");
        assertEquals(0.0F, ModelTaintSheep.headGrowth(40, 0.0F), EPS, "ramp out ends at 0");
        // EntityTaintSheep.func_44002_d (lines 123-132) — the tilt.
        assertEquals(0.84326804F, ModelTaintSheep.headTilt(20, 0.0F, 0.0F), SIN_EPS,
                "PI/5 + 0.2199115*sin(0.5*28.7) at timer 20");
        assertEquals(0.53751101F, ModelTaintSheep.headTilt(36, 0.0F, 0.0F), SIN_EPS,
                "the same law at timer 36 (var2 = 1.0)");
        assertEquals(0.62831855F, ModelTaintSheep.headTilt(2, 0.0F, 0.0F), SIN_EPS,
                "ramp ticks hold PI/5");
        assertEquals(0.3F, ModelTaintSheep.headTilt(0, 0.0F, 0.3F), EPS,
                "idle: the entity's own head pitch");
    }

    @Test
    void theSheepEatingAnimationIsDormantAsInTheOriginal() throws IOException {
        // The client's sheepTimer is always 0 in the original (the goal mirror
        // of EntityTaintSheep.func_70619_bc lines 67-70 zeroes it every tick,
        // and goals only run server-side), so the ported call sites pass 0 —
        // pinned by the literal 0 in both models' setupAnim.
        final String body = readSource("client/entity/ModelTaintSheep.java");
        final String wool = readSource("client/entity/ModelTaintSheepWool.java");
        assertTrue(body.contains("headGrowth(0, 0.0F)") && body.contains("headTilt(0, 0.0F,"),
                "the body model drives the laws with the timer the client can have: 0");
        assertTrue(wool.contains("headGrowth(0, 0.0F)") && wool.contains("headTilt(0, 0.0F,"),
                "the fleece model likewise");
    }

    // ------------------------------------------------- figures as data: creeper

    @Test
    void theCreeperRendererIsAMobRendererWithNoLayersAndTheVanillaCreeperModel()
            throws Exception {
        // RenderTaintCreeper.java:20-22 super(new ModelCreeper(), 0.5F); the
        // armour pass is disabled at :73-75, so unlike the platform's
        // CreeperRenderer this one carries no flash layer.
        assertEquals(MobRenderer.class, RenderTaintCreeper.class.getSuperclass());
        assertEquals(EntityTaintCreeper.class, typeArgument(RenderTaintCreeper.class));
        assertEquals(net.minecraft.client.model.CreeperModel.class,
                modelArgument(RenderTaintCreeper.class), "ClientProxy.java:445 — new ModelCreeper()");
        assertEquals(0, layersOf(new RenderTaintCreeper(bareContext())).size(),
                "func_27007_b returns -1 for every pass — no armour, no flash layer");
        assertEquals("thaumcraft:textures/models/creeper.png",
                RenderTaintCreeper.CREEPER_TEXTURE.toString(), "RenderTaintCreeper.java:15");
        assertEquals(RenderTaintCreeper.CREEPER_TEXTURE,
                new RenderTaintCreeper(bareContext()).getTextureLocation(null));
        assertEquals(0.5F, RenderTaintCreeper.SHADOW_RADIUS, EPS, "RenderTaintCreeper.java:20-22");
        assertEquals(0.5F, shadowRadiusOf(new RenderTaintCreeper(bareContext())), EPS);
        // The dead armour sheet stays data (the pass that would bind it is off).
        assertEquals("thaumcraft:textures/entity/creeper/creeper_armor.png",
                RenderTaintCreeper.DEAD_ARMOR_TEXTURE_PATH, "RenderTaintCreeper.java:16, never bound");
    }

    @Test
    @SuppressWarnings("unchecked")
    void firingTheCreeperSeamRoutesThePairIntoTheVanillaProviderMapAndBuildsIt() throws Exception {
        final Map<EntityType<?>, EntityRendererProvider<?>> providers = vanillaProviders();
        final EntityRenderersEvent.RegisterRenderers event =
                new EntityRenderersEvent.RegisterRenderers();
        final EntityType<EntityTaintCreeper> creeper =
                (EntityType<EntityTaintCreeper>) (EntityType<?>) EntityType.CREEPER;
        ModEntityRenderers.registerTaintCreeper(event, creeper);
        assertTrue(providers.containsKey(creeper),
                "the registration must land in EntityRenderers' own map");
        assertInstanceOf(RenderTaintCreeper.class, providers.get(creeper).create(bareContext()),
                "the stored provider must build RenderTaintCreeper");
        final String wiring = readSource("client/entity/ModEntityRenderers.java");
        assertTrue(wiring.contains("registerTaintCreeper(event, CatalogTaintMobs.TAINTED_CREEPER.get())"),
                "the production handler must pass the live thaumcraft:taintedcreeper holder");
        assertTrue(wiring.contains("event.registerEntityRenderer(creeper, RenderTaintCreeper::new)"),
                "the seam pairs the creeper type with RenderTaintCreeper::new");
    }

    @Test
    void theCreeperFlashLawIsTheReferenceExpression() {
        // EntityTaintCreeper.getCreeperFlashIntensity (lines 191-193):
        // (last + (fuse - last) * pt) / 28. Hand-worked samples.
        assertEquals(0.0F, TaintCreeperAiLogic.flashIntensity(0, 0, 0.5F), EPS, "unlit");
        assertEquals(0.75F, TaintCreeperAiLogic.flashIntensity(14, 28, 0.5F), EPS,
                "(14 + 14*0.5)/28 = 0.75");
        assertEquals(1.0F, TaintCreeperAiLogic.flashIntensity(0, 28, 1.0F), EPS, "28/28");
    }

    @Test
    void theCreeperSwellScaleIsTheReferenceExpression() {
        // RenderTaintCreeper.java:26-42, pinned at hand-worked samples.
        final float[] rest = TaintCreeperAiLogic.swellScale(0.0F);
        assertEquals(1.0F, rest[0], EPS, "no flash, no swell");
        assertEquals(1.0F, rest[1], EPS);
        final float[] half = TaintCreeperAiLogic.swellScale(0.5F);
        assertEquals(1.02365530F, half[0], SIN_EPS, "x at flash 0.5");
        assertEquals(1.00757182F, half[1], SIN_EPS, "y at flash 0.5");
        final float[] full = TaintCreeperAiLogic.swellScale(1.0F);
        assertEquals(1.39291084F, full[0], SIN_EPS, "x at flash 1 (var5 = 1 + sin(100)*0.01)");
        assertEquals(1.10559833F, full[1], SIN_EPS, "y at flash 1");
        // A negative raw flash still feeds var5 (line 28 precedes the clamp):
        // var5 = 1 + sin(-100)*(-1)*0.01 = 1 - 0.00506366 = 0.99493634; var4
        // clamps to 0, so x = var5 and y = 1/var5.
        final float[] neg = TaintCreeperAiLogic.swellScale(-1.0F);
        assertEquals(0.99493634F, neg[0], SIN_EPS, "var5 rides the RAW flash");
        assertEquals(1.00508943F, neg[1], SIN_EPS);
    }

    @Test
    void theCreeperWhiteOverlayIsTheReferenceExpression() {
        // RenderTaintCreeper.java:44-63: blink gate (int)(f*10) % 2, then
        // clamp((int)(f*0.2*255), 0, 255) / 255. Hand-worked samples.
        assertEquals(0.0F, TaintCreeperAiLogic.whiteOverlay(0.0F), EPS, "gate 0 even");
        assertEquals(7 / 255.0F, TaintCreeperAiLogic.whiteOverlay(0.15F), EPS, "gate 1 odd, var6 7");
        assertEquals(0.0F, TaintCreeperAiLogic.whiteOverlay(0.25F), EPS, "gate 2 even — blink off");
        assertEquals(17 / 255.0F, TaintCreeperAiLogic.whiteOverlay(0.35F), EPS, "gate 3 odd, var6 17");
        assertEquals(50 / 255.0F, TaintCreeperAiLogic.whiteOverlay(0.99F), EPS, "gate 9 odd, var6 50");
        assertEquals(0.0F, TaintCreeperAiLogic.whiteOverlay(1.0F), EPS, "gate 10 even — blink off");
    }

    @Test
    void theCreeperFuseNowRunsOnBothSidesAsTheOriginalDoes() throws IOException {
        // func_70071_h_ gates on isEntityAlive, not isRemote: the fuse rides
        // the client (the renderer's flash input), only the blast is
        // server-gated. Pinned structurally on the entity source.
        final String src = readSource("entities/monster/EntityTaintCreeper.java");
        final String flat = src.replaceAll("\\s+", "");
        assertTrue(!flat.contains("if(this.level().isClientSide){return;}"),
                "tick() must not early-return on the client — the fuse advances on both sides");
        assertTrue(flat.contains("if(!this.level().isClientSide&&state>0&&this.timeSinceIgnited==0)"),
                "the fuse sound stays server-side");
        assertTrue(flat.contains("if(!this.level().isClientSide&&TaintCreeperAiLogic.explodedThisTick"),
                "the blast stays server-side (the !isRemote arm of line 133)");
        final int death = src.indexOf("protected void tickDeath");
        assertTrue(death > 0 && !src.substring(death, death + 400).contains("isClientSide"),
                "the death fuse (func_70069_a) carries no side gate in the original");
    }

    // ------------------------------------------------- figures as data: spider

    @Test
    void theSpiderRendererCarriesTheScaleFlipAndExactlyTheEyePass() throws Exception {
        // RenderTaintSpider.java:20-23 (model + shadow 0.5 + second model),
        // :25-27 (flip), :57-60 (scale), :33-55 (eyes).
        assertEquals(MobRenderer.class, RenderTaintSpider.class.getSuperclass());
        assertEquals(EntityTaintSpider.class, typeArgument(RenderTaintSpider.class));
        assertEquals(net.minecraft.client.model.SpiderModel.class,
                modelArgument(RenderTaintSpider.class), "RenderTaintSpider.java:21 — new ModelSpider()");
        final RenderTaintSpider spider = new RenderTaintSpider(bareContext());
        assertEquals(1, layersOf(spider).size(),
                "the second ModelSpider of :22 is the eye pass — exactly one layer");
        assertEquals("thaumcraft:textures/models/taint_spider.png",
                RenderTaintSpider.SPIDER_TEXTURE.toString(), "RenderTaintSpider.java:18");
        assertEquals("thaumcraft:textures/models/taint_spider_eyes.png",
                RenderTaintSpider.SPIDER_EYES_TEXTURE.toString(), "RenderTaintSpider.java:37");
        assertEquals(RenderTaintSpider.SPIDER_TEXTURE, spider.getTextureLocation(null));
        assertEquals(0.5F, RenderTaintSpider.SHADOW_RADIUS, EPS, "RenderTaintSpider.java:21");
        assertEquals(0.5F, shadowRadiusOf(spider), EPS);
        assertEquals(0.4F, RenderTaintSpider.SPIDER_SCALE, EPS,
                "reference EntityTaintSpider.java:36-39 — spiderScaleAmount() = 0.4F");
        assertEquals(1.25F, RenderTaintSpider.SPIDER_SCALE_Y_FACTOR, EPS,
                "RenderTaintSpider.java:59 — glScalef(f1, f1 * 1.25F, f1)");
        assertEquals(180.0F, RenderTaintSpider.DEATH_FLIP_DEGREES, EPS,
                "RenderTaintSpider.java:25-27 — 1.21.1's default is 90");
        assertEquals(net.minecraft.client.renderer.LightTexture.FULL_BRIGHT,
                RenderTaintSpider.EYES_LIGHT, "RenderTaintSpider.java:47-50 — '\\uf0f0' clamps to full");
        assertEquals(0xFFFFFFFF, RenderTaintSpider.EYES_COLOR,
                "RenderTaintSpider.java:51-52 — opaque white");
    }

    @Test
    @SuppressWarnings("unchecked")
    void firingTheSpiderSeamRoutesThePairAndTheEyePassIsTheEyesShader() throws Exception {
        final Map<EntityType<?>, EntityRendererProvider<?>> providers = vanillaProviders();
        final EntityRenderersEvent.RegisterRenderers event =
                new EntityRenderersEvent.RegisterRenderers();
        final EntityType<EntityTaintSpider> spider =
                (EntityType<EntityTaintSpider>) (EntityType<?>) EntityType.SPIDER;
        ModEntityRenderers.registerTaintSpider(event, spider);
        assertTrue(providers.containsKey(spider),
                "the registration must land in EntityRenderers' own map");
        assertInstanceOf(RenderTaintSpider.class, providers.get(spider).create(bareContext()));
        final String wiring = readSource("client/entity/ModEntityRenderers.java");
        assertTrue(wiring.contains("registerTaintSpider(event, CatalogTaintMobs.TAINT_SPIDER.get())"),
                "the production handler must pass the live thaumcraft:taintspider holder");
        assertTrue(wiring.contains("event.registerEntityRenderer(spider, RenderTaintSpider::new)"),
                "the seam pairs the spider type with RenderTaintSpider::new");
        // The eye pass: RenderType.eyes (the additive, depth-blind shader —
        // the :39-46 arms, BD-87's same delta), drawn at the pinned figures.
        final String src = readSource("client/entity/RenderTaintSpider.java");
        assertTrue(src.contains("RenderType.eyes(SPIDER_EYES_TEXTURE)"),
                "the layer's render type is the eyes shader over the ARR sheet");
        assertTrue(src.contains("poseStack.scale(SPIDER_SCALE, SPIDER_SCALE * SPIDER_SCALE_Y_FACTOR, SPIDER_SCALE)"),
                "the scale hook applies 0.4 x 0.5 x 0.4 exactly as :59");
    }

    // ------------------------------------------------- figures as data: villager

    @Test
    void theVillagerRendererIsAScaledMobRendererWithNoLayers() throws Exception {
        // RenderTaintVillager.java:16-18 (model + shadow 0.5), :39-43 (scale
        // 0.9375), :24-26 + :32-34 (armour and equipped-item passes off).
        assertEquals(MobRenderer.class, RenderTaintVillager.class.getSuperclass());
        assertEquals(EntityTaintVillager.class, typeArgument(RenderTaintVillager.class));
        assertEquals(net.minecraft.client.model.VillagerModel.class,
                modelArgument(RenderTaintVillager.class), "ClientProxy.java:448 — new ModelVillager(0.0F)");
        final RenderTaintVillager villager = new RenderTaintVillager(bareContext());
        assertEquals(0, layersOf(villager).size(),
                "func_40293_a returns -1 and func_40290_a is empty — no armour, no held item");
        assertEquals("thaumcraft:textures/models/villager.png",
                RenderTaintVillager.VILLAGER_TEXTURE.toString(), "RenderTaintVillager.java:14");
        assertEquals(RenderTaintVillager.VILLAGER_TEXTURE, villager.getTextureLocation(null));
        assertEquals(0.5F, RenderTaintVillager.SHADOW_RADIUS, EPS, "RenderTaintVillager.java:16-18");
        assertEquals(0.5F, shadowRadiusOf(villager), EPS);
        assertEquals(0.9375F, RenderTaintVillager.VILLAGER_SCALE, EPS,
                "RenderTaintVillager.java:40 — var3 = 0.9375F");
        final String src = readSource("client/entity/RenderTaintVillager.java");
        assertTrue(src.contains("poseStack.scale(VILLAGER_SCALE, VILLAGER_SCALE, VILLAGER_SCALE)"),
                "the scale hook applies the 0.9375 uniformly, as :42");
    }

    @Test
    @SuppressWarnings("unchecked")
    void firingTheVillagerSeamRoutesThePairAndTheModelHidesTheArmsPart() throws Exception {
        final Map<EntityType<?>, EntityRendererProvider<?>> providers = vanillaProviders();
        final EntityRenderersEvent.RegisterRenderers event =
                new EntityRenderersEvent.RegisterRenderers();
        final EntityType<EntityTaintVillager> villager =
                (EntityType<EntityTaintVillager>) (EntityType<?>) EntityType.VILLAGER;
        ModEntityRenderers.registerTaintVillager(event, villager);
        assertTrue(providers.containsKey(villager),
                "the registration must land in EntityRenderers' own map");
        assertInstanceOf(RenderTaintVillager.class, providers.get(villager).create(bareContext()));
        final String wiring = readSource("client/entity/ModEntityRenderers.java");
        assertTrue(wiring.contains("registerTaintVillager(event, CatalogTaintMobs.TAINTED_VILLAGER.get())"),
                "the production handler must pass the live thaumcraft:taintedvillager holder");
        assertTrue(wiring.contains("event.registerEntityRenderer(villager, RenderTaintVillager::new)"),
                "the seam pairs the villager type with RenderTaintVillager::new");
        // The 1.21.1 arms part — which the 1.7.10 ModelVillager never had —
        // is hidden on the baked tree the model is built from.
        final ModelPart root = net.minecraft.client.model.geom.builders.LayerDefinition
                .create(net.minecraft.client.model.VillagerModel.createBodyModel(), 64, 64)
                .bakeRoot();
        assertTrue(root.getChild("arms").visible, "the vanilla part starts visible");
        new ModelTaintVillager(root);
        assertTrue(!root.getChild("arms").visible,
                "ModelTaintVillager hides the arms — the reference model has none");
    }

    // ------------------------------------------------- harness helpers

    private static EntityRendererProvider.Context bareContext() {
        return new EntityRendererProvider.Context(null, null, null, null, null, null, null);
    }

    @SuppressWarnings("unchecked")
    private static Map<EntityType<?>, EntityRendererProvider<?>> vanillaProviders() throws Exception {
        final Field field = EntityRenderers.class.getDeclaredField("PROVIDERS");
        field.setAccessible(true);
        return (Map<EntityType<?>, EntityRendererProvider<?>>) field.get(null);
    }

    @SuppressWarnings("unchecked")
    private static Map<ModelLayerLocation, Supplier<net.minecraft.client.model.geom.builders.LayerDefinition>>
            vanillaLayerDefinitions() throws Exception {
        final Field field = net.neoforged.neoforge.client.ClientHooks.class
                .getDeclaredField("layerDefinitions");
        field.setAccessible(true);
        return (Map<ModelLayerLocation, Supplier<net.minecraft.client.model.geom.builders.LayerDefinition>>)
                field.get(null);
    }

    @SuppressWarnings("unchecked")
    private static List<net.minecraft.client.renderer.entity.layers.RenderLayer<?, ?>> layersOf(
            final EntityRenderer<?> renderer) throws Exception {
        for (Class<?> owner = renderer.getClass(); owner != null; owner = owner.getSuperclass()) {
            try {
                final Field field = owner.getDeclaredField("layers");
                field.setAccessible(true);
                return (List<net.minecraft.client.renderer.entity.layers.RenderLayer<?, ?>>)
                        field.get(renderer);
            } catch (NoSuchFieldException ignored) {
                // walk up: LivingEntityRenderer owns the list
            }
        }
        throw new IllegalStateException("LivingEntityRenderer.layers moved: " + renderer.getClass());
    }

    private static float shadowRadiusOf(final EntityRenderer<?> renderer) throws Exception {
        final Field field = EntityRenderer.class.getDeclaredField("shadowRadius");
        field.setAccessible(true);
        return field.getFloat(renderer);
    }

    @SuppressWarnings("unchecked")
    private static java.util.Map<String, ModelPart> childrenOf(final ModelPart part) throws Exception {
        // 1.21.1 keeps the child map private (the golem test's helper, same reason).
        final Field field = ModelPart.class.getDeclaredField("children");
        field.setAccessible(true);
        return (java.util.Map<String, ModelPart>) field.get(part);
    }

    private static Class<?> typeArgument(final Class<?> renderer) {
        final java.lang.reflect.ParameterizedType type =
                (java.lang.reflect.ParameterizedType) renderer.getGenericSuperclass();
        return (Class<?>) type.getActualTypeArguments()[0];
    }

    private static Class<?> modelArgument(final Class<?> renderer) {
        final java.lang.reflect.ParameterizedType type =
                (java.lang.reflect.ParameterizedType) renderer.getGenericSuperclass();
        final java.lang.reflect.Type model = type.getActualTypeArguments()[1];
        if (model instanceof java.lang.reflect.ParameterizedType) {
            return (Class<?>) ((java.lang.reflect.ParameterizedType) model).getRawType();
        }
        return (Class<?>) model;
    }

    /** A source file under this worktree's {@code src/main/java}. */
    private static String readSource(final String relativeToSourceRoot) throws IOException {
        final Path csv = Path.of(System.getProperty("tc.contentMappingFile", ""));
        assertTrue(Files.isRegularFile(csv), "content-mapping.csv not wired - run tests through ./gradlew test");
        final Path repoRoot = csv.getParent().getParent();
        final Path source = repoRoot.resolve(
                "src/main/java/com/jonnyutah12/thaumcraftclassic/" + relativeToSourceRoot);
        assertTrue(Files.isRegularFile(source), "expected the source at " + source);
        return Files.readString(source, StandardCharsets.UTF_8);
    }
}
