package com.alien.dimension.client.entity;

import com.alien.dimension.core.AlienSpeciesGenome;
import com.alien.dimension.entity.AlienCreatureEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Renders every procedurally generated AlienCreatureEntity using its species-specific
 * 256x128 DynamicTexture albedo + full-bright bioluminescent emissive overlay!
 */
public class AlienCreatureRenderer extends MobRenderer<AlienCreatureEntity, AlienCreatureModel> {
    private static final ResourceLocation SCAVENGER_TEXTURE = ResourceLocation.fromNamespaceAndPath(
            Aliendimensions.MODID, "textures/entity/scavenger_ape.png");

    public AlienCreatureRenderer(EntityRendererProvider.Context context) {
        super(context, new AlienCreatureModel(context.bakeLayer(AlienCreatureModel.LAYER_LOCATION)), 0.55f);
        this.addLayer(new AlienBiolumLayer(this));
        this.addLayer(new AlienMaskLayer(this));
    }

    @Override
    public ResourceLocation getTextureLocation(AlienCreatureEntity entity) {
        if (entity.isScavengerApe()) return SCAVENGER_TEXTURE;
        return AlienCreatureTextureCache.getOrGenerate(entity.getGenome()).albedo();
    }

    @Override
    protected float getShadowRadius(AlienCreatureEntity entity) {
        AlienSpeciesGenome g = entity.getGenome();
        float bodyFactor = switch (g.bodyPlan()) {
            case STOUT_GRAZER -> 1.15f;
            case SERPENTINE_CRAWLER -> 0.85f;
            case AERIAL_GLIDER -> 0.90f;
            default -> 1.0f;
        };
        float phylumFactor = g.phylum() == AlienSpeciesGenome.Phylum.INSECT ? 0.90f : 1.0f;
        return Mth.clamp(0.45f * g.overallScale() * bodyFactor * phylumFactor, 0.18f, 1.45f);
    }

    private static class AlienBiolumLayer extends RenderLayer<AlienCreatureEntity, AlienCreatureModel> {
        public AlienBiolumLayer(AlienCreatureRenderer parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                           AlienCreatureEntity entity, float limbSwing, float limbSwingAmount,
                           float partialTick, float ageInTicks, float netHeadYaw, float netHeadPitch) {
            if (entity.isInvisible() || entity.isScavengerApe()) return;
            ResourceLocation glowTex = AlienCreatureTextureCache.getOrGenerate(entity.getGenome()).emissive();
            VertexConsumer vc = buffer.getBuffer(RenderType.eyes(glowTex));
            this.getParentModel().renderToBuffer(poseStack, vc, 0xF000F0, OverlayTexture.NO_OVERLAY);
        }
    }
}
