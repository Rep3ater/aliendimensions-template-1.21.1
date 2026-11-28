package com.alien.dimension.network;

import com.alien.dimension.client.ClientDimensionRegistry;
import com.alien.dimension.client.gui.XenobiologyScannerScreen;
import com.alien.dimension.core.AlienDimensionProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.util.Set;

/**
 * Client-only handler isolated from dedicated server classloading.
 */
public final class ClientPayloadHandler {
    private ClientPayloadHandler() {}

    public static void handleSyncDimensions(SyncAlienDimensionsPayload payload) {
        LocalPlayer player = Minecraft.getInstance().player;
        Set<ResourceKey<Level>> clientLevels = player != null && player.connection != null
                ? player.connection.levels()
                : null;

        for (CompoundTag tag : payload.profileTags()) {
            AlienDimensionProfile profile = AlienDimensionProfile.fromNbt(tag);
            ClientDimensionRegistry.put(profile);
            if (clientLevels != null) {
                ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, profile.dimensionId());
                try {
                    clientLevels.add(key);
                } catch (UnsupportedOperationException ignored) {
                }
            }
        }
    }

    public static void handleOpenScannerGui(OpenScannerGuiPayload payload) {
        AlienDimensionProfile profile = AlienDimensionProfile.fromNbt(payload.profileNbt());
        ClientDimensionRegistry.put(profile);
        Minecraft.getInstance().setScreen(new XenobiologyScannerScreen(profile, payload.preselectedSpeciesIndex()));
    }
}
