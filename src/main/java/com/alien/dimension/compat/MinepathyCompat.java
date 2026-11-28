package com.alien.dimension.compat;

import com.alien.dimension.Aliendimensions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.neoforged.fml.ModList;

import java.util.UUID;

/**
 * Optional soft-compatibility bridge with Minepathy (virus & pathogen biology simulator).
 * Turns alien ectoparasites into live disease vectors and enables alien mycelial spore pods
 * to transmit dimension-native pathogens (blocked by Minepathy's sealed Hazmat Suit!).
 */
public final class MinepathyCompat {
    public static final String MOD_ID = "minepathy";

    private MinepathyCompat() {}

    public static boolean isLoaded() {
        return ModList.get().isLoaded(MOD_ID);
    }

    /**
     * Seeds an alien ectoparasite mob as a Minepathy disease vector carrying a local pathogen.
     */
    public static void seedParasiteVector(Mob parasite) {
        if (!isLoaded() || parasite.level().isClientSide()) return;
        try {
            MinepathyBridge.seedVector(parasite);
        } catch (Throwable t) {
            Aliendimensions.LOGGER.debug("Minepathy parasite vector bridge skipped: {}", t.getMessage());
        }
    }

    /**
     * Attempts to transmit a parasite's carried pathogen to its host during blood/nutrient siphoning.
     */
    public static void tryTransmitFromVector(Mob vector, LivingEntity target, float chance) {
        if (!isLoaded() || vector.level().isClientSide()) return;
        if (vector.getRandom().nextFloat() > chance) return;
        try {
            MinepathyBridge.transmitFromVector(vector, target);
        } catch (Throwable t) {
            Aliendimensions.LOGGER.debug("Minepathy transmit bridge skipped: {}", t.getMessage());
        }
    }

    /**
     * Attempts an airborne alien fungal spore infection on an unprotected living entity.
     */
    public static void trySporeExposure(ServerLevel level, LivingEntity target, float chance) {
        if (!isLoaded() || target.getRandom().nextFloat() > chance) return;
        try {
            MinepathyBridge.exposeToSporePathogen(level, target);
        } catch (Throwable t) {
            Aliendimensions.LOGGER.debug("Minepathy spore bridge skipped: {}", t.getMessage());
        }
    }

    private static final class MinepathyBridge {
        static void seedVector(Mob mob) {
            var comp = com.eightsidedsquare.minepathy.common.cca.vector.MobVectorComponent.get(mob);
            if (comp != null && comp.getUuid() == null) {
                comp.createOrFindDisease(1, 3);
            }
        }

        static void transmitFromVector(Mob vector, LivingEntity target) {
            if (com.eightsidedsquare.minepathy.common.util.ModUtil.isWearingSealedHazmatSuit(target)) return;
            var comp = com.eightsidedsquare.minepathy.common.cca.vector.MobVectorComponent.get(vector);
            if (comp != null && comp.getUuid() != null) {
                com.eightsidedsquare.minepathy.common.util.ModUtil.contract(target, comp.getUuid());
            }
        }

        static void exposeToSporePathogen(ServerLevel level, LivingEntity target) {
            if (com.eightsidedsquare.minepathy.common.util.ModUtil.isWearingSealedHazmatSuit(target)) return;
            var storage = com.eightsidedsquare.minepathy.common.cca.DiseaseStorageComponent.get(level);
            if (storage != null) {
                UUID diseaseId = storage.createOrFind(level.getRandom(), 1, 2);
                if (diseaseId != null) {
                    com.eightsidedsquare.minepathy.common.util.ModUtil.contract(target, diseaseId);
                }
            }
        }
    }
}
