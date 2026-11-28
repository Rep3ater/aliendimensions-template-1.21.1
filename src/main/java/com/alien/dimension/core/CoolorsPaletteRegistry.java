package com.alien.dimension.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.SplittableRandom;

/**
 * Curated registry of 60 designer-grade 5-color palettes sourced from Coolors.co
 * (/palettes/trending, space, neon, nature, earth) organized by astrobiological mood.
 *
 * Guarantees every alien dimension, skybox, biome palette, and alien creature species
 * uses genuinely harmonious, art-directed color combinations instead of muddy raw RNG hues.
 */
public final class CoolorsPaletteRegistry {

    public enum Mood {
        BIOLUMINESCENT,
        TWILIGHT,
        FOREST,
        DESERT,
        OCEAN_CORAL,
        VOLCANIC,
        PASTEL_CRYSTAL,
        DEEP_DARK
    }

    public record CoolorsPalette(String name, Mood mood, int c0, int c1, int c2, int c3, int c4) {
        public int[] asArray() {
            return new int[]{c0, c1, c2, c3, c4};
        }

        /**
         * Returns the 5 swatches sorted strictly from darkest (index 0) to brightest (index 4).
         */
        public int[] sortedByLuminance() {
            Integer[] arr = {c0, c1, c2, c3, c4};
            Arrays.sort(arr, Comparator.comparingDouble(CoolorsPaletteRegistry::relativeLuminance));
            return new int[]{arr[0], arr[1], arr[2], arr[3], arr[4]};
        }

        /**
         * Returns the most saturated/vivid swatch — ideal for bioluminescent eyes, bulbs & crystals!
         */
        public int mostVivid() {
            int best = c0;
            double bestScore = -1;
            for (int c : asArray()) {
                double s = saturation(c) * (0.45 + 0.55 * luminance(c));
                if (s > bestScore) {
                    bestScore = s;
                    best = c;
                }
            }
            return best;
        }
    }

