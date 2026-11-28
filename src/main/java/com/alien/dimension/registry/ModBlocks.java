package com.alien.dimension.registry;

import com.alien.dimension.Aliendimensions;
import com.alien.dimension.block.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Registers all tintable alien terrain, flora, ecological detritus, geothermal, and rift portal blocks.
 */
public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Aliendimensions.MODID);

    // Terrain & Geology
    public static final DeferredBlock<Block> ALIEN_TURF = BLOCKS.registerSimpleBlock("alien_turf",
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).strength(0.75f).sound(SoundType.GRASS));

    public static final DeferredBlock<Block> ALIEN_SOIL = BLOCKS.registerSimpleBlock("alien_soil",
            BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_PURPLE).strength(0.6f).sound(SoundType.GRAVEL));

    public static final DeferredBlock<Block> ALIEN_STONE = BLOCKS.registerSimpleBlock("alien_stone",
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(1.8f, 6.0f).requiresCorrectToolForDrops().sound(SoundType.STONE));

    public static final DeferredBlock<Block> ALIEN_DEEP_STONE = BLOCKS.registerSimpleBlock("alien_deep_stone",
            BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).strength(3.0f, 6.5f).requiresCorrectToolForDrops().sound(SoundType.DEEPSLATE));

    public static final DeferredBlock<Block> ALIEN_SAND = BLOCKS.registerSimpleBlock("alien_sand",
            BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(0.55f).sound(SoundType.SAND));

    public static final DeferredBlock<ConnectiveAlienFullBlock> ALIEN_CRYSTAL_BLOCK = BLOCKS.registerBlock("alien_crystal_block",
            ConnectiveAlienFullBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(1.6f).sound(SoundType.AMETHYST)
                    .lightLevel(s -> 7).hasPostProcess((s, l, p) -> true));

    public static final DeferredBlock<ThermalVentBlock> THERMAL_VENT = BLOCKS.registerBlock("thermal_vent",
            ThermalVentBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(2.5f, 6.0f).sound(SoundType.BASALT)
                    .lightLevel(s -> 6));

    public static final DeferredBlock<Block> ORGANIC_DETRITUS = BLOCKS.registerSimpleBlock("organic_detritus",
            BlockBehaviour.Properties.of().mapColor(MapColor.DIRT).strength(0.45f).sound(SoundType.MUD));

    // Evolved Flora Organs
    public static final DeferredBlock<ConnectiveAlienPillarBlock> ALIEN_STEM = BLOCKS.registerBlock("alien_stem",
            ConnectiveAlienPillarBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0f).sound(SoundType.STEM)
                    .hasPostProcess((s, l, p) -> true));

    public static final DeferredBlock<AlienCanopyBlock> ALIEN_CANOPY = BLOCKS.registerBlock("alien_canopy",
            AlienCanopyBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).strength(0.25f).sound(SoundType.AZALEA_LEAVES)
                    .noOcclusion()
                    .isViewBlocking((s, l, p) -> false)
                    .isSuffocating((s, l, p) -> false)
                    .isRedstoneConductor((s, l, p) -> false));

    public static final DeferredBlock<Block> ALIEN_CAP = BLOCKS.registerSimpleBlock("alien_cap",
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_MAGENTA).strength(0.45f).sound(SoundType.WART_BLOCK));

    public static final DeferredBlock<Block> ALIEN_BULB = BLOCKS.registerSimpleBlock("alien_bulb",
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW).strength(0.35f).sound(SoundType.SHROOMLIGHT)
                    .lightLevel(s -> 12));

    public static final DeferredBlock<AlienFloraPlantBlock> ALIEN_FROND = BLOCKS.registerBlock("alien_frond",
            AlienFloraPlantBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollission().instabreak().sound(SoundType.GRASS)
                    .offsetType(BlockBehaviour.OffsetType.XZ).pushReaction(PushReaction.DESTROY));

    public static final DeferredBlock<AlienSporeBloomBlock> ALIEN_SPORE_BLOOM = BLOCKS.registerBlock("alien_spore_bloom",
            AlienSporeBloomBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollission().instabreak().sound(SoundType.GRASS)
                    .lightLevel(s -> 9).offsetType(BlockBehaviour.OffsetType.XZ).pushReaction(PushReaction.DESTROY));

    public static final DeferredBlock<AlienTendrilBlock> ALIEN_TENDRIL = BLOCKS.registerBlock("alien_tendril",
            AlienTendrilBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollission().instabreak().sound(SoundType.WEEPING_VINES)
                    .lightLevel(s -> 4).randomTicks().hasPostProcess((s, l, p) -> true)
                    .pushReaction(PushReaction.DESTROY));

    public static final DeferredBlock<AlienFloraPlantBlock> ALIEN_REED = BLOCKS.registerBlock("alien_reed",
            AlienFloraPlantBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollission().instabreak().sound(SoundType.GRASS)
                    .pushReaction(PushReaction.DESTROY));

    // M3 Vegetation Variety
    public static final DeferredBlock<AlienGlowMossBlock> ALIEN_GLOW_MOSS = BLOCKS.registerBlock("alien_glow_moss",
            AlienGlowMossBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollission().instabreak().sound(SoundType.MOSS_CARPET)
                    .lightLevel(s -> 5).pushReaction(PushReaction.DESTROY));

    public static final DeferredBlock<AlienTallReedBlock> ALIEN_TALL_REED = BLOCKS.registerBlock("alien_tall_reed",
            AlienTallReedBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollission().instabreak().sound(SoundType.GRASS)
                    .lightLevel(s -> s.hasProperty(net.minecraft.world.level.block.DoublePlantBlock.HALF) && s.getValue(net.minecraft.world.level.block.DoublePlantBlock.HALF) == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER ? 4 : 0)
                    .offsetType(BlockBehaviour.OffsetType.XZ).pushReaction(PushReaction.DESTROY));

    public static final DeferredBlock<AlienFruitingShrubBlock> ALIEN_FRUITING_SHRUB = BLOCKS.registerBlock("alien_fruiting_shrub",
            AlienFruitingShrubBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollission().instabreak().sound(SoundType.AZALEA)
                    .lightLevel(s -> s.getValue(AlienFruitingShrubBlock.FRUITED) ? 7 : 0).randomTicks()
                    .pushReaction(PushReaction.DESTROY));

    public static final DeferredBlock<AlienHangingClusterBlock> ALIEN_HANGING_CLUSTER = BLOCKS.registerBlock("alien_hanging_cluster",
            AlienHangingClusterBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollission().instabreak().sound(SoundType.WEEPING_VINES)
                    .lightLevel(s -> 10).pushReaction(PushReaction.DESTROY));

    public static final DeferredBlock<AlienLumFernBlock> ALIEN_LUM_FERN = BLOCKS.registerBlock("alien_lum_fern",
            AlienLumFernBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollission().instabreak().sound(SoundType.GRASS)
                    .lightLevel(s -> 6).offsetType(BlockBehaviour.OffsetType.XZ).pushReaction(PushReaction.DESTROY));

    // Living Interactive Carnivorous Flora, Fungi, Crystals & Ancient Fossils
    public static final DeferredBlock<CarnivorousTrapBlock> CARNIVOROUS_TRAP = BLOCKS.registerBlock("carnivorous_trap",
            CarnivorousTrapBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(0.8f).sound(SoundType.WART_BLOCK)
                    .noOcclusion().lightLevel(s -> s.getValue(CarnivorousTrapBlock.STAGE) == CarnivorousTrapBlock.TrapStage.OPEN ? 7 : 3));

    public static final DeferredBlock<MycelialSporePodBlock> MYCELIAL_SPORE_POD = BLOCKS.registerBlock("mycelial_spore_pod",
            MycelialSporePodBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(0.4f).sound(SoundType.FUNGUS)
                    .noOcclusion().noCollission().randomTicks().lightLevel(s -> 8));

    public static final DeferredBlock<AlienFungalShelfBlock> ALIEN_FUNGAL_SHELF = BLOCKS.registerBlock("alien_fungal_shelf",
            AlienFungalShelfBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_MAGENTA).strength(0.35f).sound(SoundType.FUNGUS)
                    .noOcclusion().lightLevel(s -> 5));

    public static final DeferredBlock<AlienCrystalSpireBlock> ALIEN_CRYSTAL_SPIRE = BLOCKS.registerBlock("alien_crystal_spire",
            AlienCrystalSpireBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(1.4f).sound(SoundType.AMETHYST_CLUSTER)
                    .noOcclusion().lightLevel(s -> 10));

    public static final DeferredBlock<RotatedPillarBlock> ALIEN_BONE_FOSSIL = BLOCKS.registerBlock("alien_bone_fossil",
            RotatedPillarBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(2.2f, 5.0f).sound(SoundType.BONE_BLOCK));

    // Crafted Dimension-Tinted Architectural Blocks (preserve source planet NBT!)
    public static final DeferredBlock<Block> ALIEN_PLANKS = BLOCKS.registerSimpleBlock("alien_planks",
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0f, 3.0f).sound(SoundType.WOOD));

    public static final DeferredBlock<ConnectiveAlienFullBlock> ALIEN_BRICKS = BLOCKS.registerBlock("alien_bricks",
            ConnectiveAlienFullBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(2.2f, 6.5f).requiresCorrectToolForDrops().sound(SoundType.STONE)
                    .hasPostProcess((s, l, p) -> true));

    // Dimensional Rift Portal
    public static final DeferredBlock<AlienRiftPortalBlock> ALIEN_RIFT_PORTAL = BLOCKS.registerBlock("alien_rift_portal",
            AlienRiftPortalBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).noCollission().strength(-1.0f)
                    .sound(SoundType.GLASS).lightLevel(s -> 13).noLootTable().noOcclusion());

    private ModBlocks() {}
}
