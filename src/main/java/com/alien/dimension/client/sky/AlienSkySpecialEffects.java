package com.alien.dimension.client.sky;

import com.alien.dimension.client.ClientDimensionRegistry;
import com.alien.dimension.core.AlienDimensionProfile;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.SplittableRandom;

/**
 * Fully procedural exoplanet skybox renderer driven by each dimension's AlienDimensionProfile.
 * Renders atmospheric dome gradients, color-tinted starfields, primary & binary stars,
 * gigantic tilted ringed gas giants, and undulating upper-atmosphere aurora ribbons.
 */
public class AlienSkySpecialEffects extends DimensionSpecialEffects {

    public AlienSkySpecialEffects() {
        super(192.0F, true, SkyType.NONE, false, false);
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 vanillaFog, float brightness) {
        AlienDimensionProfile p = ClientDimensionRegistry.getActiveProfile();
        if (p == null) return vanillaFog;
        float r = ((p.fogColor() >> 16) & 0xFF) / 255.0f;
        float g = ((p.fogColor() >> 8) & 0xFF) / 255.0f;
        float b = (p.fogColor() & 0xFF) / 255.0f;
        float factor = Mth.clamp(brightness * 0.85f + 0.18f, 0.18f, 1.0f);
        return new Vec3(r * factor, g * factor, b * factor);
    }

    @Override
    public boolean isFoggyAt(int x, int y) {
        return false;
    }

    @Override
    public void adjustLightmapColors(ClientLevel level, float partialTicks, float skyDarken, float blockLightRedFlicker,
                                     float skyLight, int pixelX, int pixelY, Vector3f colors) {
        AlienDimensionProfile p = ClientDimensionRegistry.getActiveProfile();
        if (p == null) return;
        float hr = ((p.skyHorizonColor() >> 16) & 0xFF) / 255.0f;
        float hg = ((p.skyHorizonColor() >> 8) & 0xFF) / 255.0f;
        float hb = (p.skyHorizonColor() & 0xFF) / 255.0f;

        float skyFrac = pixelY / 15.0f;
        float blockFrac = pixelX / 15.0f;
        float skyWeight = skyFrac * (1.0f - blockFrac * 0.65f);

        // Soften horizon tint toward neutral white so low sky channels never crush lightmap colors
        float tr = Mth.lerp(0.45f, hr, 1.0f);
        float tg = Mth.lerp(0.45f, hg, 1.0f);
        float tb = Mth.lerp(0.45f, hb, 1.0f);
        float tintStrength = 0.14f * skyWeight;

        // Gentle soft-knee lift on shadowed sky-lit texels to prevent muddy/black shadows
        float maxC = Math.max(colors.x, Math.max(colors.y, colors.z));
        float shadowKnee = Math.max(0.0f, 1.0f - maxC);
        float lift = (0.035f * skyFrac + 0.012f) * shadowKnee * (1.0f - blockFrac * 0.5f);

        colors.set(
                Mth.clamp(Mth.lerp(tintStrength, colors.x, colors.x * tr) + lift * tr, 0f, 1f),
                Mth.clamp(Mth.lerp(tintStrength, colors.y, colors.y * tg) + lift * tg, 0f, 1f),
                Mth.clamp(Mth.lerp(tintStrength, colors.z, colors.z * tb) + lift * tb, 0f, 1f)
        );
    }

