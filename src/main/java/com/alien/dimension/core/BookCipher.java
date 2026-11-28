package com.alien.dimension.core;

import com.alien.dimension.Aliendimensions;
import com.alien.dimension.core.AlienSpeciesGenome.*;
import com.alien.dimension.core.PlanetaryPresets.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.component.WrittenBookContent;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;

/**
 * Decrypts any signed Written Book (or raw coordinate text) into a deterministic,
 * astrobiologically cohesive AlienDimensionProfile.
 *
 * Design philosophy:
 * Unlike Mojang's chaotic April Fools dimensions, every trait cascades logically
 * from parent planetary physics -> stellar spectrum -> geology -> climate -> flora -> fauna food web.
 */
public final class BookCipher {

    private static final String[] PLANET_PREFIXES = {
            "Kepler", "Gliese", "Trappist", "Vesper", "Aurelia", "Thalassa", "Xylos", "Caelum",
            "Nyx", "Solis", "Orpheus", "Kestrel", "Tethys", "Erebus", "Hyperion", "Zephyra",
            "Cygnus", "Lyra", "Sable", "Vela", "Draco", "Calypso", "Icarus", "Mireia"
    };
    private static final String[] PLANET_SUFFIXES = {
            "Prime", "IV", "VII-b", "Minor", "V", "IX", "Reach", "Haven", "Verge", "Deep",
            "II-c", "Expanse", "Cradle", "Drift", "Crown", "Basin"
    };

    private static final String[] GENUS_ROOTS = {
            "Velox", "Myco", "Siphono", "Chitino", "Aereo", "Brachio", "Lumino", "Scuto",
            "Rhizo", "Vesper", "Thalasso", "Pyro", "Crystallo", "Phylo", "Strato", "Dendro",
            "Necro", "Symbio", "Carpo", "Tecto", "Oculo", "Benthos", "Xeno", "Ptero"
    };
    private static final String[] GENUS_ENDINGS = {
            "poda", "dermis", "zoa", "gnathus", "saurus", "morph", "vorax", "philus",
            "cera", "soma", "stoma", "dactyl", "spina", "cauda", "pteron", "nexus"
    };
    private static final String[] SPECIES_EPITHETS = {
            "umbra", "aurea", "viridis", "rubra", "caerulea", "noctis", "solis", "magna",
            "minima", "ferox", "mitis", "lucida", "profunda", "alta", "cinerea", "violacea",
            "pallida", "striata", "maculata", "cristata", "armata", "velata", "tenera", "silva"
    };

    private static final String[] FLORA_ROOTS = {
            "Aether", "Lumen", "Myco", "Spira", "Calyx", "Thallo", "Rhizo", "Velo", "Spora", "Chryso", "Umbra", "Pyro"
    };
    private static final String[] FLORA_ENDINGS = {
            "dendron", "phyllum", "carpus", "stemma", "flora", "mycetes", "caulis", "frons"
    };

    private BookCipher() {}

    /**
     * Extract canonical plaintext payload from a signed Minecraft WrittenBookContent.
     */
    public static String extractBookCode(WrittenBookContent content) {
        StringBuilder sb = new StringBuilder();
        String title = content.title().raw();
        if (title != null && !title.isBlank()) {
            sb.append(title.trim());
        }
        List<Component> pages = content.getPages(false);
        for (Component page : pages) {
            String text = page.getString();
            if (!text.isBlank()) {
                if (!sb.isEmpty()) sb.append('\n');
                sb.append(text.trim());
            }
        }
        String result = sb.toString().trim();
        return result.isEmpty() ? (content.author() == null || content.author().isBlank() ? "void" : content.author()) : result;
    }

    public static AlienDimensionProfile decryptBook(WrittenBookContent content) {
        String title = content.title().raw();
        if (title == null || title.isBlank()) title = "Untitled Codex";
        String rawCode = extractBookCode(content);
        return decryptCode(title, rawCode);
    }

    public static AlienDimensionProfile decryptCode(String title, String rawCode) {
        String normalized = rawCode == null ? "" : rawCode.trim();
        if (normalized.isEmpty()) normalized = title == null ? "genesis" : title;

        byte[] hash = sha256(normalized);
        String hex = bytesToHex(hash);
        String shortId = hex.substring(0, 10);
        ResourceLocation dimId = ResourceLocation.fromNamespaceAndPath(Aliendimensions.MODID, "dim_" + shortId);

        ByteBuffer buf = ByteBuffer.wrap(hash);
        long seedHigh = buf.getLong();
        long seedLow = buf.getLong();
        long masterSeed = seedHigh ^ Long.rotateLeft(seedLow, 29);

        SplittableRandom rng = new SplittableRandom(masterSeed);

        // 1. Stellar & Astrophysical Foundation
        StarClass star = pickStar(rng);
        TectonicPreset tectonic = pickTectonic(rng, star);
        AtmospherePreset atmosphere = pickAtmosphere(rng, star);
        WeatherType weather = pickWeather(rng, star, atmosphere);

        // Planetary physics: gravity strongly shapes both flora height and fauna anatomy!
        float gravity = switch (tectonic) {
            case FLOATING_AEROLITHS -> range(rng, 0.45f, 0.72f);
            case KARST_SPIRES, TIDAL_CANYONS -> range(rng, 0.65f, 1.05f);
            case SHATTERED_MESAS -> range(rng, 0.95f, 1.50f);
            default -> range(rng, 0.58f, 1.38f);
        };

        float baseTemp = switch (star) {
            case RED_DWARF_M, TIDAL_TWILIGHT -> range(rng, 0.25f, 0.62f);
            case BLUE_GIANT_B -> range(rng, 0.40f, 0.88f);
            case GAS_GIANT_MOON -> range(rng, 0.22f, 0.75f);
            default -> range(rng, 0.18f, 0.90f);
        };
        float baseMoisture = switch (tectonic) {
            case ARCHIPELAGO_ATOLLS, ABYSSAL_TRENCHES, FUNGAL_BASINS -> range(rng, 0.58f, 0.96f);
            case SHATTERED_MESAS -> range(rng, 0.12f, 0.55f);
            default -> range(rng, 0.20f, 0.92f);
        };

        int seaLevel = tectonic.baseSeaLevel + rng.nextInt(-6, 7);
        float dayLengthScale = range(rng, 0.65f, 1.85f);

        // 2. Designer-Grade Color Harmony Sourced from Coolors.co (60 curated palettes!)
        CoolorsPaletteRegistry.CoolorsPalette planetPal = CoolorsPaletteRegistry.pickForPlanet(rng, star, tectonic, atmosphere);
        int[] sorted = planetPal.sortedByLuminance(); // [0]=deepest shadow .. [4]=brightest highlight
        SynthesizedPalette palette = synthesizeDimensionPalette(planetPal);

        int deepStoneColor = palette.deepStoneColor();
        int stoneColor = palette.stoneColor();
        int soilColor = palette.soilColor();
        int floraPrimaryColor = palette.floraPrimaryColor();
        int floraSecondaryColor = palette.floraSecondaryColor();
        int turfColor = palette.turfColor();
        int sandColor = palette.sandColor();
        int biolumColor = palette.biolumColor();
        int crystalColor = palette.crystalColor();
        int waterColor = palette.waterColor();

        // Skybox & Celestial Bodies harmonized with the planet's Coolors palette
        int skyZenithColor = palette.skyZenithColor();
        int skyHorizonColor = palette.skyHorizonColor();
        int fogColor = palette.fogColor();
        int cloudColor = palette.cloudColor();
        int starColor = palette.starColor();

        int primarySunColor = switch (star) {
            case RED_DWARF_M -> 0xFF6B4A;
            case ORANGE_K_DWARF -> 0xFFB55A;
            case SUNLIKE_G -> 0xFFF4CC;
            case BLUE_GIANT_B -> 0x9ED2FF;
            case BINARY_TWIN -> 0xFFC272;
            case GAS_GIANT_MOON -> 0xFFE6BE;
            case TIDAL_TWILIGHT -> 0xFF7D58;
        };
        float primarySunSize = switch (star) {
            case RED_DWARF_M, TIDAL_TWILIGHT -> range(rng, 1.45f, 2.20f);
            case BLUE_GIANT_B -> range(rng, 1.15f, 1.75f);
            default -> range(rng, 0.85f, 1.45f);
        };
        boolean hasBinaryStar = star == StarClass.BINARY_TWIN || rng.nextFloat() < 0.24f;
        int secondarySunColor = hasBinaryStar
                ? (rng.nextBoolean() ? 0x77CCFF : 0xFF7755)
                : 0xFFFFFF;
        float secondarySunSize = range(rng, 0.45f, 0.90f);

        boolean hasRingedGiant = star == StarClass.GAS_GIANT_MOON || rng.nextFloat() < 0.45f;
        int gasGiantColor = blendRgb(sorted[2], sorted[3], 0.50f);
        int ringColor = blendRgb(sorted[4], 0xF4E8D2, 0.45f);
        float ringTilt = range(rng, 14.0f, 38.0f);

        boolean hasAurora = atmosphere == AtmospherePreset.VIOLET_AURORA
                || atmosphere == AtmospherePreset.NEBULA_RIFT
                || rng.nextFloat() < 0.35f;
        int auroraColor = biolumColor;
        int portalColor = blendRgb(biolumColor, floraSecondaryColor, 0.30f);

        String planetName = PLANET_PREFIXES[rng.nextInt(PLANET_PREFIXES.length)]
                + "-" + (1 + rng.nextInt(9))
                + " " + PLANET_SUFFIXES[rng.nextInt(PLANET_SUFFIXES.length)];

        // 3. Select 4 Ecologically Compatible Biomes
        List<AlienBiomeType> selectedBiomes = selectCohesiveBiomes(rng, tectonic, baseTemp, baseMoisture);

        // 4. Evolve 4 Dimension-Specific Flora Species
        List<FloraSpeciesSpec> floraSpecies = evolveFlora(rng, selectedBiomes, star, gravity,
                floraPrimaryColor, floraSecondaryColor, biolumColor, soilColor);

        // 5. Evolve a Cohesive 8-Species Trophic Web!
        // Indices:
        // 0: Small Fleet Herbivore (Primary Consumer)
        // 1: Megafauna Browser Herbivore (Primary Consumer)
        // 2: Pack / Ambush Meso-Predator (Hunts 0, 3, 5)
        // 3: Commensal Herd Symbiont (Escorts 1, cleans Parasite 5 off hosts!)
        // 4: Apex Predator (Hunts 0, 1, 2)
        // 5: Ectoparasite (Latches onto 0, 1, 2, 4)
        // 6: Surface Decomposer (Digests detritus -> regrows alien turf/flora)
        // 7: Gliding / Secondary Commensal or Second Decomposer (Bioluminescent niche specialist)
        List<AlienSpeciesGenome> faunaSpecies = evolveFaunaWeb(
                rng, selectedBiomes, star, gravity, baseTemp,
                turfColor, floraPrimaryColor, floraSecondaryColor, stoneColor, biolumColor
        );

        return new AlienDimensionProfile(
                dimId,
                title,
                hex,
                planetName,
                masterSeed,
                star,
                tectonic,
                atmosphere,
                weather,
                gravity,
                baseTemp,
                baseMoisture,
                seaLevel,
                dayLengthScale,
                skyZenithColor,
                skyHorizonColor,
                fogColor,
                cloudColor,
                starColor,
                primarySunColor,
                primarySunSize,
                hasBinaryStar,
                secondarySunColor,
                secondarySunSize,
                hasRingedGiant,
                gasGiantColor,
                ringColor,
                ringTilt,
                hasAurora,
                auroraColor,
                stoneColor,
                deepStoneColor,
                soilColor,
                turfColor,
                sandColor,
                floraPrimaryColor,
                floraSecondaryColor,
                biolumColor,
                crystalColor,
                waterColor,
                portalColor,
                selectedBiomes,
                floraSpecies,
                faunaSpecies
        );
    }

