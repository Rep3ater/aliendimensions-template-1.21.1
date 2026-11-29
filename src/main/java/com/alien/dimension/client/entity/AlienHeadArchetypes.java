package com.alien.dimension.client.entity;

import com.alien.dimension.core.AlienSpeciesGenome;
import com.alien.dimension.core.AlienSpeciesGenome.Demeanor;
import com.alien.dimension.core.AlienSpeciesGenome.HeadAppendage;
import com.alien.dimension.core.AlienSpeciesGenome.Phylum;
import com.alien.dimension.core.AlienSpeciesGenome.TrophicRole;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

import java.util.*;

/**
 * Modular Phylum x Demeanor head rig system on a mathematically disjoint 256x128 UV atlas.
 * Houses all 18 reference-adapted head archetypes (97 integer-dimension cubes) plus the
 * shared 42 repacked body/neck/limb/wing/dorsal/tail UV specifications.
 *
 * Every archetype exposes PixelGore ModelNames/BodyRole-safe child parts:
 * head_<archetype> (HEAD role) -> jaw, snout, brow, ear_l, ear_r, beak, crest, fang_l, fang_r, eye_l, eye_r, throat_sac.
 */
public final class AlienHeadArchetypes {

    public static final int ATLAS_WIDTH = 256;
    public static final int ATLAS_HEIGHT = 128;

    public static final List<String> CONTRACT_CHILD_NAMES = List.of(
            "jaw", "snout", "brow", "ear_l", "ear_r", "beak",
            "crest", "fang_l", "fang_r", "eye_l", "eye_r", "throat_sac"
    );

    public record UvBoxSpec(String boxId, int u, int v, float dx, float dy, float dz) {
        public int uvWidth() {
            if (dx == 0.0f) return Mth.ceil(2.0f * dz);
            if (dz == 0.0f) return Mth.ceil(2.0f * dx);
            return Mth.ceil(2.0f * dz + 2.0f * dx);
        }

        public int uvHeight() {
            if (dy == 0.0f) return Mth.ceil(dz);
            if (dz == 0.0f) return Mth.ceil(dy);
            return Mth.ceil(dz + dy);
        }
    }

    public record HeadPartSpec(
            String partName,
            float ox, float oy, float oz,
            int w, int h, int d,
            int localU, int localV,
            float px, float py, float pz,
            float rx, float ry, float rz,
            boolean planeCutout
    ) {}

