package com.jonnyutah12.thaumcraftclassic.client.model;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.jonnyutah12.thaumcraftclassic.blocks.BlockCosmeticOpaque;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogDecorativeBlocks;
import com.jonnyutah12.thaumcraftclassic.render.art.WardedGlassWorldArt;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.model.IDynamicBakedModel;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import net.neoforged.neoforge.client.model.geometry.IGeometryBakingContext;
import net.neoforged.neoforge.client.model.geometry.IGeometryLoader;
import net.neoforged.neoforge.client.model.geometry.IUnbakedGeometry;
import net.neoforged.neoforge.client.model.pipeline.QuadBakingVertexConsumer;
import org.jetbrains.annotations.Nullable;

/**
 * Geometry loader carrying the warded-glass glyph variety (TC-M7-01-r8, t_c30969c2) —
 * the modern equivalent of the original's connected-texture selection
 * {@code BlockCosmeticOpaque#getIcon(IBlockAccess, x, y, z, side)} over the 47
 * {@code warded_glass_N} frames (the BD-17 "47-frame world-state selection" residual).
 *
 * <p>The single model file {@code block/blockcosmeticopaque_v2.json} becomes
 * {@code "loader": "thaumcraft:warded_glass"} naming the 47 glyph sprites; the
 * blockstate pairing is unchanged. At section-build time the world and cell arrive
 * through {@link #CONTEXT} (the {@code TaintFibresModel} channel), and every face of
 * the cell is drawn with the glyph frame the original would have picked: the face's
 * 8-bit in-plane neighbour mask ({@link WardedGlassWorldArt#faceMask}) folded
 * through {@link WardedGlassWorldArt#CONNECTED_TEXTURE_REF}.</p>
 *
 * <p>Face visibility transcribes the original's {@code shouldSideBeRendered}
 * ({@code BlockCosmeticOpaque.java:173-180}) via
 * {@link WardedGlassWorldArt#faceVisible}: faces are drawn between neighbouring
 * warded-glass cells (that is what makes the glyph pattern continuous), and a face
 * against a solid full cube is culled (the modern default branch; the block keeps
 * its opaque occlusion flags, so the neighbour draws its own face there — the same
 * boundary behaviour the shipped static model had).</p>
 *
 * <p>The whole block renders in the translucent layer: the original returned
 * {@code getRenderBlockPass() == 1} ({@code :135-137}) and every glyph frame carries
 * semi-transparent pixels; the static model this loader replaces shipped
 * {@code "render_type": "translucent"}, and a custom geometry owns its
 * {@link #getRenderTypes} instead (the {@code TaintFibresModel} rule that no JSON
 * hint is read for loader models).</p>
 *
 * <p>With no context (decorated/inventory paths) the model draws the plain
 * {@code warded_glass_1} cube the static model drew — the block item itself is the
 * 2-D {@code itemmeta} sprite and its model parents the amber variant, so nothing
 * but the world ever saw the old cube anyway; the fallback keeps F3 and any future
 * context-free use looking like today.</p>
 */
public final class WardedGlassGlyphModel implements IGeometryLoader<WardedGlassGlyphModel.Unbaked> {

    /** JSON texture keys {@code glyph1} .. {@code glyph47}, in frame order. */
    public static final String GLYPH_KEY_PREFIX = "glyph";

    @Override
    public Unbaked read(final JsonObject json, final JsonDeserializationContext context) {
        return new Unbaked();
    }

    /** Unbaked geometry: no parameters — the 47 sprites come from the JSON texture map. */
    static final class Unbaked implements IUnbakedGeometry<Unbaked> {

        @Override
        public BakedModel bake(
                final IGeometryBakingContext context,
                final ModelBaker baker,
                final Function<Material, TextureAtlasSprite> spriteGetter,
                final ModelState modelState,
                final ItemOverrides overrides) {
            final TextureAtlasSprite[] glyphs = new TextureAtlasSprite[WardedGlassWorldArt.GLYPH_COUNT];
            for (int i = 0; i < glyphs.length; i++) {
                glyphs[i] = spriteGetter.apply(context.getMaterial(GLYPH_KEY_PREFIX + (i + 1)));
            }
            // Context-free fallback: the plain cube the replaced static model drew.
            final List<BakedQuad> fallback = new ArrayList<>(6);
            for (final Direction dir : Direction.values()) {
                fallback.add(faceQuad(glyphs[0], dir));
            }
            return new Baked(glyphs, List.copyOf(fallback), context.useAmbientOcclusion());
        }
    }

    /** World + cell the section compiler handed this model. */
    public record Context(@Nullable BlockAndTintGetter level, @Nullable BlockPos pos) {
        public static final Context EMPTY = new Context(null, null);
    }

    /** Channel the section compiler's {@code getModelData} call fills. */
    public static final ModelProperty<Context> CONTEXT = new ModelProperty<>();

    /** Baked dynamic model drawing the per-face glyph frames. */
    static final class Baked implements IDynamicBakedModel {

        private final TextureAtlasSprite[] glyphs;
        private final List<BakedQuad> fallback;
        private final boolean ambientOcclusion;

        Baked(final TextureAtlasSprite[] glyphs, final List<BakedQuad> fallback, final boolean ambientOcclusion) {
            this.glyphs = glyphs;
            this.fallback = fallback;
            this.ambientOcclusion = ambientOcclusion;
        }

