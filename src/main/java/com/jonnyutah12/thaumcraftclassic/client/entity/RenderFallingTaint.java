package com.jonnyutah12.thaumcraftclassic.client.entity;

import com.jonnyutah12.thaumcraftclassic.entities.EntityFallingTaint;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.RenderTypeHelper;
import net.neoforged.neoforge.client.model.data.ModelData;

/**
 * The falling taint renderer — {@code thaumcraft:fallingtaint} (TC-M7-03-s
 * batch 2). {@code ClientProxy.java:434} pairs {@code EntityFallingTaint}
 * with {@code new RenderFallingTaint()} — {@code RenderFallingTaint.java}
 * (60 lines, read whole) is the 1.7.10 {@code Render} twin of vanilla's
 * falling-block renderer: shadow 0.5 ({@code :21-23}), the block drawn only
 * while airborne — the draw is skipped once the cell under the entity
 * already holds the entity's block ({@code :27-30}) — and the block bound to
 * the block atlas with lighting off during the draw ({@code :33-48}).
 *
 * <p>1.21.1's twin is the platform's own {@code FallingBlockRenderer} shape:
 * the same cell guard ({@code state != level.getBlockState(cell)}), the same
 * atlas, and the model tesselated through the {@code BlockRenderDispatcher}
 * at the cell — the reference's floor(posX/Y/Z) cell ({@code :27-28, 41-43})
 * is {@link EntityFallingTaint#blockPosition()} here, and the lighting-off
 * arm is the block render types' own state in 1.21.1. The reference's
 * texture getter ({@code :57-59}) returns the never-bound steve skin; the
 * port returns the block atlas, which is what the draw actually binds —
 * filed as BD-169.</p>
 */
public class RenderFallingTaint extends EntityRenderer<EntityFallingTaint> {

    /** {@code RenderFallingTaint.java:22} — {@code field_76989_e = 0.5F}. */
    public static final float SHADOW_RADIUS = 0.5F;

    private final BlockRenderDispatcher dispatcher;

    public RenderFallingTaint(final EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = SHADOW_RADIUS;
        this.dispatcher = context.getBlockRenderDispatcher();
    }

    /** {@code :25-51} — the airborne-only block draw at the floored cell. */
    @Override
    public void render(final EntityFallingTaint entity, final float entityYaw, final float partialTicks,
            final PoseStack poseStack, final MultiBufferSource buffer, final int packedLight) {
        final BlockState state = entity.getFallingBlockState();
        if (state.getRenderShape() == RenderShape.MODEL) {
            final Level level = entity.level();
            final BlockPos cell = entity.blockPosition();   // :27-28 — floor(posX/Y/Z)
            if (state != level.getBlockState(cell)) {       // :27-30 — airborne only
                poseStack.pushPose();
                poseStack.translate(-0.5, 0.0, -0.5);
                final var model = this.dispatcher.getBlockModel(state);
                for (final RenderType renderType : model.getRenderTypes(state,
                        RandomSource.create(state.getSeed(cell)), ModelData.EMPTY)) {
                    this.dispatcher.getModelRenderer().tesselateBlock(level, model, state, cell,
                            poseStack, buffer.getBuffer(RenderTypeHelper.getMovingBlockRenderType(renderType)),
                            false, RandomSource.create(), state.getSeed(cell),
                            net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY,
                            ModelData.EMPTY, renderType);
                }
                poseStack.popPose();
                super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
            }
        }
    }

    /** {@code :33} — the draw binds the block atlas; the steve getter of {@code :58} never binds. */
    @Override
    public ResourceLocation getTextureLocation(final EntityFallingTaint entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