    private static List<AlienBiomeType> selectCohesiveBiomes(SplittableRandom rng, TectonicPreset tectonic, float temp, float moisture) {
        List<AlienBiomeType> all = new ArrayList<>(List.of(AlienBiomeType.values()));
        // Score each biome by ecological compatibility with planet climate & tectonics
        all.sort(Comparator.comparingDouble(b -> {
            double dist = Math.abs(b.idealTemp - temp) * 1.1 + Math.abs(b.idealMoisture - moisture) * 1.3;
            if (tectonic == TectonicPreset.FLOATING_AEROLITHS && b == AlienBiomeType.FLOATING_AEROLITHS) dist -= 0.7;
            if (tectonic == TectonicPreset.FUNGAL_BASINS && (b == AlienBiomeType.MYCELIAL_HOLLOW || b == AlienBiomeType.SPORE_FEN)) dist -= 0.6;
            if (tectonic == TectonicPreset.ARCHIPELAGO_ATOLLS && (b == AlienBiomeType.TIDAL_CORAL_SHELF || b == AlienBiomeType.ABYSSAL_BASIN)) dist -= 0.6;
            if (tectonic == TectonicPreset.SHATTERED_MESAS && (b == AlienBiomeType.OCHRE_BADLANDS || b == AlienBiomeType.CRYSTALLINE_ESCARPMENT)) dist -= 0.6;
            return dist + rng.nextDouble(-0.22, 0.22);
        }));
        List<AlienBiomeType> chosen = new ArrayList<>(4);
        for (int i = 0; i < 4 && i < all.size(); i++) {
            chosen.add(all.get(i));
        }
        return List.copyOf(chosen);
    }

    private static List<FloraSpeciesSpec> evolveFlora(
            SplittableRandom rng,
            List<AlienBiomeType> biomes,
            StarClass star,
            float gravity,
            int floraPrimary,
            int floraSecondary,
            int biolum,
            int soilColor
    ) {
        List<FloraSpeciesSpec> list = new ArrayList<>(4);
        // Gravity affects max flora height: low-G worlds grow towering slender flora!
        float gravHeightFactor = 1.0f / Math.max(0.55f, gravity);

        for (int i = 0; i < biomes.size(); i++) {
            AlienBiomeType biome = biomes.get(i);
            FloraArchetype arch = switch (biome) {
                case BIOLUMINESCENT_CANOPY -> rng.nextBoolean() ? FloraArchetype.CANOPY_UMBRELLA : FloraArchetype.TENDRIL_WILLOW;
                case SPORE_FEN, MYCELIAL_HOLLOW -> FloraArchetype.MYCELIAL_TOWER;
                case TWILIGHT_MANGROVE, TIDAL_CORAL_SHELF -> FloraArchetype.BULBOUS_MANGROVE;
                case CRYSTALLINE_ESCARPMENT, OCHRE_BADLANDS, SALT_FLATS -> FloraArchetype.CRYSTAL_CORAL_FAN;
                case GEOTHERMAL_VENTS -> FloraArchetype.GEOTHERMAL_TUBE_COLONY;
                case FLOATING_AEROLITHS -> rng.nextBoolean() ? FloraArchetype.TENDRIL_WILLOW : FloraArchetype.SPIRAL_SPIRE;
                default -> rng.nextBoolean() ? FloraArchetype.SPIRAL_SPIRE : FloraArchetype.CANOPY_UMBRELLA;
            };

            int minH = Math.max(4, Math.round(rng.nextInt(5, 8) * gravHeightFactor));
            int maxH = Math.min(20, Math.max(minH + 3, Math.round(rng.nextInt(9, 15) * gravHeightFactor)));
            int radius = switch (arch) {
                case CANOPY_UMBRELLA, TENDRIL_WILLOW -> rng.nextInt(3, 6);
                case MYCELIAL_TOWER, BULBOUS_MANGROVE -> rng.nextInt(2, 5);
                default -> rng.nextInt(1, 4);
            };

            int stemCol = blendRgb(soilColor, floraSecondary, range(rng, 0.25f, 0.55f));
            int canCol = (i % 2 == 0) ? floraPrimary : floraSecondary;
            int bulbCol = shiftColor(biolum, rng, 0.08f);
            boolean tendrils = arch == FloraArchetype.TENDRIL_WILLOW || arch == FloraArchetype.CANOPY_UMBRELLA || rng.nextFloat() < 0.35f;
            boolean bulbs = star.favorsBioluminescence || arch == FloraArchetype.CANOPY_UMBRELLA || rng.nextFloat() < 0.55f;

            String sci = FLORA_ROOTS[rng.nextInt(FLORA_ROOTS.length)] + FLORA_ENDINGS[rng.nextInt(FLORA_ENDINGS.length)]
                    + " " + SPECIES_EPITHETS[rng.nextInt(SPECIES_EPITHETS.length)];
            String com = biome.displayName.split(" ")[0] + " " + arch.displayName;

            list.add(new FloraSpeciesSpec(sci, com, arch, minH, maxH, radius, stemCol, canCol, bulbCol, tendrils, bulbs, i));
        }
        return List.copyOf(list);
    }