        @Override
        public ModelData getModelData(final BlockAndTintGetter level, final BlockPos pos,
                final BlockState state, final ModelData data) {
            return data.derive().with(CONTEXT, new Context(level, pos)).build();
        }

        @Override
        public ChunkRenderTypeSet getRenderTypes(final BlockState state, final RandomSource rand, final ModelData data) {
            // Original getRenderBlockPass()==1 and semi-transparent glyph frames:
            // the same translucent pass the replaced static model's render_type hint carried.
            return ChunkRenderTypeSet.of(RenderType.translucent());
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable final BlockState state, @Nullable final Direction side,
                final RandomSource rand, final ModelData extraData, @Nullable final RenderType renderType) {
            if (side != null) {
                return List.of();
            }
            final Context ctx = extraData.get(CONTEXT);
            if (ctx == null || ctx.level() == null || ctx.pos() == null) {
                return fallback;
            }
            final BlockAndTintGetter level = ctx.level();
            final BlockPos pos = ctx.pos();
            final int x = pos.getX();
            final int y = pos.getY();
            final int z = pos.getZ();
            final BlockState self = level.getBlockState(pos);
            final int selfVariant = self.getValue(BlockCosmeticOpaque.VARIANT);
            final List<BakedQuad> quads = new ArrayList<>(6);
            for (final Direction dir : Direction.values()) {
                final BlockPos np = pos.relative(dir);
                final BlockState neighbour = level.getBlockState(np);
                final boolean sameBlock = neighbour.is(self.getBlock());
                final boolean sameVariant = sameBlock && neighbour.getValue(BlockCosmeticOpaque.VARIANT) == selfVariant;
                if (!WardedGlassWorldArt.faceVisible(sameVariant, sameBlock,
                        neighbour.isSolidRender(level, np))) {
                    continue;
                }
                final int mask = WardedGlassWorldArt.faceMask(dir, x, y, z, (gx, gy, gz) -> {
                    final BlockState cell = level.getBlockState(new BlockPos(gx, gy, gz));
                    return cell.is(CatalogDecorativeBlocks.BLOCK_COSMETIC_OPAQUE.get())
                            && cell.getValue(BlockCosmeticOpaque.VARIANT) == BlockCosmeticOpaque.VARIANT_WARDED_GLASS;
                });
                quads.add(faceQuad(glyphs[WardedGlassWorldArt.glyphIndex(mask)], dir));
            }
            return quads;
        }

        
        @Override
        public boolean useAmbientOcclusion() {
            return this.ambientOcclusion;
        }

        @Override
        public boolean isGui3d() {
            return true;
        }

        @Override
        public boolean usesBlockLight() {
            return true;
        }

        @Override
        public boolean isCustomRenderer() {
            return false;
        }

        @Override
        public TextureAtlasSprite getParticleIcon() {
            return this.glyphs[0];
        }

        @Override
        public ItemOverrides getOverrides() {
            return ItemOverrides.EMPTY;
        }
    }

    /**
     * One full cell face at the block boundary, vanilla cube orientation (the
     * corner table the {@code TaintFibresModel} plates use, inset 0), flat
     * baked light 0 so the section's computed light stands, world AO on like
     * the vanilla cube renderer the original drew through.
     */
    private static BakedQuad faceQuad(final TextureAtlasSprite sprite, final Direction face) {
        final float u0 = sprite.getU0();
        final float u1 = sprite.getU1();
        final float v0 = sprite.getV0();
        final float v1 = sprite.getV1();
        final QuadBakingVertexConsumer quad = new QuadBakingVertexConsumer();
        quad.setSprite(sprite);
        quad.setDirection(face);
        quad.setShade(true);
        quad.setHasAmbientOcclusion(true);
        final float[][] corners = switch (face) {
            //            x,  y,  z,   u,  v
            case DOWN -> new float[][] {{0, 0, 1, u0, v1}, {1, 0, 1, u1, v1}, {1, 0, 0, u1, v0}, {0, 0, 0, u0, v0}};
            case UP -> new float[][] {{0, 1, 0, u0, v0}, {1, 1, 0, u1, v0}, {1, 1, 1, u1, v1}, {0, 1, 1, u0, v1}};
            case NORTH -> new float[][] {{0, 1, 0, u0, v0}, {1, 1, 0, u1, v0}, {1, 0, 0, u1, v1}, {0, 0, 0, u0, v1}};
            case SOUTH -> new float[][] {{1, 1, 1, u0, v0}, {0, 1, 1, u1, v0}, {0, 0, 1, u1, v1}, {1, 0, 1, u0, v1}};
            case WEST -> new float[][] {{0, 1, 1, u0, v0}, {0, 1, 0, u1, v0}, {0, 0, 0, u1, v1}, {0, 0, 1, u0, v1}};
            case EAST -> new float[][] {{1, 1, 0, u0, v0}, {1, 1, 1, u1, v0}, {1, 0, 1, u1, v1}, {1, 0, 0, u0, v1}};
        };
        for (final float[] c : corners) {
            quad.addVertex(c[0], c[1], c[2])
                    .setUv(c[3], c[4])
                    .setUv2(0, 0)
                    .setColor(255, 255, 255, 255)
                    .setNormal(face.getStepX(), face.getStepY(), face.getStepZ());
        }
        return quad.bakeQuad();
    }
}
