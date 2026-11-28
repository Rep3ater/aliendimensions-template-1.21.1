package com.alien.dimension.entity.ai;

import com.alien.dimension.compat.MinepathyCompat;
import com.alien.dimension.core.AlienSpeciesGenome;
import com.alien.dimension.core.AlienSpeciesGenome.TrophicRole;
import com.alien.dimension.entity.AlienCreatureEntity;
import com.alien.dimension.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;

/**
 * Real-world trophic ecology AI goals for alien fauna:
 * - Herbivory & grazing (regenerating turf, herd cohesion, fleeing predators)
 * - Hunger-regulated Predation & Apex cascades (producing detritus on kill)
 * - Commensalism & Mutualistic Parasite-Cleaning (escorting large hosts & plucking parasites)
 * - Ectoparasitism (physically latching onto hosts, siphoning vitality, detaching when sated)
 * - Decomposition (seeking organic detritus, digesting it, enriching alien turf & sprouting new flora)
 */
public final class AlienEcosystemGoals {

    private AlienEcosystemGoals() {}

    // -------------------------------------------------------------------------
    // 1. HERBIVORE GRAZING GOAL
    // -------------------------------------------------------------------------
    public static class GrazeAlienFloraGoal extends Goal {
        private final AlienCreatureEntity mob;
        @Nullable private BlockPos targetPlant;
        private int eatTicks;
        private int searchCooldown;

        public GrazeAlienFloraGoal(AlienCreatureEntity mob) {
            this.mob = mob;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (mob.getHunger() > 82.0f) return false;
            if (searchCooldown > 0) {
                searchCooldown--;
                return false;
            }
            searchCooldown = 40 + mob.getRandom().nextInt(40);
            targetPlant = findNearestEdibleFlora(mob.blockPosition(), 12);
            return targetPlant != null;
        }

        @Override
        public boolean canContinueToUse() {
            return targetPlant != null && eatTicks < 50 && isEdibleFlora(mob.level().getBlockState(targetPlant));
        }

        @Override
        public void start() {
            eatTicks = 0;
            if (targetPlant != null) {
                mob.getNavigation().moveTo(targetPlant.getX() + 0.5, targetPlant.getY(), targetPlant.getZ() + 0.5, 1.0);
            }
        }

        @Override
        public void tick() {
            if (targetPlant == null) return;
            double distSq = mob.distanceToSqr(targetPlant.getX() + 0.5, targetPlant.getY() + 0.5, targetPlant.getZ() + 0.5);
            if (distSq > 4.5) {
                if (mob.getNavigation().isDone()) {
                    mob.getNavigation().moveTo(targetPlant.getX() + 0.5, targetPlant.getY(), targetPlant.getZ() + 0.5, 1.0);
                }
                return;
            }
            mob.getNavigation().stop();
            mob.getLookControl().setLookAt(targetPlant.getX() + 0.5, targetPlant.getY() + 0.3, targetPlant.getZ() + 0.5);
            mob.setGrazingTicks(10);
            eatTicks++;

            if (eatTicks % 10 == 0 && mob.level() instanceof ServerLevel sl) {
                BlockState st = sl.getBlockState(targetPlant);
                sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, st),
                        targetPlant.getX() + 0.5, targetPlant.getY() + 0.4, targetPlant.getZ() + 0.5,
                        6, 0.25, 0.2, 0.25, 0.03);
                mob.playSound(SoundEvents.GENERIC_EAT, 0.5f, 0.9f + mob.getRandom().nextFloat() * 0.2f);
            }

