package com.alien.dimension.client.entity;

import com.alien.dimension.Aliendimensions;
import com.alien.dimension.client.entity.AlienHeadArchetypes.HeadArchetype;
import com.alien.dimension.client.entity.AlienHeadArchetypes.HeadPartSpec;
import com.alien.dimension.client.entity.AlienHeadArchetypes.UvBoxSpec;
import com.alien.dimension.core.AlienSpeciesGenome;
import com.alien.dimension.core.AlienSpeciesGenome.Demeanor;
import com.alien.dimension.core.AlienSpeciesGenome.Phylum;
import com.alien.dimension.core.BookCipher;
import com.alien.dimension.core.CoolorsPaletteRegistry;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.Mth;

import java.io.InputStream;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Procedural + reference-adapted creature skin synthesizer on a zero-overlap 256x128 UV atlas.
 * Composites grayscale material tiles (body, limbs, wings, dorsal/tail) and reference-adapted
 * head/detail/emissive PNG masks (assets/aliendimensions/textures/entity/heads/<archetype>*.png)
 * through each species' 3-stop Coolors.co palette ramp.
 */
public final class AlienCreatureTextureCache {

    public record TexturePair(ResourceLocation albedo, ResourceLocation emissive) {}
    private record CacheKey(long seed, Phylum phylum, Demeanor demeanor) {}
    private record ArgbBitmap(int width, int height, int[] abgrPixels) {}

    private static final Map<CacheKey, TexturePair> CACHE = new ConcurrentHashMap<>();
    private static final Map<String, float[]> MATERIAL_LUMA_CACHE = new ConcurrentHashMap<>();
    private static final Map<String, Optional<ArgbBitmap>> HEAD_PNG_CACHE = new ConcurrentHashMap<>();

    private AlienCreatureTextureCache() {}

    public static TexturePair getOrGenerate(AlienSpeciesGenome genome) {
        CacheKey key = new CacheKey(genome.genomeSeed(), genome.phylum(), genome.demeanor());
        return CACHE.computeIfAbsent(key, k -> buildTextures(genome));
    }

    private static float[] loadMaterialLuma(String materialName) {
        return MATERIAL_LUMA_CACHE.computeIfAbsent(materialName, name -> {
            float[] lumas = new float[32 * 32];
            ResourceLocation loc = ResourceLocation.fromNamespaceAndPath(
                    Aliendimensions.MODID, "textures/entity/materials/" + name + ".png");
            try {
                Optional<Resource> res = Minecraft.getInstance().getResourceManager().getResource(loc);
                if (res.isPresent()) {
                    try (InputStream is = res.get().open(); NativeImage img = NativeImage.read(is)) {
                        int w = img.getWidth(), h = img.getHeight();
                        for (int y = 0; y < 32; y++) {
                            for (int x = 0; x < 32; x++) {
                                int abgr = img.getPixelRGBA(x % w, y % h);
                                int r = abgr & 0xFF;
                                lumas[y * 32 + x] = r / 255.0f;
                            }
                        }
                        return lumas;
                    }
                }
            } catch (Exception ignored) {
            }
            for (int y = 0; y < 32; y++) {
                for (int x = 0; x < 32; x++) {
                    lumas[y * 32 + x] = 0.5f + 0.12f * (float) Math.sin(x * 0.6 + y * 0.4);
                }
            }
            return lumas;
        });
    }

    private static Optional<ArgbBitmap> loadHeadPng(String fileName) {
        return HEAD_PNG_CACHE.computeIfAbsent(fileName, name -> {
            ResourceLocation loc = ResourceLocation.fromNamespaceAndPath(
                    Aliendimensions.MODID, "textures/entity/heads/" + name);
            try {
                Optional<Resource> res = Minecraft.getInstance().getResourceManager().getResource(loc);
                if (res.isPresent()) {
                    try (InputStream is = res.get().open(); NativeImage img = NativeImage.read(is)) {
                        int w = img.getWidth();
                        int h = img.getHeight();
                        int[] pixels = new int[w * h];
                        for (int y = 0; y < h; y++) {
                            for (int x = 0; x < w; x++) {
                                pixels[y * w + x] = img.getPixelRGBA(x, y);
                            }
                        }
                        return Optional.of(new ArgbBitmap(w, h, pixels));
                    }
                }
            } catch (Exception ignored) {
            }
            return Optional.empty();
        });
    }

