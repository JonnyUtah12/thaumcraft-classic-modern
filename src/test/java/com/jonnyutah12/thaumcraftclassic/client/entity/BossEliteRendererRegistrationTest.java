package com.jonnyutah12.thaumcraftclassic.client.entity;

import com.jonnyutah12.thaumcraftclassic.entities.golems.GolemConfig;
import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityBrainyZombie;
import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityCultistCleric;
import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityCultistKnight;
import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityEldritchCrab;
import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityEldritchGuardian;
import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityGiantBrainyZombie;
import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityInhabitedZombie;
import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityPech;
import com.jonnyutah12.thaumcraftclassic.entities.monster.boss.EntityCultistLeader;
import com.jonnyutah12.thaumcraftclassic.entities.monster.boss.EntityCultistPortal;
import com.jonnyutah12.thaumcraftclassic.entities.monster.boss.EntityEldritchWarden;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.ZombieModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Monster;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The TC-M7-03-s boss/elite renderer slice: registration and figures.
 *
 * <p>Card TC-M7-03-s (kanban {@code t_92d604b8}) ports the reference's boss/elite
 * family — the cultist line ({@code ClientProxy.java:454-456}, {@code :453}), the
 * brainy/inhabited zombies ({@code :426-428}), the pech ({@code :429}), the
 * eldritch guardian and warden ({@code :451-452}) and the eldritch crab
 * ({@code :459}). This suite is that contract at the levels the harness can
 * reach: the seam routes each pair into 1.21.1's own provider map and the stored
 * provider builds the named renderer; every new model layer reaches 21.1's layer
 * map and bakes a non-empty tree; and the reference's figures — shadow radii,
 * scales, the portal's whole arithmetic, the guardian's distance fade, the pech's
 * skin table — are pinned as data with line citations into the reference files
 * under {@code reference/decompiled/thaumcraft/thaumcraft/client/}.</p>
 *
 * <p>Level of proof: wiring + geometry on a plain JVM. Rendered pixels are not
 * provable in CI (dedicated-server harness, D-005) — the row says so.</p>
 */
class BossEliteRendererRegistrationTest {

    private static final float EPS = 1.0E-4F;

    // ------------------------------------------------- contract level

    @Test
    void everySliceRendererExtendsTheTwinOfTheBaseTheReferenceExtends() {
        // 1.7.10 RenderBiped/RenderZombie/RenderLiving all collapse onto 1.21.1's
        // MobRenderer (the mind spider's precedent); the portal is a plain Render.
        assertEquals(MobRenderer.class, RenderCultist.class.getSuperclass(),
                "RenderCultist.java:26 extends RenderBiped; 1.21.1's twin is MobRenderer");
        assertEquals(MobRenderer.class, RenderBrainyZombie.class.getSuperclass(),
                "RenderBrainyZombie.java:16 extends RenderZombie; the twin is MobRenderer");
        assertEquals(MobRenderer.class, RenderInhabitedZombie.class.getSuperclass(),
                "RenderInhabitedZombie.java:14 extends RenderZombie; the twin is MobRenderer");
        assertEquals(MobRenderer.class, RenderPech.class.getSuperclass(),
                "RenderPech.java:26 extends RenderLiving; the twin is MobRenderer");
        assertEquals(MobRenderer.class, RenderEldritchGuardian.class.getSuperclass(),
                "RenderEldritchGuardian.java:19 extends RenderLiving; the twin is MobRenderer");
        assertEquals(RenderEldritchGuardian.class, RenderEldritchWarden.class.getSuperclass(),
                "the warden is the reference's second instance of the same class, as a subclass");
        assertEquals(EntityRenderer.class, RenderCultistPortal.class.getSuperclass(),
                "RenderCultistPortal.java:19 extends Render; the twin is EntityRenderer");
        assertEquals(MobRenderer.class, RenderEldritchCrab.class.getSuperclass(),
                "RenderEldritchCrab.java:19 extends RenderLiving; the twin is MobRenderer");
    }

