package com.alien.dimension.command;

import com.alien.dimension.core.AlienDimensionProfile;
import com.alien.dimension.core.AlienSpeciesGenome;
import com.alien.dimension.core.BookCipher;
import com.alien.dimension.dimension.AlienDimensionManager;
import com.alien.dimension.dimension.AlienDimensionSavedData;
import com.alien.dimension.entity.AlienCreatureEntity;
import com.alien.dimension.item.XenobiologyScannerItem;
import com.alien.dimension.registry.ModEntities;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.portal.DimensionTransition;

/**
 * Administrative and exploration commands for rapid testing and xenobiological inspection:
 * /aliendim warp <any text code>
 * /aliendim random
 * /aliendim info
 * /aliendim species
 * /aliendim spawn <0-7>
 * /aliendim list
 * /aliendim return
 */
public final class AlienDimCommand {

    private AlienDimCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("aliendim")
                .requires(src -> src.hasPermission(0))
                .then(Commands.literal("warp")
                        .then(Commands.argument("code", StringArgumentType.greedyString())
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    String code = StringArgumentType.getString(ctx, "code");
                                    AlienDimensionProfile profile = BookCipher.decryptCode(code, code);
                                    DimensionTransition transition = AlienDimensionManager.createArrivalTransition(
                                            ctx.getSource().getServer(), player, profile, player.blockPosition());
                                    player.changeDimension(transition);
                                    return 1;
                                })))
                .then(Commands.literal("random")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            long randomSeed = ctx.getSource().getServer().overworld().getRandom().nextLong();
                            String randomCode = "Planet-" + Long.toHexString(randomSeed).toUpperCase();
                            AlienDimensionProfile profile = BookCipher.decryptCode(randomCode, randomCode);
                            player.sendSystemMessage(Component.literal("Generating random exoplanet: ")
                                    .withStyle(ChatFormatting.LIGHT_PURPLE)
                                    .append(Component.literal(profile.planetName()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                                    .append(Component.literal(" [" + profile.chemistry().name() + "]").withStyle(ChatFormatting.AQUA)));
                            DimensionTransition transition = AlienDimensionManager.createArrivalTransition(
                                    ctx.getSource().getServer(), player, profile, player.blockPosition());
                            player.changeDimension(transition);
                            return 1;
                        }))
                .then(Commands.literal("info")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            AlienDimensionProfile profile = AlienDimensionManager.getProfile(player.serverLevel());
                            if (profile == null) {
                                ctx.getSource().sendFailure(Component.literal("You are not currently inside an alien dimension."));
                                return 0;
                            }
                            XenobiologyScannerItem.sendPlanetaryReport(player, profile);
                            return 1;
                        }))
                .then(Commands.literal("species")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            AlienDimensionProfile profile = AlienDimensionManager.getProfile(player.serverLevel());
                            if (profile == null) {
                                ctx.getSource().sendFailure(Component.literal("You are not currently inside an alien dimension."));
                                return 0;
                            }
                            player.sendSystemMessage(Component.literal("=== TROPHIC WEB OF " + profile.planetName() + " ===")
                                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                            for (AlienSpeciesGenome g : profile.faunaSpecies()) {
                                player.sendSystemMessage(Component.literal("[" + g.speciesIndex() + "] ")
                                        .withStyle(ChatFormatting.YELLOW)
                                        .append(Component.literal(g.commonName()).withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
                                        .append(Component.literal(" (" + g.scientificName() + ")").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC))
                                        .append(Component.literal(" | " + g.trophicRole().displayName
                                                + " | " + g.bodyPlan().displayName
                                                + " (" + g.legCount() + " legs, " + g.armType().displayName + ")").withStyle(ChatFormatting.GREEN)));
                            }
                            return 1;
                        }))
                .then(Commands.literal("spawn")
                        .then(Commands.argument("index", IntegerArgumentType.integer(0, 7))
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    ServerLevel level = player.serverLevel();
                                    AlienDimensionProfile profile = AlienDimensionManager.getProfile(level);
                                    if (profile == null) {
                                        profile = BookCipher.decryptCode("Overworld Specimen", "default_specimen");
                                    }
                                    int idx = IntegerArgumentType.getInteger(ctx, "index");
                                    AlienSpeciesGenome genome = profile.getSpecies(idx);
                                    if (genome == null) return 0;

                                    AlienCreatureEntity entity = ModEntities.ALIEN_CREATURE.get().create(level);
                                    if (entity != null) {
                                        var look = player.getLookAngle().scale(3.0);
                                        entity.moveTo(player.getX() + look.x, player.getY() + 0.5, player.getZ() + look.z, player.getYRot(), 0);
                                        entity.initializeFromGenome(profile.dimensionId(), genome);
                                        level.addFreshEntity(entity);
                                        player.sendSystemMessage(Component.literal("Spawned " + genome.commonName()
                                                + " (" + genome.trophicRole().displayName + ")").withStyle(ChatFormatting.AQUA));
                                    }
                                    return 1;
                                })))
                .then(Commands.literal("primate")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            ServerLevel level = player.serverLevel();
                            AlienDimensionProfile profile = AlienDimensionManager.getProfile(level);
                            if (profile == null) {
                                profile = BookCipher.decryptCode("Primate Enclave", "primate_tribal_homeworld");
                            }

                            // Search profile for an existing primate-archetype species or synthesize a dimension-authentic tribal primate
                            AlienSpeciesGenome primateGenome = null;
                            for (AlienSpeciesGenome g : profile.faunaSpecies()) {
                                if (g.phylum() == AlienSpeciesGenome.Phylum.MAMMAL
                                        && com.alien.dimension.client.entity.AlienHeadArchetypes.selectArchetype(g) == com.alien.dimension.client.entity.AlienHeadArchetypes.HeadArchetype.MAMMAL_APE_PRIMATE) {
                                    primateGenome = g;
                                    break;
                                }
                            }
                            if (primateGenome == null) {
                                // Deterministic synthesis from BookCipher using dimension seed
                                AlienDimensionProfile synth = BookCipher.decryptCode("Simia " + profile.planetName(), "primate_tribal_" + profile.planetName());
                                primateGenome = synth.faunaSpecies().stream()
                                        .filter(sp -> sp.phylum() == AlienSpeciesGenome.Phylum.MAMMAL)
                                        .findFirst()
                                        .orElse(synth.faunaSpecies().get(0));
                            }

                            AlienCreatureEntity entity = ModEntities.ALIEN_CREATURE.get().create(level);
                            if (entity != null) {
                                var look = player.getLookAngle().scale(3.0);
                                entity.moveTo(player.getX() + look.x, player.getY() + 0.5, player.getZ() + look.z, player.getYRot(), 0);
                                entity.initializeFromGenome(profile.dimensionId(), primateGenome);
                                // Ensure it is wearing a tribal mask
                                if (entity.getMaskType() == 0) {
                                    entity.setMaskType(1 + level.getRandom().nextInt(4));
                                }
                                level.addFreshEntity(entity);
                                String maskName = switch (entity.getMaskType()) {
                                    case 1 -> "Shaman Mask";
                                    case 2 -> "Warrior Mask";
                                    case 3 -> "Elder Mask";
                                    case 4 -> "Forager Mask";
                                    default -> "No Mask";
                                };
                                player.sendSystemMessage(Component.literal("Spawned Primate of " + profile.planetName() + ": ")
                                        .withStyle(ChatFormatting.GOLD)
                                        .append(Component.literal(primateGenome.commonName()).withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
                                        .append(Component.literal(" wearing [" + maskName + "]").withStyle(ChatFormatting.LIGHT_PURPLE))
                                        .append(Component.literal(" (Right-click with dimension crystals/bulbs/steaks to barter!)").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC)));
                            }
                            return 1;
                        }))
                .then(Commands.literal("mask")
                        .then(Commands.argument("type", IntegerArgumentType.integer(1, 4))
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    int type = IntegerArgumentType.getInteger(ctx, "type");
                                    var item = AlienCreatureEntity.getMaskItemForType(type);
                                    if (item != null) {
                                        player.getInventory().add(new net.minecraft.world.item.ItemStack(item));
                                        player.sendSystemMessage(Component.literal("Received ")
                                                .append(item.getName(new net.minecraft.world.item.ItemStack(item)))
                                                .withStyle(ChatFormatting.GREEN));
                                    }
                                    return 1;
                                })))
                .then(Commands.literal("list")
                        .executes(ctx -> {
                            var all = AlienDimensionSavedData.get(ctx.getSource().getServer()).getAllProfiles();
                            if (all.isEmpty()) {
                                ctx.getSource().sendSuccess(() -> Component.literal("No alien dimensions discovered yet."), false);
                                return 1;
                            }
                            ctx.getSource().sendSuccess(() -> Component.literal("Discovered Alien Dimensions (" + all.size() + "):").withStyle(ChatFormatting.AQUA), false);
                            for (AlienDimensionProfile p : all) {
                                ctx.getSource().sendSuccess(() -> Component.literal(" - " + p.planetName()
                                        + " [" + p.dimensionId().getPath() + "] from \"" + p.sourceBookTitle() + "\"").withStyle(ChatFormatting.GRAY), false);
                            }
                            return 1;
                        }))
                .then(Commands.literal("return")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            DimensionTransition ret = AlienDimensionManager.createReturnTransition(
                                    ctx.getSource().getServer(), player, player.serverLevel().dimension().location());
                            player.changeDimension(ret);
                            return 1;
                        }))
        );
    }
}
