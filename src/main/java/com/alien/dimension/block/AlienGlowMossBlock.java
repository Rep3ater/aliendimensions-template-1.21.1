package com.alien.dimension.block;

import com.alien.dimension.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class AlienGlowMossBlock extends Block {
    private static final VoxelShape SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 1.5, 16.0);

    public AlienGlowMossBlock(Properties properties) {
        super(properties);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos below = pos.below();
        BlockState belowState = level.getBlockState(below);
        return belowState.is(ModBlocks.ALIEN_TURF.get())
                || belowState.is(ModBlocks.ALIEN_SOIL.get())
                || belowState.is(ModBlocks.ALIEN_STONE.get())
                || belowState.is(ModBlocks.ALIEN_DEEP_STONE.get())
                || belowState.is(ModBlocks.ALIEN_SAND.get())
                || belowState.is(ModBlocks.ALIEN_STEM.get())
                || belowState.is(ModBlocks.ORGANIC_DETRITUS.get())
                || belowState.is(Blocks.GRASS_BLOCK)
                || belowState.is(Blocks.DIRT)
                || belowState.is(Blocks.MOSS_BLOCK)
                || belowState.isFaceSturdy(level, below, Direction.UP);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (!state.canSurvive(level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }
}