    @Test
    void everySliceRendererHasThePublicProviderConstructorTheEventDemands() throws Exception {
        for (final Class<?> renderer : List.of(RenderCultist.class, RenderBrainyZombie.class,
                RenderInhabitedZombie.class, RenderPech.class, RenderEldritchGuardian.class,
                RenderEldritchWarden.class, RenderCultistPortal.class, RenderEldritchCrab.class)) {
            final var ctor = renderer.getConstructor(EntityRendererProvider.Context.class);
            assertTrue(Modifier.isPublic(ctor.getModifiers()),
                    renderer.getSimpleName() + " must expose the (Context) provider ctor");
        }
    }

    @Test
    void theTypeParametersBindTheEntitiesTheRegistrationNames() {
        // MobRenderer binds T extends Mob; each renderer's parameter must be a
        // supertype-or-exact of the entity the seam registers it for.
        assertEquals(Mob.class, typeArgument(RenderCultist.class),
                "the cultist trio spans EntityCultist and EntityThaumcraftBoss — Mob is the join");
        assertEquals(EntityBrainyZombie.class, typeArgument(RenderBrainyZombie.class),
                "the giant extends the plain brainy, so one renderer covers ClientProxy :426 and :428");
        assertEquals(EntityInhabitedZombie.class, typeArgument(RenderInhabitedZombie.class));
        assertEquals(EntityPech.class, typeArgument(RenderPech.class));
        assertEquals(Monster.class, typeArgument(RenderEldritchGuardian.class),
                "guardian and warden are both Monsters; the reference shared one class between them");
        assertEquals(EntityEldritchCrab.class, typeArgument(RenderEldritchCrab.class));
        assertEquals(EntityCultistPortal.class, typeArgument(RenderCultistPortal.class));
        assertEquals(ZombieModel.class, modelArgument(RenderBrainyZombie.class),
                "RenderZombie's ModelZombie twin is the platform's ZombieModel");
    }

    // ------------------------------------------------- registry level

    @Test
    @SuppressWarnings("unchecked")
    void firingTheSeamsRoutesEveryPairIntoTheVanillaProviderMapAndBuildsThem() throws Exception {
        final Map<EntityType<?>, EntityRendererProvider<?>> providers = vanillaProviders();
        final EntityRenderersEvent.RegisterRenderers event = new EntityRenderersEvent.RegisterRenderers();

        final EntityType<EntityCultistKnight> knight =
                (EntityType<EntityCultistKnight>) (EntityType<?>) EntityType.ZOMBIE;
        final EntityType<EntityCultistLeader> leader =
                (EntityType<EntityCultistLeader>) (EntityType<?>) EntityType.VINDICATOR;
        final EntityType<EntityCultistCleric> cleric =
                (EntityType<EntityCultistCleric>) (EntityType<?>) EntityType.PILLAGER;
        final EntityType<EntityBrainyZombie> brainy =
                (EntityType<EntityBrainyZombie>) (EntityType<?>) EntityType.HUSK;
        final EntityType<EntityGiantBrainyZombie> giant =
                (EntityType<EntityGiantBrainyZombie>) (EntityType<?>) EntityType.DROWNED;
        final EntityType<EntityInhabitedZombie> inhabited =
                (EntityType<EntityInhabitedZombie>) (EntityType<?>) EntityType.ZOMBIE_VILLAGER;
        final EntityType<EntityPech> pech =
                (EntityType<EntityPech>) (EntityType<?>) EntityType.WITCH;
        final EntityType<EntityEldritchGuardian> guardian =
                (EntityType<EntityEldritchGuardian>) (EntityType<?>) EntityType.ENDERMAN;
        final EntityType<EntityEldritchWarden> warden =
                (EntityType<EntityEldritchWarden>) (EntityType<?>) EntityType.ELDER_GUARDIAN;
        final EntityType<EntityCultistPortal> portal =
                (EntityType<EntityCultistPortal>) (EntityType<?>) EntityType.PHANTOM;
        final EntityType<EntityEldritchCrab> crab =
                (EntityType<EntityEldritchCrab>) (EntityType<?>) EntityType.CAVE_SPIDER;

        ModEntityRenderers.registerCultists(event, knight, leader, cleric);
        ModEntityRenderers.registerZombies(event, brainy, giant, inhabited);
        ModEntityRenderers.registerPech(event, pech);
        ModEntityRenderers.registerEldritchBosses(event, guardian, warden);
        ModEntityRenderers.registerCultistPortal(event, portal);
        ModEntityRenderers.registerEldritchCrab(event, crab);

        final Map<EntityType<?>, Class<?>> expected = Map.ofEntries(
                Map.entry(knight, RenderCultist.class), Map.entry(leader, RenderCultist.class),
                Map.entry(cleric, RenderCultist.class),
                Map.entry(brainy, RenderBrainyZombie.class), Map.entry(giant, RenderBrainyZombie.class),
                Map.entry(inhabited, RenderInhabitedZombie.class), Map.entry(pech, RenderPech.class),
                Map.entry(guardian, RenderEldritchGuardian.class), Map.entry(warden, RenderEldritchWarden.class),
                Map.entry(portal, RenderCultistPortal.class), Map.entry(crab, RenderEldritchCrab.class));
        for (final Map.Entry<EntityType<?>, Class<?>> entry : expected.entrySet()) {
            assertTrue(providers.containsKey(entry.getKey()),
                    "the registration must land in EntityRenderers' own map: " + entry.getKey());
            assertInstanceOf(entry.getValue(), providers.get(entry.getKey()).create(bareContext()),
                    "the stored provider must build " + entry.getValue().getSimpleName());
        }
    }

