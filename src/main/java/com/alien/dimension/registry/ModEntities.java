package com.alien.dimension.registry;

import com.alien.dimension.Aliendimensions;
import com.alien.dimension.entity.AlienCreatureEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.ENTITY_TYPE, Aliendimensions.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<AlienCreatureEntity>> ALIEN_CREATURE =
            ENTITIES.register("alien_creature", () -> EntityType.Builder.of(AlienCreatureEntity::new, MobCategory.CREATURE)
                    .sized(0.95f, 1.05f)
                    .clientTrackingRange(10)
                    .build("alien_creature"));

    private ModEntities() {}
}
