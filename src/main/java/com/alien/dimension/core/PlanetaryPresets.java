package com.alien.dimension.core;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import com.alien.dimension.Aliendimensions;

/**
 * Curated astrobiological, tectonic, atmospheric, and ecological presets.
 * These are combined cohesively from a book's cryptographic seed so every
 * dimension feels like an ancient, self-consistent alien biosphere rather than
 * disconnected random noise.
 */
public final class PlanetaryPresets {

    private PlanetaryPresets() {}

    public enum StarClass {
        RED_DWARF_M("M-Class Red Dwarf", 0.35f, 0.85f, 0.72f, true, "Low-energy red star favoring dark infrared-absorbing pigments and bioluminescence"),
        ORANGE_K_DWARF("K-Class Amber Dwarf", 0.65f, 0.50f, 0.85f, false, "Warm long-lived star fostering amber/ochre photosynthetic canopies"),
        SUNLIKE_G("G-Class Yellow Star", 0.88f, 0.25f, 0.95f, false, "Balanced solar spectrum yielding vibrant cyan-emerald chlorophyll biospheres"),
        BLUE_GIANT_B("B-Class Blue Giant", 1.0f, 0.45f, 0.80f, true, "Intense UV flux driving iridescent silver-violet shields and crystalline flora"),
        BINARY_TWIN("Binary K/M Twin Stars", 0.78f, 0.40f, 0.90f, false, "Dual-star orbit creating shifting double shadows and resilient dual-pigment flora"),
        GAS_GIANT_MOON("Tidal Exomoon", 0.55f, 0.70f, 0.75f, true, "Moon of a ringed gas giant heated by tidal flexing and geothermal vents"),
        TIDAL_TWILIGHT("Tidally Locked Terminator", 0.48f, 0.90f, 0.68f, true, "Perpetual golden-violet twilight band where nocturnal and diurnal life intertwine");

        public final String displayName;
        public final float solarFlux;
        public final float biolumAffinity;
        public final float skyBrightness;
        public final boolean favorsBioluminescence;
        public final String description;

        StarClass(String displayName, float solarFlux, float biolumAffinity, float skyBrightness, boolean favorsBioluminescence, String description) {
            this.displayName = displayName;
            this.solarFlux = solarFlux;
            this.biolumAffinity = biolumAffinity;
            this.skyBrightness = skyBrightness;
            this.favorsBioluminescence = favorsBioluminescence;
            this.description = description;
        }
    }

    public enum TectonicPreset {
        CONTINENTAL_SHELVES("Continental Shelves", 64, 34.0f, 0.25f, 0.12f, false, "Broad undulating continents separated by mineral seas"),
        ARCHIPELAGO_ATOLLS("Archipelago Atolls", 74, 28.0f, 0.18f, 0.08f, false, "Lush volcanic and coral-ringed island chains across vast alien oceans"),
        SHATTERED_MESAS("Shattered Mesas", 56, 48.0f, 0.55f, 0.25f, false, "Stepped stratified plateaus cut by ancient tectonic rift canyons"),
        TIDAL_CANYONS("Tidal Canyons", 66, 42.0f, 0.48f, 0.32f, false, "Deep tidal trenches and sculpted stone arches carved by millennial surges"),
        FLOATING_AEROLITHS("Floating Aeroliths", 48, 36.0f, 0.35f, 0.65f, true, "Low-density mineral spires and suspended aerolith islands draped in tendrils"),
        FUNGAL_BASINS("Fungal Basins", 62, 24.0f, 0.20f, 0.22f, false, "Humid terraced calderas and damp sunken valleys teeming with mycelia"),
        KARST_SPIRES("Karst Spires", 60, 52.0f, 0.68f, 0.38f, false, "Towering eroded limestone-like pillars honeycombed with living caves"),
        ABYSSAL_TRENCHES("Abyssal Ridges", 78, 38.0f, 0.40f, 0.28f, false, "Submerged hydrothermal ridges rising into steep coastal reef peaks");

        public final String displayName;
        public final int baseSeaLevel;
        public final float heightAmplitude;
        public final float ridgeStrength;
        public final float overhangStrength;
        public final boolean hasFloatingIslands;
        public final String description;

        TectonicPreset(String displayName, int baseSeaLevel, float heightAmplitude, float ridgeStrength, float overhangStrength, boolean hasFloatingIslands, String description) {
            this.displayName = displayName;
            this.baseSeaLevel = baseSeaLevel;
            this.heightAmplitude = heightAmplitude;
            this.ridgeStrength = ridgeStrength;
            this.overhangStrength = overhangStrength;
            this.hasFloatingIslands = hasFloatingIslands;
            this.description = description;
        }
    }

    public enum AtmospherePreset {
        CLEAR_RAYLEIGH("Clear Nitrogen-Oxygen", 0.35f, 0.85f, "Crisp scattering sky with sharp distant horizons"),
        AMBER_HAZE("Dense Amber Hydrocarbon Haze", 0.72f, 0.35f, "Thick golden-amber photochemical mist softening distant ridges"),
        VIOLET_AURORA("Ionized Magnetosphere", 0.45f, 0.95f, "Charged upper atmosphere dancing with shimmering polar aurora ribbons"),
        SPORE_MIST("Biogenic Spore Mist", 0.65f, 0.50f, "Humid lower canopy saturated with drifting photosynthetic spores"),
        CRIMSON_DUST("Iron-Oxide Aerosol", 0.60f, 0.55f, "Suspended ferric dust casting warm rust-crimson horizons"),
        NEBULA_RIFT("Nebula-Veiled Thin Air", 0.25f, 1.0f, "Thin upper air revealing luminous interstellar dust bands even at dusk"),
        ECLIPSE_DUSK("Perpetual Penumbra", 0.55f, 0.88f, "Deep twilight sky steeped in indigo-violet hues and bright stars");

