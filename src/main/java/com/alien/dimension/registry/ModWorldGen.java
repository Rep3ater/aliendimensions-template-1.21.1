package com.alien.dimension.registry;

import com.alien.dimension.Aliendimensions;
import com.alien.dimension.worldgen.AlienBiomeSource;
import com.alien.dimension.worldgen.AlienChunkGenerator;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModWorldGen {
    public static final DeferredRegister<MapCodec<? extends ChunkGenerator>> CHUNK_GENERATORS =
            DeferredRegister.create(Registries.CHUNK_GENERATOR, Aliendimensions.MODID);
    public static final DeferredRegister<MapCodec<? extends BiomeSource>> BIOME_SOURCES =
            DeferredRegister.create(Registries.BIOME_SOURCE, Aliendimensions.MODID);

    public static final DeferredHolder<MapCodec<? extends ChunkGenerator>, MapCodec<AlienChunkGenerator>> ALIEN_CHUNK_GENERATOR =
            CHUNK_GENERATORS.register("alien_chunk_generator", () -> AlienChunkGenerator.CODEC);

    public static final DeferredHolder<MapCodec<? extends BiomeSource>, MapCodec<AlienBiomeSource>> ALIEN_BIOME_SOURCE =
            BIOME_SOURCES.register("alien_biome_source", () -> AlienBiomeSource.CODEC);

    private ModWorldGen() {}
}
