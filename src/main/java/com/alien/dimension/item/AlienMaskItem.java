package com.alien.dimension.item;

import com.alien.dimension.Aliendimensions;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

import java.util.List;

/**
 * Cultural masks crafted and worn by alien primate tribes.
 * Can be traded with primates using dimension items (crystals, bulbs, steaks, tonics)
 * or obtained by defeating them.
 * Wearable by the player in the helmet slot with custom 3D armor rendering.
 */
public class AlienMaskItem extends ArmorItem {

    public enum MaskType {
        NONE(0, "none", "None", ChatFormatting.GRAY),
        SHAMAN(1, "shaman", "Xenoprimative Shaman Mask", ChatFormatting.LIGHT_PURPLE),
        WARRIOR(2, "warrior", "Xenoprimative Warrior Mask", ChatFormatting.RED),
        ELDER(3, "elder", "Xenoprimative Elder Mask", ChatFormatting.GOLD),
        FORAGER(4, "forager", "Xenoprimative Forager Mask", ChatFormatting.GREEN);

        public final int id;
        public final String serializedName;
        public final String displayName;
        public final ChatFormatting color;

        MaskType(int id, String serializedName, String displayName, ChatFormatting color) {
            this.id = id;
            this.serializedName = serializedName;
            this.displayName = displayName;
            this.color = color;
        }

        public static MaskType byId(int id) {
            for (MaskType t : values()) {
                if (t.id == id) return t;
            }
            return NONE;
        }
    }

    private final MaskType maskType;
    private final ResourceLocation armorTexture;

    public AlienMaskItem(MaskType maskType, Properties properties) {
        super(ArmorMaterials.LEATHER, Type.HELMET, properties);
        this.maskType = maskType;
        this.armorTexture = ResourceLocation.fromNamespaceAndPath(Aliendimensions.MODID,
                "textures/models/armor/primate_mask_" + maskType.serializedName + "_layer_1.png");
    }

    public MaskType getMaskType() {
        return maskType;
    }

    @Override
    public ResourceLocation getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, ArmorMaterial.Layer layer, boolean innerModel) {
        return armorTexture;
    }

    @Override
    public Holder<SoundEvent> getEquipSound() {
        return SoundEvents.ARMOR_EQUIP_LEATHER;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        tooltipComponents.add(Component.literal("Primate Tribe Artifact (Wearable Mask)").withStyle(maskType.color, ChatFormatting.ITALIC));
        tooltipComponents.add(Component.literal("Worn by alien primates; sacred badge of tribal identity.").withStyle(ChatFormatting.GRAY));
        tooltipComponents.add(Component.literal("Right-click to wear on head. Grants tribal recognition.").withStyle(ChatFormatting.DARK_AQUA));
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);
    }
}