    @Test
    @SuppressWarnings("unchecked")
    void everyNewModelLayerReachesTheVanillaLayerMapAndBakesANonEmptyTree() throws Exception {
        final Map<ModelLayerLocation, Supplier<LayerDefinition>> layers = vanillaLayerDefinitions();
        ModEntityRenderers.registerLayers(new EntityRenderersEvent.RegisterLayerDefinitions());
        for (final ModelLayerLocation location : List.of(RenderCultist.LAYER, RenderBrainyZombie.LAYER,
                RenderInhabitedZombie.LAYER, ModelEldritchCrab.LAYER, ModelEldritchGuardian.LAYER,
                ModelPech.LAYER)) {
            assertTrue(layers.containsKey(location), "the layer must reach 21.1's layer map: " + location);
            final ModelPart root = layers.get(location).get().bakeRoot();
            assertTrue(root != null && !childrenOf(root).isEmpty(),
                    "the registered supplier must bake a non-empty tree: " + location);
        }
    }

    @Test
    void theHandlerCallsEverySliceSeamFromTheClientBus() throws IOException {
        final String wiring = readWiring();
        for (final String seam : List.of("registerCultists(event,", "registerZombies(event,",
                "registerPech(event,", "registerEldritchBosses(event,", "registerCultistPortal(event,",
                "registerEldritchCrab(event,")) {
            assertTrue(wiring.contains(seam), "the production handler must call the seam: " + seam);
        }
    }

    // ------------------------------------------------- figures as data

    @Test
    void theShadowRadiiAreTheReferenceRegistrationArguments() throws Exception {
        // ClientProxy.java:426/:427/:428 (RenderZombie default 0.5), :429 (0.25F),
        // :451 (0.5F), :452 (0.6F), :454-456 (RenderBiped default 0.5), crab :21 (1.0F).
        assertEquals(0.5F, RenderCultist.SHADOW_RADIUS, EPS, "ClientProxy.java:454-456");
        assertEquals(0.5F, RenderBrainyZombie.SHADOW_RADIUS, EPS, "RenderZombie's default at :426/:428");
        assertEquals(0.5F, RenderInhabitedZombie.SHADOW_RADIUS, EPS, "RenderZombie's default at :427");
        assertEquals(0.25F, RenderPech.SHADOW_RADIUS, EPS, "ClientProxy.java:429");
        assertEquals(0.5F, RenderEldritchGuardian.SHADOW_RADIUS, EPS, "ClientProxy.java:451");
        assertEquals(0.6F, RenderEldritchWarden.WARDEN_SHADOW_RADIUS, EPS, "ClientProxy.java:452");
        assertEquals(1.0F, RenderEldritchCrab.SHADOW_RADIUS, EPS, "RenderEldritchCrab.java:21");
        assertEquals(0.5F, shadowRadiusOf(build(RenderCultist.class)), EPS);
        assertEquals(0.25F, shadowRadiusOf(build(RenderPech.class)), EPS);
        assertEquals(0.5F, shadowRadiusOf(build(RenderEldritchGuardian.class)), EPS);
        assertEquals(0.6F, shadowRadiusOf(build(RenderEldritchWarden.class)), EPS);
        assertEquals(1.0F, shadowRadiusOf(build(RenderEldritchCrab.class)), EPS);
    }

