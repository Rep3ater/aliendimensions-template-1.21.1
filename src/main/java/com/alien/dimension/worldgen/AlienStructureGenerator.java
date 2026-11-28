package com.alien.dimension.worldgen;

import com.alien.dimension.registry.ModBlocks;
import com.alien.dimension.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Procedural alien structures (Xenolith Monoliths, Precursor Altars, Fossil Relic Nests)
 * containing thematic loot chests.
 */
public final class AlienStructureGenerator {

    private AlienStructureGenerator() {}

    public enum StructureType {
        XENOLITH_MONOLITH,
        PRECURSOR_ALTAR,
        FOSSIL_RELIC_NEST
    }

    public static void generateStructure(WorldGenLevel level, BlockPos origin, RandomSource rand) {
        StructureType type = StructureType.values()[rand.nextInt(StructureType.values().length)];
        switch (type) {
            case XENOLITH_MONOLITH -> buildXenolithMonolith(level, origin, rand);
            case PRECURSOR_ALTAR -> buildPrecursorAltar(level, origin, rand);
            case FOSSIL_RELIC_NEST -> buildFossilRelicNest(level, origin, rand);
        }
    }

    private static void buildXenolithMonolith(WorldGenLevel level, BlockPos base, RandomSource rand) {
        int height = 5 + rand.nextInt(4);
        BlockState bricks = ModBlocks.ALIEN_BRICKS.get().defaultBlockState();
        BlockState crystal = ModBlocks.ALIEN_CRYSTAL_BLOCK.get().defaultBlockState();
        BlockState spire = ModBlocks.ALIEN_CRYSTAL_SPIRE.get().defaultBlockState();

        // 3x3 base plinth
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos p = base.offset(dx, 0, dz);
                level.setBlock(p, bricks, 2);
                // Foundation below if air
                BlockPos down = p.below();
                int depth = 0;
                while (depth < 4 && level.getBlockState(down).canBeReplaced()) {
                    level.setBlock(down, bricks, 2);
                    down = down.below();
                    depth++;
                }
            }
        }

        // Central pillar rising upward
        for (int y = 1; y < height; y++) {
            level.setBlock(base.above(y), bricks, 2);
            if (y == height / 2 || y == height - 2) {
                level.setBlock(base.above(y), crystal, 2);
            }
        }
        level.setBlock(base.above(height), spire, 2);

        // Four buttresses at ground level
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            BlockPos b1 = base.relative(dir, 2);
            level.setBlock(b1, bricks, 2);
            level.setBlock(b1.above(), spire, 2);
        }

        // Place loot chest on south or north side of plinth
        BlockPos chestPos = base.offset(0, 1, 1);
        placeLootChest(level, chestPos, Direction.NORTH, rand, 4 + rand.nextInt(4));
    }

    private static void buildPrecursorAltar(WorldGenLevel level, BlockPos base, RandomSource rand) {
        BlockState bricks = ModBlocks.ALIEN_BRICKS.get().defaultBlockState();
        BlockState crystal = ModBlocks.ALIEN_CRYSTAL_BLOCK.get().defaultBlockState();
        BlockState planks = ModBlocks.ALIEN_PLANKS.get().defaultBlockState();

        // 5x5 raised platform
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                BlockPos p = base.offset(dx, 0, dz);
                boolean edge = (Math.abs(dx) == 2 || Math.abs(dz) == 2);
                level.setBlock(p, edge ? bricks : planks, 2);
                BlockPos down = p.below();
                int depth = 0;
                while (depth < 4 && level.getBlockState(down).canBeReplaced()) {
                    level.setBlock(down, bricks, 2);
                    down = down.below();
                    depth++;
                }
            }
        }

        // Corner pillars
        int[] corners = {-2, 2};
        for (int cx : corners) {
            for (int cz : corners) {
                BlockPos pillar = base.offset(cx, 1, cz);
                level.setBlock(pillar, bricks, 2);
                level.setBlock(pillar.above(), bricks, 2);
                level.setBlock(pillar.above(2), crystal, 2);
            }
        }

        // Central altar dais
        level.setBlock(base.above(), crystal, 2);

        // Loot chest resting upon the central crystal altar
        BlockPos chestPos = base.above(2);
        placeLootChest(level, chestPos, Direction.SOUTH, rand, 5 + rand.nextInt(4));
    }

    private static void buildFossilRelicNest(WorldGenLevel level, BlockPos base, RandomSource rand) {
        BlockState bone = ModBlocks.ALIEN_BONE_FOSSIL.get().defaultBlockState();
        BlockState moss = ModBlocks.ALIEN_GLOW_MOSS.get().defaultBlockState();
        BlockState detritus = ModBlocks.ORGANIC_DETRITUS.get().defaultBlockState();

        // Sunken nest ring
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                int distSq = dx * dx + dz * dz;
                if (distSq <= 6) {
                    BlockPos p = base.offset(dx, 0, dz);
                    if (distSq <= 2) {
                        level.setBlock(p, detritus, 2);
                    } else {
                        level.setBlock(p, moss, 2);
                    }
                }
            }
        }

        // Surrounding curved bone ribs
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            BlockPos rBase = base.relative(dir, 2);
            level.setBlock(rBase.above(), bone, 2);
            level.setBlock(rBase.above(2), bone, 2);
            level.setBlock(rBase.above(2).relative(dir.getOpposite()), bone, 2);
        }

        // Central sunken relic chest
        BlockPos chestPos = base.above();
        placeLootChest(level, chestPos, Direction.EAST, rand, 4 + rand.nextInt(4));
    }

    private static void placeLootChest(WorldGenLevel level, BlockPos pos, Direction facing, RandomSource rand, int rollCount) {
        BlockState chestState = Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing);
        level.setBlock(pos, chestState, 3);

        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof ChestBlockEntity chest) {
            populateChestLoot(chest, rand, rollCount);
        }
    }

    private static void populateChestLoot(ChestBlockEntity chest, RandomSource rand, int rolls) {
        for (int i = 0; i < rolls; i++) {
            int slot = rand.nextInt(chest.getContainerSize());
            if (!chest.getItem(slot).isEmpty()) continue;

            ItemStack loot = switch (rand.nextInt(14)) {
                case 0 -> new ItemStack(ModItems.XENO_BLADE.get());
                case 1 -> new ItemStack(ModItems.XENO_PICKAXE.get());
                case 2 -> new ItemStack(ModItems.XENO_TONIC.get(), 1 + rand.nextInt(3));
                case 3 -> new ItemStack(ModItems.RIFT_CATALYST.get());
                case 4 -> new ItemStack(ModItems.RAW_ALIEN_STEAK.get(), 2 + rand.nextInt(4));
                case 5 -> new ItemStack(ModItems.COOKED_ALIEN_STEAK.get(), 1 + rand.nextInt(3));
                case 6 -> new ItemStack(ModItems.RAW_ALIEN_CHOP.get(), 2 + rand.nextInt(4));
                case 7 -> new ItemStack(ModItems.ALIEN_CHITIN_PLATE.get(), 1 + rand.nextInt(3));
                case 8 -> new ItemStack(ModBlocks.ALIEN_CRYSTAL_BLOCK.get().asItem(), 2 + rand.nextInt(5));
                case 9 -> new ItemStack(ModBlocks.ALIEN_BRICKS.get().asItem(), 4 + rand.nextInt(12));
                case 10 -> new ItemStack(Items.GOLD_INGOT, 1 + rand.nextInt(4));
                case 11 -> new ItemStack(Items.IRON_INGOT, 2 + rand.nextInt(6));
                case 12 -> new ItemStack(Items.ENDER_PEARL, 1 + rand.nextInt(2));
                default -> new ItemStack(ModBlocks.ALIEN_BULB.get().asItem(), 2 + rand.nextInt(4));
            };

            chest.setItem(slot, loot);
        }
    }
}
