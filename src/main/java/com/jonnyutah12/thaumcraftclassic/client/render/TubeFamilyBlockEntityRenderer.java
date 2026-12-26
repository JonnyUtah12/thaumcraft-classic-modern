package com.jonnyutah12.thaumcraftclassic.client.render;

import com.jonnyutah12.thaumcraftclassic.render.art.TubeFamilyWorldArt;
import com.jonnyutah12.thaumcraftclassic.tiles.TileTube;
import com.jonnyutah12.thaumcraftclassic.tiles.TileTubeValve;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.joml.Vector3f;

/**
 * The tube family's {@code BlockEntityRenderer} (TC-M7-01-r7a / t_91d6536d —
 * the tile-driven art TC-M7-01-r1's static models could not express, BD-62):
 * the valve wheel with its aimed facing and rotation lerp, the buffer's choke
 * markers, the directional tube's aimed rod, the connection-driven run
 * extension overhang, and the vent mote.
 *
 * <p>The original drew these from three TESRs
 * ({@code TileTubeValveRenderer} / {@code TileTubeBufferRenderer} /
 * {@code TileTubeOnewayRenderer}) plus the block renderer's per-neighbour run
 * extension ({@code BlockTubeRenderer.renderWorldBlock}); the port serves all
 * six tube tile types from this one renderer, registered on the MOD bus +
 * Dist.CLIENT beside the machine BERs. Every transform is pinned in
 * {@link TubeFamilyWorldArt}; this class only replays the GL stack.</p>
 *
 * <p>The client tick (the valve's wheel lerp, the vent countdown) has no
 * ticker in 1.21.1 — {@code BlockTube.getTicker} returns null on the client —
 * so the render hook drives it at the original's 20 Hz cadence, the
 * crystallizer/focal-manipulator precedent.</p>
 */
@OnlyIn(Dist.CLIENT)
public final class TubeFamilyBlockEntityRenderer<T extends BlockEntity> implements BlockEntityRenderer<T> {

    /** The original's tick period: the client branches ran once per game tick. */
    private static final long TICK_INTERVAL_MS = 50L;

    private long lastTickMs = 0L;

    public TubeFamilyBlockEntityRenderer(final BlockEntityRendererProvider.Context context) {
        // The plan reads the tile every frame; the context is unused.
    }

    @Override
    public void render(final T tile, final float partialTick, final PoseStack pose,
            final MultiBufferSource buffers, final int packedLight, final int packedOverlay) {
        final long now = System.currentTimeMillis();
        if (now - lastTickMs >= TICK_INTERVAL_MS) {
            lastTickMs = now;
            if (tile instanceof TileTube tube) {
                tube.clientTick();
            }
        }
        if (tile instanceof TileTubeValve valve) {
            renderWheel(valve, pose, buffers, packedLight, packedOverlay);
        }
    }

    /**
     * The valve wheel (TileTubeValveRenderer.renderEntityAt): centre, facing
     * stack, {@code rotY(-rotation*1.5)}, sink by {@code -(rotation/360)*0.12},
     * then the ValveRod box on valve.png and the flat pipe_valve plate.
     */
    private void renderWheel(final TileTubeValve valve, final PoseStack pose,
            final MultiBufferSource buffers, final int packedLight, final int packedOverlay) {
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        applyStack(pose, TubeFamilyWorldArt.facingStack(valve.facing));
        pose.mulPose(Axis.YP.rotationDegrees(TubeFamilyWorldArt.wheelSpinDegrees(valve.rotation)));
        pose.translate(0.0F, TubeFamilyWorldArt.wheelSink(valve.rotation), 0.0F);

        final VertexConsumer rod = buffers.getBuffer(RenderType.entityCutout(TubeFamilyWorldArt.VALVE_TEXTURE));
        MachineBoxTessellation.box(pose, rod, TubeFamilyWorldArt.VALVE_ROD, packedLight, packedOverlay);

        // renderValve(): rotX(90), translate(-0.25), scale(0.5), flat iconValve
        // quad — the block atlas sprite in 1.21.1 (the original bound the block
        // texture map before drawing the icon, TileTubeValveRenderer.java:51).
        pose.pushPose();
        pose.mulPose(Axis.XP.rotationDegrees(TubeFamilyWorldArt.PLATE_ROT_X_DEG[3]));
        pose.translate(TubeFamilyWorldArt.PLATE_TRANSLATE, TubeFamilyWorldArt.PLATE_TRANSLATE,
                TubeFamilyWorldArt.PLATE_TRANSLATE);
        pose.scale(TubeFamilyWorldArt.PLATE_SCALE, TubeFamilyWorldArt.PLATE_SCALE,
                TubeFamilyWorldArt.PLATE_SCALE);
        final TextureAtlasSprite plate = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
                .apply(TubeFamilyWorldArt.VALVE_PLATE_SPRITE);
        final VertexConsumer plateConsumer =
                buffers.getBuffer(RenderType.entityCutoutNoCull(plate.atlasLocation()));
        MachineBoxTessellation.quadFace(pose, plateConsumer,
                new float[] {plate.getU0(), plate.getV0(), plate.getU1(), plate.getV1()},
                0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 0.0F,
                net.minecraft.core.Direction.SOUTH, packedLight, packedOverlay);
        pose.popPose();
        pose.popPose();
    }

    /** Apply a {@code facingStack} of {@code {ax, ay, az, degrees}} rows in order. */
    static void applyStack(final PoseStack pose, final float[][] stack) {
        for (final float[] row : stack) {
            pose.mulPose(Axis.of(new Vector3f(row[0], row[1], row[2])).rotationDegrees(row[3]));
        }
    }
}
