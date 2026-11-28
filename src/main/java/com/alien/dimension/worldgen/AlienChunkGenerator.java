package com.alien.dimension.worldgen;

import com.alien.dimension.core.AlienDimensionProfile;
import com.alien.dimension.core.AlienSpeciesGenome;
import com.alien.dimension.core.FloraSpeciesSpec;
import com.alien.dimension.core.PlanetaryPresets;
import com.alien.dimension.entity.AlienCreatureEntity;
import com.alien.dimension.registry.ModBlocks;
import com.alien.dimension.registry.ModEntities;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.blending.Blender;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Fully procedural, cohesive alien ChunkGenerator driven by an AlienDimensionProfile.
 * Generates tectonic topography, 3D overhangs/aeroliths, cave networks, mineral veins,
 * evolved alien flora colonies, and initial balanced multi-trophic fauna populations.
 */
public class AlienChunkGenerator extends ChunkGenerator {

    public static final MapCodec<AlienChunkGenerator> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            BiomeSource.CODEC.fieldOf("biome_source").forGetter(g -> g.biomeSource),
            CompoundTag.CODEC.fieldOf("profile").forGetter(g -> g.profileNbt)
    ).apply(instance, AlienChunkGenerator::new));

    public static final int MAX_GROUND_FLORA_PER_CHUNK = 28;

    private static final int MIN_Y = -64;
    private static final int GEN_DEPTH = 384;

    private final CompoundTag profileNbt;
    private final AlienDimensionProfile profile;
    private final AlienNoise continentalNoise;
    private final AlienNoise ridgeNoise;
    private final AlienNoise detailNoise;
    private final AlienNoise caveNoiseA;
    private final AlienNoise caveNoiseB;
    private final AlienNoise aerolithNoise;
    private final AlienNoise floraPatchNoise;
    private final AlienNoise floraSpeciesNoise;
    private final AlienNoise floraDitherNoise;

    public AlienChunkGenerator(BiomeSource biomeSource, CompoundTag profileNbt) {
        super(biomeSource);
        this.profileNbt = profileNbt.copy();
        this.profile = AlienDimensionProfile.fromNbt(this.profileNbt);
        long s = profile.seed();
        this.continentalNoise = new AlienNoise(s ^ 0x1111ABCDL);
        this.ridgeNoise = new AlienNoise(s ^ 0x2222EF01L);
        this.detailNoise = new AlienNoise(s ^ 0x33334567L);
        this.caveNoiseA = new AlienNoise(s ^ 0x444489ABL);
        this.caveNoiseB = new AlienNoise(s ^ 0x5555CDEFL);
        this.aerolithNoise = new AlienNoise(s ^ 0x66661357L);
        this.floraPatchNoise = new AlienNoise(s ^ 0x7777CAFEL);
        this.floraSpeciesNoise = new AlienNoise(s ^ 0x8888BEEFL);
        this.floraDitherNoise = new AlienNoise(s ^ 0x9999D00DL);
    }

    public AlienDimensionProfile getProfile() {
        return profile;
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    private PlanetaryPresets.AlienBiomeType getBiomeTypeAt(int x, int z) {
        if (biomeSource instanceof AlienBiomeSource abs && !profile.biomes().isEmpty()) {
            int idx = abs.getBiomeIndexAtBlock(x, z);
            return profile.biomes().get(Math.floorMod(idx, profile.biomes().size()));
        }
        return profile.biomes().isEmpty() ? PlanetaryPresets.AlienBiomeType.VERDANT_STEPPE : profile.biomes().get(0);
    }

    public double[] getBiomeWeightsAt(int worldX, int worldZ) {
        if (biomeSource instanceof AlienBiomeSource abs) {
            return abs.computeBiomeWeights(worldX, worldZ);
        }
        return new double[]{1.0};
    }

    public double sampleFloraPatchScore(int worldX, int worldZ) {
        return floraPatchNoise.fbm2(worldX * 0.048, worldZ * 0.048, 3) * 0.80
                + floraDitherNoise.noise2(worldX * 0.14, worldZ * 0.14) * 0.20;
    }

    public static double computePatchThreshold(double localFloraDensity) {
        return 0.18 - Math.max(0.0, Math.min(1.0, localFloraDensity)) * 0.28;
    }

    public static int computeChunkGroundFloraCap(double avgFloraDensity) {
        return Math.min(MAX_GROUND_FLORA_PER_CHUNK, Math.max(1, (int) Math.round(2.0 + Math.max(0.0, Math.min(1.0, avgFloraDensity)) * 23.0)));
    }

    public int computeSurfaceHeight(int worldX, int worldZ) {
        PlanetaryPresets.TectonicPreset tect = profile.tectonicPreset();

        double cont = continentalNoise.fbm2(worldX * 0.0032, worldZ * 0.0032, 4);
        double ridge = ridgeNoise.ridged2(worldX * 0.0068, worldZ * 0.0068, 3);
        double detail = detailNoise.fbm2(worldX * 0.025, worldZ * 0.025, 2);

        double h = profile.seaLevel() + 8.0;
        h += cont * tect.heightAmplitude;
        h += ridge * tect.heightAmplitude * tect.ridgeStrength * 0.65;
        h += detail * 5.5;

        double[] weights = getBiomeWeightsAt(worldX, worldZ);
        double blendedBias = 0.0;
        java.util.List<PlanetaryPresets.AlienBiomeType> biomes = profile.biomes();
        for (int i = 0; i < Math.min(weights.length, biomes.size()); i++) {
            blendedBias += weights[i] * biomes.get(i).elevationBias;
        }
        h += blendedBias * 18.0;

        // Stepped mesas / karst spires tectonic sculpting
        if (tect == PlanetaryPresets.TectonicPreset.SHATTERED_MESAS && h > profile.seaLevel() + 10) {
            double above = h - (profile.seaLevel() + 10);
            h = profile.seaLevel() + 10 + Math.floor(above / 9.0) * 9.0 + (above % 9.0) * 0.25;
        } else if (tect == PlanetaryPresets.TectonicPreset.KARST_SPIRES && ridge > 0.22) {
            h += (ridge - 0.22) * 58.0;
        } else if (tect == PlanetaryPresets.TectonicPreset.TIDAL_CANYONS && Math.abs(cont) < 0.09) {
            h -= (0.09 - Math.abs(cont)) * 220.0;
        } else if (tect == PlanetaryPresets.TectonicPreset.ARCHIPELAGO_ATOLLS) {
            h -= 8.0;
        }

        return Math.max(MIN_Y + 8, Math.min(220, (int) Math.round(h)));
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState randomState, StructureManager structureManager, ChunkAccess chunk) {
        ChunkPos cp = chunk.getPos();
        int baseX = cp.getMinBlockX();
        int baseZ = cp.getMinBlockZ();
        int sea = profile.seaLevel();
        PlanetaryPresets.TectonicPreset tect = profile.tectonicPreset();

        BlockState bedrock = Blocks.BEDROCK.defaultBlockState();
        BlockState deepStone = ModBlocks.ALIEN_DEEP_STONE.get().defaultBlockState();
        BlockState stone = ModBlocks.ALIEN_STONE.get().defaultBlockState();
        BlockState soil = ModBlocks.ALIEN_SOIL.get().defaultBlockState();
        BlockState turf = ModBlocks.ALIEN_TURF.get().defaultBlockState();
        BlockState sand = ModBlocks.ALIEN_SAND.get().defaultBlockState();
        BlockState water = Blocks.WATER.defaultBlockState();
        BlockState crystal = ModBlocks.ALIEN_CRYSTAL_BLOCK.get().defaultBlockState();

        Heightmap oceanFloor = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG);
        Heightmap worldSurface = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG);
        BlockPos.MutableBlockPos mpos = new BlockPos.MutableBlockPos();

        for (int lx = 0; lx < 16; lx++) {
            int wx = baseX + lx;
            for (int lz = 0; lz < 16; lz++) {
                int wz = baseZ + lz;
                int surfY = computeSurfaceHeight(wx, wz);
                PlanetaryPresets.AlienBiomeType biome = getBiomeTypeAt(wx, wz);
                boolean sandyBiome = biome == PlanetaryPresets.AlienBiomeType.SALT_FLATS
                        || biome == PlanetaryPresets.AlienBiomeType.TIDAL_CORAL_SHELF
                        || biome == PlanetaryPresets.AlienBiomeType.OCHRE_BADLANDS;

                int maxFillY = Math.max(surfY, sea);
                if (tect.hasFloatingIslands || biome == PlanetaryPresets.AlienBiomeType.FLOATING_AEROLITHS) {
                    maxFillY = Math.max(maxFillY, 152);
                }

                for (int y = MIN_Y; y <= maxFillY; y++) {
                    BlockState placed = null;

                    if (y <= MIN_Y + 2) {
                        placed = bedrock;
                    } else if (y <= surfY) {
                        // Subterranean 3D cave carving (spaghetti + chamber caves)
                        boolean carved = false;
                        if (y > MIN_Y + 8 && y < surfY - 3) {
                            double ca = caveNoiseA.noise3(wx * 0.032, y * 0.048, wz * 0.032);
                            double cb = caveNoiseB.noise3(wx * 0.032, y * 0.048, wz * 0.032);
                            if (ca * ca + cb * cb < 0.016) {
                                carved = true;
                            }
                        }

                        if (!carved) {
                            if (y == surfY) {
                                if (surfY < sea - 1 || (sandyBiome && surfY <= sea + 4)) {
                                    placed = sand;
                                } else if (biome == PlanetaryPresets.AlienBiomeType.CRYSTALLINE_ESCARPMENT && ((wx ^ wz) & 7) == 0) {
                                    placed = crystal;
                                } else if (biome == PlanetaryPresets.AlienBiomeType.OCHRE_BADLANDS) {
                                    placed = stone;
                                } else {
                                    placed = turf;
                                }
                            } else if (y >= surfY - 3) {
                                placed = (surfY < sea || sandyBiome) ? sand : soil;
                            } else if (y < 16) {
                                placed = deepStone;
                            } else {
                                placed = stone;
                            }
                        } else if (y <= sea - 18) {
                            placed = water;
                        }
                    } else if (y <= sea) {
                        placed = water;
                    } else if ((tect.hasFloatingIslands || biome == PlanetaryPresets.AlienBiomeType.FLOATING_AEROLITHS)
                            && y >= 102 && y <= 148) {
                        // Sculpted floating aerolith islands!
                        double dy = (y - 124.0) / 18.0;
                        double island = aerolithNoise.fbm3(wx * 0.018, y * 0.035, wz * 0.018, 3) - dy * dy * 0.65;
                        if (island > 0.24) {
                            double above = aerolithNoise.fbm3(wx * 0.018, (y + 1) * 0.035, wz * 0.018, 3) - (((y + 1) - 124.0) / 18.0) * (((y + 1) - 124.0) / 18.0) * 0.65;
                            placed = above <= 0.24 ? turf : (above <= 0.30 ? soil : stone);
                        }
                    }

                    if (placed != null) {
                        mpos.set(lx, y, lz);
                        chunk.setBlockState(mpos, placed, false);
                        oceanFloor.update(lx, y, lz, placed);
                        worldSurface.update(lx, y, lz, placed);
                    }
                }
            }
        }

        return CompletableFuture.completedFuture(chunk);
    }

    @Override
    public void buildSurface(WorldGenRegion level, StructureManager structureManager, RandomState random, ChunkAccess chunk) {
        // Surface strata are already cohesively painted during fillFromNoise for performance & accuracy
    }

    @Override
    public void applyCarvers(WorldGenRegion level, long seed, RandomState random, BiomeManager biomeManager, StructureManager structureManager, ChunkAccess chunk, GenerationStep.Carving step) {
        // 3D cave networks are integrated into fillFromNoise
    }

    @Override
    public void applyBiomeDecoration(WorldGenLevel level, ChunkAccess chunk, StructureManager structureManager) {
        ChunkPos cp = chunk.getPos();
        int baseX = cp.getMinBlockX();
        int baseZ = cp.getMinBlockZ();
        WorldgenRandom rand = new WorldgenRandom(RandomSource.create());
        rand.setDecorationSeed(profile.seed(), baseX, baseZ);

        int sea = profile.seaLevel();
        PlanetaryPresets.AlienBiomeType centerBiome = getBiomeTypeAt(baseX + 8, baseZ + 8);
        int centerBiomeIdx = Math.max(0, profile.biomes().indexOf(centerBiome));

        // 1. Mineral crystal & ore pockets underground so Survival exploration is rewarding
        for (int i = 0; i < 6; i++) {
            int ox = baseX + rand.nextInt(16);
            int oz = baseZ + rand.nextInt(16);
            int oy = rand.nextIntBetweenInclusive(-32, Math.max(10, sea - 4));
            BlockPos op = new BlockPos(ox, oy, oz);
            BlockState cur = level.getBlockState(op);
            if (cur.is(ModBlocks.ALIEN_STONE.get()) || cur.is(ModBlocks.ALIEN_DEEP_STONE.get())) {
                BlockState ore = switch (rand.nextInt(5)) {
                    case 0 -> ModBlocks.ALIEN_CRYSTAL_BLOCK.get().defaultBlockState();
                    case 1 -> Blocks.IRON_ORE.defaultBlockState();
                    case 2 -> Blocks.COPPER_ORE.defaultBlockState();
                    case 3 -> Blocks.COAL_ORE.defaultBlockState();
                    default -> Blocks.GOLD_ORE.defaultBlockState();
                };
                level.setBlock(op, ore, 2);
                if (rand.nextBoolean() && level.getBlockState(op.east()).is(ModBlocks.ALIEN_STONE.get())) {
                    level.setBlock(op.east(), ore, 2);
                }
            }
        }

        // 2. Evolved Alien Flora Structures (dense, multi-layered & biome-distinct!)
        int floraAttempts = Math.max(2, (int) Math.round(centerBiome.floraDensity * 8.0));
        FloraSpeciesSpec primaryFlora = profile.floraSpecies().isEmpty() ? null
                : profile.floraSpecies().get(Math.floorMod(centerBiomeIdx, profile.floraSpecies().size()));

        if (primaryFlora != null) {
            for (int i = 0; i < floraAttempts; i++) {
                int fx = baseX + 2 + rand.nextInt(12);
                int fz = baseZ + 2 + rand.nextInt(12);
                int fy = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, fx, fz);
                BlockPos pos = new BlockPos(fx, fy, fz);
                BlockState below = level.getBlockState(pos.below());

                boolean validGround = below.is(ModBlocks.ALIEN_TURF.get())
                        || below.is(ModBlocks.ALIEN_SOIL.get())
                        || (primaryFlora.archetype() == PlanetaryPresets.FloraArchetype.CRYSTAL_CORAL_FAN && below.is(ModBlocks.ALIEN_STONE.get()))
                        || (primaryFlora.archetype() == PlanetaryPresets.FloraArchetype.BULBOUS_MANGROVE && below.is(ModBlocks.ALIEN_SAND.get()));

                if (validGround && fy >= sea - 1 && level.getBlockState(pos).isAir()) {
                    AlienFloraGenerator.generateFlora(level, pos, primaryFlora, profile, rand);
                }

                // On floating-aerolith worlds, also populate the misty valley floor below islands!
                if (profile.tectonicPreset().hasFloatingIslands && fy > 100) {
                    int valleyY = computeSurfaceHeight(fx, fz) + 1;
                    BlockPos vpos = new BlockPos(fx, valleyY, fz);
                    if (valleyY > sea && level.getBlockState(vpos).isAir() && level.getBlockState(vpos.below()).is(ModBlocks.ALIEN_TURF.get())) {
                        AlienFloraGenerator.generateFlora(level, vpos, primaryFlora, profile, rand);
                    }
                }
            }
        }

        // 3. Living Interactive Carnivorous Alien Plant Hunting Groves!
        boolean lushCarnivoreBiome = centerBiome == PlanetaryPresets.AlienBiomeType.BIOLUMINESCENT_CANOPY
                || centerBiome == PlanetaryPresets.AlienBiomeType.SPORE_FEN
                || centerBiome == PlanetaryPresets.AlienBiomeType.TWILIGHT_MANGROVE
                || centerBiome == PlanetaryPresets.AlienBiomeType.MYCELIAL_HOLLOW
                || centerBiome == PlanetaryPresets.AlienBiomeType.VERDANT_STEPPE;
        int trapAttempts = lushCarnivoreBiome ? 3 : 1;
        for (int i = 0; i < trapAttempts; i++) {
            if (rand.nextFloat() < (lushCarnivoreBiome ? 0.55f : 0.22f)) {
                int tx = baseX + 2 + rand.nextInt(12);
                int tz = baseZ + 2 + rand.nextInt(12);
                int ty = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, tx, tz);
                BlockPos tp = new BlockPos(tx, ty, tz);
                BlockState below = level.getBlockState(tp.below());
                if (ty >= sea && level.getBlockState(tp).isAir()
                        && (below.is(ModBlocks.ALIEN_TURF.get()) || below.is(ModBlocks.ALIEN_SOIL.get()))) {
                    level.setBlock(tp, ModBlocks.CARNIVOROUS_TRAP.get().defaultBlockState(), 2);
                }
            }
        }

        // 4. Crystal Spire Outcrops & Ancient Megafauna Fossil Landmarks!
        if (centerBiome == PlanetaryPresets.AlienBiomeType.CRYSTALLINE_ESCARPMENT
                || profile.tectonicPreset() == PlanetaryPresets.TectonicPreset.KARST_SPIRES
                || rand.nextFloat() < 0.25f) {
            int spires = centerBiome == PlanetaryPresets.AlienBiomeType.CRYSTALLINE_ESCARPMENT ? 6 : 2;
            for (int i = 0; i < spires; i++) {
                int cx = baseX + rand.nextInt(16);
                int cz = baseZ + rand.nextInt(16);
                int cy = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, cx, cz);
                BlockPos cpos = new BlockPos(cx, cy, cz);
                if (cy >= sea && level.getBlockState(cpos).isAir() && level.getBlockState(cpos.below()).isSolid()) {
                    level.setBlock(cpos, ModBlocks.ALIEN_CRYSTAL_SPIRE.get().defaultBlockState(), 2);
                }
            }
        }

        if ((centerBiome == PlanetaryPresets.AlienBiomeType.OCHRE_BADLANDS
                || centerBiome == PlanetaryPresets.AlienBiomeType.SALT_FLATS
                || centerBiome == PlanetaryPresets.AlienBiomeType.TIDAL_CORAL_SHELF
                || rand.nextFloat() < 0.045f) && rand.nextFloat() < 0.16f) {
            int fx = baseX + 5;
            int fz = baseZ + 5;
            int fy = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, fx, fz);
            if (fy > sea) {
                AlienFloraGenerator.generateAncientFossil(level, new BlockPos(fx, fy, fz), rand);
            }
        }

        // 4.5 Procedural Structures with Thematic Loot (Xenolith Monoliths, Precursor Altars, Fossil Relic Nests)
        if (rand.nextFloat() < 0.125f) { // ~1 in 8 chunks
            int sx = baseX + 4 + rand.nextInt(8);
            int sz = baseZ + 4 + rand.nextInt(8);
            int sy = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, sx, sz);
            BlockPos spos = new BlockPos(sx, sy, sz);
            if (sy > sea && level.getBlockState(spos.below()).isSolid() && level.getBlockState(spos).isAir()) {
                AlienStructureGenerator.generateStructure(level, spos, rand);
            }
        }

        // 5. Geothermal vents in vent biomes or volcanic pockets
        if (centerBiome == PlanetaryPresets.AlienBiomeType.GEOTHERMAL_VENTS || rand.nextFloat() < 0.12f) {
            int vx = baseX + 4 + rand.nextInt(8);
            int vz = baseZ + 4 + rand.nextInt(8);
            int vy = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, vx, vz);
            BlockPos vp = new BlockPos(vx, vy, vz);
            if (vy >= sea - 2 && level.getBlockState(vp.below()).isSolid() && level.getBlockState(vp).isAir()) {
                level.setBlock(vp, ModBlocks.THERMAL_VENT.get().defaultBlockState(), 2);
                if (rand.nextBoolean()) {
                    level.setBlock(vp.above(), ModBlocks.THERMAL_VENT.get().defaultBlockState(), 2);
                }
            }
        }

        // 6. Dense Ground Ecology: Fronds, Blooms, Mycelial Pods, Reeds, Moss, Shrubs & Lum Ferns!
        double avgDensity = centerBiome.floraDensity;
        int groundCap = computeChunkGroundFloraCap(avgDensity);
        int placedGroundBlocks = 0;

        BlockState frond = ModBlocks.ALIEN_FROND.get().defaultBlockState();
        BlockState bloom = ModBlocks.ALIEN_SPORE_BLOOM.get().defaultBlockState();
        BlockState sporePod = ModBlocks.MYCELIAL_SPORE_POD.get().defaultBlockState();
        BlockState reed = ModBlocks.ALIEN_REED.get().defaultBlockState();
        BlockState detritus = ModBlocks.ORGANIC_DETRITUS.get().defaultBlockState();
        BlockState glowMoss = ModBlocks.ALIEN_GLOW_MOSS.get().defaultBlockState();
        BlockState fruitingShrub = ModBlocks.ALIEN_FRUITING_SHRUB.get().defaultBlockState();
        BlockState lumFern = ModBlocks.ALIEN_LUM_FERN.get().defaultBlockState();

        int[] cols = new int[256];
        for (int idx = 0; idx < 256; idx++) cols[idx] = idx;
        for (int idx = 255; idx > 0; idx--) {
            int swap = rand.nextInt(idx + 1);
            int tmp = cols[idx];
            cols[idx] = cols[swap];
            cols[swap] = tmp;
        }

        for (int idx = 0; idx < 256 && placedGroundBlocks < groundCap; idx++) {
            int lx = cols[idx] & 15;
            int lz = (cols[idx] >> 4) & 15;
            int gx = baseX + lx;
            int gz = baseZ + lz;
            double patchScore = sampleFloraPatchScore(gx, gz);
            if (patchScore < computePatchThreshold(centerBiome.floraDensity)) continue;

            int gy = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, gx, gz);
            BlockPos gp = new BlockPos(gx, gy, gz);
            if (!level.getBlockState(gp).isAir() || gy < sea - 1 || gy >= level.getMaxBuildHeight() - 2) continue;
            BlockState below = level.getBlockState(gp.below());

            if (below.is(ModBlocks.ALIEN_SAND.get()) && Math.abs(gy - sea) <= 2) {
                if (rand.nextFloat() < 0.65f) {
                    if (rand.nextBoolean() && placedGroundBlocks + 2 <= groundCap && level.getBlockState(gp.above()).isAir()) {
                        net.minecraft.world.level.block.DoublePlantBlock.placeAt(level, ModBlocks.ALIEN_TALL_REED.get().defaultBlockState(), gp, 2);
                        placedGroundBlocks += 2;
                    } else if (reed.canSurvive(level, gp)) {
                        level.setBlock(gp, reed, 2);
                        placedGroundBlocks++;
                    }
                }
            } else if (below.is(ModBlocks.ALIEN_TURF.get()) || below.is(ModBlocks.ALIEN_SOIL.get()) || below.is(ModBlocks.ALIEN_STONE.get())) {
                float roll = rand.nextFloat();
                BlockState targetState;
                if (roll < 0.28f) targetState = frond;
                else if (roll < 0.48f) targetState = glowMoss;
                else if (roll < 0.65f) targetState = bloom;
                else if (roll < 0.78f) targetState = lumFern;
                else if (roll < 0.88f) targetState = fruitingShrub;
                else if (roll < 0.95f) targetState = sporePod;
                else targetState = detritus;

                if (targetState.canSurvive(level, gp)) {
                    level.setBlock(gp, targetState, 2);
                    placedGroundBlocks++;
                }
            }
        }
    }

    @Override
    public void spawnOriginalMobs(WorldGenRegion level) {
        if (profile.faunaSpecies().isEmpty()) return;
        ChunkPos cp = level.getCenter();
        RandomSource rand = RandomSource.create(profile.seed() ^ (cp.toLong() * 341873128712L));

        // Spawn vibrant balanced ecological clusters so worlds teem with independent life!
        if (rand.nextFloat() > 0.64f) return;

        int sx = cp.getMinBlockX() + 4 + rand.nextInt(8);
        int sz = cp.getMinBlockZ() + 4 + rand.nextInt(8);
        int sy = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, sx, sz);
        if (sy <= profile.seaLevel()) return;

        BlockPos spawnBase = new BlockPos(sx, sy, sz);
        if (!level.getBlockState(spawnBase.below()).isSolid()) return;

        // Weighted trophic pyramid: herbivores & decomposers most abundant, commensals with herbivores, predators rarer!
        float pyramidRoll = rand.nextFloat();
        int speciesIdx;
        int packCount;
        if (pyramidRoll < 0.34f) {
            speciesIdx = 0; // Fleet Herbivore herd
            packCount = 2 + rand.nextInt(3);
        } else if (pyramidRoll < 0.54f) {
            speciesIdx = 1; // Megafauna Herbivore + Commensal escort!
            packCount = 1 + rand.nextInt(2);
        } else if (pyramidRoll < 0.68f) {
            speciesIdx = 6; // Surface Decomposer
            packCount = 2 + rand.nextInt(2);
        } else if (pyramidRoll < 0.79f) {
            speciesIdx = 2; // Meso-Predator
            packCount = 1 + rand.nextInt(2);
        } else if (pyramidRoll < 0.87f) {
            speciesIdx = 3; // Commensal Symbiont
            packCount = 2;
        } else if (pyramidRoll < 0.93f) {
            speciesIdx = 5; // Ectoparasite
            packCount = 1 + rand.nextInt(2);
        } else if (pyramidRoll < 0.97f) {
            speciesIdx = 7; // Niche Specialist (Commensal/Decomposer)
            packCount = 2;
        } else {
            speciesIdx = 4; // Solitary Apex Predator
            packCount = 1;
        }

        spawnSpeciesGroup(level, spawnBase, speciesIdx, packCount, rand);

        // Co-spawn Commensal #3 alongside Megafauna #1 to immediately exhibit living commensalism!
        if (speciesIdx == 1 && rand.nextFloat() < 0.65f) {
            spawnSpeciesGroup(level, spawnBase.offset(2, 0, 2), 3, 1 + rand.nextInt(2), rand);
        }
    }

    private void spawnSpeciesGroup(WorldGenRegion level, BlockPos center, int speciesIdx, int count, RandomSource rand) {
        AlienSpeciesGenome genome = profile.getSpecies(speciesIdx);
        if (genome == null) return;
        for (int i = 0; i < count; i++) {
            int ox = center.getX() + rand.nextIntBetweenInclusive(-3, 3);
            int oz = center.getZ() + rand.nextIntBetweenInclusive(-3, 3);
            int oy = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, ox, oz);
            if (oy <= profile.seaLevel()) continue;

            AlienCreatureEntity entity = ModEntities.ALIEN_CREATURE.get().create(level.getLevel());
            if (entity != null) {
                entity.moveTo(ox + 0.5, oy + 0.1, oz + 0.5, rand.nextFloat() * 360.0f, 0.0f);
                entity.initializeFromGenome(profile.dimensionId(), genome);
                level.addFreshEntity(entity);
            }
        }
    }

    @Override
    public int getGenDepth() { return GEN_DEPTH; }

    @Override
    public int getSeaLevel() { return profile.seaLevel(); }

    @Override
    public int getMinY() { return MIN_Y; }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState random) {
        int surf = computeSurfaceHeight(x, z);
        return type == Heightmap.Types.OCEAN_FLOOR_WG ? surf : Math.max(surf, profile.seaLevel());
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState random) {
        int surf = computeSurfaceHeight(x, z);
        int sea = profile.seaLevel();
        BlockState[] states = new BlockState[GEN_DEPTH];
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState stone = ModBlocks.ALIEN_STONE.get().defaultBlockState();
        BlockState water = Blocks.WATER.defaultBlockState();
        for (int i = 0; i < GEN_DEPTH; i++) {
            int y = MIN_Y + i;
            if (y <= surf) states[i] = stone;
            else if (y <= sea) states[i] = water;
            else states[i] = air;
        }
        return new NoiseColumn(MIN_Y, states);
    }

    @Override
    public void addDebugScreenInfo(List<String> info, RandomState random, BlockPos pos) {
        info.add("Alien World: " + profile.planetName() + " (" + profile.starClass().displayName + ")");
        info.add("Tectonics: " + profile.tectonicPreset().displayName + " | Gravity: " + String.format("%.2fG", profile.gravity()));
    }
}