    public static final List<CoolorsPalette> ALL = List.of(
            // === BIOLUMINESCENT / COSMIC (from Coolors.co) ===
            p("Deep Blue Sea", Mood.BIOLUMINESCENT, 0x0B132B, 0x1C2541, 0x3A506B, 0x5BC0BE, 0x6FFFE9),
            p("Emerald Jungle Dreams", Mood.BIOLUMINESCENT, 0x0A2E36, 0x036D19, 0x09A129, 0x14CC60, 0x27FB6B),
            p("Bold Hues", Mood.BIOLUMINESCENT, 0x3A0CA3, 0x7209B7, 0x4361EE, 0xF72585, 0x4CC9F0),
            p("Candy Pop", Mood.BIOLUMINESCENT, 0x9B5DE5, 0xF15BB5, 0x00BBF9, 0x00F5D4, 0xFEE440),
            p("Electric Dreams", Mood.BIOLUMINESCENT, 0x3772FF, 0xF038FF, 0xEF709D, 0x70E4EF, 0xE2EF70),
            p("Starry Night", Mood.BIOLUMINESCENT, 0x141B41, 0x306BAC, 0x6F9CEB, 0x918EF4, 0x98B9F2),
            p("Abyssal Neon", Mood.BIOLUMINESCENT, 0x071E22, 0x1D7874, 0x679289, 0xF4C095, 0xEE2E31),
            p("Phosphor Reef", Mood.BIOLUMINESCENT, 0x0D1B2A, 0x1B263B, 0x415A77, 0x00F5D4, 0x72EFDD),

            // === TWILIGHT / PURPLE (from Coolors.co) ===
            p("Twilight Dreams", Mood.TWILIGHT, 0x2C0735, 0x4E148C, 0x613DC1, 0x858AE3, 0x97DFFC),
            p("Magic Dream", Mood.TWILIGHT, 0x222A68, 0x654597, 0x574AE2, 0xAB81CD, 0xE2ADF2),
            p("Purple Dream", Mood.TWILIGHT, 0x231942, 0x5E548E, 0x9F86C0, 0xBE95C4, 0xE0B1CB),
            p("Twilight Symphony", Mood.TWILIGHT, 0x012A36, 0x29274C, 0x7E52A0, 0xD295BF, 0xE6BCCD),
            p("Enchanted Night", Mood.TWILIGHT, 0x0F1020, 0x2F195F, 0x7353BA, 0xFAA6FF, 0xEFC3F5),
            p("Soft Lavender", Mood.TWILIGHT, 0x22223B, 0x4A4E69, 0x9A8C98, 0xC9ADA7, 0xF2E9E4),
            p("Vesper Orchid", Mood.TWILIGHT, 0x1E152A, 0x4E3D6B, 0x8F5D8C, 0xD68FD6, 0xF3C6E8),
            p("Amethyst Horizon", Mood.TWILIGHT, 0x19132E, 0x3C2A69, 0x6D4C9E, 0xA882DD, 0xE0BBE4),

            // === FOREST / NATURE (from Coolors.co) ===
            p("Olive Garden Feast", Mood.FOREST, 0x283618, 0x606C38, 0xBC6C25, 0xDDA15E, 0xFEFAE0),
            p("Earthy Forest Hues", Mood.FOREST, 0x344E41, 0x3A5A40, 0x588157, 0xA3B18A, 0xDAD7CD),
            p("Leafy Green Garden", Mood.FOREST, 0x132A13, 0x31572C, 0x4F772D, 0x90A955, 0xECF39E),
            p("Lush Harmony", Mood.FOREST, 0x054A29, 0x137547, 0x2A9134, 0x3FA34D, 0x5BBA6F),
            p("Earthy Green", Mood.FOREST, 0x2F3E46, 0x354F52, 0x52796F, 0x84A98C, 0xCAD2C5),
            p("Forest Whispers", Mood.FOREST, 0x222E50, 0x2A4849, 0x426B69, 0x8BB174, 0xB5CA8D),
            p("Mossy Hollow", Mood.FOREST, 0x1B3A2D, 0x2D6A4F, 0x40916C, 0x74C69D, 0xB7E4C7),
            p("Fern & Lichen", Mood.FOREST, 0x263829, 0x41644A, 0x6B9080, 0xA4C3B2, 0xCCE3DE),

            // === DESERT / OCHRE (from Coolors.co) ===
            p("Golden Summer Fields", Mood.DESERT, 0xD4A373, 0xCCD5AE, 0xE9EDC9, 0xFAEDCD, 0xFEFAE0),
            p("Earthy Tones", Mood.DESERT, 0x6C584C, 0xA98467, 0xADC178, 0xDDE5B6, 0xF0EAD2),
            p("Soft Sand", Mood.DESERT, 0xD5BDAF, 0xD6CCC2, 0xE3D5CA, 0xEDEDE9, 0xF5EBE0),
            p("Warm Rustic Palette", Mood.DESERT, 0x585123, 0x772F1A, 0xF58549, 0xF2A65A, 0xEEC170),
            p("Autumn Glow", Mood.DESERT, 0x3C1518, 0x69140E, 0xA44200, 0xD58936, 0xF2F3AE),
            p("Autumn Harvest", Mood.DESERT, 0x432818, 0x6F1D1B, 0x99582A, 0xBB9457, 0xFFE6A7),
            p("Red Mesa Drift", Mood.DESERT, 0x4A2511, 0x8A3B12, 0xC86D3B, 0xE8A87C, 0xF6D8AE),
            p("Canyon Amber", Mood.DESERT, 0x3D2B1F, 0x7F4F24, 0xB08968, 0xDDB892, 0xEDE0D4),

            // === OCEAN / CORAL (from Coolors.co) ===
            p("Sunny Beach Day", Mood.OCEAN_CORAL, 0x264653, 0x2A9D8F, 0xE9C46A, 0xF4A261, 0xE76F51),
            p("Ocean Breeze", Mood.OCEAN_CORAL, 0x03045E, 0x0077B6, 0x00B4D8, 0x90E0EF, 0xCAF0F8),
            p("Ocean Pearl Delight", Mood.OCEAN_CORAL, 0x006D77, 0x83C5BE, 0xE29578, 0xFFDDD2, 0xEDF6F9),
            p("Summer Ocean Breeze", Mood.OCEAN_CORAL, 0x1D3557, 0x457B9D, 0xE63946, 0xA8DADC, 0xF1FAEE),
            p("Summer Dream", Mood.OCEAN_CORAL, 0x0081A7, 0x00AFB9, 0xF07167, 0xFED9B7, 0xFDFCDC),
            p("Blue Lagoon", Mood.OCEAN_CORAL, 0x051923, 0x003554, 0x006494, 0x0582CA, 0x00A6FB),
            p("Tidal Atoll", Mood.OCEAN_CORAL, 0x0F3D3E, 0x1E6F5C, 0x289672, 0xFF8C69, 0xFFD2A6),
            p("Reef Anemone", Mood.OCEAN_CORAL, 0x16324F, 0x2A628F, 0x3E92CC, 0xFF6B6B, 0xFFE66D),

            // === VOLCANIC / CRIMSON (from Coolors.co) ===
            p("Crimson Hues", Mood.VOLCANIC, 0x250902, 0x38040E, 0x640D14, 0x800E13, 0xAD2831),
            p("Fiery Palette", Mood.VOLCANIC, 0x0F4C5C, 0x5F0F40, 0x9A031E, 0xE36414, 0xFB8B24),
            p("Dark Sunset", Mood.VOLCANIC, 0x335C67, 0x540B0E, 0x9E2A2B, 0xE09F3E, 0xFFF3B0),
            p("Fiery Ocean", Mood.VOLCANIC, 0x003049, 0x780000, 0xC1121F, 0x669BBC, 0xFDF0D5),
            p("Purple Sunset", Mood.VOLCANIC, 0x390099, 0x9E0059, 0xFF0054, 0xFF5400, 0xFFBD00),
            p("Autumn Sunset", Mood.VOLCANIC, 0x461220, 0x8C2F39, 0xB23A48, 0xFCB9B2, 0xFED0BB),
            p("Sulfur Caldera", Mood.VOLCANIC, 0x1F1A24, 0x4A2545, 0x8F2D56, 0xD8572A, 0xF7B538),
            p("Magma Vent", Mood.VOLCANIC, 0x1C1018, 0x5C1A1B, 0xA4243B, 0xE36414, 0xF4D35E),

            // === PASTEL / CRYSTAL (from Coolors.co) ===
            p("Pastel Dreamland", Mood.PASTEL_CRYSTAL, 0xCDB4DB, 0xFFC8DD, 0xFFAFCC, 0xBDE0FE, 0xA2D2FF),
            p("Pastel Dreams", Mood.PASTEL_CRYSTAL, 0x809BCE, 0x95B8D1, 0xB8E0D2, 0xD6EADF, 0xEAC4D5),
            p("Pastel Paradise", Mood.PASTEL_CRYSTAL, 0xDEC5E3, 0xCDEDFD, 0xB6DCFE, 0xA9F8FB, 0x81F7E5),
            p("Pastel Whispers", Mood.PASTEL_CRYSTAL, 0x3590F3, 0x62BFED, 0x8FB8ED, 0xC2BBF0, 0xF1E3F3),
            p("Dreamy Pastels", Mood.PASTEL_CRYSTAL, 0x7161EF, 0x957FEF, 0xB79CED, 0xDEC0F1, 0xEFD9CE),
            p("Opal Prism", Mood.PASTEL_CRYSTAL, 0x4E598C, 0x7B9ACC, 0xA6DCEF, 0xE2CFEA, 0xF9E5D8),

            // === DEEP / DARK (from Coolors.co) ===
            p("Midnight Magic", Mood.DEEP_DARK, 0x02010A, 0x04052E, 0x140152, 0x22007C, 0x0D00A4),
            p("Black & Gold Elegance", Mood.DEEP_DARK, 0x000000, 0x14213D, 0xFCA311, 0xE5E5E5, 0xFFFFFF),
            p("Gothic Romance", Mood.DEEP_DARK, 0x0A0908, 0x49111C, 0x5E503F, 0xA9927D, 0xF2F4F3),
            p("Moonlit Shadows", Mood.DEEP_DARK, 0x32213A, 0x383B53, 0x66717E, 0xD1CAA1, 0xD4D6B9),
            p("Obsidian Void", Mood.DEEP_DARK, 0x0D0D14, 0x1F2033, 0x3E4366, 0x8093F1, 0x72DDF7),
            p("Eclipse Slate", Mood.DEEP_DARK, 0x161925, 0x23395B, 0x406E8E, 0x8EA8C3, 0xCBF7ED)
    );

