package com.alien.dimension.recipe;

import com.alien.dimension.item.AlienNbtHelper;
import com.alien.dimension.registry.ModItems;
import com.alien.dimension.registry.ModRecipes;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * Dynamic NBT-aware procedural crafting system for Alien Dimensions.
 * Combines NBT-tagged alien blocks harvested from any alien dimension to synthesize:
 *  1. Planet-tuned Xeno-Blade:   2x Crystal/Spire + 1x Alien Stem/Planks
 *  2. Planet-tuned Xeno-Pickaxe: 3x Crystal/Stone + 2x Alien Stem/Planks
 *  3. Planet-tuned Bio-Elixir:   1x Bulb/Carnivorous Trap + 1x Spore Pod/Bloom/Cap + 1x Glass Bottle
 *  4. Alien Planks (x4):         1x Alien Stem (preserves exact planet NBT & color!)
 *  5. Alien Carved Bricks (x4):  4x Alien Stone/Deep Stone (preserves exact planet NBT & color!)
 */
public class ProceduralAlienRecipe extends CustomRecipe {

    public ProceduralAlienRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return !computeResult(input).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        return computeResult(input);
    }

    private static ItemStack computeResult(CraftingInput input) {
        int crystals = 0;
        int stones = 0;
        int stems = 0;
        int stemsOnly = 0;
        int bulbsOrTraps = 0;
        int fungiOrBlooms = 0;
        int bottles = 0;
        int total = 0;
        ItemStack primaryNbtSource = ItemStack.EMPTY;
        ItemStack accentSource = ItemStack.EMPTY;

        for (int i = 0; i < input.size(); i++) {
            ItemStack s = input.getItem(i);
            if (s.isEmpty()) continue;
            total++;

            if (s.is(ModItems.ALIEN_CRYSTAL_BLOCK.get()) || s.is(ModItems.ALIEN_CRYSTAL_SPIRE.get())) {
                crystals++;
                if (primaryNbtSource.isEmpty() || AlienNbtHelper.hasPlanetaryNbt(s)) primaryNbtSource = s;
            } else if (s.is(ModItems.ALIEN_STONE.get()) || s.is(ModItems.ALIEN_DEEP_STONE.get())) {
                stones++;
                if (primaryNbtSource.isEmpty() || AlienNbtHelper.hasPlanetaryNbt(s)) primaryNbtSource = s;
            } else if (s.is(ModItems.ALIEN_STEM.get())) {
                stems++;
                stemsOnly++;
                if (primaryNbtSource.isEmpty()) primaryNbtSource = s;
            } else if (s.is(ModItems.ALIEN_PLANKS.get())) {
                stems++;
                if (primaryNbtSource.isEmpty()) primaryNbtSource = s;
            } else if (s.is(ModItems.ALIEN_BULB.get()) || s.is(ModItems.CARNIVOROUS_TRAP.get())) {
                bulbsOrTraps++;
                accentSource = s;
                if (primaryNbtSource.isEmpty()) primaryNbtSource = s;
            } else if (s.is(ModItems.MYCELIAL_SPORE_POD.get()) || s.is(ModItems.ALIEN_SPORE_BLOOM.get())
                    || s.is(ModItems.ALIEN_CAP.get()) || s.is(ModItems.ALIEN_FUNGAL_SHELF.get())) {
                fungiOrBlooms++;
                if (primaryNbtSource.isEmpty()) primaryNbtSource = s;
            } else if (s.is(Items.GLASS_BOTTLE)) {
                bottles++;
            } else {
                return ItemStack.EMPTY; // Foreign ingredient
            }
        }

        // Recipe 1: 1x Alien Stem -> 4x Dimension-tinted Alien Planks
        if (total == 1 && stemsOnly == 1) {
            ItemStack out = new ItemStack(ModItems.ALIEN_PLANKS.get(), 4);
            AlienNbtHelper.copyPlanetaryNbt(primaryNbtSource, out, null);
            return out;
        }

        // Recipe 2: 4x Alien Stone/Deep Stone -> 4x Dimension-tinted Alien Carved Bricks
        if (total == 4 && stones == 4) {
            ItemStack out = new ItemStack(ModItems.ALIEN_BRICKS.get(), 4);
            AlienNbtHelper.copyPlanetaryNbt(primaryNbtSource, out, null);
            return out;
        }

        // Recipe 3: 2x Alien Crystal/Spire + 1x Alien Stem/Planks -> Planet-Tuned Xeno-Blade!
        if (total == 3 && crystals == 2 && stems == 1) {
            ItemStack out = new ItemStack(ModItems.XENO_BLADE.get());
            AlienNbtHelper.copyPlanetaryNbt(primaryNbtSource, out, null);
            return out;
        }

        // Recipe 4: 3x (Crystal or Stone) + 2x Alien Stem/Planks -> Planet-Tuned Xeno-Pickaxe!
        if (total == 5 && (crystals + stones) == 3 && stems == 2) {
            ItemStack out = new ItemStack(ModItems.XENO_PICKAXE.get());
            AlienNbtHelper.copyPlanetaryNbt(primaryNbtSource, out, null);
            return out;
        }

        // Recipe 5: 1x Bulb/Carnivorous Trap + 1x Spore Pod/Bloom/Cap + 1x Glass Bottle -> Bio-Elixir!
        if (total == 3 && bulbsOrTraps == 1 && fungiOrBlooms == 1 && bottles == 1) {
            ItemStack out = new ItemStack(ModItems.XENO_TONIC.get());
            ItemStack src = !accentSource.isEmpty() ? accentSource : primaryNbtSource;
            int liquidColor = AlienNbtHelper.getAccentColor(src, AlienNbtHelper.getColor(src, 0x66FFEE));
            AlienNbtHelper.copyPlanetaryNbt(src, out, liquidColor);
            return out;
        }

        return ItemStack.EMPTY;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 1;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.PROCEDURAL_ALIEN_CRAFTING.get();
    }
}
