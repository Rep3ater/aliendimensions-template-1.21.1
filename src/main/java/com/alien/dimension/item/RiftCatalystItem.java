package com.alien.dimension.item;

import com.alien.dimension.block.AlienRiftPortalBlock;
import com.alien.dimension.block.AlienRiftPortalBlockEntity;
import com.alien.dimension.core.AlienDimensionProfile;
import com.alien.dimension.core.BookCipher;
import com.alien.dimension.dimension.AlienDimensionManager;
import com.alien.dimension.dimension.BookPortalTransformHandler;
import com.alien.dimension.registry.ModBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * Convenience tool: Right-click any Obsidian frame or Nether Portal while holding a Signed Written Book
 * in your offhand (or inventory) to directly forge an Alien Rift Portal!
 */
public class RiftCatalystItem extends Item {

    public RiftCatalystItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;

        ItemStack bookStack = findSignedBook(player);
        if (bookStack.isEmpty()) {
            if (!level.isClientSide()) {
                player.sendSystemMessage(Component.literal("Hold a signed Written Book in your offhand or inventory to attune a rift!")
                        .withStyle(ChatFormatting.YELLOW));
            }
            return InteractionResult.FAIL;
        }

        WrittenBookContent bookContent = bookStack.get(DataComponents.WRITTEN_BOOK_CONTENT);
        if (bookContent == null) return InteractionResult.FAIL;

        if (!level.isClientSide() && level instanceof ServerLevel sl) {
            BlockPos clicked = context.getClickedPos();
            BlockState clickedState = sl.getBlockState(clicked);
            String rawCode = BookCipher.extractBookCode(bookContent);
            AlienDimensionProfile profile = BookCipher.decryptBook(bookContent);

            AlienDimensionManager.getOrCreateDimension(sl.getServer(), profile, clicked);

            // If clicking an existing portal block, retune it immediately
            if (clickedState.is(Blocks.NETHER_PORTAL) || clickedState.is(ModBlocks.ALIEN_RIFT_PORTAL.get())) {
                BookPortalTransformHandler.transformPortalRegion(sl, clicked, Direction.Axis.X, profile, rawCode);
            } else {
                // Build a compact 4x5 Obsidian Rift Gate right above the clicked block!
                BlockPos base = clicked.above();
                Direction facing = player.getDirection();
                Direction.Axis axis = (facing == Direction.EAST || facing == Direction.WEST) ? Direction.Axis.Z : Direction.Axis.X;
                BlockState frame = Blocks.OBSIDIAN.defaultBlockState();
                BlockState portal = ModBlocks.ALIEN_RIFT_PORTAL.get().defaultBlockState().setValue(AlienRiftPortalBlock.AXIS, axis);

                for (int w = -1; w <= 2; w++) {
                    for (int h = 0; h < 5; h++) {
                        BlockPos bp = axis == Direction.Axis.X ? base.offset(w, h, 0) : base.offset(0, h, w);
                        boolean border = (w == -1 || w == 2 || h == 0 || h == 4);
                        if (border) {
                            sl.setBlock(bp, frame, 3);
                        } else {
                            sl.setBlock(bp, portal, 3);
                            if (sl.getBlockEntity(bp) instanceof AlienRiftPortalBlockEntity be) {
                                be.configureForAlien(profile.dimensionId(), profile.sourceBookTitle(), rawCode, profile.planetName(), profile.portalColor());
                            }
                        }
                    }
                }
            }

            sl.playSound(null, clicked, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 0.8f, 1.2f);
            player.sendSystemMessage(Component.literal("✦ Rift Gate opened to ")
                    .withStyle(ChatFormatting.AQUA)
                    .append(Component.literal(profile.planetName()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                    .append(Component.literal(" [" + profile.starClass().displayName + "]").withStyle(ChatFormatting.GRAY)));
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    private static ItemStack findSignedBook(Player player) {
        ItemStack offhand = player.getOffhandItem();
        if (offhand.is(Items.WRITTEN_BOOK) && offhand.has(DataComponents.WRITTEN_BOOK_CONTENT)) {
            return offhand;
        }
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.is(Items.WRITTEN_BOOK) && s.has(DataComponents.WRITTEN_BOOK_CONTENT)) {
                return s;
            }
        }
        return ItemStack.EMPTY;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Right-click the ground or a portal while carrying a signed Written Book to open an Alien Rift.").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("Tip: You can also throw any signed Written Book directly into a lit Nether Portal!").withStyle(ChatFormatting.GRAY));
    }
}
