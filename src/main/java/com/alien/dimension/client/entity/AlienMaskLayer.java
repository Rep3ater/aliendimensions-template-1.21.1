package com.alien.dimension.client.entity;

import com.alien.dimension.Aliendimensions;
import com.alien.dimension.entity.AlienCreatureEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * Renders the cultural tribal mask over a primate creature's head.
 */
public class AlienMaskLayer extends RenderLayer<AlienCreatureEntity, AlienCreatureModel> {

    private static final ResourceLocation MASK_SHAMAN = ResourceLocation.fromNamespaceAndPath(
            Aliendimensions.MODID, "textures/entity/masks/primate_mask_shaman.png");
    private static final ResourceLocation MASK_WARRIOR = ResourceLocation.fromNamespaceAndPath(
            Aliendimensions.MODID, "textures/entity/masks/primate_mask_warrior.png");
    private static final ResourceLocation MASK_ELDER = ResourceLocation.fromNamespaceAndPath(
            Aliendimensions.MODID, "textures/entity/masks/primate_mask_elder.png");
    private static final ResourceLocation MASK_FORAGER = ResourceLocation.fromNamespaceAndPath(
            Aliendimensions.MODID, "textures/entity/masks/primate_mask_forager.png");

    public AlienMaskLayer(RenderLayerParent<AlienCreatureEntity, AlienCreatureModel> renderer) {
        super(renderer);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                       AlienCreatureEntity entity, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float netHeadPitch) {
        int maskType = entity.getMaskType();
        if (maskType <= 0 || entity.isInvisible() || entity.isScavengerApe()) return;

        ResourceLocation maskTex = switch (maskType) {
            case 1 -> MASK_SHAMAN;
            case 2 -> MASK_WARRIOR;
            case 3 -> MASK_ELDER;
            case 4 -> MASK_FORAGER;
            default -> null;
        };
        if (maskTex == null) return;

        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(maskTex));
        this.getParentModel().renderToBuffer(poseStack, vc, packedLight, OverlayTexture.NO_OVERLAY);
    }
}
