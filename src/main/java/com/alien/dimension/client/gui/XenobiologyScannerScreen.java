package com.alien.dimension.client.gui;

import com.alien.dimension.compat.MinepathyCompat;
import com.alien.dimension.compat.PixelGoreCompat;
import com.alien.dimension.core.AlienDimensionProfile;
import com.alien.dimension.core.AlienSpeciesGenome;
import com.alien.dimension.core.AlienSpeciesGenome.TrophicRole;
import com.alien.dimension.entity.AlienCreatureEntity;
import com.alien.dimension.network.GiveAlienSpawnEggPayload;
import com.alien.dimension.registry.ModEntities;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.*;

/**
 * Interactive Xenobiology Concept-Map GUI for inspecting an alien dimension's entire living
 * and abiotic ecosystem:
 * - Mouse-drag panning & scroll-wheel zooming across the trophic web canvas
 * - Click any LIVING node (fauna, flora, carnivorous plant, fungi) -> isolates ONLY that node
 *   and its directly connected ecological links, shows its live rotating 3D model, custom AI,
 *   diet/relationships, and lets you extract its Spawn Egg!
 * - Click any NON-LIVING abiotic node (Stellar Energy, Detritus, Geothermal Vents, Mineral Substrate)
 *   -> reveals ALL nodes and edges in the full concept map again!
 */
public class XenobiologyScannerScreen extends Screen {

    private record EcoNode(
            String id,
            String title,
            String subtitle,
            boolean isLiving,
            int accentColor,
            int secondaryColor,
            float worldX,
            float worldY,
            int speciesIndex,   // 0..7 for fauna, -1 for flora/fungi/abiotic
            List<String> aiNotes
    ) {}

    private record EcoEdge(String fromId, String toId, String label, int color) {}

    private final AlienDimensionProfile profile;
    private final List<EcoNode> nodes = new ArrayList<>();
    private final Map<String, EcoNode> nodeById = new LinkedHashMap<>();
    private final List<EcoEdge> edges = new ArrayList<>();
    private final Map<Integer, AlienCreatureEntity> previewCache = new HashMap<>();

    // Viewport pan & zoom state
    private float panX = 0.0f;
    private float panY = 0.0f;
    private float zoom = 1.0f;
    private boolean draggingCanvas = false;
    private double dragStartX, dragStartY;
    private float panStartX, panStartY;

    // Selection & direct-connection isolation state
    @Nullable private String selectedNodeId = null;
    private boolean isolateDirectConnections = false;
    private float modelSpin = 0.0f;

    // Layout bounds
    private int canvasLeft, canvasTop, canvasRight, canvasBottom;
    private int sidebarLeft, sidebarWidth;
    private Button takeEggButton;

    public XenobiologyScannerScreen(AlienDimensionProfile profile, int preselectedSpeciesIndex) {
        super(Component.literal("Xenobiology Concept Map — " + profile.planetName()));
        this.profile = profile;
        buildEcosystemGraph();
        if (preselectedSpeciesIndex >= 0 && preselectedSpeciesIndex < profile.faunaSpecies().size()) {
            this.selectedNodeId = "species_" + preselectedSpeciesIndex;
            this.isolateDirectConnections = true;
        }
    }