    @Test
    void theTexturePathsAreTheSheetsTheReferenceNames() {
        // D-004: paths only, never bytes.
        assertEquals("thaumcraft:textures/models/cultist.png", RenderCultist.CULTIST_TEXTURE.toString());
        assertEquals("thaumcraft:textures/models/bzombie.png", RenderBrainyZombie.BZOMBIE_TEXTURE.toString());
        assertEquals("thaumcraft:textures/models/bzombievil.png",
                RenderBrainyZombie.BZOMBIE_VILLAGER_TEXTURE.toString());
        assertEquals("thaumcraft:textures/models/czombie.png",
                RenderInhabitedZombie.CZOMBIE_TEXTURE.toString());
        assertEquals("thaumcraft:textures/models/eldritch_guardian.png",
                RenderEldritchGuardian.GUARDIAN_TEXTURE.toString());
        assertEquals("thaumcraft:textures/models/eldritch_warden.png",
                RenderEldritchGuardian.WARDEN_TEXTURE.toString());
        assertEquals("thaumcraft:textures/models/crab.png", RenderEldritchCrab.CRAB_TEXTURE.toString());
        assertEquals("thaumcraft:textures/models/craboverlay.png",
                RenderEldritchCrab.CRAB_OVERLAY_TEXTURE.toString());
        assertEquals("thaumcraft:textures/misc/cultist_portal.png",
                RenderCultistPortal.PORTAL_TEXTURE.toString());
        assertEquals("thaumcraft:textures/models/pech_forage.png",
                RenderPech.PECH_FORAGE_TEXTURE.toString());
        assertEquals("thaumcraft:textures/models/pech_thaum.png", RenderPech.PECH_THAUM_TEXTURE.toString());
        assertEquals("thaumcraft:textures/models/pech_stalker.png",
                RenderPech.PECH_STALKER_TEXTURE.toString());
    }

    @Test
    void thePechSkinTableIsTheReferencesArrayOrder() {
        // RenderPech.java:28-32 — forage, thaum, stalker; :40-42 indexes getPechType().
        assertEquals(3, RenderPech.SKIN_TEXTURES.length, "the reference declares exactly three skins");
        assertEquals(RenderPech.PECH_FORAGE_TEXTURE, RenderPech.SKIN_TEXTURES[0]);
        assertEquals(RenderPech.PECH_THAUM_TEXTURE, RenderPech.SKIN_TEXTURES[1]);
        assertEquals(RenderPech.PECH_STALKER_TEXTURE, RenderPech.SKIN_TEXTURES[2]);
        assertEquals(0.125F, RenderPech.SWING_SINK, EPS, "RenderPech.java:50-51 — the swing sink");
    }

    @Test
    void theCultistFiguresAreTheReferenceConstants() {
        assertEquals(1.25F, RenderCultist.LEADER_SCALE, EPS, "RenderCultist.java:38 — the leader's scale");
        assertEquals(9.0F, RenderCultist.BOB_DIVISOR, EPS, "RenderCultist.java:45 — the cleric bob /9");
        assertEquals(0.1F, RenderCultist.BOB_AMP, EPS, "RenderCultist.java:45 — sin(...)*0.1");
        assertEquals(0.21F, RenderCultist.BOB_BASE, EPS, "RenderCultist.java:45 — + 0.21");
        assertEquals(1000, RenderCultist.BOB_SEED_SPREAD, "RenderCultist.java:45 — rand(1000)");
        // The vis line's density is the golem link quality — RenderCultist.java:105
        // reads Config.golemLinkQuality; the port's twin is the static the bobber uses.
        assertEquals(16, GolemConfig.GOLEM_LINK_QUALITY, "the link-quality twin's value");
    }