    private static float sampleMat(float[] mat, int x, int y) {
        return mat[(y & 31) * 32 + (x & 31)];
    }

    private static String pickBodyMaterial(AlienSpeciesGenome g) {
        if (g.dorsalFeature() == AlienSpeciesGenome.DorsalFeature.ARMOR_PLATES
                && g.bodyPlan() == AlienSpeciesGenome.BodyPlan.STOUT_GRAZER) {
            return "skin_chitin";
        }
        return switch (g.phylum()) {
            case AMPHIBIAN -> "skin_amphibian";
            case INSECT -> "skin_chitin";
            case MAMMAL -> g.bodyPlan() == AlienSpeciesGenome.BodyPlan.STOUT_GRAZER ? "skin_chitin" : "skin_fur";
            case BIRD -> "skin_fur";
            case REPTILE -> "skin_scales";
            case AQUATIC -> g.dorsalFeature() == AlienSpeciesGenome.DorsalFeature.THERMAL_SAIL ? "skin_ridge" : "skin_amphibian";
        };
    }

    private static TexturePair buildTextures(AlienSpeciesGenome g) {
        int W = AlienHeadArchetypes.ATLAS_WIDTH;
        int H = AlienHeadArchetypes.ATLAS_HEIGHT;
        NativeImage albedo = new NativeImage(W, H, true);
        NativeImage emissive = new NativeImage(W, H, true);

        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                albedo.setPixelRGBA(x, y, 0x00000000);
                emissive.setPixelRGBA(x, y, 0x00000000);
            }
        }

        float[] bodyMat = loadMaterialLuma(pickBodyMaterial(g));
        float[] limbMat = loadMaterialLuma(g.armType() == AlienSpeciesGenome.ArmType.WING_MEMBRANES
                ? "skin_membrane"
                : (g.phylum() == Phylum.MAMMAL || g.phylum() == Phylum.BIRD ? "skin_fur" : "skin_chitin"));
        float[] ridgeMat = loadMaterialLuma("skin_ridge");
        float[] bellyMat = loadMaterialLuma("skin_amphibian");

        int bodyShadow = shiftCoolShadow(g.primaryBodyColor());
        int bodyMid = g.primaryBodyColor();
        int bodyHigh = shiftWarmHighlight(g.primaryBodyColor());

        int bellyShadow = shiftCoolShadow(g.underbellyColor());
        int bellyMid = g.underbellyColor();
        int bellyHigh = shiftWarmHighlight(g.underbellyColor());

        int limbShadow = shiftCoolShadow(g.limbArmColor());
        int limbMid = g.limbArmColor();
        int limbHigh = shiftWarmHighlight(g.limbArmColor());

        int headShadow = shiftCoolShadow(g.headAccentColor());
        int headMid = g.headAccentColor();
        int headHigh = shiftWarmHighlight(g.headAccentColor());

        int tailShadow = shiftCoolShadow(g.tailDorsalColor());
        int tailMid = g.tailDorsalColor();
        int tailHigh = shiftWarmHighlight(g.tailDorsalColor());

        int glowAlpha = (int) (170 + 85 * g.emissiveStrength());
        int glowDark = BookCipher.darken(g.biolumEyeColor(), 0.28f);
        int glowBright = BookCipher.brighten(g.biolumEyeColor(), 0.45f);

        // ------------------------------------------------------------------
        // 1. Repacked Body, Neck, Limbs, Wings, Dorsal & Tail Regions (0..127, 0..75)
        // ------------------------------------------------------------------
        for (UvBoxSpec box : AlienHeadArchetypes.NON_HEAD_UV_SPECS) {
            int u0 = box.u();
            int v0 = box.v();
            int bw = box.uvWidth();
            int bh = box.uvHeight();
            String id = box.boxId();

            for (int ly = 0; ly < bh; ly++) {
                int y = v0 + ly;
                for (int lx = 0; lx < bw; lx++) {
                    int x = u0 + lx;
                    if (id.startsWith("chest_") || id.equals("abdomen")) {
                        boolean isBelly = ly >= bh - Math.max(2, bh / 3)
                                || (lx >= bw / 2 && lx <= (bw * 3) / 4 && ly < bh / 2);
                        float luma = isBelly ? sampleMat(bellyMat, x, y) : sampleMat(bodyMat, x, y);
                        float ao = 1.0f - (ly / (float) Math.max(1, bh)) * 0.14f;
                        int col = isBelly
                                ? CoolorsPaletteRegistry.rampColor(luma * ao, bellyShadow, bellyMid, bellyHigh)
                                : CoolorsPaletteRegistry.rampColor(luma * ao, bodyShadow, bodyMid, bodyHigh);
                        col = applyNaturalMarkings(g, col, luma, x, y, tailMid, headMid);
                        albedo.setPixelRGBA(x, y, toAbgr(col, 255));

                        if (g.skinPattern() == AlienSpeciesGenome.SkinPattern.VEINED_BIOLUM && isOrganicBiolumSpot(x, y)) {
                            int glowCol = CoolorsPaletteRegistry.rampColor(luma, g.biolumEyeColor(),
                                    BookCipher.brighten(g.biolumEyeColor(), 0.35f), 0xFFFFFF);
                            int alpha = (int) (130 + 115 * g.emissiveStrength());
                            albedo.setPixelRGBA(x, y, toAbgr(glowCol, 255));
                            emissive.setPixelRGBA(x, y, toAbgr(glowCol, alpha));
                        }
                    } else if (id.startsWith("neck_")) {
                        float luma = sampleMat(bodyMat, x, y);
                        int mid = ly < 3 ? BookCipher.blendRgb(bodyMid, headMid, 0.25f) : bodyMid;
                        int col = CoolorsPaletteRegistry.rampColor(luma, shiftCoolShadow(mid), mid, shiftWarmHighlight(mid));
                        albedo.setPixelRGBA(x, y, toAbgr(col, 255));
                    } else if (id.startsWith("shared_crest") || id.startsWith("frill") || id.startsWith("horn")) {
                        float luma = sampleMat(ridgeMat, x, y);
                        float tipGrad = 1.0f - (ly / (float) Math.max(1, bh)) * 0.20f;
                        int col = CoolorsPaletteRegistry.rampColor(luma * tipGrad, headShadow, headMid, headHigh);
                        albedo.setPixelRGBA(x, y, toAbgr(col, 255));
                    } else if (id.startsWith("antenna") || id.startsWith("eyestalk") || id.startsWith("dorsal_bulb")) {
                        float luma = sampleMat(bellyMat, x, y);
                        int col = CoolorsPaletteRegistry.rampColor(luma, glowDark, g.biolumEyeColor(), glowBright);
                        albedo.setPixelRGBA(x, y, toAbgr(col, 255));
                        emissive.setPixelRGBA(x, y, toAbgr(col, glowAlpha));
                    } else if (id.startsWith("wing_")) {
                        float luma = sampleMat(limbMat, x, y);
                        int col = (ly <= 2)
                                ? CoolorsPaletteRegistry.rampColor(luma, bodyShadow, bodyMid, bodyHigh)
                                : CoolorsPaletteRegistry.rampColor(luma, limbShadow, limbMid, limbHigh);
                        albedo.setPixelRGBA(x, y, toAbgr(col, 255));
                    } else if (id.startsWith("leg_") || id.startsWith("arm_")) {
                        float luma = sampleMat(limbMat, x, y);
                        float distalDarken = 1.0f - (ly / (float) Math.max(1, bh)) * 0.24f;
                        int col = CoolorsPaletteRegistry.rampColor(luma * distalDarken, limbShadow, limbMid, limbHigh);
                        albedo.setPixelRGBA(x, y, toAbgr(col, 255));
                    } else {
                        // Dorsal sail/plates/spines & 4-segment tail/club/plume/stinger
                        float luma = sampleMat(ridgeMat, x, y);
                        int col = CoolorsPaletteRegistry.rampColor(luma, tailShadow, tailMid, tailHigh);
                        if ((x & 3) == 0 && ly < 4) {
                            col = BookCipher.blendRgb(col, headHigh, 0.28f);
                        }
                        albedo.setPixelRGBA(x, y, toAbgr(col, 255));
                        if (id.startsWith("tail_stinger")) {
                            emissive.setPixelRGBA(x, y, toAbgr(BookCipher.blendRgb(col, g.biolumEyeColor(), 0.55f), glowAlpha));
                        }
                    }
                }
            }
        }

        // ------------------------------------------------------------------
        // 2. Modular Head Archetype Tile (Adapted PNG + Details + Emissives)
        // ------------------------------------------------------------------
        HeadArchetype arch = AlienHeadArchetypes.selectArchetype(g);
        paintHeadArchetypeTile(albedo, emissive, arch, g, bodyMat, ridgeMat,
                bodyShadow, bodyMid, bodyHigh, headShadow, headMid, headHigh, bellyMid);

        String keySuffix = Long.toUnsignedString(g.genomeSeed(), 16)
                + "_" + g.phylum().ordinal() + "_" + g.demeanor().ordinal();
        ResourceLocation albedoLoc = ResourceLocation.fromNamespaceAndPath(
                Aliendimensions.MODID, "dynamic/creature_v3_" + keySuffix);
        ResourceLocation emissiveLoc = ResourceLocation.fromNamespaceAndPath(
                Aliendimensions.MODID, "dynamic/creature_glow_v3_" + keySuffix);

        Minecraft.getInstance().getTextureManager().register(albedoLoc, new DynamicTexture(albedo));
        Minecraft.getInstance().getTextureManager().register(emissiveLoc, new DynamicTexture(emissive));
        return new TexturePair(albedoLoc, emissiveLoc);
    }

    private static void paintHeadArchetypeTile(
            NativeImage albedo,
            NativeImage emissive,
            HeadArchetype arch,
            AlienSpeciesGenome g,
            float[] bodyMat,
            float[] ridgeMat,
            int bodyShadow, int bodyMid, int bodyHigh,
            int headShadow, int headMid, int headHigh,
            int bellyMid
    ) {
        String base = arch.assetBase();
        Optional<ArgbBitmap> skinOpt = loadHeadPng(base + ".png");
        Optional<ArgbBitmap> detailsOpt = loadHeadPng(base + "_details.png");
        Optional<ArgbBitmap> emissiveOpt = loadHeadPng(base + "_emissive.png");

        for (HeadPartSpec spec : arch.parts) {
            int pw = spec.w() == 0 ? Mth.ceil(2.0f * spec.d())
                    : (spec.d() == 0 ? Mth.ceil(2.0f * spec.w()) : Mth.ceil(2.0f * spec.d() + 2.0f * spec.w()));
            int ph = spec.h() == 0 ? Mth.ceil(spec.d())
                    : (spec.d() == 0 ? Mth.ceil(spec.h()) : Mth.ceil(spec.d() + spec.h()));

            int[] ramp = selectHeadPartRamp(spec.partName(), g,
                    bodyShadow, bodyMid, bodyHigh, headShadow, headMid, headHigh, bellyMid);
            float[] fallbackMat = ("head".equals(spec.partName()) || "jaw".equals(spec.partName())) ? bodyMat : ridgeMat;

            // Determine if this part is a primary facial feature (eyes, snout, brow, jaw, fangs, beak)
            boolean isFacialFeature = switch (spec.partName()) {
                case "jaw", "snout", "brow", "fang_l", "fang_r", "beak", "eye_l", "eye_r" -> true;
                default -> false;
            };

            for (int y = 0; y < ph; y++) {
                int ly = spec.localV() + y;
                int gy = arch.tileY + ly;
                for (int x = 0; x < pw; x++) {
                    int lx = spec.localU() + x;
                    int gx = arch.tileX + lx;

                    boolean painted = false;
                    if (skinOpt.isPresent()) {
                        ArgbBitmap bmp = skinOpt.get();
                        if (lx >= 0 && lx < bmp.width() && ly >= 0 && ly < bmp.height()) {
                            int abgr = bmp.abgrPixels()[ly * bmp.width() + lx];
                            int alpha = (abgr >>> 24) & 0xFF;
                            if (alpha > 0) {
                                int r = abgr & 0xFF;
                                int gCh = (abgr >>> 8) & 0xFF;
                                int b = (abgr >>> 16) & 0xFF;
                                float luma = (0.299f * r + 0.587f * gCh + 0.114f * b) / 255.0f;

                                // Enhance facial contrast: sharpen highlights and deepen shadows for expressive facial definition
                                if (isFacialFeature) {
                                    // S-curve contrast stretch
                                    luma = luma < 0.5f ? 2.0f * luma * luma : 1.0f - 2.0f * (1.0f - luma) * (1.0f - luma);
                                }
                                int ramped = CoolorsPaletteRegistry.rampColor(luma, ramp[0], ramp[1], ramp[2]);

                                // For richly textured/colored source assets, retain 35% of the original vibrant nuance
                                int srcRgb = (r << 16) | (gCh << 8) | b;
                                int maxCh = Math.max(r, Math.max(gCh, b));
                                int minCh = Math.min(r, Math.min(gCh, b));
                                float sat = maxCh > 0 ? (maxCh - minCh) / (float) maxCh : 0.0f;
                                if (sat > 0.18f && isFacialFeature) {
                                    ramped = BookCipher.blendRgb(ramped, srcRgb, 0.32f);
                                }

                                albedo.setPixelRGBA(gx, gy, toAbgr(ramped, alpha));
                                painted = true;
                            }
                        }
                    }

                    // Solid 3D cubes get seamless material fallback for any transparent pixel so no cube face is blank
                    if (!painted && !spec.planeCutout()) {
                        float luma = sampleMat(fallbackMat, gx, gy);
                        int col = CoolorsPaletteRegistry.rampColor(luma, ramp[0], ramp[1], ramp[2]);
                        albedo.setPixelRGBA(gx, gy, toAbgr(col, 255));
                    }

                    // Overlay un-tinted crisp details (teeth, tusks, sclera, dark pupils)
                    if (detailsOpt.isPresent()) {
                        ArgbBitmap det = detailsOpt.get();
                        if (lx >= 0 && lx < det.width() && ly >= 0 && ly < det.height()) {
                            int abgr = det.abgrPixels()[ly * det.width() + lx];
                            int alpha = (abgr >>> 24) & 0xFF;
                            if (alpha > 0) {
                                albedo.setPixelRGBA(gx, gy, abgr);
                            }
                        }
                    }

                    // Overlay emissive mask tinted toward species biolumEyeColor
                    if (emissiveOpt.isPresent()) {
                        ArgbBitmap emi = emissiveOpt.get();
                        if (lx >= 0 && lx < emi.width() && ly >= 0 && ly < emi.height()) {
                            int abgr = emi.abgrPixels()[ly * emi.width() + lx];
                            int alpha = (abgr >>> 24) & 0xFF;
                            if (alpha > 0) {
                                int r = abgr & 0xFF;
                                int gCh = (abgr >>> 8) & 0xFF;
                                int b = (abgr >>> 16) & 0xFF;
                                int srcRgb = (r << 16) | (gCh << 8) | b;
                                float luma = (0.299f * r + 0.587f * gCh + 0.114f * b) / 255.0f;
                                int tinted = luma > 0.85f
                                        ? BookCipher.blendRgb(g.biolumEyeColor(), srcRgb, 0.45f)
                                        : BookCipher.blendRgb(g.biolumEyeColor(), srcRgb, 0.25f);
                                int outAlpha = Math.max(80, Math.round(alpha * (0.45f + 0.55f * g.emissiveStrength())));
                                emissive.setPixelRGBA(gx, gy, toAbgr(tinted, outAlpha));
                            }
                        }
                    }
                }
            }

            // Procedural eye fallback if PNG assets are absent in a resource-stripped test environment
            if (skinOpt.isEmpty() && ("eye_l".equals(spec.partName()) || "eye_r".equals(spec.partName()))) {
                int cx = arch.tileX + spec.localU() + spec.d();
                int cy = arch.tileY + spec.localV() + spec.d();
                paintExpressiveEye(albedo, emissive, cx, cy, g.biolumEyeColor(), bodyShadow);
            }
        }
    }

    private static int[] selectHeadPartRamp(
            String partName,
            AlienSpeciesGenome g,
            int bodyShadow, int bodyMid, int bodyHigh,
            int headShadow, int headMid, int headHigh,
            int bellyMid
    ) {
        return switch (partName) {
            case "head" -> new int[]{bodyShadow, bodyMid, bodyHigh};
            case "jaw" -> {
                int jawMid = BookCipher.blendRgb(bodyMid, bellyMid, 0.35f);
                yield new int[]{shiftCoolShadow(jawMid), jawMid, shiftWarmHighlight(jawMid)};
            }
            case "throat_sac" -> {
                int sacMid = BookCipher.blendRgb(bellyMid, g.biolumEyeColor(), 0.28f);
                yield new int[]{shiftCoolShadow(sacMid), sacMid, shiftWarmHighlight(sacMid)};
            }
            case "fang_l", "fang_r" -> new int[]{0xC8C0B0, 0xEAE4D6, 0xFFFDF8};
            case "eye_l", "eye_r" -> new int[]{
                    shiftCoolShadow(g.biolumEyeColor()),
                    g.biolumEyeColor(),
                    BookCipher.brighten(g.biolumEyeColor(), 0.55f)
            };
            case "brow" -> {
                int browMid = BookCipher.blendRgb(bodyMid, headMid, 0.45f);
                yield new int[]{shiftCoolShadow(browMid), browMid, shiftWarmHighlight(browMid)};
            }
            default -> new int[]{headShadow, headMid, headHigh};
        };
    }

    private static void paintExpressiveEye(NativeImage albedo, NativeImage emissive, int cx, int cy, int irisRgb, int socketShadow) {
        if (cy > 0) {
            albedo.setPixelRGBA(cx, cy - 1, toAbgr(socketShadow, 255));
            albedo.setPixelRGBA(cx + 1, cy - 1, toAbgr(socketShadow, 255));
        }
        int glint = BookCipher.brighten(irisRgb, 0.75f);
        int pupil = BookCipher.darken(irisRgb, 0.72f);
        albedo.setPixelRGBA(cx, cy, toAbgr(glint, 255));
        emissive.setPixelRGBA(cx, cy, toAbgr(glint, 255));

        albedo.setPixelRGBA(cx + 1, cy, toAbgr(irisRgb, 255));
        emissive.setPixelRGBA(cx + 1, cy, toAbgr(irisRgb, 235));

        albedo.setPixelRGBA(cx, cy + 1, toAbgr(irisRgb, 255));
        emissive.setPixelRGBA(cx, cy + 1, toAbgr(irisRgb, 210));

        albedo.setPixelRGBA(cx + 1, cy + 1, toAbgr(pupil, 255));
        emissive.setPixelRGBA(cx + 1, cy + 1, toAbgr(irisRgb, 120));
    }

    private static int applyNaturalMarkings(AlienSpeciesGenome g, int base, float luma, int x, int y, int stripeRgb, int spotRgb) {
        return switch (g.skinPattern()) {
            case STRIPED -> {
                double wave = Math.sin((x * 0.55) + Math.sin(y * 0.35) * 1.1);
                yield wave > 0.52 ? BookCipher.blendRgb(base,
                        CoolorsPaletteRegistry.rampColor(luma, shiftCoolShadow(stripeRgb), stripeRgb, shiftWarmHighlight(stripeRgb)), 0.55f) : base;
            }
            case SPOTTED -> {
                int dx = (x % 8) - 4;
                int dy = ((y + (x / 8) * 3) % 8) - 4;
                int d2 = dx * dx + dy * dy;
                if (d2 <= 2) yield BookCipher.blendRgb(base, spotRgb, 0.52f);
                if (d2 == 3) yield BookCipher.darken(base, 0.22f);
                yield base;
            }
            case MOTTLED_CARAPACE -> (luma > 0.68f) ? BookCipher.blendRgb(base, spotRgb, 0.32f)
                    : (luma < 0.32f ? BookCipher.darken(base, 0.20f) : base);
            case BANDED_RINGS -> ((x % 7) <= 1) ? BookCipher.blendRgb(base, stripeRgb, 0.48f) : base;
            case VEINED_BIOLUM, COUNTERSHADED -> base;
        };
    }

    private static boolean isOrganicBiolumSpot(int x, int y) {
        return y >= 3 && y <= 17 && ((x * 3 + y * 5) % 19 == 0);
    }

    private static int shiftCoolShadow(int rgb) {
        int r = (int) (((rgb >> 16) & 0xFF) * 0.56f);
        int g = (int) (((rgb >> 8) & 0xFF) * 0.58f);
        int b = Math.min(255, (int) ((rgb & 0xFF) * 0.70f) + 10);
        return (r << 16) | (g << 8) | b;
    }

    private static int shiftWarmHighlight(int rgb) {
        int r = Math.min(255, (int) (((rgb >> 16) & 0xFF) * 1.18f) + 22);
        int g = Math.min(255, (int) (((rgb >> 8) & 0xFF) * 1.16f) + 18);
        int b = Math.min(255, (int) ((rgb & 0xFF) * 1.10f) + 12);
        return (r << 16) | (g << 8) | b;
    }

    private static int toAbgr(int rgb, int alpha) {
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        return ((alpha & 0xFF) << 24) | (b << 16) | (g << 8) | r;
    }
}