    private void buildEcosystemGraph() {
        nodes.clear();
        nodeById.clear();
        edges.clear();

        // --- NON-LIVING ABIOTIC NODES (clicking any of these reveals ALL nodes!) ---
        addNode(new EcoNode("abiotic_star", "Stellar Radiation", profile.starClass().displayName, false,
                profile.primarySunColor(), profile.skyHorizonColor(), -240, -185, -1,
                List.of("Non-living planetary energy source.",
                        profile.starClass().description,
                        "Drives native photosynthetic pigment hue & bioluminescence.")));

        addNode(new EcoNode("abiotic_vents", "Hydrothermal Vents", "Geothermal Chemosynthesis", false,
                0xFF7733, 0xCC4422, 240, -185, -1,
                List.of("Non-living volcanic heat & mineral plumes.",
                        "Anchors chemosynthetic tube colonies and rich mineral beds.",
                        "Click any non-living node to reveal the entire ecosystem!")));

        addNode(new EcoNode("abiotic_detritus", "Organic Detritus", "Nutrient Biomass Pool", false,
                0x9E8458, 0x6B5838, 0, 200, -1,
                List.of("Non-living nutrient reserve created by predator kills, deaths & carnivorous plants.",
                        "Consumed by Decomposers & Living Fungi to regenerate Alien Turf and sprout new Flora!")));

        addNode(new EcoNode("abiotic_minerals", "Mineral Substrate", profile.chemistry().displayName, false,
                profile.crystalColor(), profile.stoneColor(), 265, 195, -1,
                List.of("Non-living planetary geology (" + profile.tectonicPreset().displayName + ").",
                        "Gravity: " + String.format("%.2fG", profile.gravity()) + " | Potency Tier " + profile.potencyTier(),
                        "Harvested blocks retain custom NBT for procedural Xeno-Blades, Pickaxes & Bio-Elixirs!")));

        // --- LIVING PRIMARY PRODUCERS, CARNIVOROUS PLANTS & FUNGI ---
        String mainFlora = profile.floraSpecies().isEmpty() ? "Alien Canopy" : profile.floraSpecies().get(0).commonName();
        addNode(new EcoNode("flora_canopy", mainFlora, "Photosynthetic Producer", true,
                profile.floraPrimaryColor(), profile.biolumColor(), -165, -95, -1,
                List.of("Primary producer evolved for " + profile.starClass().displayName + ".",
                        "Produces edible fronds & bioluminescent nectar bulbs for Herbivores.",
                        "Hosts wall-mounted Alien Bracket Fungi & sheds root detritus.")));

        addNode(new EcoNode("flora_carnivore", profile.carnivorousPlantName(), "Carnivorous Plant", true,
                0xE03E58, profile.biolumColor(), 15, -95, -1,
                List.of("Living 3D predatory plant with OPEN -> CLOSED -> DIGESTING AI states.",
                        "Lures small prey & parasites toward its glowing nectar core.",
                        "Snaps shut with " + profile.chemistry().displayName + " digestive toxins and excretes Organic Detritus!")));

        addNode(new EcoNode("flora_fungi", profile.fungusName(), "Living Spore Fungi", true,
                profile.floraSecondaryColor(), profile.biolumColor(), 185, -95, -1,
                List.of("Interactive 3D fungal colony reacting to nearby movement.",
                        "Emits dimension-chemistry spore clouds when disturbed.",
                        MinepathyCompat.isLoaded() ? "Minepathy Compat: Airborne spores can transmit alien pathogens!" : "Spreads organically onto adjacent Organic Detritus blocks.")));

        // --- LIVING FAUNA SPECIES (0..7) ---
        float[][] coords = {
                {-210, 15},   // 0: Fleet Herbivore
                {-85,  25},   // 1: Megafauna Herbivore
                {-150, 120},  // 2: Meso-Predator
                {55,   15},   // 3: Commensal Symbiont
                {-25,  135},  // 4: Apex Predator
                {190,  25},   // 5: Ectoparasite
                {105,  125},  // 6: Surface Decomposer
                {235,  115}   // 7: Niche Specialist (Commensal/Decomposer)
        };

        for (int i = 0; i < profile.faunaSpecies().size() && i < coords.length; i++) {
            AlienSpeciesGenome g = profile.faunaSpecies().get(i);
            addNode(new EcoNode(
                    "species_" + i,
                    g.commonName(),
                    g.trophicRole().displayName,
                    true,
                    g.primaryBodyColor(),
                    g.biolumEyeColor(),
                    coords[i][0], coords[i][1],
                    i,
                    buildAiNotes(g)
            ));
        }

        // --- DIRECTED ECOLOGICAL EDGES ---
        edges.add(new EcoEdge("abiotic_star", "flora_canopy", "FUELS", 0xFFE066));
        edges.add(new EcoEdge("abiotic_star", "flora_carnivore", "FUELS", 0xFFE066));
        edges.add(new EcoEdge("abiotic_vents", "flora_fungi", "WARMS", 0xFF8844));
        edges.add(new EcoEdge("abiotic_minerals", "flora_canopy", "MINERALS", 0x77CCFF));

        // Herbivores graze flora
        edges.add(new EcoEdge("species_0", "flora_canopy", "GRAZES", 0x55EE88));
        edges.add(new EcoEdge("species_1", "flora_canopy", "BROWSES", 0x55EE88));

        // Carnivorous plant traps small fauna & feeds detritus
        edges.add(new EcoEdge("flora_carnivore", "species_0", "TRAPS", 0xFF5566));
        edges.add(new EcoEdge("flora_carnivore", "species_5", "TRAPS", 0xFF5566));
        edges.add(new EcoEdge("flora_carnivore", "abiotic_detritus", "EXCRETES", 0xCCAA55));

        // Meso-predator & Apex predator trophic cascade
        edges.add(new EcoEdge("species_2", "species_0", "HUNTS", 0xFF5544));
        edges.add(new EcoEdge("species_2", "abiotic_detritus", "LEAVES KILL", 0xCC9944));

        edges.add(new EcoEdge("species_4", "species_0", "HUNTS", 0xFF3333));
        edges.add(new EcoEdge("species_4", "species_1", "HUNTS", 0xFF3333));
        edges.add(new EcoEdge("species_4", "species_2", "HUNTS", 0xFF3333));
        edges.add(new EcoEdge("species_4", "abiotic_detritus", "LEAVES KILL", 0xCC9944));

        // Commensalism & mutualistic parasite cleaning
        edges.add(new EcoEdge("species_3", "species_1", "ESCORTS", 0x55DDFF));
        edges.add(new EcoEdge("species_3", "species_5", "CLEANS", 0x55DDFF));

        // Ectoparasitism
        edges.add(new EcoEdge("species_5", "species_1", "PARASITIZES", 0xEE55DD));
        edges.add(new EcoEdge("species_5", "species_2", "PARASITIZES", 0xEE55DD));
        edges.add(new EcoEdge("species_5", "species_4", "PARASITIZES", 0xEE55DD));

        // Decomposers & Living Fungi close the nutrient cycle!
        edges.add(new EcoEdge("species_6", "abiotic_detritus", "DECOMPOSES", 0xDDBB55));
        edges.add(new EcoEdge("species_6", "flora_canopy", "REGROWS", 0x66EE99));
        edges.add(new EcoEdge("flora_fungi", "abiotic_detritus", "COLONIZES", 0xBB77FF));

        // Slot 7 dynamic niche (Commensal or Decomposer)
        if (profile.faunaSpecies().size() > 7) {
            if (profile.faunaSpecies().get(7).trophicRole() == TrophicRole.COMMENSAL) {
                edges.add(new EcoEdge("species_7", "species_0", "ESCORTS", 0x55DDFF));
                edges.add(new EcoEdge("species_7", "species_5", "CLEANS", 0x55DDFF));
            } else {
                edges.add(new EcoEdge("species_7", "abiotic_detritus", "DECOMPOSES", 0xDDBB55));
                edges.add(new EcoEdge("species_7", "flora_fungi", "SPREADS", 0xBB77FF));
            }
        }
    }

