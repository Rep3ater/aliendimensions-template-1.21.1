package com.alien.dimension.item;

import com.alien.dimension.core.PlanetaryPresets;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * Procedurally crafted Alien Xeno-Pickaxe forged from a dimension's NBT-tagged stone/crystal and alien stems.
 */
public class XenoPickaxeItem extends PickaxeItem {

    public XenoPickaxeItem(Properties properties) {
        super(Tiers.DIAMOND, properties.attributes(PickaxeItem.createAttributes(Tiers.DIAMOND, 1.0f, -2.6f)));
    }

    @Override
    public Component getName(ItemStack stack) {
        if (AlienNbtHelper.hasPlanetaryNbt(stack)) {
            return Component.literal(AlienNbtHelper.getPlanetName(stack) + " Xeno-Pickaxe");
        }
        return super.getName(stack);
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        float base = super.getDestroySpeed(stack, state);
        if (base > 1.0f) {
            return base + AlienNbtHelper.getTier(stack) * 1.6f;
        }
        return base;
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miner) {
        if (!level.isClientSide() && AlienNbtHelper.getChemistry(stack) == PlanetaryPresets.ChemistryType.CRYSTALLINE_RESONANCE) {
            miner.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 60, 0, true, false));
        }
        return super.mineBlock(stack, level, state, pos, miner);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        PlanetaryPresets.ChemistryType chem = AlienNbtHelper.getChemistry(stack);
        int tier = AlienNbtHelper.getTier(stack);
        tooltip.add(Component.literal("Origin: " + AlienNbtHelper.getPlanetName(stack) + " (Tier " + tier + ")").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("Chemistry: " + chem.displayName).withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("Mining Speed Bonus: +" + String.format("%.1f", tier * 1.6f)).withStyle(ChatFormatting.GREEN));
    }
}
