package com.alien.dimension.test;

import com.alien.dimension.Aliendimensions;
import com.alien.dimension.block.AlienTendrilBlock;
import com.alien.dimension.block.ConnectiveAlienBlock;
import com.alien.dimension.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.shapes.Shapes;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Dist-safe server GameTests for M2 (F11/F12b canopy light transmission, F15 connective blocks,
 * F16 tendril survival/TIP/cascade/climbing/growth). Contains ZERO client imports.
 */
@GameTestHolder(Aliendimensions.MODID)
@PrefixGameTestTemplate(false)
@EventBusSubscriber(modid = Aliendimensions.MODID)
public final class M2BlockGameTests {

    private M2BlockGameTests() {}

    @SubscribeEvent
    public static void onRegisterGameTests(RegisterGameTestsEvent event) {
        event.register(M2BlockGameTests.class);
    }

    @GameTest(template = "empty_test")
    public static void testCanopyLightTransmissionAndSkylight(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos sampleRel = new BlockPos(3, 5, 3);
        BlockState canopy = ModBlocks.ALIEN_CANOPY.get().defaultBlockState();

        for (int x = 2; x <= 4; x++) {
            for (int y = 4; y <= 6; y++) {
                for (int z = 2; z <= 4; z++) {
                    helper.setBlock(new BlockPos(x, y, z), canopy);
                }
            }
        }

        BlockPos absCanopy = helper.absolutePos(sampleRel);
        BlockState placed = level.getBlockState(absCanopy);
        if (placed.getLightBlock(level, absCanopy) != 0) {
            helper.fail("ALIEN_CANOPY getLightBlock must be 0, got " + placed.getLightBlock(level, absCanopy));
            return;
        }
        if (!placed.propagatesSkylightDown(level, absCanopy)) {
            helper.fail("ALIEN_CANOPY propagatesSkylightDown must be true");
            return;
        }
        if (placed.getShadeBrightness(level, absCanopy) != 1.0F) {
            helper.fail("ALIEN_CANOPY getShadeBrightness must be 1.0f, got " + placed.getShadeBrightness(level, absCanopy));
            return;
        }
        if (placed.canOcclude()) {
            helper.fail("ALIEN_CANOPY canOcclude must be false");
            return;
        }
        if (!placed.getVisualShape(level, absCanopy, net.minecraft.world.phys.shapes.CollisionContext.empty()).isEmpty()
                && placed.getVisualShape(level, absCanopy, net.minecraft.world.phys.shapes.CollisionContext.empty()) != Shapes.empty()) {
            helper.fail("ALIEN_CANOPY visual shape must be empty");
            return;
        }

        helper.runAfterDelay(2, () -> {
            BlockPos underAbs = helper.absolutePos(new BlockPos(3, 2, 3));
            int skyLight = level.getBrightness(LightLayer.SKY, underAbs);
            if (skyLight < 14) {
                helper.fail("Expected skylight >= 14 beneath 3x3x3 ALIEN_CANOPY roof, got " + skyLight);
                return;
            }
            helper.succeed();
        });
    }

    @GameTest(template = "empty_test")
    public static void testConnectiveCubeMasksNeighborBreakAndAxes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockState crystal = ModBlocks.ALIEN_CRYSTAL_BLOCK.get().defaultBlockState();
        for (int x = 1; x <= 3; x++) {
            for (int y = 1; y <= 3; y++) {
                for (int z = 1; z <= 3; z++) {
                    helper.setBlock(new BlockPos(x, y, z), crystal);
                }
            }
        }