    private static List<AlienSpeciesGenome> evolveFaunaWeb(
            SplittableRandom rng,
            List<AlienBiomeType> biomes,
            StarClass star,
            float gravity,
            float temp,
            int turfColor,
            int floraPrimary,
            int floraSecondary,
            int stoneColor,
            int biolumColor
    ) {
        List<AlienSpeciesGenome> web = new ArrayList<>(8);
        Set<String> usedNames = new HashSet<>();

        // 0: Small/Medium Fleet Herbivore
        web.add(buildSpecies(rng, 0, TrophicRole.HERBIVORE, false, biomes, star, gravity, temp,
                turfColor, floraPrimary, floraSecondary, stoneColor, biolumColor, -1, usedNames));
        // 1: Megafauna Herbivore (Primary keystone grazer)
        web.add(buildSpecies(rng, 1, TrophicRole.HERBIVORE, true, biomes, star, gravity, temp,
                turfColor, floraPrimary, floraSecondary, stoneColor, biolumColor, -1, usedNames));
        // 2: Meso-Predator (Agile pack/ambush hunter)
        web.add(buildSpecies(rng, 2, TrophicRole.MESOPREDATOR, false, biomes, star, gravity, temp,
                turfColor, floraPrimary, floraSecondary, stoneColor, biolumColor, -1, usedNames));
        // 3: Commensal Symbiont (Escorts Megafauna #1 & cleans parasites!)
        web.add(buildSpecies(rng, 3, TrophicRole.COMMENSAL, false, biomes, star, gravity, temp,
                turfColor, floraPrimary, floraSecondary, stoneColor, biolumColor, 1, usedNames));
        // 4: Apex Predator (Top of the food web)
        web.add(buildSpecies(rng, 4, TrophicRole.APEX_PREDATOR, true, biomes, star, gravity, temp,
                turfColor, floraPrimary, floraSecondary, stoneColor, biolumColor, -1, usedNames));
        // 5: Ectoparasite (Latches onto larger herbivores/predators)
        web.add(buildSpecies(rng, 5, TrophicRole.PARASITE, false, biomes, star, gravity, temp,
                turfColor, floraPrimary, floraSecondary, stoneColor, biolumColor, 1, usedNames));
        // 6: Surface Decomposer (Armored detritivore cycling organic matter)
        web.add(buildSpecies(rng, 6, TrophicRole.DECOMPOSER, false, biomes, star, gravity, temp,
                turfColor, floraPrimary, floraSecondary, stoneColor, biolumColor, -1, usedNames));
        // 7: Second Niche Specialist (Aerial/Canopy Commensal or Nocturnal Decomposer)
        TrophicRole slot7Role = rng.nextBoolean() ? TrophicRole.COMMENSAL : TrophicRole.DECOMPOSER;
        web.add(buildSpecies(rng, 7, slot7Role, false, biomes, star, gravity, temp,
                turfColor, floraPrimary, floraSecondary, stoneColor, biolumColor,
                slot7Role == TrophicRole.COMMENSAL ? 0 : -1, usedNames));

        return List.copyOf(web);
    }

