package com.jonnyutah12.thaumcraftclassic.client.entity;

import com.jonnyutah12.thaumcraftclassic.entities.golems.GolemConfig;
import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityCultistCleric;
import com.jonnyutah12.thaumcraftclassic.entities.monster.boss.EntityCultistLeader;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The cultist renderer — Thaumcraft 4.2.3.5
 * {@code thaumcraft.client.renderers.entity.RenderCultist}, the one renderer the
 * reference binds to three types ({@code ClientProxy.java:454} knight, {@code :455}
 * leader, {@code :456} cleric). Card TC-M7-03-s (kanban {@code t_92d604b8}).
 *
 * <p><b>Why {@code Mob}.</b> The port's cultist types are not one
 * hierarchy: {@code EntityCultistKnight}/{@code EntityCultistCleric} extend
 * {@code EntityCultist extends Monster}, but {@code EntityCultistLeader} extends
 * {@code EntityThaumcraftBoss} ({@code EntityCultistLeader.java:77}) — the same
 * sibling shape the reference had, which is why the reference could hand one
 * {@code RenderBiped} instance to all three. 1.21.1 binds a renderer to the type
 * its parameter names, and {@code MobRenderer}'s bound is {@code T extends Mob},
 * so the port parameterizes on {@code Mob} (the nearest common supertype of all
 * three) and registers the same class three times; every per-type behaviour below
 * is an {@code instanceof} test, exactly as the reference's are.</p>
 *
 * <p><b>The leader.</b> {@code :36-39} sets the boss bar and scales the model
 * 1.25×. The scale is 1.21.1's {@code scale} hook ({@link #LEADER_SCALE}); the
 * boss bar has no twin here — 1.7.10's {@code BossStatus} is a client-side bar
 * the renderer filled, while 1.21.1's bar is a {@code ServerBossEvent} the entity
 * owns, and no boss entity in this port carries one yet (deviation row).</p>
 *
 * <p><b>The cleric.</b> {@code :45-51} floats a mid-ritual cleric by
 * {@code sin((ticks + partial + val)/9)*0.1 + 0.21} with {@code val} a
 * per-entity-id random in 0..999, and {@code :54-70} then draws the vis line
 * from the hovered head to the altar ({@code func_110172_bL} = the home
 * position, +0.5/1.5/0.5). The line is the reference's {@code drawFloatyLine}
 * ({@code :76-148}) transcribed: two {@code GL_LINE_STRIP} passes of
 * {@code length = round(dist) * quality/2} segments with the cross-axis sine
 * wobble. 1.21.1 draws it through {@code RenderType.LINE_STRIP} — the same twin
 * the golem bobber's line used ({@code RenderGolemBobber.java:108-119}, BD-42):
 * untextured (the {@code wispy.png} scroll has no twin without a custom shader),
 * translucent rather than additive, and the two strips become one draw whose
 * seam is a short cross-segment at the far end (deviation row). The line is
 * dormant in a shipped world: nothing sets the ritualist flag outside the
 * gametest harness (the ritual lane owns the writer).</p>
 *
 * <p><b>Armor deferred.</b> The reference inherits {@code RenderBiped}'s armor
 * pass, and the cleric's robe boots ({@code EntityCultistCleric.java:196}) and
 * the knight's robes would draw through it. 1.21.1's {@code HumanoidArmorLayer}
 * needs a {@code ModelManager} in its constructor ({@code
 * HumanoidArmorLayer.java:42}) — a renderer that adds it cannot be built from a
 * bare provider context, which is this repo's registration-test contract — so
 * the armor pass is deferred to the armor-render lane (deviation row). The
 * held-item pass ({@code RenderBiped.renderEquippedItems}) is ported as
 * {@code ItemInHandLayer}.</p>
 *
 * <p>Textures are referenced by path only (D-004).</p>
 */
public class RenderCultist extends MobRenderer<Mob, HumanoidModel<Mob>> {

    /** {@code :25} — {@code textures/models/cultist.png}. */
    public static final ResourceLocation CULTIST_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/models/cultist.png");