        BlockPos centerAbs = helper.absolutePos(new BlockPos(2, 2, 2));
        ConnectiveAlienBlock connective = ModBlocks.ALIEN_CRYSTAL_BLOCK.get();
        int centerMask = connective.getConnectionMask(level, centerAbs);
        if (centerMask != 0b111111) {
            helper.fail("Expected center 3x3x3 mask 63, got " + centerMask);
            return;
        }
        if (Integer.bitCount(connective.getConnectionMask(level, helper.absolutePos(new BlockPos(2, 3, 2)))) != 5) {
            helper.fail("Expected face center popcount 5");
            return;
        }
        if (Integer.bitCount(connective.getConnectionMask(level, helper.absolutePos(new BlockPos(2, 3, 3)))) != 4) {
            helper.fail("Expected edge popcount 4");
            return;
        }
        if (Integer.bitCount(connective.getConnectionMask(level, helper.absolutePos(new BlockPos(1, 1, 1)))) != 3) {
            helper.fail("Expected corner popcount 3");
            return;
        }

        // Replace UP neighbor with ALIEN_BRICKS (different connective type -> no connection)
        helper.setBlock(new BlockPos(2, 3, 2), ModBlocks.ALIEN_BRICKS.get().defaultBlockState());
        int updatedMask = connective.getConnectionMask(level, centerAbs);
        if ((updatedMask & (1 << Direction.UP.ordinal())) != 0) {
            helper.fail("Expected UP bit cleared when neighbor changed to ALIEN_BRICKS, mask=" + updatedMask);
            return;
        }