    @Override
    public boolean renderSky(ClientLevel level, int ticks, float partialTick, Matrix4f modelViewMatrix,
                             Camera camera, Matrix4f projectionMatrix, boolean isFoggy, Runnable setupFog) {
        AlienDimensionProfile profile = ClientDimensionRegistry.getActiveProfile();
        if (profile == null) return false;

        setupFog.run();

        float timeOfDay = level.getTimeOfDay(partialTick);
        // Full uncrushed 1.0f during broad daytime; starClass modulates twilight/night depth only
        float sunElev = Mth.cos(timeOfDay * Mth.TWO_PI);
        float dayT = Mth.clamp((sunElev + 0.75f) / 1.45f, 0.0f, 1.0f);
        float nightFloor = 0.22f + 0.08f * profile.starClass().skyBrightness;
        float dayFactor = Mth.lerp(dayT, nightFloor, 1.0f);

        PoseStack poseStack = new PoseStack();
        poseStack.mulPose(modelViewMatrix);

        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        // 1. Atmospheric Gradient Sky Dome (Zenith -> Horizon -> Nadir)
        renderSkyDome(poseStack, profile, dayFactor);

        // 2. Seeded Cosmic Starfield (stronger at dusk/night or thin atmospheres)
        float starAlpha = Mth.clamp((1.10f - dayFactor) * profile.atmospherePreset().starVisibility, 0.06f, 0.95f);
        renderStarfield(poseStack, profile, timeOfDay, starAlpha);

        // 3. Additive Celestial Bodies (Primary Star, Binary Companion)
        RenderSystem.blendFuncSeparate(
                GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);

        renderSunDisc(poseStack, timeOfDay * 360.0f, 0.0f, 14.0f * profile.primarySunSize(), profile.primarySunColor(), 1.0f);
        if (profile.hasBinaryStar()) {
            renderSunDisc(poseStack, timeOfDay * 360.0f + 22.0f, 14.0f, 9.5f * profile.secondarySunSize(), profile.secondarySunColor(), 0.92f);
        }

        // 4. Shimmering Polar Aurora Ribbons (additive glow)
        if (profile.hasAurora()) {
            renderAuroraRibbons(poseStack, profile, ticks + partialTick);
        }

        // 5. Towering Ringed Gas Giant (alpha-blended solid disc + translucent rings)
        RenderSystem.defaultBlendFunc();
        if (profile.hasRingedGiant()) {
            renderRingedGasGiant(poseStack, profile, timeOfDay);
        }

        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        RenderSystem.depthMask(true);
        return true;
    }

    private void renderSkyDome(PoseStack poseStack, AlienDimensionProfile p, float dayFactor) {
        float zr = (((p.skyZenithColor() >> 16) & 0xFF) / 255.0f) * dayFactor;
        float zg = (((p.skyZenithColor() >> 8) & 0xFF) / 255.0f) * dayFactor;
        float zb = ((p.skyZenithColor() & 0xFF) / 255.0f) * dayFactor;

        float hr = (((p.skyHorizonColor() >> 16) & 0xFF) / 255.0f) * (0.35f + 0.65f * dayFactor);
        float hg = (((p.skyHorizonColor() >> 8) & 0xFF) / 255.0f) * (0.35f + 0.65f * dayFactor);
        float hb = ((p.skyHorizonColor() & 0xFF) / 255.0f) * (0.35f + 0.65f * dayFactor);

        Matrix4f mat = poseStack.last().pose();
        BufferBuilder buf = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        float R = 100.0f;
        int segs = 24;
        float[] pitches = {-Mth.HALF_PI, -0.15f, 0.08f, 0.45f, Mth.HALF_PI};

        for (int b = 0; b < pitches.length - 1; b++) {
            float p0 = pitches[b];
            float p1 = pitches[b + 1];
            float t0 = domeBlend(p0);
            float t1 = domeBlend(p1);

            float r0 = Mth.lerp(t0, hr, zr), g0 = Mth.lerp(t0, hg, zg), b0 = Mth.lerp(t0, hb, zb);
            float r1 = Mth.lerp(t1, hr, zr), g1 = Mth.lerp(t1, hg, zg), b1 = Mth.lerp(t1, hb, zb);

            float y0 = Mth.sin(p0) * R, rad0 = Mth.cos(p0) * R;
            float y1 = Mth.sin(p1) * R, rad1 = Mth.cos(p1) * R;

            for (int i = 0; i < segs; i++) {
                float a0 = (i / (float) segs) * Mth.TWO_PI;
                float a1 = ((i + 1) / (float) segs) * Mth.TWO_PI;
                float c0 = Mth.cos(a0), s0 = Mth.sin(a0);
                float c1 = Mth.cos(a1), s1 = Mth.sin(a1);

                buf.addVertex(mat, c0 * rad0, y0, s0 * rad0).setColor(r0, g0, b0, 1.0f);
                buf.addVertex(mat, c1 * rad0, y0, s1 * rad0).setColor(r0, g0, b0, 1.0f);
                buf.addVertex(mat, c1 * rad1, y1, s1 * rad1).setColor(r1, g1, b1, 1.0f);
                buf.addVertex(mat, c0 * rad1, y1, s0 * rad1).setColor(r1, g1, b1, 1.0f);
            }
        }
        drawIfNonNull(buf);
    }

