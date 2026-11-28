package com.alien.dimension.network;

import com.alien.dimension.Aliendimensions;
import com.alien.dimension.core.AlienDimensionProfile;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

/**
 * Syncs discovered AlienDimensionProfiles and dynamic dimension keys from server to client.
 */
public record SyncAlienDimensionsPayload(List<CompoundTag> profileTags) implements CustomPacketPayload {

    public static final Type<SyncAlienDimensionsPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Aliendimensions.MODID, "sync_alien_dimensions"));

    public static final StreamCodec<ByteBuf, SyncAlienDimensionsPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.COMPOUND_TAG.apply(ByteBufCodecs.list()),
            SyncAlienDimensionsPayload::profileTags,
            SyncAlienDimensionsPayload::new
    );

    public static SyncAlienDimensionsPayload ofProfiles(Iterable<AlienDimensionProfile> profiles) {
        List<CompoundTag> list = new ArrayList<>();
        for (AlienDimensionProfile p : profiles) {
            list.add(p.toNbt());
        }
        return new SyncAlienDimensionsPayload(list);
    }

    public static SyncAlienDimensionsPayload ofSingle(AlienDimensionProfile profile) {
        return new SyncAlienDimensionsPayload(List.of(profile.toNbt()));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleOnClient(SyncAlienDimensionsPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientPayloadHandler.handleSyncDimensions(payload));
    }
}
