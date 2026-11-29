package com.alien.dimension.entity;

import com.alien.dimension.compat.MinepathyCompat;
import com.alien.dimension.compat.PixelGoreCompat;
import com.alien.dimension.core.AlienDimensionProfile;
import com.alien.dimension.core.AlienSpeciesGenome;
import com.alien.dimension.core.BookCipher;
import com.alien.dimension.dimension.AlienDimensionManager;
import com.alien.dimension.entity.ai.AlienEcosystemGoals;
import com.alien.dimension.registry.ModBlocks;
import com.alien.dimension.registry.ModEntities;
import com.alien.dimension.registry.ModItems;
import com.alien.dimension.item.AlienMeatItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Procedurally evolved alien fauna entity whose anatomy, size, color palette,
 * physiology, and trophic ecological AI are entirely driven by an AlienSpeciesGenome.
 */
public class AlienCreatureEntity extends PathfinderMob {

    public enum BehaviorState {
        IDLE, GRAZING, BRUSHING, CLEANING, BATHING, SLEEPING, PLAYING_TAMED, THREAT_DISPLAY, HUNTING
    }

    private static final EntityDataAccessor<String> DATA_HOME_DIM =
            SynchedEntityData.defineId(AlienCreatureEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_SPECIES_INDEX =
            SynchedEntityData.defineId(AlienCreatureEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<CompoundTag> DATA_GENOME_NBT =
            SynchedEntityData.defineId(AlienCreatureEntity.class, EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<Float> DATA_HUNGER =
            SynchedEntityData.defineId(AlienCreatureEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_GRAZING_TICKS =
            SynchedEntityData.defineId(AlienCreatureEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_LATCHED =
            SynchedEntityData.defineId(AlienCreatureEntity.class, EntityDataSerializers.BOOLEAN);

    private static final EntityDataAccessor<String> DATA_BEHAVIOR_STATE =
            SynchedEntityData.defineId(AlienCreatureEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<java.util.Optional<java.util.UUID>> DATA_ALIEN_OWNER =
            SynchedEntityData.defineId(AlienCreatureEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Boolean> DATA_ORDERED_TO_SIT =
            SynchedEntityData.defineId(AlienCreatureEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_TRUST_PROGRESS =
            SynchedEntityData.defineId(AlienCreatureEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_DIRTY_TICKS =
            SynchedEntityData.defineId(AlienCreatureEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_MASK_TYPE =
            SynchedEntityData.defineId(AlienCreatureEntity.class, EntityDataSerializers.INT);

    private static final AlienSpeciesGenome FALLBACK_GENOME =
            BookCipher.decryptCode("Genesis", "default_alien_ecosystem").faunaSpecies().get(0);

    @Nullable
    private AlienSpeciesGenome cachedGenome;
    private long cachedGenomeSeed = Long.MIN_VALUE;
    private boolean goalsConfigured = false;
    private int reproductionCooldown = 1200;

    public AlienCreatureEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.ATTACK_DAMAGE, 4.0)
                .add(Attributes.FOLLOW_RANGE, 24.0)
                .add(Attributes.SCALE, 1.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_HOME_DIM, "minecraft:overworld");
        builder.define(DATA_SPECIES_INDEX, 0);
        builder.define(DATA_GENOME_NBT, FALLBACK_GENOME.toNbt());
        builder.define(DATA_HUNGER, 65.0f);
        builder.define(DATA_GRAZING_TICKS, 0);
        builder.define(DATA_LATCHED, false);
        builder.define(DATA_BEHAVIOR_STATE, BehaviorState.IDLE.name());
        builder.define(DATA_ALIEN_OWNER, java.util.Optional.empty());
        builder.define(DATA_ORDERED_TO_SIT, false);
        builder.define(DATA_TRUST_PROGRESS, 0);
        builder.define(DATA_DIRTY_TICKS, 0);
        builder.define(DATA_MASK_TYPE, 0);
    }

    @Override
    protected void registerGoals() {
        // Base survival & locomotion goals; trophic niche goals are attached once genome is known
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(4, new AlienEcosystemGoals.AffectionateBrushGoal(this));
        this.goalSelector.addGoal(4, new AlienEcosystemGoals.ProtectiveCleaningGoal(this));
        this.goalSelector.addGoal(6, new AlienEcosystemGoals.EnvironmentalBathGoal(this));
        this.goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.85));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 7.0f));
        this.goalSelector.addGoal(9, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    public void initializeFromGenome(ResourceLocation homeDim, AlienSpeciesGenome genome) {
        this.entityData.set(DATA_HOME_DIM, homeDim.toString());
        this.entityData.set(DATA_SPECIES_INDEX, genome.speciesIndex());
        this.entityData.set(DATA_GENOME_NBT, genome.toNbt());
        this.cachedGenome = genome;
        this.cachedGenomeSeed = genome.genomeSeed();
        applyGenomePhysiology(genome);
        configureTrophicGoals(genome);
        // Primate tribal culture: assign sacred mask based on genome seed and role
        if (genome.phylum() == AlienSpeciesGenome.Phylum.MAMMAL
                && com.alien.dimension.client.entity.AlienHeadArchetypes.selectArchetype(genome) == com.alien.dimension.client.entity.AlienHeadArchetypes.HeadArchetype.MAMMAL_APE_PRIMATE) {
            int maskId = 1 + (int) (Math.abs(genome.genomeSeed() ^ 0x5EED) % 4);
            setMaskType(maskId);
        }
        // Optional compat: assign species-authentic alien blood/flesh/bone/organ colors in PixelGore
        PixelGoreCompat.applyAlienBiochemistryColors(this, genome);
        // Optional compat: ectoparasites carry dimension pathogens in Minepathy
        if (genome.trophicRole() == AlienSpeciesGenome.TrophicRole.PARASITE) {
            MinepathyCompat.seedParasiteVector(this);
        }
    }

    private void applyGenomePhysiology(AlienSpeciesGenome g) {
        AttributeInstance hp = getAttribute(Attributes.MAX_HEALTH);
        if (hp != null) {
            hp.setBaseValue(g.maxHealth());
            this.setHealth(g.maxHealth());
        }
        AttributeInstance spd = getAttribute(Attributes.MOVEMENT_SPEED);
        if (spd != null) spd.setBaseValue(g.moveSpeed());

        AttributeInstance dmg = getAttribute(Attributes.ATTACK_DAMAGE);
        if (dmg != null) dmg.setBaseValue(g.attackDamage());

        AttributeInstance scale = getAttribute(Attributes.SCALE);
        if (scale != null) scale.setBaseValue(g.overallScale());

        this.refreshDimensions();
    }

    private void configureTrophicGoals(AlienSpeciesGenome g) {
        if (goalsConfigured || level().isClientSide()) return;
        goalsConfigured = true;

        switch (g.trophicRole()) {
            case HERBIVORE -> {
                this.goalSelector.addGoal(1, new AlienEcosystemGoals.FleePredatorGoal(this, 14.0, 1.35));
                this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1, false)); // Defends itself if provoked!
                this.goalSelector.addGoal(3, new AlienEcosystemGoals.GrazeAlienFloraGoal(this));
                this.goalSelector.addGoal(5, new AlienEcosystemGoals.HerdFollowGoal(this));
            }
            case MESOPREDATOR, APEX_PREDATOR -> {
                this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.25, true));
                this.targetSelector.addGoal(2, new AlienEcosystemGoals.TrophicHuntTargetGoal(this));
                if (g.trophicRole() == AlienSpeciesGenome.TrophicRole.MESOPREDATOR) {
                    this.goalSelector.addGoal(1, new AlienEcosystemGoals.FleePredatorGoal(this, 12.0, 1.3));
                }
            }
            case COMMENSAL -> {
                this.goalSelector.addGoal(1, new AlienEcosystemGoals.FleePredatorGoal(this, 10.0, 1.35));
                this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.25, false));
                this.goalSelector.addGoal(3, new AlienEcosystemGoals.CommensalSymbiosisGoal(this));
                this.targetSelector.addGoal(2, new AlienEcosystemGoals.CleanParasiteTargetGoal(this));
            }
            case PARASITE -> {
                this.goalSelector.addGoal(1, new AlienEcosystemGoals.ParasiteLatchGoal(this));
            }
            case DECOMPOSER -> {
                this.goalSelector.addGoal(1, new AlienEcosystemGoals.FleePredatorGoal(this, 9.0, 1.15));
                this.goalSelector.addGoal(2, new AlienEcosystemGoals.DecomposerRecycleGoal(this));
            }
        }
    }