    private static float domeBlend(float pitch) {
        if (pitch <= 0.0f) return 0.0f;
        return Mth.clamp(pitch / Mth.HALF_PI, 0.0f, 1.0f);
    }

    private void renderStarfield(PoseStack poseStack, AlienDimensionProfile p, float timeOfDay, float alpha) {
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-35.0f));
        poseStack.mulPose(Axis.XP.rotationDegrees(timeOfDay * 360.0f));

        Matrix4f mat = poseStack.last().pose();
        BufferBuilder buf = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        SplittableRandom rng = new SplittableRandom(p.seed() ^ 0x57A4F1E1DL);

        float sr = ((p.starColor() >> 16) & 0xFF) / 255.0f;
        float sg = ((p.starColor() >> 8) & 0xFF) / 255.0f;
        float sb = (p.starColor() & 0xFF) / 255.0f;

        for (int i = 0; i < 320; i++) {
            double u = rng.nextDouble() * 2.0 - 1.0;
            double v = rng.nextDouble() * 2.0 - 1.0;
            double w = rng.nextDouble() * 2.0 - 1.0;
            double lenSq = u * u + v * v + w * w;
            if (lenSq < 0.01 || lenSq > 1.0) continue;
            double inv = 1.0 / Math.sqrt(lenSq);
            double dx = u * inv, dy = v * inv, dz = w * inv;
            float dist = 92.0f;
            float cx = (float) (dx * dist), cy = (float) (dy * dist), cz = (float) (dz * dist);

            float size = 0.22f + (float) rng.nextDouble() * 0.42f;
            float bright = (0.55f + (float) rng.nextDouble() * 0.45f) * alpha;
            float r = Mth.clamp(sr + (float) (rng.nextDouble() - 0.5) * 0.25f, 0.3f, 1.0f);
            float g = Mth.clamp(sg + (float) (rng.nextDouble() - 0.5) * 0.20f, 0.3f, 1.0f);
            float b = Mth.clamp(sb + (float) (rng.nextDouble() - 0.5) * 0.25f, 0.3f, 1.0f);

            // Tangent basis for camera-facing quad
            double ax = Math.abs(dy) < 0.9 ? 0.0 : 1.0;
            double ay = Math.abs(dy) < 0.9 ? 1.0 : 0.0;
            double tx = ay * dz;
            double ty = -ax * dz;
            double tz = ax * dy - ay * dx;
            double tl = Math.sqrt(tx * tx + ty * ty + tz * tz);
            if (tl < 1e-4) continue;
            tx = (tx / tl) * size; ty = (ty / tl) * size; tz = (tz / tl) * size;
            double bx = (dy * tz - dz * ty);
            double by = (dz * tx - dx * tz);
            double bz = (dx * ty - dy * tx);

            buf.addVertex(mat, (float) (cx - tx - bx), (float) (cy - ty - by), (float) (cz - tz - bz)).setColor(r, g, b, bright);
            buf.addVertex(mat, (float) (cx + tx - bx), (float) (cy + ty - by), (float) (cz + tz - bz)).setColor(r, g, b, bright);
            buf.addVertex(mat, (float) (cx + tx + bx), (float) (cy + ty + by), (float) (cz + tz + bz)).setColor(r, g, b, bright);
            buf.addVertex(mat, (float) (cx - tx + bx), (float) (cy - ty + by), (float) (cz - tz + bz)).setColor(r, g, b, bright);
        }

        drawIfNonNull(buf);
        poseStack.popPose();
    }

    private void renderSunDisc(PoseStack poseStack, float pitchDeg, float yawOffsetDeg, float radius, int rgb, float alpha) {
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-90.0f + yawOffsetDeg));
        poseStack.mulPose(Axis.XP.rotationDegrees(pitchDeg));

        Matrix4f mat = poseStack.last().pose();
        float r = ((rgb >> 16) & 0xFF) / 255.0f;
        float g = ((rgb >> 8) & 0xFF) / 255.0f;
        float b = (rgb & 0xFF) / 255.0f;
        float y = 86.0f;

        // Soft outer corona + bright inner solar core
        BufferBuilder buf = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        float halo = radius * 1.9f;
        buf.addVertex(mat, -halo, y - 0.2f, -halo).setColor(r, g, b, alpha * 0.28f);
        buf.addVertex(mat, halo, y - 0.2f, -halo).setColor(r, g, b, alpha * 0.28f);
        buf.addVertex(mat, halo, y - 0.2f, halo).setColor(r, g, b, alpha * 0.28f);
        buf.addVertex(mat, -halo, y - 0.2f, halo).setColor(r, g, b, alpha * 0.28f);

        buf.addVertex(mat, -radius, y, -radius).setColor(Math.min(1f, r + 0.2f), Math.min(1f, g + 0.2f), Math.min(1f, b + 0.2f), alpha);
        buf.addVertex(mat, radius, y, -radius).setColor(Math.min(1f, r + 0.2f), Math.min(1f, g + 0.2f), Math.min(1f, b + 0.2f), alpha);
        buf.addVertex(mat, radius, y, radius).setColor(Math.min(1f, r + 0.2f), Math.min(1f, g + 0.2f), Math.min(1f, b + 0.2f), alpha);
        buf.addVertex(mat, -radius, y, radius).setColor(Math.min(1f, r + 0.2f), Math.min(1f, g + 0.2f), Math.min(1f, b + 0.2f), alpha);

        drawIfNonNull(buf);
        poseStack.popPose();
    }

    private void renderRingedGasGiant(PoseStack poseStack, AlienDimensionProfile p, float timeOfDay) {
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(42.0f + timeOfDay * 18.0f));
        poseStack.mulPose(Axis.XP.rotationDegrees(-36.0f));

        Matrix4f mat = poseStack.last().pose();
        float r = ((p.gasGiantColor() >> 16) & 0xFF) / 255.0f;
        float g = ((p.gasGiantColor() >> 8) & 0xFF) / 255.0f;
        float b = (p.gasGiantColor() & 0xFF) / 255.0f;

        float dist = 82.0f;
        float rad = 16.5f;
        int segs = 20;

        // Planet disc rendered as a smooth shaded polygon fan via quads
        BufferBuilder buf = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i < segs; i++) {
            float a0 = (i / (float) segs) * Mth.TWO_PI;
            float a1 = ((i + 1) / (float) segs) * Mth.TWO_PI;
            float c0 = Mth.cos(a0) * rad, s0 = Mth.sin(a0) * rad;
            float c1 = Mth.cos(a1) * rad, s1 = Mth.sin(a1) * rad;

            float shade0 = 0.65f + 0.35f * Mth.sin(a0);
            float shade1 = 0.65f + 0.35f * Mth.sin(a1);
            buf.addVertex(mat, 0, dist, 0).setColor(r * 0.92f, g * 0.92f, b * 0.92f, 0.96f);
            buf.addVertex(mat, c0, dist, s0).setColor(r * shade0, g * shade0, b * shade0, 0.96f);
            buf.addVertex(mat, c1, dist, s1).setColor(r * shade1, g * shade1, b * shade1, 0.96f);
            buf.addVertex(mat, 0, dist, 0).setColor(r * 0.92f, g * 0.92f, b * 0.92f, 0.96f);
        }
        drawIfNonNull(buf);

        // Tilted planetary rings
        poseStack.translate(0, dist - 0.5f, 0);
        poseStack.mulPose(Axis.ZP.rotationDegrees(p.ringTiltDegrees()));
        poseStack.mulPose(Axis.XP.rotationDegrees(66.0f));
        Matrix4f rMat = poseStack.last().pose();

        float rr = ((p.ringColor() >> 16) & 0xFF) / 255.0f;
        float rg = ((p.ringColor() >> 8) & 0xFF) / 255.0f;
        float rb = (p.ringColor() & 0xFF) / 255.0f;

        BufferBuilder ringBuf = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        float innerR = rad * 1.32f;
        float outerR = rad * 2.25f;
        for (int i = 0; i < 28; i++) {
            float a0 = (i / 28.0f) * Mth.TWO_PI;
            float a1 = ((i + 1) / 28.0f) * Mth.TWO_PI;
            float c0 = Mth.cos(a0), s0 = Mth.sin(a0);
            float c1 = Mth.cos(a1), s1 = Mth.sin(a1);

            ringBuf.addVertex(rMat, c0 * innerR, 0, s0 * innerR).setColor(rr, rg, rb, 0.58f);
            ringBuf.addVertex(rMat, c1 * innerR, 0, s1 * innerR).setColor(rr, rg, rb, 0.58f);
            ringBuf.addVertex(rMat, c1 * outerR, 0, s1 * outerR).setColor(rr * 0.8f, rg * 0.8f, rb * 0.8f, 0.22f);
            ringBuf.addVertex(rMat, c0 * outerR, 0, s0 * outerR).setColor(rr * 0.8f, rg * 0.8f, rb * 0.8f, 0.22f);
        }
        drawIfNonNull(ringBuf);
        poseStack.popPose();
    }

    private void renderAuroraRibbons(PoseStack poseStack, AlienDimensionProfile p, float time) {
        Matrix4f mat = poseStack.last().pose();
        float r = ((p.auroraColor() >> 16) & 0xFF) / 255.0f;
        float g = ((p.auroraColor() >> 8) & 0xFF) / 255.0f;
        float b = (p.auroraColor() & 0xFF) / 255.0f;

        BufferBuilder buf = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        float yLow = 42.0f;
        float yHigh = 64.0f;
        int steps = 20;
        for (int i = 0; i < steps; i++) {
            float t0 = (i / (float) steps) * 2.0f - 1.0f;
            float t1 = ((i + 1) / (float) steps) * 2.0f - 1.0f;
            float x0 = t0 * 75.0f;
            float x1 = t1 * 75.0f;
            float z0 = -45.0f + Mth.sin(t0 * 4.0f + time * 0.015f) * 14.0f;
            float z1 = -45.0f + Mth.sin(t1 * 4.0f + time * 0.015f) * 14.0f;
            float fade0 = 1.0f - Math.abs(t0);
            float fade1 = 1.0f - Math.abs(t1);

            buf.addVertex(mat, x0, yLow, z0).setColor(r, g, b, 0.30f * fade0);
            buf.addVertex(mat, x1, yLow, z1).setColor(r, g, b, 0.30f * fade1);
            buf.addVertex(mat, x1, yHigh, z1).setColor(r * 0.5f, g * 0.9f, b, 0.0f);
            buf.addVertex(mat, x0, yHigh, z0).setColor(r * 0.5f, g * 0.9f, b, 0.0f);
        }
        drawIfNonNull(buf);
    }

    private static void drawIfNonNull(BufferBuilder buf) {
        MeshData mesh = buf.build();
        if (mesh != null) {
            BufferUploader.drawWithShader(mesh);
        }
    }
}