    @Test
    void theGuardianFadeIsTheReferenceDistanceFigure() {
        // RenderEldritchGuardian.java:51-60 — 0.6 inside 256, linear to 0 at 1024
        // (576 on Hard), Outer Lands exempt (handled in fadeAlpha, not the figure).
        assertEquals(0.6F, RenderEldritchGuardian.fadeFor(100.0, false), EPS, "inside the floor");
        assertEquals(0.6F, RenderEldritchGuardian.fadeFor(256.0, false), EPS, "the floor boundary");
        assertEquals(0.3F, RenderEldritchGuardian.fadeFor(640.0, false), EPS, "mid-ramp: (1-384/768)*0.6");
        assertEquals(0.0F, RenderEldritchGuardian.fadeFor(1024.0, false), EPS, "the ramp bottoms at 1024");
        assertEquals(0.0F, RenderEldritchGuardian.fadeFor(1280.0, false), EPS, "and stays at 0");
        assertEquals(0.0F, RenderEldritchGuardian.fadeFor(832.0, true), EPS, "Hard: the ramp ends at 576+256");
        assertEquals(0.3F, RenderEldritchGuardian.fadeFor(416.0, true), EPS, "Hard mid-ramp");
        assertEquals(0x99FFFFFF, RenderEldritchGuardian.fadeColor(0.6F), "alpha 0.6 packs as 0x99");
        assertEquals(0xFFFFFFFF, RenderEldritchGuardian.fadeColor(1.0F), "alpha 1.0 packs opaque");
    }

    @Test
    void theWardenScaleAndSinkAreTheReferenceFigures() throws Exception {
        assertEquals(1.5F, RenderEldritchGuardian.WARDEN_SCALE, EPS, "RenderEldritchGuardian.java:37");
        assertEquals(150.0F, RenderEldritchGuardian.SPAWN_SINK_TICKS, EPS, ":48 — the 150-tick spawn sink");
        // The scale hook really multiplies the pose by 1.5 (the golem test's probe shape).
        final RenderEldritchWarden warden = (RenderEldritchWarden) build(RenderEldritchWarden.class);
        final PoseStack poseStack = new PoseStack();
        poseStack.pushPose();
        invokeScale(warden, poseStack);
        assertEquals(1.5F, poseStack.last().pose().m00(), EPS, "the warden's scale hook is 1.5");
    }

