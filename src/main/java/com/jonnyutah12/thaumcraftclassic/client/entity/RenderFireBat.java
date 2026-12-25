package com.jonnyutah12.thaumcraftclassic.client.entity;

import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityFireBat;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * The firebat renderer — {@code thaumcraft:firebat} (TC-M7-03-s sibling
 * slice, kanban {@code t_155b7018}).
 *
 * <p>Original: {@code thaumcraft.client.renderers.entity.RenderFireBat}
 * ({@code reference/decompiled/thaumcraft/thaumcraft/client/renderers/entity/RenderFireBat.java}),
 * the reference's pairing at {@code client/ClientProxy.java:430}
 * ({@code registerEntityRenderingHandler(EntityFireBat.class, new
 * RenderFireBat())}). {@code RenderFireBat.java:20} is
 * {@code super(new ModelFireBat(), 0.25F)} — 1.7.10's {@code RenderLiving}
 * twin is {@link MobRenderer}, and {@link ModelFireBat} self-bakes the
 * geometry.</p>
 *
 * <p><b>The three hooks.</b> {@code RenderFireBat.java:38-44}
 * ({@code preRenderCallback}) scales the model 0.35 for a plain bat and 0.6
 * for a devil or vampire ({@code :40-43}) — 1.21.1's twin is {@link #scale}.
 * {@code :46-53} ({@code rotateCorpse}) translates the body by
 * {@code sin(bodyYaw * 0.3F) * 0.1F} while flying and by {@code -0.1F} while
 * hanging, before the yaw rotation — 1.21.1's twin is {@link #setupRotations},
 * whose {@code rotationYaw} is the same interpolated body yaw in degrees.
 * Because the reference applies that translate AFTER its scale, the port
 * multiplies the translate by the same scale factor (a uniform scale and a
 * Y translate commute with the Y rotation, so the resulting matrix is the
 * reference's exactly). {@code :107-109} swaps to {@code vampirebat.png} for
 * a vampire — {@link #getTextureLocation}.</p>
 *
 * <p><b>The dead model swap is not reproduced.</b> {@code RenderFireBat.java:15}
 * initialises {@code renderedBatSize} from {@code getBatSize()} and
 * {@code :24-28} replaces the model with a vanilla {@code ModelBat} when
 * {@code getBatSize()} changes — but {@code ModelFireBat.getBatSize()} is the
 * constant 36 ({@code ModelFireBat.java:49-51}), so the branch is unreachable
 * in the original. The port pins the constant ({@link ModelFireBat#BAT_SIZE})
 * and ships no swap; recorded in {@code docs/BEHAVIORAL_DEVIATIONS.md} BD-167.</p>
 *
 * <p>Textures are referenced by path only (D-004); rendered pixels are not
 * provable on the dedicated-server harness (D-005).</p>
 */
public class RenderFireBat extends MobRenderer<EntityFireBat, ModelFireBat> {

    /** {@code RenderFireBat.java:16} — {@code rl}, the plain firebat sheet. */
    public static final ResourceLocation FIREBAT_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/models/firebat.png");
    /** {@code RenderFireBat.java:17} — {@code rl2}, the vampire sheet. */
    public static final ResourceLocation VAMPIREBAT_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("thaumcraft", "textures/models/vampirebat.png");

    /** {@code ClientProxy.java:430} via {@code RenderFireBat.java:20} — {@code 0.25F}. */
    public static final float SHADOW_RADIUS = 0.25F;
    /** {@code :41} — the plain bat's scale, {@code glScalef(0.35F, ...)}. */
    public static final float NORMAL_SCALE = 0.35F;
    /** {@code :43} — the devil/vampire scale, {@code glScalef(0.6F, ...)}. */
    public static final float BIG_SCALE = 0.6F;
    /** {@code :49} — the flying bob's yaw factor, {@code sin(par2 * 0.3F)}. */
    public static final float FLY_BOB_FREQ = 0.3F;
    /** {@code :49} — the flying bob's amplitude, {@code * 0.1F}. */
    public static final float FLY_BOB_AMP = 0.1F;
    /** {@code :51} — the hanging drop, {@code glTranslatef(0.0F, -0.1F, 0.0F)}. */
    public static final float HANG_DROP = -0.1F;

    public RenderFireBat(final EntityRendererProvider.Context context) {
        // The lane's self-baked pattern (RenderPech): the provider ctor bakes
        // ModelFireBat.layer() itself, so no client ModelSet is needed to
        // build the renderer — and the same definition is registered in
        // ModEntityRenderers.registerLayers for the client's model set.
        super(context, new ModelFireBat(ModelFireBat.layer().bakeRoot()), SHADOW_RADIUS);
    }

    /** {@code :40} — {@code !getIsDevil() && !getIsVampire()} picks the small scale. */
    public static float scaleFor(final boolean devil, final boolean vampire) {
        return !devil && !vampire ? NORMAL_SCALE : BIG_SCALE;
    }

    /** {@code :49} — the flying bob, {@code sin(bodyYawDeg * 0.3F) * 0.1F}. */
    public static float flyBob(final float bodyYawDegrees) {
        return Mth.sin(bodyYawDegrees * FLY_BOB_FREQ) * FLY_BOB_AMP;
    }

    /** {@code :38-44} — the preRenderCallback twin. */
    @Override
    protected void scale(final EntityFireBat bat, final PoseStack poseStack, final float partialTick) {
        final float scale = scaleFor(bat.getIsDevil(), bat.getIsVampire());
        poseStack.scale(scale, scale, scale);
    }

    /**
     * {@code :46-53} — the rotateCorpse twin: the bob/drop translate lands
     * before the yaw rotation, and the reference applies it inside its scale,
     * so it rides multiplied by the same factor.
     */
    @Override
    protected void setupRotations(final EntityFireBat bat, final PoseStack poseStack, final float ageInTicks,
            final float rotationYaw, final float partialTick, final float entityScale) {
        final float scale = scaleFor(bat.getIsDevil(), bat.getIsVampire());
        final float bob = bat.getIsBatHanging() ? HANG_DROP : flyBob(rotationYaw);
        poseStack.translate(0.0F, scale * bob, 0.0F);
        super.setupRotations(bat, poseStack, ageInTicks, rotationYaw, partialTick, entityScale);
    }

    /** {@code :107-109} — the vampire sheet swap; a null or plain bat takes {@code rl}. */
    @Override
    public ResourceLocation getTextureLocation(final EntityFireBat bat) {
        return bat != null && bat.getIsVampire() ? VAMPIREBAT_TEXTURE : FIREBAT_TEXTURE;
    }
}
