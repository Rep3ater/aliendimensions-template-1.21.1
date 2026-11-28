package com.alien.dimension.item;

import com.alien.dimension.core.AlienDimensionProfile;
import com.alien.dimension.core.AlienSpeciesGenome;
import com.alien.dimension.core.BookCipher;
import com.alien.dimension.core.FloraSpeciesSpec;
import com.alien.dimension.dimension.AlienDimensionManager;
import com.alien.dimension.entity.AlienCreatureEntity;
import com.alien.dimension.network.OpenScannerGuiPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Field scanner allowing players to analyze any alien organism's genome, anatomy,
 * trophic role, and hunger state, OR scan the current alien dimension's astrobiological profile.
 */
public class XenobiologyScannerItem extends Item {

    public XenobiologyScannerItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof AlienCreatureEntity creature)) {
            return InteractionResult.PASS;
        }
        if (!player.level().isClientSide() && player instanceof ServerPlayer sp) {
            player.level().playSound(null, target.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8f, 1.4f);

            // Open the visual Concept Map GUI focused directly on this creature's species!
            AlienDimensionProfile profile = null;
            ResourceLocation homeDim = ResourceLocation.tryParse(creature.getHomeDimensionId());
            if (homeDim != null) {
                profile = AlienDimensionManager.getProfileById(sp.server, homeDim);
            }
            if (profile == null) {
                profile = AlienDimensionManager.getProfile(sp.serverLevel());
            }
            if (profile == null) {
                profile = BookCipher.decryptCode("Specimen Analysis", creature.getHomeDimensionId());
            }
            PacketDistributor.sendToPlayer(sp, OpenScannerGuiPayload.of(profile, creature.getSpeciesIndex()));
        }
        return InteractionResult.sidedSuccess(player.level().isClientSide());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && level instanceof ServerLevel sl && player instanceof ServerPlayer sp) {
            AlienDimensionProfile p = AlienDimensionManager.getProfile(sl);
            if (p == null) {
                sp.sendSystemMessage(Component.literal("No alien biosphere detected here. Throw a signed Written Book into a Nether Portal (or use the Rift Catalyst) to enter an alien dimension!")
                        .withStyle(ChatFormatting.YELLOW));
            } else {
                level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.5f, 1.5f);
                PacketDistributor.sendToPlayer(sp, OpenScannerGuiPayload.of(p, -1));
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    public static void sendPlanetaryReport(ServerPlayer sp, AlienDimensionProfile p) {
        sp.sendSystemMessage(Component.literal("═══ PLANETARY BIOSCAN: " + p.planetName() + " ═══").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
        sp.sendSystemMessage(Component.literal("  Codex: \"" + p.sourceBookTitle() + "\" | ID: " + p.dimensionId().getPath()).withStyle(ChatFormatting.GRAY));
        sp.sendSystemMessage(Component.literal("  Star: " + p.starClass().displayName + " (" + p.starClass().description + ")").withStyle(ChatFormatting.YELLOW));
        sp.sendSystemMessage(Component.literal("  Tectonics: " + p.tectonicPreset().displayName
                + " | Gravity: " + String.format("%.2fG", p.gravity())
                + " | Sea Level: Y=" + p.seaLevel()).withStyle(ChatFormatting.GREEN));
        sp.sendSystemMessage(Component.literal("  Atmosphere: " + p.atmospherePreset().displayName
                + " | Weather: " + p.weatherType().displayName
                + (p.hasRingedGiant() ? " | Ringed Giant Visible" : "")
                + (p.hasBinaryStar() ? " | Binary Star" : "")).withStyle(ChatFormatting.LIGHT_PURPLE));

        String biomeNames = p.biomes().stream().map(b -> b.displayName).collect(Collectors.joining(", "));
        sp.sendSystemMessage(Component.literal("  Biomes: " + biomeNames).withStyle(ChatFormatting.WHITE));

        String floraNames = p.floraSpecies().stream()
                .map(FloraSpeciesSpec::commonName)
                .collect(Collectors.joining(", "));
        sp.sendSystemMessage(Component.literal("  Native Flora: " + floraNames).withStyle(ChatFormatting.DARK_GREEN));
        sp.sendSystemMessage(Component.literal("  Evolved Trophic Web (" + p.faunaSpecies().size() + " species):").withStyle(ChatFormatting.GOLD));
        for (AlienSpeciesGenome g : p.faunaSpecies()) {
            sp.sendSystemMessage(Component.literal("   [" + g.speciesIndex() + "] " + g.commonName()
                    + " (" + g.scientificName() + ") — " + g.trophicRole().displayName).withStyle(ChatFormatting.GRAY));
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Right-click an Alien Creature to scan its genome & trophic role.").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("Right-click in air to scan the current planet's ecosystem.").withStyle(ChatFormatting.GRAY));
    }
}
