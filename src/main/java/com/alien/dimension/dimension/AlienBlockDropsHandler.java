package com.alien.dimension.dimension;

import com.alien.dimension.Aliendimensions;
import com.alien.dimension.core.AlienDimensionProfile;
import com.alien.dimension.item.AlienNbtHelper;
import com.alien.dimension.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;

/**
 * Ensures EVERY alien block mined in survival drops itself carrying rich custom NBT
 * from its home alien dimension (planet name, color, chemistry, tier) for procedural crafting!
 */
public final class AlienBlockDropsHandler {

    @SubscribeEvent
    public void onBlockDrops(BlockDropsEvent event) {
        Block block = event.getState().getBlock();
        if (block == ModBlocks.ALIEN_RIFT_PORTAL.get()) return;

        var regKey = BuiltInRegistries.BLOCK.getKey(block);
        if (!Aliendimensions.MODID.equals(regKey.getNamespace())) return;

        Item blockItem = block.asItem();
        if (blockItem == Items.AIR) return;

        ServerLevel level = event.getLevel();
        BlockPos pos = event.getPos();
        AlienDimensionProfile profile = AlienDimensionManager.getProfile(level);

        // If no static loot table dropped this block yet, guarantee it drops itself cleanly
        if (event.getDrops().isEmpty()) {
            ItemStack dropStack = new ItemStack(blockItem);
            if (profile != null) {
                AlienNbtHelper.tagStackFromDimension(dropStack, profile, block);
            }
            ItemEntity entity = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, dropStack);
            entity.setDefaultPickUpDelay();
            event.getDrops().add(entity);
        } else if (profile != null) {
            for (ItemEntity drop : event.getDrops()) {
                AlienNbtHelper.tagStackFromDimension(drop.getItem(), profile, block);
            }
        }
    }
}
