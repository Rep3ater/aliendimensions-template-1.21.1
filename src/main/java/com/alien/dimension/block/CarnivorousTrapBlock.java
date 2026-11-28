package com.alien.dimension.block;

import com.alien.dimension.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Living procedural Carnivorous Alien Plant with 3D articulated open/closed/digesting jaw stages.
 */
public class CarnivorousTrapBlock extends Block implements EntityBlock {

    public enum TrapStage implements StringRepresentable {
        OPEN("open"),
        CLOSED("closed"),
        DIGESTING("digesting");

        private final String name;
        TrapStage(String name) { this.name = name; }
        @Override public String getSerializedName() { return name; }
    }

    public static final EnumProperty<TrapStage> STAGE = EnumProperty.create("stage", TrapStage.class);
    private static final VoxelShape SHAPE = Block.box(2.0, 0.0, 2.0, 14.0, 13.0, 14.0);

    public CarnivorousTrapBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(STAGE, TrapStage.OPEN));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STAGE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CarnivorousTrapBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide() || type != ModBlockEntities.CARNIVOROUS_TRAP.get()) return null;
        return (lvl, p, st, be) -> CarnivorousTrapBlockEntity.serverTick(lvl, p, st, (CarnivorousTrapBlockEntity) be);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(STAGE) == TrapStage.OPEN && random.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.GLOW,
                    pos.getX() + 0.35 + random.nextDouble() * 0.3,
                    pos.getY() + 0.55 + random.nextDouble() * 0.25,
                    pos.getZ() + 0.35 + random.nextDouble() * 0.3,
                    0, 0.025, 0);
        }
    }
}