    private static AlienSpeciesGenome buildSpecies(
            SplittableRandom rng,
            int index,
            TrophicRole role,
            boolean megaVariant,
            List<AlienBiomeType> biomes,
            StarClass star,
            float gravity,
            float temp,
            int turfColor,
            int floraPrimary,
            int floraSecondary,
            int stoneColor,
            int biolumColor,
            int hostSpeciesIndex,
            Set<String> usedNames
    ) {
        long genomeSeed = rng.nextLong();
        SplittableRandom r = new SplittableRandom(genomeSeed);

        int prefBiome = index % Math.max(1, biomes.size());
        AlienBiomeType primaryBiome = biomes.isEmpty() ? AlienBiomeType.VERDANT_STEPPE : biomes.get(prefBiome);

        // Gravity adaptation: low gravity yields taller/longer limbs & gliders; high gravity yields stocky hexapods/quadrupeds
        float gravLimbFactor = clamp(1.0f / (float) Math.pow(gravity, 0.55), 0.68f, 1.42f);
        float gravThicknessFactor = clamp((float) Math.pow(gravity, 0.45), 0.75f, 1.38f);

        // 1. F2: Biome- & role-driven Phylum taxonomy
        Phylum phylum = pickPhylum(r, role, megaVariant, primaryBiome);

        // 2. F3: Role-, size-, and phylum-driven Demeanor psychology
        Demeanor demeanor = pickDemeanor(r, role, megaVariant, phylum);

        // 3. Multi-modal TamingMethod (untameable parasites & mostly-untameable apex predators)
        TamingMethod tamingMethod = pickTamingMethod(r, role, phylum, demeanor);

        // 4. Anatomical coupling: Phylum + TrophicRole + Gravity -> BodyPlan, JawType, Appendages
        BodyPlan bodyPlan = switch (phylum) {
            case INSECT -> switch (role) {
                case COMMENSAL -> r.nextFloat() < 0.75f ? BodyPlan.AERIAL_GLIDER : BodyPlan.HEXAPOD_STALKER;
                case PARASITE, DECOMPOSER -> r.nextBoolean() ? BodyPlan.HEXAPOD_STALKER : BodyPlan.SERPENTINE_CRAWLER;
                default -> (gravity < 0.80f && !megaVariant && r.nextFloat() < 0.35f)
                        ? BodyPlan.AERIAL_GLIDER : BodyPlan.HEXAPOD_STALKER;
            };
            case BIRD -> (role == TrophicRole.APEX_PREDATOR || megaVariant)
                    ? BodyPlan.BIPED_STRIDER
                    : (r.nextFloat() < 0.65f ? BodyPlan.AERIAL_GLIDER : BodyPlan.BIPED_STRIDER);
            case AMPHIBIAN -> switch (role) {
                case HERBIVORE -> megaVariant ? BodyPlan.STOUT_GRAZER : BodyPlan.QUADRUPED;
                case PARASITE -> BodyPlan.SERPENTINE_CRAWLER;
                default -> r.nextFloat() < 0.35f ? BodyPlan.SERPENTINE_CRAWLER : BodyPlan.QUADRUPED;
            };
            case MAMMAL -> switch (role) {
                case HERBIVORE -> megaVariant ? BodyPlan.STOUT_GRAZER : (r.nextFloat() < 0.25f ? BodyPlan.BIPED_STRIDER : BodyPlan.QUADRUPED);
                case COMMENSAL -> r.nextFloat() < 0.45f ? BodyPlan.BIPED_STRIDER : BodyPlan.QUADRUPED;
                default -> r.nextFloat() < 0.30f ? BodyPlan.BIPED_STRIDER : BodyPlan.QUADRUPED;
            };
            case REPTILE -> switch (role) {
                case HERBIVORE -> megaVariant ? BodyPlan.STOUT_GRAZER : BodyPlan.QUADRUPED;
                case APEX_PREDATOR, MESOPREDATOR -> r.nextBoolean() ? BodyPlan.BIPED_STRIDER : BodyPlan.QUADRUPED;
                case DECOMPOSER -> r.nextBoolean() ? BodyPlan.STOUT_GRAZER : BodyPlan.SERPENTINE_CRAWLER;
                default -> BodyPlan.QUADRUPED;
            };
            case AQUATIC -> switch (role) {
                case COMMENSAL -> r.nextBoolean() ? BodyPlan.AERIAL_GLIDER : BodyPlan.SERPENTINE_CRAWLER;
                case HERBIVORE -> megaVariant ? BodyPlan.STOUT_GRAZER : BodyPlan.QUADRUPED;
                default -> r.nextFloat() < 0.55f ? BodyPlan.SERPENTINE_CRAWLER : BodyPlan.QUADRUPED;
            };
        };

        JawType jaw = switch (phylum) {
            case INSECT -> switch (role) {
                case PARASITE -> JawType.SIPHON_PROBOSCIS;
                case MESOPREDATOR, APEX_PREDATOR -> JawType.PREDATOR_MANDIBLES;
                default -> r.nextBoolean() ? JawType.FILTER_SNOUT : JawType.PREDATOR_MANDIBLES;
            };
            case BIRD -> JawType.GRAZING_BEAK;
            case MAMMAL -> switch (role) {
                case APEX_PREDATOR, MESOPREDATOR -> JawType.CRUSHING_MAW;
                default -> JawType.FILTER_SNOUT; // Mammals never spawn with grazing beaks
            };
            case AMPHIBIAN -> (role == TrophicRole.APEX_PREDATOR || role == TrophicRole.MESOPREDATOR)
                    ? JawType.CRUSHING_MAW : JawType.FILTER_SNOUT;
            case REPTILE -> switch (role) {
                case APEX_PREDATOR, MESOPREDATOR -> JawType.CRUSHING_MAW;
                case HERBIVORE -> r.nextBoolean() ? JawType.GRAZING_BEAK : JawType.FILTER_SNOUT;
                default -> JawType.FILTER_SNOUT;
            };
            case AQUATIC -> switch (role) {
                case PARASITE -> JawType.SIPHON_PROBOSCIS;
                case APEX_PREDATOR -> JawType.CRUSHING_MAW;
                case COMMENSAL -> r.nextBoolean() ? JawType.GRAZING_BEAK : JawType.FILTER_SNOUT;
                default -> JawType.FILTER_SNOUT;
            };
        };

        HeadAppendage headApp = switch (phylum) {
            case INSECT -> pick(r, HeadAppendage.ANTENNAE, HeadAppendage.ANTENNAE, HeadAppendage.EYE_STALKS, HeadAppendage.NONE);
            case BIRD -> pick(r, HeadAppendage.DORSAL_CREST, HeadAppendage.DORSAL_CREST, HeadAppendage.NONE);
            case MAMMAL -> pick(r, HeadAppendage.HORNS, HeadAppendage.NONE, HeadAppendage.DORSAL_CREST);
            case AMPHIBIAN -> pick(r, HeadAppendage.SENSORY_FRILL, HeadAppendage.EYE_STALKS, HeadAppendage.NONE);
            case REPTILE -> pick(r, HeadAppendage.HORNS, HeadAppendage.DORSAL_CREST, HeadAppendage.SENSORY_FRILL, HeadAppendage.NONE);
            case AQUATIC -> pick(r, HeadAppendage.SENSORY_FRILL, HeadAppendage.ANTENNAE, HeadAppendage.EYE_STALKS, HeadAppendage.NONE);
        };
        if (demeanor == Demeanor.SMART && headApp == HeadAppendage.NONE) {
            headApp = (phylum == Phylum.INSECT) ? HeadAppendage.ANTENNAE : HeadAppendage.DORSAL_CREST;
        }

        int legCount = switch (bodyPlan) {
            case QUADRUPED, STOUT_GRAZER -> 4;
            case BIPED_STRIDER, AERIAL_GLIDER -> 2;
            case HEXAPOD_STALKER -> 6;
            case SERPENTINE_CRAWLER -> (phylum == Phylum.AMPHIBIAN || phylum == Phylum.REPTILE) && r.nextBoolean() ? 4 : 0;
        };

        ArmType armType = switch (bodyPlan) {
            case AERIAL_GLIDER -> ArmType.WING_MEMBRANES;
            case BIPED_STRIDER -> switch (role) {
                case APEX_PREDATOR, MESOPREDATOR -> ArmType.RAPTOR_SCYTHES;
                case DECOMPOSER -> ArmType.DIGGING_SPADES;
                default -> ArmType.GRASPING_CLAWS;
            };
            case HEXAPOD_STALKER -> (role == TrophicRole.MESOPREDATOR || role == TrophicRole.APEX_PREDATOR)
                    ? ArmType.RAPTOR_SCYTHES : (role == TrophicRole.DECOMPOSER ? ArmType.DIGGING_SPADES : ArmType.NONE);
            case QUADRUPED -> (role == TrophicRole.DECOMPOSER && r.nextBoolean()) ? ArmType.DIGGING_SPADES : ArmType.NONE;
            default -> ArmType.NONE;
        };

        TailType tailType = switch (phylum) {
            case AQUATIC -> pick(r, TailType.FIN_RUDDER, TailType.FIN_RUDDER, TailType.PLUME_DISPLAY);
            case BIRD -> pick(r, TailType.PLUME_DISPLAY, TailType.FIN_RUDDER, TailType.BALANCING_WHIP);
            case INSECT -> switch (role) {
                case MESOPREDATOR, APEX_PREDATOR, PARASITE -> pick(r, TailType.STINGER_BARB, TailType.BALANCING_WHIP);
                default -> pick(r, TailType.NONE, TailType.BALANCING_WHIP);
            };
            default -> switch (role) {
                case HERBIVORE -> megaVariant ? pick(r, TailType.CLUB_TAIL, TailType.BALANCING_WHIP) : pick(r, TailType.PLUME_DISPLAY, TailType.BALANCING_WHIP);
                case MESOPREDATOR -> pick(r, TailType.BALANCING_WHIP, TailType.STINGER_BARB);
                case APEX_PREDATOR -> pick(r, TailType.CLUB_TAIL, TailType.STINGER_BARB, TailType.BALANCING_WHIP);
                case COMMENSAL -> pick(r, TailType.PLUME_DISPLAY, TailType.BALANCING_WHIP);
                case PARASITE -> pick(r, TailType.STINGER_BARB, TailType.NONE);
                case DECOMPOSER -> pick(r, TailType.NONE, TailType.CLUB_TAIL, TailType.BALANCING_WHIP);
            };
        };

        DorsalFeature dorsal = switch (phylum) {
            case REPTILE -> megaVariant
                    ? pick(r, DorsalFeature.ARMOR_PLATES, DorsalFeature.THERMAL_SAIL)
                    : pick(r, DorsalFeature.SPINE_RIDGE, DorsalFeature.THERMAL_SAIL, DorsalFeature.ARMOR_PLATES);
            case AQUATIC -> pick(r, DorsalFeature.THERMAL_SAIL, DorsalFeature.BIOLUM_BULBS, DorsalFeature.NONE);
            case AMPHIBIAN -> pick(r, DorsalFeature.SPORE_SACS, DorsalFeature.BIOLUM_BULBS, DorsalFeature.NONE);
            case INSECT -> pick(r, DorsalFeature.ARMOR_PLATES, DorsalFeature.SPORE_SACS, DorsalFeature.NONE);
            case BIRD -> pick(r, DorsalFeature.NONE, DorsalFeature.BIOLUM_BULBS);
            case MAMMAL -> megaVariant ? pick(r, DorsalFeature.ARMOR_PLATES, DorsalFeature.SPINE_RIDGE, DorsalFeature.NONE)
                    : pick(r, DorsalFeature.NONE, DorsalFeature.SPINE_RIDGE);
        };
        if (temp > 0.75f && r.nextFloat() < 0.35f && dorsal == DorsalFeature.NONE) {
            dorsal = DorsalFeature.THERMAL_SAIL; // Heat dissipation adaptation on hot worlds!
        }

        // Overall scale driven by ecological niche
        float overallScale = switch (role) {
            case HERBIVORE -> megaVariant ? range(r, 1.35f, 1.85f) : range(r, 0.72f, 1.08f);
            case MESOPREDATOR -> range(r, 0.85f, 1.22f);
            case APEX_PREDATOR -> range(r, 1.30f, 1.75f);
            case COMMENSAL -> range(r, 0.52f, 0.78f);
            case PARASITE -> range(r, 0.38f, 0.54f);
            case DECOMPOSER -> range(r, 0.58f, 0.95f);
        };

        // 5. F1 & F3: Demeanor-calibrated proportions + 70/30 mass budget + aspect-locked head (<= 1.30f)
        float torsoLength = bodyPlan == BodyPlan.SERPENTINE_CRAWLER ? range(r, 1.40f, 1.88f)
                : switch (demeanor) {
            case CUTE -> range(r, 0.80f, 1.08f);
            case SCARY -> range(r, 1.05f, 1.48f);
            case SIMPLE_MINDED -> range(r, 1.08f, 1.45f);
            default -> range(r, 0.88f, 1.35f);
        };
        float torsoWidth = bodyPlan == BodyPlan.STOUT_GRAZER ? range(r, 1.25f, 1.62f)
                : switch (demeanor) {
            case SIMPLE_MINDED -> range(r, 1.12f, 1.50f);
            case SCARY -> range(r, 0.80f, 1.10f);
            default -> range(r, 0.82f, 1.26f);
        };
        float torsoHeight = bodyPlan == BodyPlan.STOUT_GRAZER ? range(r, 1.16f, 1.52f)
                : switch (demeanor) {
            case SIMPLE_MINDED -> range(r, 1.08f, 1.44f);
            case CUTE -> range(r, 0.88f, 1.18f);
            default -> range(r, 0.78f, 1.22f);
        };
        float neckLength = switch (demeanor) {
            case CUTE -> range(r, 0.28f, 0.56f);
            case SMART -> range(r, 0.78f, 1.30f) * gravLimbFactor;
            default -> (role == TrophicRole.HERBIVORE && bodyPlan != BodyPlan.SERPENTINE_CRAWLER)
                    ? range(r, 0.72f, 1.45f) * gravLimbFactor
                    : range(r, 0.35f, 0.92f);
        };
        neckLength = clamp(neckLength, 0.25f, 1.65f);

        float headWidth;
        float headHeight;
        float headLength;
        float snoutLength;
        int eyeCount;
        switch (demeanor) {
            case CUTE -> {
                headWidth = range(r, 1.05f, 1.22f);
                headHeight = range(r, 1.05f, 1.20f);
                headLength = range(r, 1.00f, 1.16f);
                snoutLength = range(r, 0.22f, 0.44f);
                eyeCount = 2; // Kindchenschema: always clear paired eyes
            }
            case SCARY -> {
                headWidth = range(r, 0.92f, 1.10f);
                headHeight = range(r, 0.90f, 1.10f);
                headLength = range(r, 1.04f, 1.22f);
                snoutLength = jaw == JawType.SIPHON_PROBOSCIS ? range(r, 1.00f, 1.38f) : range(r, 0.82f, 1.28f);
                eyeCount = (phylum == Phylum.INSECT || role == TrophicRole.PARASITE)
                        ? (r.nextBoolean() ? 4 : 6) : (r.nextFloat() < 0.25f ? 4 : 2);
            }
            case FUGLY -> {
                headWidth = range(r, 1.02f, 1.18f);
                headHeight = range(r, 0.86f, 0.98f);
                headLength = range(r, 0.90f, 1.10f);
                snoutLength = range(r, 0.78f, 1.24f);
                eyeCount = (phylum == Phylum.INSECT) ? 4 : (r.nextFloat() < 0.45f ? 4 : 2);
            }
            case SIMPLE_MINDED -> {
                headWidth = range(r, 0.96f, 1.12f);
                headHeight = range(r, 0.84f, 0.96f);
                headLength = range(r, 0.90f, 1.08f);
                snoutLength = range(r, 0.50f, 0.86f);
                eyeCount = 2;
            }
            case SMART -> {
                headWidth = range(r, 0.94f, 1.08f);
                headHeight = range(r, 1.04f, 1.20f);
                headLength = range(r, 0.96f, 1.14f);
                snoutLength = range(r, 0.48f, 0.88f);
                eyeCount = (phylum == Phylum.INSECT && r.nextFloat() < 0.35f) ? 4 : 2;
            }
            default -> {
                headWidth = 1.0f; headHeight = 1.0f; headLength = 1.0f; snoutLength = 0.6f; eyeCount = 2;
            }
        }

        // Aspect-lock head dimensions to <= 1.28f (strictly <= 1.30f) to eliminate mixel stretching
        float minHeadDim = Math.min(headWidth, Math.min(headHeight, headLength));
        float maxHeadCap = minHeadDim * 1.28f;
        headWidth = Math.min(headWidth, maxHeadCap);
        headHeight = Math.min(headHeight, maxHeadCap);
        headLength = Math.min(headLength, maxHeadCap);

        float legLength = legCount == 0 ? 0.0f : clamp(range(r, 0.68f, 1.42f) * gravLimbFactor, 0.48f, 1.80f);
        float legThickness = legCount == 0 ? 0.0f : clamp(range(r, 0.68f, 1.25f) * gravThicknessFactor, 0.52f, 1.52f);
        float armLength = armType == ArmType.NONE ? 0.0f
                : (armType == ArmType.WING_MEMBRANES ? range(r, 1.15f, 1.65f) : range(r, 0.70f, 1.25f));
        float armThickness = armType == ArmType.NONE ? 0.0f : range(r, 0.55f, 1.12f);
        float tailLength = tailType == TailType.NONE ? 0.0f : range(r, 0.72f, 1.75f);
        float tailThickness = tailType == TailType.NONE ? 0.0f
                : (tailType == TailType.CLUB_TAIL ? range(r, 0.92f, 1.38f) : range(r, 0.45f, 1.00f));

        // Enforce F1 70/30 mass budget: primaryVol / (primaryVol + focalVol) >= 0.60f
        float primaryVol = (torsoLength * torsoWidth * torsoHeight)
                + (headWidth * headHeight * headLength)
                + (legCount * 0.18f * Math.max(0.4f, legLength) * Math.max(0.4f, legThickness));
        float focalVol = (snoutLength * 0.35f)
                + (tailLength * Math.max(0.3f, tailThickness) * 0.25f)
                + (armLength * Math.max(0.3f, armThickness) * 0.25f);
        if (primaryVol / Math.max(0.01f, primaryVol + focalVol) < 0.61f && focalVol > 0.01f) {
            float maxFocal = primaryVol * (0.38f / 0.62f);
            float scaleDown = clamp(maxFocal / focalVol, 0.45f, 1.0f);
            snoutLength = Math.max(0.22f, snoutLength * scaleDown);
            if (tailLength > 0.0f) tailLength = Math.max(0.35f, tailLength * scaleDown);
            if (armLength > 0.0f) armLength = Math.max(0.35f, armLength * scaleDown);
            // Re-check and subtly thicken torso if needed
            focalVol = (snoutLength * 0.35f)
                    + (tailLength * Math.max(0.3f, tailThickness) * 0.25f)
                    + (armLength * Math.max(0.3f, armThickness) * 0.25f);
            if (primaryVol / Math.max(0.01f, primaryVol + focalVol) < 0.605f) {
                torsoWidth *= 1.10f;
                torsoHeight *= 1.10f;
            }
        }

        // ------------------------------------------------------------------
        // Designer Coolors.co Palette & Biologically Grounded Per-Part Coloring
        // ------------------------------------------------------------------
        CoolorsPaletteRegistry.CoolorsPalette spPal = CoolorsPaletteRegistry.pickForSpecies(
                r,
                CoolorsPaletteRegistry.ALL.get(Math.floorMod((int) (genomeSeed ^ index), CoolorsPaletteRegistry.ALL.size())),
                role
        );
        int[] sw = spPal.sortedByLuminance(); // 0=deepest, 1=dark, 2=mid, 3=light, 4=highlight
        int vividSp = spPal.mostVivid();

        int primaryBody;
        int underbelly;
        int limbArm;
        int headAccent;
        int tailDorsal;
        int eyeGlow;
        SkinPattern pattern;

        if (role == TrophicRole.HERBIVORE) {
            // Cryptic camouflage blending home turf/flora with curated Coolors tones + pale countershading
            primaryBody = blendRgb(sw[2], blendRgb(turfColor, floraPrimary, 0.5f), 0.45f);
            underbelly = sw[4];
            limbArm = sw[1];
            headAccent = sw[3];
            tailDorsal = blendRgb(sw[3], vividSp, 0.35f);
            eyeGlow = brighten(vividSp, 0.18f);
            pattern = switch (phylum) {
                case AMPHIBIAN -> pick(r, SkinPattern.SPOTTED, SkinPattern.BANDED_RINGS, SkinPattern.COUNTERSHADED);
                case MAMMAL, BIRD -> pick(r, SkinPattern.COUNTERSHADED, SkinPattern.STRIPED, SkinPattern.SPOTTED);
                default -> pick(r, SkinPattern.COUNTERSHADED, SkinPattern.SPOTTED, SkinPattern.STRIPED);
            };
        } else if (role == TrophicRole.MESOPREDATOR || role == TrophicRole.APEX_PREDATOR) {
            // Bold predatory contrast: deep obsidian/slate hide + vivid Coolors crest/dorsal accents
            primaryBody = sw[1];
            underbelly = sw[3];
            limbArm = sw[0];
            headAccent = vividSp;
            tailDorsal = blendRgb(sw[2], vividSp, 0.50f);
            eyeGlow = brighten(vividSp, 0.25f);
            pattern = pick(r, SkinPattern.STRIPED, SkinPattern.MOTTLED_CARAPACE, SkinPattern.BANDED_RINGS);
        } else if (role == TrophicRole.COMMENSAL) {
            // Vibrant signaling colors from Coolors biolum/pastel palettes so hosts recognize allies
            primaryBody = sw[2];
            underbelly = sw[4];
            limbArm = sw[1];
            headAccent = vividSp;
            tailDorsal = sw[3];
            eyeGlow = brighten(vividSp, 0.22f);
            pattern = pick(r, SkinPattern.SPOTTED, SkinPattern.VEINED_BIOLUM, SkinPattern.COUNTERSHADED);
        } else if (role == TrophicRole.PARASITE) {
            // Aposematic crimson/violet warning coloration
            primaryBody = sw[1];
            underbelly = sw[0];
            limbArm = darken(sw[0], 0.25f);
            headAccent = vividSp;
            tailDorsal = sw[3];
            eyeGlow = 0xFFE84A;
            pattern = pick(r, SkinPattern.BANDED_RINGS, SkinPattern.SPOTTED);
        } else {
            // DECOMPOSER: rich mossy/chitinous Coolors earth tones + glowing fungal photophores
            primaryBody = blendRgb(sw[1], stoneColor, 0.35f);
            underbelly = sw[0];
            limbArm = darken(sw[0], 0.20f);
            headAccent = sw[3];
            tailDorsal = sw[2];
            eyeGlow = brighten(biolumColor, 0.15f);
            pattern = pick(r, SkinPattern.MOTTLED_CARAPACE, SkinPattern.VEINED_BIOLUM, SkinPattern.BANDED_RINGS);
        }

        float emissiveStrength = star.favorsBioluminescence
                ? range(r, 0.55f, 1.0f)
                : (role == TrophicRole.COMMENSAL || role == TrophicRole.DECOMPOSER ? range(r, 0.35f, 0.80f) : range(r, 0.15f, 0.55f));

        // Physiology balanced with size & trophic level
        float maxHealth = switch (role) {
            case HERBIVORE -> megaVariant ? range(r, 34f, 52f) : range(r, 14f, 22f);
            case MESOPREDATOR -> range(r, 20f, 30f);
            case APEX_PREDATOR -> range(r, 42f, 64f);
            case COMMENSAL -> range(r, 10f, 16f);
            case PARASITE -> range(r, 7f, 12f);
            case DECOMPOSER -> range(r, 18f, 32f); // Armored!
        };
        float moveSpeed = switch (role) {
            case HERBIVORE -> megaVariant ? range(r, 0.20f, 0.25f) : range(r, 0.28f, 0.35f);
            case MESOPREDATOR -> range(r, 0.31f, 0.38f);
            case APEX_PREDATOR -> range(r, 0.27f, 0.34f);
            case COMMENSAL -> range(r, 0.30f, 0.37f);
            case PARASITE -> range(r, 0.29f, 0.36f);
            case DECOMPOSER -> range(r, 0.19f, 0.25f);
        };
        float attackDamage = switch (role) {
            case HERBIVORE -> megaVariant ? range(r, 5f, 8f) : range(r, 2f, 3f);
            case MESOPREDATOR -> range(r, 5f, 8f);
            case APEX_PREDATOR -> range(r, 9f, 14f);
            case COMMENSAL -> range(r, 2f, 4f);
            case PARASITE -> range(r, 1.5f, 3f);
            case DECOMPOSER -> range(r, 2f, 4f);
        };

        boolean nocturnal = star == StarClass.RED_DWARF_M || star == StarClass.TIDAL_TWILIGHT || r.nextFloat() < 0.35f;

        String sciName;
        do {
            sciName = GENUS_ROOTS[r.nextInt(GENUS_ROOTS.length)] + GENUS_ENDINGS[r.nextInt(GENUS_ENDINGS.length)]
                    + " " + SPECIES_EPITHETS[r.nextInt(SPECIES_EPITHETS.length)];
        } while (!usedNames.add(sciName));

        String commonName = buildCommonName(r, role, megaVariant, bodyPlan, headApp, dorsal, phylum, demeanor);
        String ecoNote = buildEcoNote(role, megaVariant, bodyPlan, jaw, gravity, phylum, demeanor);

        return new AlienSpeciesGenome(
                index, genomeSeed, sciName, commonName, ecoNote,
                role, bodyPlan, jaw, headApp, armType, tailType, dorsal, pattern,
                phylum, demeanor, tamingMethod,
                overallScale, torsoLength, torsoWidth, torsoHeight, neckLength,
                headWidth, headHeight, headLength, snoutLength, eyeCount,
                legCount, legLength, legThickness, armLength, armThickness,
                tailLength, tailThickness,
                primaryBody, underbelly, limbArm, headAccent, tailDorsal, eyeGlow, emissiveStrength,
                maxHealth, moveSpeed, attackDamage, prefBiome, hostSpeciesIndex, nocturnal
        );
    }