    public AlienSpeciesGenome getGenome() {
        CompoundTag tag = this.entityData.get(DATA_GENOME_NBT);
        if (tag.contains("seed")) {
            long s = tag.getLong("seed");
            if (cachedGenome == null || cachedGenomeSeed != s) {
                cachedGenome = AlienSpeciesGenome.fromNbt(tag);
                cachedGenomeSeed = s;
            }
            return cachedGenome;
        }
        return FALLBACK_GENOME;
    }

    /** True for the dedicated Rain World-inspired Scavenger species. */
    public boolean isScavengerApe() {
        return "Scavenger Ape".equals(getGenome().commonName());
    }

    public BehaviorState getBehaviorState() {
        try {
            return BehaviorState.valueOf(this.entityData.get(DATA_BEHAVIOR_STATE));
        } catch (Exception e) {
            return BehaviorState.IDLE;
        }
    }

    public void setBehaviorState(BehaviorState state) {
        this.entityData.set(DATA_BEHAVIOR_STATE, state.name());
    }

    public boolean isTamedAlien() {
        return this.entityData.get(DATA_ALIEN_OWNER).isPresent();
    }

    @Nullable
    public java.util.UUID getAlienOwnerUuid() {
        return this.entityData.get(DATA_ALIEN_OWNER).orElse(null);
    }

