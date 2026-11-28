package com.alien.dimension.block;

import com.alien.dimension.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ConnectiveAlienBlockTest {

    @Test
    void nullLevelOrPosReturnsZeroMaskSafely() {
        ConnectiveAlienFullBlock crystal = ModBlocks.ALIEN_CRYSTAL_BLOCK.get();
        ConnectiveAlienPillarBlock stem = ModBlocks.ALIEN_STEM.get();
        assertEquals(0, crystal.getConnectionMask(null, BlockPos.ZERO));
        assertEquals(0, crystal.getConnectionMask(new MapBlockGetter(), null));
        assertEquals(0, stem.getConnectionMask(null, null));
        assertFalse(crystal.connectsTo(null, Direction.NORTH));
    }

    @Test
    void sixWayBitmaskMatchesDirectionOrdinals() {
        ConnectiveAlienFullBlock crystal = ModBlocks.ALIEN_CRYSTAL_BLOCK.get();
        MapBlockGetter level = new MapBlockGetter();
        BlockPos center = new BlockPos(5, 64, 5);
        level.set(center, crystal.defaultBlockState());

        assertEquals(0, crystal.getConnectionMask(level, center));

        int expected = 0;
        for (Direction dir : Direction.values()) {
            level.set(center.relative(dir), crystal.defaultBlockState());
            expected |= (1 << dir.ordinal());
            assertEquals(expected, crystal.getConnectionMask(level, center),
                    "Mask mismatch after placing neighbor at " + dir);
        }
        assertEquals(0b111111, crystal.getConnectionMask(level, center));
    }

    @Test
    void crossTypeDoesNotConnect() {
        ConnectiveAlienFullBlock crystal = ModBlocks.ALIEN_CRYSTAL_BLOCK.get();
        ConnectiveAlienFullBlock bricks = ModBlocks.ALIEN_BRICKS.get();
        MapBlockGetter level = new MapBlockGetter();
        BlockPos center = new BlockPos(0, 64, 0);
        level.set(center, crystal.defaultBlockState());
        for (Direction dir : Direction.values()) {
            level.set(center.relative(dir), bricks.defaultBlockState());
            assertFalse(crystal.connectsTo(bricks.defaultBlockState(), dir));
        }
        assertEquals(0, crystal.getConnectionMask(level, center));
    }

    @Test
    void pillarConnectsAcrossAllAxes() {
        ConnectiveAlienPillarBlock stem = ModBlocks.ALIEN_STEM.get();
        MapBlockGetter level = new MapBlockGetter();
        BlockPos center = new BlockPos(2, 64, 2);
        level.set(center, stem.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y));
        level.set(center.north(), stem.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        level.set(center.east(), stem.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
        level.set(center.above(), stem.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y));

        int mask = stem.getConnectionMask(level, center);
        int expected = (1 << Direction.NORTH.ordinal())
                | (1 << Direction.EAST.ordinal())
                | (1 << Direction.UP.ordinal());
        assertEquals(expected, mask);
    }

    private static final class MapBlockGetter implements BlockGetter {
        private final Map<BlockPos, BlockState> blocks = new HashMap<>();

        void set(BlockPos pos, BlockState state) {
            blocks.put(pos.immutable(), state);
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