    private static Phylum pickPhylum(SplittableRandom r, TrophicRole role, boolean megaVariant, AlienBiomeType biome) {
        if (role == TrophicRole.PARASITE) {
            return pick(r, Phylum.INSECT, Phylum.INSECT, Phylum.AMPHIBIAN, Phylum.AQUATIC);
        }
        if (role == TrophicRole.HERBIVORE && megaVariant) {
            return switch (biome) {
                case TIDAL_CORAL_SHELF, ABYSSAL_BASIN -> pick(r, Phylum.AQUATIC, Phylum.AMPHIBIAN, Phylum.REPTILE);
                case SPORE_FEN, TWILIGHT_MANGROVE -> pick(r, Phylum.AMPHIBIAN, Phylum.MAMMAL, Phylum.REPTILE);
                case OCHRE_BADLANDS, CRYSTALLINE_ESCARPMENT, GEOTHERMAL_VENTS, SALT_FLATS -> pick(r, Phylum.REPTILE, Phylum.MAMMAL);
                default -> pick(r, Phylum.MAMMAL, Phylum.REPTILE, Phylum.AMPHIBIAN);
            };
        }
        if (role == TrophicRole.COMMENSAL) {
            return switch (biome) {
                case TIDAL_CORAL_SHELF, ABYSSAL_BASIN -> pick(r, Phylum.AQUATIC, Phylum.AMPHIBIAN, Phylum.BIRD);
                default -> pick(r, Phylum.BIRD, Phylum.AMPHIBIAN, Phylum.MAMMAL, Phylum.INSECT);
            };
        }
        return switch (biome) {
            case TIDAL_CORAL_SHELF, ABYSSAL_BASIN -> pick(r, Phylum.AQUATIC, Phylum.AQUATIC, Phylum.AMPHIBIAN, Phylum.REPTILE);
            case SPORE_FEN, TWILIGHT_MANGROVE -> pick(r, Phylum.AMPHIBIAN, Phylum.AMPHIBIAN, Phylum.INSECT, Phylum.AQUATIC);
            case BIOLUMINESCENT_CANOPY, MYCELIAL_HOLLOW -> pick(r, Phylum.INSECT, Phylum.BIRD, Phylum.AMPHIBIAN, Phylum.MAMMAL);
            case VERDANT_STEPPE, FLOATING_AEROLITHS -> pick(r, Phylum.MAMMAL, Phylum.BIRD, Phylum.INSECT, Phylum.REPTILE);
            case OCHRE_BADLANDS, CRYSTALLINE_ESCARPMENT, GEOTHERMAL_VENTS, SALT_FLATS -> pick(r, Phylum.REPTILE, Phylum.REPTILE, Phylum.INSECT, Phylum.MAMMAL);
        };
    }

