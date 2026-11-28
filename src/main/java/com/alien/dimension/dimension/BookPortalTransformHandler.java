package com.alien.dimension.dimension;

import com.alien.dimension.block.AlienRiftPortalBlock;
import com.alien.dimension.block.AlienRiftPortalBlockEntity;
import com.alien.dimension.core.AlienDimensionProfile;
import com.alien.dimension.core.BookCipher;
import com.alien.dimension.registry.ModBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityTravelToDimensionEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;

/**
 * Core signature mechanic:
 * Throwing any signed Written Book into a Nether Portal (or an existing Alien Rift Portal)
 * decrypts its text into a cohesive alien dimension and attunes the entire portal frame to it!
 *
 * Uses EntityTickEvent.Pre (every tick) AND EntityTravelToDimensionEvent cancellation so
 * vanilla Nether portals never teleport the signed book away before conversion triggers.
 */
public final class BookPortalTransformHandler {

    @SubscribeEvent
    public void onItemTickPre(EntityTickEvent.Pre event) {
        if (!(event.getEntity() instanceof ItemEntity itemEntity)) return;
        if (itemEntity.level().isClientSide() || itemEntity.isRemoved()) return;
        if (!itemEntity.getItem().is(Items.WRITTEN_BOOK)) return;

        tryTransformTouchingPortal(itemEntity);
    }

    @SubscribeEvent
    public void onItemTravelDimension(EntityTravelToDimensionEvent event) {
        if (!(event.getEntity() instanceof ItemEntity itemEntity)) return;
        if (itemEntity.level().isClientSide() || itemEntity.isRemoved()) return;
        if (!itemEntity.getItem().is(Items.WRITTEN_BOOK)) return;
        if (!itemEntity.getItem().has(DataComponents.WRITTEN_BOOK_CONTENT)) return;

        // Intercept signed books before Nether portal teleports them away
        if (tryTransformTouchingPortal(itemEntity)) {
            event.setCanceled(true);
        }
    }

    private boolean tryTransformTouchingPortal(ItemEntity itemEntity) {
        ItemStack stack = itemEntity.getItem();
        WrittenBookContent bookContent = stack.get(DataComponents.WRITTEN_BOOK_CONTENT);
        if (bookContent == null) return false;

        ServerLevel level = (ServerLevel) itemEntity.level();
        BlockPos portalHit = findTouchingPortal(level, itemEntity.blockPosition());
        if (portalHit == null) return false;

        BlockState hitState = level.getBlockState(portalHit);
        Direction.Axis axis = hitState.hasProperty(NetherPortalBlock.AXIS)
                ? hitState.getValue(NetherPortalBlock.AXIS)
                : (hitState.hasProperty(AlienRiftPortalBlock.AXIS) ? hitState.getValue(AlienRiftPortalBlock.AXIS) : Direction.Axis.X);

        String rawCode = BookCipher.extractBookCode(bookContent);
        AlienDimensionProfile profile = BookCipher.decryptBook(bookContent);

        AlienDimensionManager.getOrCreateDimension(level.getServer(), profile, portalHit);

        int converted = transformPortalRegion(level, portalHit, axis, profile, rawCode);
        if (converted <= 0) return false;

        stack.shrink(1);
        if (stack.isEmpty()) {
            itemEntity.discard();
        } else {
            itemEntity.setItem(stack);
        }

        level.playSound(null, portalHit, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 0.75f, 1.25f);
        int rgb = profile.portalColor();
        DustParticleOptions dust = new DustParticleOptions(
                new Vector3f(((rgb >> 16) & 0xFF) / 255f, ((rgb >> 8) & 0xFF) / 255f, (rgb & 0xFF) / 255f), 1.6f);
        level.sendParticles(dust, portalHit.getX() + 0.5, portalHit.getY() + 0.5, portalHit.getZ() + 0.5,
                45, 1.0, 1.2, 1.0, 0.08);

        Component msg = Component.literal("✦ Rift attuned to ")
                .withStyle(ChatFormatting.AQUA)
                .append(Component.literal(profile.planetName()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                .append(Component.literal(" [" + profile.starClass().displayName
                        + ", " + String.format("%.2fG", profile.gravity())
                        + ", " + profile.tectonicPreset().displayName + "]").withStyle(ChatFormatting.GRAY));

        for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, new AABB(portalHit).inflate(24.0))) {
            p.sendSystemMessage(msg);
        }
        return true;
    }

    private static BlockPos findTouchingPortal(ServerLevel level, BlockPos center) {
        if (isPortalBlock(level.getBlockState(center))) return center;
        for (Direction d : Direction.values()) {
            BlockPos n = center.relative(d);
            if (isPortalBlock(level.getBlockState(n))) return n;
        }
        return null;
    }

    private static boolean isPortalBlock(BlockState state) {
        return state.is(Blocks.NETHER_PORTAL) || state.is(ModBlocks.ALIEN_RIFT_PORTAL.get());
    }

    public static int transformPortalRegion(ServerLevel level, BlockPos origin, Direction.Axis axis, AlienDimensionProfile profile, String rawCode) {
        // Phase 1: Collect ALL contiguous portal blocks BEFORE modifying any block,
        // so NetherPortalBlock.updateShape cannot break neighboring portal blocks mid-loop!
        Queue<BlockPos> queue = new ArrayDeque<>();
        Set<BlockPos> visited = new HashSet<>();
        List<BlockPos> toConvert = new ArrayList<>();
        queue.add(origin);
        visited.add(origin);

        while (!queue.isEmpty() && toConvert.size() < 256) {
            BlockPos cur = queue.poll();
            if (!isPortalBlock(level.getBlockState(cur))) continue;
            toConvert.add(cur);

            for (Direction d : Direction.values()) {
                BlockPos next = cur.relative(d);
                if (visited.add(next) && isPortalBlock(level.getBlockState(next))) {
                    queue.add(next);
                }
            }
        }

        // Phase 2: Replace atomically with UPDATE_CLIENTS | UPDATE_KNOWN_SHAPE (flag 18), then configure BlockEntities
        BlockState alienPortal = ModBlocks.ALIEN_RIFT_PORTAL.get().defaultBlockState()
                .setValue(AlienRiftPortalBlock.AXIS, axis);
        for (BlockPos pos : toConvert) {
            level.setBlock(pos, alienPortal, 18);
            if (level.getBlockEntity(pos) instanceof AlienRiftPortalBlockEntity be) {
                be.configureForAlien(profile.dimensionId(), profile.sourceBookTitle(), rawCode, profile.planetName(), profile.portalColor());
            }
        }
        return toConvert.size();
    }
}
