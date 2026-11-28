package com.alien.dimension.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import org.jetbrains.annotations.Nullable;

/**
 * Contract for 6-way connective alien blocks (F15).
 * Exposes directional connection properties and a 6-bit connection mask aligned with {@link Direction#values()}.
 */
public interface ConnectiveAlienBlock {
    BooleanProperty DOWN = BlockStateProperties.DOWN;
    BooleanProperty UP = BlockStateProperties.UP;
    BooleanProperty NORTH = BlockStateProperties.NORTH;
    BooleanProperty SOUTH = BlockStateProperties.SOUTH;
    BooleanProperty WEST = BlockStateProperties.WEST;
    BooleanProperty EAST = BlockStateProperties.EAST;

    static BooleanProperty propertyFor(Direction dir) {
        return switch (dir) {
            case DOWN -> DOWN;
            case UP -> UP;
            case NORTH -> NORTH;
            case SOUTH -> SOUTH;
            case WEST -> WEST;
            case EAST -> EAST;
        };
    }

    /**
     * Returns true if this block should seamlessly connect to {@code neighbor} in direction {@code dir}.
     */
    boolean connectsTo(@Nullable BlockState neighbor, Direction dir);

    /**
     * Computes a 6-bit mask (bits 0..5 corresponding to {@code 1 << dir.ordinal()}) of connected neighbors.
     * Safe for {@code level == null} or {@code pos == null} (returns 0).
     */
    default int getConnectionMask(@Nullable BlockGetter level, @Nullable BlockPos pos) {
        if (level == null || pos == null) {
            return 0;
        }
        int mask = 0;
        for (Direction dir : Direction.values()) {
            BlockState neighbor = level.getBlockState(pos.relative(dir));
            if (connectsTo(neighbor, dir)) {
                mask |= (1 << dir.ordinal());
            }
        }
        return mask;
    }

    /**
     * Populates all 6 directional connection properties on {@code state} based on world neighbors.
     */
    default BlockState withConnections(BlockState state, @Nullable BlockGetter level, @Nullable BlockPos pos) {
        if (level == null || pos == null) {
            return state;
        }
        BlockState updated = state;
        for (Direction dir : Direction.values()) {
            BlockState neighbor = level.getBlockState(pos.relative(dir));
            updated = updated.setValue(propertyFor(dir), connectsTo(neighbor, dir));
        }
        return updated;
    }
}
