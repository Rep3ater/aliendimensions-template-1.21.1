package com.alien.dimension.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

import java.util.List;
import java.util.stream.Stream;

/**
 * Cohesive climate-driven BiomeSource that distributes a planet's 3-5 compatible
 * alien biomes using domain-warped temperature and moisture fields.
 */
public class AlienBiomeSource extends BiomeSource {

    public static final MapCodec<AlienBiomeSource> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Biome.CODEC.listOf().fieldOf("biomes").forGetter(s -> s.biomeList),
            Codec.LONG.fieldOf("seed").forGetter(s -> s.seed)
    ).apply(instance, AlienBiomeSource::new));

    private final List<Holder<Biome>> biomeList;
    private final long seed;
    private final AlienNoise climateNoiseA;
    private final AlienNoise climateNoiseB;
    private final AlienNoise warpNoise;

    public AlienBiomeSource(List<Holder<Biome>> biomeList, long seed) {
        this.biomeList = List.copyOf(biomeList);
        this.seed = seed;
        this.climateNoiseA = new AlienNoise(seed ^ 0x31A9F217L);
        this.climateNoiseB = new AlienNoise(seed ^ 0x77BC109DL);
        this.warpNoise = new AlienNoise(seed ^ 0x55E21A3FL);
    }

    @Override
    protected MapCodec<? extends BiomeSource> codec() {
        return CODEC;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return biomeList.stream();
    }

    public static final double TRANSITION_HALF_WIDTH = 0.14;

    public double[] sampleClimate(int blockX, int blockZ) {
        double scale = 0.0022;
        double wx = blockX * scale + warpNoise.fbm2(blockX * 0.004, blockZ * 0.004, 2) * 0.65;
        double wz = blockZ * scale + warpNoise.fbm2(blockX * 0.004 + 19.3, blockZ * 0.004 - 11.7, 2) * 0.65;
        double temp = climateNoiseA.fbm2(wx, wz, 3);
        double moist = climateNoiseB.fbm2(wx + 47.1, wz - 31.4, 3);
        return new double[]{temp, moist};
    }

    public double[] computeBiomeWeights(int blockX, int blockZ) {
        int n = biomeList.size();
        double[] weights = new double[Math.max(1, n)];
        if (n <= 1) {
            weights[0] = 1.0;
            return weights;
        }
        double[] climate = sampleClimate(blockX, blockZ);
        double tx = smoothstep(-TRANSITION_HALF_WIDTH, TRANSITION_HALF_WIDTH, climate[0]);
        double mz = smoothstep(-TRANSITION_HALF_WIDTH, TRANSITION_HALF_WIDTH, climate[1]);
        double[] quad = {
            (1.0 - tx) * (1.0 - mz), // idx 0: cool-dry
            tx * (1.0 - mz),         // idx 1: warm-dry
            (1.0 - tx) * mz,         // idx 2: cool-moist
            tx * mz                  // idx 3: warm-moist
        };
        for (int q = 0; q < 4; q++) {
            weights[Math.floorMod(q, n)] += quad[q];
        }
        return weights;
    }

    private static double smoothstep(double edge0, double edge1, double x) {
        double t = Math.max(0.0, Math.min(1.0, (x - edge0) / (edge1 - edge0)));
        return t * t * (3.0 - 2.0 * t);
    }

    public int getBiomeIndexAtBlock(int blockX, int blockZ) {
        if (biomeList.size() <= 1) return 0;
        double[] climate = sampleClimate(blockX, blockZ);
        int idx = (climate[0] > 0 ? 1 : 0) + (climate[1] > 0 ? 2 : 0);
        return Math.floorMod(idx, biomeList.size());
    }

    @Override
    public Holder<Biome> getNoiseBiome(int quartX, int quartY, int quartZ, Climate.Sampler sampler) {
        int idx = getBiomeIndexAtBlock(quartX << 2, quartZ << 2);
        return biomeList.get(idx);
    }
}
