package com.alien.dimension.item;

import com.alien.dimension.core.AlienSpeciesGenome;
import com.alien.dimension.entity.AlienCreatureEntity;
import com.alien.dimension.registry.ModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * NBT-driven procedural Alien Species Spawn Egg taken directly from the Xenobiology Scanner Concept Map GUI.
 * Tints dynamically to the species' primaryBodyColor + biolumEyeColor and spawns that exact genome!
 */
public class AlienSpawnEggItem extends Item {

    public AlienSpawnEggItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        AlienSpeciesGenome g = AlienNbtHelper.getEggGenome(stack);
        if (g != null) {
            return Component.literal(g.commonName() + " Spawn Egg");
        }
        return super.getName(stack);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (level.isClientSide() || !(level instanceof ServerLevel sl)) {
            return InteractionResult.SUCCESS;
        }
        ItemStack stack = context.getItemInHand();
        AlienSpeciesGenome genome = AlienNbtHelper.getEggGenome(stack);
        if (genome == null) return InteractionResult.PASS;

        BlockPos clicked = context.getClickedPos();
        Direction face = context.getClickedFace();
        BlockPos spawnPos = level.getBlockState(clicked).getCollisionShape(level, clicked).isEmpty()
                ? clicked : clicked.relative(face);

        AlienCreatureEntity creature = ModEntities.ALIEN_CREATURE.get().create(sl);
        if (creature != null) {
            ResourceLocation homeDim = AlienNbtHelper.getEggDim(stack);
            creature.moveTo(spawnPos.getX() + 0.5, spawnPos.getY() + 0.05, spawnPos.getZ() + 0.5, sl.random.nextFloat() * 360f, 0f);
            creature.initializeFromGenome(homeDim, genome);
            sl.addFreshEntity(creature);
            sl.playSound(null, spawnPos, SoundEvents.SNIFFER_EGG_HATCH, SoundSource.NEUTRAL, 0.8f, 1.15f);

            if (context.getPlayer() == null || !context.getPlayer().getAbilities().instabuild) {
                stack.shrink(1);
            }
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        AlienSpeciesGenome g = AlienNbtHelper.getEggGenome(stack);
        if (g != null) {
            tooltip.add(Component.literal(g.scientificName()).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
            tooltip.add(Component.literal("Role: " + g.trophicRole().displayName).withStyle(ChatFormatting.GOLD));
            tooltip.add(Component.literal("Origin: " + AlienNbtHelper.getEggPlanet(stack)).withStyle(ChatFormatting.AQUA));
            tooltip.add(Component.literal("Body Plan: " + g.bodyPlan().displayName + " (" + g.legCount() + " legs)").withStyle(ChatFormatting.GREEN));
        } else {
            tooltip.add(Component.literal("Extract from the Xenobiology Scanner Concept Map GUI.").withStyle(ChatFormatting.GRAY));
        }
    }
}
