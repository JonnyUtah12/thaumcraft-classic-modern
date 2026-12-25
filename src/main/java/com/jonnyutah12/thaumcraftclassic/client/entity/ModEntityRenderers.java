package com.jonnyutah12.thaumcraftclassic.client.entity;

import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import com.jonnyutah12.thaumcraftclassic.entities.EntityItemGrate;
import com.jonnyutah12.thaumcraftclassic.entities.EntityFallingTaint;
import com.jonnyutah12.thaumcraftclassic.entities.golems.EntityGolemBase;
import com.jonnyutah12.thaumcraftclassic.entities.golems.EntityGolemBobber;
import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityBrainyZombie;
import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityCultistCleric;
import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityCultistKnight;
import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityEldritchCrab;
import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityEldritchGuardian;
import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityFireBat;
import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityGiantBrainyZombie;
import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityInhabitedZombie;
import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityPech;
import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityWisp;
import com.jonnyutah12.thaumcraftclassic.entities.monster.boss.EntityCultistLeader;
import com.jonnyutah12.thaumcraftclassic.entities.monster.boss.EntityCultistPortal;
import com.jonnyutah12.thaumcraftclassic.entities.monster.boss.EntityEldritchGolem;
import com.jonnyutah12.thaumcraftclassic.entities.monster.boss.EntityEldritchWarden;
import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityMindSpider;
import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityTaintChicken;
import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityTaintCow;
import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityTaintCreeper;
import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityTaintSheep;
import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityTaintSpider;
import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityTaintSpore;
import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityTaintSporeSwarmer;
import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityTaintSwarm;
import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityTaintVillager;
import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityTaintacle;
import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityTaintacleSmall;
import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityThaumicSlime;
import com.jonnyutah12.thaumcraftclassic.entities.monster.boss.EntityTaintacleGiant;
import com.jonnyutah12.thaumcraftclassic.entities.projectile.EntityDart;
import com.jonnyutah12.thaumcraftclassic.entities.projectile.EntityEldritchOrb;
import com.jonnyutah12.thaumcraftclassic.entities.projectile.EntityGolemOrb;
import com.jonnyutah12.thaumcraftclassic.entities.projectile.EntityPechBlast;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogCultists;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogEldritchCrab;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogEldritchGuardian;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogEntities;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogFurniture;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogGolems;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogMindSpider;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogPech;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogTaintMobs;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.world.entity.EntityType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * The golem renderer and model-layer registration — the 1.21.1 site of
 * Thaumcraft 4.2.3.5's {@code ClientProxy.registerRenderers()} golem block
 * ({@code reference/decompiled/thaumcraft/thaumcraft/client/ClientProxy.java:415}
 * for the golem, {@code :457} for the eldritch golem, {@code :411} for the
 * bobber). Card TC-M6-08-s-c2.
 *
 * <p>1.7.10 registers a renderer per entity type inside the proxy; 1.21.1
 * splits that into the two mod-bus events handled here:</p>
 * <ul>
 *   <li>{@link EntityRenderersEvent.RegisterLayerDefinitions} — all four model
 *       layers the golem renderers bake (body, damage pass, decoration,
 *       eldritch), in the reference's own order.</li>
 *   <li>{@link EntityRenderersEvent.RegisterRenderers} — the three renderers
 *       this card owns, in the proxy's own order: {@link RenderGolemBase} for
 *       {@code thaumcraft:golem}, {@link RenderEldritchGolem} for
 *       {@code thaumcraft:eldritchgolem} and {@link RenderGolemBobber} for
 *       {@code thaumcraft:golembobber}.</li>
 * </ul>
 *
 * <p><b>Why each pairing is legal.</b> 1.21.1 binds a renderer to the entity
 * type its type parameter names, so the two golem renderers pair with
 * {@code EntityType<EntityGolemBase>} and {@code EntityType<EntityEldritchGolem>}
 * — the eldritch golem is {@code Monster extends LivingEntity} in the port
 * ({@code entities/monster/EntityEldritchGolem.java:37}), exactly the shape the
 * reference's {@code RenderLiving} needed ({@code RenderEldritchGolem.java:16}).
 * {@code thaumcraft:golembobber} is {@code EntityGolemBobber extends Entity}
 * (no living base in either tree), so its renderer is a plain
 * {@code EntityRenderer}, and 1.7.10's screen-space {@code GL_LINE_STRIP} line
 * has no world-space twin (BD-42).</p>
 *
 * <p>Each handler has the two-line shape the wisp card (TC-M7-03-s) established:
 * the {@code @SubscribeEvent} method reads the live registry holders, and
 * {@link #registerLayers} / {@link #register} are the seam. {@code GolemRendererRegistrationTest} fires the real events through
 * the seam — with vanilla stand-in types, because a unit harness has the
 * registries frozen — and follows the call into 21.1's own provider map
 * ({@code EntityRenderers.PROVIDERS}) and layer-definition map
 * ({@code ClientHooks.layerDefinitions}), the two maps the client builds its
 * renderer table and its model set from.</p>
 *
 * <p>The parent card's two other projectile types — {@code thaumcraft:golemorb}
 * and {@code thaumcraft:dart} — joined this seam in the TC-M7-03-s batch-3
 * slice ({@code t_863fc1a5}), together with the pech blast, the eldritch orb
 * and the item grate: see {@link #registerProjectiles} and {@link
 * #registerItemGrate}.</p>
 *
 * <p><b>Merge note for the integrator — RESOLVED by {@code t_155b7018}.</b>
 * The unmerged {@code wt/m7-renderers} branch carried a {@code
 * ModEntityRenderers} of its own (the wisp renderer, {@code register(event,
 * CatalogEntities.WISP.get())}). This file is the same class name by design —
 * one mod has one renderer seam — and the sibling slice landed the wisp port
 * by salvage: {@code RenderWisp} (the branch's {@code EntityWispRenderer},
 * renamed to the lane's convention) is now registered through {@link
 * #registerWisp} below, so the branch's own file needs no merge — its content
 * lives here.</p>
 *
 * <p><b>The mind spider (TC-M7-03-r, kanban {@code t_32366a27}).</b> The fourth
 * renderer registered here is {@link RenderMindSpider} for
 * {@code thaumcraft:mindspider}, the reference's own pairing at
 * {@code ClientProxy.java:450} ({@code registerEntityRenderingHandler(
 * EntityMindSpider.class, new RenderMindSpider())}). It has its own seam, {@link
 * #registerMindSpider}, so the golem trio's seam and the golem card's test of it
 * stay untouched. Its geometry is <b>not</b> registered in {@link
 * #registerLayers}: the reference bakes its own {@code ModelSpider} at {@code
 * RenderMindSpider.java:22-23} and the port self-bakes the platform's
 * {@code SpiderModel.createBodyLayer()}, because that geometry's layer id is
 * vanilla's own ({@code SpiderModel.LAYER == ModelLayers.SPIDER}) — a mod
 * registering it would collide with the vanilla layer registration.</p>
 */
@EventBusSubscriber(modid = ThaumcraftClassic.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class ModEntityRenderers {

    /** The golem body layer — the {@link ModelGolem#layer()} geometry. */
    public static final ModelLayerLocation GOLEM_LAYER = ModelGolem.LAYER;
    /** The golem damage pass — the same geometry, the {@code pass = 2} copy (:54-58). */
    public static final ModelLayerLocation GOLEM_DAMAGE_LAYER = ModelGolem.DAMAGE_LAYER;
    /** The decoration layer — the {@link ModelGolemAccessories#layer()} geometry (:120). */
    public static final ModelLayerLocation GOLEM_ACCESSORIES_LAYER = ModelGolemAccessories.LAYER;
    /** The eldritch golem layer — the {@link ModelEldritchGolem#layer()} geometry (:13). */
    public static final ModelLayerLocation ELDRITCH_GOLEM_LAYER = ModelEldritchGolem.LAYER;

    @SubscribeEvent
    public static void onRegisterLayers(final EntityRenderersEvent.RegisterLayerDefinitions event) {
        registerLayers(event);
    }

    @SubscribeEvent
    public static void onRegisterRenderers(final EntityRenderersEvent.RegisterRenderers event) {
        register(event, CatalogGolems.GOLEM.get(), CatalogGolems.ELDRITCH_GOLEM.get(),
                CatalogGolems.GOLEM_BOBBER.get());
        registerMindSpider(event, CatalogMindSpider.MIND_SPIDER.get());
        registerCultists(event, CatalogCultists.CULTIST_KNIGHT.get(),
                CatalogEntities.CULTIST_LEADER.get(), CatalogCultists.CULTIST_CLERIC.get());
        registerZombies(event, CatalogEntities.BRAINY_ZOMBIE.get(),
                CatalogEntities.GIANT_BRAINY_ZOMBIE.get(), CatalogEldritchGuardian.INHABITED_ZOMBIE.get());
        registerPech(event, CatalogPech.PECH.get());
        registerEldritchBosses(event, CatalogEldritchGuardian.ELDRITCH_GUARDIAN.get(),
                CatalogEntities.ELDRITCH_WARDEN.get());
        registerCultistPortal(event, CatalogEntities.CULTIST_PORTAL.get());
        registerEldritchCrab(event, CatalogEldritchCrab.ELDRITCH_CRAB.get());
        registerWisp(event, CatalogEntities.WISP.get());
        registerFireBat(event, CatalogEntities.FIREBAT.get());
        registerTaintFarm(event, CatalogTaintMobs.TAINTED_CHICKEN.get(),
                CatalogTaintMobs.TAINTED_COW.get(), CatalogTaintMobs.TAINTED_PIG.get());
        registerTaintSheep(event, CatalogTaintMobs.TAINTED_SHEEP.get());
        registerTaintCreeper(event, CatalogTaintMobs.TAINTED_CREEPER.get());
        registerTaintSpider(event, CatalogTaintMobs.TAINT_SPIDER.get());
        registerTaintVillager(event, CatalogTaintMobs.TAINTED_VILLAGER.get());
        registerTaintacles(event, CatalogTaintMobs.TAINTACLE.get(),
                CatalogTaintMobs.TAINTACLE_TINY.get(), CatalogTaintMobs.TAINTACLE_GIANT.get());
        registerTaintSpores(event, CatalogTaintMobs.TAINT_SPORE.get(),
                CatalogTaintMobs.TAINT_SWARMER.get());
        registerTaintSwarm(event, CatalogTaintMobs.TAINT_SWARM.get());
        registerFallingTaint(event, CatalogTaintMobs.FALLING_TAINT.get());
        registerThaumicSlime(event, CatalogTaintMobs.THAUMIC_SLIME.get());
        registerProjectiles(event, CatalogGolems.GOLEM_ORB.get(), CatalogGolems.DART.get(),
                CatalogPech.PECH_BLAST.get(), CatalogEldritchCrab.ELDRITCH_ORB.get());
        registerItemGrate(event, CatalogFurniture.ENTITY_ITEM_GRATE.get());
    }

    /** The layer seam — every model layer the renderers above bake. */
    static void registerLayers(final EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(GOLEM_LAYER, ModelGolem::layer);
        event.registerLayerDefinition(GOLEM_DAMAGE_LAYER, ModelGolem::layer);
        event.registerLayerDefinition(GOLEM_ACCESSORIES_LAYER, ModelGolemAccessories::layer);
        event.registerLayerDefinition(ELDRITCH_GOLEM_LAYER, ModelEldritchGolem::layer);
        event.registerLayerDefinition(RenderCultist.LAYER, RenderCultist::layer);
        event.registerLayerDefinition(RenderBrainyZombie.LAYER, RenderBrainyZombie::layer);
        event.registerLayerDefinition(RenderInhabitedZombie.LAYER, RenderInhabitedZombie::layer);
        event.registerLayerDefinition(ModelEldritchCrab.LAYER, ModelEldritchCrab::layer);
        event.registerLayerDefinition(ModelEldritchGuardian.LAYER, ModelEldritchGuardian::layer);
        event.registerLayerDefinition(ModelPech.LAYER, ModelPech::layer);
        event.registerLayerDefinition(ModelFireBat.LAYER, ModelFireBat::layer);
        event.registerLayerDefinition(ModelTaintSheep.LAYER, ModelTaintSheep::layer);
        event.registerLayerDefinition(ModelTaintSheepWool.LAYER, ModelTaintSheepWool::layer);
        event.registerLayerDefinition(ModelTaintacle.LAYER,
                () -> ModelTaintacle.layer(ModelTaintacle.LENGTH));
        event.registerLayerDefinition(ModelTaintacle.TINY_LAYER,
                () -> ModelTaintacle.layer(ModelTaintacle.TINY_LENGTH));
        event.registerLayerDefinition(ModelTaintacle.GIANT_LAYER,
                () -> ModelTaintacle.layer(ModelTaintacle.GIANT_LENGTH));
        event.registerLayerDefinition(ModelTaintSpore.LAYER, ModelTaintSpore::layer);
        event.registerLayerDefinition(ModelTaintSporeSwarmer.LAYER, ModelTaintSporeSwarmer::layer);
    }

    /**
     * The renderer seam, paired in the reference's registration order
     * ({@code ClientProxy.java:415} the golem, {@code :457} the eldritch golem,
     * {@code :411} the bobber). Each pairing is legal on the type the parent
     * card registered: {@code EntityEldritchGolem extends Monster} is a
     * {@code LivingEntity}, so the eldritch {@code LivingEntityRenderer} binds,
     * while {@code EntityGolemBobber extends Entity} is not, which is why its
     * renderer is a plain {@code EntityRenderer} (BD-42).
     */
    static void register(final EntityRenderersEvent.RegisterRenderers event,
            final EntityType<EntityGolemBase> golem, final EntityType<EntityEldritchGolem> eldritch,
            final EntityType<EntityGolemBobber> bobber) {
        // ClientProxy.java:415 — new RenderGolemBase(new ModelGolem(false))
        event.registerEntityRenderer(golem, RenderGolemBase::new);
        // ClientProxy.java:457 — new RenderEldritchGolem(new ModelEldritchGolem(), 0.5F)
        event.registerEntityRenderer(eldritch, RenderEldritchGolem::new);
        // ClientProxy.java:411 — new RenderGolemBobber()
        event.registerEntityRenderer(bobber, RenderGolemBobber::new);
    }

    /**
     * The mind spider seam (TC-M7-03-r). {@code ClientProxy.java:450} pairs
     * {@code EntityMindSpider.class} with {@code new RenderMindSpider()} — one
     * renderer, no shadow-model argument to hand it, because 1.7.10's
     * {@code RenderLiving} constructor takes the radius and bakes its own model
     * ({@code RenderMindSpider.java:21-24}). 1.21.1 binds the renderer to the
     * type its entity parameter names, and the port registered
     * {@code thaumcraft:mindspider} as {@code EntityType<EntityMindSpider>}
     * ({@code CatalogMindSpider.MIND_SPIDER}), so the {@code MobRenderer} of
     * {@link RenderMindSpider} binds exactly as the reference's {@code
     * RenderLiving} did.
     */
    static void registerMindSpider(final EntityRenderersEvent.RegisterRenderers event,
            final EntityType<EntityMindSpider> mindspider) {
        // ClientProxy.java:450 — new RenderMindSpider()
        event.registerEntityRenderer(mindspider, RenderMindSpider::new);
    }

    /**
     * The cultist line — {@code ClientProxy.java:454-456}: knight, leader and cleric
     * all pair with {@link RenderCultist}, which picks its sheet per type.
     */
    static void registerCultists(final EntityRenderersEvent.RegisterRenderers event,
            final EntityType<EntityCultistKnight> knight, final EntityType<EntityCultistLeader> leader,
            final EntityType<EntityCultistCleric> cleric) {
        event.registerEntityRenderer(knight, RenderCultist::new);
        event.registerEntityRenderer(leader, RenderCultist::new);
        event.registerEntityRenderer(cleric, RenderCultist::new);
    }

    /**
     * The brainy-zombie line — {@code ClientProxy.java:426-428}: the plain and giant
     * brainies share {@link RenderBrainyZombie} (the giant's anger scale rides inside
     * it, exactly as the reference branches), and the inhabited zombie takes its own.
     */
    static void registerZombies(final EntityRenderersEvent.RegisterRenderers event,
            final EntityType<EntityBrainyZombie> brainy, final EntityType<EntityGiantBrainyZombie> giant,
            final EntityType<EntityInhabitedZombie> inhabited) {
        event.registerEntityRenderer(brainy, RenderBrainyZombie::new);
        event.registerEntityRenderer(giant, RenderBrainyZombie::new);
        event.registerEntityRenderer(inhabited, RenderInhabitedZombie::new);
    }

    /** {@code ClientProxy.java:429} — the pech and its three skins. */
    static void registerPech(final EntityRenderersEvent.RegisterRenderers event,
            final EntityType<EntityPech> pech) {
        event.registerEntityRenderer(pech, RenderPech::new);
    }

    /**
     * The eldritch bosses — {@code ClientProxy.java:451-452}: the guardian and the
     * warden, which the reference drew with two instances of one class and the port
     * splits into {@link RenderEldritchGuardian} and {@link RenderEldritchWarden}.
     */
    static void registerEldritchBosses(final EntityRenderersEvent.RegisterRenderers event,
            final EntityType<EntityEldritchGuardian> guardian, final EntityType<EntityEldritchWarden> warden) {
        event.registerEntityRenderer(guardian, RenderEldritchGuardian::new);
        event.registerEntityRenderer(warden, RenderEldritchWarden::new);
    }

    /** {@code ClientProxy.java:453} — the crimson portal's model-less billboard. */
    static void registerCultistPortal(final EntityRenderersEvent.RegisterRenderers event,
            final EntityType<EntityCultistPortal> portal) {
        event.registerEntityRenderer(portal, RenderCultistPortal::new);
    }

    /** {@code ClientProxy.java:459} — the eldritch crab and its overlay pass. */
    static void registerEldritchCrab(final EntityRenderersEvent.RegisterRenderers event,
            final EntityType<EntityEldritchCrab> crab) {
        event.registerEntityRenderer(crab, RenderEldritchCrab::new);
    }

    /**
     * The wisp seam (TC-M7-03-s sibling slice, kanban {@code t_155b7018}).
     * {@code ClientProxy.java:417} pairs {@code EntityWisp.class} with
     * {@code new RenderWisp()} — a model-less billboard (two camera-facing
     * quads, {@link RenderWisp}), so no model layer is registered for it.
     * The renderer is the salvage of the {@code wt/m7-renderers} branch's
     * port ({@code 4accac42}), wired here instead of that branch's own
     * {@code ModEntityRenderers} — one mod, one renderer seam.
     */
    static void registerWisp(final EntityRenderersEvent.RegisterRenderers event,
            final EntityType<EntityWisp> wisp) {
        // ClientProxy.java:417 — new RenderWisp()
        event.registerEntityRenderer(wisp, RenderWisp::new);
    }

    /**
     * The firebat seam (TC-M7-03-s sibling slice, kanban {@code t_155b7018}).
     * {@code ClientProxy.java:430} pairs {@code EntityFireBat.class} with
     * {@code new RenderFireBat()} — {@code RenderLiving(new ModelFireBat(),
     * 0.25F)} at {@code RenderFireBat.java:20}, whose geometry self-bakes on
     * {@link ModelFireBat#LAYER} (registered in {@link #registerLayers}).
     */
    static void registerFireBat(final EntityRenderersEvent.RegisterRenderers event,
            final EntityType<EntityFireBat> firebat) {
        // ClientProxy.java:430 — new RenderFireBat()
        event.registerEntityRenderer(firebat, RenderFireBat::new);
    }

    /**
     * The taint farm trio (TC-M7-03-s batch 1, kanban {@code t_ad1ec513}).
     * {@code ClientProxy.java:443} pairs {@code EntityTaintChicken} with
     * {@code new RenderTaintChicken(new ModelChicken(), 0.3F)}, {@code :444}
     * the cow with {@code new RenderTaintCow(new ModelCow(), 0.7F)} and
     * {@code :446} the pig with {@code new RenderTaintPig(new ModelPig(),
     * 0.7F)} — three vanilla-model {@code RenderLiving}s, so three bare
     * {@code MobRenderer}s over the platform's model twins. No model layer is
     * registered for any of them: each renderer self-bakes the vanilla
     * geometry (the mind spider's precedent — the layer ids are vanilla's
     * own), and the chicken's wing law rides {@link ModelTaintChicken}.
     */
    static void registerTaintFarm(final EntityRenderersEvent.RegisterRenderers event,
            final EntityType<EntityTaintChicken> chicken, final EntityType<EntityTaintCow> cow,
            final EntityType<EntityTaintCow.Pig> pig) {
        // ClientProxy.java:443 / :444 / :446
        event.registerEntityRenderer(chicken, RenderTaintChicken::new);
        event.registerEntityRenderer(cow, RenderTaintCow::new);
        event.registerEntityRenderer(pig, RenderTaintPig::new);
    }

    /**
     * The tainted sheep seam (TC-M7-03-s batch 1, kanban {@code t_ad1ec513}).
     * {@code ClientProxy.java:447} pairs {@code EntityTaintSheep} with {@code
     * new RenderTaintSheep(new ModelTaintSheep2(), new ModelTaintSheep1(),
     * 0.7F)} — the only batch-1 mob with custom geometry: the body model and
     * the fleece model are the reference's own two {@code ModelQuadruped}
     * subclasses, so both layers ({@link ModelTaintSheep#LAYER}, {@link
     * ModelTaintSheepWool#LAYER}) join {@link #registerLayers}.
     */
    static void registerTaintSheep(final EntityRenderersEvent.RegisterRenderers event,
            final EntityType<EntityTaintSheep> sheep) {
        // ClientProxy.java:447 — new RenderTaintSheep(body, wool, 0.7F)
        event.registerEntityRenderer(sheep, RenderTaintSheep::new);
    }

    /**
     * The tainted creeper seam (TC-M7-03-s batch 1, kanban {@code
     * t_ad1ec513}). {@code ClientProxy.java:445} pairs {@code
     * EntityTaintCreeper} with {@code new RenderTaintCreeper()} — the vanilla
     * creeper model with the swell-scale and white-flash hooks of {@code
     * RenderTaintCreeper.java:26-63} and the armour pass disabled ({@code
     * :73-75}), so no layer and no model layer registration.
     */
    static void registerTaintCreeper(final EntityRenderersEvent.RegisterRenderers event,
            final EntityType<EntityTaintCreeper> creeper) {
        // ClientProxy.java:445 — new RenderTaintCreeper()
        event.registerEntityRenderer(creeper, RenderTaintCreeper::new);
    }

    /**
     * The taint spider seam (TC-M7-03-s batch 1, kanban {@code t_ad1ec513}).
     * {@code ClientProxy.java:436} pairs {@code EntityTaintSpider} with
     * {@code new RenderTaintSpider()} — the mind spider's sibling: a copy of
     * the {@code RenderLiving} shape over the vanilla spider geometry (no
     * layer registration; the renderer self-bakes), with the 0.4 scale, the
     * 180° death flip and the additive eye pass of {@code
     * RenderTaintSpider.java:25-60}.
     */
    static void registerTaintSpider(final EntityRenderersEvent.RegisterRenderers event,
            final EntityType<EntityTaintSpider> spider) {
        // ClientProxy.java:436 — new RenderTaintSpider()
        event.registerEntityRenderer(spider, RenderTaintSpider::new);
    }

    /**
     * The tainted villager seam (TC-M7-03-s batch 1, kanban {@code
     * t_ad1ec513}). {@code ClientProxy.java:448} pairs {@code
     * EntityTaintVillager} with {@code new RenderTaintVillager()} — the
     * vanilla villager model at 0.9375 scale, armour and equipped-item passes
     * off ({@code RenderTaintVillager.java:24-26, 32-34}), so no layers and
     * no model layer registration (the renderer self-bakes the platform
     * mesh).
     */
    static void registerTaintVillager(final EntityRenderersEvent.RegisterRenderers event,
            final EntityType<EntityTaintVillager> villager) {
        // ClientProxy.java:448 — new RenderTaintVillager()
        event.registerEntityRenderer(villager, RenderTaintVillager::new);
    }

    /**
     * The taintacle line (TC-M7-03-s batch 2, kanban {@code t_4b450720}).
     * {@code ClientProxy.java:437-439} pairs the three types with three
     * constructions of one class — {@code new RenderTaintacle(0.6F, 10)},
     * {@code new RenderTaintacle(0.2F, 6)} and {@code new
     * RenderTaintacle(1.0F, 14)} — so the seam passes each type its own
     * {@code (shadow, length)} pair through a lambda, and the three chain
     * geometries ({@link ModelTaintacle#LAYER}, {@link
     * ModelTaintacle#TINY_LAYER}, {@link ModelTaintacle#GIANT_LAYER}) join
     * {@link #registerLayers}.
     */
    // The parameter names are part of the coverage contract: the
    // EntityRendererCoverageTest parser keys the renderer class by parameter
    // name across the whole file, so `giant` here is `giantTaintacle` — the
    // boss/elite seam already owns the bare `giant` for the giant brainy
    // zombie (RenderBrainyZombie::new above) and a reused name would
    // silently re-key that pair.
    static void registerTaintacles(final EntityRenderersEvent.RegisterRenderers event,
            final EntityType<EntityTaintacle> taintacle, final EntityType<EntityTaintacleSmall> tiny,
            final EntityType<EntityTaintacleGiant> giantTaintacle) {
        // ClientProxy.java:437 — new RenderTaintacle(0.6F, 10)
        event.registerEntityRenderer(taintacle, context -> new RenderTaintacle(context, 0.6F, 10));
        // ClientProxy.java:438 — new RenderTaintacle(0.2F, 6)
        event.registerEntityRenderer(tiny, context -> new RenderTaintacle(context, 0.2F, 6));
        // ClientProxy.java:439 — new RenderTaintacle(1.0F, 14)
        event.registerEntityRenderer(giantTaintacle, context -> new RenderTaintacle(context, 1.0F, 14));
    }

    /**
     * The spore pair (TC-M7-03-s batch 2, kanban {@code t_4b450720}).
     * {@code ClientProxy.java:440} pairs {@code EntityTaintSpore} with {@code
     * new RenderTaintSpore()} and {@code :441} the swarmer with {@code new
     * RenderTaintSporeSwarmer()} — both custom geometry, so both layers
     * ({@link ModelTaintSpore#LAYER}, {@link ModelTaintSporeSwarmer#LAYER})
     * join {@link #registerLayers}.
     */
    static void registerTaintSpores(final EntityRenderersEvent.RegisterRenderers event,
            final EntityType<EntityTaintSpore> spore, final EntityType<EntityTaintSporeSwarmer> swarmer) {
        // ClientProxy.java:440 — new RenderTaintSpore()
        event.registerEntityRenderer(spore, RenderTaintSpore::new);
        // ClientProxy.java:441 — new RenderTaintSporeSwarmer()
        event.registerEntityRenderer(swarmer, RenderTaintSporeSwarmer::new);
    }

    /**
     * The taint swarm seam (TC-M7-03-s batch 2, kanban {@code t_4b450720}).
     * {@code ClientProxy.java:442} pairs {@code EntityTaintSwarm} with {@code
     * new RenderTaintSwarm()} — a null-model, empty-draw renderer (the swarm
     * is particles), so no layer and no model layer registration.
     */
    static void registerTaintSwarm(final EntityRenderersEvent.RegisterRenderers event,
            final EntityType<EntityTaintSwarm> swarm) {
        // ClientProxy.java:442 — new RenderTaintSwarm()
        event.registerEntityRenderer(swarm, RenderTaintSwarm::new);
    }

    /**
     * The falling taint seam (TC-M7-03-s batch 2, kanban {@code
     * t_4b450720}). {@code ClientProxy.java:434} pairs {@code
     * EntityFallingTaint} with {@code new RenderFallingTaint()} — a block
     * renderer, not a model renderer, so no layer registration.
     */
    static void registerFallingTaint(final EntityRenderersEvent.RegisterRenderers event,
            final EntityType<EntityFallingTaint> fallingtaint) {
        // ClientProxy.java:434 — new RenderFallingTaint()
        event.registerEntityRenderer(fallingtaint, RenderFallingTaint::new);
    }

    /**
     * The thaumic slime seam (TC-M7-03-s batch 2, kanban {@code
     * t_4b450720}). {@code ClientProxy.java:435} pairs {@code
     * EntityThaumicSlime} with {@code new RenderThaumicSlime(new
     * ModelSlime(16), new ModelSlime(0), 0.25F)} — the vanilla slime geometry
     * with the thaumic sheet, so the renderer self-bakes the platform's
     * {@code SlimeModel} inner and outer trees and registers no layer (the
     * mind spider's rule: the layer ids are vanilla's own).
     */
    static void registerThaumicSlime(final EntityRenderersEvent.RegisterRenderers event,
            final EntityType<EntityThaumicSlime> thaumslime) {
        // ClientProxy.java:435 — new RenderThaumicSlime(new ModelSlime(16), new ModelSlime(0), 0.25F)
        event.registerEntityRenderer(thaumslime, RenderThaumicSlime::new);
    }

    /**
     * The projectile/orb family (TC-M7-03-s batch 3, kanban {@code
     * t_863fc1a5}). Four reference registration lines, four types: {@code
     * ClientProxy.java:421} pairs {@code EntityGolemOrb} with {@code new
     * RenderElectricOrb()} (the same class serves the shock orb at {@code
     * :423}, but only the golem orb is on this port's roster), {@code :432}
     * the dart with {@code new RenderDart()} — a verbatim copy of vanilla's
     * 1.7.10 arrow renderer, so the port binds the platform {@code
     * ArrowRenderer} twin through {@link RenderDart} — {@code :425} the pech
     * blast with {@code new RenderPechBlast()}, an EMPTY draw (the blast is
     * particles), and {@code :420} the eldritch orb with {@code new
     * RenderEldritchOrb()}, the twelve-triangle plus sprite-orb draw. None of
     * the four registers a model layer: none draws a model.
     */
    static void registerProjectiles(final EntityRenderersEvent.RegisterRenderers event,
            final EntityType<EntityGolemOrb> golemorb, final EntityType<EntityDart> dart,
            final EntityType<EntityPechBlast> pechblast, final EntityType<EntityEldritchOrb> eldrithchorb) {
        // ClientProxy.java:421 — new RenderElectricOrb()
        event.registerEntityRenderer(golemorb, RenderElectricOrb::new);
        // ClientProxy.java:432 — new RenderDart()
        event.registerEntityRenderer(dart, RenderDart::new);
        // ClientProxy.java:425 — new RenderPechBlast()
        event.registerEntityRenderer(pechblast, RenderPechBlast::new);
        // ClientProxy.java:420 — new RenderEldritchOrb()
        event.registerEntityRenderer(eldrithchorb, RenderEldritchOrb::new);
    }

    /**
     * The item-grate seam (TC-M7-03-s batch 3, kanban {@code t_863fc1a5}).
     * {@code ClientProxy.java:410} pairs {@code EntityItemGrate} with a bare
     * {@code new RenderItem()} — the platform's own item-entity renderer of
     * 1.7.10, not a Thaumcraft class. The honest 1.21.1 twin is therefore the
     * platform's own {@link ItemEntityRenderer}, registered directly: the
     * port's {@code EntityItemGrate extends ItemEntity} is exactly the type it
     * binds, and minting a TC subclass would add a class the reference does
     * not have. This is the roster's one declared platform twin
     * ({@code EntityRendererCoverageTest}).
     */
    static void registerItemGrate(final EntityRenderersEvent.RegisterRenderers event,
            final EntityType<EntityItemGrate> grate) {
        // ClientProxy.java:410 — new RenderItem(), the platform item renderer
        event.registerEntityRenderer(grate, ItemEntityRenderer::new);
    }

    private ModEntityRenderers() {
    }
}
