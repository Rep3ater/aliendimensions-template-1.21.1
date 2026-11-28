package com.alien.dimension.entity;

import com.alien.dimension.client.entity.AlienCreatureModel;
import com.alien.dimension.client.entity.AlienHeadArchetypes;
import com.alien.dimension.client.entity.AlienHeadArchetypes.HeadArchetype;
import com.alien.dimension.client.entity.AlienHeadArchetypes.UvBoxSpec;
import com.alien.dimension.core.AlienDimensionProfile;
import com.alien.dimension.core.AlienSpeciesGenome;
import com.alien.dimension.core.AlienSpeciesGenome.Demeanor;
import com.alien.dimension.core.AlienSpeciesGenome.Phylum;
import com.alien.dimension.core.BookCipher;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class AlienCreatureModelUvTest {

    @Test
    void bakedModelContainsHeadAllArchetypesAnd12ContractChildren() {
        LayerDefinition layer = AlienCreatureModel.createBodyLayer();
        ModelPart root = layer.bakeRoot();

        assertDoesNotThrow(() -> new AlienCreatureModel(root));

        ModelPart body = root.getChild("body");
        ModelPart neckBase = body.getChild("neck_base");
        ModelPart neckUpper = neckBase.getChild("neck_upper");
        ModelPart head = neckUpper.getChild("head");

        assertNotNull(body);
        assertNotNull(neckBase);
        assertNotNull(neckUpper);
        assertNotNull(head);

        for (HeadArchetype arch : HeadArchetype.values()) {
            ModelPart group = head.getChild(arch.groupName());
            assertNotNull(group, "Missing archetype group " + arch.groupName());
            for (String childName : AlienHeadArchetypes.CONTRACT_CHILD_NAMES) {
                assertNotNull(group.getChild(childName),
                        "Missing contract child '" + childName + "' under " + arch.groupName());
            }
        }
    }

    @Test
    void uvAtlas256x128HasValidBoundsAndZeroPairwiseOverlap() {
        List<UvBoxSpec> specs = AlienCreatureModel.UV_SPECS;
        assertEquals(42 + 106, specs.size(), "Expected 42 non-head + 106 head UV boxes = 148 total");

        for (int i = 0; i < specs.size(); i++) {
            UvBoxSpec a = specs.get(i);
            int aw = a.uvWidth();
            int ah = a.uvHeight();
            assertTrue(a.u() >= 0 && a.v() >= 0, () -> "Negative UV on " + a.boxId());
            assertTrue(a.u() + aw <= AlienHeadArchetypes.ATLAS_WIDTH,
                    () -> "UV X overflow on " + a.boxId() + ": " + (a.u() + aw));
            assertTrue(a.v() + ah <= AlienHeadArchetypes.ATLAS_HEIGHT,
                    () -> "UV Y overflow on " + a.boxId() + ": " + (a.v() + ah));

            for (int j = i + 1; j < specs.size(); j++) {
                UvBoxSpec b = specs.get(j);
                int bw = b.uvWidth();
                int bh = b.uvHeight();
                boolean overlapsX = a.u() < b.u() + bw && b.u() < a.u() + aw;
                boolean overlapsY = a.v() < b.v() + bh && b.v() < a.v() + ah;
                assertFalse(overlapsX && overlapsY,
                        () -> String.format("UV overlap between %s [%d..%d, %d..%d] and %s [%d..%d, %d..%d]",
                                a.boxId(), a.u(), a.u() + aw, a.v(), a.v() + ah,
                                b.boxId(), b.u(), b.u() + bw, b.v(), b.v() + bh));
            }
        }
    }

    @Test
    void all30PhylumDemeanorCombosConfigureCleanlyWithSingleVisibleHeadAndPixelGoreSafety() {
        ModelPart root = AlienCreatureModel.createBodyLayer().bakeRoot();
        ModelPart head = root.getChild("body").getChild("neck_base").getChild("neck_upper").getChild("head");
        Map<HeadArchetype, ModelPart> groups = new EnumMap<>(HeadArchetype.class);
        for (HeadArchetype arch : HeadArchetype.values()) {
            groups.put(arch, head.getChild(arch.groupName()));
        }
        ModelPart sharedCrest = head.getChild("shared_crest");
        ModelPart hornLBase = head.getChild("horn_l_base");
        ModelPart hornLTip = hornLBase.getChild("horn_l_tip");
        ModelPart hornRBase = head.getChild("horn_r_base");
        ModelPart hornRTip = hornRBase.getChild("horn_r_tip");
        ModelPart antennaL = head.getChild("antenna_l");
        ModelPart antennaR = head.getChild("antenna_r");
        ModelPart frill = head.getChild("frill");
        ModelPart eyeStalkL = head.getChild("eyestalk_l");
        ModelPart eyeStalkR = head.getChild("eyestalk_r");

        AlienDimensionProfile profile = BookCipher.decryptCode("Rig Test", "rig_matrix_seed");
        AlienSpeciesGenome base = profile.faunaSpecies().get(0);

        Set<HeadArchetype> seenArchetypes = EnumSet.noneOf(HeadArchetype.class);
        for (Phylum phylum : Phylum.values()) {
            for (Demeanor demeanor : Demeanor.values()) {
                AlienSpeciesGenome g = withTaxonomy(base, phylum, demeanor);
                HeadArchetype active = AlienHeadArchetypes.configureHead(
                        g, head, groups,
                        sharedCrest, hornLBase, hornLTip, hornRBase, hornRTip,
                        antennaL, antennaR, frill, eyeStalkL, eyeStalkR,
                        42.0f, 15.0f, -5.0f, 0.0f, false, 0
                );
                seenArchetypes.add(active);

                int visibleCount = 0;
                for (Map.Entry<HeadArchetype, ModelPart> e : groups.entrySet()) {
                    if (e.getValue().visible) {
                        visibleCount++;
                        assertEquals(active, e.getKey());
                    }
                    assertFinitePose(e.getValue());
                    for (String childName : AlienHeadArchetypes.CONTRACT_CHILD_NAMES) {
                        assertFinitePose(e.getValue().getChild(childName));
                    }
                }
                assertEquals(1, visibleCount,
                        "Exactly 1 head archetype must be visible for " + phylum + " x " + demeanor);

                // PixelGore BodyPlan safety: active head cube count <= 10 (total rig <= 35 << 512)
                assertTrue(active.parts.size() <= 10,
                        "Active head cube count must stay compact for PixelGore BodyPlan");

                if (demeanor == Demeanor.FUGLY) {
                    ModelPart activeGroup = groups.get(active);
                    ModelPart earL = activeGroup.getChild("ear_l");
                    ModelPart earR = activeGroup.getChild("ear_r");
                    ModelPart eyeL = activeGroup.getChild("eye_l");
                    ModelPart eyeR = activeGroup.getChild("eye_r");
                    ModelPart fangL = activeGroup.getChild("fang_l");
                    ModelPart fangR = activeGroup.getChild("fang_r");
                    ModelPart snout = activeGroup.getChild("snout");
                    ModelPart jaw = activeGroup.getChild("jaw");
                    boolean asymmetric = (Math.abs(earL.xScale - earR.xScale) > 0.05f)
                            || (Math.abs(eyeL.xScale - eyeR.xScale) > 0.05f)
                            || (Math.abs(fangL.yScale - fangR.yScale) > 0.05f)
                            || (Math.abs(snout.yRot) > 0.02f)
                            || (Math.abs(jaw.zRot) > 0.02f)
                            || (Math.abs(activeGroup.zRot) > 0.02f);
                    assertTrue(asymmetric, "FUGLY demeanor must produce measurable facial asymmetry on " + active);
                }
            }
        }
        assertTrue(seenArchetypes.size() >= 14, "30 Phylum x Demeanor combos should exercise rich archetype diversity");
    }

    private static void assertFinitePose(ModelPart part) {
        assertTrue(Float.isFinite(part.x) && Float.isFinite(part.y) && Float.isFinite(part.z));
        assertTrue(Float.isFinite(part.xRot) && Float.isFinite(part.yRot) && Float.isFinite(part.zRot));
        assertTrue(Float.isFinite(part.xScale) && Float.isFinite(part.yScale) && Float.isFinite(part.zScale));
    }

    private static AlienSpeciesGenome withTaxonomy(AlienSpeciesGenome b, Phylum p, Demeanor d) {
        return new AlienSpeciesGenome(
                b.speciesIndex(), b.genomeSeed(), b.scientificName(), b.commonName(), b.ecologicalNote(),
                b.trophicRole(), b.bodyPlan(), b.jawType(), b.headAppendage(), b.armType(), b.tailType(),
                b.dorsalFeature(), b.skinPattern(), p, d, b.tamingMethod(),
                b.overallScale(), b.torsoLength(), b.torsoWidth(), b.torsoHeight(), b.neckLength(),
                b.headWidth(), b.headHeight(), b.headLength(), b.snoutLength(), b.eyeCount(),
                b.legCount(), b.legLength(), b.legThickness(), b.armLength(), b.armThickness(),
                b.tailLength(), b.tailThickness(),
                b.primaryBodyColor(), b.underbellyColor(), b.limbArmColor(),
                b.headAccentColor(), b.tailDorsalColor(), b.biolumEyeColor(), b.emissiveStrength(),
                b.maxHealth(), b.moveSpeed(), b.attackDamage(), b.preferredBiomeIndex(), b.hostSpeciesIndex(), b.nocturnal()
        );
    }
}
