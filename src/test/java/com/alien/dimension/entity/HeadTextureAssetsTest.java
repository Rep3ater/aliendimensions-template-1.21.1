package com.alien.dimension.entity;

import com.alien.dimension.client.entity.AlienHeadArchetypes.HeadArchetype;
import com.alien.dimension.client.entity.AlienHeadArchetypes.HeadPartSpec;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class HeadTextureAssetsTest {

    private static final String HEADS_RESOURCE_PREFIX = "assets/aliendimensions/textures/entity/heads/";

    private static BufferedImage loadHeadResource(String fileName) throws Exception {
        String resourcePath = HEADS_RESOURCE_PREFIX + fileName;
        try (InputStream is = HeadTextureAssetsTest.class.getClassLoader().getResourceAsStream(resourcePath)) {
            assertNotNull(is, "Missing head texture resource on classpath: " + resourcePath);
            BufferedImage img = ImageIO.read(is);
            assertNotNull(img, "Unreadable PNG resource: " + resourcePath);
            return img;
        }
    }

    @Test
    void all18ArchetypeTexturesDetailsAndEmissivesExistAndMatchTileDimensions() throws Exception {
        for (HeadArchetype arch : HeadArchetype.values()) {
            String base = arch.assetBase();
            BufferedImage skin = loadHeadResource(base + ".png");
            BufferedImage det = loadHeadResource(base + "_details.png");
            BufferedImage emi = loadHeadResource(base + "_emissive.png");

            assertEquals(arch.tileW, skin.getWidth(), base + ".png width mismatch");
            assertEquals(arch.tileH, skin.getHeight(), base + ".png height mismatch");
            assertEquals(arch.tileW, det.getWidth(), base + "_details.png width mismatch");
            assertEquals(arch.tileH, det.getHeight(), base + "_details.png height mismatch");
            assertEquals(arch.tileW, emi.getWidth(), base + "_emissive.png width mismatch");
            assertEquals(arch.tileH, emi.getHeight(), base + "_emissive.png height mismatch");

            // Every part UV slot must have opaque pixels in skin PNG
            for (HeadPartSpec spec : arch.parts) {
                int pw = spec.w() == 0 ? 2 * spec.d() : (spec.d() == 0 ? 2 * spec.w() : 2 * spec.d() + 2 * spec.w());
                int ph = spec.h() == 0 ? spec.d() : (spec.d() == 0 ? spec.h() : spec.d() + spec.h());
                int opaque = 0;
                for (int y = spec.localV(); y < spec.localV() + ph; y++) {
                    for (int x = spec.localU(); x < spec.localU() + pw; x++) {
                        if (((skin.getRGB(x, y) >>> 24) & 0xFF) > 0) {
                            opaque++;
                        }
                    }
                }
                assertTrue(opaque > 0, base + ".png part " + spec.partName() + " has 0 opaque pixels");
            }

            // No pixel leakage outside allocated archetype part UV boxes
            for (int y = 0; y < arch.tileH; y++) {
                for (int x = 0; x < arch.tileW; x++) {
                    if (!isInsideAnyPart(arch, x, y)) {
                        assertEquals(0, (skin.getRGB(x, y) >>> 24) & 0xFF,
                                base + ".png leaked opaque pixel outside UV boxes at (" + x + "," + y + ")");
                        assertEquals(0, (emi.getRGB(x, y) >>> 24) & 0xFF,
                                base + "_emissive.png leaked opaque pixel outside UV boxes at (" + x + "," + y + ")");
                    }
                }
            }

            int emiOpaque = 0;
            for (int y = 0; y < arch.tileH; y++) {
                for (int x = 0; x < arch.tileW; x++) {
                    if (((emi.getRGB(x, y) >>> 24) & 0xFF) > 0) emiOpaque++;
                }
            }
            assertTrue(emiOpaque > 0, base + "_emissive.png must have glowing eye/accent pixels");
        }
    }

    @Test
    void optionalStateOverlaysExistAndLoadCleanly() throws Exception {
        List<String> overlays = List.of(
                "amphibian_warped_toad_blink.png",
                "mammal_jerboa_raycat_blink.png",
                "insect_leafcutter_ant_angry.png",
                "aquatic_eldritch_farseer_angry.png"
        );
        for (String name : overlays) {
            BufferedImage img = loadHeadResource(name);
            assertTrue(img.getWidth() >= 32 && img.getHeight() == 32,
                    name + " must be 32x32 or 64x32");
        }
    }

    private static boolean isInsideAnyPart(HeadArchetype arch, int x, int y) {
        for (HeadPartSpec spec : arch.parts) {
            int pw = spec.w() == 0 ? 2 * spec.d() : (spec.d() == 0 ? 2 * spec.w() : 2 * spec.d() + 2 * spec.w());
            int ph = spec.h() == 0 ? spec.d() : (spec.d() == 0 ? spec.h() : spec.d() + spec.h());
            if (x >= spec.localU() && x < spec.localU() + pw && y >= spec.localV() && y < spec.localV() + ph) {
                return true;
            }
        }
        return false;
    }
}