        public final String displayName;
        public final float fogDensity;
        public final float starVisibility;
        public final String description;

        AtmospherePreset(String displayName, float fogDensity, float starVisibility, String description) {
            this.displayName = displayName;
            this.fogDensity = fogDensity;
            this.starVisibility = starVisibility;
            this.description = description;
        }
    }

    public enum WeatherType {
        SPORE_DRIFT("Drifting Spores"),
        ASH_FALL("Thermal Ashfall"),
        BIOLUM_POLLEN("Luminous Pollen"),
        ACID_MIST("Mineral Drizzle"),
        CRYSTAL_SNOW("Crystalline Frost"),
        CLEAR_WIND("Arid Trade Winds");

        public final String displayName;

        WeatherType(String displayName) {
            this.displayName = displayName;
        }
    }

    public enum AlienBiomeType {
        BIOLUMINESCENT_CANOPY("bioluminescent_canopy", "Bioluminescent Canopy", 0.45f, 0.85f, 0.25f, 0.90f),
        SPORE_FEN("spore_fen", "Spore Fen", 0.50f, 0.95f, -0.15f, 0.75f),
        TIDAL_CORAL_SHELF("tidal_coral_shelf", "Tidal Coral Shelf", 0.60f, 0.90f, -0.35f, 0.65f),
        MYCELIAL_HOLLOW("mycelial_hollow", "Mycelial Hollow", 0.35f, 0.80f, -0.05f, 0.80f),
        OCHRE_BADLANDS("ochre_badlands", "Ochre Badlands", 0.85f, 0.15f, 0.55f, 0.20f),
        CRYSTALLINE_ESCARPMENT("crystalline_escarpment", "Crystalline Escarpment", 0.15f, 0.25f, 0.75f, 0.30f),
        GEOTHERMAL_VENTS("geothermal_vents", "Geothermal Vent Field", 0.95f, 0.45f, 0.05f, 0.40f),
        FLOATING_AEROLITHS("floating_aeroliths", "Aerolith Highlands", 0.30f, 0.55f, 0.80f, 0.60f),
        VERDANT_STEPPE("verdant_steppe", "Photosynthetic Steppe", 0.55f, 0.55f, 0.15f, 0.65f),
        TWILIGHT_MANGROVE("twilight_mangrove", "Twilight Mangrove", 0.40f, 0.92f, -0.20f, 0.85f),
        SALT_FLATS("salt_flats", "Mineral Salt Flats", 0.75f, 0.10f, -0.10f, 0.10f),
        ABYSSAL_BASIN("abyssal_basin", "Abyssal Basin", 0.25f, 1.0f, -0.65f, 0.35f);

        public final String id;
        public final String displayName;
        public final float idealTemp;      // 0..1
        public final float idealMoisture;  // 0..1
        public final float elevationBias;  // -1..1
        public final float floraDensity;   // 0..1

        AlienBiomeType(String id, String displayName, float idealTemp, float idealMoisture, float elevationBias, float floraDensity) {
            this.id = id;
            this.displayName = displayName;
            this.idealTemp = idealTemp;
            this.idealMoisture = idealMoisture;
            this.elevationBias = elevationBias;
            this.floraDensity = floraDensity;
        }

        public ResourceKey<Biome> biomeKey() {
            return ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath(Aliendimensions.MODID, id));
        }
    }

    public enum FloraArchetype {
        CANOPY_UMBRELLA("Umbrella Canopy"),
        SPIRAL_SPIRE("Fluted Spire"),
        BULBOUS_MANGROVE("Stilt Mangrove"),
        MYCELIAL_TOWER("Shelf Mycelium"),
        CRYSTAL_CORAL_FAN("Calcified Coral Fan"),
        TENDRIL_WILLOW("Weeping Tendril"),
        GEOTHERMAL_TUBE_COLONY("Chemosynthetic Tube");

        public final String displayName;

        FloraArchetype(String displayName) {
            this.displayName = displayName;
        }
    }

    public enum ChemistryType {
        BIOLUMINESCENT("Photoluminescent Luciferase", "Grants nocturnal vision and radiant strikes", 0x55FFEE),
        CAUSTIC_ACID("Hydrofluoric Bio-Acid", "Corrosive digestive toxins and armor-piercing venom", 0xA8FF33),
        THERMAL_SULFUR("Thermophilic Sulfur", "Volcanic heat resistance and searing ignition", 0xFF7733),
        GRAVITIC_AETHER("Aero-Buoyant Silicate", "Low-density kinetic lift and agile momentum", 0x88BBFF),
        MYCELIAL_SPORE("Neuro-Active Mycelia", "Symbiotic spore clouds and rapid cellular regeneration", 0xCC66FF),
        CRYSTALLINE_RESONANCE("Piezo-Crystal Lattice", "Reinforced mineral hardness and seismic mining speed", 0x66DDFF),
        SYMBIOTIC_NECTAR("Mutualistic Hemolymph", "Vitality siphoning and restorative symbiosis", 0xFF66AA);

        public final String displayName;
        public final String effectSummary;
        public final int accentColor;

        ChemistryType(String displayName, String effectSummary, int accentColor) {
            this.displayName = displayName;
            this.effectSummary = effectSummary;
            this.accentColor = accentColor;
        }
    }
}
