package com.alien.dimension.client.model;

import com.alien.dimension.block.ConnectiveAlienBlock;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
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
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.ElementsModel;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import net.neoforged.neoforge.client.model.geometry.IGeometryBakingContext;
import net.neoforged.neoforge.client.model.geometry.IGeometryLoader;
import net.neoforged.neoforge.client.model.geometry.IUnbakedGeometry;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Function;

/**
 * Baked model wrapper for 6-way connective alien blocks (F15).
 * Reads {@link ConnectiveAlienBlock#getConnectionMask} into {@link #CONNECTION_MASK} and
 * culls connected interior faces while preserving item/fallback rendering when {@code state == null}.
 */
public class ConnectiveBakedModel extends BakedModelWrapper<BakedModel> {
    public static final ModelProperty<Integer> CONNECTION_MASK = new ModelProperty<>();

    public ConnectiveBakedModel(BakedModel originalModel) {
        super(originalModel);
    }

    @Override
    public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData modelData) {
        if (state != null && state.getBlock() instanceof ConnectiveAlienBlock connective) {
            int mask = connective.getConnectionMask(level, pos);
            return modelData.derive().with(CONNECTION_MASK, mask).build();
        }
        return modelData;
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand) {
        return getQuads(state, side, rand, ModelData.EMPTY, null);
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand,
                                    ModelData extraData, @Nullable RenderType renderType) {
        if (state != null && side != null) {
            Integer maskObj = extraData.get(CONNECTION_MASK);
            int mask = maskObj != null ? maskObj : 0;
            if ((mask & (1 << side.ordinal())) != 0) {
                return List.of();
            }
        }
        return originalModel.getQuads(state, side, rand, extraData, renderType);
    }

    public static final class Geometry implements IUnbakedGeometry<Geometry> {
        private final ElementsModel elements;

        public Geometry(ElementsModel elements) {
            this.elements = elements;
        }

        @Override
        public BakedModel bake(IGeometryBakingContext context, ModelBaker baker,
                               Function<Material, TextureAtlasSprite> spriteGetter,
                               ModelState modelState, ItemOverrides overrides) {
            BakedModel baked = elements.bake(context, baker, spriteGetter, modelState, overrides);
            return new ConnectiveBakedModel(baked);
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
