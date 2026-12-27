package com.jonnyutah12.thaumcraftclassic.client.render;

import com.jonnyutah12.thaumcraftclassic.aspect.EssentiaTransportHelper;
import com.jonnyutah12.thaumcraftclassic.aspect.IEssentiaTransport;
import com.jonnyutah12.thaumcraftclassic.client.fx.TcEffects;
import com.jonnyutah12.thaumcraftclassic.client.fx.TcFxPlans;
import com.jonnyutah12.thaumcraftclassic.render.art.TubeFamilyWorldArt;
import com.jonnyutah12.thaumcraftclassic.tiles.TileTube;
import com.jonnyutah12.thaumcraftclassic.tiles.TileTubeBuffer;
import com.jonnyutah12.thaumcraftclassic.tiles.TileTubeFilter;
import com.jonnyutah12.thaumcraftclassic.tiles.TileTubeOneway;
import com.jonnyutah12.thaumcraftclassic.tiles.TileTubeRestrict;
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
import net.minecraft.util.Mth;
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
        if (tile instanceof IEssentiaTransport transport) {
            renderRunOverhangs(tile, transport, runVariant(tile), pose, buffers, packedLight, packedOverlay);
        }
        if (tile instanceof TileTubeFilter filter) {
            renderFilterCore(filter, pose, buffers, packedLight, packedOverlay);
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

    /**
     * The connection-driven run extension overhang
     * ({@code BlockTubeRenderer.renderWorldBlock}:120-174): when a connectable
     * neighbour answers {@code renderExtendedTube()}, the run box reaches past
     * the block edge by {@code W6}. The r1 static model already draws the
     * in-block run to the face; these are the pieces outside the block, in the
     * variant's run sprite. The original's bellows branch is a no-op here —
     * the port's bellows is not an {@code IEssentiaTransport}, so
     * {@code getConnectableTile} never returns one.
     */
    private void renderRunOverhangs(final BlockEntity tile, final IEssentiaTransport transport,
            final int variant, final PoseStack pose, final MultiBufferSource buffers,
            final int packedLight, final int packedOverlay) {
        final Level level = tile.getLevel();
        if (level == null) {
            return;
        }
        for (final Direction side : Direction.values()) {
            if (!transport.isConnectable(side)) {
                continue;
            }
            final BlockEntity te = EssentiaTransportHelper.getConnectableTile(level, tile.getBlockPos(), side);
            if (te instanceof IEssentiaTransport neighbour && neighbour.renderExtendedTube()) {
                final TextureAtlasSprite sprite = Minecraft.getInstance()
                        .getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
                        .apply(TubeFamilyWorldArt.runSprite(variant));
                final VertexConsumer consumer =
                        buffers.getBuffer(RenderType.entityCutoutNoCull(sprite.atlasLocation()));
                atlasBox(pose, consumer, sprite, TubeFamilyWorldArt.overhangBox(side),
                        packedLight, packedOverlay, 1.0F, 1.0F, 1.0F);
            }
        }
    }

    /**
     * The filter's tinted core ({@code BlockTubeRenderer.java:199-217}): the
     * {@code pipe_filter_core} box over the static shell, tinted with the
     * {@code aspectFilter} colour — white while no filter aspect is set,
     * exactly like the original's {@code r = g = b = 1.0F} default.
     */
    private void renderFilterCore(final TileTubeFilter filter, final PoseStack pose,
            final MultiBufferSource buffers, final int packedLight, final int packedOverlay) {
        final int color = filter.aspectFilter == null ? 0xFFFFFF : filter.aspectFilter.getColor();
        final TextureAtlasSprite sprite = Minecraft.getInstance()
                .getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
                .apply(TubeFamilyWorldArt.FILTER_CORE_SPRITE);
        final VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutoutNoCull(sprite.atlasLocation()));
        atlasBox(pose, consumer, sprite, TubeFamilyWorldArt.FILTER_CORE, packedLight, packedOverlay,
                TcFxPlans.red(color), TcFxPlans.green(color), TcFxPlans.blue(color));
    }

    /** The blockTube metadata of the tile's run sprite (buffer 4, restrict 5, else 0). */
    private static int runVariant(final BlockEntity tile) {
        if (tile instanceof TileTubeBuffer) {
            return 4;
        }
        if (tile instanceof TileTubeRestrict) {
            return 5;
        }
        return 0;
    }

    /**
     * Draw a block-unit-extent box with the vanilla auto-UV of its extents
     * (the same rect the r1 models bake for the static run, so the texture
     * lines up across the block edge). UVs outside 0..16 — the overhang stubs
     * reach past the block — wrap mod 16, giving a continuous pipe pattern
     * where the original's atlas bleed would have.
     */
    private static void atlasBox(final PoseStack pose, final VertexConsumer consumer,
            final TextureAtlasSprite sprite, final float[] ext, final int light, final int overlay,
            final float r, final float g, final float b) {
        final float[] from = {ext[0], ext[1], ext[2]};
        final float[] to = {ext[3], ext[4], ext[5]};
        for (final Direction face : Direction.values()) {
            final float[] uv16 = TubeFamilyWorldArt.autoUv16(from, to, face);
            final float[] uv = {
                sprite.getU(Mth.positiveModulo(uv16[0], 16.0F)), sprite.getV(Mth.positiveModulo(uv16[1], 16.0F)),
                sprite.getU(Mth.positiveModulo(uv16[2], 16.0F)), sprite.getV(Mth.positiveModulo(uv16[3], 16.0F))};
            MachineBoxTessellation.quadFace(pose, consumer, uv,
                    ext[0], ext[1], ext[2], ext[3], ext[4], ext[5], face, light, overlay, r, g, b);
        }
    }

    /** Apply a {@code facingStack} of {@code {ax, ay, az, degrees}} rows in order. */
    static void applyStack(final PoseStack pose, final float[][] stack) {
        for (final float[] row : stack) {
            pose.mulPose(Axis.of(new Vector3f(row[0], row[1], row[2])).rotationDegrees(row[3]));
        }
    }
}
