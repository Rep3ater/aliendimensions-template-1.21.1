package com.alien.dimension.core;

import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.Set;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

class CoolorsPaletteRegistryTest {

    @Test
    void registryContains60PalettesCoveringAllMoods() {
        assertEquals(60, CoolorsPaletteRegistry.ALL.size(), "Expected 60 curated Coolors palettes");
        Set<CoolorsPaletteRegistry.Mood> seen = EnumSet.noneOf(CoolorsPaletteRegistry.Mood.class);
        for (CoolorsPaletteRegistry.CoolorsPalette palette : CoolorsPaletteRegistry.ALL) {
            seen.add(palette.mood());
            assertFalse(palette.name().isBlank(), "Palette name must not be blank");
            for (int swatch : palette.asArray()) {
                assertTrue(swatch >= 0 && swatch <= 0xFFFFFF,
                        "Swatch out of 24-bit RGB range in palette " + palette.name());
            }
        }
        assertEquals(EnumSet.allOf(CoolorsPaletteRegistry.Mood.class), seen,
                "All Mood enum values must be represented in CoolorsPaletteRegistry.ALL");
        for (CoolorsPaletteRegistry.Mood mood : CoolorsPaletteRegistry.Mood.values()) {
            assertFalse(CoolorsPaletteRegistry.byMood(mood).isEmpty(),
                    "byMood(" + mood + ") must not be empty");
        }
    }

    @Test
    void relativeLuminanceMatchesWcagBoundsAndMonotonicity() {
        assertEquals(0.0, CoolorsPaletteRegistry.relativeLuminance(0x000000), 1e-9);
        assertEquals(1.0, CoolorsPaletteRegistry.relativeLuminance(0xFFFFFF), 1e-9);
        // Alpha bits should be ignored via channel masking
        assertEquals(
                CoolorsPaletteRegistry.relativeLuminance(0x3377AA),
                CoolorsPaletteRegistry.relativeLuminance(0xFF3377AA),
                1e-9
        );

        double lumBlue = CoolorsPaletteRegistry.relativeLuminance(0x0000FF);
        double lumRed = CoolorsPaletteRegistry.relativeLuminance(0xFF0000);
        double lumGreen = CoolorsPaletteRegistry.relativeLuminance(0x00FF00);
        assertTrue(lumGreen > lumRed && lumRed > lumBlue,
                "WCAG relative luminance must satisfy G > R > B");

        for (int c = 0; c <= 255; c += 17) {
            int gray = (c << 16) | (c << 8) | c;
            double lum = CoolorsPaletteRegistry.relativeLuminance(gray);
            assertTrue(lum >= 0.0 && lum <= 1.0, "Luminance out of [0, 1] for gray " + c);
        }
    }

    @Test
    void hsvSaturationMatchesExactBoundsAndGrays() {
        assertEquals(0.0f, CoolorsPaletteRegistry.hsvSaturation(0x000000), 1e-6f);
        assertEquals(0.0f, CoolorsPaletteRegistry.hsvSaturation(0x808080), 1e-6f);
        assertEquals(0.0f, CoolorsPaletteRegistry.hsvSaturation(0xFFFFFF), 1e-6f);
        assertEquals(1.0f, CoolorsPaletteRegistry.hsvSaturation(0xFF0000), 1e-6f);
        assertEquals(1.0f, CoolorsPaletteRegistry.hsvSaturation(0x00FF00), 1e-6f);
        assertEquals(1.0f, CoolorsPaletteRegistry.hsvSaturation(0x0000FF), 1e-6f);
        assertEquals(1.0f, CoolorsPaletteRegistry.hsvSaturation(0xFF00FF), 1e-6f);

        for (CoolorsPaletteRegistry.CoolorsPalette pal : CoolorsPaletteRegistry.ALL) {
            for (int swatch : pal.asArray()) {
                float sat = CoolorsPaletteRegistry.hsvSaturation(swatch);
                assertTrue(sat >= 0.0f && sat <= 1.0f,
                        "hsvSaturation out of [0, 1] for " + Integer.toHexString(swatch));
            }
        }
    }

    @Test
    void sortedByLuminanceIsMonotonicallyNonDecreasingAcrossAll60Palettes() {
        for (CoolorsPaletteRegistry.CoolorsPalette pal : CoolorsPaletteRegistry.ALL) {
            int[] sorted = pal.sortedByLuminance();
            assertEquals(5, sorted.length);
            for (int i = 0; i < sorted.length - 1; i++) {
                final int idx = i;
                double lumA = CoolorsPaletteRegistry.relativeLuminance(sorted[idx]);
                double lumB = CoolorsPaletteRegistry.relativeLuminance(sorted[idx + 1]);
                assertTrue(lumA <= lumB + 1e-12,
                        () -> String.format("Palette %s unsorted at %d: %06X (%.4f) > %06X (%.4f)",
                                pal.name(), idx, sorted[idx], lumA, sorted[idx + 1], lumB));
            }
        }
    }

    @Test
    void pickForPlanetReturnsValidPaletteForAllStarTectonicAtmoCombinations() {
        SplittableRandom rng = new SplittableRandom(0x123456789ABCDEFL);
        for (PlanetaryPresets.StarClass star : PlanetaryPresets.StarClass.values()) {
            for (PlanetaryPresets.TectonicPreset tectonic : PlanetaryPresets.TectonicPreset.values()) {
                for (PlanetaryPresets.AtmospherePreset atmo : PlanetaryPresets.AtmospherePreset.values()) {
                    CoolorsPaletteRegistry.CoolorsPalette picked =
                            CoolorsPaletteRegistry.pickForPlanet(rng, star, tectonic, atmo);
                    assertNotNull(picked);
                    assertTrue(CoolorsPaletteRegistry.ALL.contains(picked));
                }
            }
        }
    }
}