    public enum HeadArchetype {
        AMPHIBIAN_RAIN_FROG(192, 64, 32, 32, List.of(
                part("head", -3.5f, -3.5f, -5.0f, 7, 4, 6, 0, 0, 0f, 0f, 0f, 0f, 0f, 0f, false),
                part("jaw", -3.0f, 0.0f, -5.0f, 6, 1, 5, 0, 10, 0f, 0.2f, 0.0f, 0f, 0f, 0f, false),
                part("throat_sac", -2.5f, 0.0f, -2.0f, 5, 2, 4, 0, 16, 0f, 0.5f, -2.5f, 0f, 0f, 0f, false),
                part("eye_l", -1.0f, -1.0f, -1.0f, 2, 2, 2, 18, 16, 2.0f, -3.5f, -3.0f, 0f, 0f, 0f, false),
                part("eye_r", -1.0f, -1.0f, -1.0f, 2, 2, 2, 0, 22, -2.0f, -3.5f, -3.0f, 0f, 0f, 0f, false)
        )),
        AMPHIBIAN_MUDSKIPPER(160, 96, 32, 32, List.of(
                part("head", -3.5f, -3.0f, -5.0f, 7, 4, 6, 0, 0, 0f, 0f, 0f, 0f, 0f, 0f, false),
                part("jaw", -3.0f, 0.0f, -5.0f, 6, 1, 5, 0, 10, 0f, 0.8f, 0.2f, 0f, 0f, 0f, false),
                part("eye_l", -1.0f, -1.0f, -1.5f, 2, 2, 3, 22, 10, 1.5f, -3.0f, -3.0f, 0f, 0f, 0f, false),
                part("eye_r", -1.0f, -1.0f, -1.5f, 2, 2, 3, 0, 16, -1.5f, -3.0f, -3.0f, 0f, 0f, 0f, false),
                part("snout", -3.0f, -1.0f, -2.0f, 6, 2, 2, 10, 16, 0f, -0.5f, -4.5f, 0f, 0f, 0f, false)
        )),
        AMPHIBIAN_WARPED_TOAD(128, 32, 64, 32, List.of(
                part("head", -4.0f, -2.5f, -5.0f, 8, 3, 6, 0, 0, 0f, 0f, 0f, 0f, 0f, 0f, false),
                part("jaw", -3.5f, 0.0f, -5.0f, 7, 2, 5, 28, 0, 0f, 0.4f, 0.2f, 0f, 0f, 0f, false),
                part("throat_sac", -3.0f, 0.0f, -2.5f, 6, 2, 5, 0, 9, 0f, 1.0f, -2.5f, 0f, 0f, 0f, false),
                part("ear_l", -1.5f, -1.0f, -2.0f, 3, 2, 4, 22, 9, 3.8f, -2.0f, -1.5f, 0f, 0f, 0f, false),
                part("ear_r", -1.5f, -1.0f, -2.0f, 3, 2, 4, 36, 9, -3.8f, -2.0f, -1.5f, 0f, 0f, 0f, false),
                part("eye_l", -1.5f, -1.0f, -1.5f, 3, 2, 3, 50, 9, 2.5f, -3.0f, -3.2f, 0f, 0f, 0f, false),
                part("eye_r", -1.5f, -1.0f, -1.5f, 3, 2, 3, 0, 16, -2.5f, -3.0f, -3.2f, 0f, 0f, 0f, false)
        )),
        INSECT_LEAFCUTTER_ANT(224, 64, 32, 32, List.of(
                part("head", -3.0f, -2.5f, -4.5f, 6, 4, 5, 0, 0, 0f, 0f, 0f, 0f, 0f, 0f, false),
                part("ear_l", -2.0f, 0.0f, -5.0f, 4, 0, 5, 0, 9, 1.5f, -2.5f, -4.0f, -0.35f, 0.25f, 0f, true),
                part("ear_r", -2.0f, 0.0f, -5.0f, 4, 0, 5, 0, 14, -1.5f, -2.5f, -4.0f, -0.35f, -0.25f, 0f, true),
                part("fang_l", -1.0f, -0.5f, -3.0f, 2, 1, 3, 18, 14, 1.6f, 0.6f, -3.8f, 0f, -0.20f, 0f, false),
                part("fang_r", -1.0f, -0.5f, -3.0f, 2, 1, 3, 0, 19, -1.6f, 0.6f, -3.8f, 0f, 0.20f, 0f, false)
        )),
        INSECT_GAMMAROACH(192, 32, 64, 32, List.of(
                part("ear_l", 0.0f, -6.0f, -6.0f, 0, 6, 6, 0, 0, 2.0f, -2.5f, -3.5f, 0.35f, -0.25f, 0.20f, true),
                part("ear_r", 0.0f, -6.0f, -6.0f, 0, 6, 6, 12, 0, -2.0f, -2.5f, -3.5f, 0.35f, 0.25f, -0.20f, true),
                part("head", -3.0f, -3.0f, -4.0f, 6, 5, 4, 24, 0, 0f, 0f, 0f, 0f, 0f, 0f, false),
                part("brow", -4.0f, -1.0f, -2.5f, 8, 2, 5, 0, 12, 0f, -3.5f, -1.5f, 0.12f, 0f, 0f, false),
                part("fang_l", -1.0f, 0.0f, -1.0f, 2, 3, 2, 26, 12, 1.5f, 0.5f, -3.8f, -0.15f, 0f, 0f, false),
                part("fang_r", -1.0f, 0.0f, -1.0f, 2, 3, 2, 34, 12, -1.5f, 0.5f, -3.8f, -0.15f, 0f, 0f, false)
        )),
        INSECT_GLOOMOTH(32, 64, 32, 32, List.of(
                part("head", -3.0f, -2.5f, -3.5f, 6, 4, 4, 0, 0, 0f, 0f, 0f, 0f, 0f, 0f, false),
                part("ear_l", 0.0f, -5.0f, 0.0f, 6, 5, 0, 20, 0, 1.0f, -2.5f, -3.0f, 0.25f, -0.25f, 0.25f, true),
                part("ear_r", -6.0f, -5.0f, 0.0f, 6, 5, 0, 0, 8, -1.0f, -2.5f, -3.0f, 0.25f, 0.25f, -0.25f, true),
                part("eye_l", -1.0f, -1.0f, -1.0f, 2, 2, 2, 12, 8, 2.2f, -1.5f, -2.8f, 0f, 0f, 0f, false),
                part("eye_r", -1.0f, -1.0f, -1.0f, 2, 2, 2, 20, 8, -2.2f, -1.5f, -2.8f, 0f, 0f, 0f, false),
                part("snout", -0.5f, 0.0f, -2.0f, 1, 2, 2, 0, 13, 0f, 0.5f, -3.5f, 0.35f, 0f, 0f, false)
        )),
        MAMMAL_JERBOA_RAYCAT(96, 80, 32, 32, List.of(
                part("head", -3.0f, -3.5f, -4.5f, 6, 5, 5, 0, 0, 0f, 0f, 0f, 0f, 0f, 0f, false),
                part("ear_l", -2.0f, -5.0f, 0.0f, 4, 5, 0, 22, 0, 2.5f, -3.0f, -1.5f, -0.10f, -0.20f, 0.25f, true),
                part("ear_r", -2.0f, -5.0f, 0.0f, 4, 5, 0, 0, 10, -2.5f, -3.0f, -1.5f, -0.10f, 0.20f, -0.25f, true),
                part("snout", -1.5f, -1.0f, -2.0f, 3, 2, 2, 8, 10, 0f, -0.5f, -4.2f, 0f, 0f, 0f, false)
        )),
        MAMMAL_CAPUCHIN_GAZELLE(192, 96, 32, 32, List.of(
                part("head", -2.5f, -3.5f, -4.5f, 5, 5, 5, 0, 0, 0f, 0f, 0f, 0f, 0f, 0f, false),
                part("snout", -1.5f, -1.5f, -3.0f, 3, 3, 3, 20, 0, 0f, -0.5f, -4.0f, 0f, 0f, 0f, false),
                part("ear_l", -1.0f, -4.0f, -0.5f, 2, 4, 1, 0, 10, 2.4f, -3.2f, -1.5f, -0.10f, 0f, 0.30f, false),
                part("ear_r", -1.0f, -4.0f, -0.5f, 2, 4, 1, 6, 10, -2.4f, -3.2f, -1.5f, -0.10f, 0f, -0.30f, false),
                part("jaw", -1.5f, 0.0f, -3.0f, 3, 1, 3, 12, 10, 0f, 0.8f, -3.9f, 0f, 0f, 0f, false),
                part("brow", -3.0f, -3.0f, 0.0f, 6, 3, 0, 0, 15, 0f, -3.4f, -2.5f, -0.20f, 0f, 0f, true)
        )),
        MAMMAL_DROPBEAR_JAGUAR(128, 64, 32, 32, List.of(
                part("head", -3.5f, -3.5f, -5.0f, 7, 5, 6, 0, 0, 0f, 0f, 0f, 0f, 0f, 0f, false),
                part("jaw", -2.5f, 0.0f, -4.0f, 5, 2, 4, 0, 11, 0f, 0.4f, -2.5f, 0f, 0f, 0f, false),
                part("snout", -2.5f, -1.0f, -3.0f, 5, 2, 3, 0, 17, 0f, -1.0f, -4.5f, 0f, 0f, 0f, false),
                part("brow", -3.5f, -1.0f, -1.0f, 7, 2, 2, 0, 22, 0f, -3.2f, -4.4f, 0.10f, 0f, 0f, false),
                part("ear_l", -1.5f, -3.0f, -0.5f, 3, 3, 1, 18, 22, 3.0f, -3.4f, -1.5f, 0f, 0f, 0.25f, false),
                part("ear_r", -1.5f, -3.0f, -0.5f, 3, 3, 1, 0, 26, -3.0f, -3.4f, -1.5f, 0f, 0f, -0.25f, false),
                part("fang_l", -0.5f, 0.0f, -0.5f, 1, 2, 1, 8, 26, 1.6f, 0.2f, -5.2f, 0f, 0f, 0f, false),
                part("fang_r", -0.5f, 0.0f, -0.5f, 1, 2, 1, 12, 26, -1.6f, 0.2f, -5.2f, 0f, 0f, 0f, false)
        )),
        MAMMAL_CORRODENT_HIPPO(192, 0, 64, 32, List.of(
                part("head", -4.0f, -2.5f, -5.0f, 8, 4, 6, 0, 0, 0f, 0f, 0f, 0f, 0f, 0f, false),
                part("ear_l", 0.0f, -2.5f, -2.0f, 0, 5, 4, 28, 0, 4.0f, -1.5f, -2.5f, 0f, -0.25f, 0f, true),
                part("ear_r", 0.0f, -2.5f, -2.0f, 0, 5, 4, 36, 0, -4.0f, -1.5f, -2.5f, 0f, 0.25f, 0f, true),
                part("snout", -2.5f, -1.5f, -4.0f, 5, 3, 5, 44, 0, 0f, -1.0f, -4.8f, 0f, 0f, 0f, false),
                part("jaw", -3.0f, 0.0f, -4.5f, 6, 2, 5, 0, 10, 0f, 0.6f, -3.5f, 0f, 0f, 0f, false),
                part("brow", -1.5f, -1.0f, -1.0f, 3, 2, 2, 22, 10, 0f, -2.0f, -7.2f, 0f, 0f, 0f, false),
                part("fang_l", -1.0f, 0.0f, 0.0f, 2, 2, 0, 32, 10, 1.2f, 0.5f, -7.4f, 0f, 0f, 0f, true),
                part("fang_r", -1.0f, 0.0f, 0.0f, 2, 2, 0, 36, 10, -1.2f, 0.5f, -7.4f, 0f, 0f, 0f, true)
        )),
        BIRD_BLUEJAY_CHICK(0, 96, 32, 32, List.of(
                part("head", -2.5f, -3.5f, -3.5f, 5, 4, 5, 0, 0, 0f, 0f, 0f, 0f, 0f, 0f, false),
                part("crest", -2.0f, -3.0f, -2.0f, 4, 3, 4, 0, 9, 0f, -3.3f, -0.5f, -0.25f, 0f, 0f, false),
                part("beak", -1.0f, -1.0f, -2.0f, 2, 2, 2, 16, 9, 0f, -1.2f, -3.5f, 0f, 0f, 0f, false)
        )),
        BIRD_EAGLE_SHOEBILL(224, 96, 32, 32, List.of(
                part("head", -2.0f, -4.5f, -3.0f, 4, 5, 4, 0, 0, 0f, 0f, 0f, 0f, 0f, 0f, false),
                part("beak", -1.0f, -1.0f, -4.0f, 2, 2, 4, 16, 0, 0f, -2.2f, -2.8f, 0f, 0f, 0f, false),
                part("brow", -2.0f, -0.5f, -2.0f, 4, 1, 4, 0, 9, 0f, -4.2f, -2.2f, 0.12f, 0f, 0f, false),
                part("jaw", -1.0f, 0.0f, -3.0f, 2, 1, 3, 16, 9, 0f, -1.0f, -3.0f, 0f, 0f, 0f, false),
                part("crest", -2.0f, -4.0f, 0.0f, 4, 4, 0, 0, 14, 0f, -4.2f, 1.0f, -0.35f, 0f, 0f, true),
                part("snout", -1.0f, 0.0f, -1.0f, 2, 2, 1, 8, 14, 0f, -1.6f, -6.2f, 0.15f, 0f, 0f, false)
        )),
        BIRD_POTOO(32, 96, 32, 32, List.of(
                part("head", -3.5f, -3.5f, -5.0f, 7, 4, 6, 0, 0, 0f, 0f, 0f, 0f, 0f, 0f, false),
                part("eye_l", -1.0f, -1.5f, -1.5f, 2, 3, 3, 0, 10, 3.2f, -2.0f, -3.2f, 0f, 0f, 0f, false),
                part("eye_r", -1.0f, -1.5f, -1.5f, 2, 3, 3, 10, 10, -3.2f, -2.0f, -3.2f, 0f, 0f, 0f, false),
                part("beak", -1.0f, -0.5f, -1.0f, 2, 1, 1, 20, 10, 0f, -1.0f, -5.0f, 0f, 0f, 0f, false)
        )),
        REPTILE_CROC_RAPTOR(128, 0, 64, 32, List.of(
                part("crest", 0.0f, -5.0f, -3.0f, 0, 5, 6, 0, 0, 0f, -3.0f, -1.0f, -0.15f, 0f, 0f, true),
                part("head", -3.0f, -3.0f, -4.0f, 6, 4, 5, 12, 0, 0f, 0f, 0f, 0f, 0f, 0f, false),
                part("snout", -2.0f, -1.0f, -6.0f, 4, 2, 6, 34, 0, 0f, -1.0f, -3.5f, 0f, 0f, 0f, false),
                part("jaw", -2.0f, 0.0f, -6.0f, 4, 2, 6, 0, 11, 0f, 0.4f, -3.5f, 0f, 0f, 0f, false),
                part("fang_l", 0.0f, 0.0f, -6.0f, 0, 2, 6, 20, 11, 1.9f, 0.2f, -3.5f, 0f, 0f, 0f, true),
                part("fang_r", 0.0f, 0.0f, -6.0f, 0, 2, 6, 32, 11, -1.9f, 0.2f, -3.5f, 0f, 0f, 0f, true)
        )),
        REPTILE_WATCHER(128, 96, 32, 32, List.of(
                part("head", -3.0f, -3.5f, -4.5f, 6, 5, 5, 0, 0, 0f, 0f, 0f, 0f, 0f, 0f, false),
                part("jaw", -2.0f, 0.0f, -4.0f, 4, 2, 4, 0, 10, 0f, 0.4f, -3.0f, 0f, 0f, 0f, false),
                part("snout", -2.0f, -1.5f, -3.0f, 4, 3, 3, 16, 10, 0f, -1.2f, -3.8f, 0f, 0f, 0f, false),
                part("ear_l", -2.0f, -6.0f, 0.0f, 4, 6, 0, 0, 16, 3.0f, -3.2f, -1.5f, -0.25f, 0f, 0.30f, true),
                part("ear_r", -2.0f, -6.0f, 0.0f, 4, 6, 0, 8, 16, -3.0f, -3.2f, -1.5f, -0.25f, 0f, -0.30f, true)
        )),
        AQUATIC_BLOBFISH(64, 80, 32, 32, List.of(
                part("head", -3.5f, -3.5f, -5.0f, 7, 5, 6, 0, 0, 0f, 0f, 0f, 0f, 0f, 0f, false),
                part("jaw", -2.5f, 0.0f, -3.0f, 5, 2, 3, 0, 11, 0f, 0.8f, -3.2f, 0f, 0f, 0f, false),
                part("snout", -2.0f, -1.5f, -2.0f, 4, 3, 2, 16, 11, 0f, -0.5f, -4.8f, 0.12f, 0f, 0f, false)
        )),
        AQUATIC_SEAPIG_PLATYPUS(0, 64, 32, 32, List.of(
                part("head", -3.0f, -3.0f, -4.5f, 6, 4, 5, 0, 0, 0f, 0f, 0f, 0f, 0f, 0f, false),
                part("ear_l", 0.0f, -4.0f, -2.5f, 0, 4, 5, 22, 0, 2.0f, -2.5f, -2.5f, 0.20f, -0.25f, 0.25f, true),
                part("ear_r", 0.0f, -4.0f, -2.5f, 0, 4, 5, 0, 9, -2.0f, -2.5f, -2.5f, 0.20f, 0.25f, -0.25f, true),
                part("beak", -2.0f, -1.0f, -4.0f, 4, 2, 4, 10, 9, 0f, -0.5f, -4.0f, 0f, 0f, 0f, false)
        )),
        AQUATIC_ELDRITCH_FARSEER(160, 64, 32, 32, List.of(
                part("head", -3.5f, -3.5f, -4.0f, 7, 5, 5, 0, 0, 0f, 0f, 0f, 0f, 0f, 0f, false),
                part("ear_l", -1.0f, -2.5f, -2.0f, 2, 5, 4, 0, 10, 2.8f, -2.0f, -2.5f, 0f, 0f, 0.12f, false),
                part("ear_r", -1.0f, -2.5f, -2.0f, 2, 5, 4, 12, 10, -2.8f, -2.0f, -2.5f, 0f, 0f, -0.12f, false),
                part("brow", -2.0f, -1.5f, -1.5f, 4, 3, 3, 0, 19, 0f, -3.2f, -4.0f, 0f, 0f, 0f, false),
                part("jaw", -3.0f, 0.0f, -1.5f, 6, 2, 3, 14, 19, 0f, 0.2f, -4.0f, 0f, 0f, 0f, false),
                part("eye_l", -2.0f, -1.5f, -1.0f, 4, 3, 2, 0, 25, 0f, -1.5f, -4.0f, 0f, 0f, 0f, false)
        )),
        MAMMAL_APE_PRIMATE(64, 96, 32, 32, List.of(
                part("head", -3.0f, -4.5f, -3.0f, 6, 6, 6, 0, 0, 0f, 0f, 0f, 0f, 0f, 0f, false),
                part("crest", -1.0f, -5.0f, -1.0f, 2, 5, 2, 24, 0, 0f, -4.5f, 0.0f, -0.20f, 0f, 0f, false),
                part("fang_l", 0.0f, -4.0f, -0.5f, 1, 4, 1, 24, 7, 1.5f, -4.5f, -0.5f, -0.25f, 0f, 0.35f, false),
                part("fang_r", -1.0f, -4.0f, -0.5f, 1, 4, 1, 28, 7, -1.5f, -4.5f, -0.5f, -0.25f, 0f, -0.35f, false),
                part("snout", -2.0f, -1.5f, -3.0f, 4, 3, 3, 0, 12, 0f, 0.0f, -3.0f, 0f, 0f, 0f, false),
                part("ear_l", 0.0f, -0.5f, -2.5f, 4, 1, 5, 14, 12, 3.0f, -2.0f, 0.0f, -0.25f, 0.40f, 0.35f, false),
                part("jaw", -2.0f, 0.0f, -3.0f, 4, 1, 3, 0, 18, 0f, 0.5f, -3.0f, 0f, 0f, 0f, false),
                part("ear_r", -4.0f, -0.5f, -2.5f, 4, 1, 5, 14, 18, -3.0f, -2.0f, 0.0f, -0.25f, -0.40f, -0.35f, false),
                part("brow", -3.5f, -3.0f, -1.0f, 7, 6, 1, 0, 24, 0f, -1.5f, -3.2f, 0.05f, 0f, 0f, false)
        ));

