package com.alien.dimension.block;

import com.alien.dimension.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Hanging alien epiphyte / tendril draping beneath canopies and sturdy overhangs (F16).
 * Tracks tip vs. body segments, supports climbing via BlockTags.CLIMBABLE, cascades on
 * anchor loss, and grows downward up to {@link #MAX_LENGTH}.
 */
public class AlienTendrilBlock extends Block implements BonemealableBlock {
    public static final BooleanProperty TIP = BooleanProperty.create("tip");
    public static final int MAX_LENGTH = 12;

    private static final VoxelShape SHAPE = Block.box(3.0, 0.0, 3.0, 13.0, 16.0, 13.0);

    public AlienTendrilBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(TIP, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(TIP);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        boolean hasBelow = context.getLevel().getBlockState(context.getClickedPos().below()).is(this);
        return this.defaultBlockState().setValue(TIP, !hasBelow);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos abovePos = pos.above();
        BlockState above = level.getBlockState(abovePos);
        return above.is(this)
                || (ModBlocks.ALIEN_CANOPY.isBound() && above.is(ModBlocks.ALIEN_CANOPY.get()))
                || above.isFaceSturdy(level, abovePos, Direction.DOWN);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction dir, BlockState neighbor,
                                     LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (dir == Direction.UP && !canSurvive(state, level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        if (dir == Direction.DOWN) {
            boolean shouldBeTip = !neighbor.is(this);
            if (state.getValue(TIP) != shouldBeTip) {
                return state.setValue(TIP, shouldBeTip);
            }
            return state;
        }
        return super.updateShape(state, dir, neighbor, level, pos, neighborPos);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return state.getValue(TIP);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(TIP) && random.nextInt(10) == 0) {
            tryGrowDown(level, pos, 1);
        }
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        BlockPos tipPos = findTip(level, pos);
        return tipPos.getY() > level.getMinBuildHeight()
                && level.getBlockState(tipPos.below()).isAir()
                && countColumnAbove(level, tipPos) < MAX_LENGTH;
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return true;
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        BlockPos tipPos = findTip(level, pos);
        int steps = 1 + random.nextInt(3);
        tryGrowDown(level, tipPos, steps);
    }

    private BlockPos findTip(LevelReader level, BlockPos pos) {
        BlockPos cursor = pos;
        for (int i = 0; i < MAX_LENGTH; i++) {
            BlockPos below = cursor.below();
            if (below.getY() < level.getMinBuildHeight() || !level.getBlockState(below).is(this)) {
                break;
            }
            cursor = below;
        }
        return cursor;
    }

    private int countColumnAbove(LevelReader level, BlockPos tipPos) {
        int count = 1;
        BlockPos cursor = tipPos.above();
        while (count < MAX_LENGTH && level.getBlockState(cursor).is(this)) {
            count++;
            cursor = cursor.above();
        }
        return count;
    }

    private void tryGrowDown(ServerLevel level, BlockPos tipPos, int steps) {
        int length = countColumnAbove(level, tipPos);
        BlockPos current = tipPos;
        for (int i = 0; i < steps && length < MAX_LENGTH; i++) {
            if (current.getY() <= level.getMinBuildHeight()) {
                break;
            }
            BlockPos next = current.below();
            if (!level.isInWorldBounds(next) || !level.getBlockState(next).isAir()) {
                break;
            }
            level.setBlock(current, this.defaultBlockState().setValue(TIP, false), 3);
            level.setBlock(next, this.defaultBlockState().setValue(TIP, true), 3);
            current = next;
            length++;
        }
    }
}
