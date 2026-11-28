package com.alien.dimension.item;

import com.alien.dimension.core.AlienDimensionProfile;
import com.alien.dimension.core.AlienSpeciesGenome;
import com.alien.dimension.core.BookCipher;
import com.alien.dimension.core.PlanetaryPresets;
import com.alien.dimension.registry.ModBlocks;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

/**
 * Utility for reading and writing custom planetary NBT metadata onto harvested alien blocks,
 * procedurally crafted alien gear/tonics, and Alien Species Spawn Eggs.
 */
public final class AlienNbtHelper {

    public static final String KEY_DIM = "alien_dim";
    public static final String KEY_PLANET = "alien_planet";
    public static final String KEY_COLOR = "alien_color";
    public static final String KEY_ACCENT = "alien_accent";
    public static final String KEY_CHEM = "alien_chem";
    public static final String KEY_TIER = "alien_tier";
    public static final String KEY_SEED = "alien_seed";

    public static final String KEY_EGG_GENOME = "alien_egg_genome";
    public static final String KEY_EGG_DIM = "alien_egg_dim";
    public static final String KEY_EGG_PLANET = "alien_egg_planet";

    private AlienNbtHelper() {}

    public static void tagStackFromDimension(ItemStack stack, AlienDimensionProfile profile, @Nullable Block sourceBlock) {
        int blockRgb = resolveBlockColor(profile, sourceBlock);
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            tag.putString(KEY_DIM, profile.dimensionId().toString());
            tag.putString(KEY_PLANET, profile.planetName());
            tag.putInt(KEY_COLOR, blockRgb & 0xFFFFFF);
            tag.putInt(KEY_ACCENT, profile.biolumColor() & 0xFFFFFF);
            tag.putString(KEY_CHEM, profile.chemistry().name());
            tag.putInt(KEY_TIER, profile.potencyTier());
            tag.putLong(KEY_SEED, profile.seed());
        });
    }

    public static void copyPlanetaryNbt(ItemStack source, ItemStack target, @Nullable Integer overrideColor) {
        CompoundTag src = getCustomTag(source);
        if (src == null || !src.contains(KEY_PLANET)) return;
        CustomData.update(DataComponents.CUSTOM_DATA, target, tag -> {
            tag.putString(KEY_DIM, src.getString(KEY_DIM));
            tag.putString(KEY_PLANET, src.getString(KEY_PLANET));
            tag.putInt(KEY_COLOR, overrideColor != null ? (overrideColor & 0xFFFFFF) : src.getInt(KEY_COLOR));
            tag.putInt(KEY_ACCENT, src.getInt(KEY_ACCENT));
            tag.putString(KEY_CHEM, src.getString(KEY_CHEM));
            tag.putInt(KEY_TIER, Math.max(1, src.getInt(KEY_TIER)));
            tag.putLong(KEY_SEED, src.getLong(KEY_SEED));
        });
    }

    public static void tagSpawnEgg(ItemStack stack, ResourceLocation homeDim, String planetName, AlienSpeciesGenome genome) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            tag.put(KEY_EGG_GENOME, genome.toNbt());
            tag.putString(KEY_EGG_DIM, homeDim.toString());
            tag.putString(KEY_EGG_PLANET, planetName);
        });
    }

    @Nullable
    public static AlienSpeciesGenome getEggGenome(ItemStack stack) {
        CompoundTag tag = getCustomTag(stack);
        if (tag != null && tag.contains(KEY_EGG_GENOME)) {
            return AlienSpeciesGenome.fromNbt(tag.getCompound(KEY_EGG_GENOME));
        }
        return null;
    }

    public static ResourceLocation getEggDim(ItemStack stack) {
        CompoundTag tag = getCustomTag(stack);
        if (tag != null && tag.contains(KEY_EGG_DIM)) {
            return ResourceLocation.parse(tag.getString(KEY_EGG_DIM));
        }
        return ResourceLocation.withDefaultNamespace("overworld");
    }

    public static String getEggPlanet(ItemStack stack) {
        CompoundTag tag = getCustomTag(stack);
        return (tag != null && tag.contains(KEY_EGG_PLANET)) ? tag.getString(KEY_EGG_PLANET) : "Unknown Exoplanet";
    }

    @Nullable
    public static CompoundTag getCustomTag(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null ? data.copyTag() : null;
    }

    public static boolean hasPlanetaryNbt(ItemStack stack) {
        CompoundTag tag = getCustomTag(stack);
        return tag != null && tag.contains(KEY_PLANET);
    }

    public static String getPlanetName(ItemStack stack) {
        CompoundTag tag = getCustomTag(stack);
        return (tag != null && tag.contains(KEY_PLANET)) ? tag.getString(KEY_PLANET) : "Xeno";
    }

    public static int getColor(ItemStack stack, int fallback) {
        CompoundTag tag = getCustomTag(stack);
        return (tag != null && tag.contains(KEY_COLOR)) ? tag.getInt(KEY_COLOR) : fallback;
    }

    public static int getAccentColor(ItemStack stack, int fallback) {
        CompoundTag tag = getCustomTag(stack);
        return (tag != null && tag.contains(KEY_ACCENT)) ? tag.getInt(KEY_ACCENT) : fallback;
    }

    public static PlanetaryPresets.ChemistryType getChemistry(ItemStack stack) {
        CompoundTag tag = getCustomTag(stack);
        if (tag != null && tag.contains(KEY_CHEM)) {
            try {
                return PlanetaryPresets.ChemistryType.valueOf(tag.getString(KEY_CHEM));
            } catch (IllegalArgumentException ignored) {}
        }
        return PlanetaryPresets.ChemistryType.BIOLUMINESCENT;
    }

    public static int getTier(ItemStack stack) {
        CompoundTag tag = getCustomTag(stack);
        return (tag != null && tag.contains(KEY_TIER)) ? Math.max(1, Math.min(4, tag.getInt(KEY_TIER))) : 1;
    }

    public static int resolveBlockColor(AlienDimensionProfile p, @Nullable Block b) {
        if (b == null) return p.crystalColor();
        if (b == ModBlocks.ALIEN_TURF.get()) return p.turfColor();
        if (b == ModBlocks.ALIEN_SOIL.get()) return p.soilColor();
        if (b == ModBlocks.ALIEN_STONE.get() || b == ModBlocks.ALIEN_BRICKS.get()) return p.stoneColor();
        if (b == ModBlocks.ALIEN_DEEP_STONE.get()) return p.deepStoneColor();
        if (b == ModBlocks.ALIEN_SAND.get()) return p.sandColor();
        if (b == ModBlocks.ALIEN_CRYSTAL_BLOCK.get() || b == ModBlocks.ALIEN_CRYSTAL_SPIRE.get()) return p.crystalColor();
        if (b == ModBlocks.ALIEN_STEM.get() || b == ModBlocks.ALIEN_PLANKS.get()) return BookCipher.blendRgb(p.soilColor(), p.floraSecondaryColor(), 0.45f);
        if (b == ModBlocks.ALIEN_CANOPY.get() || b == ModBlocks.ALIEN_FROND.get() || b == ModBlocks.ALIEN_REED.get()
                || b == ModBlocks.ALIEN_TALL_REED.get() || b == ModBlocks.ALIEN_LUM_FERN.get()) return p.floraPrimaryColor();
        if (b == ModBlocks.ALIEN_GLOW_MOSS.get()) return BookCipher.blendRgb(p.turfColor(), p.floraPrimaryColor(), 0.45f);
        if (b == ModBlocks.ALIEN_FRUITING_SHRUB.get()) return BookCipher.blendRgb(p.floraPrimaryColor(), p.floraSecondaryColor(), 0.35f);
        if (b == ModBlocks.ALIEN_HANGING_CLUSTER.get()) return p.floraSecondaryColor();
        if (b == ModBlocks.ALIEN_CAP.get() || b == ModBlocks.ALIEN_TENDRIL.get() || b == ModBlocks.MYCELIAL_SPORE_POD.get() || b == ModBlocks.ALIEN_FUNGAL_SHELF.get()) return p.floraSecondaryColor();
        if (b == ModBlocks.ALIEN_BULB.get() || b == ModBlocks.ALIEN_SPORE_BLOOM.get()) return p.biolumColor();
        if (b == ModBlocks.CARNIVOROUS_TRAP.get()) return BookCipher.blendRgb(p.floraSecondaryColor(), 0xCC2244, 0.45f);
        return p.portalColor();
    }
}
