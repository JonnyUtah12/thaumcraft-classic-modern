package com.jonnyutah12.thaumcraftclassic.client.render;

import com.jonnyutah12.thaumcraftclassic.aspect.EssentiaTransportHelper;
import com.jonnyutah12.thaumcraftclassic.client.fx.TcEffects;
import com.jonnyutah12.thaumcraftclassic.client.fx.TcFxPlans;
import com.jonnyutah12.thaumcraftclassic.render.art.TubeFamilyWorldArt;
import com.jonnyutah12.thaumcraftclassic.tiles.TileTube;
import com.jonnyutah12.thaumcraftclassic.tiles.TileTubeBuffer;
import com.jonnyutah12.thaumcraftclassic.tiles.TileTubeOneway;
import com.jonnyutah12.thaumcraftclassic.tiles.TileTubeValve;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.Level;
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
 * crystallizer/focal-manipulator precedent. Unlike those one-per-base machines
 * the tubes are dense, so the gate is per tile (the BER instance is shared by
 * every tile of a type; one wall-clock stamp per tile keeps each tube on its
 * own 20 Hz schedule).</p>
 */
@OnlyIn(Dist.CLIENT)
public final class TubeFamilyBlockEntityRenderer<T extends BlockEntity> implements BlockEntityRenderer<T> {

    /** The original's tick period: the client branches ran once per game tick. */
    private static final long TICK_INTERVAL_MS = 50L;

    /** {@code FXVent.setHeading(dir, 0.125F, 5.0F)}'s spread (the crystallizer's value). */
    private static final double VENT_SPREAD = 5.0;

    /** Per-tile wall-clock stamp of the last driven client tick. */
    private final WeakHashMap<BlockEntity, Long> lastTickMs = new WeakHashMap<>();

    public TubeFamilyBlockEntityRenderer(final BlockEntityRendererProvider.Context context) {
        // The plan reads the tile every frame; the context is unused.
    }

