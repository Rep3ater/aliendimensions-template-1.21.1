package com.alien.dimension.block;

import com.alien.dimension.registry.ModBlocks;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;

public class AlienTallReedBlock extends DoublePlantBlock {
    public static final MapCodec<AlienTallReedBlock> CODEC = simpleCodec(AlienTallReedBlock::new);

    @Override
    public MapCodec<AlienTallReedBlock> codec() {
        return CODEC;
    }

    public AlienTallReedBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return state.is(ModBlocks.ALIEN_TURF.get())
                || state.is(ModBlocks.ALIEN_SOIL.get())
                || state.is(ModBlocks.ALIEN_SAND.get())
                || state.is(ModBlocks.ORGANIC_DETRITUS.get())
                || state.is(Blocks.GRASS_BLOCK)
                || state.is(Blocks.DIRT)
                || state.is(Blocks.SAND)
                || state.is(Blocks.MOSS_BLOCK);
    }
}
