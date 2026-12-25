package com.jonnyutah12.thaumcraftclassic.client.entity;

import com.jonnyutah12.thaumcraftclassic.entities.monster.boss.EntityEldritchWarden;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.Monster;

/**
 * The eldritch warden half of the reference's {@code RenderEldritchGuardian} —
 * the instance {@code ClientProxy.java:452} pairs with {@code EntityEldritchWarden}
 * at shadow 0.6. Card TC-M7-03-s (kanban {@code t_92d604b8}).
 *
 * <p>The reference's three warden branches, as a subclass: the sheet of {@code :31}
 * is {@link RenderEldritchGuardian#WARDEN_TEXTURE}; the {@code glScalef(1.5F, …)}
 * of {@code :37} rides 1.21.1's {@code scale} hook; and the sink of {@code :47-48}
 * — {@code d3 -= height * getSpawnTimer()/150}, the warden rising through the
 * floor while its spawn timer counts down — becomes a pose translate. The warden
 * branch of {@code :47} skips the distance fade entirely, so this renderer draws
 * with a plain (never-faded) mesh at full alpha. The {@code BossStatus} line of
 * {@code :36} is deferred with every other boss bar in this lane (deviation row,
 * see {@link RenderEldritchGuardian}).</p>
 */
public class RenderEldritchWarden extends RenderEldritchGuardian {

    public RenderEldritchWarden(final EntityRendererProvider.Context context) {
        // :452 — new RenderEldritchGuardian(new ModelEldritchGuardian(), 0.6F). The
        // warden never fades (:47 skips the fade branch), so it takes the plain mesh.
        super(context, new ModelEldritchGuardian(ModelEldritchGuardian.layer().bakeRoot()),
                WARDEN_SHADOW_RADIUS);
    }

    /** {@code :31} — {@code entity instanceof EntityEldritchWarden ? skin[1] : skin[0]}. */
    @Override
    public ResourceLocation getTextureLocation(final Monster warden) {
        return WARDEN_TEXTURE;
    }

    /** {@code :35-38} — the warden's 1.5× model scale. */
    @Override
    protected void scale(final Monster warden, final PoseStack poseStack, final float partialTick) {
        poseStack.scale(WARDEN_SCALE, WARDEN_SCALE, WARDEN_SCALE);
    }

    /** {@code :47-48} — the spawn-timer sink; the warden's alpha stays 1.0. */
    @Override
    public void render(final Monster entity, final float entityYaw, final float partialTick,
            final PoseStack poseStack, final MultiBufferSource bufferSource, final int packedLight) {
        if (entity instanceof EntityEldritchWarden warden) {
            poseStack.pushPose();
            poseStack.translate(0.0, -entity.getBbHeight() * warden.getSpawnTimer() / SPAWN_SINK_TICKS, 0.0);
            super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
            poseStack.popPose();
        } else {
            super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
        }
    }
}
