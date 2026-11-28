package com.alien.dimension.compat;

import com.alien.dimension.Aliendimensions;
import com.alien.dimension.core.AlienSpeciesGenome;
import com.alien.dimension.core.BookCipher;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.neoforged.fml.ModList;

/**
 * Optional soft-compatibility bridge with PixelGore (voxel gore, anatomy & combat simulator).
 * Assigns biologically authentic alien blood, flesh, bone, brain, organ, and marrow colors
 * to every procedural alien species, and allows alien decomposers to scavenge PixelGore remains.
 */
public final class PixelGoreCompat {
    public static final String MOD_ID = "pixelgore";

    private PixelGoreCompat() {}

    public static boolean isLoaded() {
        return ModList.get().isLoaded(MOD_ID);
    }

    /**
     * Applies species-specific alien biochemistry colors (blood/ichor, flesh, bone/chitin,
     * brain, organ, marrow) onto an AlienCreatureEntity so PixelGore renders authentic
     * alien voxel gore when the creature is wounded or killed!
     */
    public static void applyAlienBiochemistryColors(Entity entity, AlienSpeciesGenome genome) {
        if (entity == null || genome == null) return;
        int baseBlood = BookCipher.blendRgb(genome.biolumEyeColor(), genome.headAccentColor(), 0.35f);
        int baseFlesh = BookCipher.darken(BookCipher.blendRgb(genome.primaryBodyColor(), genome.underbellyColor(), 0.4f), 0.15f);
        int baseOrgan = BookCipher.darken(genome.tailDorsalColor(), 0.25f);

        int bloodColor = switch (genome.phylum()) {
            case INSECT -> BookCipher.blendRgb(baseBlood, 0x8CE878, 0.38f);       // Green-gold hemolymph
            case AQUATIC -> BookCipher.blendRgb(baseBlood, 0x3A88EE, 0.40f);      // Blue hemocyanin
            case MAMMAL -> BookCipher.blendRgb(baseBlood, 0xB82032, 0.45f);       // Crimson hemoglobin
            case BIRD -> BookCipher.blendRgb(baseBlood, 0xD62E3E, 0.40f);         // Oxygenated crimson
            case AMPHIBIAN -> BookCipher.blendRgb(baseBlood, 0x4ECDC4, 0.30f);    // Cyan-tinted ichor
            case REPTILE -> BookCipher.blendRgb(baseBlood, 0x8E2A48, 0.35f);      // Deep ruby-violet
        };
        int fleshColor = switch (genome.phylum()) {
            case INSECT -> BookCipher.darken(baseFlesh, 0.18f);
            case AQUATIC -> BookCipher.blendRgb(baseFlesh, 0x6AA8C8, 0.20f);
            default -> baseFlesh;
        };
        int boneColor = switch (genome.phylum()) {
            case INSECT -> BookCipher.darken(BookCipher.blendRgb(genome.limbArmColor(), 0x524838, 0.55f), 0.12f); // Chitinous endoskeleton
            case AMPHIBIAN -> BookCipher.blendRgb(genome.underbellyColor(), 0xDCEAE4, 0.60f); // Moist pale cartilage
            case AQUATIC -> BookCipher.blendRgb(genome.underbellyColor(), 0xD8E8F2, 0.62f);   // Pearlescent cartilage
            case MAMMAL -> BookCipher.brighten(BookCipher.blendRgb(genome.underbellyColor(), 0xEFE6D2, 0.65f), 0.14f);
            case BIRD -> BookCipher.brighten(BookCipher.blendRgb(genome.underbellyColor(), 0xF5EFE0, 0.70f), 0.18f);
            case REPTILE -> BookCipher.blendRgb(genome.underbellyColor(), 0xDDD6BE, 0.60f);
        };
        int brainColor = BookCipher.brighten(genome.biolumEyeColor(), 0.2f);
        int organColor = switch (genome.phylum()) {
            case INSECT -> BookCipher.blendRgb(baseOrgan, 0x6EA844, 0.28f);
            case AQUATIC -> BookCipher.blendRgb(baseOrgan, 0x3D78B8, 0.25f);
            default -> baseOrgan;
        };
        int marrowColor = BookCipher.blendRgb(bloodColor, organColor, 0.45f);

        // Always persist standard PixelGoreColors NBT key (works even if PixelGore is added later!)
        CompoundTag colorTag = new CompoundTag();
        colorTag.putInt("Blood", bloodColor & 0xFFFFFF);
        colorTag.putInt("Flesh", fleshColor & 0xFFFFFF);
        colorTag.putInt("Bone", boneColor & 0xFFFFFF);
        colorTag.putInt("Brain", brainColor & 0xFFFFFF);
        colorTag.putInt("Organ", organColor & 0xFFFFFF);
        colorTag.putInt("Marrow", marrowColor & 0xFFFFFF);
        entity.getPersistentData().put("PixelGoreColors", colorTag);

        if (isLoaded()) {
            try {
                PixelGoreBridge.applyColorsLive(entity, bloodColor, brainColor, fleshColor, boneColor, organColor, marrowColor);
            } catch (Throwable t) {
                Aliendimensions.LOGGER.debug("PixelGore live color bridge skipped: {}", t.getMessage());
            }
        }
    }

    /**
     * Checks whether an entity is a PixelGore RemainsEntity corpse that alien Decomposers can recycle.
     */
    public static boolean isRemainsEntity(Entity entity) {
        if (!isLoaded() || entity == null) return false;
        try {
            return PixelGoreBridge.isRemains(entity);
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * Isolated inner bridge so PixelGore classes are never classloaded unless the mod is installed.
     */
    private static final class PixelGoreBridge {
        static void applyColorsLive(Entity entity, int blood, int brain, int flesh, int bone, int organ, int marrow) {
            com.pixelg.gore.body.EntityColors colors =
                    new com.pixelg.gore.body.EntityColors(blood, brain, flesh, bone, organ, marrow);
            com.pixelg.gore.body.EntityColors.setOnServer(entity, colors);
        }

        static boolean isRemains(Entity entity) {
            return entity instanceof com.pixelg.gore.entity.RemainsEntity;
        }
    }
}
