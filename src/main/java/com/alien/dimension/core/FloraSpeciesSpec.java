package com.alien.dimension.core;

import net.minecraft.nbt.CompoundTag;

/**
 * Specification for a procedurally evolved alien flora species native to a dimension.
 */
public record FloraSpeciesSpec(
        String scientificName,
        String commonName,
        PlanetaryPresets.FloraArchetype archetype,
        int minHeight,
        int maxHeight,
        int canopyRadius,
        int stemColor,
        int canopyColor,
        int bulbColor,
        boolean hasHangingTendrils,
        boolean hasBiolumBulbs,
        int preferredBiomeIndex
) {
    public CompoundTag toNbt() {
        CompoundTag tag = new CompoundTag();
        tag.putString("sci", scientificName);
        tag.putString("com", commonName);
        tag.putString("arch", archetype.name());
        tag.putInt("minH", minHeight);
        tag.putInt("maxH", maxHeight);
        tag.putInt("rad", canopyRadius);
        tag.putInt("stemC", stemColor);
        tag.putInt("canC", canopyColor);
        tag.putInt("bulbC", bulbColor);
        tag.putBoolean("tendril", hasHangingTendrils);
        tag.putBoolean("bulb", hasBiolumBulbs);
        tag.putInt("biomeIdx", preferredBiomeIndex);
        return tag;
    }

    public static FloraSpeciesSpec fromNbt(CompoundTag tag) {
        return new FloraSpeciesSpec(
                tag.getString("sci"),
                tag.getString("com"),
                PlanetaryPresets.FloraArchetype.valueOf(tag.getString("arch")),
                tag.getInt("minH"),
                tag.getInt("maxH"),
                tag.getInt("rad"),
                tag.getInt("stemC"),
                tag.getInt("canC"),
                tag.getInt("bulbC"),
                tag.getBoolean("tendril"),
                tag.getBoolean("bulb"),
                tag.getInt("biomeIdx")
        );
    }

    public net.minecraft.world.level.block.state.BlockState dominantGroundBlock() {
        return switch (archetype) {
            case CANOPY_UMBRELLA -> com.alien.dimension.registry.ModBlocks.ALIEN_FRUITING_SHRUB.get().defaultBlockState();
            case SPIRAL_SPIRE -> com.alien.dimension.registry.ModBlocks.ALIEN_LUM_FERN.get().defaultBlockState();
            case BULBOUS_MANGROVE -> com.alien.dimension.registry.ModBlocks.ALIEN_TALL_REED.get().defaultBlockState();
            case MYCELIAL_TOWER -> com.alien.dimension.registry.ModBlocks.ALIEN_GLOW_MOSS.get().defaultBlockState();
            case TENDRIL_WILLOW -> com.alien.dimension.registry.ModBlocks.ALIEN_FROND.get().defaultBlockState();
            case CRYSTAL_CORAL_FAN -> com.alien.dimension.registry.ModBlocks.ALIEN_CRYSTAL_SPIRE.get().defaultBlockState();
            case GEOTHERMAL_TUBE_COLONY -> com.alien.dimension.registry.ModBlocks.ALIEN_SPORE_BLOOM.get().defaultBlockState();
        };
    }

    public net.minecraft.world.level.block.state.BlockState secondaryGroundBlock() {
        if (hasBiolumBulbs) {
            return com.alien.dimension.registry.ModBlocks.ALIEN_GLOW_MOSS.get().defaultBlockState();
        }
        return com.alien.dimension.registry.ModBlocks.ALIEN_FROND.get().defaultBlockState();
    }

    public boolean hasHangingClusters() {
        return hasHangingTendrils || (hasBiolumBulbs && (archetype == PlanetaryPresets.FloraArchetype.CANOPY_UMBRELLA || archetype == PlanetaryPresets.FloraArchetype.TENDRIL_WILLOW));
    }

    public boolean hasFruitingShrubs() {
        return hasBiolumBulbs && (archetype == PlanetaryPresets.FloraArchetype.CANOPY_UMBRELLA || archetype == PlanetaryPresets.FloraArchetype.SPIRAL_SPIRE || archetype == PlanetaryPresets.FloraArchetype.BULBOUS_MANGROVE);
    }

    public int tintFor(int tintIndex) {
        return tintIndex == 1 ? bulbColor : canopyColor;
    }
}
