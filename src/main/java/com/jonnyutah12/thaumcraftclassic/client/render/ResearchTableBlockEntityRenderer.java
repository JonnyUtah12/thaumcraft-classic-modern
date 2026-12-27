package com.jonnyutah12.thaumcraftclassic.client.render;

import com.jonnyutah12.thaumcraftclassic.blocks.BlockTable;
import com.jonnyutah12.thaumcraftclassic.items.IScribeTools;
import com.jonnyutah12.thaumcraftclassic.render.art.ResearchTableWorldArt;
import com.jonnyutah12.thaumcraftclassic.tiles.TileResearchTable;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import org.joml.AxisAngle4f;
import org.joml.Quaternionf;

/**
 * The research table's scribe-kit renderer (TC-M7-01-r7e, the r6 ride named by
 * BD-58/BD-62). The original {@code TileResearchTableRenderer} drew the whole
 * table plus, when slot 0 held an {@code IScribeTools} item, the inkwell and
 * the quill as a 3D-item quad ({@code :48-65}); the table geometry itself
 * ships as the static {@code blocktable_cloth} model (D-024 scene 3), so this
 * BER adds only the tile-driven half, replaying the original's matrix stack
 * through {@link MachineBoxTessellation}.
 *
 * <p>The scroll half of the original ({@code :77-86}, the note in slot 1
 * drawing {@code restable2.png}'s scroll) is NOT part of this slice — the
 * research-notes item's note-data component is unmerged (the tile's javadoc
 * records it), so the original's {@code ResearchManager.getData(stack)} colour
 * read has no port-side source yet.</p>
 */
public class ResearchTableBlockEntityRenderer implements BlockEntityRenderer<TileResearchTable> {

    public ResearchTableBlockEntityRenderer(final BlockEntityRendererProvider.Context context) {
    }

    /** The original's gate ({@code :48}): slot 0 non-null and an IScribeTools. */
    static boolean drawsScribeKit(final TileResearchTable tile) {
        final ItemStack tool = tile.getItem(0);
        return !tool.isEmpty() && tool.getItem() instanceof IScribeTools;
    }

    @Override
    public void render(final TileResearchTable tile, final float partialTick, final PoseStack pose,
            final MultiBufferSource buffers, final int packedLight, final int packedOverlay) {
        if (!drawsScribeKit(tile)) {
            return;
        }
        pose.pushPose();
        // :34-35 — anchor at the table's top-centre, flipped (the static model
        // already draws the table itself).
        pose.translate(0.5F, ResearchTableWorldArt.TABLE_ANCHOR_Y, 0.5F);
        pose.mulPose(new Quaternionf(new AxisAngle4f(
                (float) Math.toRadians(ResearchTableWorldArt.TABLE_FLIP_X_DEG), 1, 0, 0)));
        pose.mulPose(new Quaternionf(new AxisAngle4f(
                (float) Math.toRadians(ResearchTableWorldArt.tableYawDegrees(
                        BlockTable.variantOf(tile.getBlockState()))), 0, 1, 0)));

        // :49 — renderInkwell(): the 3x2x3 box on restable.png, additive.
        final VertexConsumer ink = buffers.getBuffer(ResearchTableRenderTypes.inkwellAdditive());
        MachineBoxTessellation.box(pose, ink, ResearchTableWorldArt.INKWELL, packedLight, packedOverlay);

        // :50-63 — the quill: rotY(-90), rotX(180), translate(-0.17,0.1,-0.15),
        // rotY(15), scale 0.5, then the block-atlas tablequill quad on the
        // z=0.025 plane, U-mirrored (renderItem's vertex table, see the plan).
        pose.pushPose();
        pose.mulPose(new Quaternionf(new AxisAngle4f(
                (float) Math.toRadians(ResearchTableWorldArt.QUILL_ROT_Y1_DEG), 0, 1, 0)));
        pose.mulPose(new Quaternionf(new AxisAngle4f(
                (float) Math.toRadians(ResearchTableWorldArt.QUILL_ROT_X_DEG), 1, 0, 0)));
        pose.translate(ResearchTableWorldArt.QUILL_TRANSLATE_X, ResearchTableWorldArt.QUILL_TRANSLATE_Y,
                ResearchTableWorldArt.QUILL_TRANSLATE_Z);
        pose.mulPose(new Quaternionf(new AxisAngle4f(
                (float) Math.toRadians(ResearchTableWorldArt.QUILL_ROT_Y2_DEG), 0, 1, 0)));
        pose.scale(ResearchTableWorldArt.QUILL_SCALE, ResearchTableWorldArt.QUILL_SCALE,
                ResearchTableWorldArt.QUILL_SCALE);
        final TextureAtlasSprite quill = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
                .apply(ResearchTableWorldArt.QUILL_SPRITE);
        final VertexConsumer quillConsumer =
                buffers.getBuffer(RenderType.entityCutoutNoCull(quill.atlasLocation()));
        MachineBoxTessellation.quadFace(pose, quillConsumer,
                new float[] {quill.getU1(), quill.getV0(), quill.getU0(), quill.getV1()},
                0.0F, 0.0F, ResearchTableWorldArt.QUILL_PLATE_Z,
                1.0F, 1.0F, ResearchTableWorldArt.QUILL_PLATE_Z,
                Direction.SOUTH, packedLight, packedOverlay);
        pose.popPose();
        pose.popPose();
    }
}
