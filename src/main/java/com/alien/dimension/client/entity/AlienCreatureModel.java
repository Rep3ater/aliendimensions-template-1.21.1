package com.alien.dimension.client.entity;

import com.alien.dimension.Aliendimensions;
import com.alien.dimension.client.entity.AlienHeadArchetypes.HeadArchetype;
import com.alien.dimension.core.AlienSpeciesGenome;
import com.alien.dimension.core.AlienSpeciesGenome.*;
import com.alien.dimension.entity.AlienCreatureEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Blockbench-grade articulated skeletal creature model on a zero-overlap 256x128 UV atlas.
 * Features:
 * - Split 2-segment organic torso (chest + tapered abdomen)
 * - 2-segment curved S-neck + 18 modular Phylum x Demeanor PixelGore-safe head archetypes
 * - 6 true 2-joint articulated legs (thigh -> bent knee shin + splayed clawed foot)
 * - 2-joint articulated raptorial arms & 2-panel folding veined wing membranes
 * - 4-segment smoothly tapering sinusoidal tail with sculpted club, rudder fluke, stinger, or plume
 */
public class AlienCreatureModel extends HierarchicalModel<AlienCreatureEntity> {

    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(Aliendimensions.MODID, "alien_creature"), "main");

    public static final List<AlienHeadArchetypes.UvBoxSpec> UV_SPECS = AlienHeadArchetypes.getAllUvSpecs();

    protected final ModelPart root;
    protected final ModelPart body;
    protected final ModelPart chest;
    protected final ModelPart abdomen;

    protected final ModelPart neckBase;
    protected final ModelPart neckUpper;
    protected final ModelPart head;
    protected final Map<HeadArchetype, ModelPart> headArchetypes = new EnumMap<>(HeadArchetype.class);

    protected final ModelPart sharedCrest;
    protected final ModelPart hornLBase, hornLTip;
    protected final ModelPart hornRBase, hornRTip;
    protected final ModelPart antennaL, antennaR;
    protected final ModelPart frill;
    protected final ModelPart eyeStalkL, eyeStalkR;

    protected final ModelPart dorsalPlates;
    protected final ModelPart dorsalSail;
    protected final ModelPart dorsalSpines;
    protected final ModelPart dorsalBulbs;

    // 6 Articulated 2-Joint Legs (thigh -> shin -> foot)
    protected final ModelPart legFL, shinFL;
    protected final ModelPart legFR, shinFR;
    protected final ModelPart legML, shinML;
    protected final ModelPart legMR, shinMR;
    protected final ModelPart legBL, shinBL;
    protected final ModelPart legBR, shinBR;

    // 2-Joint Arms & 2-Panel Folding Wings
    protected final ModelPart armL, forearmL;
    protected final ModelPart armR, forearmR;
    protected final ModelPart wingLInner, wingLOuter;
    protected final ModelPart wingRInner, wingROuter;

    // 4-Segment Tapered Tail
    protected final ModelPart tail1, tail2, tail3, tail4;
    protected final ModelPart tailClub, tailPlume, tailStinger;

    // Dedicated, intentionally clean Scavenger Ape rig. Kept alongside the procedural fauna rig
    // so existing entities keep their model while Scavenger summons render as their own species.
    protected final ModelPart scavenger;
    protected final ModelPart scavengerTorso, scavengerHead;
    protected final ModelPart scavengerArmL, scavengerForearmL, scavengerHandL;
    protected final ModelPart scavengerArmR, scavengerForearmR, scavengerHandR;
    protected final ModelPart scavengerLegL, scavengerShinL, scavengerLegR, scavengerShinR;
    protected final ModelPart scavengerTail, scavengerTailMid, scavengerTailTip;

    public AlienCreatureModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.chest = body.getChild("chest");
        this.abdomen = body.getChild("abdomen");

        this.neckBase = body.getChild("neck_base");
        this.neckUpper = neckBase.getChild("neck_upper");
        this.head = neckUpper.getChild("head");
        for (HeadArchetype arch : HeadArchetype.values()) {
            this.headArchetypes.put(arch, head.getChild(arch.groupName()));
        }

        this.sharedCrest = head.getChild("shared_crest");
        this.hornLBase = head.getChild("horn_l_base");
        this.hornLTip = hornLBase.getChild("horn_l_tip");
        this.hornRBase = head.getChild("horn_r_base");
        this.hornRTip = hornRBase.getChild("horn_r_tip");
        this.antennaL = head.getChild("antenna_l");
        this.antennaR = head.getChild("antenna_r");
        this.frill = head.getChild("frill");
        this.eyeStalkL = head.getChild("eyestalk_l");
        this.eyeStalkR = head.getChild("eyestalk_r");

        this.dorsalPlates = body.getChild("dorsal_plates");
        this.dorsalSail = body.getChild("dorsal_sail");
        this.dorsalSpines = body.getChild("dorsal_spines");
        this.dorsalBulbs = body.getChild("dorsal_bulbs");

        this.legFL = body.getChild("leg_fl"); this.shinFL = legFL.getChild("shin");
        this.legFR = body.getChild("leg_fr"); this.shinFR = legFR.getChild("shin");
        this.legML = body.getChild("leg_ml"); this.shinML = legML.getChild("shin");
        this.legMR = body.getChild("leg_mr"); this.shinMR = legMR.getChild("shin");
        this.legBL = body.getChild("leg_bl"); this.shinBL = legBL.getChild("shin");
        this.legBR = body.getChild("leg_br"); this.shinBR = legBR.getChild("shin");

        this.armL = body.getChild("arm_l"); this.forearmL = armL.getChild("forearm");
        this.armR = body.getChild("arm_r"); this.forearmR = armR.getChild("forearm");
        this.wingLInner = body.getChild("wing_l_inner"); this.wingLOuter = wingLInner.getChild("wing_l_outer");
        this.wingRInner = body.getChild("wing_r_inner"); this.wingROuter = wingRInner.getChild("wing_r_outer");

        this.tail1 = body.getChild("tail_1");
        this.tail2 = tail1.getChild("tail_2");
        this.tail3 = tail2.getChild("tail_3");
        this.tail4 = tail3.getChild("tail_4");
        this.tailClub = tail4.getChild("tail_club");
        this.tailPlume = tail4.getChild("tail_plume");
        this.tailStinger = tail4.getChild("tail_stinger");

        this.scavenger = root.getChild("scavenger");
        this.scavengerTorso = scavenger.getChild("ape_torso");
        this.scavengerHead = scavengerTorso.getChild("ape_head");
        this.scavengerArmL = scavengerTorso.getChild("ape_arm_l");
        this.scavengerForearmL = scavengerArmL.getChild("forearm");
        this.scavengerHandL = scavengerForearmL.getChild("hand");
        this.scavengerArmR = scavengerTorso.getChild("ape_arm_r");
        this.scavengerForearmR = scavengerArmR.getChild("forearm");
        this.scavengerHandR = scavengerForearmR.getChild("hand");
        this.scavengerLegL = scavenger.getChild("ape_leg_l");
        this.scavengerShinL = scavengerLegL.getChild("shin");
        this.scavengerLegR = scavenger.getChild("ape_leg_r");
        this.scavengerShinR = scavengerLegR.getChild("shin");
        this.scavengerTail = scavenger.getChild("ape_tail");
        this.scavengerTailMid = scavengerTail.getChild("tail_mid");
        this.scavengerTailTip = scavengerTailMid.getChild("tail_tip");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0.0f, 14.0f, 0.0f));

        // 1. TORSO (0..63, 0..31) — strictly disjoint boxes
        body.addOrReplaceChild("chest",
                CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.2f, -3.8f, -6.2f, 8.4f, 7.2f, 7.2f)
                        .texOffs(0, 15).addBox(-3.4f, -4.6f, -5.0f, 6.8f, 1.4f, 5.2f),
                PartPose.ZERO);

        body.addOrReplaceChild("abdomen",
                CubeListBuilder.create()
                        .texOffs(32, 0).addBox(-3.4f, -3.0f, 0.2f, 6.8f, 6.0f, 6.4f),
                PartPose.ZERO);

        // 2. CURVED 2-SEGMENT S-NECK & MODULAR HEAD GROUP (Neck & Shared Appendages in 64..127, 0..31)
        PartDefinition neckBase = body.addOrReplaceChild("neck_base",
                CubeListBuilder.create().texOffs(102, 0).addBox(-2.2f, -2.2f, -3.5f, 4.4f, 4.2f, 4.2f),
                PartPose.offset(0.0f, -1.6f, -5.8f));

        PartDefinition neckUpper = neckBase.addOrReplaceChild("neck_upper",
                CubeListBuilder.create().texOffs(86, 11).addBox(-1.8f, -1.9f, -3.2f, 3.6f, 3.6f, 3.8f),
                PartPose.offset(0.0f, -0.8f, -2.8f));

        // Head pivot (zero-cube parent hosting all 18 PixelGore-safe modular head_<archetype> groups)
        PartDefinition head = neckUpper.addOrReplaceChild("head",
                CubeListBuilder.create(),
                PartPose.offset(0.0f, -0.4f, -2.8f));

        AlienHeadArchetypes.buildHeadChildren(head);

        // Shared Head Appendages (disjoint slots in 64..127, 0..31)
        head.addOrReplaceChild("shared_crest",
                CubeListBuilder.create()
                        .texOffs(64, 0).addBox(-1.0f, -4.0f, -2.5f, 2.0f, 4.0f, 7.0f)
                        .texOffs(101, 11).addBox(-0.5f, -5.2f, 0.5f, 1.0f, 2.0f, 4.0f),
                PartPose.offsetAndRotation(0.0f, -2.5f, -1.0f, -0.22f, 0.0f, 0.0f));

        PartDefinition hornLB = head.addOrReplaceChild("horn_l_base",
                CubeListBuilder.create().texOffs(111, 11).addBox(-1.0f, -3.8f, -1.0f, 2.0f, 4.0f, 2.0f),
                PartPose.offsetAndRotation(2.2f, -2.6f, -1.6f, -0.45f, 0.0f, 0.55f));
        hornLB.addOrReplaceChild("horn_l_tip",
                CubeListBuilder.create().texOffs(119, 11).addBox(-0.5f, -3.6f, -0.5f, 1.0f, 4.0f, 1.0f),
                PartPose.offsetAndRotation(0.0f, -3.2f, 0.0f, 0.35f, 0.0f, -0.35f));

        PartDefinition hornRB = head.addOrReplaceChild("horn_r_base",
                CubeListBuilder.create().texOffs(111, 11).addBox(-1.0f, -3.8f, -1.0f, 2.0f, 4.0f, 2.0f),
                PartPose.offsetAndRotation(-2.2f, -2.6f, -1.6f, -0.45f, 0.0f, -0.55f));
        hornRB.addOrReplaceChild("horn_r_tip",
                CubeListBuilder.create().texOffs(119, 11).addBox(-0.5f, -3.6f, -0.5f, 1.0f, 4.0f, 1.0f),
                PartPose.offsetAndRotation(0.0f, -3.2f, 0.0f, 0.35f, 0.0f, 0.35f));

        head.addOrReplaceChild("antenna_l",
                CubeListBuilder.create().texOffs(82, 0).addBox(0.0f, -5.0f, -2.5f, 0.0f, 5.0f, 5.0f),
                PartPose.offsetAndRotation(1.4f, -2.8f, -3.8f, 0.48f, 0.0f, 0.32f));
        head.addOrReplaceChild("antenna_r",
                CubeListBuilder.create().texOffs(92, 0).addBox(0.0f, -5.0f, -2.5f, 0.0f, 5.0f, 5.0f),
                PartPose.offsetAndRotation(-1.4f, -2.8f, -3.8f, 0.48f, 0.0f, -0.32f));

        head.addOrReplaceChild("frill",
                CubeListBuilder.create()
                        .texOffs(64, 11).addBox(-5.0f, -5.0f, -0.5f, 10.0f, 7.0f, 1.0f)
                        .texOffs(76, 19).addBox(-4.0f, -6.4f, -0.5f, 8.0f, 2.0f, 1.0f),
                PartPose.offsetAndRotation(0.0f, -1.0f, 0.7f, -0.30f, 0.0f, 0.0f));

        head.addOrReplaceChild("eyestalk_l",
                CubeListBuilder.create()
                        .texOffs(72, 19).addBox(-0.5f, -3.0f, -0.5f, 1.0f, 3.0f, 1.0f)
                        .texOffs(64, 19).addBox(-1.0f, -4.4f, -1.0f, 2.0f, 2.0f, 2.0f),
                PartPose.offsetAndRotation(2.0f, -2.8f, -3.5f, 0.15f, 0.0f, 0.38f));
        head.addOrReplaceChild("eyestalk_r",
                CubeListBuilder.create()
                        .texOffs(72, 19).addBox(-0.5f, -3.0f, -0.5f, 1.0f, 3.0f, 1.0f)
                        .texOffs(64, 19).addBox(-1.0f, -4.4f, -1.0f, 2.0f, 2.0f, 2.0f),
                PartPose.offsetAndRotation(-2.0f, -2.8f, -3.5f, 0.15f, 0.0f, -0.38f));

        // 3. DORSAL FEATURES (64..127, 32..75) — strictly disjoint
        body.addOrReplaceChild("dorsal_plates",
                CubeListBuilder.create()
                        .texOffs(106, 57).addBox(-3.6f, -5.4f, -5.0f, 7.2f, 2.0f, 3.2f)
                        .texOffs(84, 57).addBox(-3.8f, -5.8f, -1.2f, 7.6f, 2.2f, 3.4f)
                        .texOffs(88, 64).addBox(-3.0f, -5.0f, 2.6f, 6.0f, 1.8f, 3.0f),
                PartPose.ZERO);

        body.addOrReplaceChild("dorsal_sail",
                CubeListBuilder.create()
                        .texOffs(64, 32).addBox(-0.55f, -9.8f, -4.8f, 1.1f, 6.8f, 9.8f)
                        .texOffs(81, 49).addBox(-0.85f, -10.4f, -3.0f, 1.7f, 1.0f, 6.2f),
                PartPose.ZERO);

        body.addOrReplaceChild("dorsal_spines",
                CubeListBuilder.create()
                        .texOffs(76, 64).addBox(-0.7f, -7.2f, -4.4f, 1.4f, 4.2f, 1.4f)
                        .texOffs(78, 57).addBox(-0.7f, -8.4f, -1.2f, 1.4f, 5.4f, 1.4f)
                        .texOffs(82, 64).addBox(-0.7f, -6.8f, 2.0f, 1.4f, 3.8f, 1.4f),
                PartPose.ZERO);

        body.addOrReplaceChild("dorsal_bulbs",
                CubeListBuilder.create()
                        .texOffs(106, 64).addBox(-2.4f, -6.0f, -4.0f, 2.0f, 2.5f, 2.0f)
                        .texOffs(106, 64).addBox(0.4f, -6.0f, -4.0f, 2.0f, 2.5f, 2.0f)
                        .texOffs(114, 64).addBox(-2.0f, -5.6f, 0.8f, 1.8f, 2.3f, 1.8f)
                        .texOffs(114, 64).addBox(0.2f, -5.6f, 0.8f, 1.8f, 2.3f, 1.8f),
                PartPose.ZERO);

        // 4. LIMBS & WINGS (0..63, 32..63) — strictly disjoint
        addArticulatedLeg(body, "leg_fl", 3.4f, 2.0f, -4.2f);
        addArticulatedLeg(body, "leg_fr", -3.4f, 2.0f, -4.2f);
        addArticulatedLeg(body, "leg_ml", 3.8f, 2.0f, 0.0f);
        addArticulatedLeg(body, "leg_mr", -3.8f, 2.0f, 0.0f);
        addArticulatedLeg(body, "leg_bl", 3.2f, 2.0f, 4.2f);
        addArticulatedLeg(body, "leg_br", -3.2f, 2.0f, 4.2f);

        addArticulatedArm(body, "arm_l", 4.2f, -0.4f, -4.4f);
        addArticulatedArm(body, "arm_r", -4.2f, -0.4f, -4.4f);

        PartDefinition wLI = body.addOrReplaceChild("wing_l_inner",
                CubeListBuilder.create()
                        .texOffs(12, 32).addBox(0.0f, -0.6f, -3.2f, 7.5f, 1.0f, 6.8f),
                PartPose.offset(3.8f, -2.2f, -2.2f));
        wLI.addOrReplaceChild("wing_l_outer",
                CubeListBuilder.create()
                        .texOffs(0, 41).addBox(0.0f, -0.4f, -2.8f, 8.5f, 0.8f, 5.4f),
                PartPose.offset(7.2f, 0.0f, 0.2f));

        PartDefinition wRI = body.addOrReplaceChild("wing_r_inner",
                CubeListBuilder.create()
                        .texOffs(12, 32).addBox(-7.5f, -0.6f, -3.2f, 7.5f, 1.0f, 6.8f),
                PartPose.offset(-3.8f, -2.2f, -2.2f));
        wRI.addOrReplaceChild("wing_r_outer",
                CubeListBuilder.create()
                        .texOffs(0, 41).addBox(-8.5f, -0.4f, -2.8f, 8.5f, 0.8f, 5.4f),
                PartPose.offset(-7.2f, 0.0f, 0.2f));

        // 5. 4-SEGMENT TAPERED TAIL (64..127, 32..75) — strictly disjoint
        PartDefinition t1 = body.addOrReplaceChild("tail_1",
                CubeListBuilder.create().texOffs(86, 32).addBox(-2.1f, -2.0f, 0.0f, 4.2f, 4.0f, 5.2f),
                PartPose.offset(0.0f, -0.5f, 6.0f));
        PartDefinition t2 = t1.addOrReplaceChild("tail_2",
                CubeListBuilder.create().texOffs(64, 49).addBox(-1.6f, -1.5f, 0.0f, 3.2f, 3.0f, 5.0f),
                PartPose.offset(0.0f, 0.1f, 4.8f));
        PartDefinition t3 = t2.addOrReplaceChild("tail_3",
                CubeListBuilder.create().texOffs(64, 57).addBox(-1.1f, -1.1f, 0.0f, 2.2f, 2.2f, 4.8f),
                PartPose.offset(0.0f, 0.1f, 4.6f));
        PartDefinition t4 = t3.addOrReplaceChild("tail_4",
                CubeListBuilder.create().texOffs(64, 64).addBox(-0.75f, -0.75f, 0.0f, 1.5f, 1.5f, 4.4f),
                PartPose.offset(0.0f, 0.0f, 4.4f));

        t4.addOrReplaceChild("tail_club",
                CubeListBuilder.create()
                        .texOffs(105, 32).addBox(-2.4f, -1.8f, 2.8f, 4.8f, 3.6f, 4.0f)
                        .texOffs(72, 70).addBox(-3.2f, -0.8f, 3.8f, 6.4f, 1.6f, 1.8f),
                PartPose.ZERO);
        t4.addOrReplaceChild("tail_plume",
                CubeListBuilder.create()
                        .texOffs(97, 49).addBox(-3.0f, -0.4f, 2.2f, 6.0f, 0.8f, 5.5f),
                PartPose.ZERO);
        t4.addOrReplaceChild("tail_stinger",
                CubeListBuilder.create()
                        .texOffs(64, 70).addBox(-0.9f, -2.4f, 2.4f, 1.8f, 2.8f, 2.2f)
                        .texOffs(89, 70).addBox(-0.45f, -4.6f, 1.6f, 0.9f, 2.8f, 1.0f),
                PartPose.ZERO);

        addScavengerApe(root);

        return LayerDefinition.create(mesh, AlienHeadArchetypes.ATLAS_WIDTH, AlienHeadArchetypes.ATLAS_HEIGHT);
    }

    /** Builds the compact, readable Blockbench target silhouette on the shared 64x64 atlas tile. */
    private static void addScavengerApe(PartDefinition root) {
        PartDefinition ape = root.addOrReplaceChild("scavenger", CubeListBuilder.create(),
                PartPose.offset(0.0f, 24.0f, 0.0f));

        PartDefinition torso = ape.addOrReplaceChild("ape_torso",
                CubeListBuilder.create()
                        // Tapered, forward-set chest and narrow waist
                        .texOffs(0, 0).addBox(-4.3f, -7.0f, -5.8f, 8.6f, 8.0f, 8.0f)
                        .texOffs(0, 18).addBox(-2.8f, -0.8f, -1.8f, 5.6f, 5.0f, 5.0f)
                        // One coherent ruff around the neck and shoulder line
                        .texOffs(0, 28).addBox(-5.0f, -8.0f, -5.0f, 10.0f, 5.2f, 7.0f)
                        .texOffs(36, 0).addBox(-4.2f, -8.8f, 0.0f, 8.4f, 2.8f, 4.4f)
                        // Small, attached spine ridge instead of loose splinter clutter
                        .texOffs(38, 18).addBox(-3.2f, -9.6f, 1.0f, 6.4f, 2.4f, 2.0f),
                PartPose.offsetAndRotation(0.0f, -14.0f, 0.0f, -0.30f, 0.0f, 0.0f));

        PartDefinition head = torso.addOrReplaceChild("ape_head",
                CubeListBuilder.create()
                        .texOffs(0, 40).addBox(-3.0f, -3.0f, -2.8f, 6.0f, 6.0f, 5.6f)
                        .texOffs(20, 40).addBox(-2.0f, -1.6f, -5.0f, 4.0f, 3.0f, 2.6f)
                        .texOffs(24, 40).addBox(-2.0f, 1.0f, -4.8f, 4.0f, 1.0f, 2.0f),
                PartPose.offset(0.0f, -7.2f, -4.2f));
        // Separate bone-white mask plane, with red geometry details and dark recessed eyes.
        head.addOrReplaceChild("ape_mask",
                CubeListBuilder.create().texOffs(128, 0).addBox(-3.25f, -3.1f, -5.25f, 6.5f, 6.1f, 0.8f),
                PartPose.ZERO);
        head.addOrReplaceChild("mask_eye_l",
                CubeListBuilder.create().texOffs(0, 0).addBox(-2.1f, -0.8f, -5.55f, 1.25f, 1.35f, 0.25f),
                PartPose.ZERO);
        head.addOrReplaceChild("mask_eye_r",
                CubeListBuilder.create().texOffs(0, 0).addBox(0.85f, -0.8f, -5.55f, 1.25f, 1.35f, 0.25f),
                PartPose.ZERO);
        head.addOrReplaceChild("mask_red_brow",
                CubeListBuilder.create().texOffs(128, 0).addBox(-2.1f, -2.5f, -5.58f, 4.2f, 0.55f, 0.12f),
                PartPose.ZERO);
        head.addOrReplaceChild("ear_l",
                CubeListBuilder.create().texOffs(24, 48).addBox(-4.5f, -1.8f, -1.0f, 1.5f, 2.2f, 2.0f),
                PartPose.offsetAndRotation(0.0f, 0.0f, 0.0f, 0.0f, 0.0f, -0.2f));
        head.addOrReplaceChild("ear_r",
                CubeListBuilder.create().texOffs(24, 48).addBox(3.0f, -1.8f, -1.0f, 1.5f, 2.2f, 2.0f),
                PartPose.offsetAndRotation(0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.2f));

        PartDefinition hornL = head.addOrReplaceChild("ape_horn_l",
                CubeListBuilder.create().texOffs(192, 0).addBox(-0.75f, -7.0f, -0.5f, 1.5f, 7.0f, 1.0f),
                PartPose.offsetAndRotation(1.9f, -2.8f, 0.0f, -0.08f, 0.0f, -0.16f));
        hornL.addOrReplaceChild("fork",
                CubeListBuilder.create().texOffs(208, 0).addBox(-0.45f, -3.2f, -0.45f, 0.9f, 3.2f, 0.9f),
                PartPose.offsetAndRotation(-0.35f, -4.4f, 0.0f, 0.0f, 0.0f, -0.72f));
        PartDefinition hornR = head.addOrReplaceChild("ape_horn_r",
                CubeListBuilder.create().texOffs(192, 0).addBox(-0.75f, -6.0f, -0.5f, 1.5f, 6.0f, 1.0f),
                PartPose.offsetAndRotation(-1.9f, -2.8f, 0.0f, -0.04f, 0.0f, 0.12f));
        hornR.addOrReplaceChild("fork",
                CubeListBuilder.create().texOffs(208, 0).addBox(-0.45f, -2.8f, -0.45f, 0.9f, 2.8f, 0.9f),
                PartPose.offsetAndRotation(0.35f, -3.8f, 0.0f, 0.0f, 0.0f, 0.65f));

        PartDefinition armL = torso.addOrReplaceChild("ape_arm_l",
                CubeListBuilder.create().texOffs(32, 32).addBox(-4.0f, -1.0f, -1.1f, 4.0f, 2.0f, 2.2f),
                PartPose.offset(-4.1f, -4.8f, -2.6f));
        PartDefinition forearmL = armL.addOrReplaceChild("forearm",
                CubeListBuilder.create().texOffs(42, 32).addBox(-0.85f, 0.0f, -0.85f, 1.7f, 5.5f, 1.7f),
                PartPose.offset(-3.6f, 0.0f, -0.3f));
        PartDefinition handL = forearmL.addOrReplaceChild("hand",
                CubeListBuilder.create()
                        .texOffs(48, 32).addBox(-1.35f, 4.8f, -1.2f, 2.7f, 2.0f, 2.4f)
                        .texOffs(40, 40).addBox(-1.3f, 6.1f, -1.25f, 0.65f, 2.4f, 0.7f)
                        .texOffs(40, 40).addBox(-0.3f, 6.2f, -1.25f, 0.65f, 2.5f, 0.7f)
                        .texOffs(40, 40).addBox(0.7f, 6.1f, -1.25f, 0.65f, 2.4f, 0.7f),
                PartPose.offset(0.0f, 5.2f, 0.0f));
        handL.addOrReplaceChild("spear",
                CubeListBuilder.create()
                        .texOffs(56, 0).addBox(-0.45f, -23.0f, -0.45f, 0.9f, 31.0f, 0.9f)
                        .texOffs(192, 16).addBox(-1.1f, -27.0f, -0.8f, 2.2f, 4.2f, 1.6f),
                PartPose.offset(0.0f, 6.0f, 0.0f));

        PartDefinition armR = torso.addOrReplaceChild("ape_arm_r",
                CubeListBuilder.create().texOffs(32, 32).addBox(-1.0f, 0.0f, -1.0f, 2.0f, 7.0f, 2.0f),
                PartPose.offset(4.1f, -4.8f, -1.6f));
        PartDefinition forearmR = armR.addOrReplaceChild("forearm",
                CubeListBuilder.create().texOffs(40, 40).addBox(-0.8f, 0.0f, -0.8f, 1.6f, 9.0f, 1.6f),
                PartPose.offset(0.2f, 6.5f, -0.4f));
        forearmR.addOrReplaceChild("hand",
                CubeListBuilder.create()
                        .texOffs(48, 32).addBox(-1.2f, 7.8f, -1.2f, 2.4f, 2.2f, 2.4f)
                        .texOffs(40, 40).addBox(-1.2f, 9.5f, -1.15f, 0.6f, 3.0f, 0.65f)
                        .texOffs(40, 40).addBox(-0.3f, 9.7f, -1.15f, 0.6f, 3.2f, 0.65f)
                        .texOffs(40, 40).addBox(0.6f, 9.5f, -1.15f, 0.6f, 3.0f, 0.65f),
                PartPose.offset(0.0f, 8.6f, 0.0f));

        PartDefinition legL = ape.addOrReplaceChild("ape_leg_l",
                CubeListBuilder.create().texOffs(0, 52).addBox(-1.35f, 0.0f, -1.4f, 2.7f, 5.0f, 2.8f),
                PartPose.offset(-2.35f, -10.5f, 1.2f));
        PartDefinition shinL = legL.addOrReplaceChild("shin",
                CubeListBuilder.create().texOffs(12, 52).addBox(-1.0f, 0.0f, -1.0f, 2.0f, 5.2f, 2.0f),
                PartPose.offsetAndRotation(0.0f, 4.6f, 0.4f, -0.55f, 0.0f, 0.08f));
        shinL.addOrReplaceChild("foot",
                CubeListBuilder.create()
                        .texOffs(22, 52).addBox(-1.5f, 4.4f, -2.7f, 3.0f, 1.5f, 4.4f)
                        .texOffs(32, 52).addBox(-1.35f, 5.0f, -4.2f, 0.7f, 0.8f, 1.6f)
                        .texOffs(32, 52).addBox(-0.35f, 5.0f, -4.4f, 0.7f, 0.8f, 1.8f)
                        .texOffs(32, 52).addBox(0.65f, 5.0f, -4.2f, 0.7f, 0.8f, 1.6f),
                PartPose.ZERO);

        PartDefinition legR = ape.addOrReplaceChild("ape_leg_r",
                CubeListBuilder.create().texOffs(0, 52).addBox(-1.35f, 0.0f, -1.4f, 2.7f, 5.0f, 2.8f),
                PartPose.offset(2.35f, -10.5f, 1.2f));
        PartDefinition shinR = legR.addOrReplaceChild("shin",
                CubeListBuilder.create().texOffs(12, 52).addBox(-1.0f, 0.0f, -1.0f, 2.0f, 5.2f, 2.0f),
                PartPose.offsetAndRotation(0.0f, 4.6f, 0.4f, -0.45f, 0.0f, -0.08f));
        shinR.addOrReplaceChild("foot",
                CubeListBuilder.create()
                        .texOffs(22, 52).addBox(-1.5f, 4.4f, -2.7f, 3.0f, 1.5f, 4.4f)
                        .texOffs(32, 52).addBox(-1.35f, 5.0f, -4.2f, 0.7f, 0.8f, 1.6f)
                        .texOffs(32, 52).addBox(-0.35f, 5.0f, -4.4f, 0.7f, 0.8f, 1.8f)
                        .texOffs(32, 52).addBox(0.65f, 5.0f, -4.2f, 0.7f, 0.8f, 1.6f),
                PartPose.ZERO);

        PartDefinition tail = ape.addOrReplaceChild("ape_tail",
                CubeListBuilder.create().texOffs(36, 48).addBox(-1.0f, -1.0f, 0.0f, 2.0f, 2.0f, 4.0f),
                PartPose.offset(0.0f, -10.5f, 3.2f));
        PartDefinition tailMid = tail.addOrReplaceChild("tail_mid",
                CubeListBuilder.create().texOffs(42, 48).addBox(-0.8f, -0.8f, 0.0f, 1.6f, 1.6f, 4.0f),
                PartPose.offset(0.0f, 0.5f, 3.8f));
        tailMid.addOrReplaceChild("tail_tip",
                CubeListBuilder.create().texOffs(48, 48).addBox(-0.6f, -0.6f, 0.0f, 1.2f, 1.2f, 3.5f),
                PartPose.offset(0.0f, 0.5f, 3.8f));
    }

    private static void addArticulatedLeg(PartDefinition body, String name, float ox, float oy, float oz) {
        PartDefinition thigh = body.addOrReplaceChild(name,
                CubeListBuilder.create().texOffs(0, 32).addBox(-1.45f, 0.0f, -1.55f, 2.9f, 5.2f, 3.1f),
                PartPose.offset(ox, oy, oz));
        thigh.addOrReplaceChild("shin",
                CubeListBuilder.create()
                        .texOffs(41, 32).addBox(-1.05f, 0.0f, -1.1f, 2.1f, 5.2f, 2.2f)
                        .texOffs(49, 41).addBox(-1.35f, 4.4f, -2.3f, 2.7f, 1.1f, 3.2f),
                PartPose.offset(0.0f, 4.8f, 0.2f));
    }

    private static void addArticulatedArm(PartDefinition body, String name, float ox, float oy, float oz) {
        PartDefinition upper = body.addOrReplaceChild(name,
                CubeListBuilder.create().texOffs(28, 41).addBox(-1.05f, 0.0f, -1.1f, 2.1f, 4.4f, 2.2f),
                PartPose.offset(ox, oy, oz));
        upper.addOrReplaceChild("forearm",
                CubeListBuilder.create()
                        .texOffs(37, 41).addBox(-0.85f, 0.0f, -3.6f, 1.7f, 1.5f, 4.2f)
                        .texOffs(0, 48).addBox(-0.55f, 0.6f, -5.2f, 1.1f, 1.4f, 2.2f),
                PartPose.offset(0.0f, 4.0f, 0.0f));
    }

    @Override
    public ModelPart root() {
        return root;
    }

    /**
     * Resets all non-head skeleton transforms so shared model instances (renderer & scanner preview)
     * never leak poses between different species.
     */
    protected void resetPartDefaults() {
        body.resetPose();
        chest.resetPose();
        abdomen.resetPose();
        neckBase.resetPose();
        neckUpper.resetPose();
        head.resetPose();

        dorsalPlates.resetPose();
        dorsalSail.resetPose();
        dorsalSpines.resetPose();
        dorsalBulbs.resetPose();

        legFL.resetPose(); shinFL.resetPose();
        legFR.resetPose(); shinFR.resetPose();
        legML.resetPose(); shinML.resetPose();
        legMR.resetPose(); shinMR.resetPose();
        legBL.resetPose(); shinBL.resetPose();
        legBR.resetPose(); shinBR.resetPose();

        armL.resetPose(); forearmL.resetPose();
        armR.resetPose(); forearmR.resetPose();
        wingLInner.resetPose(); wingLOuter.resetPose();
        wingRInner.resetPose(); wingROuter.resetPose();

        tail1.resetPose(); tail2.resetPose(); tail3.resetPose(); tail4.resetPose();
        tailClub.resetPose(); tailPlume.resetPose(); tailStinger.resetPose();
    }

    @Override
    public void setupAnim(AlienCreatureEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float netHeadPitch) {
        boolean isScavenger = entity.isScavengerApe();
        body.visible = !isScavenger;
        scavenger.visible = isScavenger;
        if (isScavenger) {
            setupScavengerAnimation(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, netHeadPitch);
            return;
        }
        resetPartDefaults();
        AlienSpeciesGenome g = entity.getGenome();

        float basePitch = applyBodyPosture(entity, g, limbSwing, limbSwingAmount, ageInTicks);
        float grazeDip = entity.getGrazingTicks() > 0 ? 0.58f + Mth.sin(ageInTicks * 0.55f) * 0.10f : 0.0f;

        applyHeadArchetypeAndDemeanor(entity, g, ageInTicks, netHeadYaw, netHeadPitch, basePitch, grazeDip);
        applyDorsalLimbsWingsAndTail(entity, g, limbSwing, limbSwingAmount, ageInTicks, basePitch);
        applyIdleMicroAnimations(entity, g, ageInTicks);
    }

    private void setupScavengerAnimation(AlienCreatureEntity entity, float limbSwing, float limbSwingAmount,
                                         float ageInTicks, float netHeadYaw, float netHeadPitch) {
        scavenger.resetPose();
        scavengerTorso.resetPose();
        scavengerHead.resetPose();
        scavengerArmL.resetPose(); scavengerForearmL.resetPose(); scavengerHandL.resetPose();
        scavengerArmR.resetPose(); scavengerForearmR.resetPose(); scavengerHandR.resetPose();
        scavengerLegL.resetPose(); scavengerShinL.resetPose();
        scavengerLegR.resetPose(); scavengerShinR.resetPose();
        scavengerTail.resetPose(); scavengerTailMid.resetPose(); scavengerTailTip.resetPose();

        float walk = Mth.clamp(limbSwingAmount, 0.0f, 1.0f);
        float step = Mth.sin(limbSwing * 0.62f);
        float breath = Mth.sin(ageInTicks * 0.08f) * 0.025f;
        scavengerTorso.xRot = -0.30f + breath - step * walk * 0.045f;
        scavengerTorso.yRot = Mth.sin(ageInTicks * 0.037f) * 0.025f;
        scavengerHead.xRot = netHeadPitch * Mth.DEG_TO_RAD * 0.45f;
        scavengerHead.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.55f
                + Mth.sin(ageInTicks * 0.031f) * 0.035f;
        scavengerHead.getChild("ear_l").zRot = -0.20f + Mth.sin(ageInTicks * 0.13f) * 0.035f;
        scavengerHead.getChild("ear_r").zRot = 0.20f + Mth.sin(ageInTicks * 0.11f + 1.7f) * 0.035f;

        // One arm keeps the spear close; the opposite arm hangs long and swings cautiously.
        scavengerArmL.zRot = -0.06f + step * walk * 0.05f;
        scavengerForearmL.zRot = -0.10f + Mth.sin(ageInTicks * 0.07f) * 0.025f;
        scavengerArmR.xRot = step * walk * 0.10f;
        scavengerForearmR.xRot = Math.max(0.0f, -step) * walk * 0.08f;

        scavengerLegL.xRot = -0.30f + step * walk * 0.30f;
        scavengerShinL.xRot = -0.55f + Math.max(0.0f, -step) * walk * 0.18f;
        scavengerLegR.xRot = -0.25f - step * walk * 0.30f;
        scavengerShinR.xRot = -0.48f + Math.max(0.0f, step) * walk * 0.18f;
        scavengerTail.yRot = Mth.sin(ageInTicks * 0.08f) * 0.12f;
        scavengerTailMid.yRot = Mth.sin(ageInTicks * 0.09f + 0.8f) * 0.16f;
        scavengerTailTip.yRot = Mth.sin(ageInTicks * 0.10f + 1.5f) * 0.18f;

        if (entity.getBehaviorState() == AlienCreatureEntity.BehaviorState.THREAT_DISPLAY) {
            scavengerTorso.y -= 2.0f;
            scavengerTorso.xRot = -0.48f;
            scavengerArmL.zRot = -0.45f;
            scavengerArmR.zRot = 0.62f;
            scavengerHead.xRot -= 0.12f;
        }
    }

    protected float applyBodyPosture(AlienCreatureEntity entity, AlienSpeciesGenome g,
                                     float limbSwing, float limbSwingAmount, float ageInTicks) {
        float legHeightPx = g.legCount() == 0 ? 1.5f : (9.8f * g.legLength());
        float bodyY = 24.0f - legHeightPx - (2.4f * g.torsoHeight());
        if (entity.isLatched()) bodyY += 4.2f;
        body.setPos(0.0f, bodyY, 0.0f);

        float breath = 1.0f + Mth.sin(ageInTicks * 0.11f) * 0.032f;
        chest.xScale = g.torsoWidth() * breath * (g.bodyPlan() == BodyPlan.STOUT_GRAZER ? 1.12f : 1.0f);
        chest.yScale = g.torsoHeight() * breath;
        chest.zScale = g.torsoLength() * 0.96f;

        abdomen.xScale = g.torsoWidth() * (g.bodyPlan() == BodyPlan.HEXAPOD_STALKER ? 1.18f : 0.88f);
        abdomen.yScale = g.torsoHeight() * (g.bodyPlan() == BodyPlan.HEXAPOD_STALKER ? 1.08f : 0.90f);
        abdomen.zScale = g.torsoLength() * 1.04f;
        abdomen.z = 0.2f * g.torsoLength();

        boolean isApe = (AlienHeadArchetypes.selectArchetype(g) == HeadArchetype.MAMMAL_APE_PRIMATE);

        float basePitch = switch (g.bodyPlan()) {
            case BIPED_STRIDER -> isApe ? 0.35f : -0.32f; // Knuckle-walking forward pitch for apes
            case AERIAL_GLIDER -> -0.14f;
            case HEXAPOD_STALKER -> 0.06f;
            default -> isApe ? 0.22f : 0.0f;
        };
        body.xRot = basePitch;
        body.yRot = (g.bodyPlan() == BodyPlan.SERPENTINE_CRAWLER)
                ? Mth.sin(limbSwing * 0.9f) * 0.24f * limbSwingAmount : 0.0f;
        abdomen.yRot = (g.bodyPlan() == BodyPlan.SERPENTINE_CRAWLER)
                ? -Mth.sin(limbSwing * 0.9f - 0.7f) * 0.22f * limbSwingAmount : 0.0f;
        return basePitch;
    }

    protected void applyHeadArchetypeAndDemeanor(AlienCreatureEntity entity, AlienSpeciesGenome g,
                                                 float ageInTicks, float netHeadYaw, float netHeadPitch,
                                                 float basePitch, float grazeDip) {
        float frontZ = -5.8f * g.torsoLength();
        float topY = -2.2f * g.torsoHeight();
        neckBase.setPos(0.0f, topY * 0.7f, frontZ);
        neckBase.zScale = Math.max(0.5f, g.neckLength() * 0.78f);
        neckUpper.zScale = Math.max(0.5f, g.neckLength() * 0.78f);
        neckUpper.setPos(0.0f, -0.9f, -2.8f * neckBase.zScale);

        float smartUpright = g.demeanor() == Demeanor.SMART ? -0.16f : (g.demeanor() == Demeanor.SCARY ? 0.10f : 0.0f);
        neckBase.xRot = -0.25f - basePitch * 0.5f + grazeDip * 0.65f + smartUpright;
        neckUpper.xRot = 0.28f + grazeDip * 0.35f - smartUpright * 0.5f;

        head.setPos(0.0f, -0.3f, -2.6f * neckUpper.zScale);
        AlienHeadArchetypes.configureHead(
                g, head, headArchetypes,
                sharedCrest, hornLBase, hornLTip, hornRBase, hornRTip,
                antennaL, antennaR, frill, eyeStalkL, eyeStalkR,
                ageInTicks, netHeadYaw, netHeadPitch, grazeDip,
                entity.swinging, entity.getGrazingTicks()
        );
    }

    protected void applyDorsalLimbsWingsAndTail(AlienCreatureEntity entity, AlienSpeciesGenome g,
                                                float limbSwing, float limbSwingAmount,
                                                float ageInTicks, float basePitch) {
        float topY = -2.2f * g.torsoHeight();
        boolean isApe = (AlienHeadArchetypes.selectArchetype(g) == HeadArchetype.MAMMAL_APE_PRIMATE);

        dorsalPlates.visible = !isApe && g.dorsalFeature() == DorsalFeature.ARMOR_PLATES;
        dorsalSail.visible = !isApe && g.dorsalFeature() == DorsalFeature.THERMAL_SAIL;
        dorsalSpines.visible = isApe || g.dorsalFeature() == DorsalFeature.SPINE_RIDGE;
        dorsalBulbs.visible = !isApe && (g.dorsalFeature() == DorsalFeature.BIOLUM_BULBS || g.dorsalFeature() == DorsalFeature.SPORE_SACS);
        dorsalPlates.y = dorsalSail.y = dorsalSpines.y = dorsalBulbs.y = topY + 2.0f;
        dorsalPlates.zScale = dorsalSail.zScale = dorsalSpines.zScale = dorsalBulbs.zScale = g.torsoLength() * 0.95f;

        float hipX = 3.3f * g.torsoWidth();
        float hipY = 2.0f * g.torsoHeight();
        float frontLegZ = -3.9f * g.torsoLength();
        float backLegZ = 4.0f * g.torsoLength();

        if (isApe) {
            legBL.visible = legBR.visible = true;
            legFL.visible = legFR.visible = false;
            legML.visible = legMR.visible = false;
        } else {
            legBL.visible = legBR.visible = g.legCount() >= 2;
            legFL.visible = legFR.visible = g.legCount() >= 4;
            legML.visible = legMR.visible = g.legCount() >= 6;
        }

        ModelPart[] thighs = {legFL, legFR, legML, legMR, legBL, legBR};
        ModelPart[] shins = {shinFL, shinFR, shinML, shinMR, shinBL, shinBR};
        for (int i = 0; i < thighs.length; i++) {
            thighs[i].xScale = g.legThickness();
            thighs[i].yScale = g.legLength();
            thighs[i].zScale = g.legThickness();
            shins[i].xScale = 0.92f;
            shins[i].yScale = 1.0f;
            shins[i].zScale = 0.92f;
        }

        if (isApe || g.legCount() == 2) {
            legBL.setPos(hipX * 0.75f, hipY, 0.4f);
            legBR.setPos(-hipX * 0.75f, hipY, 0.4f);
        } else {
            legFL.setPos(hipX, hipY, frontLegZ);
            legFR.setPos(-hipX, hipY, frontLegZ);
            legML.setPos(hipX * 1.12f, hipY, 0.0f);
            legMR.setPos(-hipX * 1.12f, hipY, 0.0f);
            legBL.setPos(hipX * 0.94f, hipY, backLegZ);
            legBR.setPos(-hipX * 0.94f, hipY, backLegZ);
        }

        float phaseA = Mth.cos(limbSwing * 0.6662f) * limbSwingAmount;
        float phaseB = Mth.cos(limbSwing * 0.6662f + Mth.PI) * limbSwingAmount;

        if (g.bodyPlan() == BodyPlan.HEXAPOD_STALKER && !isApe) {
            animateHexapodLeg(legFL, shinFL, phaseA, true);
            animateHexapodLeg(legFR, shinFR, phaseB, false);
            animateHexapodLeg(legML, shinML, phaseB, true);
            animateHexapodLeg(legMR, shinMR, phaseA, false);
            animateHexapodLeg(legBL, shinBL, phaseA, true);
            animateHexapodLeg(legBR, shinBR, phaseB, false);
        } else if (isApe || g.legCount() == 2) {
            animateDigitigradeLeg(legBL, shinBL, phaseA, basePitch);
            animateDigitigradeLeg(legBR, shinBR, phaseB, basePitch);
        } else {
            animateQuadrupedLeg(legFL, shinFL, phaseA, true);
            animateQuadrupedLeg(legFR, shinFR, phaseB, true);
            animateQuadrupedLeg(legBL, shinBL, phaseB, false);
            animateQuadrupedLeg(legBR, shinBR, phaseA, false);
        }

        boolean showWings = !isApe && g.armType() == ArmType.WING_MEMBRANES;
        boolean showArms = isApe || (g.armType() != ArmType.NONE && !showWings);
        armL.visible = armR.visible = showArms;
        wingLInner.visible = wingRInner.visible = showWings;

        if (showArms) {
            armL.setPos(hipX * 1.02f, -0.6f, -3.4f);
            armR.setPos(-hipX * 1.02f, -0.6f, -3.4f);
            armL.xScale = armR.xScale = g.armThickness() * (isApe ? 1.15f : 1.0f);
            armL.yScale = armR.yScale = g.armLength() * (isApe ? 1.35f : 1.0f);
            armL.zScale = armR.zScale = g.armThickness() * (isApe ? 1.15f : 1.0f);
            float slash = entity.swinging ? -0.95f : Mth.sin(ageInTicks * 0.14f) * 0.08f;
            float apeArmSwing = isApe ? Mth.sin(limbSwing * 0.6662f) * 0.38f * limbSwingAmount : 0.0f;
            armL.xRot = (isApe ? 0.22f : -0.30f) + slash - basePitch * 0.4f + apeArmSwing;
            armR.xRot = (isApe ? 0.22f : -0.30f) - slash - basePitch * 0.4f - apeArmSwing;
            forearmL.xRot = entity.swinging ? 0.55f : (isApe ? 0.35f : 0.25f);
            forearmR.xRot = entity.swinging ? 0.55f : (isApe ? 0.35f : 0.25f);
        }
        if (showWings) {
            wingLInner.setPos(hipX * 0.95f, topY * 0.72f, -1.6f);
            wingRInner.setPos(-hipX * 0.95f, topY * 0.72f, -1.6f);
            wingLInner.xScale = wingRInner.xScale = g.armLength() * 0.78f;
            wingLInner.zScale = wingRInner.zScale = g.torsoLength() * 0.85f;
            boolean airborne = !entity.onGround();
            float innerFlap = airborne ? Mth.sin(ageInTicks * 0.52f) * 0.52f : 0.42f + Mth.sin(ageInTicks * 0.10f) * 0.05f;
            float outerFold = airborne ? Mth.sin(ageInTicks * 0.52f - 0.7f) * 0.40f : -0.65f;
            wingLInner.zRot = -innerFlap;
            wingLOuter.zRot = -outerFold;
            wingRInner.zRot = innerFlap;
            wingROuter.zRot = outerFold;
        }

        boolean hasTail = g.tailType() != TailType.NONE && g.tailLength() > 0.1f && (AlienHeadArchetypes.selectArchetype(g) != HeadArchetype.MAMMAL_APE_PRIMATE);
        tail1.visible = hasTail;
        if (hasTail) {
            tail1.setPos(0.0f, -0.4f * g.torsoHeight(), 5.8f * g.torsoLength());
            float segLen = Math.max(0.45f, g.tailLength() * 0.58f);
            tail1.xScale = tail1.yScale = g.tailThickness();
            tail1.zScale = segLen;
            tail2.zScale = segLen;
            tail3.zScale = segLen;
            tail4.zScale = segLen;

            float spd = 0.14f + limbSwingAmount * 0.16f;
            tail1.yRot = Mth.sin(ageInTicks * spd) * 0.20f;
            tail2.yRot = Mth.sin(ageInTicks * spd - 0.7f) * 0.24f;
            tail3.yRot = Mth.sin(ageInTicks * spd - 1.4f) * 0.28f;
            tail4.yRot = Mth.sin(ageInTicks * spd - 2.1f) * 0.30f;

            boolean stinger = g.tailType() == TailType.STINGER_BARB;
            tail1.xRot = (stinger ? 0.38f : -0.14f) - basePitch * 0.5f;
            tail2.xRot = stinger ? 0.48f : 0.05f;
            tail3.xRot = stinger ? 0.52f : 0.06f;
            tail4.xRot = stinger ? 0.42f : 0.05f;

            tailClub.visible = g.tailType() == TailType.CLUB_TAIL;
            tailPlume.visible = g.tailType() == TailType.PLUME_DISPLAY || g.tailType() == TailType.FIN_RUDDER;
            tailStinger.visible = stinger;
        }
    }

    /**
     * Hook for M5 reactive animations (blinking, brushing tilt, bathing shake, sleep posture, threat display).
     */
    protected void applyIdleMicroAnimations(AlienCreatureEntity entity, AlienSpeciesGenome g, float ageInTicks) {
        boolean isApe = (AlienHeadArchetypes.selectArchetype(g) == HeadArchetype.MAMMAL_APE_PRIMATE);

        // Rain World Scavenger nervous alertness & curiosity tracking
        if (isApe) {
            float twitch = Mth.sin(ageInTicks * 0.075f);
            if (twitch > 0.72f) {
                head.yRot += 0.26f;
            } else if (twitch < -0.72f) {
                head.yRot -= 0.26f;
            }
            head.zRot += Mth.sin(ageInTicks * 0.11f) * 0.07f;
            body.zRot = Mth.sin(ageInTicks * 0.04f) * 0.03f; // subtle weight shift
        } else if (g.demeanor() == Demeanor.CUTE) {
            head.zRot += Mth.sin(ageInTicks * 0.07f) * 0.06f;
        } else if (g.demeanor() == Demeanor.SMART) {
            head.zRot += Mth.sin(ageInTicks * 0.05f) * 0.04f;
        }

        // Reactive spontaneous behavior animations
        AlienCreatureEntity.BehaviorState state = entity.getBehaviorState();
        switch (state) {
            case BRUSHING -> {
                this.body.zRot = Mth.sin(ageInTicks * 0.2F) * 0.12F;
                this.head.zRot += Mth.cos(ageInTicks * 0.2F) * 0.18F;
            }
            case BATHING -> {
                this.body.xRot += 0.25F;
                this.body.yRot = Mth.sin(ageInTicks * 0.4F) * 0.3F;
                this.head.xRot += Mth.cos(ageInTicks * 0.4F) * 0.25F;
            }
            case CLEANING -> {
                this.head.xRot += 0.3F + Mth.sin(ageInTicks * 0.3F) * 0.15F;
            }
            case THREAT_DISPLAY -> {
                this.body.y = 14.0F - Math.abs(Mth.sin(ageInTicks * 0.3F)) * 3.0F;
                this.head.xRot -= 0.35F;
                if (isApe) {
                    this.armL.xRot -= 0.85F; // Raises arms up in threat display!
                    this.armR.xRot -= 0.85F;
                    this.dorsalSpines.y -= 2.0F; // Quills flare up!
                }
            }
            case SLEEPING -> {
                this.body.y = 17.0F;
                this.head.xRot += 0.45F;
            }
            case PLAYING_TAMED -> {
                this.tail1.yRot = Mth.sin(ageInTicks * 0.6F) * 0.4F;
            }
            default -> {}
        }
    }

    private static void animateQuadrupedLeg(ModelPart thigh, ModelPart shin, float swing, boolean front) {
        thigh.zRot = 0.0f;
        shin.zRot = 0.0f;
        float restThigh = front ? -0.14f : 0.22f;
        float restShin = front ? 0.20f : -0.32f;
        thigh.xRot = restThigh + swing * 0.85f;
        shin.xRot = restShin + Math.max(0.0f, -swing) * 0.45f;
    }

    private static void animateDigitigradeLeg(ModelPart thigh, ModelPart shin, float swing, float basePitch) {
        thigh.zRot = 0.0f;
        shin.zRot = 0.0f;
        thigh.xRot = -0.35f - basePitch + swing * 0.95f;
        shin.xRot = 0.58f + Math.max(0.0f, -swing) * 0.55f;
    }

    private static void animateHexapodLeg(ModelPart femur, ModelPart tibia, float swing, boolean leftSide) {
        float dir = leftSide ? 1.0f : -1.0f;
        femur.zRot = -0.62f * dir;
        tibia.zRot = 0.85f * dir;
        femur.xRot = swing * 0.72f;
        tibia.xRot = Math.abs(swing) * 0.22f;
    }
}
