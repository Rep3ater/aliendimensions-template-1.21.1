package com.alien.dimension.core;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class BiomePaletteJsonTest {

    private static final Path BIOME_DIR = Path.of("src/main/resources/data/aliendimensions/worldgen/biome");
    private static final List<String> NON_SKY_KEYS = List.of(
            "fog_color", "water_color", "water_fog_color", "grass_color", "foliage_color"
    );

    @Test
    void everyAlienBiomeTypeHasJsonAndNoOrphanBiomeJsonsExist() throws IOException {
        Set<String> expectedFiles = new HashSet<>();
        for (PlanetaryPresets.AlienBiomeType biome : PlanetaryPresets.AlienBiomeType.values()) {
            String filename = biome.id + ".json";
            expectedFiles.add(filename);
            try (InputStream is = BiomePaletteJsonTest.class.getClassLoader()
                    .getResourceAsStream("data/aliendimensions/worldgen/biome/" + filename)) {
                assertNotNull(is, "Missing biome resource on classpath: " + filename);
            }
        }
        assertEquals(12, expectedFiles.size(), "Expected 12 AlienBiomeType entries");

        if (Files.isDirectory(BIOME_DIR)) {
            Set<String> actualFiles = new HashSet<>();
            try (Stream<Path> stream = Files.list(BIOME_DIR)) {
                stream.filter(p -> p.getFileName().toString().endsWith(".json"))
                        .forEach(p -> actualFiles.add(p.getFileName().toString()));
            }
            assertEquals(expectedFiles, actualFiles,
                    "Biome JSON directory must match AlienBiomeType.values() 1-to-1");
        }
    }

    @Test
    void all12BiomeJsonsSatisfySkyBrightnessDominanceAndSaturationCap() throws IOException {
        for (PlanetaryPresets.AlienBiomeType biome : PlanetaryPresets.AlienBiomeType.values()) {
            String resourcePath = "data/aliendimensions/worldgen/biome/" + biome.id + ".json";
            JsonObject root;
            try (InputStream is = BiomePaletteJsonTest.class.getClassLoader().getResourceAsStream(resourcePath)) {
                assertNotNull(is, "Missing biome JSON: " + resourcePath);
                try (InputStreamReader reader = new InputStreamReader(is, StandardCharsets.UTF_8)) {
                    root = JsonParser.parseReader(reader).getAsJsonObject();
                }
            }

            assertTrue(root.has("effects") && root.get("effects").isJsonObject(),
                    "Missing effects object in " + biome.id);
            JsonObject effects = root.getAsJsonObject("effects");
            assertTrue(effects.has("sky_color"), "Missing sky_color in " + biome.id);

            int skyColor = effects.get("sky_color").getAsInt();
            assertTrue(skyColor >= 0 && skyColor <= 0xFFFFFF,
                    "sky_color out of 24-bit RGB range in " + biome.id + ": " + skyColor);

            double skyRelLum = CoolorsPaletteRegistry.relativeLuminance(skyColor);
            double skyBt601 = CoolorsPaletteRegistry.luminance(skyColor);
            float skySat = CoolorsPaletteRegistry.hsvSaturation(skyColor);

            assertTrue(skySat <= 0.50f,
                    () -> String.format("%s: sky_color %06X saturation %.4f > 0.50", biome.id, skyColor, skySat));

            for (String key : NON_SKY_KEYS) {
                if (!effects.has(key)) continue;
                int other = effects.get(key).getAsInt();
                double otherRelLum = CoolorsPaletteRegistry.relativeLuminance(other);
                double otherBt601 = CoolorsPaletteRegistry.luminance(other);

                assertTrue(skyRelLum > otherRelLum,
                        () -> String.format("%s: sky_color %06X relLum (%.4f) must be > %s %06X relLum (%.4f)",
                                biome.id, skyColor, skyRelLum, key, other, otherRelLum));
                assertTrue(skyBt601 > otherBt601,
                        () -> String.format("%s: sky_color %06X bt601 (%.4f) must be > %s %06X bt601 (%.4f)",
                                biome.id, skyColor, skyBt601, key, other, otherBt601));
            }
        }
    }
}