    private static Demeanor pickDemeanor(SplittableRandom r, TrophicRole role, boolean megaVariant, Phylum phylum) {
        return switch (role) {
            case HERBIVORE -> megaVariant
                    ? pick(r, Demeanor.SIMPLE_MINDED, Demeanor.CUTE, Demeanor.FUGLY, Demeanor.SMART)
                    : pick(r, Demeanor.CUTE, Demeanor.SMART, Demeanor.SIMPLE_MINDED, Demeanor.FUGLY);
            case APEX_PREDATOR -> pick(r, Demeanor.SCARY, Demeanor.SCARY, Demeanor.FUGLY, Demeanor.SMART);
            case MESOPREDATOR -> (phylum == Phylum.BIRD || phylum == Phylum.MAMMAL)
                    ? pick(r, Demeanor.SCARY, Demeanor.SMART, Demeanor.CUTE, Demeanor.FUGLY)
                    : pick(r, Demeanor.SCARY, Demeanor.FUGLY, Demeanor.SMART);
            case COMMENSAL -> pick(r, Demeanor.CUTE, Demeanor.CUTE, Demeanor.SMART, Demeanor.SIMPLE_MINDED);
            case PARASITE -> pick(r, Demeanor.FUGLY, Demeanor.SCARY);
            case DECOMPOSER -> pick(r, Demeanor.SIMPLE_MINDED, Demeanor.FUGLY, Demeanor.CUTE, Demeanor.SMART);
        };
    }

    private static TamingMethod pickTamingMethod(SplittableRandom r, TrophicRole role, Phylum phylum, Demeanor demeanor) {
        if (role == TrophicRole.PARASITE) {
            return TamingMethod.NONE_UNTAMEABLE;
        }
        if (role == TrophicRole.APEX_PREDATOR) {
            int roll = r.nextInt(20);
            if (roll < 13) return TamingMethod.NONE_UNTAMEABLE;
            return roll < 17 ? TamingMethod.RESCUE_HEAL : TamingMethod.FOOD_OFFERING;
        }
        if (role == TrophicRole.MESOPREDATOR && r.nextFloat() < 0.25f) {
            return TamingMethod.NONE_UNTAMEABLE;
        }
        if ((phylum == Phylum.AMPHIBIAN || phylum == Phylum.AQUATIC) && r.nextFloat() < 0.40f) {
            return TamingMethod.BATH_TRUST;
        }
        if (demeanor == Demeanor.SMART && r.nextFloat() < 0.45f) {
            return TamingMethod.PLAY_OR_MUSIC;
        }
        if (demeanor == Demeanor.CUTE && r.nextFloat() < 0.40f) {
            return r.nextBoolean() ? TamingMethod.GROOMING_BRUSH : TamingMethod.FOOD_OFFERING;
        }
        return pick(r,
                TamingMethod.FOOD_OFFERING,
                TamingMethod.GROOMING_BRUSH,
                TamingMethod.PLAY_OR_MUSIC,
                TamingMethod.BATH_TRUST,
                TamingMethod.RESCUE_HEAL);
    }

