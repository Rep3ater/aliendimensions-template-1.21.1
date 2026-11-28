package com.alien.dimension.network;

import com.alien.dimension.Aliendimensions;
import com.alien.dimension.core.AlienDimensionProfile;
import com.alien.dimension.core.AlienSpeciesGenome;
import com.alien.dimension.dimension.AlienDimensionManager;
import com.alien.dimension.item.AlienNbtHelper;
import com.alien.dimension.registry.ModItems;
import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * C2S payload sent when a player clicks "Take Spawn Egg" on a species node inside
 * the Xenobiology Field Scanner Concept Map GUI.
 */
public record GiveAlienSpawnEggPayload(String dimensionId, int speciesIndex) implements CustomPacketPayload {

    public static final Type<GiveAlienSpawnEggPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Aliendimensions.MODID, "give_alien_spawn_egg"));

    public static final StreamCodec<ByteBuf, GiveAlienSpawnEggPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, GiveAlienSpawnEggPayload::dimensionId,
            ByteBufCodecs.INT, GiveAlienSpawnEggPayload::speciesIndex,
            GiveAlienSpawnEggPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleOnServer(GiveAlienSpawnEggPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            ResourceLocation dimLoc = ResourceLocation.tryParse(payload.dimensionId());
            if (dimLoc == null) return;

            AlienDimensionProfile profile = AlienDimensionManager.getProfileById(player.server, dimLoc);
            if (profile == null) {
                profile = AlienDimensionManager.getProfile(player.serverLevel());
            }
            if (profile == null) return;

            AlienSpeciesGenome genome = profile.getSpecies(payload.speciesIndex());
            if (genome == null) return;

            ItemStack egg = new ItemStack(ModItems.ALIEN_SPAWN_EGG.get());
            AlienNbtHelper.tagSpawnEgg(egg, profile.dimensionId(), profile.planetName(), genome);

            if (!player.getInventory().add(egg)) {
                player.drop(egg, false);
            }
            player.level().playSound(null, player.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.7f, 1.3f);
            player.sendSystemMessage(Component.literal("✦ Extracted Spawn Egg: ")
                    .withStyle(ChatFormatting.AQUA)
                    .append(Component.literal(genome.commonName()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)));
        });
    }
}
