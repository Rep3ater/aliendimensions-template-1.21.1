package com.alien.dimension.dimension;

import com.alien.dimension.Aliendimensions;
import com.alien.dimension.block.AlienRiftPortalBlock;
import com.alien.dimension.block.AlienRiftPortalBlockEntity;
import com.alien.dimension.core.AlienDimensionProfile;
import com.alien.dimension.core.PlanetaryPresets;
import com.alien.dimension.network.SyncAlienDimensionsPayload;
import com.alien.dimension.registry.ModBlocks;
import com.alien.dimension.worldgen.AlienBiomeSource;
import com.alien.dimension.worldgen.AlienChunkGenerator;
import com.mojang.serialization.Lifecycle;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.RegistrationInfo;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.progress.ChunkProgressListener;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.BorderChangeListener;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.level.storage.DerivedLevelData;
import net.minecraft.world.level.storage.WorldData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Runtime dynamic dimension lifecycle engine for NeoForge 1.21.1.
 * Creates, persists (via Registries.LEVEL_STEM + SavedData), syncs, and teleports
 * players seamlessly into book-decrypted alien dimensions.
 */
public final class AlienDimensionManager {

    public static final ResourceKey<DimensionType> ALIEN_WORLD_TYPE =
            ResourceKey.create(Registries.DIMENSION_TYPE, ResourceLocation.fromNamespaceAndPath(Aliendimensions.MODID, "alien_world"));
    public static final ResourceKey<DimensionType> ALIEN_TWILIGHT_TYPE =
            ResourceKey.create(Registries.DIMENSION_TYPE, ResourceLocation.fromNamespaceAndPath(Aliendimensions.MODID, "alien_twilight"));

    private static final RegistrationInfo STABLE_REG_INFO = new RegistrationInfo(Optional.empty(), Lifecycle.stable());

    private AlienDimensionManager() {}

    @Nullable
    public static AlienDimensionProfile getProfile(ServerLevel level) {
        if (level.getChunkSource().getGenerator() instanceof AlienChunkGenerator gen) {
            return gen.getProfile();
        }
        return AlienDimensionSavedData.get(level.getServer()).getProfile(level.dimension().location());
    }

    @Nullable
    public static AlienDimensionProfile getProfileById(MinecraftServer server, ResourceLocation dimId) {
        return AlienDimensionSavedData.get(server).getProfile(dimId);
    }

