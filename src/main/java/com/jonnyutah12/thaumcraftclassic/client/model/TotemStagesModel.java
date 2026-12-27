package com.jonnyutah12.thaumcraftclassic.client.model;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.jonnyutah12.thaumcraftclassic.blocks.BlockCosmeticSolid;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogDecorativeBlocks;
import com.jonnyutah12.thaumcraftclassic.render.art.TotemStagesWorldArt;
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
import net.neoforged.neoforge.client.model.IDynamicBakedModel;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import net.neoforged.neoforge.client.model.geometry.IGeometryBakingContext;
import net.neoforged.neoforge.client.model.geometry.IGeometryLoader;
import net.neoforged.neoforge.client.model.geometry.IUnbakedGeometry;
import net.neoforged.neoforge.client.model.pipeline.QuadBakingVertexConsumer;
import org.jetbrains.annotations.Nullable;

/**
 * Geometry loader carrying the obsidian-totem stage sprites (TC-M7-01-r8,
 * t_c30969c2) — the modern equivalent of the original's
 * {@code BlockCosmeticSolid#getIcon(IBlockAccess, x, y, z, side)} branch for
 * metas 0 and 8 (reference {@code BlockCosmeticSolid.java:104-115}): a totem
 * piece whose above cell is another totem piece draws
 * {@code obsidiantotembaseshaded}; one with a totem piece below and none above
 * draws the position-seeded stage sprite {@code obsidiantotem1..4}; a lone
 * piece draws {@code obsidiantotembase}. Top and bottom faces stay
 * {@code obsidiantile}, as the shipped static models drew them.
 *
 * <p>The two model files {@code block/blockcosmeticsolid_v0.json} and
 * {@code block/blockcosmeticsolid_v8.json} become {@code "loader":
 * "thaumcraft:totem_stages"} (names kept, so the blockstate pairing r4 shipped
 * is untouched); the block item's model no longer parents {@code v0} — it carries
 * the static cube inline, because loader geometry is not inherited through JSON
 * parents. With no context the model draws that same static cube.</p>
 *
 * <p>The block is opaque and the original drew it through the vanilla opaque cube
 * renderer, so faces against solid full cubes (including other totem pieces) are
 * culled exactly like vanilla — {@link TotemStagesWorldArt#sideSprite} only picks
 * which sprite an exposed side face gets. The world and cell arrive through
 * {@link #CONTEXT}, the {@code TaintFibresModel} channel.</p>
 */
public final class TotemStagesModel implements IGeometryLoader<TotemStagesModel.Unbaked> {

    @Override
    public Unbaked read(final JsonObject json, final JsonDeserializationContext context) {
        return new Unbaked();
    }

    /** Unbaked geometry: no parameters — both totem metas share the sprite set. */
    static final class Unbaked implements IUnbakedGeometry<Unbaked> {

        @Override
        public BakedModel bake(
                final IGeometryBakingContext context,
                final ModelBaker baker,
                final Function<Material, TextureAtlasSprite> spriteGetter,
                final ModelState modelState,
                final ItemOverrides overrides) {
            final TextureAtlasSprite tile = spriteGetter.apply(context.getMaterial("tile"));
            final TextureAtlasSprite base = spriteGetter.apply(context.getMaterial("base"));
            final TextureAtlasSprite shaded = spriteGetter.apply(context.getMaterial("shaded"));
            final TextureAtlasSprite[] stages = new TextureAtlasSprite[4];
            for (int i = 0; i < 4; i++) {
                stages[i] = spriteGetter.apply(context.getMaterial("stage" + (i + 1)));
            }
            // Context-free fallback: the static cube the replaced models drew
            // (tile top/bottom, base sides) — also what the block item shows.
            final List<BakedQuad> fallback = new ArrayList<>(6);
            for (final Direction dir : Direction.values()) {
                fallback.add(faceQuad(dir.getAxis() == Direction.Axis.Y ? tile : base, dir));
            }
            return new Baked(tile, base, shaded, stages, List.copyOf(fallback), context.useAmbientOcclusion());
        }
    }

    /** World + cell the section compiler handed this model. */
    public record Context(@Nullable BlockAndTintGetter level, @Nullable BlockPos pos) {
        public static final Context EMPTY = new Context(null, null);
    }

    /** Channel the section compiler's {@code getModelData} call fills. */
    public static final ModelProperty<Context> CONTEXT = new ModelProperty<>();

    /** Baked dynamic model drawing the per-face stage sprites. */
    static final class Baked implements IDynamicBakedModel {

        private final TextureAtlasSprite tile;
        private final TextureAtlasSprite base;
        private final TextureAtlasSprite shaded;
        private final TextureAtlasSprite[] stages;
        private final List<BakedQuad> fallback;
        private final boolean ambientOcclusion;

        Baked(final TextureAtlasSprite tile, final TextureAtlasSprite base, final TextureAtlasSprite shaded,
                final TextureAtlasSprite[] stages, final List<BakedQuad> fallback, final boolean ambientOcclusion) {
            this.tile = tile;
            this.base = base;
            this.shaded = shaded;
            this.stages = stages;
            this.fallback = fallback;
            this.ambientOcclusion = ambientOcclusion;
        }

        @Override
        public ModelData getModelData(final BlockAndTintGetter level, final BlockPos pos,
                final BlockState state, final ModelData data) {
            return data.derive().with(CONTEXT, new Context(level, pos)).build();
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
            final List<BakedQuad> quads = new ArrayList<>(6);
            for (final Direction dir : Direction.values()) {
                final BlockPos np = pos.relative(dir);
                // Vanilla opaque culling: the original drew these metas through the
                // default cube renderer, so a solid full-cube neighbour hides the face.
                if (level.getBlockState(np).isSolidRender(level, np)) {
                    continue;
                }
                final TextureAtlasSprite sprite;
                if (dir.getAxis() == Direction.Axis.Y) {
                    sprite = tile;
                } else {
                    sprite = spriteFor(level, pos, dir, x, y, z);
                }
                quads.add(faceQuad(sprite, dir));
            }
            return quads;
        }

        /** The original's md 0/8 side branch: shaded above, stage below, base alone. */
        private TextureAtlasSprite spriteFor(final BlockAndTintGetter level, final BlockPos pos,
                final Direction side, final int x, final int y, final int z) {
            final TotemStagesWorldArt.SideSprite pick = TotemStagesWorldArt.sideSprite(
                    isTotemPiece(level.getBlockState(pos.above())),
                    isTotemPiece(level.getBlockState(pos.below())),
                    side.get3DDataValue(), x, y, z);
            return switch (pick) {
                case SHADED -> shaded;
                case BASE -> base;
                case STAGE_1 -> stages[0];
                case STAGE_2 -> stages[1];
                case STAGE_3 -> stages[2];
                case STAGE_4 -> stages[3];
            };
        }

        /** Original: {@code block == this && (meta == 0 || meta == 8)}. */
        private static boolean isTotemPiece(final BlockState state) {
            return state.is(CatalogDecorativeBlocks.BLOCK_COSMETIC_SOLID.get())
                    && (state.getValue(BlockCosmeticSolid.VARIANT) == BlockCosmeticSolid.VARIANT_OBSIDIAN_TOTEM
                            || state.getValue(BlockCosmeticSolid.VARIANT) == BlockCosmeticSolid.VARIANT_CHARGED_OBSIDIAN_TOTEM);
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
            return this.base;
        }

        @Override
        public ItemOverrides getOverrides() {
            return ItemOverrides.EMPTY;
        }
    }

    /** Full cell face, vanilla cube orientation, flat baked light, world AO. */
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
