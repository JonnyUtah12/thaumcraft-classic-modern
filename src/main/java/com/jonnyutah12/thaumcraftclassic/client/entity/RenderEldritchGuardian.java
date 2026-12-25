package com.jonnyutah12.thaumcraftclassic.client.entity;

import com.jonnyutah12.thaumcraftclassic.world.outerlands.OuterLands;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.monster.Monster;

/**
 * The eldritch guardian renderer — Thaumcraft 4.2.3.5
 * {@code thaumcraft.client.renderers.entity.RenderEldritchGuardian}, bound by the
 * reference to two types: {@code ClientProxy.java:451} pairs it with the guardian
 * at shadow 0.5 and {@code :452} with the warden at shadow 0.6. Card TC-M7-03-s
 * (kanban {@code t_92d604b8}); the warden half lives in {@link RenderEldritchWarden}.
 *
 * <p><b>Two classes, not one with {@code instanceof}.</b> The reference hands the
 * proxy's two registrations two instances of one class that differ only in the
 * shadow radius, and branches on {@code instanceof EntityEldritchWarden} inside
 * ({@code :31}, {@code :35-38}, {@code :47-48}). 1.21.1 binds a renderer per type
 * through a provider, so the port splits the same behaviour into a subclass —
 * identical figures, and each seam pair names its renderer class the way the
 * coverage test's parse requires.</p>
 *
 * <p><b>The fade.</b> {@code :42-44} enables blend with an alpha test of
 * {@code 1/255} (always passing) and {@code :65} sets {@code glColor4f(1,1,1,base)}
 * before the model draw: a guardian outside the Outer Lands fades with its
 * distance to the client viewer — {@code base = 0.6} inside 256 blocks, else
 * {@code (1 - min(d6-256, d-256)/(d6-256)) * 0.6} with {@code d6} 576 on Hard and
 * 1024 otherwise ({@code :51-60}); inside the Outer Lands it stays 1.0
 * ({@code :53-54}). 1.21.1's twin is {@link RenderType#entityTranslucent} plus a
 * vertex alpha armed in {@code prepareMobModel} — the same seam the mind spider's
 * fade uses ({@link RenderMindSpider FadeModel}).</p>
 *
 * <p><b>Not ported.</b> The {@code d3 = y - yOffset} subtraction of {@code :46} is
 * a vanilla {@code RenderLiving} artifact and 1.21.1 has no {@code yOffset} — the
 * render y it hands {@code render} is already the draw position (deviation row).
 * The warden's {@code BossStatus} line of {@code :36} is deferred with every other
 * boss bar in this lane: 1.21.1 bars are {@code ServerBossEvent}s the entity owns,
 * and no boss entity here carries one yet.</p>
 *
 * <p>Textures are referenced by path only (D-004).</p>
 */
public class RenderEldritchGuardian extends MobRenderer<Monster, ModelEldritchGuardian> {

    /** {@code :22} — {@code skin[0]}, {@code textures/models/eldritch_guardian.png}. */
    public static final ResourceLocation GUARDIAN_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/models/eldritch_guardian.png");

    /** {@code :22} — {@code skin[1]}, {@code textures/models/eldritch_warden.png}. */
    public static final ResourceLocation WARDEN_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/models/eldritch_warden.png");

    /** {@code ClientProxy.java:451} — the guardian's shadow radius. */
    public static final float SHADOW_RADIUS = 0.5F;
    /** {@code ClientProxy.java:452} — the warden's shadow radius. */
    public static final float WARDEN_SHADOW_RADIUS = 0.6F;
    /** {@code :37} — the warden's {@code glScalef(1.5F, 1.5F, 1.5F)}. */
    public static final float WARDEN_SCALE = 1.5F;
    /** {@code :48} — the warden sinks over its 150-tick spawn timer. */
    public static final float SPAWN_SINK_TICKS = 150.0F;
    /** {@code :51} — the fade's outer reach on Hard. */
    public static final double FADE_HARD_RANGE = 576.0;
    /** {@code :51} — the fade's outer reach otherwise. */
    public static final double FADE_RANGE = 1024.0;
    /** {@code :52} — inside this many blocks the alpha bottoms out. */
    public static final double FADE_INNER_RANGE = 256.0;
    /** {@code :58-60} — the floor of the distance fade. */
    public static final float FADE_MIN_ALPHA = 0.6F;