    private CoolorsPaletteRegistry() {}

    private static CoolorsPalette p(String name, Mood mood, int c0, int c1, int c2, int c3, int c4) {
        return new CoolorsPalette(name, mood, c0, c1, c2, c3, c4);
    }

    public static List<CoolorsPalette> byMood(Mood mood) {
        List<CoolorsPalette> out = new ArrayList<>();
        for (CoolorsPalette pal : ALL) {
            if (pal.mood() == mood) out.add(pal);
        }
        return out;
    }

    public static CoolorsPalette pickForPlanet(SplittableRandom rng, PlanetaryPresets.StarClass star,
                                               PlanetaryPresets.TectonicPreset tectonic,
                                               PlanetaryPresets.AtmospherePreset atmo) {
        Mood mood = switch (star) {
            case RED_DWARF_M -> rng.nextFloat() < 0.55f ? Mood.TWILIGHT : Mood.VOLCANIC;
            case ORANGE_K_DWARF -> rng.nextFloat() < 0.55f ? Mood.DESERT : Mood.FOREST;
            case SUNLIKE_G -> rng.nextFloat() < 0.50f ? Mood.FOREST : Mood.OCEAN_CORAL;
            case BLUE_GIANT_B -> rng.nextFloat() < 0.55f ? Mood.PASTEL_CRYSTAL : Mood.BIOLUMINESCENT;
            case BINARY_TWIN -> rng.nextFloat() < 0.50f ? Mood.OCEAN_CORAL : Mood.VOLCANIC;
            case GAS_GIANT_MOON -> rng.nextFloat() < 0.50f ? Mood.BIOLUMINESCENT : Mood.DEEP_DARK;
            case TIDAL_TWILIGHT -> rng.nextFloat() < 0.60f ? Mood.TWILIGHT : Mood.DEEP_DARK;
        };
        if (tectonic == PlanetaryPresets.TectonicPreset.ARCHIPELAGO_ATOLLS && rng.nextFloat() < 0.5f) mood = Mood.OCEAN_CORAL;
        if (tectonic == PlanetaryPresets.TectonicPreset.SHATTERED_MESAS && rng.nextFloat() < 0.5f) mood = Mood.DESERT;
        if (atmo == PlanetaryPresets.AtmospherePreset.VIOLET_AURORA && rng.nextFloat() < 0.5f) mood = Mood.BIOLUMINESCENT;

        List<CoolorsPalette> pool = byMood(mood);
        return pool.get(rng.nextInt(pool.size()));
    }