            if (eatTicks >= 45) {
                mob.addHunger(32.0f);
                mob.heal(3.0f);
                // Occasionally trim ground fronds while preserving rare fruiting bulbs
                BlockState st = mob.level().getBlockState(targetPlant);
                if (st.is(ModBlocks.ALIEN_FROND.get()) && mob.getRandom().nextFloat() < 0.35f) {
                    mob.level().setBlock(targetPlant, Blocks.AIR.defaultBlockState(), 3);
                }
                // Fertilize nearby bare alien soil into living turf
                BlockPos below = mob.blockPosition().below();
                if (mob.level().getBlockState(below).is(ModBlocks.ALIEN_SOIL.get())) {
                    mob.level().setBlock(below, ModBlocks.ALIEN_TURF.get().defaultBlockState(), 3);
                }
                targetPlant = null;
            }
        }

        @Nullable
        private BlockPos findNearestEdibleFlora(BlockPos origin, int radius) {
            int r = Math.min(radius, 9);
            BlockPos best = null;
            double bestDist = Double.MAX_VALUE;
            for (BlockPos p : BlockPos.betweenClosed(origin.offset(-r, -2, -r), origin.offset(r, 3, r))) {
                if (isEdibleFlora(mob.level().getBlockState(p))) {
                    double d = p.distSqr(origin);
                    if (d < bestDist) {
                        bestDist = d;
                        best = p.immutable();
                        if (d <= 6.0) return best;
                    }
                }
            }
            return best;
        }

        private boolean isEdibleFlora(BlockState state) {
            return state.is(ModBlocks.ALIEN_FROND.get())
                    || state.is(ModBlocks.ALIEN_SPORE_BLOOM.get())
                    || state.is(ModBlocks.ALIEN_BULB.get());
        }
    }

    // -------------------------------------------------------------------------
    // 2. HERD COHESION GOAL
    // -------------------------------------------------------------------------
    public static class HerdFollowGoal extends Goal {
        private final AlienCreatureEntity mob;
        @Nullable private AlienCreatureEntity leader;
        private int recalcTicks;

        public HerdFollowGoal(AlienCreatureEntity mob) {
            this.mob = mob;
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (mob.getRandom().nextInt(30) != 0) return false;
            List<AlienCreatureEntity> peers = mob.level().getEntitiesOfClass(
                    AlienCreatureEntity.class,
                    mob.getBoundingBox().inflate(18.0),
                    e -> e != mob && e.isAlive()
                            && e.getGenome().trophicRole() == TrophicRole.HERBIVORE
                            && (e.getSpeciesIndex() == mob.getSpeciesIndex() || e.getGenome().overallScale() > mob.getGenome().overallScale())
            );
            leader = peers.stream().max(Comparator.comparingDouble(e -> e.getGenome().overallScale())).orElse(null);
            return leader != null && mob.distanceToSqr(leader) > 36.0;
        }

        @Override
        public boolean canContinueToUse() {
            return leader != null && leader.isAlive() && mob.distanceToSqr(leader) > 16.0 && mob.distanceToSqr(leader) < 400.0;
        }

        @Override
        public void tick() {
            if (leader != null && --recalcTicks <= 0) {
                recalcTicks = 15;
                mob.getNavigation().moveTo(leader, 1.05);
            }
        }
    }

    // -------------------------------------------------------------------------
    // 3. FLEE PREDATORS GOAL
    // -------------------------------------------------------------------------
    public static class FleePredatorGoal extends Goal {
        private final AlienCreatureEntity mob;
        private final double detectRadius;
        private final double fleeSpeed;
        @Nullable private AlienCreatureEntity threat;

        public FleePredatorGoal(AlienCreatureEntity mob, double detectRadius, double fleeSpeed) {
            this.mob = mob;
            this.detectRadius = detectRadius;
            this.fleeSpeed = fleeSpeed;
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            TrophicRole myRole = mob.getGenome().trophicRole();
            List<AlienCreatureEntity> threats = mob.level().getEntitiesOfClass(
                    AlienCreatureEntity.class,
                    mob.getBoundingBox().inflate(detectRadius),
                    e -> e != mob && e.isAlive() && isPredatorToMe(e.getGenome(), myRole)
            );
            threat = threats.stream().min(Comparator.comparingDouble(mob::distanceToSqr)).orElse(null);
            return threat != null;
        }

        private boolean isPredatorToMe(AlienSpeciesGenome other, TrophicRole myRole) {
            if (myRole == TrophicRole.MESOPREDATOR) {
                return other.trophicRole() == TrophicRole.APEX_PREDATOR;
            }
            return other.isPredator() && other.overallScale() >= mob.getGenome().overallScale() * 0.7f;
        }

        @Override
        public boolean canContinueToUse() {
            return threat != null && threat.isAlive() && mob.distanceToSqr(threat) < (detectRadius + 6) * (detectRadius + 6);
        }

        @Override
        public void tick() {
            if (threat == null) return;
            if (mob.getNavigation().isDone() || (mob.tickCount & 7) == 0) {
                Vec3 away = DefaultRandomPos.getPosAway(mob, 14, 5, threat.position());
                if (away != null) {
                    mob.getNavigation().moveTo(away.x, away.y, away.z, fleeSpeed);
                }
            }
        }
    }

    // -------------------------------------------------------------------------
    // 4. HUNGER-REGULATED TROPHIC PREDATION TARGET GOAL
    // -------------------------------------------------------------------------
    public static class TrophicHuntTargetGoal extends TargetGoal {
        private final AlienCreatureEntity predator;
        @Nullable private LivingEntity prey;
        private int scanCooldown;

        public TrophicHuntTargetGoal(AlienCreatureEntity predator) {
            super(predator, false, false);
            this.predator = predator;
        }

        @Override
        public boolean canUse() {
            // Satiated predators rest and coexist peacefully instead of mindless slaughter!
            if (predator.getHunger() > 74.0f) return false;
            if (scanCooldown > 0) {
                scanCooldown--;
                return false;
            }
            scanCooldown = 25;

            AlienSpeciesGenome g = predator.getGenome();
            boolean isApex = g.trophicRole() == TrophicRole.APEX_PREDATOR;

            List<AlienCreatureEntity> candidates = predator.level().getEntitiesOfClass(
                    AlienCreatureEntity.class,
                    predator.getBoundingBox().inflate(isApex ? 22.0 : 16.0),
                    e -> e != predator && e.isAlive() && isValidPrey(g, e.getGenome())
            );
            prey = candidates.stream().min(Comparator.comparingDouble(predator::distanceToSqr)).orElse(null);

            // Hungry apex predators may opportunistically stalk a nearby survival player,
            // treating the player as part of the natural food web (never omniscient agro!)
            if (prey == null && isApex && predator.getHunger() < 42.0f) {
                Player nearest = predator.level().getNearestPlayer(predator, 10.0);
                if (nearest != null && !nearest.isCreative() && !nearest.isSpectator()) {
                    prey = nearest;
                }
            }
            return prey != null;
        }

        private boolean isValidPrey(AlienSpeciesGenome hunter, AlienSpeciesGenome candidate) {
            if (candidate.speciesIndex() == hunter.speciesIndex()) return false;
            return switch (hunter.trophicRole()) {
                case MESOPREDATOR -> candidate.trophicRole() == TrophicRole.HERBIVORE
                        && candidate.overallScale() <= hunter.overallScale() * 1.15f;
                case APEX_PREDATOR -> candidate.trophicRole() == TrophicRole.HERBIVORE
                        || candidate.trophicRole() == TrophicRole.MESOPREDATOR;
                default -> false;
            };
        }

        @Override
        public void start() {
            predator.setTarget(prey);
            super.start();
        }
    }

    // -------------------------------------------------------------------------
    // 5. COMMENSAL SYMBIOSIS & MUTUALISTIC PARASITE CLEANING
    // -------------------------------------------------------------------------
    public static class CommensalSymbiosisGoal extends Goal {
        private final AlienCreatureEntity commensal;
        @Nullable private AlienCreatureEntity host;
        private int recalcTicks;

        public CommensalSymbiosisGoal(AlienCreatureEntity commensal) {
            this.commensal = commensal;
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (commensal.getTarget() != null) return false;
            int prefHost = commensal.getGenome().hostSpeciesIndex();
            List<AlienCreatureEntity> hosts = commensal.level().getEntitiesOfClass(
                    AlienCreatureEntity.class,
                    commensal.getBoundingBox().inflate(22.0),
                    e -> e != commensal && e.isAlive()
                            && (e.getSpeciesIndex() == prefHost
                            || e.getGenome().trophicRole() == TrophicRole.HERBIVORE
                            || e.getGenome().overallScale() > commensal.getGenome().overallScale() * 1.4f)
            );
            host = hosts.stream().min(Comparator.comparingDouble(commensal::distanceToSqr)).orElse(null);
            return host != null;
        }

        @Override
        public boolean canContinueToUse() {
            return host != null && host.isAlive() && commensal.getTarget() == null && commensal.distanceToSqr(host) < 625.0;
        }

        @Override
        public void tick() {
            if (host == null) return;
            double distSq = commensal.distanceToSqr(host);
            if (distSq > 18.0 && --recalcTicks <= 0) {
                recalcTicks = 12;
                commensal.getNavigation().moveTo(host, 1.15);
            } else if (distSq <= 16.0 && (commensal.tickCount % 60 == 0)) {
                // Commensal feeds on stirred spores/insects near its host and comforts the host
                commensal.addHunger(10.0f);
                host.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0, true, false));
                if (commensal.level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                            host.getX(), host.getY() + host.getBbHeight() * 0.8, host.getZ(),
                            2, 0.3, 0.2, 0.3, 0.02);
                }
            }
        }
    }

    public static class CleanParasiteTargetGoal extends TargetGoal {
        private final AlienCreatureEntity commensal;
        @Nullable private AlienCreatureEntity parasite;

        public CleanParasiteTargetGoal(AlienCreatureEntity commensal) {
            super(commensal, false, false);
            this.commensal = commensal;
        }

        @Override
        public boolean canUse() {
            List<AlienCreatureEntity> parasites = commensal.level().getEntitiesOfClass(
                    AlienCreatureEntity.class,
                    commensal.getBoundingBox().inflate(12.0),
                    e -> e.isAlive() && e.getGenome().trophicRole() == TrophicRole.PARASITE
            );
            parasite = parasites.stream().min(Comparator.comparingDouble(commensal::distanceToSqr)).orElse(null);
            return parasite != null;
        }

        @Override
        public void start() {
            commensal.setTarget(parasite);
            super.start();
        }
    }

    // -------------------------------------------------------------------------
    // 6. ECTOPARASITE LATCH & SIPHON GOAL
    // -------------------------------------------------------------------------
    public static class ParasiteLatchGoal extends Goal {
        private final AlienCreatureEntity parasite;
        @Nullable private LivingEntity host;
        private int siphonTicks;
        private int detachCooldown;

        public ParasiteLatchGoal(AlienCreatureEntity parasite) {
            this.parasite = parasite;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (detachCooldown > 0) {
                detachCooldown--;
                return false;
            }
            if (parasite.isPassenger()) return true;
            if (parasite.getHunger() > 80.0f) return false;

            List<AlienCreatureEntity> hosts = parasite.level().getEntitiesOfClass(
                    AlienCreatureEntity.class,
                    parasite.getBoundingBox().inflate(14.0),
                    e -> e != parasite && e.isAlive()
                            && e.getGenome().trophicRole() != TrophicRole.PARASITE
                            && e.getGenome().overallScale() >= 0.85f
                            && e.getPassengers().isEmpty()
            );
            host = hosts.stream().min(Comparator.comparingDouble(parasite::distanceToSqr)).orElse(null);

            // Very hungry parasites may try to latch onto an unwary player
            if (host == null && parasite.getHunger() < 35.0f) {
                Player p = parasite.level().getNearestPlayer(parasite, 7.0);
                if (p != null && !p.isCreative() && !p.isSpectator() && p.getPassengers().isEmpty()) {
                    host = p;
                }
            }
            return host != null;
        }

        @Override
        public boolean canContinueToUse() {
            if (parasite.isPassenger()) {
                return parasite.getHunger() < 95.0f && parasite.getVehicle() != null && parasite.getVehicle().isAlive();
            }
            return host != null && host.isAlive() && parasite.distanceToSqr(host) < 256.0 && parasite.getHunger() < 85.0f;
        }

        @Override
        public void stop() {
            if (parasite.isPassenger()) {
                parasite.stopRiding();
            }
            parasite.setLatched(false);
            detachCooldown = 160;
            host = null;
        }

        @Override
        public void tick() {
            if (parasite.isPassenger() && parasite.getVehicle() instanceof LivingEntity ridden) {
                parasite.setLatched(true);
                siphonTicks++;
                // Siphon a small amount of vitality without fatally killing a healthy host!
                if (siphonTicks >= 45) {
                    siphonTicks = 0;
                    if (ridden.getHealth() > ridden.getMaxHealth() * 0.35f) {
                        ridden.hurt(parasite.damageSources().mobAttack(parasite), 1.0f);
                    }
                    // Optional Minepathy compat: ectoparasite blood-feeding can transmit pathogens!
                    MinepathyCompat.tryTransmitFromVector(parasite, ridden, 0.25f);
                    parasite.addHunger(18.0f);
                    parasite.heal(2.0f);
                    if (parasite.level() instanceof ServerLevel sl) {
                        sl.sendParticles(ParticleTypes.DAMAGE_INDICATOR,
                                ridden.getX(), ridden.getY() + ridden.getBbHeight() * 0.6, ridden.getZ(),
                                2, 0.2, 0.2, 0.2, 0.02);
                    }
                }
                return;
            }

            if (host == null) return;
            parasite.getNavigation().moveTo(host, 1.3);
            if (parasite.distanceToSqr(host) < 3.2 && host.getPassengers().isEmpty()) {
                parasite.startRiding(host, true);
                parasite.setLatched(true);
                parasite.playSound(SoundEvents.SILVERFISH_STEP, 0.8f, 1.4f);
            }
        }
    }

    // -------------------------------------------------------------------------
    // 7. DECOMPOSER NUTRIENT-CYCLING GOAL (Detritus -> Turf + New Alien Flora!)
    // -------------------------------------------------------------------------
    public static class DecomposerRecycleGoal extends Goal {
        private final AlienCreatureEntity mob;
        @Nullable private BlockPos targetDetritus;
        private int digestTicks;
        private int searchCooldown;

        public DecomposerRecycleGoal(AlienCreatureEntity mob) {
            this.mob = mob;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (searchCooldown > 0) {
                searchCooldown--;
                return false;
            }
            searchCooldown = 35 + mob.getRandom().nextInt(35);
            targetDetritus = findNearestDetritus(mob.blockPosition(), 16);
            return targetDetritus != null;
        }

        @Override
        public boolean canContinueToUse() {
            return targetDetritus != null && digestTicks < 60
                    && mob.level().getBlockState(targetDetritus).is(ModBlocks.ORGANIC_DETRITUS.get());
        }

        @Override
        public void start() {
            digestTicks = 0;
            if (targetDetritus != null) {
                mob.getNavigation().moveTo(targetDetritus.getX() + 0.5, targetDetritus.getY(), targetDetritus.getZ() + 0.5, 1.05);
            }
        }

        @Override
        public void tick() {
            if (targetDetritus == null) return;
            double distSq = mob.distanceToSqr(targetDetritus.getX() + 0.5, targetDetritus.getY() + 0.5, targetDetritus.getZ() + 0.5);
            if (distSq > 4.5) {
                if (mob.getNavigation().isDone()) {
                    mob.getNavigation().moveTo(targetDetritus.getX() + 0.5, targetDetritus.getY(), targetDetritus.getZ() + 0.5, 1.05);
                }
                return;
            }

            mob.getNavigation().stop();
            mob.getLookControl().setLookAt(targetDetritus.getX() + 0.5, targetDetritus.getY() + 0.2, targetDetritus.getZ() + 0.5);
            mob.setGrazingTicks(10);
            digestTicks++;

            if (digestTicks % 10 == 0 && mob.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.COMPOSTER,
                        targetDetritus.getX() + 0.5, targetDetritus.getY() + 0.4, targetDetritus.getZ() + 0.5,
                        5, 0.3, 0.2, 0.3, 0.02);
                mob.playSound(SoundEvents.COMPOSTER_FILL, 0.5f, 0.85f);
            }

            if (digestTicks >= 35) {
                // Convert detritus into fertile alien turf + sprout fresh alien flora!
                BlockPos below = targetDetritus.below();
                if (mob.level().getBlockState(below).is(ModBlocks.ALIEN_SOIL.get())
                        || mob.level().getBlockState(below).is(ModBlocks.ALIEN_SAND.get())) {
                    mob.level().setBlock(below, ModBlocks.ALIEN_TURF.get().defaultBlockState(), 3);
                }
                BlockState sprout = mob.getRandom().nextFloat() < 0.45f
                        ? ModBlocks.ALIEN_SPORE_BLOOM.get().defaultBlockState()
                        : ModBlocks.ALIEN_FROND.get().defaultBlockState();
                mob.level().setBlock(targetDetritus, sprout, 3);
                mob.addHunger(45.0f);
                mob.heal(4.0f);
                targetDetritus = null;
            }
        }

        @Nullable
        private BlockPos findNearestDetritus(BlockPos origin, int radius) {
            int r = Math.min(radius, 9);
            BlockPos best = null;
            double bestDist = Double.MAX_VALUE;
            for (BlockPos p : BlockPos.betweenClosed(origin.offset(-r, -2, -r), origin.offset(r, 2, r))) {
                if (mob.level().getBlockState(p).is(ModBlocks.ORGANIC_DETRITUS.get())) {
                    double d = p.distSqr(origin);
                    if (d < bestDist) {
                        bestDist = d;
                        best = p.immutable();
                        if (d <= 6.0) return best;
                    }
                }
            }
            return best;
        }
    }

    // -------------------------------------------------------------------------
    // 8. AFFECTIONATE BRUSHING GOAL (F6)
    // -------------------------------------------------------------------------
    public static class AffectionateBrushGoal extends Goal {
        private final AlienCreatureEntity mob;
        @Nullable private AlienCreatureEntity partner;
        private int brushTicks;
        private int cooldown;

        public AffectionateBrushGoal(AlienCreatureEntity mob) {
            this.mob = mob;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (cooldown > 0) {
                cooldown--;
                return false;
            }
            if (mob.isOrderedToSit() || mob.getTarget() != null) return false;
            if (mob.getRandom().nextInt(50) != 0) return false;

            List<AlienCreatureEntity> peers = mob.level().getEntitiesOfClass(
                    AlienCreatureEntity.class,
                    mob.getBoundingBox().inflate(6.0),
                    e -> e != mob && e.isAlive() && !e.isOrderedToSit() && e.getTarget() == null
                            && (e.getSpeciesIndex() == mob.getSpeciesIndex() || (mob.isTamedAlien() && e.isTamedAlien()))
            );
            partner = peers.stream().min(Comparator.comparingDouble(mob::distanceToSqr)).orElse(null);
            return partner != null;
        }

        @Override
        public boolean canContinueToUse() {
            return partner != null && partner.isAlive() && brushTicks < 60 && mob.distanceToSqr(partner) < 16.0;
        }

        @Override
        public void start() {
            brushTicks = 0;
            mob.setBehaviorState(AlienCreatureEntity.BehaviorState.BRUSHING);
            if (partner != null) {
                partner.setBehaviorState(AlienCreatureEntity.BehaviorState.BRUSHING);
                mob.getNavigation().moveTo(partner, 0.85);
            }
        }

        @Override
        public void stop() {
            mob.setBehaviorState(AlienCreatureEntity.BehaviorState.IDLE);
            if (partner != null && partner.getBehaviorState() == AlienCreatureEntity.BehaviorState.BRUSHING) {
                partner.setBehaviorState(AlienCreatureEntity.BehaviorState.IDLE);
            }
            cooldown = 140 + mob.getRandom().nextInt(100);
            partner = null;
        }

        @Override
        public void tick() {
            if (partner == null) return;
            mob.getLookControl().setLookAt(partner, 20.0f, 20.0f);
            double distSq = mob.distanceToSqr(partner);
            if (distSq > 2.5) {
                mob.getNavigation().moveTo(partner, 0.85);
            } else {
                mob.getNavigation().stop();
                brushTicks++;
                if (brushTicks % 15 == 0 && mob.level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.HEART, mob.getX(), mob.getY() + mob.getBbHeight() * 0.7, mob.getZ(),
                            2, 0.25, 0.2, 0.25, 0.02);
                    mob.heal(1.0f);
                    partner.heal(1.0f);
                }
            }
        }
    }

    // -------------------------------------------------------------------------
    // 9. PROTECTIVE CLEANING GOAL (F7)
    // -------------------------------------------------------------------------
    public static class ProtectiveCleaningGoal extends Goal {
        private final AlienCreatureEntity cleaner;
        @Nullable private AlienCreatureEntity host;
        private int cleanTicks;
        private int cooldown;

        public ProtectiveCleaningGoal(AlienCreatureEntity cleaner) {
            this.cleaner = cleaner;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (cooldown > 0) {
                cooldown--;
                return false;
            }
            if (cleaner.isOrderedToSit() || cleaner.getTarget() != null) return false;
            if (cleaner.getGenome().trophicRole() != TrophicRole.COMMENSAL && cleaner.getGenome().phylum() != AlienSpeciesGenome.Phylum.INSECT) {
                return false;
            }

            List<AlienCreatureEntity> hosts = cleaner.level().getEntitiesOfClass(
                    AlienCreatureEntity.class,
                    cleaner.getBoundingBox().inflate(14.0),
                    e -> e != cleaner && e.isAlive() && e.getSpeciesIndex() != cleaner.getSpeciesIndex()
                            && (e.getDirtyTicks() > 60 || !e.getPassengers().isEmpty() || e.getHealth() < e.getMaxHealth())
            );
            host = hosts.stream().min(Comparator.comparingDouble(cleaner::distanceToSqr)).orElse(null);
            return host != null;
        }

        @Override
        public boolean canContinueToUse() {
            return host != null && host.isAlive() && cleanTicks < 80 && cleaner.distanceToSqr(host) < 25.0;
        }

        @Override
        public void start() {
            cleanTicks = 0;
            cleaner.setBehaviorState(AlienCreatureEntity.BehaviorState.CLEANING);
            if (host != null) cleaner.getNavigation().moveTo(host, 1.1);
        }

        @Override
        public void stop() {
            cleaner.setBehaviorState(AlienCreatureEntity.BehaviorState.IDLE);
            cooldown = 180 + cleaner.getRandom().nextInt(100);
            host = null;
        }

        @Override
        public void tick() {
            if (host == null) return;
            cleaner.getLookControl().setLookAt(host, 20.0f, 20.0f);
            if (cleaner.distanceToSqr(host) > 3.0) {
                cleaner.getNavigation().moveTo(host, 1.1);
            } else {
                cleaner.getNavigation().stop();
                cleanTicks++;
                if (cleanTicks % 12 == 0 && cleaner.level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, host.getX(), host.getY() + host.getBbHeight() * 0.6, host.getZ(),
                            3, 0.3, 0.2, 0.3, 0.02);
                    host.setDirtyTicks(Math.max(0, host.getDirtyTicks() - 100));
                    host.heal(1.5f);
                    cleaner.addHunger(8.0f);

                    // Detach and clean parasites
                    for (net.minecraft.world.entity.Entity passenger : host.getPassengers()) {
                        if (passenger instanceof AlienCreatureEntity p && p.getGenome().trophicRole() == TrophicRole.PARASITE) {
                            p.stopRiding();
                            p.hurt(cleaner.damageSources().mobAttack(cleaner), 5.0f);
                        }
                    }

                    // Host protection pact: if cleaner has an attacker, host targets cleaner's attacker!
                    if (cleaner.getLastHurtByMob() != null && host.getTarget() == null) {
                        host.setTarget(cleaner.getLastHurtByMob());
                    }
                }
            }
        }
    }

    // -------------------------------------------------------------------------
    // 10. ENVIRONMENTAL BATHING GOAL (F8)
    // -------------------------------------------------------------------------
    public static class EnvironmentalBathGoal extends Goal {
        private final AlienCreatureEntity mob;
        @Nullable private BlockPos bathPos;
        private int bathTicks;
        private int searchCooldown;

        public EnvironmentalBathGoal(AlienCreatureEntity mob) {
            this.mob = mob;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (mob.isOrderedToSit() || mob.getTarget() != null) return false;
            if (searchCooldown > 0) {
                searchCooldown--;
                return false;
            }
            searchCooldown = 60 + mob.getRandom().nextInt(60);
            bathPos = findBathSpot(mob.blockPosition(), 10);
            return bathPos != null;
        }

        @Override
        public boolean canContinueToUse() {
            return bathPos != null && bathTicks < 90 && mob.distanceToSqr(bathPos.getX() + 0.5, bathPos.getY() + 0.5, bathPos.getZ() + 0.5) < 9.0;
        }

        @Override
        public void start() {
            bathTicks = 0;
            mob.setBehaviorState(AlienCreatureEntity.BehaviorState.BATHING);
            if (bathPos != null) {
                mob.getNavigation().moveTo(bathPos.getX() + 0.5, bathPos.getY(), bathPos.getZ() + 0.5, 1.0);
            }
        }

        @Override
        public void stop() {
            mob.setBehaviorState(AlienCreatureEntity.BehaviorState.IDLE);
            mob.setDirtyTicks(0);
            bathPos = null;
        }

        @Override
        public void tick() {
            if (bathPos == null) return;
            double distSq = mob.distanceToSqr(bathPos.getX() + 0.5, bathPos.getY() + 0.5, bathPos.getZ() + 0.5);
            if (distSq > 2.0) {
                mob.getNavigation().moveTo(bathPos.getX() + 0.5, bathPos.getY(), bathPos.getZ() + 0.5, 1.0);
            } else {
                mob.getNavigation().stop();
                bathTicks++;
                if (bathTicks % 10 == 0 && mob.level() instanceof ServerLevel sl) {
                    BlockState st = sl.getBlockState(bathPos);
                    if (st.is(Blocks.WATER) || mob.isInWater()) {
                        sl.sendParticles(ParticleTypes.SPLASH, mob.getX(), mob.getY() + 0.2, mob.getZ(),
                                8, 0.4, 0.2, 0.4, 0.1);
                        mob.playSound(SoundEvents.GENERIC_SWIM, 0.6f, 1.1f);
                    } else {
                        sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, st),
                                mob.getX(), mob.getY() + 0.1, mob.getZ(),
                                6, 0.3, 0.2, 0.3, 0.05);
                        mob.playSound(SoundEvents.SAND_STEP, 0.7f, 0.9f);
                    }
                    mob.heal(1.0f);
                }
            }
        }

        @Nullable
        private BlockPos findBathSpot(BlockPos origin, int radius) {
            for (BlockPos p : BlockPos.betweenClosed(origin.offset(-radius, -2, -radius), origin.offset(radius, 2, radius))) {
                BlockState st = mob.level().getBlockState(p);
                if (st.is(Blocks.WATER) || st.is(ModBlocks.ALIEN_SAND.get()) || st.is(ModBlocks.ALIEN_SOIL.get())) {
                    return p.immutable();
                }
            }
            return null;
        }
    }
}
