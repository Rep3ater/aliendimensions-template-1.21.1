package com.alien.dimension.client;

import com.alien.dimension.core.AlienDimensionProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Client-side cache of synced AlienDimensionProfiles for rendering skyboxes,
 * block color tints, ambient weather particles, and procedural fauna skins.
 */
public final class ClientDimensionRegistry {
    private static final Map<ResourceLocation, AlienDimensionProfile> PROFILES = new ConcurrentHashMap<>();

    private ClientDimensionRegistry() {}

    public static void put(AlienDimensionProfile profile) {
        PROFILES.put(profile.dimensionId(), profile);
    }

    public static void putAll(Collection<AlienDimensionProfile> profiles) {
        for (AlienDimensionProfile p : profiles) {
            PROFILES.put(p.dimensionId(), p);
        }
    }

    @Nullable
    public static AlienDimensionProfile get(ResourceLocation dimId) {
        return PROFILES.get(dimId);
    }

    @Nullable
    public static AlienDimensionProfile getForLevel(@Nullable Level level) {
        if (level == null) return null;
        return PROFILES.get(level.dimension().location());
    }

    @Nullable
    public static AlienDimensionProfile getActiveProfile() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return null;
        return PROFILES.get(mc.level.dimension().location());
    }

    public static void clear() {
        PROFILES.clear();
    }
}
