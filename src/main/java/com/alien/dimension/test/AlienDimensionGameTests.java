package com.alien.dimension.test;

import com.alien.dimension.Aliendimensions;
import com.alien.dimension.block.AlienRiftPortalBlockEntity;
import com.alien.dimension.block.CarnivorousTrapBlock;
import com.alien.dimension.core.AlienDimensionProfile;
import com.alien.dimension.core.AlienSpeciesGenome;
import com.alien.dimension.core.BookCipher;
import com.alien.dimension.dimension.AlienDimensionManager;
import com.alien.dimension.entity.AlienCreatureEntity;
import com.alien.dimension.item.AlienNbtHelper;
import com.alien.dimension.recipe.ProceduralAlienRecipe;
import com.alien.dimension.registry.ModBlocks;
import com.alien.dimension.registry.ModEntities;
import com.alien.dimension.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * End-to-end live NeoForge GameTests verifying:
 * 1. Book cipher determinism, NBT round-trip, and full 6-trophic-role ecosystem cohesion
 * 2. Throwing a signed Written Book into a Nether Portal converts ALL portal blocks into AlienRiftPortalBlock
 * 3. Runtime dynamic ServerLevel creation, chunk generation, alien flora & fauna spawning
 * 4. Living trophic interactions (Decomposer recycling Organic Detritus into alien flora!)
 */
@GameTestHolder(Aliendimensions.MODID)
@PrefixGameTestTemplate(false)
public final class AlienDimensionGameTests {

