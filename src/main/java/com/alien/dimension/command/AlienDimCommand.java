package com.alien.dimension.command;

import com.alien.dimension.Aliendimensions;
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
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.portal.DimensionTransition;

import java.util.stream.Stream;

/**
 * Administrative and exploration commands for rapid testing, xenobiological inspection,
 * creature spawning, and dimension lifecycle management:
 * /aliendim warp <code / book title>
 * /aliendim random
 * /aliendim info
 * /aliendim species
 * /aliendim spawn <0-7>
 * /aliendim ape (or /alien ape, /alienape, /aliendim primate)
 * /aliendim delete <dimension_id / planet_name> (or /aliendim delete to purge current dimension)
 * /aliendim list
 * /aliendim return
 */
public final class AlienDimCommand {

    private AlienDimCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(buildRoot("aliendim"));
        dispatcher.register(buildRoot("alien"));
        dispatcher.register(Commands.literal("alienape")
                .requires(src -> src.hasPermission(0))
                .executes(AlienDimCommand::executeSummonApe));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildRoot(String name) {
        return Commands.literal(name)
                .requires(src -> src.hasPermission(0))
                .then(Commands.literal("warp")
                        .then(Commands.argument("code", StringArgumentType.greedyString())
                                .executes(AlienDimCommand::executeWarp)))
                .then(Commands.literal("random")
                        .executes(AlienDimCommand::executeRandom))
                .then(Commands.literal("info")
                        .executes(AlienDimCommand::executeInfo))
                .then(Commands.literal("species")
                        .executes(AlienDimCommand::executeSpecies))
                .then(Commands.literal("spawn")
                        .then(Commands.argument("index", IntegerArgumentType.integer(0, 7))
                                .executes(AlienDimCommand::executeSpawn)))
                .then(Commands.literal("ape")
                        .executes(AlienDimCommand::executeSummonApe))
                .then(Commands.literal("primate")
                        .executes(AlienDimCommand::executeSummonApe))
                .then(Commands.literal("delete")
                        .then(Commands.argument("dimension", StringArgumentType.string())
                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                                        AlienDimensionSavedData.get(ctx.getSource().getServer()).getAllProfiles().stream()
                                                .flatMap(p -> Stream.of(p.dimensionId().getPath(), p.planetName())),
                                        builder))
                                .executes(AlienDimCommand::executeDeleteArg))
                        .executes(AlienDimCommand::executeDeleteCurrent))
                .then(Commands.literal("deletedim")
                        .then(Commands.argument("dimension", StringArgumentType.string())
                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                                        AlienDimensionSavedData.get(ctx.getSource().getServer()).getAllProfiles().stream()
                                                .flatMap(p -> Stream.of(p.dimensionId().getPath(), p.planetName())),
                                        builder))
                                .executes(AlienDimCommand::executeDeleteArg))
                        .executes(AlienDimCommand::executeDeleteCurrent))
                .then(Commands.literal("mask")
                        .then(Commands.argument("type", IntegerArgumentType.integer(1, 4))
                                .executes(AlienDimCommand::executeMask)))
                .then(Commands.literal("list")
                        .executes(AlienDimCommand::executeList))
                .then(Commands.literal("return")
                        .executes(AlienDimCommand::executeReturn));
    }

    private static int executeWarp(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        String code = StringArgumentType.getString(ctx, "code");
        AlienDimensionProfile profile = BookCipher.decryptCode(code, code);
        DimensionTransition transition = AlienDimensionManager.createArrivalTransition(
                ctx.getSource().getServer(), player, profile, player.blockPosition());
        player.changeDimension(transition);
        return 1;
    }

    private static int executeRandom(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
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
    }

    private static int executeInfo(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        AlienDimensionProfile profile = AlienDimensionManager.getProfile(player.serverLevel());
        if (profile == null) {
            ctx.getSource().sendFailure(Component.literal("You are not currently inside an alien dimension."));
            return 0;
        }
        XenobiologyScannerItem.sendPlanetaryReport(player, profile);
        return 1;
    }

    private static int executeSpecies(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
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
    }

    private static int executeSpawn(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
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
    }

    private static int executeSummonApe(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        ServerLevel level = player.serverLevel();
        AlienDimensionProfile profile = AlienDimensionManager.getProfile(level);
        if (profile == null) {
            profile = BookCipher.decryptCode("Scavenger Wastes", "rainworld_scavenger_homeworld");
        }

        AlienSpeciesGenome apeGenome = AlienSpeciesGenome.createScavengerApe(0, level.getRandom().nextLong());

        AlienCreatureEntity entity = ModEntities.ALIEN_CREATURE.get().create(level);
        if (entity != null) {
            var look = player.getLookAngle().scale(3.0);
            entity.moveTo(player.getX() + look.x, player.getY() + 0.5, player.getZ() + look.z, player.getYRot(), 0);
            entity.initializeFromGenome(profile.dimensionId(), apeGenome);
            if (entity.getMaskType() == 0) {
                entity.setMaskType(1 + level.getRandom().nextInt(4));
            }
            level.addFreshEntity(entity);
            String maskName = switch (entity.getMaskType()) {
                case 1 -> "Shaman Skull Mask";
                case 2 -> "Vulture Warrior Mask";
                case 3 -> "Elder Horn Mask";
                case 4 -> "Forager Bone Mask";
                default -> "No Mask";
            };
            player.sendSystemMessage(Component.literal("Spawned Rain World Scavenger Ape ")
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                    .append(Component.literal("wearing [" + maskName + "]").withStyle(ChatFormatting.LIGHT_PURPLE))
                    .append(Component.literal(" (Bipedal tool-user; right-click with dimension pearls or crystals to barter!)")
                            .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC)));
        }
        return 1;
    }

    private static int executeDeleteArg(CommandContext<CommandSourceStack> ctx) {
        MinecraftServer server = ctx.getSource().getServer();
        String targetName = StringArgumentType.getString(ctx, "dimension");
        AlienDimensionSavedData savedData = AlienDimensionSavedData.get(server);

        AlienDimensionProfile match = null;
        for (AlienDimensionProfile p : savedData.getAllProfiles()) {
            if (p.dimensionId().getPath().equalsIgnoreCase(targetName)
                    || p.planetName().equalsIgnoreCase(targetName)
                    || p.dimensionId().toString().equalsIgnoreCase(targetName)) {
                match = p;
                break;
            }
        }

        if (match == null) {
            ctx.getSource().sendFailure(Component.literal("No alien dimension found matching '" + targetName + "'. Use /aliendim list to view active dimensions."));
            return 0;
        }

        final AlienDimensionProfile targetProfile = match;
        boolean deleted = AlienDimensionManager.deleteDimension(server, targetProfile.dimensionId());
        if (deleted) {
            ctx.getSource().sendSuccess(() -> Component.literal("Successfully deleted alien dimension: ")
                    .withStyle(ChatFormatting.GREEN)
                    .append(Component.literal(targetProfile.planetName()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                    .append(Component.literal(" [" + targetProfile.dimensionId() + "]").withStyle(ChatFormatting.GRAY)), true);
            return 1;
        } else {
            ctx.getSource().sendFailure(Component.literal("Failed to delete dimension " + targetProfile.planetName()));
            return 0;
        }
    }

    private static int executeDeleteCurrent(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        ServerLevel level = player.serverLevel();
        AlienDimensionProfile profile = AlienDimensionManager.getProfile(level);

        if (profile == null) {
            ctx.getSource().sendFailure(Component.literal("You are not currently in an alien dimension. To delete a specific dimension, use /aliendim delete <dimension_name>"));
            return 0;
        }

        MinecraftServer server = ctx.getSource().getServer();
        boolean deleted = AlienDimensionManager.deleteDimension(server, profile.dimensionId());
        if (deleted) {
            ctx.getSource().sendSuccess(() -> Component.literal("Successfully deleted alien dimension: ")
                    .withStyle(ChatFormatting.GREEN)
                    .append(Component.literal(profile.planetName()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)), true);
            return 1;
        } else {
            ctx.getSource().sendFailure(Component.literal("Failed to delete dimension " + profile.planetName()));
            return 0;
        }
    }

    private static int executeMask(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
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
    }

    private static int executeList(CommandContext<CommandSourceStack> ctx) {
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
    }

    private static int executeReturn(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        DimensionTransition ret = AlienDimensionManager.createReturnTransition(
                ctx.getSource().getServer(), player, player.serverLevel().dimension().location());
        player.changeDimension(ret);
        return 1;
    }
}