    public void setAlienOwnerUuid(@Nullable java.util.UUID uuid) {
        this.entityData.set(DATA_ALIEN_OWNER, java.util.Optional.ofNullable(uuid));
    }

    public boolean isOrderedToSit() {
        return this.entityData.get(DATA_ORDERED_TO_SIT);
    }

    public void setOrderedToSit(boolean sit) {
        this.entityData.set(DATA_ORDERED_TO_SIT, sit);
    }

    public int getTrustProgress() {
        return this.entityData.get(DATA_TRUST_PROGRESS);
    }

    public void setTrustProgress(int progress) {
        this.entityData.set(DATA_TRUST_PROGRESS, Math.max(0, Math.min(100, progress)));
    }

    public int getDirtyTicks() {
        return this.entityData.get(DATA_DIRTY_TICKS);
    }

    public void setDirtyTicks(int ticks) {
        this.entityData.set(DATA_DIRTY_TICKS, Math.max(0, ticks));
    }

    @Override
    public net.minecraft.world.InteractionResult mobInteract(Player player, net.minecraft.world.InteractionHand hand) {
        net.minecraft.world.item.ItemStack held = player.getItemInHand(hand);
        AlienSpeciesGenome g = getGenome();

        // Cultural Primate Mask Bartering:
        // A masked primate examines offered native alien products (bulbs, crystals, cooked/raw steaks, tonics)
        // and happily trades its sacred cultural mask or tribal artifacts in exchange!
        if (getMaskType() > 0 && isNativeBarterOffering(held)) {
            if (!level().isClientSide()) {
                if (!player.isCreative()) {
                    held.shrink(1);
                }
                int oldMask = getMaskType();
                setMaskType(0); // Primate hands over its mask
                net.minecraft.world.item.Item maskItem = getMaskItemForType(oldMask);
                if (maskItem != null) {
                    this.spawnAtLocation(new net.minecraft.world.item.ItemStack(maskItem, 1));
                }
                // Reward player with gratitude particles and celebratory chime sound
                if (level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + getBbHeight(), getZ(), 8, 0.4, 0.3, 0.4, 0.05);
                    sl.sendParticles(ParticleTypes.NOTE, getX(), getY() + getBbHeight() + 0.3, getZ(), 5, 0.3, 0.2, 0.3, 0.0);
                }
                playSound(SoundEvents.VILLAGER_YES, 1.0f, 0.9f);
                setTrustProgress(Math.min(100, getTrustProgress() + 40));
            }
            return net.minecraft.world.InteractionResult.sidedSuccess(level().isClientSide());
        }