    private static String buildCommonName(SplittableRandom r, TrophicRole role, boolean mega, BodyPlan plan,
                                          HeadAppendage head, DorsalFeature dorsal, Phylum phylum, Demeanor demeanor) {
        String adj = switch (head) {
            case HORNS -> "Horned";
            case DORSAL_CREST -> "Crested";
            case ANTENNAE -> "Plumed";
            case SENSORY_FRILL -> "Frilled";
            case EYE_STALKS -> "Stalk-Eyed";
            case NONE -> switch (dorsal) {
                case ARMOR_PLATES -> "Plated";
                case THERMAL_SAIL -> "Sailback";
                case SPINE_RIDGE -> "Spined";
                case BIOLUM_BULBS -> "Luminous";
                case SPORE_SACS -> "Sporeback";
                case NONE -> switch (demeanor) {
                    case CUTE -> "Pygmy";
                    case SCARY -> "Fanged";
                    case FUGLY -> "Gnarled";
                    case SIMPLE_MINDED -> "Lumbering";
                    case SMART -> "Keen";
                };
            };
        };
        String noun = switch (role) {
            case HERBIVORE -> mega ? (phylum == Phylum.REPTILE ? "Titan Drake" : "Titan Grazer")
                    : switch (phylum) {
                case BIRD -> "Frond Jay";
                case AMPHIBIAN -> "Fen Hopper";
                case AQUATIC -> "Reef Glider";
                case INSECT -> "Leaf Crawler";
                default -> plan == BodyPlan.AERIAL_GLIDER ? "Frond Glider" : "Steppe Grazer";
            };
            case MESOPREDATOR -> switch (phylum) {
                case BIRD -> "Talon Shrike";
                case INSECT -> "Hex-Stalker";
                case REPTILE -> "Karst Raptor";
                case MAMMAL -> r.nextBoolean() ? "Primate Prowler" : "Lurk Hunter";
                default -> "Lurk Hunter";
            };
            case APEX_PREDATOR -> r.nextBoolean() ? "Apex Ravager" : "Sovereign Stalker";
            case COMMENSAL -> phylum == Phylum.BIRD ? "Canopy Chick" : (r.nextBoolean() ? "Herd Escort" : "Symbiont Cleaner");
            case PARASITE -> r.nextBoolean() ? "Siphon Tick" : "Latch Leech";
            case DECOMPOSER -> phylum == Phylum.AMPHIBIAN ? "Mire Toad" : (r.nextBoolean() ? "Detritus Sifter" : "Mycelial Scuttler");
        };
        return adj + " " + noun;
    }

    private static String buildEcoNote(TrophicRole role, boolean mega, BodyPlan plan, JawType jaw, float gravity, Phylum phylum, Demeanor demeanor) {
        String gravNote = gravity < 0.75f ? "elongated low-gravity frame" : (gravity > 1.2f ? "reinforced high-gravity musculature" : "balanced terrestrial build");
        String taxTag = phylum.displayName + " (" + demeanor.displayName + ")";
        return switch (role) {
            case HERBIVORE -> taxTag + " " + (mega ? "keystone megafauna" : "herding grazer") + " with " + gravNote + "; browses alien bulbs and fronds.";
            case MESOPREDATOR -> taxTag + " ambush hunter (" + plan.displayName + ") regulating herbivore populations; leaves detritus for decomposers.";
            case APEX_PREDATOR -> taxTag + " territorial apex predator equipped with " + jaw.displayName.toLowerCase(Locale.ROOT) + "; maintains trophic balance.";
            case COMMENSAL -> taxTag + " symbiont that follows larger hosts for protection while plucking ectoparasites and feeding on stirred spores.";
            case PARASITE -> taxTag + " ectoparasite latching onto larger fauna with its " + jaw.displayName.toLowerCase(Locale.ROOT) + " to siphon nutrients.";
            case DECOMPOSER -> taxTag + " detritivore cycling organic detritus and carrion, regenerating fertile alien turf and sprouting new flora.";
        };
    }

    private static StarClass pickStar(SplittableRandom rng) {
        StarClass[] vals = StarClass.values();
        return vals[rng.nextInt(vals.length)];
    }

    private static TectonicPreset pickTectonic(SplittableRandom rng, StarClass star) {
        if (star == StarClass.GAS_GIANT_MOON && rng.nextFloat() < 0.45f) {
            return rng.nextBoolean() ? TectonicPreset.TIDAL_CANYONS : TectonicPreset.ABYSSAL_TRENCHES;
        }
        TectonicPreset[] vals = TectonicPreset.values();
        return vals[rng.nextInt(vals.length)];
    }

    private static AtmospherePreset pickAtmosphere(SplittableRandom rng, StarClass star) {
        if (star == StarClass.TIDAL_TWILIGHT && rng.nextFloat() < 0.55f) return AtmospherePreset.ECLIPSE_DUSK;
        if (star == StarClass.BLUE_GIANT_B && rng.nextFloat() < 0.45f) return AtmospherePreset.VIOLET_AURORA;
        AtmospherePreset[] vals = AtmospherePreset.values();
        return vals[rng.nextInt(vals.length)];
    }

    private static WeatherType pickWeather(SplittableRandom rng, StarClass star, AtmospherePreset atmo) {
        if (atmo == AtmospherePreset.SPORE_MIST) return WeatherType.SPORE_DRIFT;
        if (atmo == AtmospherePreset.CRIMSON_DUST) return WeatherType.ASH_FALL;
        if (star.favorsBioluminescence && rng.nextFloat() < 0.5f) return WeatherType.BIOLUM_POLLEN;
        WeatherType[] vals = WeatherType.values();
        return vals[rng.nextInt(vals.length)];
    }

    @SafeVarargs
    private static <T> T pick(SplittableRandom r, T... options) {
        return options[r.nextInt(options.length)];
    }

    private static float range(SplittableRandom r, float min, float max) {
        return min + (float) r.nextDouble() * (max - min);
    }

    private static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private static float wrapHue(float h) {
        float w = h % 1.0f;
        return w < 0 ? w + 1.0f : w;
    }

    public static int hsbToRgb(float hue, float saturation, float brightness) {
        int r = 0, g = 0, b = 0;
        if (saturation == 0) {
            r = g = b = (int) (brightness * 255.0f + 0.5f);
        } else {
            float h = (hue - (float) Math.floor(hue)) * 6.0f;
            float f = h - (float) Math.floor(h);
            float p = brightness * (1.0f - saturation);
            float q = brightness * (1.0f - saturation * f);
            float t = brightness * (1.0f - (saturation * (1.0f - f)));
            switch ((int) h) {
                case 0 -> { r = (int) (brightness * 255.0f + 0.5f); g = (int) (t * 255.0f + 0.5f); b = (int) (p * 255.0f + 0.5f); }
                case 1 -> { r = (int) (q * 255.0f + 0.5f); g = (int) (brightness * 255.0f + 0.5f); b = (int) (p * 255.0f + 0.5f); }
                case 2 -> { r = (int) (p * 255.0f + 0.5f); g = (int) (brightness * 255.0f + 0.5f); b = (int) (t * 255.0f + 0.5f); }
                case 3 -> { r = (int) (p * 255.0f + 0.5f); g = (int) (q * 255.0f + 0.5f); b = (int) (brightness * 255.0f + 0.5f); }
                case 4 -> { r = (int) (t * 255.0f + 0.5f); g = (int) (p * 255.0f + 0.5f); b = (int) (brightness * 255.0f + 0.5f); }
                case 5 -> { r = (int) (brightness * 255.0f + 0.5f); g = (int) (p * 255.0f + 0.5f); b = (int) (q * 255.0f + 0.5f); }
            }
        }
        return ((r & 0xFF) << 16) | ((g & 0xFF) << 8) | (b & 0xFF);
    }

    public static int blendRgb(int c1, int c2, float t) {
        float inv = 1.0f - t;
        int r = (int) (((c1 >> 16) & 0xFF) * inv + ((c2 >> 16) & 0xFF) * t);
        int g = (int) (((c1 >> 8) & 0xFF) * inv + ((c2 >> 8) & 0xFF) * t);
        int b = (int) ((c1 & 0xFF) * inv + (c2 & 0xFF) * t);
        return ((r & 0xFF) << 16) | ((g & 0xFF) << 8) | (b & 0xFF);
    }

