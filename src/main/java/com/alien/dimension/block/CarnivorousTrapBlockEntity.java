package com.alien.dimension.block;

import com.alien.dimension.core.AlienDimensionProfile;
import com.alien.dimension.core.PlanetaryPresets;
import com.alien.dimension.dimension.AlienDimensionManager;
import com.alien.dimension.entity.AlienCreatureEntity;
import com.alien.dimension.registry.ModBlockEntities;
import com.alien.dimension.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Living AI ticker for procedurally adapted Carnivorous Alien Plants.
 * Lures small organisms/prey with its bioluminescent core, snaps shut with jaws,
 * digests prey using the dimension's chemistry, and deposits Organic Detritus for Decomposers!
 */
public class CarnivorousTrapBlockEntity extends BlockEntity {
    private int stageTicks = 0;

    public CarnivorousTrapBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CARNIVOROUS_TRAP.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, CarnivorousTrapBlockEntity be) {
        if (!(level instanceof ServerLevel sl)) return;
        CarnivorousTrapBlock.TrapStage stage = state.getValue(CarnivorousTrapBlock.STAGE);
        be.stageTicks++;

        if (stage == CarnivorousTrapBlock.TrapStage.OPEN) {
            if ((be.stageTicks & 3) != 0) return;

            AABB lureZone = new AABB(pos).inflate(2.2, 1.4, 2.2);
            List<Entity> nearby = sl.getEntities((Entity) null, lureZone, e -> e.isAlive() && !e.isSpectator());

            for (Entity e : nearby) {
                double distSq = e.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5);

                // Gentle biological lure pull on tiny organisms (parasites, commensals, small herbivores, dropped items)
                boolean smallPrey = (e instanceof AlienCreatureEntity ac && ac.getGenome().overallScale() <= 1.05f)
                        || e instanceof ItemEntity;
                if (smallPrey && distSq > 0.7 && distSq < 4.5) {
                    Vec3 pull = new Vec3(pos.getX() + 0.5 - e.getX(), 0.02, pos.getZ() + 0.5 - e.getZ()).normalize().scale(0.06);
                    e.setDeltaMovement(e.getDeltaMovement().add(pull));
                    e.hurtMarked = true;
                }

                // SNAP SHUT when prey enters the maw!
                if (distSq <= 1.35 && (e instanceof LivingEntity || e instanceof ItemEntity)) {
                    snapShut(sl, pos, state, be, e);
                    return;
                }
            }
        } else if (stage == CarnivorousTrapBlock.TrapStage.CLOSED) {
            if (be.stageTicks >= 16) {
                be.stageTicks = 0;
                sl.setBlock(pos, state.setValue(CarnivorousTrapBlock.STAGE, CarnivorousTrapBlock.TrapStage.DIGESTING), 3);
            }
        } else if (stage == CarnivorousTrapBlock.TrapStage.DIGESTING) {
            if (be.stageTicks % 12 == 0) {
                sl.sendParticles(ParticleTypes.SNEEZE, pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5,
                        3, 0.2, 0.15, 0.2, 0.02);
            }
            if (be.stageTicks >= 70) {
                be.stageTicks = 0;
                sl.setBlock(pos, state.setValue(CarnivorousTrapBlock.STAGE, CarnivorousTrapBlock.TrapStage.OPEN), 3);
                // Excrete digested organic detritus beside the roots to nourish Decomposers & Fungi!
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    BlockPos side = pos.relative(d);
                    if (sl.getBlockState(side).isAir() && sl.getBlockState(side.below()).isSolid()) {
                        if (sl.random.nextFloat() < 0.55f) {
                            sl.setBlock(side, ModBlocks.ORGANIC_DETRITUS.get().defaultBlockState(), 3);
                        }
                        break;
                    }
                }
            }
        }
    }

    private static void snapShut(ServerLevel sl, BlockPos pos, BlockState state, CarnivorousTrapBlockEntity be, Entity prey) {
        be.stageTicks = 0;
        sl.setBlock(pos, state.setValue(CarnivorousTrapBlock.STAGE, CarnivorousTrapBlock.TrapStage.CLOSED), 3);
        sl.playSound(null, pos, SoundEvents.EVOKER_FANGS_ATTACK, SoundSource.BLOCKS, 0.85f, 1.15f);
        sl.sendParticles(ParticleTypes.CRIT, pos.getX() + 0.5, pos.getY() + 0.7, pos.getZ() + 0.5,
                10, 0.3, 0.25, 0.3, 0.08);

        AlienDimensionProfile profile = AlienDimensionManager.getProfile(sl);
        PlanetaryPresets.ChemistryType chem = profile != null ? profile.chemistry() : PlanetaryPresets.ChemistryType.CAUSTIC_ACID;

        if (prey instanceof LivingEntity living) {
            float dmg = (living instanceof AlienCreatureEntity ac && ac.getGenome().overallScale() < 0.7f) ? 8.0f : 4.5f;
            living.hurt(sl.damageSources().cactus(), dmg);
            // Apply dimension-specific digestive chemistry effect!
            switch (chem) {
                case CAUSTIC_ACID -> living.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 0));
                case THERMAL_SULFUR -> living.igniteForSeconds(2.5f);
                case GRAVITIC_AETHER -> living.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 45, 0));
                case MYCELIAL_SPORE -> living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 90, 1));
                case BIOLUMINESCENT -> living.addEffect(new MobEffectInstance(MobEffects.GLOWING, 120, 0));
                default -> living.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0));
            }
        } else if (prey instanceof ItemEntity item) {
            item.getItem().shrink(1);
            if (item.getItem().isEmpty()) item.discard();
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("StageTicks", stageTicks);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        stageTicks = tag.getInt("StageTicks");
    }
}