    /**
     * Retrieves an existing alien ServerLevel or dynamically synthesizes, registers,
     * attaches, and syncs a brand-new ServerLevel at runtime.
     */
    public static ServerLevel getOrCreateDimension(MinecraftServer server, AlienDimensionProfile profile, @Nullable BlockPos overworldOriginPos) {
        AlienDimensionSavedData savedData = AlienDimensionSavedData.get(server);
        savedData.registerProfile(profile, overworldOriginPos);

        ResourceKey<Level> levelKey = ResourceKey.create(Registries.DIMENSION, profile.dimensionId());
        Map<ResourceKey<Level>, ServerLevel> levelMap = server.forgeGetWorldMap();
        ServerLevel existing = levelMap.get(levelKey);
        if (existing != null) {
            syncProfileToAllPlayers(server, profile);
            return existing;
        }

        Registry<DimensionType> dimTypeReg = server.registryAccess().registryOrThrow(Registries.DIMENSION_TYPE);
        boolean twilight = profile.starClass() == PlanetaryPresets.StarClass.TIDAL_TWILIGHT
                || profile.atmospherePreset() == PlanetaryPresets.AtmospherePreset.ECLIPSE_DUSK;
        Holder<DimensionType> dimTypeHolder = dimTypeReg.getHolder(twilight ? ALIEN_TWILIGHT_TYPE : ALIEN_WORLD_TYPE)
                .orElseGet(() -> dimTypeReg.getHolderOrThrow(ALIEN_WORLD_TYPE));

        // Resolve the planet's cohesive biome list from the server's Biome registry
        Registry<Biome> biomeReg = server.registryAccess().registryOrThrow(Registries.BIOME);
        List<Holder<Biome>> resolvedBiomes = new ArrayList<>();
        for (PlanetaryPresets.AlienBiomeType bt : profile.biomes()) {
            biomeReg.getHolder(bt.biomeKey()).ifPresent(resolvedBiomes::add);
        }
        if (resolvedBiomes.isEmpty()) {
            resolvedBiomes.add(biomeReg.holders().findFirst().orElseThrow());
        }

        AlienBiomeSource biomeSource = new AlienBiomeSource(resolvedBiomes, profile.seed());
        AlienChunkGenerator chunkGenerator = new AlienChunkGenerator(biomeSource, profile.toNbt());
        LevelStem stem = new LevelStem(dimTypeHolder, chunkGenerator);

        // Register LevelStem so vanilla persists this dynamic dimension into level.dat across restarts!
        ResourceKey<LevelStem> stemKey = ResourceKey.create(Registries.LEVEL_STEM, profile.dimensionId());
        Registry<LevelStem> stemRegistry = server.registryAccess().registryOrThrow(Registries.LEVEL_STEM);
        if (stemRegistry instanceof MappedRegistry<LevelStem> mapped && !mapped.containsKey(stemKey)) {
            mapped.unfreeze();
            mapped.register(stemKey, stem, STABLE_REG_INFO);
        }

        WorldData worldData = server.getWorldData();
        DerivedLevelData derivedData = new DerivedLevelData(worldData, worldData.overworldData());
        ChunkProgressListener progressListener = server.progressListenerFactory.create(11);
        ServerLevel overworld = server.overworld();

        ServerLevel newLevel = new ServerLevel(
                server,
                server.executor,
                server.storageSource,
                derivedData,
                levelKey,
                stem,
                progressListener,
                worldData.isDebugWorld(),
                BiomeManager.obfuscateSeed(profile.seed()),
                List.of(),
                false,
                null
        );

        overworld.getWorldBorder().addListener(new BorderChangeListener.DelegateBorderChangeListener(newLevel.getWorldBorder()));
        levelMap.put(levelKey, newLevel);
        server.markWorldsDirty();
        NeoForge.EVENT_BUS.post(new LevelEvent.Load(newLevel));

        syncProfileToAllPlayers(server, profile);
        Aliendimensions.LOGGER.info("Synthesized alien dimension '{}' ({}) [{} | {} | {}G]",
                profile.dimensionId(), profile.planetName(), profile.starClass().displayName,
                profile.tectonicPreset().displayName, String.format("%.2f", profile.gravity()));
        return newLevel;
    }

    public static DimensionTransition createArrivalTransition(MinecraftServer server, Entity entity, AlienDimensionProfile profile, @Nullable BlockPos overworldOrigin) {
        ServerLevel target = getOrCreateDimension(server, profile, overworldOrigin);
        BlockPos landing = findSafeLandingSpot(target, profile);
        ensureReturnPortal(target, landing, profile);

        if (entity instanceof ServerPlayer player) {
            sendArrivalBanner(player, profile);
        }

        Vec3 dest = new Vec3(landing.getX() + 0.5, landing.getY() + 0.2, landing.getZ() + 0.5);
        return new DimensionTransition(target, dest, Vec3.ZERO, entity.getYRot(), entity.getXRot(), DimensionTransition.PLAY_PORTAL_SOUND);
    }