    @Override
    public void render(final T tile, final float partialTick, final PoseStack pose,
            final MultiBufferSource buffers, final int packedLight, final int packedOverlay) {
        final long now = System.currentTimeMillis();
        final Long stamp = lastTickMs.get(tile);
        final boolean ticked = stamp == null || now - stamp >= TICK_INTERVAL_MS;
        if (ticked) {
            lastTickMs.put(tile, now);
            if (tile instanceof TileTube tube) {
                tube.clientTick();
                // The original decremented and drew in the same client tick:
                // the mote rides while the counter is still live after the
                // decrement (TileTube.java:89-92, :112-130).
                if (tube.venting > 0) {
                    spawnVent(tube);
                }
            }
        }
        if (tile instanceof TileTubeValve valve) {
            renderWheel(valve, pose, buffers, packedLight, packedOverlay);
        }
        if (tile instanceof TileTubeBuffer buffer) {
            renderChokeMarkers(buffer, pose, buffers, packedLight, packedOverlay);
        }
        if (tile instanceof TileTubeOneway oneway) {
            renderAimedArrow(oneway, pose, buffers, packedLight, packedOverlay);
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

    /**
     * The buffer's choke markers (TileTubeBufferRenderer.renderEntityAt): per
     * choked + open + connectable side, the ValveRod box on the
     * {@code dir.getOpposite()} facing stack, scaled 1.2/1.0/1.2 and dropped
     * 0.5, red when the side is closed ({@code choked == 2}) else blue.
     */
    private void renderChokeMarkers(final TileTubeBuffer buffer, final PoseStack pose,
            final MultiBufferSource buffers, final int packedLight, final int packedOverlay) {
        final Level level = buffer.getLevel();
        if (level == null) {
            return;
        }
        final VertexConsumer rod = buffers.getBuffer(RenderType.entityCutout(TubeFamilyWorldArt.VALVE_TEXTURE));
        for (final Direction dir : Direction.values()) {
            if (buffer.chokedSides[dir.ordinal()] != 0 && buffer.openSides[dir.ordinal()]
                    && EssentiaTransportHelper.getConnectableTile(level, buffer.getBlockPos(), dir) != null) {
                pose.pushPose();
                pose.translate(0.5F, 0.5F, 0.5F);
                applyStack(pose, TubeFamilyWorldArt.facingStack(dir.getOpposite()));
                pose.pushPose();
                final float[] tint = buffer.chokedSides[dir.ordinal()] == 2
                        ? TubeFamilyWorldArt.MARKER_COLOR_CLOSED
                        : TubeFamilyWorldArt.MARKER_COLOR_CHOKED;
                pose.scale(TubeFamilyWorldArt.MARKER_SCALE[0], TubeFamilyWorldArt.MARKER_SCALE[1],
                        TubeFamilyWorldArt.MARKER_SCALE[2]);
                pose.translate(0.0F, TubeFamilyWorldArt.MARKER_DROP_Y, 0.0F);
                MachineBoxTessellation.box(pose, rod, TubeFamilyWorldArt.VALVE_ROD,
                        packedLight, packedOverlay, tint[0], tint[1], tint[2]);
                pose.popPose();
                pose.popPose();
            }
        }
    }

    /**
     * The directional tube's aimed arrow (TileTubeOnewayRenderer): three
     * ValveRod rods stacked downward, tinted (0.45, 0.5, 1.0), drawn whenever
     * the source side (opposite the aim) has a connectable tile.
     */
    private void renderAimedArrow(final TileTubeOneway oneway, final PoseStack pose,
            final MultiBufferSource buffers, final int packedLight, final int packedOverlay) {
        final Level level = oneway.getLevel();
        if (level != null && EssentiaTransportHelper.getConnectableTile(
                level, oneway.getBlockPos(), oneway.facing.getOpposite()) == null) {
            return;
        }
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        applyStack(pose, TubeFamilyWorldArt.facingStack(oneway.facing));
        pose.pushPose();
        pose.scale(TubeFamilyWorldArt.ONEWAY_SCALE[0], TubeFamilyWorldArt.ONEWAY_SCALE[1],
                TubeFamilyWorldArt.ONEWAY_SCALE[2]);
        pose.translate(0.0F, TubeFamilyWorldArt.ONEWAY_FIRST_DROP_Y, 0.0F);
        final VertexConsumer rod = buffers.getBuffer(RenderType.entityCutout(TubeFamilyWorldArt.VALVE_TEXTURE));
        for (int i = 0; i < TubeFamilyWorldArt.ONEWAY_ROD_COUNT; i++) {
            MachineBoxTessellation.box(pose, rod, TubeFamilyWorldArt.VALVE_ROD, packedLight, packedOverlay,
                    TubeFamilyWorldArt.ONEWAY_COLOR[0], TubeFamilyWorldArt.ONEWAY_COLOR[1],
                    TubeFamilyWorldArt.ONEWAY_COLOR[2]);
            pose.translate(0.0F, TubeFamilyWorldArt.ONEWAY_ROD_STEP_Y, 0.0F);
        }
        pose.popPose();
        pose.popPose();
    }

    /**
     * The original's per-client-tick vent mote (TileTube.java:112-130): the
     * cell centre with the seeded throw direction — a fresh {@code Random}
     * from {@code hashCode() * 4} every tick, so the burst direction is stable
     * per tile — through the {@code FXVent} port in the fizz event's colour.
     */
    private void spawnVent(final TileTube tube) {
        final Level level = tube.getLevel();
        if (level == null) {
            return;
        }
        final double[] v = TubeFamilyWorldArt.ventVelocity(tube.hashCode() * 4);
        final var pos = tube.getBlockPos();
        TcEffects.spawn(level, TcFxPlans.vent(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                v[0], v[1], v[2], VENT_SPREAD, tube.ventColor, level.getRandom()));
    }

    /** Apply a {@code facingStack} of {@code {ax, ay, az, degrees}} rows in order. */
    static void applyStack(final PoseStack pose, final float[][] stack) {
        for (final float[] row : stack) {
            pose.mulPose(Axis.of(new Vector3f(row[0], row[1], row[2])).rotationDegrees(row[3]));
        }
    }
}
