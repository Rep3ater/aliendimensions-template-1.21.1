package com.alien.dimension.registry;

import com.alien.dimension.Aliendimensions;
import com.alien.dimension.recipe.ProceduralAlienRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModRecipes {
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, Aliendimensions.MODID);

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<ProceduralAlienRecipe>> PROCEDURAL_ALIEN_CRAFTING =
            RECIPE_SERIALIZERS.register("procedural_alien_crafting",
                    () -> new SimpleCraftingRecipeSerializer<>(ProceduralAlienRecipe::new));

    private ModRecipes() {}
}
