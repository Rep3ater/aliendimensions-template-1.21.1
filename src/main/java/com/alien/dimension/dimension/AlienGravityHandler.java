package com.alien.dimension.dimension;

import com.alien.dimension.Aliendimensions;
import com.alien.dimension.core.AlienDimensionProfile;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * Applies each alien planet's evolved gravity (0.45G to 1.55G) dynamically to entities
 * inside that dimension, and cleanly removes the modifier upon returning to vanilla dimensions.
 */
public final class AlienGravityHandler {
    private static final ResourceLocation GRAVITY_MOD_ID =
            ResourceLocation.fromNamespaceAndPath(Aliendimensions.MODID, "planetary_gravity");
    private static final ResourceLocation SAFE_FALL_MOD_ID =
            ResourceLocation.fromNamespaceAndPath(Aliendimensions.MODID, "planetary_safe_fall");

    @SubscribeEvent
    public void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity living)) return;
        if (living.level().isClientSide()) return;
        // Refresh every 20 ticks to stay lightweight
        if ((living.tickCount & 19) != 0) return;

        AttributeInstance gravAttr = living.getAttribute(Attributes.GRAVITY);
        AttributeInstance fallAttr = living.getAttribute(Attributes.SAFE_FALL_DISTANCE);
        if (gravAttr == null) return;

        ServerLevel serverLevel = (ServerLevel) living.level();
        AlienDimensionProfile profile = AlienDimensionManager.getProfile(serverLevel);

        if (profile != null) {
            double delta = profile.gravity() - 1.0; // MULTIPLY_BASE: e.g. 0.6G => -0.4
            AttributeModifier existing = gravAttr.getModifier(GRAVITY_MOD_ID);
            if (existing == null || Math.abs(existing.amount() - delta) > 0.01) {
                gravAttr.removeModifier(GRAVITY_MOD_ID);
                gravAttr.addTransientModifier(new AttributeModifier(
                        GRAVITY_MOD_ID, delta, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            }
            if (fallAttr != null) {
                // Low gravity increases safe fall distance proportionately
                double fallBonus = Math.max(-0.3, (1.0 / Math.max(0.45, profile.gravity())) - 1.0);
                AttributeModifier existingFall = fallAttr.getModifier(SAFE_FALL_MOD_ID);
                if (existingFall == null || Math.abs(existingFall.amount() - fallBonus) > 0.02) {
                    fallAttr.removeModifier(SAFE_FALL_MOD_ID);
                    fallAttr.addTransientModifier(new AttributeModifier(
                            SAFE_FALL_MOD_ID, fallBonus, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
                }
            }
        } else {
            if (gravAttr.hasModifier(GRAVITY_MOD_ID)) {
                gravAttr.removeModifier(GRAVITY_MOD_ID);
            }
            if (fallAttr != null && fallAttr.hasModifier(SAFE_FALL_MOD_ID)) {
                fallAttr.removeModifier(SAFE_FALL_MOD_ID);
            }
        }
    }
}