        public final int tileX;
        public final int tileY;
        public final int tileW;
        public final int tileH;
        public final List<HeadPartSpec> parts;

        HeadArchetype(int tileX, int tileY, int tileW, int tileH, List<HeadPartSpec> parts) {
            this.tileX = tileX;
            this.tileY = tileY;
            this.tileW = tileW;
            this.tileH = tileH;
            this.parts = parts;
        }

        public String groupName() {
            return "head_" + name().toLowerCase(Locale.ROOT);
        }

        public String assetBase() {
            return name().toLowerCase(Locale.ROOT);
        }

        public boolean hasPart(String partName) {
            for (HeadPartSpec p : parts) {
                if (p.partName().equals(partName)) return true;
            }
            return false;
        }

        public HeadPartSpec getPartSpec(String partName) {
            for (HeadPartSpec p : parts) {
                if (p.partName().equals(partName)) return p;
            }
            return null;
        }
    }

    private static HeadPartSpec part(
            String name, float ox, float oy, float oz, int w, int h, int d,
            int lu, int lv, float px, float py, float pz, float rx, float ry, float rz, boolean planeCutout
    ) {
        return new HeadPartSpec(name, ox, oy, oz, w, h, d, lu, lv, px, py, pz, rx, ry, rz, planeCutout);
    }

