package com.alien.dimension.block;

import com.alien.dimension.Aliendimensions;
import com.alien.dimension.client.model.AlienModelLoaders;
import com.alien.dimension.client.model.SurfaceFoliageBakedModel;
import com.alien.dimension.registry.ModBlocks;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class M2BlockAssetsAndSurfaceFoliageTest {

    private static final List<String> PLANT_AND_NON_FULL_MODELS = List.of(
            "alien_frond",
            "alien_frond_2",
            "alien_spore_bloom",
            "alien_spore_bloom_2",
            "alien_reed",
            "alien_tendril",
            "alien_tendril_tip",
            "alien_crystal_spire",
            "alien_fungal_shelf",
            "mycelial_spore_pod",
            "carnivorous_trap_open",
            "carnivorous_trap_closed",
            "carnivorous_trap_digesting",
            "alien_rift_portal_ew",
            "alien_rift_portal_ns"
    );

    @Test
    void surfaceFoliageConstantsAndLoaderIdsMatchContract() {
        assertEquals(0.2f, SurfaceFoliageBakedModel.HORIZONTAL_OFFSET, 1e-6f);
        assertEquals(0.1f, SurfaceFoliageBakedModel.VERTICAL_OFFSET, 1e-6f);
        assertEquals(1.4f, SurfaceFoliageBakedModel.LEAF_SCALE, 1e-6f);
        assertFalse(SurfaceFoliageBakedModel.DENSE_MODE);
        assertEquals(64, SurfaceFoliageBakedModel.VARIANT_COUNT);

        assertEquals(Aliendimensions.MODID + ":surface_foliage", AlienModelLoaders.SURFACE_FOLIAGE_LOADER.toString());
        assertEquals(Aliendimensions.MODID + ":connective_block", AlienModelLoaders.CONNECTIVE_BLOCK_LOADER.toString());
    }

    @Test
    void surfaceFoliageCullingAndNullSafety() {
        assertTrue(SurfaceFoliageBakedModel.hasExposedFace(null, null));
        assertFalse(SurfaceFoliageBakedModel.isOccludingOrCanopy(null, null, null));
        assertEquals(0, SurfaceFoliageBakedModel.computeVariantIndex(null));
        assertEquals(0, SurfaceFoliageBakedModel.computePreferUpLight(null, null));

        int v1 = SurfaceFoliageBakedModel.computeVariantIndex(new BlockPos(10, 70, -14));
        int v2 = SurfaceFoliageBakedModel.computeVariantIndex(new BlockPos(10, 70, -14));
        assertEquals(v1, v2);
        assertTrue(v1 >= 0 && v1 < SurfaceFoliageBakedModel.VARIANT_COUNT);

        StubLightBlockGetter level = new StubLightBlockGetter();
        BlockPos center = new BlockPos(4, 70, 4);
        for (Direction dir : Direction.values()) {
            level.set(center.relative(dir), dir == Direction.DOWN
                    ? Blocks.STONE.defaultBlockState()
                    : ModBlocks.ALIEN_CANOPY.get().defaultBlockState());
        }
        assertFalse(SurfaceFoliageBakedModel.hasExposedFace(level, center),
                "Canopy surrounded by ALIEN_CANOPY/solid blocks must have no exposed faces");

        level.set(center.above(), Blocks.AIR.defaultBlockState());
        assertTrue(SurfaceFoliageBakedModel.hasExposedFace(level, center),
                "Canopy with at least one air neighbor must report exposed face");
    }

    @Test
    void alienCanopyAndTurfModelsFollowF11AndF12bSpecs() throws IOException {
        JsonObject canopy = readJson("assets/aliendimensions/models/block/alien_canopy.json");
        assertEquals("aliendimensions:surface_foliage", canopy.get("loader").getAsString());
        assertFalse(canopy.get("ambientocclusion").getAsBoolean());
        JsonArray canopyElements = canopy.getAsJsonArray("elements");
        assertEquals(1, canopyElements.size(), "alien_canopy.json must keep only core_cube");
        assertEquals("core_cube", canopyElements.get(0).getAsJsonObject().get("name").getAsString());

        JsonObject turf = readJson("assets/aliendimensions/models/block/alien_turf.json");
        assertFalse(turf.get("ambientocclusion").getAsBoolean());
        JsonArray turfElements = turf.getAsJsonArray("elements");
        assertEquals(2, turfElements.size(), "alien_turf.json must remove tuft elements 3 and 4");
        JsonObject overlay = turfElements.get(1).getAsJsonObject();
        JsonArray overlayFrom = overlay.getAsJsonArray("from");
        JsonArray overlayTo = overlay.getAsJsonArray("to");
        assertNotEquals(0.0, overlayFrom.get(0).getAsDouble(), 1e-6);
        assertEquals(0.0, overlayFrom.get(1).getAsDouble(), 1e-6);
        assertNotEquals(16.0, overlayTo.get(0).getAsDouble(), 1e-6);
        assertEquals(16.0, overlayTo.get(1).getAsDouble(), 1e-6);
    }

    @Test
    void plantAndNonFullModelsDisableAoAndStayWithin0To16Bounds() throws IOException {
        for (String modelName : PLANT_AND_NON_FULL_MODELS) {
            String path = "assets/aliendimensions/models/block/" + modelName + ".json";
            JsonObject root = readJson(path);
            assertTrue(root.has("ambientocclusion") && !root.get("ambientocclusion").getAsBoolean(),
                    modelName + " must set ambientocclusion: false");

            JsonArray elements = root.getAsJsonArray("elements");
            assertNotNull(elements, modelName + " missing elements");
            for (int i = 0; i < elements.size(); i++) {
                JsonObject el = elements.get(i).getAsJsonObject();
                assertTrue(el.has("shade") && !el.get("shade").getAsBoolean(),
                        modelName + " element " + i + " must set shade: false");
                assertElementBoundsIn0To16(modelName + "[" + i + "]", el);
            }
        }
    }

    @Test
    void tendrilAssetsAndClimbableTagAreConfigured() throws IOException {
        var urls = M2BlockAssetsAndSurfaceFoliageTest.class.getClassLoader()
                .getResources("data/minecraft/tags/block/climbable.json");
        boolean foundModTag = false;
        while (urls.hasMoreElements()) {
            var url = urls.nextElement();
            try (InputStream is = url.openStream();
                 InputStreamReader reader = new InputStreamReader(is, StandardCharsets.UTF_8)) {
                JsonObject climbable = JsonParser.parseReader(reader).getAsJsonObject();
                if (climbable.has("values")) {
                    for (JsonElement el : climbable.getAsJsonArray("values")) {
                        if ("aliendimensions:alien_tendril".equals(el.getAsString())) {
                            assertTrue(climbable.has("replace") && !climbable.get("replace").getAsBoolean(),
                                    "climbable.json must set replace: false");
                            foundModTag = true;
                        }
                    }
                }
            }
        }
        assertTrue(foundModTag, "climbable.json on classpath must include aliendimensions:alien_tendril");

        JsonObject tendrilBs = readJson("assets/aliendimensions/blockstates/alien_tendril.json");
        JsonObject variants = tendrilBs.getAsJsonObject("variants");
        assertTrue(variants.has("tip=true"), "alien_tendril blockstate missing tip=true");
        assertTrue(variants.has("tip=false"), "alien_tendril blockstate missing tip=false");

        JsonObject tendrilModel = readJson("assets/aliendimensions/models/block/alien_tendril.json");
        for (JsonElement el : tendrilModel.getAsJsonArray("elements")) {
            JsonObject obj = el.getAsJsonObject();
            assertEquals(0.0, obj.getAsJsonArray("from").get(1).getAsDouble(), 1e-4);
            assertEquals(16.0, obj.getAsJsonArray("to").get(1).getAsDouble(), 1e-4);
        }
    }

    @Test
    void connectiveBlockModelsAndBlockstatesMatchContract() throws IOException {
        for (String name : List.of("alien_bricks", "alien_crystal_block", "alien_stem")) {
            JsonObject model = readJson("assets/aliendimensions/models/block/" + name + ".json");
            assertEquals("aliendimensions:connective_block", model.get("loader").getAsString(),
                    name + " must use aliendimensions:connective_block loader");
            JsonObject faces = model.getAsJsonArray("elements").get(0).getAsJsonObject().getAsJsonObject("faces");
            for (Direction dir : Direction.values()) {
                JsonObject face = faces.getAsJsonObject(dir.getName());
                assertNotNull(face, name + " missing face " + dir.getName());
                assertEquals(dir.getName(), face.get("cullface").getAsString(),
                        name + " face " + dir.getName() + " missing matching cullface");
                assertEquals(0, face.get("tintindex").getAsInt());
            }

            JsonObject bs = readJson("assets/aliendimensions/blockstates/" + name + ".json");
            assertTrue(bs.has("multipart"), name + " blockstate must use multipart");
        }
    }

    private static void assertElementBoundsIn0To16(String label, JsonObject el) {
        JsonArray from = el.getAsJsonArray("from");
        JsonArray to = el.getAsJsonArray("to");
        double fx = from.get(0).getAsDouble();
        double fy = from.get(1).getAsDouble();
        double fz = from.get(2).getAsDouble();
        double tx = to.get(0).getAsDouble();
        double ty = to.get(1).getAsDouble();
        double tz = to.get(2).getAsDouble();

        assertInRange(label + " unrotated from/to", fx, fy, fz);
        assertInRange(label + " unrotated from/to", tx, ty, tz);

        if (el.has("rotation")) {
            JsonObject rot = el.getAsJsonObject("rotation");
            JsonArray origin = rot.getAsJsonArray("origin");
            double ox = origin.get(0).getAsDouble();
            double oy = origin.get(1).getAsDouble();
            double oz = origin.get(2).getAsDouble();
            String axis = rot.get("axis").getAsString();
            double angleRad = Math.toRadians(rot.get("angle").getAsDouble());
            double cos = Math.cos(angleRad);
            double sin = Math.sin(angleRad);

            double[] xs = {fx, tx};
            double[] ys = {fy, ty};
            double[] zs = {fz, tz};
            for (double x : xs) {
                for (double y : ys) {
                    for (double z : zs) {
                        double dx = x - ox;
                        double dy = y - oy;
                        double dz = z - oz;
                        double rx = x, ry = y, rz = z;
                        switch (axis) {
                            case "x" -> {
                                ry = oy + dy * cos - dz * sin;
                                rz = oz + dy * sin + dz * cos;
                            }
                            case "y" -> {
                                rx = ox + dx * cos + dz * sin;
                                rz = oz - dx * sin + dz * cos;
                            }
                            case "z" -> {
                                rx = ox + dx * cos - dy * sin;
                                ry = oy + dx * sin + dy * cos;
                            }
                            default -> fail("Unknown axis: " + axis);
                        }
                        assertInRange(label + " rotated corner", rx, ry, rz);
                    }
                }
            }
        }
    }

    private static void assertInRange(String label, double x, double y, double z) {
        double eps = 1e-4;
        assertTrue(x >= -eps && x <= 16.0 + eps, () -> label + " X out of [0..16]: " + x);
        assertTrue(y >= -eps && y <= 16.0 + eps, () -> label + " Y out of [0..16]: " + y);
        assertTrue(z >= -eps && z <= 16.0 + eps, () -> label + " Z out of [0..16]: " + z);
    }

    private static JsonObject readJson(String resourcePath) throws IOException {
        try (InputStream is = M2BlockAssetsAndSurfaceFoliageTest.class.getClassLoader().getResourceAsStream(resourcePath)) {
            assertNotNull(is, "Missing resource on classpath: " + resourcePath);
            try (InputStreamReader reader = new InputStreamReader(is, StandardCharsets.UTF_8)) {
                return JsonParser.parseReader(reader).getAsJsonObject();
            }
        }
    }

    private static final class StubLightBlockGetter implements BlockAndTintGetter {
        private final Map<BlockPos, BlockState> blocks = new HashMap<>();

        void set(BlockPos pos, BlockState state) {
            blocks.put(pos.immutable(), state);
        }

        @Override
        public float getShade(Direction direction, boolean shade) {
            return 1.0f;
        }

        @Override
        public LevelLightEngine getLightEngine() {
            return null;
        }

        @Override
        public int getBlockTint(BlockPos pos, ColorResolver resolver) {
            return 0xFFFFFF;
        }

        @Override
        public int getBrightness(LightLayer type, BlockPos pos) {
            return type == LightLayer.SKY ? 15 : 0;
        }

        @Override
        public int getRawBrightness(BlockPos pos, int amount) {
            return 15 - amount;
        }

        @Override
        public BlockEntity getBlockEntity(BlockPos pos) {
            return null;
        }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            return blocks.getOrDefault(pos, Blocks.AIR.defaultBlockState());
        }

        @Override
        public FluidState getFluidState(BlockPos pos) {
            return Fluids.EMPTY.defaultFluidState();
        }

        @Override
        public int getHeight() {
            return 384;
        }

        @Override
        public int getMinBuildHeight() {
            return -64;
        }
    }
}