    public static int brighten(int rgb, float factor) {
        return blendRgb(rgb, 0xFFFFFF, clamp(factor, 0f, 1f));
    }

    public static int darken(int rgb, float factor) {
        return blendRgb(rgb, 0x0A0A10, clamp(factor, 0f, 1f));
    }

    public static int shiftColor(int rgb, SplittableRandom r, float amount) {
        int dr = (int) (range(r, -amount, amount) * 255);
        int dg = (int) (range(r, -amount, amount) * 255);
        int db = (int) (range(r, -amount, amount) * 255);
        int cr = Math.max(0, Math.min(255, ((rgb >> 16) & 0xFF) + dr));
        int cg = Math.max(0, Math.min(255, ((rgb >> 8) & 0xFF) + dg));
        int cb = Math.max(0, Math.min(255, (rgb & 0xFF) + db));
        return (cr << 16) | (cg << 8) | cb;
    }

    private static final double MAX_TERRAIN_LUMINANCE = 0.68;
    private static final float MAX_SKY_SATURATION = 0.48f;

    public record SynthesizedPalette(
            int deepStoneColor,
            int stoneColor,
            int soilColor,
            int floraPrimaryColor,
            int floraSecondaryColor,
            int turfColor,
            int sandColor,
            int biolumColor,
            int crystalColor,
            int waterColor,
            int skyZenithColor,
            int skyHorizonColor,
            int fogColor,
            int cloudColor,
            int starColor
    ) {}

    /**
     * Synthesizes a dimension's terrain, biosphere, fog, and sky colors from a 5-swatch palette
     * while guaranteeing that skyZenithColor and skyHorizonColor are strictly brighter in WCAG
     * relativeLuminance than all 11 non-sky colors and have hsvSaturation <= 0.48f (<= 0.50f).
     */
    public static SynthesizedPalette synthesizeDimensionPalette(CoolorsPaletteRegistry.CoolorsPalette planetPal) {
        int[] sorted = planetPal.sortedByLuminance();
        int vivid = planetPal.mostVivid();

        int deepStoneColor = capLuminance(darken(sorted[0], 0.18f), MAX_TERRAIN_LUMINANCE);
        int stoneColor = capLuminance(blendRgb(sorted[1], sorted[2], 0.25f), MAX_TERRAIN_LUMINANCE);
        int soilColor = capLuminance(blendRgb(sorted[0], sorted[1], 0.55f), MAX_TERRAIN_LUMINANCE);
        int floraPrimaryColor = capLuminance(sorted[2], MAX_TERRAIN_LUMINANCE);
        int floraSecondaryColor = capLuminance(sorted[3], MAX_TERRAIN_LUMINANCE);
        int turfColor = capLuminance(blendRgb(floraPrimaryColor, soilColor, 0.22f), MAX_TERRAIN_LUMINANCE);
        int sandColor = capLuminance(brighten(blendRgb(sorted[3], sorted[4], 0.45f), 0.10f), MAX_TERRAIN_LUMINANCE);
        int biolumColor = capLuminance(brighten(vivid, 0.20f), MAX_TERRAIN_LUMINANCE);
        int crystalColor = capLuminance(blendRgb(vivid, sorted[4], 0.35f), MAX_TERRAIN_LUMINANCE);
        int waterColor = capLuminance(blendRgb(sorted[1], vivid, 0.45f), MAX_TERRAIN_LUMINANCE);

        double maxTerrainLum = 0.0;
        int[] terrainColors = {
                deepStoneColor, stoneColor, soilColor, floraPrimaryColor, floraSecondaryColor,
                turfColor, sandColor, biolumColor, crystalColor, waterColor
        };
        for (int c : terrainColors) {
            maxTerrainLum = Math.max(maxTerrainLum, CoolorsPaletteRegistry.relativeLuminance(c));
        }

        int skyZenithColor = enforceSkyColor(
                brighten(blendRgb(sorted[2], sorted[4], 0.55f), 0.20f),
                maxTerrainLum + 0.04,
                MAX_SKY_SATURATION
        );
        double zenithLum = CoolorsPaletteRegistry.relativeLuminance(skyZenithColor);
        int skyHorizonColor = enforceSkyColor(
                brighten(blendRgb(sorted[3], sorted[4], 0.70f), 0.35f),
                Math.max(maxTerrainLum + 0.08, zenithLum + 0.02),
                MAX_SKY_SATURATION
        );
        double minSkyLum = Math.min(zenithLum, CoolorsPaletteRegistry.relativeLuminance(skyHorizonColor));
        int fogColor = capLuminance(
                blendRgb(skyHorizonColor, sorted[3], 0.35f),
                Math.max(0.0, Math.min(MAX_TERRAIN_LUMINANCE, minSkyLum - 0.03))
        );
        int cloudColor = capSaturation(blendRgb(sorted[4], 0xFFFFFF, 0.42f), MAX_SKY_SATURATION);
        int starColor = capSaturation(blendRgb(sorted[4], 0xFFFFFF, 0.60f), MAX_SKY_SATURATION);

        return new SynthesizedPalette(
                deepStoneColor, stoneColor, soilColor, floraPrimaryColor, floraSecondaryColor,
                turfColor, sandColor, biolumColor, crystalColor, waterColor,
                skyZenithColor, skyHorizonColor, fogColor, cloudColor, starColor
        );
    }

    private static int capLuminance(int rgb, double maxLum) {
        if (CoolorsPaletteRegistry.relativeLuminance(rgb) <= maxLum) {
            return rgb;
        }
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        double lo = 0.0;
        double hi = 1.0;
        int best = 0x000000;
        for (int i = 0; i < 24; i++) {
            double mid = (lo + hi) * 0.5;
            int nr = Math.max(0, Math.min(255, (int) Math.floor(r * mid)));
            int ng = Math.max(0, Math.min(255, (int) Math.floor(g * mid)));
            int nb = Math.max(0, Math.min(255, (int) Math.floor(b * mid)));
            int candidate = (nr << 16) | (ng << 8) | nb;
            if (CoolorsPaletteRegistry.relativeLuminance(candidate) <= maxLum) {
                best = candidate;
                lo = mid;
            } else {
                hi = mid;
            }
        }
        return best;
    }

    private static int capSaturation(int rgb, float maxSat) {
        if (CoolorsPaletteRegistry.hsvSaturation(rgb) <= maxSat) {
            return rgb;
        }
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        int mx = Math.max(r, Math.max(g, b));
        int mn = Math.min(r, Math.min(g, b));
        if (mx == 0 || mx == mn) {
            return rgb;
        }
        int newMin = (int) Math.ceil(mx * (1.0 - maxSat));
        newMin = Math.max(0, Math.min(mx, newMin));
        int span = mx - mn;
        int newSpan = mx - newMin;
        int nr = newMin + (int) Math.round(((r - mn) * (double) newSpan) / span);
        int ng = newMin + (int) Math.round(((g - mn) * (double) newSpan) / span);
        int nb = newMin + (int) Math.round(((b - mn) * (double) newSpan) / span);
        nr = Math.max(newMin, Math.min(mx, nr));
        ng = Math.max(newMin, Math.min(mx, ng));
        nb = Math.max(newMin, Math.min(mx, nb));
        return (nr << 16) | (ng << 8) | nb;
    }

    private static int enforceSkyColor(int rgb, double minLum, float maxSat) {
        int c = capSaturation(rgb, maxSat);
        int r = (c >> 16) & 0xFF;
        int g = (c >> 8) & 0xFF;
        int b = c & 0xFF;
        int mx = Math.max(r, Math.max(g, b));
        if (mx == 0) {
            c = 0xD0D8E8;
        } else if (mx < 255) {
            double scale = 255.0 / mx;
            r = Math.min(255, (int) Math.round(r * scale));
            g = Math.min(255, (int) Math.round(g * scale));
            b = Math.min(255, (int) Math.round(b * scale));
            c = capSaturation((r << 16) | (g << 8) | b, maxSat);
        }
        double targetLum = Math.min(1.0, minLum);
        if (CoolorsPaletteRegistry.relativeLuminance(c) >= targetLum) {
            return c;
        }
        float lo = 0.0f;
        float hi = 1.0f;
        int best = 0xFFFFFF;
        for (int i = 0; i < 28; i++) {
            float mid = (lo + hi) * 0.5f;
            int candidate = capSaturation(blendRgb(c, 0xFFFFFF, mid), maxSat);
            if (CoolorsPaletteRegistry.relativeLuminance(candidate) >= targetLum) {
                best = candidate;
                hi = mid;
            } else {
                lo = mid;
            }
        }
        return best;
    }

    private static byte[] sha256(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return md.digest(input.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    private static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}
