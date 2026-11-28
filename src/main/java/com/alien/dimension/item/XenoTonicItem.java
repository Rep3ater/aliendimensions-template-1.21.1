package com.alien.dimension.item;

import com.alien.dimension.core.PlanetaryPresets;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Procedurally synthesized planetary Bio-Elixir crafted from a dimension's flora, bulbs, and fungi.
 * Grants dimension-chemistry buffs scaled by the source world's potency tier!
 */
public class XenoTonicItem extends Item {

    public XenoTonicItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        if (AlienNbtHelper.hasPlanetaryNbt(stack)) {
            return Component.literal(AlienNbtHelper.getPlanetName(stack) + " Bio-Elixir");
        }
        return super.getName(stack);
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 24;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide()) {
            int tier = AlienNbtHelper.getTier(stack);
            int dur = (400 + tier * 240); // 32s .. 68s
            PlanetaryPresets.ChemistryType chem = AlienNbtHelper.getChemistry(stack);
            switch (chem) {
                case BIOLUMINESCENT -> {
                    entity.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, dur * 2, 0));
                    entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, dur, Math.min(1, tier - 1)));
                }
                case CAUSTIC_ACID -> {
                    entity.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, dur, Math.min(1, tier - 1)));
                    entity.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, dur, 0));
                }
                case THERMAL_SULFUR -> {
                    entity.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, dur * 2, 0));
                    entity.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, dur, 0));
                }
                case GRAVITIC_AETHER -> {
                    entity.addEffect(new MobEffectInstance(MobEffects.JUMP, dur, Math.min(2, tier)));
                    entity.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, dur, 0));
                }
                case MYCELIAL_SPORE -> {
                    entity.addEffect(new MobEffectInstance(MobEffects.REGENERATION, dur / 2, Math.min(1, tier - 1)));
                    entity.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, dur, tier - 1));
                }
                case CRYSTALLINE_RESONANCE -> {
                    entity.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, dur, Math.min(1, tier - 1)));
                    entity.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, dur, 0));
                }
                case SYMBIOTIC_NECTAR -> {
                    entity.heal(6.0f + tier * 2.0f);
                    entity.addEffect(new MobEffectInstance(MobEffects.REGENERATION, dur / 2, 1));
                    entity.addEffect(new MobEffectInstance(MobEffects.SATURATION, 40, 0));
                }
            }
            entity.playSound(SoundEvents.GENERIC_DRINK, 0.8f, 1.2f);
        }
        if (!(entity instanceof Player p) || !p.getAbilities().instabuild) {
            stack.shrink(1);
        }
        return stack.isEmpty() ? new ItemStack(Items.GLASS_BOTTLE) : stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        PlanetaryPresets.ChemistryType chem = AlienNbtHelper.getChemistry(stack);
        int tier = AlienNbtHelper.getTier(stack);
        tooltip.add(Component.literal("Origin: " + AlienNbtHelper.getPlanetName(stack) + " (Tier " + tier + ")").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("Formula: " + chem.displayName).withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal(chem.effectSummary).withStyle(ChatFormatting.GRAY));
    }
}