    public static CoolorsPalette pickForSpecies(SplittableRandom rng, CoolorsPalette planetPalette,
                                                AlienSpeciesGenome.TrophicRole role) {
        // Herbivores & Decomposers harmonize closely with their home planet's Coolors palette;
        // Predators, Commensals & Parasites pull bold contrasting Coolors palettes for visual pop!
        if ((role == AlienSpeciesGenome.TrophicRole.HERBIVORE || role == AlienSpeciesGenome.TrophicRole.DECOMPOSER)
                && rng.nextFloat() < 0.65f) {
            return planetPalette;
        }
        Mood speciesMood = switch (role) {
            case APEX_PREDATOR -> rng.nextBoolean() ? Mood.VOLCANIC : Mood.DEEP_DARK;
            case MESOPREDATOR -> rng.nextBoolean() ? Mood.DESERT : Mood.TWILIGHT;
            case COMMENSAL -> rng.nextBoolean() ? Mood.BIOLUMINESCENT : Mood.PASTEL_CRYSTAL;
            case PARASITE -> rng.nextBoolean() ? Mood.VOLCANIC : Mood.TWILIGHT;
            case DECOMPOSER -> rng.nextBoolean() ? Mood.FOREST : Mood.DEEP_DARK;
            case HERBIVORE -> rng.nextBoolean() ? Mood.FOREST : Mood.OCEAN_CORAL;
        };
        List<CoolorsPalette> pool = byMood(speciesMood);
        return pool.get(rng.nextInt(pool.size()));
    }

    /**
     * Maps a 0..1 grayscale luminance value through a 3-stop pixel-art color ramp
     * (shadow -> midtone -> highlight) with rich artistic contrast instead of flat RGB tinting!
     */
    public static int rampColor(float luma, int shadowRgb, int midRgb, int highlightRgb) {
        float clamped = Math.max(0f, Math.min(1f, luma));
        if (clamped < 0.5f) {
            return BookCipher.blendRgb(shadowRgb, midRgb, clamped * 2.0f);
        }
        return BookCipher.blendRgb(midRgb, highlightRgb, (clamped - 0.5f) * 2.0f);
    }

    public static double luminance(int rgb) {
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        return (0.299 * r + 0.587 * g + 0.114 * b) / 255.0;
    }

    /**
     * WCAG / Rec. 709 linearized relative luminance in [0.0, 1.0].
     */
    public static double relativeLuminance(int rgb) {
        double r = linearizeChannel(((rgb >> 16) & 0xFF) / 255.0);
        double g = linearizeChannel(((rgb >> 8) & 0xFF) / 255.0);
        double b = linearizeChannel((rgb & 0xFF) / 255.0);
        return 0.2126 * r + 0.7152 * g + 0.0722 * b;
    }

    private static double linearizeChannel(double c) {
        return c <= 0.04045 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
    }

    public static double saturation(int rgb) {
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        int max = Math.max(r, Math.max(g, b));
        int min = Math.min(r, Math.min(g, b));
        return max == 0 ? 0.0 : (max - min) / (double) max;
    }

    /**
     * HSV saturation in [0.0f, 1.0f].
     */
    public static float hsvSaturation(int rgb) {
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        int max = Math.max(r, Math.max(g, b));
        int min = Math.min(r, Math.min(g, b));
        return max == 0 ? 0.0f : (float) (max - min) / (float) max;
    }
}
