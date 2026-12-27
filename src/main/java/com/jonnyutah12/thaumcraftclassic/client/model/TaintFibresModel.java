package com.jonnyutah12.thaumcraftclassic.client.model;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.jonnyutah12.thaumcraftclassic.config.TcConfig;
import com.jonnyutah12.thaumcraftclassic.config.TcConfigCatalog;
import com.jonnyutah12.thaumcraftclassic.render.art.TaintFibresWorldArt;
import com.jonnyutah12.thaumcraftclassic.registration.catalog.CatalogTaint;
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
import net.minecraft.resources.ResourceLocation;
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
 * Geometry loader carrying the taint fibres' dynamic overlays (TC-M7-01-r7d, t_8e43612a) —
 * the modern equivalent of the original's {@code ISBRH} handler
 * {@code BlockTaintFibreRenderer} (reference {@code :17-116}).
 *
 * <p>The five r2 block models ({@code blocktaintfibres_fibres/grass1/grass2/stalk/
 * stalk_mature}) are loader models ({@code "loader": "thaumcraft:taint_fibres"} plus a
 * {@code "variant"} field); the blockstate is unchanged, so the variant-to-model pairing
 * r2 shipped stays the single source of which meta each model draws. Each baked model
 * reproduces one meta's branch of the original renderer:</p>
 *
 * <ul>
 *   <li>every meta: a {@code taint_fibres} plate on each neighbour face whose block is
 *       face-sturdy and is not {@code blockTaint} itself (original {@code :25-53}), inset
 *       {@link TaintFibresWorldArt#PLATE_INSET}, lit by the section's own computed light
 *       (the original's flat {@code setBrightness(world,x,y,z,block)} at the fibre cell —
 *       baked light 0 always loses {@code max(computed, baked)});</li>
 *   <li>meta 0 with {@code taint.glowyTaint} on: the overlay pass — same neighbour checks,
 *       inset {@link TaintFibresWorldArt#OVERLAY_INSET}, per-face sprite from
 *       {@link TaintFibresWorldArt#overlayIconIndex} (95 % blank), brightness 200 baked
 *       as {@link TaintFibresWorldArt#overlayLight()} so the quads never render darker
 *       than the original's forced 200 (original {@code :56-88});</li>
 *   <li>metas 1/2 with a sturdy floor: the grass cross icon shifted by
 *       {@link TaintFibresWorldArt#grassOffset} (original {@code :90-100});</li>
 *   <li>metas 3/4: the spore-stalk cross, unshifted — the original's
 *       {@code func_147746_l(block, x, y, z)} resolves the icon through
 *       {@code getBlockIconFromSideAndMetadata(block, 0, meta)}, i.e. {@code icon[meta]},
 *       which is what r2's static stalk models drew (original {@code :102-105}).</li>
 * </ul>
 *
 * <p>Everything renders in the translucent layer: the original block returned
 * {@code getRenderBlockPass() == 1} ({@code BlockTaintFibres.java:278-279}), so the whole
 * block drew in the alpha pass — the same alpha-pass mapping r7c used for the reservoir
 * model, here hardcoded because a custom geometry owns its {@link #getRenderTypes} and no
 * JSON hint would be read by anything.</p>
 *
 * <p>The world and position arrive through {@link #CONTEXT}: the section compiler calls
 * {@code getModelData(region, pos, state, data)} on the model before collecting quads, so
 * the neighbour tests and the per-position randoms see the real cell. With no context
 * (item/decorated paths) the model draws nothing, matching the original's empty
 * {@code renderInventoryBlock} — the block item is the plain 2-D sprite r2 shipped.</p>
 */
public final class TaintFibresModel implements IGeometryLoader<TaintFibresModel.Unbaked> {

    /** JSON key naming which meta (0..4) this model draws. */
    public static final String VARIANT_FIELD = "variant";

    @Override
    public Unbaked read(final JsonObject json, final JsonDeserializationContext context) {
        final int variant = json.get(VARIANT_FIELD).getAsInt();
        if (variant < 0 || variant > 4) {
            throw new JsonParseException("taint_fibres geometry: variant must be 0..4, got " + variant);
        }
        return new Unbaked(variant);
    }

    /** Unbaked geometry: just the meta; sprites come from the JSON's texture map at bake time. */
    public record Unbaked(int variant) implements IUnbakedGeometry<Unbaked> {

        @Override
        public BakedModel bake(
                final IGeometryBakingContext context,
                final ModelBaker baker,
                final Function<Material, TextureAtlasSprite> spriteGetter,
                final ModelState modelState,
                final ItemOverrides overrides) {
            final TextureAtlasSprite fibres = spriteGetter.apply(context.getMaterial("fibres"));
            final TextureAtlasSprite blank = context.hasMaterial("blank")
                    ? spriteGetter.apply(context.getMaterial("blank"))
                    : null;
            final TextureAtlasSprite[] over = new TextureAtlasSprite[4];
            for (int i = 1; i <= 3; i++) {
                final String name = "over" + i;
                over[i] = context.hasMaterial(name) ? spriteGetter.apply(context.getMaterial(name)) : null;
            }
            final TextureAtlasSprite cross = context.hasMaterial("cross")
                    ? spriteGetter.apply(context.getMaterial("cross"))
                    : null;
            return new Baked(variant, fibres, blank, over, cross, context.useAmbientOcclusion());
        }
    }

    /** World + cell the section compiler handed this model. */
    public record Context(@Nullable BlockAndTintGetter level, @Nullable BlockPos pos) {
        public static final Context EMPTY = new Context(null, null);
    }

    /** Channel the section compiler's {@code getModelData} call fills. */
    public static final ModelProperty<Context> CONTEXT = new ModelProperty<>();

    /** Baked dynamic model for one meta. */
    static final class Baked implements IDynamicBakedModel {

        private final int variant;
        private final TextureAtlasSprite fibres;
        @Nullable
        private final TextureAtlasSprite blank;
        private final TextureAtlasSprite[] over;
        @Nullable
        private final TextureAtlasSprite cross;
        private final boolean ambientOcclusion;

        Baked(final int variant, final TextureAtlasSprite fibres, @Nullable final TextureAtlasSprite blank,
                final TextureAtlasSprite[] over, @Nullable final TextureAtlasSprite cross,
                final boolean ambientOcclusion) {
            this.variant = variant;
            this.fibres = fibres;
            this.blank = blank;
            this.over = over;
            this.cross = cross;
            this.ambientOcclusion = ambientOcclusion;
        }

        @Override
        public ModelData getModelData(final BlockAndTintGetter level, final BlockPos pos,
                final BlockState state, final ModelData data) {
            return data.derive().with(CONTEXT, new Context(level, pos)).build();
        }

        @Override
        public ChunkRenderTypeSet getRenderTypes(final BlockState state, final RandomSource rand, final ModelData data) {
            // Original getRenderBlockPass()==1: the whole block drew in the alpha pass.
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
                return List.of();
            }
            final BlockAndTintGetter level = ctx.level();
            final BlockPos pos = ctx.pos();
            final int x = pos.getX();
            final int y = pos.getY();
            final int z = pos.getZ();
            final List<BakedQuad> quads = new ArrayList<>();
            final boolean glowy = variant == 0 && blank != null
                    && TcConfig.getBool(TcConfigCatalog.GLOWING_TAINT);
            // Plate pass — every meta, every sturdy non-taint neighbour face (:25-53).
            for (final Direction dir : Direction.values()) {
                final BlockPos np = pos.relative(dir);
                final BlockState neighbour = level.getBlockState(np);
                if (!neighbour.isFaceSturdy(level, np, dir.getOpposite())
                        || neighbour.getBlock() == CatalogTaint.BLOCK_TAINT.get()) {
                    continue;
                }
                quads.add(faceQuad(fibres, dir, TaintFibresWorldArt.PLATE_INSET, 0));
                if (glowy) {
                    final int icon = TaintFibresWorldArt.overlayIconIndex(dir.get3DDataValue(), x, y, z);
                    final TextureAtlasSprite sprite = icon == 0 ? blank : over[icon];
                    if (sprite != null) {
                        quads.add(faceQuad(sprite, dir, TaintFibresWorldArt.OVERLAY_INSET,
                                TaintFibresWorldArt.overlayLight()));
                    }
                }
            }
            if ((variant == 1 || variant == 2) && cross != null) {
                // Grass crosses, jittered by the position hash, floor required (:90-100).
                final BlockPos below = pos.below();
                if (level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) {
                    final float[] offset = TaintFibresWorldArt.grassOffset(x, y, z);
                    quads.addAll(crossQuads(cross, offset[0], offset[1]));
                }
            }
            if ((variant == 3 || variant == 4) && cross != null) {
                // Spore-stalk crosses, full cell, no offset (:102-105).
                quads.addAll(crossQuads(cross, 0.0F, 0.0F));
            }
            return quads;
        }

        /**
         * One neighbour-face plate: the plane {@code inset} inside our cell against the
         * neighbour, facing back at us (original {@code renderFaceEast(x-0.995)} etc.),
         * full sprite UV, flat shade (the original tessellated without AO). Light is the
         * packed lightmap int; the section builder keeps {@code max(computed, baked)}, so
         * 0 leaves the cell's computed light untouched and 11/11 floors it at 200.
         */
        private static BakedQuad faceQuad(final TextureAtlasSprite sprite, final Direction neighbourDir,
                final float inset, final int light) {
            final float u0 = sprite.getU0();
            final float u1 = sprite.getU1();
            final float v0 = sprite.getV0();
            final float v1 = sprite.getV1();
            final int blockLight = (light >> 20) & 0xF;
            final int skyLight = (light >> 4) & 0xF;
            final QuadBakingVertexConsumer quad = new QuadBakingVertexConsumer();
            quad.setSprite(sprite);
            quad.setDirection(neighbourDir.getOpposite());
            quad.setShade(false);
            quad.setHasAmbientOcclusion(false);
            final float n = inset;
            // Corners ordered so v0 is the top (or north) edge, like the box tessellation.
            final float[][] corners = switch (neighbourDir) {
                //            x,    y,    z,   u,  v
                case DOWN -> new float[][] {{0, n, 1, u0, v1}, {1, n, 1, u1, v1}, {1, n, 0, u1, v0}, {0, n, 0, u0, v0}};
                case UP -> new float[][] {{0, 1 - n, 0, u0, v0}, {1, 1 - n, 0, u1, v0},
                        {1, 1 - n, 1, u1, v1}, {0, 1 - n, 1, u0, v1}};
                case NORTH -> new float[][] {{0, 1, n, u0, v0}, {1, 1, n, u1, v0}, {1, 0, n, u1, v1}, {0, 0, n, u0, v1}};
                case SOUTH -> new float[][] {{1, 1, 1 - n, u0, v0}, {0, 1, 1 - n, u1, v0},
                        {0, 0, 1 - n, u1, v1}, {1, 0, 1 - n, u0, v1}};
                case WEST -> new float[][] {{n, 1, 1, u0, v0}, {n, 1, 0, u1, v0}, {n, 0, 0, u1, v1}, {n, 0, 1, u0, v1}};
                case EAST -> new float[][] {{1 - n, 1, 0, u0, v0}, {1 - n, 1, 1, u1, v0},
                        {1 - n, 0, 1, u1, v1}, {1 - n, 0, 0, u0, v1}};
            };
            final Direction face = neighbourDir.getOpposite();
            for (final float[] c : corners) {
                quad.addVertex(c[0], c[1], c[2])
                        .setUv(c[3], c[4])
                        .setUv2(blockLight, skyLight)
                        .setColor(255, 255, 255, 255)
                        .setNormal(face.getStepX(), face.getStepY(), face.getStepZ());
            }
            return quad.bakeQuad();
        }

        /**
         * The four crossed-square quads (both windings of both diagonal planes) that
         * RenderBlocks {@code drawCrossedSquares} emits for the grass/stalk icons,
         * shifted by {@code (dX, 0, dZ)} in cell space.
         */
        private static List<BakedQuad> crossQuads(final TextureAtlasSprite sprite, final float dX, final float dZ) {
            final float r = TaintFibresWorldArt.CROSS_RADIUS;
            final float x1 = 0.5F - r + dX;
            final float x2 = 0.5F + r + dX;
            final float z1 = 0.5F - r + dZ;
            final float z2 = 0.5F + r + dZ;
            final float u0 = sprite.getU0();
            final float u1 = sprite.getU1();
            final float v0 = sprite.getV0();
            final float v1 = sprite.getV1();
            final List<BakedQuad> quads = new ArrayList<>(4);
            // Plane 1: (x1,z1)-(x2,z2), both windings with mirrored UV.
            quads.add(crossQuad(sprite, x1, z1, x2, z2, u0, u1, v0, v1));
            quads.add(crossQuad(sprite, x2, z2, x1, z1, u1, u0, v0, v1));
            // Plane 2: (x1,z2)-(x2,z1), both windings.
            quads.add(crossQuad(sprite, x1, z2, x2, z1, u0, u1, v0, v1));
            quads.add(crossQuad(sprite, x2, z1, x1, z2, u1, u0, v0, v1));
            return quads;
        }

        private static BakedQuad crossQuad(final TextureAtlasSprite sprite, final float xa, final float za,
                final float xb, final float zb, final float ua, final float ub, final float va, final float vb) {
            final QuadBakingVertexConsumer quad = new QuadBakingVertexConsumer();
            quad.setSprite(sprite);
            quad.setDirection(null);
            quad.setShade(false);
            quad.setHasAmbientOcclusion(false);
            quad.addVertex(xa, 1.0F, za).setUv(ua, va).setUv2(0, 0).setColor(255, 255, 255, 255).setNormal(0, 0, 0);
            quad.addVertex(xa, 0.0F, za).setUv(ua, vb).setUv2(0, 0).setColor(255, 255, 255, 255).setNormal(0, 0, 0);
            quad.addVertex(xb, 0.0F, zb).setUv(ub, vb).setUv2(0, 0).setColor(255, 255, 255, 255).setNormal(0, 0, 0);
            quad.addVertex(xb, 1.0F, zb).setUv(ub, va).setUv2(0, 0).setColor(255, 255, 255, 255).setNormal(0, 0, 0);
            return quad.bakeQuad();
        }

        @Override
        public boolean useAmbientOcclusion() {
            return this.ambientOcclusion;
        }

        @Override
        public boolean isGui3d() {
            return false;
        }

        @Override
        public boolean usesBlockLight() {
            return false;
        }

        @Override
        public boolean isCustomRenderer() {
            return false;
        }

        @Override
        public TextureAtlasSprite getParticleIcon() {
            return this.fibres;
        }

        @Override
        public ItemOverrides getOverrides() {
            return ItemOverrides.EMPTY;
        }
    }
}
