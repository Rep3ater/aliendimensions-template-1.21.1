package com.alien.dimension.block;

import com.alien.dimension.compat.MinepathyCompat;
import com.alien.dimension.core.AlienDimensionProfile;
import com.alien.dimension.core.PlanetaryPresets;
import com.alien.dimension.dimension.AlienDimensionManager;
import com.alien.dimension.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Interactive 3D glowing Alien Fungal Colony.
 * Emits spore clouds when disturbed, applies dimension-chemistry biological effects,
 * interfaces with Minepathy's airborne pathogen system, and spreads onto Organic Detritus.
 */
public class MycelialSporePodBlock extends Block {
    private static final VoxelShape SHAPE = Block.box(1.5, 0.0, 1.5, 14.5, 13.0, 14.5);

    public MycelialSporePodBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (!level.isClientSide() && level instanceof ServerLevel sl && entity instanceof LivingEntity living && (living.tickCount % 25 == 0)) {
            sl.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR,
                    pos.getX() + 0.5, pos.getY() + 0.75, pos.getZ() + 0.5,
                    12, 0.45, 0.35, 0.45, 0.03);
            sl.playSound(null, pos, SoundEvents.FUNGUS_STEP, SoundSource.BLOCKS, 0.6f, 0.75f);

            AlienDimensionProfile p = AlienDimensionManager.getProfile(sl);
            PlanetaryPresets.ChemistryType chem = p != null ? p.chemistry() : PlanetaryPresets.ChemistryType.MYCELIAL_SPORE;
            switch (chem) {
                case MYCELIAL_SPORE, SYMBIOTIC_NECTAR -> living.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0));
                case BIOLUMINESCENT -> living.addEffect(new MobEffectInstance(MobEffects.GLOWING, 140, 0));
                case GRAVITIC_AETHER -> living.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 100, 0));
                case CAUSTIC_ACID -> living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 70, 0));
                default -> living.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 120, 0));
            }
            // Optional Minepathy pathogen exposure if player lacks sealed Hazmat gear!
            MinepathyCompat.trySporeExposure(sl, living, 0.14f);
        }
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        // Living fungi colonize adjacent Organic Detritus blocks!
        if (random.nextInt(3) == 0) {
            Direction d = Direction.Plane.HORIZONTAL.getRandomDirection(random);
            BlockPos adj = pos.relative(d);
            if (level.getBlockState(adj).is(ModBlocks.ORGANIC_DETRITUS.get())) {
                level.setBlock(adj, this.defaultBlockState(), 3);
                if (level.getBlockState(adj.below()).is(ModBlocks.ALIEN_SOIL.get())) {
                    level.setBlock(adj.below(), ModBlocks.ALIEN_TURF.get().defaultBlockState(), 3);
                }
            }
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(4) == 0) {
            level.addParticle(ParticleTypes.SPORE_BLOSSOM_AIR,
                    pos.getX() + 0.2 + random.nextDouble() * 0.6,
                    pos.getY() + 0.8,
                    pos.getZ() + 0.2 + random.nextDouble() * 0.6,
                    0, 0.015, 0);
        }
    }
}
