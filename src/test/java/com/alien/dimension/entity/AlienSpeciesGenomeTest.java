package com.alien.dimension.entity;

import com.alien.dimension.core.AlienDimensionProfile;
import com.alien.dimension.core.AlienSpeciesGenome;
import com.alien.dimension.core.AlienSpeciesGenome.*;
import com.alien.dimension.core.BookCipher;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class AlienSpeciesGenomeTest {

    @Test
    void allPhylaDemeanorsAndTamingMethodsAppearAcross300Dimensions() {
        Set<Phylum> seenPhyla = EnumSet.noneOf(Phylum.class);
        Set<Demeanor> seenDemeanors = EnumSet.noneOf(Demeanor.class);
        Set<TamingMethod> seenTaming = EnumSet.noneOf(TamingMethod.class);

        for (int i = 0; i < 300; i++) {
            AlienDimensionProfile profile = BookCipher.decryptCode("Survey " + i, "alien_ecosystem_" + i + "_" + (i * 31));
            for (AlienSpeciesGenome g : profile.faunaSpecies()) {
                assertNotNull(g.phylum());
                assertNotNull(g.demeanor());
                assertNotNull(g.tamingMethod());
                seenPhyla.add(g.phylum());
                seenDemeanors.add(g.demeanor());
                seenTaming.add(g.tamingMethod());

                if (g.trophicRole() == TrophicRole.PARASITE) {
                    assertEquals(TamingMethod.NONE_UNTAMEABLE, g.tamingMethod(),
                            "Parasites must always be untameable");
                }
                if (g.phylum() == Phylum.BIRD) {
                    assertEquals(JawType.GRAZING_BEAK, g.jawType(),
                            "Bird phylum species must use GRAZING_BEAK");
                }
                if (g.phylum() == Phylum.MAMMAL) {
                    assertNotEquals(JawType.GRAZING_BEAK, g.jawType(),
                            "Mammal phylum species must not use GRAZING_BEAK");
                }
            }
        }

        assertEquals(EnumSet.allOf(Phylum.class), seenPhyla, "All 6 phyla must be generated");
        assertEquals(EnumSet.allOf(Demeanor.class), seenDemeanors, "All 5 demeanors must be generated");
        assertEquals(EnumSet.allOf(TamingMethod.class), seenTaming, "All 6 taming methods must be generated");
    }

    @Test
    void nbtRoundTripAndLegacyFallbackAreDeterministic() {
        AlienDimensionProfile profile = BookCipher.decryptCode("Legacy Check", "nbt_roundtrip_seed_42");
        for (AlienSpeciesGenome original : profile.faunaSpecies()) {
            CompoundTag tag = original.toNbt();
            assertTrue(tag.contains("phylum"));
            assertTrue(tag.contains("demeanor"));
            assertTrue(tag.contains("taming_method"));

            AlienSpeciesGenome restored = AlienSpeciesGenome.fromNbt(tag);
            assertEquals(original, restored);

            // Simulate pre-M4 legacy NBT without taxonomy/demeanor/taming keys
            CompoundTag legacy = tag.copy();
            legacy.remove("phylum");
            legacy.remove("demeanor");
            legacy.remove("taming_method");

            AlienSpeciesGenome fallbackA = AlienSpeciesGenome.fromNbt(legacy);
            AlienSpeciesGenome fallbackB = AlienSpeciesGenome.fromNbt(legacy);
            assertNotNull(fallbackA.phylum());
            assertNotNull(fallbackA.demeanor());
            assertNotNull(fallbackA.tamingMethod());
            assertEquals(fallbackA, fallbackB, "Legacy NBT fallback must be deterministic");

            // Invalid enum strings must also fall back safely rather than throwing
            CompoundTag corrupt = tag.copy();
            corrupt.putString("phylum", "UNKNOWN_PHYLUM");
            corrupt.putString("demeanor", "");
            corrupt.putString("taming_method", "INVALID_METHOD");
            AlienSpeciesGenome corruptFallback = AlienSpeciesGenome.fromNbt(corrupt);
            assertNotNull(corruptFallback.phylum());
            assertNotNull(corruptFallback.demeanor());
            assertNotNull(corruptFallback.tamingMethod());
        }
    }

    @Test
    void f1SeventyThirtyMassBudgetAndNonMixelHeadAspectInvariants() {
        for (int i = 0; i < 300; i++) {
            AlienDimensionProfile profile = BookCipher.decryptCode("Morphology " + i, "shape_language_" + i);
            for (AlienSpeciesGenome g : profile.faunaSpecies()) {
                float mass = g.primaryMassFraction();
                assertTrue(mass >= 0.60f && mass <= 0.99f,
                        () -> "Primary mass fraction out of F1 70/30 bounds: " + mass + " on " + g.commonName());

                float aspect = g.headAspectRatio();
                assertTrue(aspect <= 1.30f,
                        () -> "Head aspect ratio exceeded non-mixel cap 1.30f: " + aspect + " on " + g.commonName());

                if (g.demeanor() == Demeanor.CUTE) {
                    assertEquals(2, g.eyeCount(), "CUTE demeanor must keep paired eyes (2)");
                    assertTrue(g.snoutLength() <= 0.50f,
                            () -> "CUTE demeanor snout too long: " + g.snoutLength());
                }
            }
        }
    }
}
