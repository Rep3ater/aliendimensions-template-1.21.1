package com.alien.dimension.core;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

/**
 * The complete planetary DNA of a book-decrypted alien dimension.
 * Drives worldgen, biomes, block tinting, skybox rendering, gravity,
 * weather, flora generation, and the 8-species trophic ecosystem.
 */
public record AlienDimensionProfile(
        ResourceLocation dimensionId,
        String sourceBookTitle,
        String sourceHashHex,
        String planetName,
        long seed,

        PlanetaryPresets.StarClass starClass,
        PlanetaryPresets.TectonicPreset tectonicPreset,
        PlanetaryPresets.AtmospherePreset atmospherePreset,
        PlanetaryPresets.WeatherType weatherType,

        float gravity,           // 0.45 .. 1.55 (Earth/Overworld = 1.0)
        float baseTemperature,   // 0.05 .. 0.95
        float baseMoisture,      // 0.05 .. 0.95
        int seaLevel,
        float dayLengthScale,    // 0.5 .. 2.0

        // Skybox & Atmosphere colors (0xRRGGBB)
        int skyZenithColor,
        int skyHorizonColor,
        int fogColor,
        int cloudColor,
        int starColor,
        int primarySunColor,
        float primarySunSize,
        boolean hasBinaryStar,
        int secondarySunColor,
        float secondarySunSize,
        boolean hasRingedGiant,
        int gasGiantColor,
        int ringColor,
        float ringTiltDegrees,
        boolean hasAurora,
        int auroraColor,

        // Geological & Biosphere colors (0xRRGGBB)
        int stoneColor,
        int deepStoneColor,
        int soilColor,
        int turfColor,
        int sandColor,
        int floraPrimaryColor,
        int floraSecondaryColor,
        int biolumColor,
        int crystalColor,
        int waterColor,
        int portalColor,

        List<PlanetaryPresets.AlienBiomeType> biomes,
        List<FloraSpeciesSpec> floraSpecies,
        List<AlienSpeciesGenome> faunaSpecies
) {
    public AlienSpeciesGenome getSpecies(int index) {
        if (faunaSpecies.isEmpty()) return null;
        return faunaSpecies.get(Math.floorMod(index, faunaSpecies.size()));
    }

    /**
     * Deterministic planetary chemistry derived cohesively from star, atmosphere, and seed.
     * Governs carnivorous plant behavior, fungal spores, and procedural NBT crafting recipes!
     */
    public PlanetaryPresets.ChemistryType chemistry() {
        int idx = Math.floorMod((int) (seed ^ (starClass.ordinal() * 31L) ^ (atmospherePreset.ordinal() * 17L)),
                PlanetaryPresets.ChemistryType.values().length);
        if (tectonicPreset == PlanetaryPresets.TectonicPreset.FLOATING_AEROLITHS) return PlanetaryPresets.ChemistryType.GRAVITIC_AETHER;
        if (tectonicPreset == PlanetaryPresets.TectonicPreset.FUNGAL_BASINS) return PlanetaryPresets.ChemistryType.MYCELIAL_SPORE;
        if (starClass == PlanetaryPresets.StarClass.RED_DWARF_M) return PlanetaryPresets.ChemistryType.BIOLUMINESCENT;
        if (atmospherePreset == PlanetaryPresets.AtmospherePreset.CRIMSON_DUST) return PlanetaryPresets.ChemistryType.THERMAL_SULFUR;
        return PlanetaryPresets.ChemistryType.values()[idx];
    }

    public String carnivorousPlantName() {
        return switch (chemistry()) {
            case CAUSTIC_ACID -> "Acid-Pitcher Maw";
            case THERMAL_SULFUR -> "Cinder Snap-Calyx";
            case GRAVITIC_AETHER -> "Updraft Snare-Bloom";
            case MYCELIAL_SPORE -> "Spore-Lure Sundew";
            case CRYSTALLINE_RESONANCE -> "Quartz-Tooth Trap";
            case SYMBIOTIC_NECTAR -> "Nectar-Vein Jaw";
            case BIOLUMINESCENT -> "Lumen-Lure Snaptrap";
        };
    }

    public String fungusName() {
        return switch (chemistry()) {
            case CAUSTIC_ACID -> "Caustic Puff-Mycelia";
            case THERMAL_SULFUR -> "Brimstone Spore-Cluster";
            case GRAVITIC_AETHER -> "Drift-Cap Fungi";
            case MYCELIAL_SPORE -> "Neuro-Gilled Colony";
            case CRYSTALLINE_RESONANCE -> "Calcified Glass-Cap";
            case SYMBIOTIC_NECTAR -> "Honey-Spore Dome";
            case BIOLUMINESCENT -> "Phosphor Spore-Pod";
        };
    }

    public int potencyTier() {
        // 1..4 based on planetary extremes (gravity & stellar flux)
        float extremeness = Math.abs(gravity - 1.0f) * 2.0f + starClass.solarFlux;
        return Math.max(1, Math.min(4, 1 + Math.round(extremeness * 1.4f)));
    }

    public CompoundTag toNbt() {
        CompoundTag tag = new CompoundTag();
        tag.putString("dimId", dimensionId.toString());
        tag.putString("title", sourceBookTitle);
        tag.putString("hash", sourceHashHex);
        tag.putString("name", planetName);
        tag.putLong("seed", seed);

        tag.putString("star", starClass.name());
        tag.putString("tect", tectonicPreset.name());
        tag.putString("atmo", atmospherePreset.name());
        tag.putString("weath", weatherType.name());

        tag.putFloat("grav", gravity);
        tag.putFloat("temp", baseTemperature);
        tag.putFloat("moist", baseMoisture);
        tag.putInt("sea", seaLevel);
        tag.putFloat("dayScale", dayLengthScale);

        tag.putInt("skyZ", skyZenithColor);
        tag.putInt("skyH", skyHorizonColor);
        tag.putInt("fog", fogColor);
        tag.putInt("cloud", cloudColor);
        tag.putInt("starC", starColor);
        tag.putInt("sun1C", primarySunColor);
        tag.putFloat("sun1S", primarySunSize);
        tag.putBoolean("bin", hasBinaryStar);
        tag.putInt("sun2C", secondarySunColor);
        tag.putFloat("sun2S", secondarySunSize);
        tag.putBoolean("giant", hasRingedGiant);
        tag.putInt("giantC", gasGiantColor);
        tag.putInt("ringC", ringColor);
        tag.putFloat("ringT", ringTiltDegrees);
        tag.putBoolean("aurora", hasAurora);
        tag.putInt("auroraC", auroraColor);

        tag.putInt("stoneC", stoneColor);
        tag.putInt("dStoneC", deepStoneColor);
        tag.putInt("soilC", soilColor);
        tag.putInt("turfC", turfColor);
        tag.putInt("sandC", sandColor);
        tag.putInt("flora1", floraPrimaryColor);
        tag.putInt("flora2", floraSecondaryColor);
        tag.putInt("biolum", biolumColor);
        tag.putInt("crystal", crystalColor);
        tag.putInt("water", waterColor);
        tag.putInt("portal", portalColor);

        ListTag biomeList = new ListTag();
        for (PlanetaryPresets.AlienBiomeType b : biomes) {
            biomeList.add(StringTag.valueOf(b.name()));
        }
        tag.put("biomes", biomeList);

        ListTag floraList = new ListTag();
        for (FloraSpeciesSpec f : floraSpecies) {
            floraList.add(f.toNbt());
        }
        tag.put("flora", floraList);

        ListTag faunaList = new ListTag();
        for (AlienSpeciesGenome g : faunaSpecies) {
            faunaList.add(g.toNbt());
        }
        tag.put("fauna", faunaList);
        return tag;
    }

    public static AlienDimensionProfile fromNbt(CompoundTag tag) {
        List<PlanetaryPresets.AlienBiomeType> biomes = new ArrayList<>();
        ListTag biomeList = tag.getList("biomes", Tag.TAG_STRING);
        for (int i = 0; i < biomeList.size(); i++) {
            biomes.add(PlanetaryPresets.AlienBiomeType.valueOf(biomeList.getString(i)));
        }

        List<FloraSpeciesSpec> flora = new ArrayList<>();
        ListTag floraList = tag.getList("flora", Tag.TAG_COMPOUND);
        for (int i = 0; i < floraList.size(); i++) {
            flora.add(FloraSpeciesSpec.fromNbt(floraList.getCompound(i)));
        }

        List<AlienSpeciesGenome> fauna = new ArrayList<>();
        ListTag faunaList = tag.getList("fauna", Tag.TAG_COMPOUND);
        for (int i = 0; i < faunaList.size(); i++) {
            fauna.add(AlienSpeciesGenome.fromNbt(faunaList.getCompound(i)));
        }

        return new AlienDimensionProfile(
                ResourceLocation.parse(tag.getString("dimId")),
                tag.getString("title"),
                tag.getString("hash"),
                tag.getString("name"),
                tag.getLong("seed"),
                PlanetaryPresets.StarClass.valueOf(tag.getString("star")),
                PlanetaryPresets.TectonicPreset.valueOf(tag.getString("tect")),
                PlanetaryPresets.AtmospherePreset.valueOf(tag.getString("atmo")),
                PlanetaryPresets.WeatherType.valueOf(tag.getString("weath")),
                tag.getFloat("grav"),
                tag.getFloat("temp"),
                tag.getFloat("moist"),
                tag.getInt("sea"),
                tag.getFloat("dayScale"),
                tag.getInt("skyZ"),
                tag.getInt("skyH"),
                tag.getInt("fog"),
                tag.getInt("cloud"),
                tag.getInt("starC"),
                tag.getInt("sun1C"),
                tag.getFloat("sun1S"),
                tag.getBoolean("bin"),
                tag.getInt("sun2C"),
                tag.getFloat("sun2S"),
                tag.getBoolean("giant"),
                tag.getInt("giantC"),
                tag.getInt("ringC"),
                tag.getFloat("ringT"),
                tag.getBoolean("aurora"),
                tag.getInt("auroraC"),
                tag.getInt("stoneC"),
                tag.getInt("dStoneC"),
                tag.getInt("soilC"),
                tag.getInt("turfC"),
                tag.getInt("sandC"),
                tag.getInt("flora1"),
                tag.getInt("flora2"),
                tag.getInt("biolum"),
                tag.getInt("crystal"),
                tag.getInt("water"),
                tag.getInt("portal"),
                List.copyOf(biomes),
                List.copyOf(flora),
                List.copyOf(fauna)
        );
    }
}
