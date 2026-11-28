package com.alien.dimension.item;

import com.alien.dimension.core.PlanetaryPresets;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Procedurally crafted Alien Xeno-Blade whose color, planetary name, bonus damage,
 * and on-hit biological effect are determined by the source dimension's NBT!
 */
public class XenoBladeItem extends SwordItem {

    public XenoBladeItem(Properties properties) {
        super(Tiers.DIAMOND, properties.attributes(SwordItem.createAttributes(Tiers.DIAMOND, 3, -2.2f)));
    }

    @Override
    public Component getName(ItemStack stack) {
        if (AlienNbtHelper.hasPlanetaryNbt(stack)) {
            return Component.literal(AlienNbtHelper.getPlanetName(stack) + " Xeno-Blade");
        }
        return super.getName(stack);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        int tier = AlienNbtHelper.getTier(stack);
        PlanetaryPresets.ChemistryType chem = AlienNbtHelper.getChemistry(stack);

        // Apply planet-derived biological chemistry effect on hit!
        switch (chem) {
            case CAUSTIC_ACID -> target.addEffect(new MobEffectInstance(MobEffects.POISON, 60 + tier * 25, Math.min(2, tier - 1)));
            case THERMAL_SULFUR -> target.igniteForSeconds(2.0f + tier * 1.5f);
            case GRAVITIC_AETHER -> target.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 25 + tier * 12, 0));
            case MYCELIAL_SPORE -> target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80 + tier * 20, 0));
            case BIOLUMINESCENT -> target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 120 + tier * 40, 0));
            case SYMBIOTIC_NECTAR -> attacker.heal(0.8f + tier * 0.4f);
            case CRYSTALLINE_RESONANCE -> target.knockback(0.55 + tier * 0.18, attacker.getX() - target.getX(), attacker.getZ() - target.getZ());
        }
        return super.hurtEnemy(stack, target, attacker);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        PlanetaryPresets.ChemistryType chem = AlienNbtHelper.getChemistry(stack);
        int tier = AlienNbtHelper.getTier(stack);
        tooltip.add(Component.literal("Origin: " + AlienNbtHelper.getPlanetName(stack) + " (Tier " + tier + ")").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("Chemistry: " + chem.displayName).withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal(chem.effectSummary).withStyle(ChatFormatting.GRAY));
    }
}
