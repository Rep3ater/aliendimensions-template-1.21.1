package com.alien.dimension;

import com.alien.dimension.command.AlienDimCommand;
import com.alien.dimension.compat.MinepathyCompat;
import com.alien.dimension.compat.PixelGoreCompat;
import com.alien.dimension.dimension.AlienBlockDropsHandler;
import com.alien.dimension.dimension.AlienDimensionManager;
import com.alien.dimension.dimension.AlienGravityHandler;
import com.alien.dimension.dimension.BookPortalTransformHandler;
import com.alien.dimension.entity.AlienCreatureEntity;
import com.alien.dimension.entity.AlienEcosystemSpawner;
import com.alien.dimension.network.GiveAlienSpawnEggPayload;
import com.alien.dimension.network.OpenScannerGuiPayload;
import com.alien.dimension.network.SyncAlienDimensionsPayload;
import com.alien.dimension.registry.*;
import com.alien.dimension.test.AlienDimensionGameTests;
import com.mojang.logging.LogUtils;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.slf4j.Logger;

@Mod(Aliendimensions.MODID)
public class Aliendimensions {
    public static final String MODID = "aliendimensions";
    public static final Logger LOGGER = LogUtils.getLogger();

    public Aliendimensions(IEventBus modEventBus, ModContainer modContainer) {
        // Core Registries
        ModBlocks.BLOCKS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModItems.CREATIVE_TABS.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        ModEntities.ENTITIES.register(modEventBus);
        ModWorldGen.CHUNK_GENERATORS.register(modEventBus);
        ModWorldGen.BIOME_SOURCES.register(modEventBus);
        ModRecipes.RECIPE_SERIALIZERS.register(modEventBus);

        // Mod Bus Listeners
        modEventBus.addListener(this::onRegisterPayloads);
        modEventBus.addListener(this::onEntityAttributeCreation);
        modEventBus.addListener(this::onRegisterGameTests);

        // Game Bus Listeners
        NeoForge.EVENT_BUS.register(this);
        NeoForge.EVENT_BUS.register(new BookPortalTransformHandler());
        NeoForge.EVENT_BUS.register(new AlienGravityHandler());
        NeoForge.EVENT_BUS.register(new AlienEcosystemSpawner());
        NeoForge.EVENT_BUS.register(new AlienBlockDropsHandler());

        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
        LOGGER.info("Alien Dimensions initialized [Minepathy compat={}, PixelGore compat={}].",
                MinepathyCompat.isLoaded(), PixelGoreCompat.isLoaded());
    }

    private void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar(MODID);
        registrar.playToClient(
                SyncAlienDimensionsPayload.TYPE,
                SyncAlienDimensionsPayload.STREAM_CODEC,
                SyncAlienDimensionsPayload::handleOnClient
        );
        registrar.playToClient(
                OpenScannerGuiPayload.TYPE,
                OpenScannerGuiPayload.STREAM_CODEC,
                OpenScannerGuiPayload::handleOnClient
        );
        registrar.playToServer(
                GiveAlienSpawnEggPayload.TYPE,
                GiveAlienSpawnEggPayload.STREAM_CODEC,
                GiveAlienSpawnEggPayload::handleOnServer
        );
    }

    private void onEntityAttributeCreation(EntityAttributeCreationEvent event) {
        event.put(ModEntities.ALIEN_CREATURE.get(), AlienCreatureEntity.createAttributes().build());
    }

    private void onRegisterGameTests(RegisterGameTestsEvent event) {
        event.register(AlienDimensionGameTests.class);
    }

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        AlienDimCommand.register(event.getDispatcher());
    }

    @SubscribeEvent
    public void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            AlienDimensionManager.syncAllProfilesToPlayer(player);
        }
    }

    @SubscribeEvent
    public void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            AlienDimensionManager.syncAllProfilesToPlayer(player);
        }
    }
}
