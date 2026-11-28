package com.alien.dimension.core;

import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class BookCipherSkyInvariantsTest {

    private static final float MAX_SKY_SATURATION = 0.50f;

    @Test
    void all60CoolorsPalettesSatisfySkyLuminanceAndSaturationInvariants() {
        for (CoolorsPaletteRegistry.CoolorsPalette pal : CoolorsPaletteRegistry.ALL) {
            BookCipher.SynthesizedPalette synth = BookCipher.synthesizeDimensionPalette(pal);
            assertSynthesizedPaletteInvariants(pal.name(), synth);
        }
    }

    @Test
    void syntheticExtremeAndAllWhitePalettesAvoidLuminanceCeiling() {
        List<CoolorsPaletteRegistry.CoolorsPalette> extremes = List.of(
                new CoolorsPaletteRegistry.CoolorsPalette("All White", CoolorsPaletteRegistry.Mood.PASTEL_CRYSTAL,
                        0xFFFFFF, 0xFFFFFF, 0xFFFFFF, 0xFFFFFF, 0xFFFFFF),
                new CoolorsPaletteRegistry.CoolorsPalette("All Black", CoolorsPaletteRegistry.Mood.DEEP_DARK,
                        0x000000, 0x000000, 0x000000, 0x000000, 0x000000),
                new CoolorsPaletteRegistry.CoolorsPalette("Pure Red", CoolorsPaletteRegistry.Mood.VOLCANIC,
                        0xFF0000, 0xFF0000, 0xFF0000, 0xFF0000, 0xFF0000),
                new CoolorsPaletteRegistry.CoolorsPalette("Pure Green", CoolorsPaletteRegistry.Mood.FOREST,
                        0x00FF00, 0x00FF00, 0x00FF00, 0x00FF00, 0x00FF00),
                new CoolorsPaletteRegistry.CoolorsPalette("Pure Blue", CoolorsPaletteRegistry.Mood.BIOLUMINESCENT,
                        0x0000FF, 0x0000FF, 0x0000FF, 0x0000FF, 0x0000FF),
                new CoolorsPaletteRegistry.CoolorsPalette("Near White Pastel", CoolorsPaletteRegistry.Mood.PASTEL_CRYSTAL,
                        0xF8F4FF, 0xFFF6F0, 0xF0FFF8, 0xFAFEFF, 0xFFFFFF)
        );
        for (CoolorsPaletteRegistry.CoolorsPalette pal : extremes) {
            BookCipher.SynthesizedPalette synth = BookCipher.synthesizeDimensionPalette(pal);
            assertSynthesizedPaletteInvariants(pal.name(), synth);
        }
    }

    @Test
    void decryptCodeSatisfiesSkyInvariantsAcross500DiverseBookInputs() {
        Set<PlanetaryPresets.StarClass> seenStars = EnumSet.noneOf(PlanetaryPresets.StarClass.class);
        Set<PlanetaryPresets.TectonicPreset> seenTectonics = EnumSet.noneOf(PlanetaryPresets.TectonicPreset.class);
        Set<PlanetaryPresets.AtmospherePreset> seenAtmos = EnumSet.noneOf(PlanetaryPresets.AtmospherePreset.class);

        int totalSeeds = 550;
        for (int i = 0; i < totalSeeds; i++) {
            String title = "Exoplanet Codex #" + i;
            String code = "seed-" + i + "-epoch-" + (i * 7919) + "-spectrum-" + Integer.toHexString(i * 0x9E3779B9);
            AlienDimensionProfile profile = BookCipher.decryptCode(title, code);
            seenStars.add(profile.starClass());
            seenTectonics.add(profile.tectonicPreset());
            seenAtmos.add(profile.atmospherePreset());
            assertProfileSkyInvariants("Seed #" + i, profile);
        }

        assertEquals(EnumSet.allOf(PlanetaryPresets.StarClass.class), seenStars,
                "Test corpus must exercise every StarClass");
        assertEquals(EnumSet.allOf(PlanetaryPresets.TectonicPreset.class), seenTectonics,
                "Test corpus must exercise every TectonicPreset");
        assertEquals(EnumSet.allOf(PlanetaryPresets.AtmospherePreset.class), seenAtmos,
                "Test corpus must exercise every AtmospherePreset");
    }

    @Test
    void decryptCodeDeterminismAndNbtRoundTripPreserveSkyColors() {
        String[] samples = {"Genesis", "Vesper Terminus", "Abyssal Light", "Crystal Echoes", ""};
        for (String sample : samples) {
            AlienDimensionProfile a = BookCipher.decryptCode("Codex", sample);
            AlienDimensionProfile b = BookCipher.decryptCode("Codex", sample);
            assertEquals(a.seed(), b.seed());
            assertEquals(a.skyZenithColor(), b.skyZenithColor());
            assertEquals(a.skyHorizonColor(), b.skyHorizonColor());
            assertEquals(a.fogColor(), b.fogColor());
            assertEquals(a.cloudColor(), b.cloudColor());
            assertEquals(a.starColor(), b.starColor());
            assertEquals(a.faunaSpecies().size(), b.faunaSpecies().size());

            CompoundTag tag = a.toNbt();
            AlienDimensionProfile restored = AlienDimensionProfile.fromNbt(tag);
            assertEquals(a.skyZenithColor(), restored.skyZenithColor());
            assertEquals(a.skyHorizonColor(), restored.skyHorizonColor());
            assertEquals(a.fogColor(), restored.fogColor());
            assertEquals(a.cloudColor(), restored.cloudColor());
            assertEquals(a.starColor(), restored.starColor());
            assertProfileSkyInvariants("NBT RoundTrip(" + sample + ")", restored);
        }
    }

    private static void assertSynthesizedPaletteInvariants(String label, BookCipher.SynthesizedPalette s) {
        double zenithLum = CoolorsPaletteRegistry.relativeLuminance(s.skyZenithColor());
        double horizonLum = CoolorsPaletteRegistry.relativeLuminance(s.skyHorizonColor());
        float zenithSat = CoolorsPaletteRegistry.hsvSaturation(s.skyZenithColor());
        float horizonSat = CoolorsPaletteRegistry.hsvSaturation(s.skyHorizonColor());
        float cloudSat = CoolorsPaletteRegistry.hsvSaturation(s.cloudColor());
        float starSat = CoolorsPaletteRegistry.hsvSaturation(s.starColor());

        assertTrue(zenithSat <= MAX_SKY_SATURATION,
                () -> String.format("%s: skyZenith %06X saturation %.4f > %.2f", label, s.skyZenithColor(), zenithSat, MAX_SKY_SATURATION));
        assertTrue(horizonSat <= MAX_SKY_SATURATION,
                () -> String.format("%s: skyHorizon %06X saturation %.4f > %.2f", label, s.skyHorizonColor(), horizonSat, MAX_SKY_SATURATION));
        assertTrue(cloudSat <= MAX_SKY_SATURATION,
                () -> String.format("%s: cloudColor %06X saturation %.4f > %.2f", label, s.cloudColor(), cloudSat, MAX_SKY_SATURATION));
        assertTrue(starSat <= MAX_SKY_SATURATION,
                () -> String.format("%s: starColor %06X saturation %.4f > %.2f", label, s.starColor(), starSat, MAX_SKY_SATURATION));

        int[] nonSky = {
                s.stoneColor(), s.deepStoneColor(), s.soilColor(), s.turfColor(), s.sandColor(),
                s.floraPrimaryColor(), s.floraSecondaryColor(), s.biolumColor(), s.crystalColor(),
                s.waterColor(), s.fogColor()
        };
        String[] names = {
                "stoneColor", "deepStoneColor", "soilColor", "turfColor", "sandColor",
                "floraPrimaryColor", "floraSecondaryColor", "biolumColor", "crystalColor",
                "waterColor", "fogColor"
        };
        for (int i = 0; i < nonSky.length; i++) {
            double lum = CoolorsPaletteRegistry.relativeLuminance(nonSky[i]);
            final int idx = i;
            assertTrue(zenithLum > lum,
                    () -> String.format("%s: skyZenith %06X (%.4f) must be > %s %06X (%.4f)",
                            label, s.skyZenithColor(), zenithLum, names[idx], nonSky[idx], lum));
            assertTrue(horizonLum > lum,
                    () -> String.format("%s: skyHorizon %06X (%.4f) must be > %s %06X (%.4f)",
                            label, s.skyHorizonColor(), horizonLum, names[idx], nonSky[idx], lum));
        }
    }

    private static void assertProfileSkyInvariants(String label, AlienDimensionProfile p) {
        double zenithLum = CoolorsPaletteRegistry.relativeLuminance(p.skyZenithColor());
        double horizonLum = CoolorsPaletteRegistry.relativeLuminance(p.skyHorizonColor());
        float zenithSat = CoolorsPaletteRegistry.hsvSaturation(p.skyZenithColor());
        float horizonSat = CoolorsPaletteRegistry.hsvSaturation(p.skyHorizonColor());
        float cloudSat = CoolorsPaletteRegistry.hsvSaturation(p.cloudColor());
        float starSat = CoolorsPaletteRegistry.hsvSaturation(p.starColor());

        assertTrue(zenithSat <= MAX_SKY_SATURATION,
                () -> String.format("%s: skyZenith %06X saturation %.4f > %.2f", label, p.skyZenithColor(), zenithSat, MAX_SKY_SATURATION));
        assertTrue(horizonSat <= MAX_SKY_SATURATION,
                () -> String.format("%s: skyHorizon %06X saturation %.4f > %.2f", label, p.skyHorizonColor(), horizonSat, MAX_SKY_SATURATION));
        assertTrue(cloudSat <= MAX_SKY_SATURATION,
                () -> String.format("%s: cloudColor %06X saturation %.4f > %.2f", label, p.cloudColor(), cloudSat, MAX_SKY_SATURATION));
        assertTrue(starSat <= MAX_SKY_SATURATION,
                () -> String.format("%s: starColor %06X saturation %.4f > %.2f", label, p.starColor(), starSat, MAX_SKY_SATURATION));

        int[] nonSky = {
                p.stoneColor(), p.deepStoneColor(), p.soilColor(), p.turfColor(), p.sandColor(),
                p.floraPrimaryColor(), p.floraSecondaryColor(), p.biolumColor(), p.crystalColor(),
                p.waterColor(), p.fogColor()
        };
        String[] names = {
                "stoneColor", "deepStoneColor", "soilColor", "turfColor", "sandColor",
                "floraPrimaryColor", "floraSecondaryColor", "biolumColor", "crystalColor",
                "waterColor", "fogColor"
        };
        for (int i = 0; i < nonSky.length; i++) {
            double lum = CoolorsPaletteRegistry.relativeLuminance(nonSky[i]);
            final int idx = i;
            assertTrue(zenithLum > lum,
                    () -> String.format("%s: skyZenith %06X (%.4f) must be > %s %06X (%.4f)",
                            label, p.skyZenithColor(), zenithLum, names[idx], nonSky[idx], lum));
            assertTrue(horizonLum > lum,
                    () -> String.format("%s: skyHorizon %06X (%.4f) must be > %s %06X (%.4f)",
                            label, p.skyHorizonColor(), horizonLum, names[idx], nonSky[idx], lum));
        }
    }
}
