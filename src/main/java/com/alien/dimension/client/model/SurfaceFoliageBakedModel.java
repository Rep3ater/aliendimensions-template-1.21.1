package com.alien.dimension.client.model;

import com.alien.dimension.registry.ModBlocks;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import net.minecraft.client.renderer.LightTexture;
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
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.ElementsModel;
import net.neoforged.neoforge.client.model.QuadTransformers;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import net.neoforged.neoforge.client.model.geometry.IGeometryBakingContext;
import net.neoforged.neoforge.client.model.geometry.IGeometryLoader;
import net.neoforged.neoforge.client.model.geometry.IUnbakedGeometry;
import net.neoforged.neoforge.client.model.pipeline.QuadBakingVertexConsumer;
import net.neoforged.neoforge.common.util.TriState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;

/**
 * BetterFoliage-inspired surface-only canopy model wrapper (F11 & F12b).
 * Culls crossed leaf quads on completely enclosed interior canopy blocks, disables AO
 * and directional shade darkening, and applies RoundLeafLightingPreferUp fallback.
 */
public class SurfaceFoliageBakedModel extends BakedModelWrapper<BakedModel> {
    public static final float HORIZONTAL_OFFSET = 0.2f;
    public static final float VERTICAL_OFFSET = 0.1f;
    public static final float LEAF_SCALE = 1.4f;
    public static final boolean DENSE_MODE = false;
    public static final int VARIANT_COUNT = 64;

    public static final ModelProperty<Boolean> EXPOSED_FACE = new ModelProperty<>();
    public static final ModelProperty<Integer> VARIANT_INDEX = new ModelProperty<>();
    public static final ModelProperty<Integer> PREFER_UP_LIGHT = new ModelProperty<>();

    private final List<List<BakedQuad>> variants;

    public SurfaceFoliageBakedModel(BakedModel originalModel, List<List<BakedQuad>> variants) {
        super(originalModel);
        this.variants = variants;
    }

    @Override
    public boolean useAmbientOcclusion() {
        return false;
    }

    @Override
    public TriState useAmbientOcclusion(BlockState state, ModelData modelData, RenderType renderType) {
        return TriState.FALSE;
    }

    public static boolean isOccludingOrCanopy(@Nullable BlockGetter level, @Nullable BlockPos pos, @Nullable BlockState state) {
        if (state == null) {
            return false;
        }
        if (ModBlocks.ALIEN_CANOPY.isBound() && state.is(ModBlocks.ALIEN_CANOPY.get())) {
            return true;
        }
        if (level == null || pos == null) {
            return false;
        }
        return state.canOcclude() && state.isSolidRender(level, pos);
    }

    public static boolean hasExposedFace(@Nullable BlockAndTintGetter level, @Nullable BlockPos pos) {
        if (level == null || pos == null) {
            return true;
        }
        for (Direction dir : Direction.values()) {
            BlockPos adj = pos.relative(dir);
            BlockState adjState = level.getBlockState(adj);
            if (!isOccludingOrCanopy(level, adj, adjState)) {
                return true;
            }
        }
        return false;
    }

    public static int computeVariantIndex(@Nullable BlockPos pos) {
        if (pos == null) {
            return 0;
        }
        long z = pos.asLong();
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        z = z ^ (z >>> 31);
        return (int) (z & (VARIANT_COUNT - 1));
    }

    public static int computePreferUpLight(@Nullable BlockAndTintGetter level, @Nullable BlockPos pos) {
        if (level == null || pos == null) {
            return 0;
        }
        int centerSky = level.getBrightness(LightLayer.SKY, pos);
        int centerBlock = level.getBrightness(LightLayer.BLOCK, pos);
        BlockPos above = pos.above();
        int upSky = level.getBrightness(LightLayer.SKY, above);
        int upBlock = level.getBrightness(LightLayer.BLOCK, above);

        int sky = Math.max(centerSky, upSky);
        int block = Math.max(centerBlock, upBlock);

        if (sky == 0 && block == 0) {
            for (Direction dir : Direction.values()) {
                if (dir == Direction.UP) {
                    continue;
                }
                BlockPos adj = pos.relative(dir);
                sky = Math.max(sky, level.getBrightness(LightLayer.SKY, adj));
                block = Math.max(block, level.getBrightness(LightLayer.BLOCK, adj));
            }
        }
        return LightTexture.pack(block, sky);
    }

