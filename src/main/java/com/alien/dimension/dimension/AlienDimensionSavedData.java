package com.alien.dimension.dimension;

import com.alien.dimension.core.AlienDimensionProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Persists all discovered alien dimensions and their Overworld return-portal coordinates
 * in the Overworld's DimensionDataStorage.
 */
public class AlienDimensionSavedData extends SavedData {
    private static final String DATA_NAME = "aliendimensions_registry";

    private final Map<ResourceLocation, AlienDimensionProfile> profiles = new LinkedHashMap<>();
    private final Map<ResourceLocation, BlockPos> overworldReturnPositions = new LinkedHashMap<>();

    public static AlienDimensionSavedData get(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        return overworld.getDataStorage().computeIfAbsent(
                new Factory<>(AlienDimensionSavedData::new, AlienDimensionSavedData::load, null),
                DATA_NAME
        );
    }

    public void registerProfile(AlienDimensionProfile profile, @Nullable BlockPos returnPos) {
        profiles.put(profile.dimensionId(), profile);
        if (returnPos != null && !overworldReturnPositions.containsKey(profile.dimensionId())) {
            overworldReturnPositions.put(profile.dimensionId(), returnPos.immutable());
        }
        setDirty();
    }

    public void updateReturnPos(ResourceLocation dimId, BlockPos returnPos) {
        overworldReturnPositions.put(dimId, returnPos.immutable());
        setDirty();
    }

    public boolean removeProfile(ResourceLocation dimId) {
        boolean removed = profiles.remove(dimId) != null;
        overworldReturnPositions.remove(dimId);
        if (removed) {
            setDirty();
        }
        return removed;
    }

    @Nullable
    public AlienDimensionProfile getProfile(ResourceLocation dimId) {
        return profiles.get(dimId);
    }

    @Nullable
    public BlockPos getReturnPos(ResourceLocation dimId) {
        return overworldReturnPositions.get(dimId);
    }

    public Collection<AlienDimensionProfile> getAllProfiles() {
        return Collections.unmodifiableCollection(profiles.values());
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (AlienDimensionProfile p : profiles.values()) {
            CompoundTag entry = new CompoundTag();
            entry.put("profile", p.toNbt());
            BlockPos ret = overworldReturnPositions.get(p.dimensionId());
            if (ret != null) {
                entry.putInt("retX", ret.getX());
                entry.putInt("retY", ret.getY());
                entry.putInt("retZ", ret.getZ());
            }
            list.add(entry);
        }
        tag.put("entries", list);
        return tag;
    }

    public static AlienDimensionSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        AlienDimensionSavedData data = new AlienDimensionSavedData();
        ListTag list = tag.getList("entries", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            AlienDimensionProfile p = AlienDimensionProfile.fromNbt(entry.getCompound("profile"));
            data.profiles.put(p.dimensionId(), p);
            if (entry.contains("retX")) {
                data.overworldReturnPositions.put(p.dimensionId(),
                        new BlockPos(entry.getInt("retX"), entry.getInt("retY"), entry.getInt("retZ")));
            }
        }
        return data;
    }
}