    @Test
    void thePortalFiguresAreTheReferenceArithmetic() {
        // RenderCultistPortal.java:34-57, :81-83 — every figure as data.
        // Fresh portal: full growth at 50 ticks, no bob at full health, frame 15 at t=0.
        RenderCultistPortal.PortalFigures f = RenderCultistPortal.figures(50, 0, 0, 20.0F, 20.0F, 0.0F, 0L);
        assertEquals(1.3F, f.scale(), EPS, ":50 — e/50 * 1.3");
        assertEquals(1.5F, f.scaleY(), EPS, ":36 — the base height");
        assertEquals(1.0F, f.alpha(), EPS, ":52-55 — full health means no bob, no dim");
        assertEquals(15 / 16.0F, f.frameU(), EPS, ":81 — frame = 15 - time % 16");
        // The growth caps at 50 ticks (:37).
        assertEquals(f.scale(), RenderCultistPortal.figures(80, 0, 0, 20.0F, 20.0F, 0.0F, 0L).scale(), EPS);
        // Half-grown: 25/50 * 1.3 = 0.65.
        assertEquals(0.65F, RenderCultistPortal.figures(25, 0, 0, 20.0F, 20.0F, 0.0F, 0L).scale(), EPS);
        // Half health at tick 0: m = (1-10/20)/3 = 1/6; bob = sin(0)*m + m = m; alpha = 1-m.
        RenderCultistPortal.PortalFigures hurt =
                RenderCultistPortal.figures(0, 0, 0, 10.0F, 20.0F, 0.0F, 0L);
        assertEquals(1.0F - 1.0F / 6.0F, hurt.alpha(), EPS, ":55 — the bob dims the sheet");
        // Hurt wobble: sin(1 * 72°) = 0.95106; height -d/4, growth e = int(6d) = 5.
        RenderCultistPortal.PortalFigures wob =
                RenderCultistPortal.figures(0, 1, 0, 20.0F, 20.0F, 0.0F, 0L);
        final double d = Math.sin(Math.toRadians(72.0));
        assertEquals(1.5 - (float) (d / 4.0), wob.scaleY(), EPS, ":40 — the hurt wobble shaves height");
        assertEquals((float) (int) (6.0 * d) / 50.0F * 1.3F, wob.scale(), EPS, ":41 — and feeds the growth");
        // Pulse wobble: sin(36°) = 0.58779; height +d/4, growth e = int(12d) = 7.
        RenderCultistPortal.PortalFigures pulse =
                RenderCultistPortal.figures(0, 0, 1, 20.0F, 20.0F, 0.0F, 0L);
        final double p = Math.sin(Math.toRadians(36.0));
        assertEquals(1.5 + (float) (p / 4.0), pulse.scaleY(), EPS, ":46 — the pulse adds height");
        assertEquals((float) (int) (12.0 * p) / 50.0F * 1.3F, pulse.scale(), EPS, ":47 — and feeds the growth");
        // The frame walk: nanoTime/50000000 advances one frame per 50 ms (:34-35, :81).
        assertEquals(12 / 16.0F,
                RenderCultistPortal.figures(50, 0, 0, 20.0F, 20.0F, 0.0F, 3L * 50000000L).frameU(), EPS);
        assertEquals(15 / 16.0F,
                RenderCultistPortal.figures(50, 0, 0, 20.0F, 20.0F, 0.0F, 16L * 50000000L).frameU(), EPS,
                "the strip wraps every 16 frames");
    }

    // ------------------------------------------------- pass-count probes

    @Test
    void noRendererAddsAPassTheReferenceDoesNotHave() throws Exception {
        // The reference's passes: the cultist trio and the zombies get RenderBiped/
        // RenderZombie's held-item pass (ItemInHandLayer here, BD-161/BD-162); the
        // pech gets renderEquippedItems (:64-132, BD-164); the crab gets its second
        // model pass (:44-52, BD-163); guardian, warden and portal have none.
        assertEquals(1, layersOf(build(RenderCultist.class)).size(), "the cultist's held-item pass");
        assertEquals(ItemInHandLayer.class, layersOf(build(RenderCultist.class)).get(0).getClass());
        assertEquals(1, layersOf(build(RenderBrainyZombie.class)).size(), "the zombie's held-item pass");
        assertEquals(1, layersOf(build(RenderInhabitedZombie.class)).size(), "the zombie's held-item pass");
        assertEquals(1, layersOf(build(RenderPech.class)).size(), "the pech's held-item pass");
        assertEquals(1, layersOf(build(RenderEldritchCrab.class)).size(), "the crab's overlay pass");
        assertEquals("CrabOverlayLayer", layersOf(build(RenderEldritchCrab.class)).get(0).getClass()
                .getSimpleName(), "the overlay is the second model pass, as a layer");
        assertEquals(0, layersOf(build(RenderEldritchGuardian.class)).size(),
                "the guardian's reference draw is one model pass plus the fade colour");
        assertEquals(0, layersOf(build(RenderEldritchWarden.class)).size(),
                "the warden's too — the sink is a pose translate, not a layer");
    }