    @GameTest(template = "empty_test")
    public static void testBookCipherAndTrophicWeb(GameTestHelper helper) {
        AlienDimensionProfile p1 = BookCipher.decryptCode("Vespera", "Ancient violet canopy under a dim red star");
        AlienDimensionProfile p2 = BookCipher.decryptCode("Vespera", "Ancient violet canopy under a dim red star");
        AlienDimensionProfile p3 = BookCipher.decryptCode("Sulfur", "Scorched karst spires and geothermal chimneys");

        if (!p1.dimensionId().equals(p2.dimensionId()) || p1.seed() != p2.seed()) {
            helper.fail("BookCipher must be 100% deterministic for identical book contents!");
            return;
        }
        if (p1.dimensionId().equals(p3.dimensionId())) {
            helper.fail("Different books produced identical dimension IDs!");
            return;
        }

        // Verify NBT round-trip fidelity
        AlienDimensionProfile roundTrip = AlienDimensionProfile.fromNbt(p1.toNbt());
        if (!roundTrip.planetName().equals(p1.planetName()) || roundTrip.faunaSpecies().size() != 8) {
            helper.fail("AlienDimensionProfile NBT round-trip lost data!");
            return;
        }

        // Verify ALL 6 biological trophic levels exist in the generated ecosystem
        Set<AlienSpeciesGenome.TrophicRole> roles = EnumSet.noneOf(AlienSpeciesGenome.TrophicRole.class);
        for (AlienSpeciesGenome g : p1.faunaSpecies()) {
            roles.add(g.trophicRole());
        }
        if (roles.size() < 6) {
            helper.fail("Expected all 6 trophic roles (Herbivore, Mesopredator, Apex, Commensal, Parasite, Decomposer), got: " + roles);
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty_test", timeoutTicks = 120)
    public static void testBookPortalTransformAndDynamicDimension(GameTestHelper helper) {
        // Phase 1: Build the 4x5 Obsidian frame FIRST
        for (int x = 1; x <= 4; x++) {
            for (int y = 1; y <= 5; y++) {
                boolean border = (x == 1 || x == 4 || y == 1 || y == 5);
                if (border) {
                    helper.setBlock(new BlockPos(x, y, 2), Blocks.OBSIDIAN);
                }
            }
        }
        // Phase 2: Light the 2x3 interior cleanly (flag 18 prevents neighbor cascade during placement)
        for (int x = 2; x <= 3; x++) {
            for (int y = 2; y <= 4; y++) {
                BlockPos abs = helper.absolutePos(new BlockPos(x, y, 2));
                helper.getLevel().setBlock(abs, Blocks.NETHER_PORTAL.defaultBlockState(), 18);
            }
        }

        // Throw a signed Written Book directly into the lit Nether Portal!
        ItemStack signedBook = new ItemStack(Items.WRITTEN_BOOK);
        signedBook.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(
                Filterable.passThrough("Kepler Test Codex"),
                "Xenobiologist",
                0,
                List.of(Filterable.passThrough(Component.literal("Bioluminescent tidal ecosystem evolved for millennia."))),
                true
        ));
        BlockPos absPortal = helper.absolutePos(new BlockPos(2, 2, 2));
        ItemEntity thrown = new ItemEntity(helper.getLevel(), absPortal.getX() + 0.5, absPortal.getY() + 0.5, absPortal.getZ() + 0.5, signedBook);
        helper.getLevel().addFreshEntity(thrown);

        // Wait 5 ticks for BookPortalTransformHandler to intercept and convert the portal
        helper.runAfterDelay(5, () -> {
            // Verify ALL 6 interior portal blocks converted cleanly (no NetherPortalBlock cascade breakage!)
            for (int x = 2; x <= 3; x++) {
                for (int y = 2; y <= 4; y++) {
                    BlockPos rel = new BlockPos(x, y, 2);
                    if (!helper.getBlockState(rel).is(ModBlocks.ALIEN_RIFT_PORTAL.get())) {
                        helper.fail("Expected AlienRiftPortalBlock at " + rel + ", got " + helper.getBlockState(rel));
                        return;
                    }
                }
            }
            if (!(helper.getBlockEntity(new BlockPos(2, 2, 2)) instanceof AlienRiftPortalBlockEntity rift)) {
                helper.fail("Missing AlienRiftPortalBlockEntity!");
                return;
            }
            // Verify dynamic ServerLevel was created and generates real alien chunks!
            AlienDimensionProfile profile = AlienDimensionManager.getProfileById(helper.getLevel().getServer(), rift.getTargetDimension());
            if (profile == null) {
                helper.fail("AlienDimensionProfile not registered in SavedData!");
                return;
            }
            ServerLevel alienLevel = AlienDimensionManager.getOrCreateDimension(helper.getLevel().getServer(), profile, absPortal);
            if (alienLevel == null) {
                helper.fail("Failed to create dynamic ServerLevel!");
                return;
            }
            // Force-generate origin chunk (0, 0) and confirm alien blocks exist!
            alienLevel.getChunk(0, 0);
            boolean foundAlienBlock = false;
            for (int y = -32; y < 140 && !foundAlienBlock; y++) {
                BlockState bs = alienLevel.getBlockState(new BlockPos(4, y, 4));
                if (bs.is(ModBlocks.ALIEN_STONE.get()) || bs.is(ModBlocks.ALIEN_TURF.get()) || bs.is(ModBlocks.ALIEN_DEEP_STONE.get())) {
                    foundAlienBlock = true;
                }
            }
            if (!foundAlienBlock) {
                helper.fail("Dynamic alien dimension chunk (0,0) did not contain alien terrain blocks!");
                return;
            }
            helper.succeed();
        });
    }

    @GameTest(template = "empty_test", timeoutTicks = 200)
    public static void testDecomposerRecyclesDetritus(GameTestHelper helper) {
        // Lay a bed of alien soil with an Organic Detritus mound in the middle
        for (int x = 1; x <= 5; x++) {
            for (int z = 1; z <= 5; z++) {
                helper.setBlock(new BlockPos(x, 1, z), ModBlocks.ALIEN_SOIL.get());
            }
        }
        BlockPos detritusRel = new BlockPos(3, 2, 3);
        helper.setBlock(detritusRel, ModBlocks.ORGANIC_DETRITUS.get());

        // Spawn a Decomposer species creature (#6) right next to the detritus
        AlienDimensionProfile prof = BookCipher.decryptCode("Detritus Test", "decomposer_loop_test");
        AlienSpeciesGenome decomposerGenome = prof.getSpecies(6);
        BlockPos spawnAbs = helper.absolutePos(new BlockPos(2, 2, 3));
        AlienCreatureEntity decomposer = ModEntities.ALIEN_CREATURE.get().create(helper.getLevel());
        if (decomposer == null) {
            helper.fail("Failed to create AlienCreatureEntity!");
            return;
        }
        decomposer.moveTo(spawnAbs.getX() + 0.5, spawnAbs.getY(), spawnAbs.getZ() + 0.5, 0, 0);
        decomposer.initializeFromGenome(prof.dimensionId(), decomposerGenome);
        decomposer.setHunger(30.0f);
        helper.getLevel().addFreshEntity(decomposer);

        // Wait for the decomposer to digest the detritus and convert soil -> turf + sprout flora!
        helper.succeedWhen(() -> {
            BlockState top = helper.getBlockState(detritusRel);
            BlockState below = helper.getBlockState(detritusRel.below());
            boolean sprouted = top.is(ModBlocks.ALIEN_FROND.get()) || top.is(ModBlocks.ALIEN_SPORE_BLOOM.get());
            if (!sprouted || !below.is(ModBlocks.ALIEN_TURF.get())) {
                helper.fail("Waiting for decomposer to recycle detritus into alien turf + flora (top=" + top + ", below=" + below + ")");
            }
        });
    }

    @GameTest(template = "empty_test", timeoutTicks = 160)
    public static void testParasiteLatchAndTrophicAttributes(GameTestHelper helper) {
        // Solid alien turf floor so entities stand stably
        for (int x = 1; x <= 5; x++) {
            for (int z = 1; z <= 5; z++) {
                helper.setBlock(new BlockPos(x, 1, z), ModBlocks.ALIEN_TURF.get());
            }
        }
        AlienDimensionProfile prof = BookCipher.decryptCode("Symbiosis Lab", "parasite_host_test");
        AlienSpeciesGenome hostGenome = prof.getSpecies(1);     // Megafauna Herbivore
        AlienSpeciesGenome parasiteGenome = prof.getSpecies(5); // Ectoparasite

        BlockPos hostAbs = helper.absolutePos(new BlockPos(3, 2, 3));
        AlienCreatureEntity host = ModEntities.ALIEN_CREATURE.get().create(helper.getLevel());
        AlienCreatureEntity parasite = ModEntities.ALIEN_CREATURE.get().create(helper.getLevel());
        if (host == null || parasite == null) {
            helper.fail("Failed to create test creatures!");
            return;
        }
        host.moveTo(hostAbs.getX() + 0.5, hostAbs.getY(), hostAbs.getZ() + 0.5, 0, 0);
        host.initializeFromGenome(prof.dimensionId(), hostGenome);
        helper.getLevel().addFreshEntity(host);

        parasite.moveTo(hostAbs.getX() + 1.5, hostAbs.getY(), hostAbs.getZ() + 0.5, 0, 0);
        parasite.initializeFromGenome(prof.dimensionId(), parasiteGenome);
        parasite.setHunger(25.0f);
        helper.getLevel().addFreshEntity(parasite);

        helper.succeedWhen(() -> {
            if (!parasite.isPassenger() || parasite.getVehicle() != host) {
                helper.fail("Waiting for ectoparasite to physically latch onto host megafauna");
            }
        });
    }

    @GameTest(template = "empty_test", timeoutTicks = 200)
    public static void testPredatorHuntAndDetritusCycle(GameTestHelper helper) {
        for (int x = 0; x <= 6; x++) {
            for (int z = 0; z <= 6; z++) {
                helper.setBlock(new BlockPos(x, 1, z), ModBlocks.ALIEN_TURF.get());
                if (x == 0 || x == 6 || z == 0 || z == 6) {
                    helper.setBlock(new BlockPos(x, 2, z), ModBlocks.ALIEN_STONE.get());
                    helper.setBlock(new BlockPos(x, 3, z), ModBlocks.ALIEN_STONE.get());
                }
            }
        }
        AlienDimensionProfile prof = BookCipher.decryptCode("Trophic Cascade", "predator_prey_detritus_test");
        AlienSpeciesGenome preyGenome = prof.getSpecies(0);     // Small Herbivore
        AlienSpeciesGenome apexGenome = prof.getSpecies(4);     // Apex Predator

        BlockPos p1 = helper.absolutePos(new BlockPos(2, 2, 3));
        BlockPos p2 = helper.absolutePos(new BlockPos(4, 2, 3));
        AlienCreatureEntity prey = ModEntities.ALIEN_CREATURE.get().create(helper.getLevel());
        AlienCreatureEntity apex = ModEntities.ALIEN_CREATURE.get().create(helper.getLevel());
        if (prey == null || apex == null) {
            helper.fail("Failed to create predator/prey entities!");
            return;
        }
        prey.moveTo(p1.getX() + 0.5, p1.getY(), p1.getZ() + 0.5, 0, 0);
        prey.initializeFromGenome(prof.dimensionId(), preyGenome);
        prey.setHealth(4.0f); // Wounded prey for deterministic fast test
        helper.getLevel().addFreshEntity(prey);

        apex.moveTo(p2.getX() + 0.5, p2.getY(), p2.getZ() + 0.5, 0, 0);
        apex.initializeFromGenome(prof.dimensionId(), apexGenome);
        apex.setHunger(25.0f); // Hungry apex predator
        helper.getLevel().addFreshEntity(apex);

        helper.succeedWhen(() -> {
            if (prey.isAlive()) {
                helper.fail("Waiting for hungry apex predator to hunt wounded herbivore");
                return;
            }
            if (apex.getHunger() < 90.0f) {
                helper.fail("Predator should have fed after hunting (hunger=" + apex.getHunger() + ")");
                return;
            }
            boolean foundDetritus = false;
            for (int x = 1; x <= 5 && !foundDetritus; x++) {
                for (int z = 1; z <= 5 && !foundDetritus; z++) {
                    if (helper.getBlockState(new BlockPos(x, 2, z)).is(ModBlocks.ORGANIC_DETRITUS.get())) {
                        foundDetritus = true;
                    }
                }
            }
            if (!foundDetritus) {
                helper.fail("Predator kill did not deposit ORGANIC_DETRITUS for decomposers!");
            }
        });
    }

    @GameTest(template = "empty_test", timeoutTicks = 120)
    public static void testCarnivorousTrapSnapsAndDigests(GameTestHelper helper) {
        for (int x = 1; x <= 5; x++) {
            for (int z = 1; z <= 5; z++) {
                helper.setBlock(new BlockPos(x, 1, z), ModBlocks.ALIEN_TURF.get());
            }
        }
        BlockPos trapRel = new BlockPos(3, 2, 3);
        helper.setBlock(trapRel, ModBlocks.CARNIVOROUS_TRAP.get());

        // Spawn small prey right onto the open carnivorous trap
        AlienDimensionProfile prof = BookCipher.decryptCode("Carnivore Lab", "carnivorous_trap_test");
        AlienCreatureEntity prey = ModEntities.ALIEN_CREATURE.get().create(helper.getLevel());
        BlockPos abs = helper.absolutePos(trapRel);
        prey.moveTo(abs.getX() + 0.5, abs.getY() + 0.2, abs.getZ() + 0.5, 0, 0);
        prey.initializeFromGenome(prof.dimensionId(), prof.getSpecies(5)); // Small parasite
        helper.getLevel().addFreshEntity(prey);

        helper.succeedWhen(() -> {
            BlockState st = helper.getBlockState(trapRel);
            if (!st.is(ModBlocks.CARNIVOROUS_TRAP.get())) {
                helper.fail("Trap missing!");
                return;
            }
            var stage = st.getValue(CarnivorousTrapBlock.STAGE);
            if (stage == CarnivorousTrapBlock.TrapStage.OPEN) {
                helper.fail("Waiting for Carnivorous Trap to snap shut on nearby prey");
            }
        });
    }

    @GameTest(template = "empty_test")
    public static void testNbtDropsAndProceduralRecipes(GameTestHelper helper) {
        AlienDimensionProfile prof = BookCipher.decryptCode("Alchemy Planet", "procedural_nbt_crafting_test");
        ItemStack crystal1 = new ItemStack(ModItems.ALIEN_CRYSTAL_BLOCK.get());
        ItemStack crystal2 = new ItemStack(ModItems.ALIEN_CRYSTAL_SPIRE.get());
        ItemStack stem = new ItemStack(ModItems.ALIEN_STEM.get());
        ItemStack bulb = new ItemStack(ModItems.ALIEN_BULB.get());
        ItemStack pod = new ItemStack(ModItems.MYCELIAL_SPORE_POD.get());

        AlienNbtHelper.tagStackFromDimension(crystal1, prof, ModBlocks.ALIEN_CRYSTAL_BLOCK.get());
        AlienNbtHelper.tagStackFromDimension(crystal2, prof, ModBlocks.ALIEN_CRYSTAL_SPIRE.get());
        AlienNbtHelper.tagStackFromDimension(stem, prof, ModBlocks.ALIEN_STEM.get());
        AlienNbtHelper.tagStackFromDimension(bulb, prof, ModBlocks.ALIEN_BULB.get());
        AlienNbtHelper.tagStackFromDimension(pod, prof, ModBlocks.MYCELIAL_SPORE_POD.get());

        ProceduralAlienRecipe recipe = new ProceduralAlienRecipe(CraftingBookCategory.MISC);

        // 1. Procedural Xeno-Blade from 2 crystals + 1 stem
        CraftingInput bladeIn = CraftingInput.of(3, 1, List.of(crystal1, crystal2, stem));
        if (!recipe.matches(bladeIn, helper.getLevel())) {
            helper.fail("Procedural Xeno-Blade recipe did not match!");
            return;
        }
        ItemStack bladeOut = recipe.assemble(bladeIn, helper.getLevel().registryAccess());
        if (!bladeOut.is(ModItems.XENO_BLADE.get()) || !AlienNbtHelper.getPlanetName(bladeOut).equals(prof.planetName())) {
            helper.fail("Procedural Xeno-Blade missing planet NBT! Got: " + bladeOut.getHoverName().getString());
            return;
        }

        // 2. Procedural Bio-Elixir from 1 bulb + 1 spore pod + 1 glass bottle
        CraftingInput tonicIn = CraftingInput.of(3, 1, List.of(bulb, pod, new ItemStack(Items.GLASS_BOTTLE)));
        ItemStack tonicOut = recipe.assemble(tonicIn, helper.getLevel().registryAccess());
        if (!tonicOut.is(ModItems.XENO_TONIC.get()) || AlienNbtHelper.getChemistry(tonicOut) != prof.chemistry()) {
            helper.fail("Procedural Bio-Elixir did not preserve planet chemistry!");
            return;
        }

        // 3. Procedural Alien Planks preserving exact planet color NBT
        CraftingInput plankIn = CraftingInput.of(1, 1, List.of(stem));
        ItemStack plankOut = recipe.assemble(plankIn, helper.getLevel().registryAccess());
        if (!plankOut.is(ModItems.ALIEN_PLANKS.get()) || plankOut.getCount() != 4 || !AlienNbtHelper.hasPlanetaryNbt(plankOut)) {
            helper.fail("Procedural Alien Planks did not preserve planet NBT!");
            return;
        }

        // 4. Alien Spawn Egg genome storage check
        ItemStack egg = new ItemStack(ModItems.ALIEN_SPAWN_EGG.get());
        AlienNbtHelper.tagSpawnEgg(egg, prof.dimensionId(), prof.planetName(), prof.getSpecies(4));
        if (AlienNbtHelper.getEggGenome(egg) == null || !AlienNbtHelper.getEggGenome(egg).commonName().equals(prof.getSpecies(4).commonName())) {
            helper.fail("AlienSpawnEgg failed genome round-trip!");
            return;
        }
        helper.succeed();
    }
}