    public RenderEldritchGuardian(final EntityRendererProvider.Context context) {
        // ClientProxy.java:451 hands the model in; the port self-bakes the same mesh.
        this(context, new FadeModel(ModelEldritchGuardian.layer().bakeRoot()), SHADOW_RADIUS);
    }

    protected RenderEldritchGuardian(final EntityRendererProvider.Context context,
            final ModelEldritchGuardian model, final float shadowRadius) {
        super(context, model, shadowRadius);
    }

    /** {@code :30-32} — the guardian sheet; the warden subclass swaps it. */
    @Override
    public ResourceLocation getTextureLocation(final Monster guardian) {
        return GUARDIAN_TEXTURE;
    }

    /** {@code :42-44} — blended, alpha-tested draw: 1.21.1's translucent entity type. */
    @Override
    public RenderType getRenderType(final Monster guardian, final boolean bodyVisible,
            final boolean translucent, final boolean glowing) {
        if (bodyVisible && !translucent && !glowing) {
            return RenderType.entityTranslucent(getTextureLocation(guardian));
        }
        return super.getRenderType(guardian, bodyVisible, translucent, glowing);
    }

    /** {@code :45-65} — the guardian's distance fade, read off the client viewer. */
    protected float fadeAlpha(final Monster guardian) {
        if (guardian.level().dimension() == OuterLands.OUTER_LANDS) {
            return 1.0F; // :53-54 — in its own realm the guardian is always solid
        }
        final var viewer = Minecraft.getInstance().player;
        if (viewer == null) {
            return 1.0F;
        }
        final var v = viewer.position();
        final double distance = Math.sqrt(guardian.distanceToSqr(v.x, v.y, v.z)); // :56 func_70092_e
        return fadeFor(distance, guardian.level().getDifficulty() == Difficulty.HARD); // :51
    }

    /** {@code :57-60} — the pure figure: alpha as a function of distance and difficulty. */
    public static float fadeFor(final double distance, final boolean hard) {
        final double outer = hard ? FADE_HARD_RANGE : FADE_RANGE;
        if (distance < FADE_INNER_RANGE) {
            return FADE_MIN_ALPHA;
        }
        return (float) (1.0 - Math.min(outer - FADE_INNER_RANGE, distance - FADE_INNER_RANGE)
                / (outer - FADE_INNER_RANGE)) * FADE_MIN_ALPHA;
    }

    /** The fade as 1.21.1's vertex colour: white at the frame's alpha. */
    public static int fadeColor(final float alpha) {
        return ((int) (alpha * 255.0F) << 24) | 0xFFFFFF;
    }

    /** The guardian mesh with the {@code :65} alpha armed per frame (mind-spider seam). */
    static final class FadeModel extends ModelEldritchGuardian {

        private boolean armed;
        private int fadeColor;

        FadeModel(final ModelPart root) {
            super(root);
        }

        void arm(final float alpha) {
            this.fadeColor = fadeColor(alpha);
            this.armed = true;
        }

        @Override
        public void renderToBuffer(final PoseStack poseStack, final VertexConsumer buffer, final int packedLight,
                final int packedOverlay, final int color) {
            super.renderToBuffer(poseStack, buffer, packedLight, packedOverlay, this.armed ? this.fadeColor : color);
            this.armed = false;
        }
    }

    @Override
    public void render(final Monster guardian, final float entityYaw, final float partialTick,
            final PoseStack poseStack, final MultiBufferSource bufferSource, final int packedLight) {
        if (this.model instanceof FadeModel fade) {
            fade.arm(this.fadeAlpha(guardian));
        }
        super.render(guardian, entityYaw, partialTick, poseStack, bufferSource, packedLight);
    }
}