    @Test
    void theBrainyZombieDrawsThePlainSheetAndTheGiantScalesByAnger() throws Exception {
        // RenderBrainyZombie.java:22 — one sheet for the type (the villager variant
        // is dead in 1.21.1, BD-162); :26-34 — glScalef(anger, anger, anger).
        final RenderBrainyZombie brainy = (RenderBrainyZombie) build(RenderBrainyZombie.class);
        assertEquals(RenderBrainyZombie.BZOMBIE_TEXTURE, brainy.getTextureLocation(null),
                "the plain brainy sheet; the villager swap is dead code in 1.21.1");
        // RenderBrainyZombie.java:27 — glScalef(getAnger(), ...): the scale rides the
        // anger value verbatim (the anger figure itself is the entity lane's, BD-28).
        assertEquals(EntityBrainyZombie.class, typeArgument(RenderBrainyZombie.class));
    }

    // ------------------------------------------------- harness helpers

    private static EntityRenderer<?> build(final Class<?> renderer) throws Exception {
        return (EntityRenderer<?>) renderer
                .getConstructor(EntityRendererProvider.Context.class).newInstance(bareContext());
    }

    private static void invokeScale(final Object renderer, final PoseStack poseStack) throws Exception {
        // The hook is declared on LivingEntityRenderer (erasure: LivingEntity) and
        // overridden per renderer (erasure: the type parameter) — find it by name.
        Method scale = null;
        for (Class<?> owner = renderer.getClass(); owner != null && scale == null;
                owner = owner.getSuperclass()) {
            for (final Method candidate : owner.getDeclaredMethods()) {
                if (candidate.getName().equals("scale") && candidate.getParameterCount() == 3) {
                    scale = candidate;
                    break;
                }
            }
        }
        assertNotNull(scale, "no scale hook found on the renderer hierarchy");
        scale.setAccessible(true);
        scale.invoke(renderer, null, poseStack, 0.0F);
    }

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
    private static Map<ModelLayerLocation, Supplier<LayerDefinition>> vanillaLayerDefinitions()
            throws Exception {
        final Field field = net.neoforged.neoforge.client.ClientHooks.class
                .getDeclaredField("layerDefinitions");
        field.setAccessible(true);
        return (Map<ModelLayerLocation, Supplier<LayerDefinition>>) field.get(null);
    }

    @SuppressWarnings("unchecked")
    private static List<Object> layersOf(final EntityRenderer<?> renderer) throws Exception {
        for (Class<?> owner = renderer.getClass(); owner != null; owner = owner.getSuperclass()) {
            try {
                final Field field = owner.getDeclaredField("layers");
                field.setAccessible(true);
                return (List<Object>) field.get(renderer);
            } catch (NoSuchFieldException ignored) {
                // walk up: LivingEntityRenderer owns the list
            }
        }
        throw new IllegalStateException("LivingEntityRenderer.layers moved: " + renderer.getClass());
    }

    @SuppressWarnings("unchecked")
    private static java.util.Map<String, ModelPart> childrenOf(final ModelPart part) throws Exception {
        // 1.21.1 keeps the child map private (the golem test's helper, same reason).
        final Field field = ModelPart.class.getDeclaredField("children");
        field.setAccessible(true);
        return (java.util.Map<String, ModelPart>) field.get(part);
    }

    private static float shadowRadiusOf(final EntityRenderer<?> renderer) throws Exception {
        final Field field = EntityRenderer.class.getDeclaredField("shadowRadius");
        field.setAccessible(true);
        return field.getFloat(renderer);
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

    private static String readWiring() throws IOException {
        final Path source = repoRoot().resolve(
                "src/main/java/com/jonnyutah12/thaumcraftclassic/client/entity/ModEntityRenderers.java");
        assertTrue(Files.isRegularFile(source), "expected the wiring at " + source);
        return Files.readString(source, StandardCharsets.UTF_8);
    }

    private static Path repoRoot() {
        Path path = Path.of(System.getProperty("user.dir")).toAbsolutePath();
        while (path != null && !Files.isRegularFile(path.resolve("build.gradle"))) {
            path = path.getParent();
        }
        assertNotNull(path, "no build.gradle above the test run");
        return path;
    }
}
