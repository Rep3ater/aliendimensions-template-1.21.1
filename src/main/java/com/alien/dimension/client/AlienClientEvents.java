package com.alien.dimension.client;

import com.alien.dimension.Aliendimensions;
import com.alien.dimension.block.AlienRiftPortalBlockEntity;
import com.alien.dimension.client.entity.AlienCreatureModel;
import com.alien.dimension.client.entity.AlienCreatureRenderer;
import com.alien.dimension.client.sky.AlienSkySpecialEffects;
import com.alien.dimension.core.AlienDimensionProfile;
import com.alien.dimension.core.AlienSpeciesGenome;
import com.alien.dimension.core.BookCipher;
import com.alien.dimension.item.AlienNbtHelper;
import com.alien.dimension.registry.ModBlocks;
import com.alien.dimension.registry.ModEntities;
import com.alien.dimension.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/**
 * Client-side rendering registrations:
 * - Procedural skybox special effects
 * - Dynamic per-dimension & per-NBT block/item tinting
 * - Procedural alien creature model & renderer
 * - Ambient alien atmospheric weather particles, fog color & NBT provenance tooltips
 */
public final class AlienClientEvents {

    public static final ResourceLocation ALIEN_SKY_EFFECTS =
            ResourceLocation.fromNamespaceAndPath(Aliendimensions.MODID, "alien_sky");

    private AlienClientEvents() {}

    @EventBusSubscriber(modid = Aliendimensions.MODID, value = Dist.CLIENT)
    public static final class ModBusEvents {

        @SubscribeEvent
        public static void onRegisterDimensionEffects(RegisterDimensionSpecialEffectsEvent event) {
            event.register(ALIEN_SKY_EFFECTS, new AlienSkySpecialEffects());
        }

        @SubscribeEvent
        public static void onRegisterLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
            event.registerLayerDefinition(AlienCreatureModel.LAYER_LOCATION, AlienCreatureModel::createBodyLayer);
        }

