package com.alien.dimension.entity;

import com.alien.dimension.core.AlienDimensionProfile;
import com.alien.dimension.core.AlienSpeciesGenome;
import com.alien.dimension.dimension.AlienDimensionManager;
import com.alien.dimension.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.List;

/**
 * Maintains natural ecological density across loaded areas of alien dimensions,
 * gently repopulating underrepresented trophic niches while respecting carrying capacity.
 */
public final class AlienEcosystemSpawner {

    @SubscribeEvent
    public void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        if ((level.getGameTime() % 160L) != 0L) return;

        AlienDimensionProfile profile = AlienDimensionManager.getProfile(level);
        if (profile == null || profile.faunaSpecies().isEmpty()) return;

        List<ServerPlayer> players = level.players();
        if (players.isEmpty()) return;

        RandomSource rand = level.getRandom();
        ServerPlayer anchor = players.get(rand.nextInt(players.size()));
        AABB area = anchor.getBoundingBox().inflate(56.0);
        List<AlienCreatureEntity> nearby = level.getEntitiesOfClass(AlienCreatureEntity.class, area);
        if (nearby.size() >= 26) return;

        // Pick a balanced trophic role biased toward herbivores/decomposers/commensals
        float r = rand.nextFloat();
        int speciesIdx = r < 0.30f ? 0
                : r < 0.48f ? 1
                : r < 0.62f ? 6
                : r < 0.74f ? 3
                : r < 0.84f ? 2
                : r < 0.91f ? 5
                : r < 0.96f ? 7
                : 4;
        AlienSpeciesGenome genome = profile.getSpecies(speciesIdx);
        if (genome == null) return;

        // Find a natural spot 24..44 blocks from the player
        double angle = rand.nextDouble() * Math.PI * 2.0;
        double dist = 24.0 + rand.nextDouble() * 20.0;
        int sx = (int) Math.floor(anchor.getX() + Math.cos(angle) * dist);
        int sz = (int) Math.floor(anchor.getZ() + Math.sin(angle) * dist);
        if (!level.hasChunkAt(new BlockPos(sx, 64, sz))) return;

        int sy = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, sx, sz);
        BlockPos pos = new BlockPos(sx, sy, sz);
        if (sy <= profile.seaLevel() || !level.getBlockState(pos.below()).isSolid()) return;

        AlienCreatureEntity creature = ModEntities.ALIEN_CREATURE.get().create(level);
        if (creature != null) {
            creature.moveTo(sx + 0.5, sy + 0.1, sz + 0.5, rand.nextFloat() * 360f, 0f);
            creature.initializeFromGenome(profile.dimensionId(), genome);
            level.addFreshEntity(creature);
        }
    }
}