    /**
     * Exact 42 repacked non-head UV boxes in (0..127, 0..75) from Explorer 1 §3.1 (zero overlaps).
     */
    public static final List<UvBoxSpec> NON_HEAD_UV_SPECS = List.of(
            // Torso (0..63, 0..31)
            new UvBoxSpec("chest_main", 0, 0, 8.4f, 7.2f, 7.2f),
            new UvBoxSpec("abdomen", 32, 0, 6.8f, 6.0f, 6.4f),
            new UvBoxSpec("chest_hump", 0, 15, 6.8f, 1.4f, 5.2f),
            // Neck & Shared Appendages (64..127, 0..31)
            new UvBoxSpec("shared_crest_1", 64, 0, 2f, 4f, 7f),
            new UvBoxSpec("antenna_l", 82, 0, 0f, 5f, 5f),
            new UvBoxSpec("antenna_r", 92, 0, 0f, 5f, 5f),
            new UvBoxSpec("neck_base", 102, 0, 4.4f, 4.2f, 4.2f),
            new UvBoxSpec("frill_main", 64, 11, 10f, 7f, 1f),
            new UvBoxSpec("neck_upper", 86, 11, 3.6f, 3.6f, 3.8f),
            new UvBoxSpec("shared_crest_2", 101, 11, 1f, 2f, 4f),
            new UvBoxSpec("horn_base", 111, 11, 2f, 4f, 2f),
            new UvBoxSpec("horn_tip", 119, 11, 1f, 4f, 1f),
            new UvBoxSpec("eyestalk_orb", 64, 19, 2f, 2f, 2f),
            new UvBoxSpec("eyestalk_stem", 72, 19, 1f, 3f, 1f),
            new UvBoxSpec("frill_top", 76, 19, 8f, 2f, 1f),
            // Limbs & Wings (0..63, 32..63)
            new UvBoxSpec("leg_thigh", 0, 32, 2.9f, 5.2f, 3.1f),
            new UvBoxSpec("wing_inner", 12, 32, 7.5f, 1.0f, 6.8f),
            new UvBoxSpec("leg_shin", 41, 32, 2.1f, 5.2f, 2.2f),
            new UvBoxSpec("wing_outer", 0, 41, 8.5f, 0.8f, 5.4f),
            new UvBoxSpec("arm_upper", 28, 41, 2.1f, 4.4f, 2.2f),
            new UvBoxSpec("arm_forearm", 37, 41, 1.7f, 1.5f, 4.2f),
            new UvBoxSpec("leg_foot", 49, 41, 2.7f, 1.1f, 3.2f),
            new UvBoxSpec("arm_claw", 0, 48, 1.1f, 1.4f, 2.2f),
            // Dorsal & Tail (64..127, 32..75)
            new UvBoxSpec("dorsal_sail_1", 64, 32, 1.1f, 6.8f, 9.8f),
            new UvBoxSpec("tail_1", 86, 32, 4.2f, 4.0f, 5.2f),
            new UvBoxSpec("tail_club_1", 105, 32, 4.8f, 3.6f, 4.0f),
            new UvBoxSpec("tail_2", 64, 49, 3.2f, 3.0f, 5.0f),
            new UvBoxSpec("dorsal_sail_2", 81, 49, 1.7f, 1.0f, 6.2f),
            new UvBoxSpec("tail_plume", 97, 49, 6.0f, 0.8f, 5.5f),
            new UvBoxSpec("tail_3", 64, 57, 2.2f, 2.2f, 4.8f),
            new UvBoxSpec("dorsal_spine_2", 78, 57, 1.4f, 5.4f, 1.4f),
            new UvBoxSpec("dorsal_plate_2", 84, 57, 7.6f, 2.2f, 3.4f),
            new UvBoxSpec("dorsal_plate_1", 106, 57, 7.2f, 2.0f, 3.2f),
            new UvBoxSpec("tail_4", 64, 64, 1.5f, 1.5f, 4.4f),
            new UvBoxSpec("dorsal_spine_1", 76, 64, 1.4f, 4.2f, 1.4f),
            new UvBoxSpec("dorsal_spine_3", 82, 64, 1.4f, 3.8f, 1.4f),
            new UvBoxSpec("dorsal_plate_3", 88, 64, 6.0f, 1.8f, 3.0f),
            new UvBoxSpec("dorsal_bulb_1", 106, 64, 2.0f, 2.5f, 2.0f),
            new UvBoxSpec("dorsal_bulb_2", 114, 64, 1.8f, 2.3f, 1.8f),
            new UvBoxSpec("tail_stinger_1", 64, 70, 1.8f, 2.8f, 2.2f),
            new UvBoxSpec("tail_club_2", 72, 70, 6.4f, 1.6f, 1.8f),
            new UvBoxSpec("tail_stinger_2", 89, 70, 0.9f, 2.8f, 1.0f)
    );

