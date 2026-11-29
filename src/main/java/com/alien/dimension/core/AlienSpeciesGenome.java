package com.alien.dimension.core;

import net.minecraft.nbt.CompoundTag;

/**
 * Complete evolutionary genome for an alien fauna species.
 * Encodes trophic niche, anatomical part proportions (legs, arms, head, snout, torso, tail, dorsal organs),
 * and biologically motivated per-part color palette (camouflage, countershading, aposematism, bioluminescence).
 */
public record AlienSpeciesGenome(
        int speciesIndex,
        long genomeSeed,
        String scientificName,
        String commonName,
        String ecologicalNote,
        TrophicRole trophicRole,
        BodyPlan bodyPlan,
        JawType jawType,
        HeadAppendage headAppendage,
        ArmType armType,
        TailType tailType,
        DorsalFeature dorsalFeature,
        SkinPattern skinPattern,
        Phylum phylum,
        Demeanor demeanor,
        TamingMethod tamingMethod,

        // Anatomical proportions (independent part sizes)
        float overallScale,       // 0.35 .. 2.15
        float torsoLength,        // 0.6 .. 1.9
        float torsoWidth,         // 0.6 .. 1.7
        float torsoHeight,        // 0.6 .. 1.6
        float neckLength,         // 0.2 .. 1.8
        float headWidth,          // 0.6 .. 1.6
        float headHeight,         // 0.6 .. 1.5
        float headLength,         // 0.6 .. 1.7
        float snoutLength,        // 0.2 .. 1.6
        int eyeCount,             // 2, 4, or 6
        int legCount,             // 0, 2, 4, or 6
        float legLength,          // 0.4 .. 2.0
        float legThickness,       // 0.5 .. 1.6
        float armLength,          // 0.0 .. 1.8
        float armThickness,       // 0.4 .. 1.4
        float tailLength,         // 0.0 .. 2.2
        float tailThickness,      // 0.4 .. 1.5

        // Explicit per-part color palette (0xRRGGBB)
        int primaryBodyColor,     // Torso & base carapace/hide
        int underbellyColor,      // Countershaded belly & ventral neck
        int limbArmColor,         // Legs, arms, claws & wing membranes
        int headAccentColor,      // Head crest, horns, antennae, mandibles/snout
        int tailDorsalColor,      // Tail & dorsal sail/plates/spines
        int biolumEyeColor,       // Eyes, pattern markings & emissive organs
        float emissiveStrength,   // 0.0 .. 1.0 (glow intensity in dim worlds)

        // Physiological & ecological traits
        float maxHealth,
        float moveSpeed,
        float attackDamage,
        int preferredBiomeIndex,
        int hostSpeciesIndex,     // For COMMENSAL / PARASITE: preferred host species (-1 if any)
        boolean nocturnal
) {
    public enum TrophicRole {
        HERBIVORE("Primary Consumer (Herbivore)", 0x55DD77),
        MESOPREDATOR("Secondary Consumer (Meso-Predator)", 0xEEAA33),
        APEX_PREDATOR("Apex Predator", 0xEE4444),
        COMMENSAL("Commensal Symbiont", 0x55CCFF),
        PARASITE("Ectoparasite", 0xDD44CC),
        DECOMPOSER("Decomposer (Detritivore)", 0xAA9955);

        public final String displayName;
        public final int badgeColor;

        TrophicRole(String displayName, int badgeColor) {
            this.displayName = displayName;
            this.badgeColor = badgeColor;
        }
    }

    public enum BodyPlan {
        QUADRUPED("Quadruped"),
        BIPED_STRIDER("Bipedal Strider"),
        HEXAPOD_STALKER("Hexapod Stalker"),
        SERPENTINE_CRAWLER("Serpentine Crawler"),
        AERIAL_GLIDER("Aerial Glider"),
        STOUT_GRAZER("Armored Megafauna");

        public final String displayName;

        BodyPlan(String displayName) {
            this.displayName = displayName;
        }
    }

    public enum JawType {
        GRAZING_BEAK("Grazing Beak"),
        PREDATOR_MANDIBLES("Raptorial Mandibles"),
        SIPHON_PROBOSCIS("Siphon Proboscis"),
        FILTER_SNOUT("Detritus Sifter"),
        CRUSHING_MAW("Crushing Jaw");

        public final String displayName;

        JawType(String displayName) {
            this.displayName = displayName;
        }
    }

    public enum HeadAppendage {
        NONE("Smooth Cranium"),
        ANTENNAE("Sensory Antennae"),
        HORNS("Curved Horns"),
        DORSAL_CREST("Display Crest"),
        SENSORY_FRILL("Acoustic Frill"),
        EYE_STALKS("Ocular Stalks");

        public final String displayName;

        HeadAppendage(String displayName) {
            this.displayName = displayName;
        }
    }

    public enum ArmType {
        NONE("None"),
        GRASPING_CLAWS("Grasping Forelimbs"),
        RAPTOR_SCYTHES("Raptorial Scythes"),
        WING_MEMBRANES("Patagium Wings"),
        DIGGING_SPADES("Fossorial Spades");

        public final String displayName;

        ArmType(String displayName) {
            this.displayName = displayName;
        }
    }

    public enum TailType {
        NONE("Vestigial"),
        BALANCING_WHIP("Counterbalance Whip"),
        CLUB_TAIL("Armored Club"),
        FIN_RUDDER("Aerodynamic Rudder"),
        STINGER_BARB("Venomous Stinger"),
        PLUME_DISPLAY("Bioluminescent Plume");

        public final String displayName;

        TailType(String displayName) {
            this.displayName = displayName;
        }
    }

    public enum DorsalFeature {
        NONE("Smooth Dorsum"),
        ARMOR_PLATES("Osteoderm Plates"),
        THERMAL_SAIL("Thermoregulatory Sail"),
        SPINE_RIDGE("Defensive Spines"),
        SPORE_SACS("Symbiotic Spore Sacs"),
        BIOLUM_BULBS("Photophore Bulbs");

        public final String displayName;

        DorsalFeature(String displayName) {
            this.displayName = displayName;
        }
    }

    public enum SkinPattern {
        COUNTERSHADED("Countershaded"),
        STRIPED("Disruptive Stripes"),
        SPOTTED("Ocellated Spots"),
        MOTTLED_CARAPACE("Mottled Carapace"),
        BANDED_RINGS("Aposematic Bands"),
        VEINED_BIOLUM("Luminous Veining");

        public final String displayName;

        SkinPattern(String displayName) {
            this.displayName = displayName;
        }
    }

    public enum Phylum {
        AMPHIBIAN("Amphibian", "skin_amphibian", 0x4ECDC4),
        INSECT("Insect", "skin_chitin", 0xA3C940),
        MAMMAL("Mammal", "skin_fur", 0xE09F67),
        BIRD("Bird", "skin_fur", 0x70C1FF),
        REPTILE("Reptile", "skin_scales", 0x78C850),
        AQUATIC("Aquatic", "skin_amphibian", 0x3D9EFF);

        public final String displayName;
        public final String defaultMaterial;
        public final int badgeColor;

        Phylum(String displayName, String defaultMaterial, int badgeColor) {
            this.displayName = displayName;
            this.defaultMaterial = defaultMaterial;
            this.badgeColor = badgeColor;
        }
    }

    public enum Demeanor {
        CUTE("Cute", "Circle/Curve — Kindchenschema", 0xFF99CC),
        SCARY("Scary", "Triangle/Sharp — Predatory Edge", 0xFF5555),
        FUGLY("Fugly", "Asymmetric/Mismatched — Uncanny", 0xBBAA44),
        SIMPLE_MINDED("Simple-Minded", "Square/Block — Heavy Tank", 0x99BBAA),
        SMART("Smart", "Vertical/Crest — Alert & Upright", 0x66DDFF);

        public final String displayName;
        public final String shapeNote;
        public final int badgeColor;

        Demeanor(String displayName, String shapeNote, int badgeColor) {
            this.displayName = displayName;
            this.shapeNote = shapeNote;
            this.badgeColor = badgeColor;
        }
    }

    public enum TamingMethod {
        NONE_UNTAMEABLE("Untameable", "Refuses taming; responds with threat display.", 0xFF6666),
        FOOD_OFFERING("Food Offering", "Offer preferred alien bulbs, flora, or meat.", 0x88EE77),
        GROOMING_BRUSH("Grooming & Brushing", "Brush gently or clean ectoparasites to build trust.", 0x66DDFF),
        PLAY_OR_MUSIC("Play & Resonance", "Respond to music, note blocks, or scanner resonance.", 0xEEAA55),
        BATH_TRUST("Bathing Trust", "Bond while bathing in water or mineral dust.", 0x55BBFF),
        RESCUE_HEAL("Rescue & Healing", "Heal wounds or cure alien toxins/parasites.", 0xFF88CC);

        public final String displayName;
        public final String hint;
        public final int badgeColor;

        TamingMethod(String displayName, String hint, int badgeColor) {
            this.displayName = displayName;
            this.hint = hint;
            this.badgeColor = badgeColor;
        }
    }

    public enum MaterialPattern {
        CHITIN, SCALES, FUR, MEMBRANE, RIDGE, AMPHIBIAN
    }

    public boolean canGlide() {
        return bodyPlan == BodyPlan.AERIAL_GLIDER || armType == ArmType.WING_MEMBRANES;
    }

    public boolean isPredator() {
        return trophicRole == TrophicRole.MESOPREDATOR || trophicRole == TrophicRole.APEX_PREDATOR;
    }

    public static AlienSpeciesGenome createScavengerApe(int speciesIndex, long seed) {
        return new AlienSpeciesGenome(
                speciesIndex,
                seed,
                "Simia scrutator",
                "Scavenger Ape",
                "Intelligent tool-using tribal biped resembling the Rain World scavengers. Barters with dimension pearls and crystals, wears forged skull masks, and wields sharp spears.",
                TrophicRole.COMMENSAL,
                BodyPlan.BIPED_STRIDER,
                JawType.GRAZING_BEAK,
                HeadAppendage.HORNS,
                ArmType.GRASPING_CLAWS,
                TailType.PLUME_DISPLAY,
                DorsalFeature.SPINE_RIDGE,
                SkinPattern.COUNTERSHADED,
                Phylum.MAMMAL,
                Demeanor.SMART,
                TamingMethod.FOOD_OFFERING,
                1.0f,   // overallScale
                0.85f,  // torsoLength
                0.82f,  // torsoWidth
                1.05f,  // torsoHeight
                0.75f,  // neckLength
                0.90f,  // headWidth
                0.95f,  // headHeight
                0.90f,  // headLength
                0.65f,  // snoutLength
                2,      // eyeCount
                2,      // legCount (true biped)
                1.15f,  // legLength
                0.85f,  // legThickness
                1.30f,  // armLength (long arms)
                0.85f,  // armThickness
                0.35f,  // tailLength
                0.70f,  // tailThickness
                0x2A262E, // primaryBodyColor (charcoal)
                0x483E38, // underbellyColor (ash brown)
                0x221E24, // limbArmColor (dark limbs)
                0xE2DAC8, // headAccentColor (bone mask / horns)
                0xD8C8B4, // tailDorsalColor (spine quills)
                0x00F0FF, // biolumEyeColor (cyan eyes)
                0.85f,    // emissiveStrength
                32.0f,    // maxHealth
                0.32f,    // moveSpeed
                6.0f,     // attackDamage
                0,        // preferredBiomeIndex
                -1,       // hostSpeciesIndex
                false     // nocturnal
        );
    }

    /**
     * Aspect ratio across head width/height/length. Capped near <= 1.30f in BookCipher to avoid mixels.
     */
    public float headAspectRatio() {
        float mx = Math.max(headWidth, Math.max(headHeight, headLength));
        float mn = Math.max(0.01f, Math.min(headWidth, Math.min(headHeight, headLength)));
        return mx / mn;
    }

    /**
     * F1 70/30 silhouette mass budget: primary body/head/limb mass vs. focal detail appendages
     * (snout, tail, arms). Target >= 0.60f (typically 0.60 .. 0.86).
     */
    public float primaryMassFraction() {
        float primaryVol = (torsoLength * torsoWidth * torsoHeight)
                + (headWidth * headHeight * headLength)
                + (legCount * 0.18f * Math.max(0.4f, legLength) * Math.max(0.4f, legThickness));
        float focalVol = (snoutLength * 0.35f)
                + (tailLength * Math.max(0.3f, tailThickness) * 0.25f)
                + (armLength * Math.max(0.3f, armThickness) * 0.25f);
        return primaryVol / Math.max(0.01f, primaryVol + focalVol);
    }

    public boolean isKaiju() {
        return overallScale >= 1.9f && trophicRole == TrophicRole.APEX_PREDATOR && (genomeSeed % 20L == 0L);
    }

    public MaterialPattern materialPattern() {
        if (phylum == Phylum.INSECT || skinPattern == SkinPattern.MOTTLED_CARAPACE) return MaterialPattern.CHITIN;
        if (phylum == Phylum.REPTILE) return MaterialPattern.SCALES;
        if (phylum == Phylum.MAMMAL || phylum == Phylum.BIRD) return MaterialPattern.FUR;
        if (phylum == Phylum.AQUATIC) return MaterialPattern.MEMBRANE;
        return MaterialPattern.AMPHIBIAN;
    }

    public CompoundTag toNbt() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("idx", speciesIndex);
        tag.putLong("seed", genomeSeed);
        tag.putString("sci", scientificName);
        tag.putString("com", commonName);
        tag.putString("note", ecologicalNote);
        tag.putString("role", trophicRole.name());
        tag.putString("plan", bodyPlan.name());
        tag.putString("jaw", jawType.name());
        tag.putString("headApp", headAppendage.name());
        tag.putString("arm", armType.name());
        tag.putString("tail", tailType.name());
        tag.putString("dorsal", dorsalFeature.name());
        tag.putString("pat", skinPattern.name());
        tag.putString("phylum", phylum.name());
        tag.putString("demeanor", demeanor.name());
        tag.putString("taming_method", tamingMethod.name());

        tag.putFloat("scale", overallScale);
        tag.putFloat("tLen", torsoLength);
        tag.putFloat("tWid", torsoWidth);
        tag.putFloat("tHei", torsoHeight);
        tag.putFloat("nLen", neckLength);
        tag.putFloat("hWid", headWidth);
        tag.putFloat("hHei", headHeight);
        tag.putFloat("hLen", headLength);
        tag.putFloat("sLen", snoutLength);
        tag.putInt("eyes", eyeCount);
        tag.putInt("legs", legCount);
        tag.putFloat("lLen", legLength);
        tag.putFloat("lThk", legThickness);
        tag.putFloat("aLen", armLength);
        tag.putFloat("aThk", armThickness);
        tag.putFloat("tlLen", tailLength);
        tag.putFloat("tlThk", tailThickness);

        tag.putInt("cBody", primaryBodyColor);
        tag.putInt("cBelly", underbellyColor);
        tag.putInt("cLimb", limbArmColor);
        tag.putInt("cHead", headAccentColor);
        tag.putInt("cTail", tailDorsalColor);
        tag.putInt("cGlow", biolumEyeColor);
        tag.putFloat("emissive", emissiveStrength);

        tag.putFloat("hp", maxHealth);
        tag.putFloat("spd", moveSpeed);
        tag.putFloat("dmg", attackDamage);
        tag.putInt("biome", preferredBiomeIndex);
        tag.putInt("host", hostSpeciesIndex);
        tag.putBoolean("noct", nocturnal);
        return tag;
    }

    public static AlienSpeciesGenome fromNbt(CompoundTag tag) {
        long seed = tag.getLong("seed");
        TrophicRole role = parseEnumOrDefault(tag, "role", TrophicRole.class, TrophicRole.HERBIVORE);
        BodyPlan bodyPlan = parseEnumOrDefault(tag, "plan", BodyPlan.class, BodyPlan.QUADRUPED);
        JawType jawType = parseEnumOrDefault(tag, "jaw", JawType.class, JawType.FILTER_SNOUT);
        HeadAppendage headApp = parseEnumOrDefault(tag, "headApp", HeadAppendage.class, HeadAppendage.NONE);
        ArmType armType = parseEnumOrDefault(tag, "arm", ArmType.class, ArmType.NONE);
        TailType tailType = parseEnumOrDefault(tag, "tail", TailType.class, TailType.BALANCING_WHIP);
        DorsalFeature dorsal = parseEnumOrDefault(tag, "dorsal", DorsalFeature.class, DorsalFeature.NONE);
        SkinPattern pattern = parseEnumOrDefault(tag, "pat", SkinPattern.class, SkinPattern.COUNTERSHADED);

        Phylum phylum = tryParseEnum(tag, "phylum", Phylum.class);
        if (phylum == null) {
            phylum = inferPhylum(seed, role, bodyPlan, jawType, tailType, dorsal);
        }

        Demeanor demeanor = tryParseEnum(tag, "demeanor", Demeanor.class);
        if (demeanor == null) {
            demeanor = inferDemeanor(seed, role, bodyPlan, headApp);
        }

        TamingMethod tamingMethod = tryParseEnum(tag, "taming_method", TamingMethod.class);
        if (tamingMethod == null) {
            tamingMethod = inferTamingMethod(seed, role, phylum, demeanor);
        }

        return new AlienSpeciesGenome(
                tag.getInt("idx"),
                seed,
                tag.getString("sci"),
                tag.getString("com"),
                tag.getString("note"),
                role,
                bodyPlan,
                jawType,
                headApp,
                armType,
                tailType,
                dorsal,
                pattern,
                phylum,
                demeanor,
                tamingMethod,
                tag.getFloat("scale"),
                tag.getFloat("tLen"),
                tag.getFloat("tWid"),
                tag.getFloat("tHei"),
                tag.getFloat("nLen"),
                tag.getFloat("hWid"),
                tag.getFloat("hHei"),
                tag.getFloat("hLen"),
                tag.getFloat("sLen"),
                tag.getInt("eyes"),
                tag.getInt("legs"),
                tag.getFloat("lLen"),
                tag.getFloat("lThk"),
                tag.getFloat("aLen"),
                tag.getFloat("aThk"),
                tag.getFloat("tlLen"),
                tag.getFloat("tlThk"),
                tag.getInt("cBody"),
                tag.getInt("cBelly"),
                tag.getInt("cLimb"),
                tag.getInt("cHead"),
                tag.getInt("cTail"),
                tag.getInt("cGlow"),
                tag.getFloat("emissive"),
                tag.getFloat("hp"),
                tag.getFloat("spd"),
                tag.getFloat("dmg"),
                tag.getInt("biome"),
                tag.getInt("host"),
                tag.getBoolean("noct")
        );
    }

    private static <E extends Enum<E>> E tryParseEnum(CompoundTag tag, String key, Class<E> enumClass) {
        if (!tag.contains(key)) return null;
        String raw = tag.getString(key);
        if (raw == null || raw.isBlank()) return null;
        try {
            return Enum.valueOf(enumClass, raw);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private static <E extends Enum<E>> E parseEnumOrDefault(CompoundTag tag, String key, Class<E> enumClass, E fallback) {
        E parsed = tryParseEnum(tag, key, enumClass);
        return parsed != null ? parsed : fallback;
    }

    private static Phylum inferPhylum(long seed, TrophicRole role, BodyPlan bodyPlan, JawType jaw, TailType tail, DorsalFeature dorsal) {
        if (bodyPlan == BodyPlan.HEXAPOD_STALKER || jaw == JawType.PREDATOR_MANDIBLES || jaw == JawType.SIPHON_PROBOSCIS) {
            return Phylum.INSECT;
        }
        if (bodyPlan == BodyPlan.AERIAL_GLIDER && jaw == JawType.GRAZING_BEAK) {
            return Phylum.BIRD;
        }
        if (tail == TailType.FIN_RUDDER) {
            return Phylum.AQUATIC;
        }
        if (bodyPlan == BodyPlan.STOUT_GRAZER) {
            return dorsal == DorsalFeature.ARMOR_PLATES ? Phylum.REPTILE : Phylum.MAMMAL;
        }
        if (bodyPlan == BodyPlan.SERPENTINE_CRAWLER) {
            return (seed & 1L) == 0L ? Phylum.REPTILE : Phylum.AMPHIBIAN;
        }
        return role == TrophicRole.HERBIVORE ? Phylum.MAMMAL : Phylum.REPTILE;
    }

    private static Demeanor inferDemeanor(long seed, TrophicRole role, BodyPlan bodyPlan, HeadAppendage headApp) {
        return switch (role) {
            case APEX_PREDATOR -> (seed & 1L) == 0L ? Demeanor.SCARY : Demeanor.FUGLY;
            case PARASITE -> (seed & 1L) == 0L ? Demeanor.FUGLY : Demeanor.SCARY;
            case MESOPREDATOR -> (headApp == HeadAppendage.DORSAL_CREST) ? Demeanor.SMART : Demeanor.SCARY;
            case COMMENSAL -> (seed & 1L) == 0L ? Demeanor.CUTE : Demeanor.SMART;
            case HERBIVORE -> bodyPlan == BodyPlan.STOUT_GRAZER ? Demeanor.SIMPLE_MINDED : Demeanor.CUTE;
            case DECOMPOSER -> (seed & 1L) == 0L ? Demeanor.FUGLY : Demeanor.SIMPLE_MINDED;
        };
    }

    private static TamingMethod inferTamingMethod(long seed, TrophicRole role, Phylum phylum, Demeanor demeanor) {
        if (role == TrophicRole.PARASITE) {
            return TamingMethod.NONE_UNTAMEABLE;
        }
        if (role == TrophicRole.APEX_PREDATOR) {
            return Math.floorMod(seed, 10) < 7 ? TamingMethod.NONE_UNTAMEABLE : TamingMethod.RESCUE_HEAL;
        }
        if (phylum == Phylum.AMPHIBIAN || phylum == Phylum.AQUATIC) {
            return Math.floorMod(seed, 2) == 0 ? TamingMethod.BATH_TRUST : TamingMethod.FOOD_OFFERING;
        }
        if (demeanor == Demeanor.SMART) {
            return TamingMethod.PLAY_OR_MUSIC;
        }
        return switch (Math.floorMod(seed, 5)) {
            case 0 -> TamingMethod.FOOD_OFFERING;
            case 1 -> TamingMethod.GROOMING_BRUSH;
            case 2 -> TamingMethod.PLAY_OR_MUSIC;
            case 3 -> TamingMethod.BATH_TRUST;
            default -> TamingMethod.RESCUE_HEAL;
        };
    }
}