    private List<String> buildAiNotes(AlienSpeciesGenome g) {
        List<String> list = new ArrayList<>();
        list.add("• Shape (" + g.phylum().displayName + "): " + g.demeanor().shapeNote + ".");
        list.add("• Taming (" + g.tamingMethod().displayName + "): " + g.tamingMethod().hint);
        switch (g.trophicRole()) {
            case HERBIVORE -> {
                list.add("• Actively navigates to Alien Bulbs, Blooms & Fronds to graze.");
                list.add("• Forms social herds & scatters from nearby Predators.");
                list.add("• Fertilizes bare Alien Soil into Turf & reproduces when satiated.");
            }
            case MESOPREDATOR -> {
                list.add("• Hunger-regulated hunter (hunts only when satiety < 74%).");
                list.add("• Stalks small Herbivores; flees larger Apex Predators.");
                list.add("• Feeds on kills and leaves Organic Detritus for Decomposers.");
            }
            case APEX_PREDATOR -> {
                list.add("• Top trophic predator hunting Herbivores & Meso-Predators.");
                list.add("• Rests calmly when full; opportunistic if starving.");
                list.add("• Anchors the detritus cycle via large kills.");
            }
            case COMMENSAL -> {
                list.add("• Escorts larger Herbivore hosts for protection & stirred spores.");
                list.add("• Actively hunts and plucks Ectoparasites off hosts.");
                list.add("• Grants nearby hosts gentle Regeneration when cleaning.");
            }
            case PARASITE -> {
                list.add("• Physically leaps and latches (rides) onto large hosts.");
                list.add("• Siphons vitality gently without killing healthy hosts.");
                list.add(MinepathyCompat.isLoaded()
                        ? "• Minepathy Compat: Vector carrying live alien pathogens!"
                        : "• Detaches and scurries away once fully sated.");
            }
            case DECOMPOSER -> {
                list.add("• Seeks out Organic Detritus mounds & digests them.");
                list.add("• Converts underlying soil to Alien Turf & sprouts fresh Flora!");
                list.add(PixelGoreCompat.isLoaded()
                        ? "• PixelGore Compat: Custom alien blood/bone biochemistry active!"
                        : "• Armored body plan; flees predators peacefully.");
            }
        }
        return list;
    }