        // Verify ALIEN_STEM axis independence
        helper.setBlock(new BlockPos(5, 2, 5), ModBlocks.ALIEN_STEM.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y));
        helper.setBlock(new BlockPos(5, 2, 4), ModBlocks.ALIEN_STEM.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        helper.setBlock(new BlockPos(6, 2, 5), ModBlocks.ALIEN_STEM.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
        int stemMask = ModBlocks.ALIEN_STEM.get().getConnectionMask(level, helper.absolutePos(new BlockPos(5, 2, 5)));
        int expectedStem = (1 << Direction.NORTH.ordinal()) | (1 << Direction.EAST.ordinal());
        if (stemMask != expectedStem) {
            helper.fail("Expected ALIEN_STEM cross-axis mask " + expectedStem + ", got " + stemMask);
            return;
        }

        helper.succeed();
    }

    @GameTest(template = "empty_test")
    public static void testConnectiveCrossChunkBoundary(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos base = helper.absolutePos(new BlockPos(3, 5, 3));
        int chunkBaseX = (base.getX() >> 4) << 4;
        BlockPos westPos = new BlockPos(chunkBaseX + 15, base.getY() + 10, base.getZ());
        BlockPos eastPos = new BlockPos(chunkBaseX + 16, base.getY() + 10, base.getZ());

        BlockState prevWest = level.getBlockState(westPos);
        BlockState prevEast = level.getBlockState(eastPos);
        try {
            BlockState bricks = ModBlocks.ALIEN_BRICKS.get().defaultBlockState();
            level.setBlock(westPos, bricks, 3);
            level.setBlock(eastPos, bricks, 3);

            int westMask = ModBlocks.ALIEN_BRICKS.get().getConnectionMask(level, westPos);
            int eastMask = ModBlocks.ALIEN_BRICKS.get().getConnectionMask(level, eastPos);
            if ((westMask & (1 << Direction.EAST.ordinal())) == 0
                    || (eastMask & (1 << Direction.WEST.ordinal())) == 0) {
                helper.fail("Cross-chunk connection failed: westMask=" + westMask + ", eastMask=" + eastMask);
                return;
            }
            helper.succeed();
        } finally {
            level.setBlock(westPos, prevWest, 3);
            level.setBlock(eastPos, prevEast, 3);
        }
    }

    @GameTest(template = "empty_test")
    public static void testTendrilSurvivalRulesAndClimbable(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockState tendril = ModBlocks.ALIEN_TENDRIL.get().defaultBlockState();
        if (!tendril.is(BlockTags.CLIMBABLE)) {
            helper.fail("ALIEN_TENDRIL must be in BlockTags.CLIMBABLE");
            return;
        }

        // Valid anchors: ALIEN_CANOPY, ALIEN_STONE, bottom-half slab (full DOWN face), ALIEN_TENDRIL
        helper.setBlock(new BlockPos(1, 4, 1), ModBlocks.ALIEN_CANOPY.get().defaultBlockState());
        helper.setBlock(new BlockPos(2, 4, 1), ModBlocks.ALIEN_STONE.get().defaultBlockState());
        helper.setBlock(new BlockPos(3, 4, 1), Blocks.STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
        helper.setBlock(new BlockPos(4, 4, 1), ModBlocks.ALIEN_CANOPY.get().defaultBlockState());
        helper.setBlock(new BlockPos(4, 3, 1), tendril);

        for (BlockPos rel : new BlockPos[]{
                new BlockPos(1, 3, 1), new BlockPos(2, 3, 1),
                new BlockPos(3, 3, 1), new BlockPos(4, 2, 1)
        }) {
            BlockPos abs = helper.absolutePos(rel);
            if (!tendril.canSurvive(level, abs)) {
                helper.fail("Expected ALIEN_TENDRIL canSurvive == true at " + rel);
                return;
            }
        }

        // Invalid anchors: AIR, ALIEN_FROND, TORCH, top-half slab (recessed DOWN face)
        helper.setBlock(new BlockPos(1, 4, 3), Blocks.AIR.defaultBlockState());
        helper.setBlock(new BlockPos(2, 4, 3), ModBlocks.ALIEN_FROND.get().defaultBlockState());
        helper.setBlock(new BlockPos(3, 4, 3), Blocks.TORCH.defaultBlockState());
        helper.setBlock(new BlockPos(4, 4, 3), Blocks.STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));

        for (BlockPos rel : new BlockPos[]{
                new BlockPos(1, 3, 3), new BlockPos(2, 3, 3),
                new BlockPos(3, 3, 3), new BlockPos(4, 3, 3)
        }) {
            BlockPos abs = helper.absolutePos(rel);
            if (tendril.canSurvive(level, abs)) {
                helper.fail("Expected ALIEN_TENDRIL canSurvive == false at " + rel);
                return;
            }
        }

        // LivingEntity.onClimbable() check inside placed tendril
        helper.setBlock(new BlockPos(1, 3, 1), tendril);
        Zombie zombie = EntityType.ZOMBIE.create(level);
        if (zombie == null) {
            helper.fail("Failed to create Zombie for climbable test");
            return;
        }
        BlockPos absTendril = helper.absolutePos(new BlockPos(1, 3, 1));
        zombie.moveTo(absTendril.getX() + 0.5, absTendril.getY(), absTendril.getZ() + 0.5, 0, 0);
        level.addFreshEntity(zombie);
        try {
            if (!zombie.onClimbable()) {
                helper.fail("LivingEntity.onClimbable() must return true inside ALIEN_TENDRIL");
                return;
            }
        } finally {
            zombie.discard();
        }

        helper.succeed();
    }

    @GameTest(template = "empty_test")
    public static void testTendrilTipTogglingAndCascadeBreak(GameTestHelper helper) {
        BlockState canopy = ModBlocks.ALIEN_CANOPY.get().defaultBlockState();
        BlockState tendril = ModBlocks.ALIEN_TENDRIL.get().defaultBlockState();

        helper.setBlock(new BlockPos(3, 5, 3), canopy);
        helper.setBlock(new BlockPos(3, 4, 3), tendril);
        helper.setBlock(new BlockPos(3, 3, 3), tendril);
        helper.setBlock(new BlockPos(3, 2, 3), tendril);

        if (helper.getBlockState(new BlockPos(3, 4, 3)).getValue(AlienTendrilBlock.TIP)) {
            helper.fail("Upper tendril segment (3,4,3) must have TIP=false");
            return;
        }
        if (helper.getBlockState(new BlockPos(3, 3, 3)).getValue(AlienTendrilBlock.TIP)) {
            helper.fail("Middle tendril segment (3,3,3) must have TIP=false");
            return;
        }
        if (!helper.getBlockState(new BlockPos(3, 2, 3)).getValue(AlienTendrilBlock.TIP)) {
            helper.fail("Bottom tendril segment (3,2,3) must have TIP=true");
            return;
        }

        // Mid-break: removing (3,3,3) flips (3,4,3) to TIP=true and cascades (3,2,3) to AIR
        helper.setBlock(new BlockPos(3, 3, 3), Blocks.AIR.defaultBlockState());
        if (!helper.getBlockState(new BlockPos(3, 4, 3)).getValue(AlienTendrilBlock.TIP)) {
            helper.fail("(3,4,3) must flip to TIP=true after mid-break");
            return;
        }
        if (!helper.getBlockState(new BlockPos(3, 2, 3)).isAir()) {
            helper.fail("Lower segment (3,2,3) must cascade-break after mid-break");
            return;
        }

        // Rebuild column and test top-anchor break cascade
        helper.setBlock(new BlockPos(3, 3, 3), tendril);
        helper.setBlock(new BlockPos(3, 2, 3), tendril);
        helper.setBlock(new BlockPos(3, 5, 3), Blocks.AIR.defaultBlockState());

        helper.runAfterDelay(2, () -> {
            for (int y = 2; y <= 4; y++) {
                if (!helper.getBlockState(new BlockPos(3, y, 3)).isAir()) {
                    helper.fail("Expected cascade break to clear tendril at y=" + y);
                    return;
                }
            }
            helper.succeed();
        });
    }

    @GameTest(template = "empty_test")
    public static void testTendrilGrowthCapAndMinBuildHeight(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos base = helper.absolutePos(new BlockPos(3, 1, 3));
        BlockPos highAnchor = new BlockPos(base.getX(), base.getY() + 20, base.getZ());
        java.util.List<BlockPos> touched = new java.util.ArrayList<>();
        try {
            level.setBlock(highAnchor, ModBlocks.ALIEN_CANOPY.get().defaultBlockState(), 3);
            touched.add(highAnchor);
            BlockPos firstTendril = highAnchor.below();
            level.setBlock(firstTendril, ModBlocks.ALIEN_TENDRIL.get().defaultBlockState(), 3);
            touched.add(firstTendril);

            AlienTendrilBlock block = ModBlocks.ALIEN_TENDRIL.get();
            for (int i = 0; i < 20; i++) {
                BlockState st = level.getBlockState(firstTendril);
                if (block.isValidBonemealTarget(level, firstTendril, st)) {
                    block.performBonemeal(level, level.getRandom(), firstTendril, st);
                }
            }

            int length = 0;
            for (int i = 1; i <= 20; i++) {
                BlockPos p = highAnchor.below(i);
                if (level.getBlockState(p).is(block)) {
                    length++;
                    touched.add(p);
                } else {
                    break;
                }
            }
            if (length != AlienTendrilBlock.MAX_LENGTH) {
                helper.fail("Expected tendril growth to cap at MAX_LENGTH=" + AlienTendrilBlock.MAX_LENGTH + ", got " + length);
                return;
            }
            if (block.isValidBonemealTarget(level, firstTendril, level.getBlockState(firstTendril))) {
                helper.fail("Expected isValidBonemealTarget == false once MAX_LENGTH is reached");
                return;
            }

            // Verify minBuildHeight boundary safety
            BlockPos minPos = new BlockPos(base.getX(), level.getMinBuildHeight(), base.getZ());
            BlockState prevMin = level.getBlockState(minPos);
            try {
                level.setBlock(minPos, block.defaultBlockState(), 2);
                if (block.isValidBonemealTarget(level, minPos, level.getBlockState(minPos))) {
                    helper.fail("Expected isValidBonemealTarget == false at minBuildHeight");
                    return;
                }
            } finally {
                level.setBlock(minPos, prevMin, 2);
            }

            helper.succeed();
        } finally {
            for (int i = touched.size() - 1; i >= 0; i--) {
                level.setBlock(touched.get(i), Blocks.AIR.defaultBlockState(), 3);
            }
        }
    }
}