    /** The cultist layer: {@code thaumcraft:entity/cultist}, {@code main}. */
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("thaumcraft", "entity/cultist"), "main");

    /** {@code :28} — {@code super(new ModelBiped(), 0.5F)}: the shadow radius. */
    public static final float SHADOW_RADIUS = 0.5F;
    /** {@code :38} — {@code glScalef(1.25F, 1.25F, 1.25F)} for the leader. */
    public static final float LEADER_SCALE = 1.25F;
    /** {@code :49} — the hover: divisor 9, amplitude 0.1, base 0.21. */
    public static final float BOB_DIVISOR = 9.0F;
    /** {@code :49} — the hover amplitude. */
    public static final float BOB_AMP = 0.1F;
    /** {@code :49} — the hover base height. */
    public static final float BOB_BASE = 0.21F;
    /** {@code :47} — the per-entity random spread: {@code new Random(id).nextInt(1000)}. */
    public static final int BOB_SEED_SPREAD = 1000;
    /** {@code :58} — the line starts at {@code y + eyeHeight * 1.2}. */
    public static final float LINE_EYE_FACTOR = 1.2F;
    /** {@code :60-62} — the altar end is {@code home + (0.5, 1.5 - bob, 0.5)}. */
    public static final double LINE_END_Y = 1.5;
    /** {@code :64} — {@code 1114129} = {@code 0x110011}: r=g=b? no — (17, 0, 17). */
    public static final int LINE_COLOR = 1114129;
    /** {@code :120} — the line alpha. */
    public static final float LINE_ALPHA = 0.8F;
    /** {@code :66} — the line speed. */
    public static final float LINE_SPEED = -0.03F;
    /** {@code :67} — the fade-in distance term: {@code min(ticks, 10) / 10}. */
    public static final float LINE_DISTANCE_CAP_TICKS = 10.0F;
    /** {@code :68} — the line width. */
    public static final float LINE_WIDTH = 0.25F;
    /** {@code :84} — the wobble time: {@code nanoTime / 30000000}. */
    public static final long LINE_TIME_DIVISOR = 30000000L;
    /** {@code :112} — the wobble phase wrap: {@code time % 32767 / 5}. */
    public static final float LINE_TIME_WRAP = 32767.0F;
    /** {@code :115-119} — the wobble: amplitude 0.5, axis divisors 4/3/2. */
    public static final float WOBBLE_AMP = 0.5F;
    /** {@code :115} — the x-wobble axis divisor (fed by the z phase). */
    public static final float WOBBLE_DIV_X = 4.0F;
    /** {@code :117} — the y-wobble axis divisor (fed by the x phase). */
    public static final float WOBBLE_DIV_Y = 3.0F;
    /** {@code :119} — the z-wobble axis divisor (fed by the y phase). */
    public static final float WOBBLE_DIV_Z = 2.0F;

    public RenderCultist(final EntityRendererProvider.Context context) {
        // :28 — the reference bakes a plain ModelBiped; 1.21.1's twin is the
        // humanoid mesh (the same mesh vanilla builds for the zombie, LayerDefinitions
        // line 121), self-baked so a bare provider context can build the renderer.
        // The 1.7.10 ModelBiped has no hat layer, so the hat part is hidden.
        this(context, new HumanoidModel<>(LayerDefinition
                .create(HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F), 64, 64).bakeRoot()));
    }

    public RenderCultist(final EntityRendererProvider.Context context, final HumanoidModel<Mob> model) {
        super(context, model, SHADOW_RADIUS);
        // The 1.7.10 ModelBiped (:28) has six parts; the humanoid mesh's hat is
        // the seventh and would double-draw the 64x32 sheet (deviation row).
        model.hat.visible = false;
        // RenderBiped.renderEquippedItems — the held wand/sword pass.
        this.addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
    }

    /** The layer geometry — the vanilla humanoid mesh, registered under the mod's id. */
    public static LayerDefinition layer() {
        return LayerDefinition.create(HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F), 64, 64);
    }

    /** {@code :31-33}. */
    @Override
    public ResourceLocation getTextureLocation(final Mob cultist) {
        return CULTIST_TEXTURE;
    }

    /** {@code :36-39} — the leader's 1.25× model scale (the boss bar: see class javadoc). */
    @Override
    protected void scale(final Mob cultist, final PoseStack poseStack, final float partialTick) {
        if (cultist instanceof EntityCultistLeader) {
            poseStack.scale(LEADER_SCALE, LEADER_SCALE, LEADER_SCALE);
        }
    }

    /**
     * {@code :42-74} — the cleric's hover around the model draw, then the vis
     * line from the hovered head to the altar. The line's world points are the
     * reference's: {@code end + (start-end)*f2 + wobble + (0,bob,0)} with
     * {@code end = altar + (0, 1.5-bob, 0)} — the {@code -bob} of {@code :61}
     * cancels the hover translate of {@code :50}, so the altar end sits at
     * {@code altar + (0,1.5,0)} and the head end rides the hover.
     */
    @Override
    public void render(final Mob cultist, final float entityYaw, final float partialTick,
            final PoseStack poseStack, final MultiBufferSource bufferSource, final int packedLight) {
        final EntityCultistCleric cleric = cultist instanceof EntityCultistCleric c ? c : null;
        final boolean ritual = cleric != null && cleric.getIsRitualist();
        final float bob = ritual ? clericBob(cleric.getId(), cleric.tickCount, partialTick) : 0.0F;
        poseStack.pushPose();
        if (ritual) {
            poseStack.translate(0.0, bob, 0.0); // :50
        }
        super.render(cultist, entityYaw, partialTick, poseStack, bufferSource, packedLight);
        if (ritual) {
            final BlockPos home = cleric.getHomePosition(); // :60-62 — func_110172_bL() = the home
            if (home != null) {
                drawRitualLine(cleric, home, bob, partialTick, poseStack, bufferSource);
            }
        }
        poseStack.popPose();
    }

    /** {@code :47-49} — the hover height of a mid-ritual cleric. */
    public static float clericBob(final int entityId, final int tickCount, final float partialTick) {
        final float c = tickCount + partialTick + ritualSeed(entityId);
        return Mth.sin(c / BOB_DIVISOR) * BOB_AMP + BOB_BASE;
    }

    /** {@code :47} — {@code new Random(entityId).nextInt(1000)}: deterministic per entity. */
    public static int ritualSeed(final int entityId) {
        return new Random(entityId).nextInt(BOB_SEED_SPREAD);
    }

    /**
     * The reference's {@code drawFloatyLine} ({@code :76-148}) in 1.21.1's line
     * type. The pose is the hovered entity pose; vertices are entity-relative.
     * The two GL strips are drawn as one LINE_STRIP run, the second reversed so
     * the seam between them is the short cross-segment at the far end.
     */
    private void drawRitualLine(final EntityCultistCleric cleric, final BlockPos home, final float bob,
            final float partialTick, final PoseStack poseStack, final MultiBufferSource bufferSource) {
        // :57-59 — start: the cleric's RAW position + eyeHeight*1.2 (the reference
        // reads field_70165_t/u/v, not the interpolated draw position).
        final Vec3 raw = cleric.position();
        final double x = raw.x;
        final double y = raw.y + cleric.getEyeHeight() * LINE_EYE_FACTOR;
        final double z = raw.z;
        // :60-62 — end: altar centre, y lowered by the hover (the cancellation).
        final double x2 = home.getX() + 0.5;
        final double y2 = home.getY() + LINE_END_Y - bob;
        final double z2 = home.getZ() + 0.5;
        final float time = (float) (System.nanoTime() / LINE_TIME_DIVISOR); // :84
        final float distance = Math.min(cleric.tickCount, LINE_DISTANCE_CAP_TICKS) / LINE_DISTANCE_CAP_TICKS; // :67
        final int quality = GolemConfig.GOLEM_LINK_QUALITY; // :105 — Config.golemLinkQuality

        final List<double[]> strip = wispyLineVertices(x, y, z, x2, y2, z2, time, distance, quality);
        final List<double[]> stripB = wispyLineVerticesB(x, y, z, x2, y2, z2, time, distance, quality);
        final Vec3 interp = cleric.getPosition(partialTick);
        poseStack.pushPose();
        final VertexConsumer line = bufferSource.getBuffer(RenderType.LINE_STRIP);
        final var matrix = poseStack.last().pose();
        final var normal = new org.joml.Vector3f((float) (x - x2), (float) (y - y2), (float) (z - z2));
        if (normal.lengthSquared() > 0.0F) {
            normal.normalize();
        }
        final int r = (LINE_COLOR >> 16) & 0xFF; // :86 — java.awt.Color components
        final int g = (LINE_COLOR >> 8) & 0xFF;
        final int b = LINE_COLOR & 0xFF;
        final int alpha = (int) (255.0F * LINE_ALPHA); // :120 — a = 0.8
        for (final double[] v : strip) {
            line.addVertex(matrix, (float) (v[0] - interp.x()), (float) (v[1] - interp.y()),
                            (float) (v[2] - interp.z()))
                    .setColor(r, g, b, alpha)
                    .setNormal(poseStack.last(), normal.x(), normal.y(), normal.z());
        }
        for (int i = stripB.size() - 1; i >= 0; i--) { // the reversed second run (see class javadoc)
            final double[] v = stripB.get(i);
            line.addVertex(matrix, (float) (v[0] - interp.x()), (float) (v[1] - interp.y()),
                            (float) (v[2] - interp.z()))
                    .setColor(r, g, b, alpha)
                    .setNormal(poseStack.last(), normal.x(), normal.y(), normal.z());
        }
        poseStack.popPose();
    }

    /**
     * {@code :109-124} — the first strip: for each segment {@code i}, the two
     * rail vertices at {@code dy - width} and {@code dy + width}. World
     * coordinates (the caller shifts to entity-relative). The {@code f2a} of
     * {@code :111-112} is computed by the reference and never read — dead, not
     * ported.
     */
    public static List<double[]> wispyLineVertices(final double x, final double y, final double z,
            final double x2, final double y2, final double z2, final float time, final float distance,
            final int quality) {
        return wispyStrip(x, y, z, x2, y2, z2, time, distance, quality, true);
    }

    /** {@code :129-144} — the second strip: rails at {@code dx -/+ width}. */
    public static List<double[]> wispyLineVerticesB(final double x, final double y, final double z,
            final double x2, final double y2, final double z2, final float time, final float distance,
            final int quality) {
        return wispyStrip(x, y, z, x2, y2, z2, time, distance, quality, false);
    }

    private static List<double[]> wispyStrip(final double x, final double y, final double z,
            final double x2, final double y2, final double z2, final float time, final float distance,
            final int quality, final boolean yRails) {
        final List<double[]> out = new ArrayList<>();
        // :92-94 — dc1: the float-cast deltas the reference uses.
        final double dc1x = (float) (x - x2);
        final double dc1y = (float) (y - y2);
        final double dc1z = (float) (z - z2);
        // :100-105 — dist, blocks, length.
        final double d3 = x - x2;
        final double d4 = y - y2;
        final double d5 = z - z2;
        final float dist = Mth.sqrt((float) (d3 * d3 + d4 * d4 + d5 * d5));
        final float blocks = Math.round(dist);
        final float length = blocks * (quality / 2.0F);
        // :109 — the loop bound is the float product, compared as the reference does.
        for (int i = 0; i <= length * distance; i++) {
            final float f2 = i / length;
            final float f3 = 1.0F - Math.abs(i - length / 2.0F) / (length / 2.0F);
            // :114-119 — the cross-axis wobble (x fed by z, y by x, z by y).
            final double dx = dc1x + Mth.sin((float) ((z % 16.0 + dist * (1.0F - f2) * quality / 2.0F
                    - time % LINE_TIME_WRAP / 5.0F) / WOBBLE_DIV_X)) * WOBBLE_AMP * f3;
            final double dy = dc1y + Mth.sin((float) ((x % 16.0 + dist * (1.0F - f2) * quality / 2.0F
                    - time % LINE_TIME_WRAP / 5.0F) / WOBBLE_DIV_Y)) * WOBBLE_AMP * f3;
            final double dz = dc1z + Mth.sin((float) ((y % 16.0 + dist * (1.0F - f2) * quality / 2.0F
                    - time % LINE_TIME_WRAP / 5.0F) / WOBBLE_DIV_Z)) * WOBBLE_AMP * f3;
            // :122-123 (strip A) / :142-143 (strip B) — the two rail vertices.
            // The reference's matrix origin is the END point, so the world point
            // is end + (dc + wobble)*f2 — the wobble terms above already carry
            // the dc1 base.
            final double bx = x2 + dx * f2;
            final double by = y2 + dy * f2;
            final double bz = z2 + dz * f2;
            if (yRails) {
                out.add(new double[]{bx, by - LINE_WIDTH, bz});
                out.add(new double[]{bx, by + LINE_WIDTH, bz});
            } else {
                out.add(new double[]{bx - LINE_WIDTH, by, bz});
                out.add(new double[]{bx + LINE_WIDTH, by, bz});
            }
        }
        return out;
    }
}
