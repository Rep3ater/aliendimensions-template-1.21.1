package com.alien.dimension.block;

import com.alien.dimension.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Ground-dwelling alien flora (fronds, spore blooms, reeds) that grow on alien substrates.
 */
public class AlienFloraPlantBlock extends Block {
    private static final VoxelShape SHAPE = Block.box(2.0, 0.0, 2.0, 14.0, 13.0, 14.0);

    public AlienFloraPlantBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        return below.is(ModBlocks.ALIEN_TURF.get())
                || below.is(ModBlocks.ALIEN_SOIL.get())
                || below.is(ModBlocks.ALIEN_SAND.get())
                || below.is(ModBlocks.ALIEN_STONE.get())
                || below.is(ModBlocks.ORGANIC_DETRITUS.get())
                || below.is(Blocks.GRASS_BLOCK)
                || below.is(Blocks.DIRT)
                || below.is(Blocks.MOSS_BLOCK);
    }

    @Override
    public BlockState updateShape(BlockState state, net.minecraft.core.Direction direction, BlockState neighborState, net.minecraft.world.level.LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (!state.canSurvive(level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }
}