    public static DimensionTransition createReturnTransition(MinecraftServer server, Entity entity, ResourceLocation fromAlienDim) {
        ServerLevel overworld = server.overworld();
        BlockPos returnPos = AlienDimensionSavedData.get(server).getReturnPos(fromAlienDim);
        if (returnPos == null) {
            returnPos = overworld.getSharedSpawnPos();
        }
        // Step 2 blocks out of the portal frame so the player doesn't immediately re-trigger it
        BlockPos safePos = returnPos.offset(2, 0, 0);
        if (!overworld.getBlockState(safePos).isAir() || !overworld.getBlockState(safePos.above()).isAir()) {
            int topY = overworld.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, safePos.getX(), safePos.getZ());
            safePos = new BlockPos(safePos.getX(), topY, safePos.getZ());
        }
        Vec3 dest = new Vec3(safePos.getX() + 0.5, safePos.getY() + 0.1, safePos.getZ() + 0.5);
        return new DimensionTransition(overworld, dest, Vec3.ZERO, entity.getYRot(), entity.getXRot(), DimensionTransition.PLAY_PORTAL_SOUND);
    }

    private static BlockPos findSafeLandingSpot(ServerLevel target, AlienDimensionProfile profile) {
        int sea = profile.seaLevel();
        // Spiral scan from (0,0) for dry solid alien ground
        for (int r = 0; r <= 64; r += 8) {
            for (int dx = -r; dx <= r; dx += Math.max(8, r)) {
                for (int dz = -r; dz <= r; dz += Math.max(8, r)) {
                    target.getChunk(dx >> 4, dz >> 4);
                    int y = target.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, dx, dz);
                    BlockPos p = new BlockPos(dx, y, dz);
                    if (y > sea + 1 && target.getBlockState(p.below()).isSolid()) {
                        return p;
                    }
                }
            }
        }
        // Fallback: build a small alien stone terrace above sea level
        BlockPos fallback = new BlockPos(0, Math.max(sea + 4, 72), 0);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                target.setBlock(fallback.offset(dx, -1, dz), ModBlocks.ALIEN_STONE.get().defaultBlockState(), 3);
                target.setBlock(fallback.offset(dx, 0, dz), Blocks.AIR.defaultBlockState(), 3);
                target.setBlock(fallback.offset(dx, 1, dz), Blocks.AIR.defaultBlockState(), 3);
            }
        }
        return fallback;
    }

    private static void ensureReturnPortal(ServerLevel level, BlockPos landing, AlienDimensionProfile profile) {
        // Check if a return portal already exists nearby
        for (int dx = -8; dx <= 8; dx++) {
            for (int dy = -3; dy <= 4; dy++) {
                for (int dz = -8; dz <= 8; dz++) {
                    if (level.getBlockState(landing.offset(dx, dy, dz)).is(ModBlocks.ALIEN_RIFT_PORTAL.get())) {
                        return;
                    }
                }
            }
        }
        // Build a compact obsidian return rift 3 blocks north of landing
        BlockPos base = landing.offset(-1, 0, -4);
        BlockState frame = Blocks.OBSIDIAN.defaultBlockState();
        BlockState portal = ModBlocks.ALIEN_RIFT_PORTAL.get().defaultBlockState()
                .setValue(AlienRiftPortalBlock.AXIS, Direction.Axis.X);

        for (int x = 0; x < 4; x++) {
            for (int y = 0; y < 5; y++) {
                BlockPos bp = base.offset(x, y, 0);
                boolean border = (x == 0 || x == 3 || y == 0 || y == 4);
                if (border) {
                    level.setBlock(bp, frame, 3);
                } else {
                    level.setBlock(bp, portal, 3);
                    if (level.getBlockEntity(bp) instanceof AlienRiftPortalBlockEntity be) {
                        be.configureAsReturn(profile.dimensionId(), profile.portalColor());
                    }
                }
            }
        }
        // Clear landing pad air & solidify footing
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (!level.getBlockState(landing.offset(dx, -1, dz)).isSolid()) {
                    level.setBlock(landing.offset(dx, -1, dz), ModBlocks.ALIEN_TURF.get().defaultBlockState(), 3);
                }
                level.setBlock(landing.offset(dx, 0, dz), Blocks.AIR.defaultBlockState(), 3);
                level.setBlock(landing.offset(dx, 1, dz), Blocks.AIR.defaultBlockState(), 3);
            }
        }
    }

    public static void sendArrivalBanner(ServerPlayer player, AlienDimensionProfile profile) {
        player.sendSystemMessage(Component.literal("══════════════════════════════════")
                .withStyle(ChatFormatting.DARK_AQUA));
        player.sendSystemMessage(Component.literal("  Arrived at " + profile.planetName())
                .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
        player.sendSystemMessage(Component.literal("  Codex: \"" + profile.sourceBookTitle() + "\"")
                .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        player.sendSystemMessage(Component.literal("  Star: " + profile.starClass().displayName
                        + " | Gravity: " + String.format("%.2fG", profile.gravity()))
                .withStyle(ChatFormatting.YELLOW));
        player.sendSystemMessage(Component.literal("  Tectonics: " + profile.tectonicPreset().displayName
                        + " | Atmosphere: " + profile.atmospherePreset().displayName)
                .withStyle(ChatFormatting.GREEN));
        player.sendSystemMessage(Component.literal("  Use the Xenobiology Scanner or /aliendim species to study the local ecosystem.")
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        player.sendSystemMessage(Component.literal("══════════════════════════════════")
                .withStyle(ChatFormatting.DARK_AQUA));
    }

    public static void syncAllProfilesToPlayer(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server == null) return;
        // Also ensure any loaded alien ServerLevel whose chunk generator has a profile is registered
        AlienDimensionSavedData saved = AlienDimensionSavedData.get(server);
        for (ServerLevel lvl : server.getAllLevels()) {
            if (lvl.getChunkSource().getGenerator() instanceof AlienChunkGenerator gen) {
                if (saved.getProfile(gen.getProfile().dimensionId()) == null) {
                    saved.registerProfile(gen.getProfile(), null);
                }
            }
        }
        var all = saved.getAllProfiles();
        if (!all.isEmpty()) {
            PacketDistributor.sendToPlayer(player, SyncAlienDimensionsPayload.ofProfiles(all));
        }
    }

    public static void syncProfileToAllPlayers(MinecraftServer server, AlienDimensionProfile profile) {
        SyncAlienDimensionsPayload payload = SyncAlienDimensionsPayload.ofSingle(profile);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.connection.hasChannel(payload)) {
                PacketDistributor.sendToPlayer(player, payload);
            }
        }
    }

    public static boolean deleteDimension(MinecraftServer server, ResourceLocation dimId) {
        AlienDimensionSavedData savedData = AlienDimensionSavedData.get(server);
        AlienDimensionProfile profile = savedData.getProfile(dimId);
        if (profile == null) {
            for (AlienDimensionProfile p : savedData.getAllProfiles()) {
                if (p.dimensionId().getPath().equalsIgnoreCase(dimId.getPath())
                        || p.planetName().equalsIgnoreCase(dimId.getPath())) {
                    profile = p;
                    dimId = p.dimensionId();
                    break;
                }
            }
        }
        if (profile == null) return false;

        ResourceKey<Level> levelKey = ResourceKey.create(Registries.DIMENSION, dimId);
        Map<ResourceKey<Level>, ServerLevel> levelMap = server.forgeGetWorldMap();
        ServerLevel targetLevel = levelMap.get(levelKey);

        // Safely evacuate any players in the deleted dimension back to Overworld
        if (targetLevel != null) {
            for (ServerPlayer player : new ArrayList<>(targetLevel.players())) {
                DimensionTransition ret = createReturnTransition(server, player, dimId);
                player.changeDimension(ret);
                player.sendSystemMessage(Component.literal("The alien dimension you were in was erased from existence!")
                        .withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
            }
            try {
                targetLevel.save(null, true, false);
                targetLevel.close();
            } catch (Exception e) {
                Aliendimensions.LOGGER.warn("Failed to close ServerLevel for deleted dimension {}", dimId, e);
            }
            levelMap.remove(levelKey);
            NeoForge.EVENT_BUS.post(new LevelEvent.Unload(targetLevel));
        }

        // Remove from persistent saved data
        savedData.removeProfile(dimId);

        // Delete world files from disk
        try {
            java.nio.file.Path dimPath = server.storageSource.getDimensionPath(levelKey);
            if (java.nio.file.Files.exists(dimPath)) {
                try (var stream = java.nio.file.Files.walk(dimPath)) {
                    stream.sorted(java.util.Comparator.reverseOrder())
                            .map(java.nio.file.Path::toFile)
                            .forEach(java.io.File::delete);
                }
            }
        } catch (Exception e) {
            Aliendimensions.LOGGER.warn("Failed to wipe dimension files for {}", dimId, e);
        }

        server.markWorldsDirty();
        // Broadcast removal sync to all connected players
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            PacketDistributor.sendToPlayer(player, SyncAlienDimensionsPayload.ofProfiles(savedData.getAllProfiles()));
        }
        return true;
    }
}
