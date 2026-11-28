package com.alien.dimension.client.model;

import com.alien.dimension.Aliendimensions;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;

/**
 * Registers M2 custom block geometry loaders on the mod event bus (client-only).
 */
@EventBusSubscriber(modid = Aliendimensions.MODID, value = Dist.CLIENT)
public final class AlienModelLoaders {
    public static final ResourceLocation SURFACE_FOLIAGE_LOADER =
            ResourceLocation.fromNamespaceAndPath(Aliendimensions.MODID, "surface_foliage");
    public static final ResourceLocation CONNECTIVE_BLOCK_LOADER =
            ResourceLocation.fromNamespaceAndPath(Aliendimensions.MODID, "connective_block");

    private AlienModelLoaders() {}

    @SubscribeEvent
    public static void onRegisterGeometryLoaders(ModelEvent.RegisterGeometryLoaders event) {
        event.register(SURFACE_FOLIAGE_LOADER, SurfaceFoliageBakedModel.Loader.INSTANCE);
        event.register(CONNECTIVE_BLOCK_LOADER, ConnectiveBakedModel.Loader.INSTANCE);
    }
}