        @SubscribeEvent
        public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(ModEntities.ALIEN_CREATURE.get(), AlienCreatureRenderer::new);
        }

        @SubscribeEvent
        public static void onRegisterBlockColors(RegisterColorHandlersEvent.Block event) {
            event.register((state, level, pos, tintIndex) -> {
                AlienDimensionProfile p = ClientDimensionRegistry.getActiveProfile();
                if (p == null) return 0x4EA88A;
                return tintIndex == 0 ? p.turfColor() : p.soilColor();
            }, ModBlocks.ALIEN_TURF.get());

            event.register((state, level, pos, tintIndex) -> {
                AlienDimensionProfile p = ClientDimensionRegistry.getActiveProfile();
                return p != null ? p.soilColor() : 0x6B5248;
            }, ModBlocks.ALIEN_SOIL.get());

            event.register((state, level, pos, tintIndex) -> {
                AlienDimensionProfile p = ClientDimensionRegistry.getActiveProfile();
                return p != null ? p.stoneColor() : 0x7A7885;
            }, ModBlocks.ALIEN_STONE.get(), ModBlocks.ALIEN_BRICKS.get());

            event.register((state, level, pos, tintIndex) -> {
                AlienDimensionProfile p = ClientDimensionRegistry.getActiveProfile();
                return p != null ? p.deepStoneColor() : 0x454454;
            }, ModBlocks.ALIEN_DEEP_STONE.get());

            event.register((state, level, pos, tintIndex) -> {
                AlienDimensionProfile p = ClientDimensionRegistry.getActiveProfile();
                return p != null ? p.sandColor() : 0xB8A684;
            }, ModBlocks.ALIEN_SAND.get());

            event.register((state, level, pos, tintIndex) -> {
                AlienDimensionProfile p = ClientDimensionRegistry.getActiveProfile();
                return p != null ? p.crystalColor() : 0x77EEFF;
            }, ModBlocks.ALIEN_CRYSTAL_BLOCK.get(), ModBlocks.ALIEN_CRYSTAL_SPIRE.get());

            event.register((state, level, pos, tintIndex) -> {
                AlienDimensionProfile p = ClientDimensionRegistry.getActiveProfile();
                return p != null ? BookCipher.blendRgb(p.soilColor(), p.floraSecondaryColor(), 0.45f) : 0x6D5A6E;
            }, ModBlocks.ALIEN_STEM.get(), ModBlocks.ALIEN_PLANKS.get());

            event.register((state, level, pos, tintIndex) -> {
                AlienDimensionProfile p = ClientDimensionRegistry.getActiveProfile();
                return p != null ? p.floraPrimaryColor() : 0x3EC48E;
            }, ModBlocks.ALIEN_CANOPY.get(), ModBlocks.ALIEN_FROND.get(), ModBlocks.ALIEN_REED.get(),
               ModBlocks.ALIEN_TALL_REED.get(), ModBlocks.ALIEN_LUM_FERN.get());

            event.register((state, level, pos, tintIndex) -> {
                AlienDimensionProfile p = ClientDimensionRegistry.getActiveProfile();
                if (p == null) return tintIndex == 1 ? 0x66FFEE : 0x46B88D;
                return tintIndex == 1 ? p.biolumColor() : BookCipher.blendRgb(p.turfColor(), p.floraPrimaryColor(), 0.45f);
            }, ModBlocks.ALIEN_GLOW_MOSS.get());

            event.register((state, level, pos, tintIndex) -> {
                AlienDimensionProfile p = ClientDimensionRegistry.getActiveProfile();
                if (p == null) return tintIndex == 1 ? 0x66FFEE : 0x55B87A;
                return tintIndex == 1 ? p.biolumColor() : BookCipher.blendRgb(p.floraPrimaryColor(), p.floraSecondaryColor(), 0.35f);
            }, ModBlocks.ALIEN_FRUITING_SHRUB.get());

            event.register((state, level, pos, tintIndex) -> {
                AlienDimensionProfile p = ClientDimensionRegistry.getActiveProfile();
                if (p == null) return tintIndex == 1 ? 0x66FFEE : 0xA855C9;
                return tintIndex == 1 ? p.biolumColor() : p.floraSecondaryColor();
            }, ModBlocks.ALIEN_HANGING_CLUSTER.get());

            event.register((state, level, pos, tintIndex) -> {
                AlienDimensionProfile p = ClientDimensionRegistry.getActiveProfile();
                if (p == null) return tintIndex == 1 ? 0x66FFEE : 0xA855C9;
                return tintIndex == 1 ? p.biolumColor() : p.floraSecondaryColor();
            }, ModBlocks.ALIEN_CAP.get(), ModBlocks.ALIEN_TENDRIL.get(), ModBlocks.MYCELIAL_SPORE_POD.get(), ModBlocks.ALIEN_FUNGAL_SHELF.get());

            event.register((state, level, pos, tintIndex) -> {
                AlienDimensionProfile p = ClientDimensionRegistry.getActiveProfile();
                if (p == null) return tintIndex == 1 ? 0x66FFEE : 0xCC3355;
                return tintIndex == 1 ? p.biolumColor() : BookCipher.blendRgb(p.floraSecondaryColor(), 0xCC2244, 0.45f);
            }, ModBlocks.CARNIVOROUS_TRAP.get());

            event.register((state, level, pos, tintIndex) -> {
                AlienDimensionProfile p = ClientDimensionRegistry.getActiveProfile();
                return p != null ? p.biolumColor() : 0x66FFEE;
            }, ModBlocks.ALIEN_BULB.get(), ModBlocks.ALIEN_SPORE_BLOOM.get());

            event.register((state, level, pos, tintIndex) -> {
                if (level != null && pos != null && level.getBlockEntity(pos) instanceof AlienRiftPortalBlockEntity rift) {
                    return rift.getPortalColor();
                }
                AlienDimensionProfile p = ClientDimensionRegistry.getActiveProfile();
                return p != null ? p.portalColor() : 0x77EEFF;
            }, ModBlocks.ALIEN_RIFT_PORTAL.get());
        }

        @SubscribeEvent
        public static void onRegisterItemColors(RegisterColorHandlersEvent.Item event) {
            // Every harvested alien block item tints to its EXACT home planet's NBT color!
            event.register((stack, idx) -> nbtOrDefault(stack, 0x4EA88A), ModItems.ALIEN_TURF.get());
            event.register((stack, idx) -> nbtOrDefault(stack, 0x6B5248), ModItems.ALIEN_SOIL.get());
            event.register((stack, idx) -> nbtOrDefault(stack, 0x7A7885), ModItems.ALIEN_STONE.get(), ModItems.ALIEN_BRICKS.get());
            event.register((stack, idx) -> nbtOrDefault(stack, 0x454454), ModItems.ALIEN_DEEP_STONE.get());
            event.register((stack, idx) -> nbtOrDefault(stack, 0xB8A684), ModItems.ALIEN_SAND.get());
            event.register((stack, idx) -> nbtOrDefault(stack, 0x77EEFF), ModItems.ALIEN_CRYSTAL_BLOCK.get(), ModItems.ALIEN_CRYSTAL_SPIRE.get());
            event.register((stack, idx) -> nbtOrDefault(stack, 0x6D5A6E), ModItems.ALIEN_STEM.get(), ModItems.ALIEN_PLANKS.get());
            event.register((stack, idx) -> nbtOrDefault(stack, 0x3EC48E), ModItems.ALIEN_CANOPY.get(), ModItems.ALIEN_FROND.get(), ModItems.ALIEN_REED.get(),
                    ModItems.ALIEN_TALL_REED.get(), ModItems.ALIEN_LUM_FERN.get());
            event.register((stack, idx) -> idx == 1 ? nbtAccentOrDefault(stack, 0x66FFEE) : nbtOrDefault(stack, 0x46B88D), ModItems.ALIEN_GLOW_MOSS.get());
            event.register((stack, idx) -> idx == 1 ? nbtAccentOrDefault(stack, 0x66FFEE) : nbtOrDefault(stack, 0x55B87A), ModItems.ALIEN_FRUITING_SHRUB.get());
            event.register((stack, idx) -> idx == 1 ? nbtAccentOrDefault(stack, 0x66FFEE) : nbtOrDefault(stack, 0xA855C9), ModItems.ALIEN_HANGING_CLUSTER.get());
            event.register((stack, idx) -> idx == 1 ? nbtAccentOrDefault(stack, 0x66FFEE) : nbtOrDefault(stack, 0xA855C9),
                    ModItems.ALIEN_CAP.get(), ModItems.ALIEN_TENDRIL.get(), ModItems.MYCELIAL_SPORE_POD.get(), ModItems.ALIEN_FUNGAL_SHELF.get());
            event.register((stack, idx) -> idx == 1 ? nbtAccentOrDefault(stack, 0x66FFEE) : nbtOrDefault(stack, 0xCC3355),
                    ModItems.CARNIVOROUS_TRAP.get());
            event.register((stack, idx) -> nbtOrDefault(stack, 0x66FFEE), ModItems.ALIEN_BULB.get(), ModItems.ALIEN_SPORE_BLOOM.get());

            // Procedurally crafted gear & elixirs tinted to their source dimension!
            event.register((stack, idx) -> nbtOrDefault(stack, 0x66EEFF), ModItems.XENO_BLADE.get(), ModItems.XENO_PICKAXE.get());
            event.register((stack, idx) -> idx == 0 ? nbtOrDefault(stack, 0x66FFEE) : 0xFFFFFF, ModItems.XENO_TONIC.get());

            // Alien Species Spawn Egg: layer 0 = species primaryBodyColor, layer 1 = biolumEyeColor!
            event.register((stack, idx) -> {
                AlienSpeciesGenome g = AlienNbtHelper.getEggGenome(stack);
                if (g == null) return idx == 0 ? 0x4EA88A : 0x66FFEE;
                return 0xFF000000 | ((idx == 0 ? g.primaryBodyColor() : g.biolumEyeColor()) & 0xFFFFFF);
            }, ModItems.ALIEN_SPAWN_EGG.get());
        }

        private static int nbtOrDefault(ItemStack stack, int fallback) {
            return 0xFF000000 | (AlienNbtHelper.getColor(stack, fallback) & 0xFFFFFF);
        }

        private static int nbtAccentOrDefault(ItemStack stack, int fallback) {
            return 0xFF000000 | (AlienNbtHelper.getAccentColor(stack, fallback) & 0xFFFFFF);
        }
    }

    @EventBusSubscriber(modid = Aliendimensions.MODID, value = Dist.CLIENT)
    public static final class GameBusEvents {

        @SubscribeEvent
        public static void onItemTooltip(ItemTooltipEvent event) {
            ItemStack stack = event.getItemStack();
            if (stack.getItem() instanceof BlockItem && AlienNbtHelper.hasPlanetaryNbt(stack)) {
                event.getToolTip().add(Component.literal("Planet Origin: " + AlienNbtHelper.getPlanetName(stack))
                        .withStyle(ChatFormatting.AQUA));
                event.getToolTip().add(Component.literal("Chemistry: " + AlienNbtHelper.getChemistry(stack).displayName
                                + " (Tier " + AlienNbtHelper.getTier(stack) + ")")
                        .withStyle(ChatFormatting.GOLD));
            }
        }

        @SubscribeEvent
        public static void onComputeFogColor(ViewportEvent.ComputeFogColor event) {
            AlienDimensionProfile p = ClientDimensionRegistry.getActiveProfile();
            if (p == null) return;
            ClientLevel level = Minecraft.getInstance().level;
            if (level == null) return;

            float time = level.getTimeOfDay((float) event.getPartialTick());
            float dayFactor = Mth.clamp(Mth.cos(time * Mth.TWO_PI) * 0.6f + 0.55f, 0.16f, 1.0f);
            event.setRed((((p.fogColor() >> 16) & 0xFF) / 255.0f) * dayFactor);
            event.setGreen((((p.fogColor() >> 8) & 0xFF) / 255.0f) * dayFactor);
            event.setBlue(((p.fogColor() & 0xFF) / 255.0f) * dayFactor);
        }

        @SubscribeEvent
        public static void onClientTick(ClientTickEvent.Post event) {
            Minecraft mc = Minecraft.getInstance();
            ClientLevel level = mc.level;
            Player player = mc.player;
            if (level == null || player == null || mc.isPaused()) return;

            AlienDimensionProfile p = ClientDimensionRegistry.getActiveProfile();
            if (p == null) return;

            RandomSource rand = level.getRandom();
            ParticleOptions particle = switch (p.weatherType()) {
                case SPORE_DRIFT -> ParticleTypes.SPORE_BLOSSOM_AIR;
                case ASH_FALL -> ParticleTypes.ASH;
                case BIOLUM_POLLEN -> ParticleTypes.GLOW;
                case ACID_MIST -> ParticleTypes.WARPED_SPORE;
                case CRYSTAL_SNOW -> ParticleTypes.SNOWFLAKE;
                case CLEAR_WIND -> ParticleTypes.MYCELIUM;
            };

            int count = p.weatherType() == com.alien.dimension.core.PlanetaryPresets.WeatherType.CLEAR_WIND ? 1 : 3;
            for (int i = 0; i < count; i++) {
                double px = player.getX() + (rand.nextDouble() - 0.5) * 24.0;
                double py = player.getY() + rand.nextDouble() * 10.0 - 2.0;
                double pz = player.getZ() + (rand.nextDouble() - 0.5) * 24.0;
                if (level.isEmptyBlock(BlockPos.containing(px, py, pz))) {
                    level.addParticle(particle, px, py, pz, (rand.nextDouble() - 0.5) * 0.03, -0.015, (rand.nextDouble() - 0.5) * 0.03);
                }
            }
        }

        @SubscribeEvent
        public static void onClientDisconnect(ClientPlayerNetworkEvent.LoggingOut event) {
            ClientDimensionRegistry.clear();
        }
    }
}
