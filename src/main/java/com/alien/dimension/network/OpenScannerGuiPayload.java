package com.alien.dimension.network;

import com.alien.dimension.Aliendimensions;
import com.alien.dimension.core.AlienDimensionProfile;
import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * S2C payload opening the interactive Xenobiology Concept Map GUI on the client,
 * optionally pre-focused on a specific scanned AlienCreature species index (-1 = full overview).
 */
public record OpenScannerGuiPayload(CompoundTag profileNbt, int preselectedSpeciesIndex) implements CustomPacketPayload {

    public static final Type<OpenScannerGuiPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Aliendimensions.MODID, "open_scanner_gui"));

    public static final StreamCodec<ByteBuf, OpenScannerGuiPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.COMPOUND_TAG, OpenScannerGuiPayload::profileNbt,
            ByteBufCodecs.INT, OpenScannerGuiPayload::preselectedSpeciesIndex,
            OpenScannerGuiPayload::new
    );

    public static OpenScannerGuiPayload of(AlienDimensionProfile profile, int speciesIndex) {
        return new OpenScannerGuiPayload(profile.toNbt(), speciesIndex);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleOnClient(OpenScannerGuiPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientPayloadHandler.handleOpenScannerGui(payload));
    }
}