        if (isTamedAlien()) {
            if (player.getUUID().equals(getAlienOwnerUuid())) {
                if (player.isShiftKeyDown() || held.isEmpty()) {
                    boolean nextSit = !isOrderedToSit();
                    setOrderedToSit(nextSit);
                    if (nextSit) {
                        getNavigation().stop();
                        setBehaviorState(BehaviorState.IDLE);
                    }
                    if (level() instanceof ServerLevel sl) {
                        sl.sendParticles(ParticleTypes.NOTE, getX(), getY() + getBbHeight(), getZ(), 3, 0.2, 0.2, 0.2, 0.0);
                    }
                    return net.minecraft.world.InteractionResult.sidedSuccess(level().isClientSide());
                }
            }
        } else {
            AlienSpeciesGenome.TamingMethod method = g.tamingMethod();
            if (method == AlienSpeciesGenome.TamingMethod.NONE_UNTAMEABLE) {
                setBehaviorState(BehaviorState.THREAT_DISPLAY);
                playSound(getAmbientSound(), 1.2f, getVoicePitch() * 0.8f);
                return net.minecraft.world.InteractionResult.sidedSuccess(level().isClientSide());
            }

            boolean canTame = false;
            switch (method) {
                case FOOD_OFFERING -> {
                    if (held.is(net.minecraft.world.item.Items.APPLE) || held.is(net.minecraft.world.item.Items.SWEET_BERRIES)
                            || held.is(ModBlocks.ALIEN_BULB.get().asItem()) || held.is(ModBlocks.ALIEN_FRUITING_SHRUB.get().asItem())) {
                        canTame = true;
                    }
                }
                case GROOMING_BRUSH -> {
                    if (held.is(net.minecraft.world.item.Items.BRUSH)) {
                        canTame = true;
                    }
                }
                case PLAY_OR_MUSIC -> {
                    if (held.is(net.minecraft.world.item.Items.GOAT_HORN) || held.is(net.minecraft.world.item.Items.BELL)
                            || held.is(net.minecraft.world.item.Items.JUKEBOX) || held.is(net.minecraft.world.item.Items.NOTE_BLOCK)) {
                        canTame = true;
                    }
                }
                case BATH_TRUST -> {
                    if (getBehaviorState() == BehaviorState.BATHING || held.is(net.minecraft.world.item.Items.WATER_BUCKET)) {
                        canTame = true;
                    }
                }
                case RESCUE_HEAL -> {
                    if (getHealth() < getMaxHealth() && (held.is(net.minecraft.world.item.Items.GOLDEN_APPLE) || held.is(ModItems.XENO_TONIC.get()))) {
                        canTame = true;
                    }
                }
            }

            if (canTame) {
                if (!player.isCreative() && method != AlienSpeciesGenome.TamingMethod.GROOMING_BRUSH) {
                    held.shrink(1);
                }
                int cur = getTrustProgress() + 35;
                setTrustProgress(cur);
                if (cur >= 100) {
                    setAlienOwnerUuid(player.getUUID());
                    setBehaviorState(BehaviorState.PLAYING_TAMED);
                    if (level() instanceof ServerLevel sl) {
                        sl.sendParticles(ParticleTypes.HEART, getX(), getY() + getBbHeight(), getZ(), 7, 0.4, 0.3, 0.4, 0.05);
                    }
                } else if (level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + getBbHeight(), getZ(), 4, 0.3, 0.2, 0.3, 0.02);
                }
                return net.minecraft.world.InteractionResult.sidedSuccess(level().isClientSide());
            }
        }

        return super.mobInteract(player, hand);
    }

    public int getMaskType() { return this.entityData.get(DATA_MASK_TYPE); }
    public void setMaskType(int mask) { this.entityData.set(DATA_MASK_TYPE, Math.max(0, Math.min(4, mask))); }

    private static boolean isNativeBarterOffering(net.minecraft.world.item.ItemStack stack) {
        if (stack.isEmpty()) return false;
        return stack.is(ModBlocks.ALIEN_BULB.get().asItem())
                || stack.is(ModBlocks.ALIEN_CRYSTAL_BLOCK.get().asItem())
                || stack.is(ModBlocks.ALIEN_CRYSTAL_SPIRE.get().asItem())
                || stack.is(ModItems.COOKED_ALIEN_STEAK.get())
                || stack.is(ModItems.RAW_ALIEN_STEAK.get())
                || stack.is(ModItems.COOKED_ALIEN_HAUNCH.get())
                || stack.is(ModItems.XENO_TONIC.get())
                || stack.is(ModItems.ALIEN_CHITIN_PLATE.get());
    }

    @Nullable
    public static net.minecraft.world.item.Item getMaskItemForType(int type) {
        return switch (type) {
            case 1 -> ModItems.PRIMATE_MASK_SHAMAN.get();
            case 2 -> ModItems.PRIMATE_MASK_WARRIOR.get();
            case 3 -> ModItems.PRIMATE_MASK_ELDER.get();
            case 4 -> ModItems.PRIMATE_MASK_FORAGER.get();
            default -> null;
        };
    }

    public String getHomeDimensionId() { return this.entityData.get(DATA_HOME_DIM); }
    public int getSpeciesIndex() { return this.entityData.get(DATA_SPECIES_INDEX); }
    public float getHunger() { return this.entityData.get(DATA_HUNGER); }
    public void setHunger(float h) { this.entityData.set(DATA_HUNGER, Math.max(0.0f, Math.min(100.0f, h))); }
    public void addHunger(float delta) { setHunger(getHunger() + delta); }

    public int getGrazingTicks() { return this.entityData.get(DATA_GRAZING_TICKS); }
    public void setGrazingTicks(int ticks) { this.entityData.set(DATA_GRAZING_TICKS, ticks); }

    public boolean isLatched() { return this.entityData.get(DATA_LATCHED); }
    public void setLatched(boolean latched) { this.entityData.set(DATA_LATCHED, latched); }

    @Override
    public Component getName() {
        if (hasCustomName()) return super.getName();
        return Component.literal(getGenome().commonName());
    }

    @Override
    public void tick() {
        super.tick();
        AlienSpeciesGenome g = getGenome();

        if (!level().isClientSide()) {
            if (!goalsConfigured) {
                configureTrophicGoals(g);
            }

            // Gradual metabolic hunger drain
            if ((tickCount & 39) == 0) {
                addHunger(-0.65f);
            }
            if (getGrazingTicks() > 0) {
                setGrazingTicks(getGrazingTicks() - 1);
            }
            if (reproductionCooldown > 0) {
                reproductionCooldown--;
            }

            // Self-sustaining ecological reproduction when well-fed and below carrying capacity!
            if (reproductionCooldown <= 0 && getHunger() >= 90.0f && getHealth() >= getMaxHealth() * 0.8f
                    && level() instanceof ServerLevel serverLevel) {
                tryNaturalReproduction(serverLevel, g);
            }
        }

        // Gliding anatomy softens descent gracefully!
        if (g.canGlide() && !this.onGround() && this.getDeltaMovement().y < -0.15) {
            Vec3 dm = this.getDeltaMovement();
            this.setDeltaMovement(dm.x, Math.max(dm.y * 0.72, -0.15), dm.z);
            this.resetFallDistance();
        }
    }

    private void tryNaturalReproduction(ServerLevel serverLevel, AlienSpeciesGenome g) {
        reproductionCooldown = 2400; // Check every 2 minutes
        int cap = switch (g.trophicRole()) {
            case HERBIVORE -> 6;
            case DECOMPOSER -> 5;
            case COMMENSAL -> 4;
            case MESOPREDATOR -> 3;
            case PARASITE -> 3;
            case APEX_PREDATOR -> 2;
        };
        List<AlienCreatureEntity> sameSpecies = serverLevel.getEntitiesOfClass(
                AlienCreatureEntity.class,
                this.getBoundingBox().inflate(32.0),
                e -> e.getSpeciesIndex() == g.speciesIndex()
        );
        if (sameSpecies.size() >= cap) return;

        AlienCreatureEntity offspring = ModEntities.ALIEN_CREATURE.get().create(serverLevel);
        if (offspring != null) {
            offspring.moveTo(getX() + (random.nextDouble() - 0.5) * 1.5, getY(), getZ() + (random.nextDouble() - 0.5) * 1.5, random.nextFloat() * 360f, 0f);
            offspring.initializeFromGenome(ResourceLocation.parse(getHomeDimensionId()), g);
            offspring.setHunger(55.0f);
            serverLevel.addFreshEntity(offspring);
            this.addHunger(-45.0f);
            serverLevel.sendParticles(ParticleTypes.HEART, getX(), getY() + getBbHeight(), getZ(), 4, 0.3, 0.3, 0.3, 0.02);
        }
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource damageSource, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, damageSource, recentlyHit);
        AlienSpeciesGenome g = getGenome();

        // 1. Procedural Meat Cut drop based on Phylum, Size, and Demeanor
        AlienMeatItem.CutType cut = switch (g.phylum()) {
            case AQUATIC -> AlienMeatItem.CutType.FILET;
            case INSECT -> AlienMeatItem.CutType.MORSEL;
            case BIRD -> AlienMeatItem.CutType.CHOP;
            case REPTILE -> AlienMeatItem.CutType.STEAK;
            case MAMMAL, AMPHIBIAN -> g.overallScale() > 1.4f ? AlienMeatItem.CutType.HAUNCH : AlienMeatItem.CutType.STEAK;
        };

        net.minecraft.world.item.Item rawItem = switch (cut) {
            case MORSEL -> ModItems.RAW_ALIEN_MORSEL.get();
            case FILET -> ModItems.RAW_ALIEN_FILET.get();
            case CHOP -> ModItems.RAW_ALIEN_CHOP.get();
            case STEAK -> ModItems.RAW_ALIEN_STEAK.get();
            case HAUNCH -> ModItems.RAW_ALIEN_HAUNCH.get();
        };

        net.minecraft.world.item.Item cookedItem = switch (cut) {
            case MORSEL -> ModItems.COOKED_ALIEN_MORSEL.get();
            case FILET -> ModItems.COOKED_ALIEN_FILET.get();
            case CHOP -> ModItems.COOKED_ALIEN_CHOP.get();
            case STEAK -> ModItems.COOKED_ALIEN_STEAK.get();
            case HAUNCH -> ModItems.COOKED_ALIEN_HAUNCH.get();
        };

        net.minecraft.world.item.Item meatToDrop = (this.isOnFire() || damageSource.is(net.minecraft.tags.DamageTypeTags.IS_FIRE)) ? cookedItem : rawItem;
        int count = Math.max(1, (int) Math.round(g.overallScale() * (1 + random.nextInt(2))));
        this.spawnAtLocation(new net.minecraft.world.item.ItemStack(meatToDrop, count));

        // 2. Chitin Plate drop for insects / armored creatures
        if (g.phylum() == AlienSpeciesGenome.Phylum.INSECT || g.materialPattern() == AlienSpeciesGenome.MaterialPattern.CHITIN) {
            this.spawnAtLocation(new net.minecraft.world.item.ItemStack(ModItems.ALIEN_CHITIN_PLATE.get(), 1 + random.nextInt(2)));
        }

        // 3. Cultural Primate Mask drop
        if (getMaskType() > 0) {
            net.minecraft.world.item.Item maskItem = getMaskItemForType(getMaskType());
            if (maskItem != null) {
                this.spawnAtLocation(new net.minecraft.world.item.ItemStack(maskItem, 1));
            }
        }

        // 4. Ultra-rare Kaiju Heart Core
        if (g.isKaiju()) {
            this.spawnAtLocation(new net.minecraft.world.item.ItemStack(ModItems.KAIJU_HEART_CORE.get(), 1));
        }
    }

    @Override
    public boolean killedEntity(ServerLevel level, LivingEntity victim) {
        AlienSpeciesGenome g = getGenome();
        if (g.isPredator()) {
            // Predator feeds on its kill and leaves organic detritus for decomposers!
            this.setHunger(100.0f);
            this.heal(this.getMaxHealth() * 0.35f);
            spawnDetritusAt(level, victim.blockPosition());
        } else if (g.trophicRole() == AlienSpeciesGenome.TrophicRole.COMMENSAL
                && victim instanceof AlienCreatureEntity prey
                && prey.getGenome().trophicRole() == AlienSpeciesGenome.TrophicRole.PARASITE) {
            // Commensal ate a parasite!
            this.setHunger(100.0f);
            this.heal(4.0f);
        }
        return super.killedEntity(level, victim);
    }

    @Override
    public net.minecraft.world.item.ItemStack getPickResult() {
        net.minecraft.world.item.ItemStack egg = new net.minecraft.world.item.ItemStack(ModItems.ALIEN_SPAWN_EGG.get());
        ResourceLocation dimId = ResourceLocation.parse(getHomeDimensionId());
        String planetName = getGenome().commonName();
        com.alien.dimension.item.AlienNbtHelper.tagSpawnEgg(egg, dimId, planetName, getGenome());
        return egg;
    }

    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide() && level() instanceof ServerLevel sl) {
            // Any dead alien organism returns organic detritus to the soil for decomposers!
            if (getGenome().trophicRole() != AlienSpeciesGenome.TrophicRole.PARASITE) {
                spawnDetritusAt(sl, this.blockPosition());
            }
        }
        super.die(source);
    }

    private static void spawnDetritusAt(ServerLevel level, BlockPos pos) {
        // Scan down up to 4 blocks in case killing knockback launched the prey briefly airborne
        for (int dy = 0; dy <= 4; dy++) {
            BlockPos p = pos.below(dy);
            if (level.getBlockState(p).isAir() && level.getBlockState(p.below()).isSolid()) {
                level.setBlock(p, ModBlocks.ORGANIC_DETRITUS.get().defaultBlockState(), 3);
                return;
            }
        }
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        // Keep ecosystem creatures persistent within 128 blocks; gentle cleanup only far away
        return distanceToClosestPlayer > 144.0 * 144.0 && !hasCustomName();
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return switch (getGenome().trophicRole()) {
            case APEX_PREDATOR -> SoundEvents.RAVAGER_AMBIENT;
            case MESOPREDATOR -> SoundEvents.FOX_AMBIENT;
            case COMMENSAL -> SoundEvents.PARROT_AMBIENT;
            case PARASITE -> SoundEvents.SILVERFISH_AMBIENT;
            case DECOMPOSER -> SoundEvents.BEE_LOOP;
            default -> SoundEvents.SNIFFER_IDLE;
        };
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SNIFFER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SNIFFER_DEATH;
    }

    @Override
    public float getVoicePitch() {
        // Smaller organisms chirp higher; megafauna rumble deeper!
        return Math.max(0.45f, Math.min(1.85f, 1.35f / Math.max(0.45f, getGenome().overallScale())));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("HomeDim", getHomeDimensionId());
        tag.putInt("SpeciesIdx", getSpeciesIndex());
        tag.put("Genome", this.entityData.get(DATA_GENOME_NBT));
        tag.putFloat("Hunger", getHunger());
        tag.putInt("ReproCd", reproductionCooldown);
        tag.putString("BehaviorState", getBehaviorState().name());
        if (isTamedAlien()) tag.putUUID("AlienOwner", getAlienOwnerUuid());
        tag.putBoolean("OrderedToSit", isOrderedToSit());
        tag.putInt("TrustProgress", getTrustProgress());
        tag.putInt("DirtyTicks", getDirtyTicks());
        tag.putInt("MaskType", getMaskType());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("HomeDim")) this.entityData.set(DATA_HOME_DIM, tag.getString("HomeDim"));
        if (tag.contains("SpeciesIdx")) this.entityData.set(DATA_SPECIES_INDEX, tag.getInt("SpeciesIdx"));
        if (tag.contains("Genome")) {
            CompoundTag gTag = tag.getCompound("Genome");
            this.entityData.set(DATA_GENOME_NBT, gTag);
            AlienSpeciesGenome g = AlienSpeciesGenome.fromNbt(gTag);
            this.cachedGenome = g;
            this.cachedGenomeSeed = g.genomeSeed();
            applyGenomePhysiology(g);
            configureTrophicGoals(g);
        } else if (level() instanceof ServerLevel sl) {
            AlienDimensionProfile prof = AlienDimensionManager.getProfile(sl);
            if (prof != null) {
                AlienSpeciesGenome g = prof.getSpecies(getSpeciesIndex());
                if (g != null) initializeFromGenome(prof.dimensionId(), g);
            }
        }
        if (tag.contains("Hunger")) setHunger(tag.getFloat("Hunger"));
        if (tag.contains("ReproCd")) reproductionCooldown = tag.getInt("ReproCd");
        if (tag.contains("BehaviorState")) {
            try {
                setBehaviorState(BehaviorState.valueOf(tag.getString("BehaviorState")));
            } catch (Exception ignored) {}
        }
        if (tag.hasUUID("AlienOwner")) setAlienOwnerUuid(tag.getUUID("AlienOwner"));
        if (tag.contains("OrderedToSit")) setOrderedToSit(tag.getBoolean("OrderedToSit"));
        if (tag.contains("TrustProgress")) setTrustProgress(tag.getInt("TrustProgress"));
        if (tag.contains("DirtyTicks")) setDirtyTicks(tag.getInt("DirtyTicks"));
        if (tag.contains("MaskType")) setMaskType(tag.getInt("MaskType"));
    }
}