    public static List<UvBoxSpec> getAllUvSpecs() {
        return AllUvSpecsHolder.ALL_UV_SPECS;
    }

    private static class AllUvSpecsHolder {
        private static final List<UvBoxSpec> ALL_UV_SPECS = computeAllUvSpecs();

        private static List<UvBoxSpec> computeAllUvSpecs() {
            List<UvBoxSpec> all = new ArrayList<>(NON_HEAD_UV_SPECS);
            for (HeadArchetype arch : HeadArchetype.values()) {
                for (HeadPartSpec p : arch.parts) {
                    all.add(new UvBoxSpec(
                            arch.groupName() + "." + p.partName(),
                            arch.tileX + p.localU(),
                            arch.tileY + p.localV(),
                            p.w(), p.h(), p.d()
                    ));
                }
            }
            return List.copyOf(all);
        }
    }

    private AlienHeadArchetypes() {}

    /**
     * Maps all 6 x 5 = 30 Phylum x Demeanor combinations (+ trophic/seed variation) to one of the 18 modular archetypes.
     */
    public static HeadArchetype selectArchetype(Phylum phylum, Demeanor demeanor, TrophicRole role, long seed) {
        return switch (phylum) {
            case AMPHIBIAN -> switch (demeanor) {
                case CUTE -> HeadArchetype.AMPHIBIAN_RAIN_FROG;
                case SCARY, FUGLY -> HeadArchetype.AMPHIBIAN_WARPED_TOAD;
                case SIMPLE_MINDED -> HeadArchetype.AMPHIBIAN_MUDSKIPPER;
                case SMART -> (role == TrophicRole.APEX_PREDATOR || (seed & 1L) == 0L)
                        ? HeadArchetype.AMPHIBIAN_WARPED_TOAD : HeadArchetype.AMPHIBIAN_RAIN_FROG;
            };
            case INSECT -> switch (demeanor) {
                case CUTE -> HeadArchetype.INSECT_GLOOMOTH;
                case SCARY, FUGLY -> HeadArchetype.INSECT_GAMMAROACH;
                case SIMPLE_MINDED, SMART -> HeadArchetype.INSECT_LEAFCUTTER_ANT;
            };
            case MAMMAL -> switch (demeanor) {
                case CUTE -> (seed & 2L) == 0L ? HeadArchetype.MAMMAL_JERBOA_RAYCAT : HeadArchetype.MAMMAL_APE_PRIMATE;
                case SCARY -> (role == TrophicRole.APEX_PREDATOR || (seed & 1L) == 0L)
                        ? HeadArchetype.MAMMAL_DROPBEAR_JAGUAR : HeadArchetype.MAMMAL_APE_PRIMATE;
                case FUGLY, SIMPLE_MINDED -> (seed & 1L) == 0L ? HeadArchetype.MAMMAL_CORRODENT_HIPPO : HeadArchetype.MAMMAL_APE_PRIMATE;
                case SMART -> (seed & 1L) == 0L
                        ? HeadArchetype.MAMMAL_CAPUCHIN_GAZELLE : HeadArchetype.MAMMAL_APE_PRIMATE;
            };
            case BIRD -> switch (demeanor) {
                case CUTE -> HeadArchetype.BIRD_BLUEJAY_CHICK;
                case SCARY, SMART -> HeadArchetype.BIRD_EAGLE_SHOEBILL;
                case FUGLY, SIMPLE_MINDED -> HeadArchetype.BIRD_POTOO;
            };
            case REPTILE -> switch (demeanor) {
                case CUTE, FUGLY -> HeadArchetype.REPTILE_WATCHER;
                case SCARY, SIMPLE_MINDED, SMART -> HeadArchetype.REPTILE_CROC_RAPTOR;
            };
            case AQUATIC -> switch (demeanor) {
                case CUTE -> HeadArchetype.AQUATIC_SEAPIG_PLATYPUS;
                case SCARY, SMART -> HeadArchetype.AQUATIC_ELDRITCH_FARSEER;
                case FUGLY, SIMPLE_MINDED -> HeadArchetype.AQUATIC_BLOBFISH;
            };
        };
    }