    @Override
    public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData modelData) {
        if (level == null || pos == null) {
            return modelData;
        }
        return modelData.derive()
                .with(EXPOSED_FACE, hasExposedFace(level, pos))
                .with(VARIANT_INDEX, computeVariantIndex(pos))
                .with(PREFER_UP_LIGHT, computePreferUpLight(level, pos))
                .build();
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand) {
        return getQuads(state, side, rand, ModelData.EMPTY, null);
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand,
                                    ModelData extraData, @Nullable RenderType renderType) {
        if (state == null) {
            return originalModel.getQuads(null, side, rand, extraData, renderType);
        }
        if (renderType != null && !getRenderTypes(state, rand, extraData).contains(renderType)) {
            return List.of();
        }

        Integer lightObj = extraData.get(PREFER_UP_LIGHT);
        int preferUpLight = lightObj != null ? lightObj : 0;

        if (side != null) {
            List<BakedQuad> faceQuads = originalModel.getQuads(state, side, rand, extraData, renderType);
            if (preferUpLight != 0 && !faceQuads.isEmpty()) {
                return QuadTransformers.applyingLightmap(preferUpLight).process(faceQuads);
            }
            return faceQuads;
        }

        List<BakedQuad> base = originalModel.getQuads(state, null, rand, extraData, renderType);
        Boolean exposed = extraData.get(EXPOSED_FACE);
        if (Boolean.FALSE.equals(exposed)) {
            return base;
        }

        Integer idxObj = extraData.get(VARIANT_INDEX);
        int idx = idxObj != null ? Math.floorMod(idxObj, VARIANT_COUNT) : 0;
        List<BakedQuad> foliage = variants.get(idx);
        if (preferUpLight != 0 && !foliage.isEmpty()) {
            foliage = QuadTransformers.applyingLightmap(preferUpLight).process(foliage);
        }

        if (base.isEmpty()) {
            return foliage;
        }
        List<BakedQuad> combined = new ArrayList<>(base.size() + foliage.size());
        combined.addAll(base);
        combined.addAll(foliage);
        return Collections.unmodifiableList(combined);
    }

    private static List<List<BakedQuad>> prebakeVariants(TextureAtlasSprite sprite) {
        List<List<BakedQuad>> result = new ArrayList<>(VARIANT_COUNT);
        float u0 = sprite.getU0();
        float u1 = sprite.getU1();
        float v0 = sprite.getV0();
        float v1 = sprite.getV1();
        float half = LEAF_SCALE * 0.5f;

        for (int i = 0; i < VARIANT_COUNT; i++) {
            RandomSource r = RandomSource.create(0xA11E4F01L + i * 7919L);
            float dx = (r.nextFloat() * 2.0f - 1.0f) * HORIZONTAL_OFFSET;
            float dy = (r.nextFloat() * 2.0f - 1.0f) * VERTICAL_OFFSET;
            float dz = (r.nextFloat() * 2.0f - 1.0f) * HORIZONTAL_OFFSET;
            float yaw = r.nextFloat() * Mth.TWO_PI;

            float cx = 0.5f + dx;
            float cy = 0.5f + dy;
            float cz = 0.5f + dz;

            List<BakedQuad> quads = new ArrayList<>(DENSE_MODE ? 6 : 4);
            addDoubleSidedVerticalPlane(quads, sprite, cx, cy, cz, half, yaw + Mth.PI * 0.25f, u0, u1, v0, v1);
            addDoubleSidedVerticalPlane(quads, sprite, cx, cy, cz, half, yaw - Mth.PI * 0.25f, u0, u1, v0, v1);

            if (DENSE_MODE) {
                addDoubleSidedHorizontalCrown(quads, sprite, cx, cy, cz, half, u0, u1, v0, v1);
            }
            result.add(Collections.unmodifiableList(quads));
        }
        return Collections.unmodifiableList(result);
    }

    private static void addDoubleSidedVerticalPlane(List<BakedQuad> out, TextureAtlasSprite sprite,
                                                    float cx, float cy, float cz, float half, float angle,
                                                    float u0, float u1, float v0, float v1) {
        float tx = Mth.cos(angle) * half;
        float tz = Mth.sin(angle) * half;
        float nx = -Mth.sin(angle);
        float nz = Mth.cos(angle);

        float x0 = cx - tx;
        float z0 = cz - tz;
        float x1 = cx + tx;
        float z1 = cz + tz;
        float yBot = cy - half;
        float yTop = cy + half;

        out.add(bakeQuad(sprite, nx, 0.0f, nz,
                x0, yTop, z0, u0, v0,
                x0, yBot, z0, u0, v1,
                x1, yBot, z1, u1, v1,
                x1, yTop, z1, u1, v0));

        out.add(bakeQuad(sprite, -nx, 0.0f, -nz,
                x1, yTop, z1, u0, v0,
                x1, yBot, z1, u0, v1,
                x0, yBot, z0, u1, v1,
                x0, yTop, z0, u1, v0));
    }

    private static void addDoubleSidedHorizontalCrown(List<BakedQuad> out, TextureAtlasSprite sprite,
                                                      float cx, float cy, float cz, float half,
                                                      float u0, float u1, float v0, float v1) {
        float y = cy + 0.125f;
        float x0 = cx - half;
        float x1 = cx + half;
        float z0 = cz - half;
        float z1 = cz + half;

        out.add(bakeQuad(sprite, 0.0f, 1.0f, 0.0f,
                x0, y, z0, u0, v0,
                x0, y, z1, u0, v1,
                x1, y, z1, u1, v1,
                x1, y, z0, u1, v0));

        out.add(bakeQuad(sprite, 0.0f, -1.0f, 0.0f,
                x0, y, z1, u0, v0,
                x0, y, z0, u0, v1,
                x1, y, z0, u1, v1,
                x1, y, z1, u1, v0));
    }

    private static BakedQuad bakeQuad(TextureAtlasSprite sprite,
                                      float nx, float ny, float nz,
                                      float x0, float y0, float z0, float u0, float v0,
                                      float x1, float y1, float z1, float u1, float v1,
                                      float x2, float y2, float z2, float u2, float v2,
                                      float x3, float y3, float z3, float u3, float v3) {
        QuadBakingVertexConsumer consumer = new QuadBakingVertexConsumer();
        consumer.setSprite(sprite);
        consumer.setTintIndex(0);
        consumer.setShade(false);
        consumer.setHasAmbientOcclusion(false);
        consumer.setDirection(Direction.getNearest(nx, ny, nz));

        putVertex(consumer, x0, y0, z0, u0, v0, nx, ny, nz);
        putVertex(consumer, x1, y1, z1, u1, v1, nx, ny, nz);
        putVertex(consumer, x2, y2, z2, u2, v2, nx, ny, nz);
        putVertex(consumer, x3, y3, z3, u3, v3, nx, ny, nz);
        return consumer.bakeQuad();
    }

    private static void putVertex(QuadBakingVertexConsumer consumer,
                                  float x, float y, float z, float u, float v,
                                  float nx, float ny, float nz) {
        consumer.addVertex(x, y, z)
                .setColor(255, 255, 255, 255)
                .setUv(u, v)
                .setUv1(0, 10)
                .setUv2(0, 0)
                .setNormal(nx, ny, nz);
    }

    public static final class Geometry implements IUnbakedGeometry<Geometry> {
        private final ElementsModel coreElements;

        public Geometry(ElementsModel coreElements) {
            this.coreElements = coreElements;
        }

        @Override
        public BakedModel bake(IGeometryBakingContext context, ModelBaker baker,
                               Function<Material, TextureAtlasSprite> spriteGetter,
                               ModelState modelState, ItemOverrides overrides) {
            BakedModel coreModel = coreElements.bake(context, baker, spriteGetter, modelState, overrides);
            TextureAtlasSprite bushySprite = context.hasMaterial("bushy")
                    ? spriteGetter.apply(context.getMaterial("bushy"))
                    : coreModel.getParticleIcon();
            return new SurfaceFoliageBakedModel(coreModel, prebakeVariants(bushySprite));
        }
    }

    public static final class Loader implements IGeometryLoader<Geometry> {
        public static final Loader INSTANCE = new Loader();

        private Loader() {}

        @Override
        public Geometry read(JsonObject jsonObject, JsonDeserializationContext deserializationContext) throws JsonParseException {
            ElementsModel elements = ElementsModel.Loader.INSTANCE.read(jsonObject, deserializationContext);
            return new Geometry(elements);
        }
    }
}