    private void addNode(EcoNode node) {
        nodes.add(node);
        nodeById.put(node.id(), node);
    }

    @Override
    protected void init() {
        this.sidebarWidth = Math.min(220, Math.max(180, this.width / 3));
        this.canvasLeft = 10;
        this.canvasTop = 34;
        this.canvasRight = this.width - this.sidebarWidth - 14;
        this.canvasBottom = this.height - 10;
        this.sidebarLeft = this.canvasRight + 6;

        int bx = canvasLeft + 4;
        addRenderableWidget(Button.builder(Component.literal("+"), b -> zoom = Mth.clamp(zoom * 1.2f, 0.5f, 2.2f))
                .bounds(bx, 8, 20, 20).build());
        addRenderableWidget(Button.builder(Component.literal("-"), b -> zoom = Mth.clamp(zoom / 1.2f, 0.5f, 2.2f))
                .bounds(bx + 23, 8, 20, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Reset"), b -> {
            panX = 0; panY = 0; zoom = 1.0f;
        }).bounds(bx + 46, 8, 44, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Show All"), b -> {
            isolateDirectConnections = false;
            selectedNodeId = null;
            updateButtonVisibility();
        }).bounds(bx + 94, 8, 58, 20).build());

        addRenderableWidget(Button.builder(Component.literal("X"), b -> onClose())
                .bounds(this.width - 28, 8, 20, 20).build());

        this.takeEggButton = addRenderableWidget(Button.builder(Component.literal("Take Spawn Egg"), b -> {
            EcoNode sel = selectedNodeId != null ? nodeById.get(selectedNodeId) : null;
            if (sel != null && sel.speciesIndex() >= 0) {
                PacketDistributor.sendToServer(new GiveAlienSpawnEggPayload(profile.dimensionId().toString(), sel.speciesIndex()));
            }
        }).bounds(sidebarLeft + 10, canvasTop + 106, sidebarWidth - 20, 20).build());

        updateButtonVisibility();
    }

    private void updateButtonVisibility() {
        if (takeEggButton == null) return;
        EcoNode sel = selectedNodeId != null ? nodeById.get(selectedNodeId) : null;
        takeEggButton.visible = (sel != null && sel.speciesIndex() >= 0);
    }

    private Set<String> computeVisibleNodeIds() {
        if (!isolateDirectConnections || selectedNodeId == null || !nodeById.containsKey(selectedNodeId)) {
            return nodeById.keySet();
        }
        Set<String> visible = new HashSet<>();
        visible.add(selectedNodeId);
        for (EcoEdge e : edges) {
            if (e.fromId().equals(selectedNodeId)) visible.add(e.toId());
            if (e.toId().equals(selectedNodeId)) visible.add(e.fromId());
        }
        return visible;
    }

    private float toScreenX(float wx) {
        return (canvasLeft + canvasRight) * 0.5f + (wx + panX) * zoom;
    }

    private float toScreenY(float wy) {
        return (canvasTop + canvasBottom) * 0.5f + (wy + panY) * zoom;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // Override vanilla 1.21.1 Gaussian screen blur so the Concept Map & text render razor-sharp!
        g.fill(0, 0, this.width, this.height, 0xF0080D16);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        modelSpin += partialTick * 1.15f;
        this.renderBackground(g, mouseX, mouseY, partialTick);

        // Top Header Bar
        g.fill(0, 0, this.width, 32, 0xFF0E1726);
        g.fill(0, 31, this.width, 32, 0xFF2D557A);
        String header = profile.planetName() + "  |  " + profile.starClass().displayName
                + "  |  " + String.format("%.2fG", profile.gravity())
                + "  |  " + profile.chemistry().displayName;
        g.drawString(font, header, canvasLeft + 162, 12, 0xFF88EEFF, false);

        // Canvas Background & Crisp Border
        g.fill(canvasLeft, canvasTop, canvasRight, canvasBottom, 0xFF0A111D);
        renderBorder(g, canvasLeft, canvasTop, canvasRight, canvasBottom, 0xFF2B5074);

        // Render Pannable, Zoomable Concept Map clipped inside canvas
        g.enableScissor(canvasLeft + 1, canvasTop + 1, canvasRight - 1, canvasBottom - 1);
        renderGrid(g);
        Set<String> visibleIds = computeVisibleNodeIds();
        renderEdges(g, visibleIds);
        renderNodes(g, visibleIds, mouseX, mouseY);
        g.disableScissor();

        // Crisp Hint Footer Bar
        g.fill(canvasLeft + 1, canvasBottom - 16, canvasRight - 1, canvasBottom - 1, 0xDD0B1320);
        String hint = isolateDirectConnections
                ? "Focused on direct links — Click any NON-LIVING node (or Show All) to view full web"
                : "Drag to pan | Scroll to zoom | Click any LIVING node to inspect 3D model, AI & links";
        g.drawString(font, hint, canvasLeft + 6, canvasBottom - 12, 0xFF9AC0E0, false);

        // Right Inspector Sidebar
        renderSidebar(g, mouseX, mouseY, partialTick);

        // Render buttons cleanly on top (without calling super.render's blur pass!)
        for (var renderable : this.renderables) {
            renderable.render(g, mouseX, mouseY, partialTick);
        }
    }

    private void renderGrid(GuiGraphics g) {
        float step = 32.0f * zoom;
        if (step < 8.0f) return;
        float cx = (canvasLeft + canvasRight) * 0.5f + panX * zoom;
        float cy = (canvasTop + canvasBottom) * 0.5f + panY * zoom;

        float startX = cx - (float) Math.floor((cx - canvasLeft) / step) * step;
        for (float x = startX; x < canvasRight; x += step) {
            g.fill((int) x, canvasTop, (int) x + 1, canvasBottom, 0x222A4460);
        }
        float startY = cy - (float) Math.floor((cy - canvasTop) / step) * step;
        for (float y = startY; y < canvasBottom; y += step) {
            g.fill(canvasLeft, (int) y, canvasRight, (int) y + 1, 0x222A4460);
        }
    }

    private void renderEdges(GuiGraphics g, Set<String> visibleIds) {
        for (EcoEdge e : edges) {
            if (!visibleIds.contains(e.fromId()) || !visibleIds.contains(e.toId())) continue;
            if (isolateDirectConnections && selectedNodeId != null
                    && !e.fromId().equals(selectedNodeId) && !e.toId().equals(selectedNodeId)) {
                continue;
            }
            EcoNode a = nodeById.get(e.fromId());
            EcoNode b = nodeById.get(e.toId());
            if (a == null || b == null) continue;

            float x1 = toScreenX(a.worldX()), y1 = toScreenY(a.worldY());
            float x2 = toScreenX(b.worldX()), y2 = toScreenY(b.worldY());

            boolean highlighted = selectedNodeId != null && (e.fromId().equals(selectedNodeId) || e.toId().equals(selectedNodeId));
            int alpha = highlighted ? 0xEE000000 : 0x88000000;
            int col = alpha | (e.color() & 0xFFFFFF);
            drawThickLine(g, x1, y1, x2, y2, col, highlighted ? 2 : 1);

            // Arrowhead near 65% along edge
            float mx = Mth.lerp(0.62f, x1, x2);
            float my = Mth.lerp(0.62f, y1, y2);
            g.fill((int) mx - 2, (int) my - 2, (int) mx + 3, (int) my + 3, 0xFF000000 | (e.color() & 0xFFFFFF));

            // Relationship label pill when focused or zoomed in
            if (highlighted || zoom >= 1.15f) {
                int lx = (int) Mth.lerp(0.50f, x1, x2);
                int ly = (int) Mth.lerp(0.50f, y1, y2) - 4;
                int tw = font.width(e.label());
                g.fill(lx - tw / 2 - 2, ly - 1, lx + tw / 2 + 2, ly + 9, 0xCC0A101B);
                g.drawCenteredString(font, e.label(), lx, ly, 0xFF000000 | (e.color() & 0xFFFFFF));
            }
        }
    }

    private void renderNodes(GuiGraphics g, Set<String> visibleIds, int mouseX, int mouseY) {
        int halfW = (int) (54 * zoom);
        int halfH = (int) (17 * zoom);

        for (EcoNode n : nodes) {
            if (!visibleIds.contains(n.id())) continue;
            int cx = (int) toScreenX(n.worldX());
            int cy = (int) toScreenY(n.worldY());
            int x0 = cx - halfW, y0 = cy - halfH, x1 = cx + halfW, y1 = cy + halfH;

            boolean hovered = mouseX >= x0 && mouseX <= x1 && mouseY >= y0 && mouseY <= y1
                    && mouseX >= canvasLeft && mouseX <= canvasRight && mouseY >= canvasTop && mouseY <= canvasBottom;
            boolean selected = n.id().equals(selectedNodeId);

            // Distinct visual styling: Living nodes = dark emerald/teal cards; Non-living = slate-steel diamond/accent cards
            int bg = n.isLiving()
                    ? (selected ? 0xFF1A3548 : (hovered ? 0xFF162A3C : 0xEE101C2C))
                    : (selected ? 0xFF2B2838 : (hovered ? 0xFF232234 : 0xEE1A1B29));
            int border = selected ? 0xFFFFFFFF : (hovered ? 0xFF99EEFF : (0xFF000000 | (n.accentColor() & 0xFFFFFF)));

            g.fill(x0, y0, x1, y1, bg);
            renderBorder(g, x0, y0, x1, y1, border);

            // Top species/element palette ribbon
            g.fill(x0 + 1, y0 + 1, x1 - 1, y0 + 3, 0xFF000000 | (n.accentColor() & 0xFFFFFF));
            // Secondary biolum/glow swatch dot
            g.fill(x1 - 7, y0 + 5, x1 - 3, y0 + 9, 0xFF000000 | (n.secondaryColor() & 0xFFFFFF));

            if (zoom >= 0.65f) {
                String title = trimToWidth(n.title(), Math.max(40, (halfW * 2) - 12));
                String sub = trimToWidth(n.isLiving() ? n.subtitle() : "[NON-LIVING] " + n.subtitle(), Math.max(40, (halfW * 2) - 8));
                g.drawCenteredString(font, title, cx, cy - 8, n.isLiving() ? 0xFFFFFFFF : 0xFFFFDD88);
                g.drawCenteredString(font, sub, cx, cy + 3, 0xFFAABBD0);
            }
        }
    }

    private void renderSidebar(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int x0 = sidebarLeft;
        int x1 = this.width - 8;
        int y0 = canvasTop;
        int y1 = canvasBottom;

        g.fill(x0, y0, x1, y1, 0xFF0D1624);
        renderBorder(g, x0, y0, x1, y1, 0xFF284868);

        EcoNode sel = selectedNodeId != null ? nodeById.get(selectedNodeId) : null;
        int tx = x0 + 8;
        int maxW = (x1 - x0) - 16;

        if (sel != null && sel.speciesIndex() >= 0) {
            AlienSpeciesGenome genome = profile.getSpecies(sel.speciesIndex());
            if (genome == null) return;

            // Live 3D Creature Model Preview Pedestal!
            int boxTop = y0 + 6;
            int boxBottom = y0 + 102;
            g.fill(x0 + 6, boxTop, x1 - 6, boxBottom, 0xFF070C14);
            renderBorder(g, x0 + 6, boxTop, x1 - 6, boxBottom, 0xFF000000 | (genome.biolumEyeColor() & 0xFFFFFF));

            AlienCreatureEntity preview = getOrCreatePreviewEntity(genome);
            if (preview != null) {
                float entityScale = 28.0f / Math.max(0.55f, genome.overallScale());
                Quaternionf rot = new Quaternionf()
                        .rotateZ((float) Math.PI)
                        .rotateY((float) Math.toRadians(modelSpin))
                        .rotateX((float) Math.toRadians(12.0f));
                InventoryScreen.renderEntityInInventory(
                        g,
                        (x0 + x1) * 0.5f,
                        boxBottom - 14.0f,
                        entityScale,
                        new Vector3f(0.0f, 0.0f, 0.0f),
                        rot,
                        null,
                        preview
                );
            }

            int cy = y0 + 130;
            g.drawString(font, trimToWidth(genome.commonName(), maxW), tx, cy, 0xFF77EEFF, true); cy += 10;
            g.drawString(font, trimToWidth(genome.scientificName(), maxW), tx, cy, 0xFF99AABB, false); cy += 10;
            g.drawString(font, trimToWidth(genome.trophicRole().displayName, maxW), tx, cy, 0xFFFFCC55, false); cy += 11;
            g.drawString(font, trimToWidth("Phylum: " + genome.phylum().displayName + " | " + genome.demeanor().displayName, maxW),
                    tx, cy, 0xFF000000 | (genome.phylum().badgeColor & 0xFFFFFF), false); cy += 10;
            g.drawString(font, trimToWidth("Taming: " + genome.tamingMethod().displayName, maxW),
                    tx, cy, 0xFF000000 | (genome.tamingMethod().badgeColor & 0xFFFFFF), false); cy += 11;

            // Color Palette Swatches (6 parts!)
            g.drawString(font, "Palette:", tx, cy, 0xFFAABBD0, false);
            int[] cols = {genome.primaryBodyColor(), genome.underbellyColor(), genome.limbArmColor(),
                    genome.headAccentColor(), genome.tailDorsalColor(), genome.biolumEyeColor()};
            for (int i = 0; i < cols.length; i++) {
                int sx = tx + 46 + i * 14;
                g.fill(sx, cy, sx + 11, cy + 8, 0xFF000000 | (cols[i] & 0xFFFFFF));
            }
            cy += 12;

            g.drawString(font, trimToWidth("Body: " + genome.bodyPlan().displayName + " (" + genome.legCount() + " legs)", maxW), tx, cy, 0xFFDDEEFF, false); cy += 10;
            g.drawString(font, trimToWidth("Arms: " + genome.armType().displayName + " | Tail: " + genome.tailType().displayName, maxW), tx, cy, 0xFFBBCCDD, false); cy += 10;
            g.drawString(font, trimToWidth("Head: " + genome.headAppendage().displayName + " | " + genome.jawType().displayName, maxW), tx, cy, 0xFFBBCCDD, false); cy += 10;
            g.drawString(font, trimToWidth("Dorsal: " + genome.dorsalFeature().displayName + " | " + genome.skinPattern().displayName, maxW), tx, cy, 0xFFBBCCDD, false); cy += 12;

            g.drawString(font, "Custom AI & Ecology:", tx, cy, 0xFF66EE99, true); cy += 11;
            for (String note : sel.aiNotes()) {
                for (String line : wrapText(note, maxW)) {
                    if (cy < y1 - 10) {
                        g.drawString(font, line, tx, cy, 0xFFCCCCCC, false);
                        cy += 10;
                    }
                }
            }
        } else {
            // Planet / Abiotic / Flora / Fungi Overview + Procedural Crafting Guide
            int cy = y0 + 10;
            if (sel != null) {
                g.drawString(font, trimToWidth(sel.title(), maxW), tx, cy, sel.isLiving() ? 0xFF77EEFF : 0xFFFFDD66, true); cy += 11;
                g.drawString(font, trimToWidth(sel.subtitle(), maxW), tx, cy, 0xFFAABBD0, false); cy += 14;
                for (String note : sel.aiNotes()) {
                    for (String line : wrapText(note, maxW)) {
                        if (cy < y1 - 90) {
                            g.drawString(font, line, tx, cy, 0xFFDDDDDD, false);
                            cy += 10;
                        }
                    }
                    cy += 3;
                }
            } else {
                g.drawString(font, "Planetary Overview", tx, cy, 0xFF77EEFF, true); cy += 12;
                g.drawString(font, trimToWidth("Codex: " + profile.sourceBookTitle(), maxW), tx, cy, 0xFFCCCCCC, false); cy += 11;
                g.drawString(font, trimToWidth("Tectonics: " + profile.tectonicPreset().displayName, maxW), tx, cy, 0xFF99DDAA, false); cy += 11;
                g.drawString(font, trimToWidth("Atmosphere: " + profile.atmospherePreset().displayName, maxW), tx, cy, 0xFFCCAAFF, false); cy += 11;
                g.drawString(font, trimToWidth("Chemistry: " + profile.chemistry().displayName, maxW), tx, cy, 0xFFFFCC66, false); cy += 14;
            }

            // Procedural NBT Crafting Reference!
            cy = Math.max(cy + 6, y1 - 92);
            g.fill(x0 + 6, cy - 4, x1 - 6, cy - 3, 0xFF284868);
            g.drawString(font, "Procedural NBT Recipes:", tx, cy, 0xFFFFCC55, true); cy += 11;
            String[] recipes = {
                    "• 2 Crystal + 1 Stem -> Xeno-Blade",
                    "• 3 Crystal/Stone + 2 Stem -> Pickaxe",
                    "• 1 Bulb/Trap + 1 Pod + Bottle -> Elixir",
                    "• 1 Alien Stem -> 4 Alien Planks",
                    "• 4 Alien Stone -> 4 Alien Bricks",
                    "(Drops carry planet NBT & color!)"
            };
            for (String r : recipes) {
                if (cy < y1 - 8) {
                    g.drawString(font, trimToWidth(r, maxW), tx, cy, 0xFFAAD4EE, false);
                    cy += 10;
                }
            }
        }
    }

    @Nullable
    private AlienCreatureEntity getOrCreatePreviewEntity(AlienSpeciesGenome genome) {
        return previewCache.computeIfAbsent(genome.speciesIndex(), idx -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null) return null;
            AlienCreatureEntity e = ModEntities.ALIEN_CREATURE.get().create(mc.level);
            if (e != null) {
                e.initializeFromGenome(profile.dimensionId(), genome);
            }
            return e;
        });
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) return true;

        if (button == 0 && mouseX >= canvasLeft && mouseX <= canvasRight && mouseY >= canvasTop && mouseY <= canvasBottom) {
            Set<String> visibleIds = computeVisibleNodeIds();
            int halfW = (int) (54 * zoom);
            int halfH = (int) (17 * zoom);

            for (int i = nodes.size() - 1; i >= 0; i--) {
                EcoNode n = nodes.get(i);
                if (!visibleIds.contains(n.id())) continue;
                float cx = toScreenX(n.worldX());
                float cy = toScreenY(n.worldY());
                if (mouseX >= cx - halfW && mouseX <= cx + halfW && mouseY >= cy - halfH && mouseY <= cy + halfH) {
                    selectedNodeId = n.id();
                    // Living node -> isolate ONLY directly connected nodes!
                    // Non-living node -> reveal ALL nodes in the entire concept map!
                    isolateDirectConnections = n.isLiving();
                    updateButtonVisibility();
                    return true;
                }
            }

            // Otherwise begin dragging/panning the canvas smoothly
            draggingCanvas = true;
            dragStartX = mouseX;
            dragStartY = mouseY;
            panStartX = panX;
            panStartY = panY;
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (draggingCanvas && button == 0) {
            panX = panStartX + (float) ((mouseX - dragStartX) / zoom);
            panY = panStartY + (float) ((mouseY - dragStartY) / zoom);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0) draggingCanvas = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (mouseX >= canvasLeft && mouseX <= canvasRight && mouseY >= canvasTop && mouseY <= canvasBottom) {
            float factor = scrollY > 0 ? 1.15f : (1.0f / 1.15f);
            float newZoom = Mth.clamp(zoom * factor, 0.50f, 2.20f);
            // Zoom cleanly toward cursor!
            float cx = (canvasLeft + canvasRight) * 0.5f;
            float cy = (canvasTop + canvasBottom) * 0.5f;
            float worldMouseX = (float) ((mouseX - cx) / zoom) - panX;
            float worldMouseY = (float) ((mouseY - cy) / zoom) - panY;
            zoom = newZoom;
            panX = (float) ((mouseX - cx) / zoom) - worldMouseX;
            panY = (float) ((mouseY - cy) / zoom) - worldMouseY;
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void renderBorder(GuiGraphics g, int x0, int y0, int x1, int y1, int color) {
        g.fill(x0, y0, x1, y0 + 1, color);
        g.fill(x0, y1 - 1, x1, y1, color);
        g.fill(x0, y0, x0 + 1, y1, color);
        g.fill(x1 - 1, y0, x1, y1, color);
    }

    private void drawThickLine(GuiGraphics g, float x1, float y1, float x2, float y2, int color, int thickness) {
        float dx = x2 - x1, dy = y2 - y1;
        int steps = Math.max(1, (int) (Math.hypot(dx, dy) / 2.0f));
        for (int i = 0; i <= steps; i++) {
            float t = i / (float) steps;
            int px = (int) (x1 + dx * t);
            int py = (int) (y1 + dy * t);
            g.fill(px, py, px + thickness, py + thickness, color);
        }
    }

    private String trimToWidth(String text, int maxW) {
        if (font.width(text) <= maxW) return text;
        String ell = "...";
        int ew = font.width(ell);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            if (font.width(sb.toString() + text.charAt(i)) + ew > maxW) break;
            sb.append(text.charAt(i));
        }
        return sb + ell;
    }

    private List<String> wrapText(String text, int maxW) {
        List<String> lines = new ArrayList<>();
        String[] words = text.split(" ");
        StringBuilder cur = new StringBuilder();
        for (String w : words) {
            String candidate = cur.isEmpty() ? w : cur + " " + w;
            if (font.width(candidate) > maxW && !cur.isEmpty()) {
                lines.add(cur.toString());
                cur = new StringBuilder(w);
            } else {
                cur = new StringBuilder(candidate);
            }
        }
        if (!cur.isEmpty()) lines.add(cur.toString());
        return lines;
    }
}