    public static HeadArchetype selectArchetype(AlienSpeciesGenome genome) {
        // The summon command uses a fresh random seed. Do not let the generic SMART-mammal
        // branch turn half of those summons into the capuchin/gazelle archetype.
        if ("Scavenger Ape".equals(genome.commonName())) {
            return HeadArchetype.MAMMAL_APE_PRIMATE;
        }
        return selectArchetype(genome.phylum(), genome.demeanor(), genome.trophicRole(), genome.genomeSeed());
    }

    /**
     * Registers all 18 modular head archetype groups under `head`.
     * Each group exposes all 12 contract child names for PixelGore ModelNames and M5 animation compatibility.
     */
    public static void buildHeadChildren(PartDefinition head) {
        for (HeadArchetype arch : HeadArchetype.values()) {
            HeadPartSpec skull = arch.getPartSpec("head");
            CubeListBuilder skullBuilder = CubeListBuilder.create();
            if (skull != null) {
                skullBuilder.texOffs(arch.tileX + skull.localU(), arch.tileY + skull.localV())
                        .addBox(skull.ox(), skull.oy(), skull.oz(), skull.w(), skull.h(), skull.d());
            }
            PartDefinition group = head.addOrReplaceChild(arch.groupName(), skullBuilder, PartPose.ZERO);

            for (String childName : CONTRACT_CHILD_NAMES) {
                HeadPartSpec spec = arch.getPartSpec(childName);
                if (spec != null) {
                    group.addOrReplaceChild(childName,
                            CubeListBuilder.create()
                                    .texOffs(arch.tileX + spec.localU(), arch.tileY + spec.localV())
                                    .addBox(spec.ox(), spec.oy(), spec.oz(), spec.w(), spec.h(), spec.d()),
                            PartPose.offsetAndRotation(spec.px(), spec.py(), spec.pz(), spec.rx(), spec.ry(), spec.rz()));
                } else {
                    group.addOrReplaceChild(childName, CubeListBuilder.create(), PartPose.ZERO);
                }
            }
        }
    }

    /**
     * Configures visibility, non-mixel uniform head scaling, demeanor morphs, and micro-animations
     * across the 18 modular archetype groups. Only ONE archetype group is visible per creature.
     */
    public static HeadArchetype configureHead(
            AlienSpeciesGenome g,
            ModelPart head,
            Map<HeadArchetype, ModelPart> archetypeGroups,
            ModelPart sharedCrest,
            ModelPart hornLBase, ModelPart hornLTip,
            ModelPart hornRBase, ModelPart hornRTip,
            ModelPart antennaL, ModelPart antennaR,
            ModelPart frill,
            ModelPart eyeStalkL, ModelPart eyeStalkR,
            float ageInTicks,
            float netHeadYaw,
            float netHeadPitch,
            float grazeDip,
            boolean swinging,
            int grazingTicks
    ) {
        // 1. Reset every head archetype & child part to pristine default pose
        for (Map.Entry<HeadArchetype, ModelPart> entry : archetypeGroups.entrySet()) {
            ModelPart group = entry.getValue();
            group.visible = false;
            group.resetPose();
            for (String childName : CONTRACT_CHILD_NAMES) {
                ModelPart child = group.getChild(childName);
                child.resetPose();
                child.visible = false;
            }
        }
        sharedCrest.resetPose();
        hornLBase.resetPose(); hornLTip.resetPose();
        hornRBase.resetPose(); hornRTip.resetPose();
        antennaL.resetPose(); antennaR.resetPose();
        frill.resetPose();
        eyeStalkL.resetPose(); eyeStalkR.resetPose();

        // 2. Near-uniform head scaling (prevents mixels while respecting demeanor mass)
        float uHead = Mth.clamp((g.headWidth() + g.headHeight() + g.headLength()) / 3.0f, 0.84f, 1.20f);
        head.xScale = Mth.clamp(uHead * Mth.clamp(g.headWidth() / uHead, 0.94f, 1.06f), 0.80f, 1.26f);
        head.yScale = Mth.clamp(uHead * Mth.clamp(g.headHeight() / uHead, 0.94f, 1.06f), 0.80f, 1.26f);
        head.zScale = Mth.clamp(uHead * Mth.clamp(g.headLength() / uHead, 0.94f, 1.06f), 0.80f, 1.26f);
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.78f;
        head.xRot = netHeadPitch * Mth.DEG_TO_RAD * 0.75f + grazeDip * 0.25f;

        // 3. Activate ONLY the selected HeadArchetype
        HeadArchetype selected = selectArchetype(g);
        ModelPart activeGroup = archetypeGroups.get(selected);
        if (activeGroup != null) {
            activeGroup.visible = true;
            for (HeadPartSpec spec : selected.parts) {
                if (!"head".equals(spec.partName())) {
                    activeGroup.getChild(spec.partName()).visible = true;
                }
            }

            ModelPart jaw = activeGroup.getChild("jaw");
            ModelPart snout = activeGroup.getChild("snout");
            ModelPart brow = activeGroup.getChild("brow");
            ModelPart earL = activeGroup.getChild("ear_l");
            ModelPart earR = activeGroup.getChild("ear_r");
            ModelPart beak = activeGroup.getChild("beak");
            ModelPart crest = activeGroup.getChild("crest");
            ModelPart fangL = activeGroup.getChild("fang_l");
            ModelPart fangR = activeGroup.getChild("fang_r");
            ModelPart eyeL = activeGroup.getChild("eye_l");
            ModelPart eyeR = activeGroup.getChild("eye_r");
            ModelPart throatSac = activeGroup.getChild("throat_sac");

            // Snout proportion scaling bounded cleanly
            if (selected.hasPart("snout")) {
                float sScale = Mth.clamp(0.78f + g.snoutLength() * 0.28f, 0.75f, 1.24f);
                snout.zScale = sScale;
            }

            // Jaw animation (attack snap, graze chew, idle breath)
            if (selected.hasPart("jaw")) {
                float jawOpen = swinging ? 0.52f
                        : (grazingTicks > 0 ? Math.abs(Mth.sin(ageInTicks * 0.55f)) * 0.30f
                        : Math.max(0.0f, Mth.sin(ageInTicks * 0.11f) * 0.06f));
                jaw.xRot += jawOpen;
            }

            // Throat sac croak/breath pulse (amphibians)
            if (selected.hasPart("throat_sac")) {
                float pulse = Math.max(0.0f, Mth.sin(ageInTicks * 0.18f)) * 0.30f;
                throatSac.yScale = 1.0f + pulse;
                throatSac.xScale = 1.0f + pulse * 0.35f;
            }

            // Demeanor-specific shaping & micro-animations (F3)
            switch (g.demeanor()) {
                case CUTE -> {
                    activeGroup.xScale = 1.04f;
                    activeGroup.yScale = 1.04f;
                    if (selected.hasPart("eye_l")) {
                        eyeL.xScale = eyeL.yScale = 1.16f;
                        eyeR.xScale = eyeR.yScale = 1.16f;
                    }
                    if (selected.hasPart("snout")) snout.zScale *= 0.85f;
                    if (selected.hasPart("brow")) brow.visible = false;
                    if (selected.hasPart("fang_l")) fangL.visible = fangR.visible = g.isPredator();
                    if (selected.hasPart("ear_l")) {
                        float wiggle = Mth.sin(ageInTicks * 0.16f) * 0.08f;
                        earL.zRot += 0.12f + wiggle;
                        earR.zRot -= 0.12f + wiggle;
                    }
                }
                case SCARY -> {
                    activeGroup.xRot = -0.10f;
                    if (selected.hasPart("brow")) {
                        brow.visible = true;
                        brow.y += 0.35f;
                        brow.xRot += 0.16f;
                    }
                    if (selected.hasPart("fang_l")) {
                        fangL.visible = fangR.visible = true;
                        fangL.yScale = fangR.yScale = 1.18f;
                    }
                    if (selected.hasPart("eye_l")) {
                        eyeL.yScale = eyeR.yScale = 0.84f;
                    }
                }
                case FUGLY -> {
                    // Deliberate asymmetric silhouette across ears, eyes, fangs, and snout
                    if (selected.hasPart("ear_l")) {
                        earL.xScale = earL.yScale = 1.18f;
                        earR.xScale = earR.yScale = 0.82f;
                        earL.zRot += 0.18f;
                        earR.zRot -= 0.10f;
                    }
                    if (selected.hasPart("eye_l")) {
                        eyeL.xScale = eyeL.yScale = 1.16f;
                        eyeR.xScale = eyeR.yScale = 0.84f;
                        eyeL.y -= 0.25f;
                        eyeR.y += 0.25f;
                    }
                    if (selected.hasPart("fang_l")) {
                        fangL.visible = fangR.visible = true;
                        fangL.yScale = 1.24f;
                        fangR.yScale = 0.84f;
                    }
                    if (selected.hasPart("snout")) {
                        snout.yRot += 0.10f;
                    }
                    if (selected.hasPart("jaw")) {
                        jaw.zRot = 0.08f;
                    }
                    activeGroup.zRot = 0.06f;
                }
                case SIMPLE_MINDED -> {
                    if (selected.hasPart("jaw")) {
                        jaw.xScale = 1.16f;
                        jaw.xRot += 0.14f;
                    }
                    if (selected.hasPart("eye_l")) {
                        eyeL.yRot = Mth.sin(ageInTicks * 0.09f) * 0.18f;
                        eyeR.yRot = Mth.cos(ageInTicks * 0.07f) * 0.18f;
                    }
                    if (selected.hasPart("beak")) {
                        beak.xScale = 1.12f;
                    }
                }
                case SMART -> {
                    if (selected.hasPart("crest")) {
                        crest.visible = true;
                        crest.yScale = 1.14f;
                    }
                    if (selected.hasPart("ear_l")) {
                        float twitch = Mth.sin(ageInTicks * 0.24f) * 0.06f;
                        earL.xRot -= 0.12f;
                        earR.xRot -= 0.12f;
                        earL.zRot += twitch;
                        earR.zRot -= twitch;
                    }
                    if (selected.hasPart("brow")) {
                        brow.y -= 0.20f;
                    }
                }
            }
        }

        // 4. Shared head appendages (horns, antennae, frill, eye stalks, fallback crest)
        sharedCrest.visible = g.headAppendage() == HeadAppendage.DORSAL_CREST && !selected.hasPart("crest");
        hornLBase.visible = hornRBase.visible = g.headAppendage() == HeadAppendage.HORNS;
        antennaL.visible = antennaR.visible = g.headAppendage() == HeadAppendage.ANTENNAE;
        frill.visible = g.headAppendage() == HeadAppendage.SENSORY_FRILL;
        eyeStalkL.visible = eyeStalkR.visible = g.headAppendage() == HeadAppendage.EYE_STALKS;

        if (antennaL.visible) {
            float antWave = Mth.sin(ageInTicks * 0.19f) * 0.18f;
            antennaL.xRot = 0.48f + antWave;
            antennaR.xRot = 0.48f - antWave;
        }
        return selected;
    }
}
