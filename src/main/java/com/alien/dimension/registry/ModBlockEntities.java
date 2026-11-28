package com.alien.dimension.registry;

import com.alien.dimension.Aliendimensions;
import com.alien.dimension.block.AlienRiftPortalBlockEntity;
import com.alien.dimension.block.CarnivorousTrapBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Aliendimensions.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AlienRiftPortalBlockEntity>> ALIEN_RIFT_PORTAL =
            BLOCK_ENTITIES.register("alien_rift_portal", () -> BlockEntityType.Builder.of(
                    AlienRiftPortalBlockEntity::new, ModBlocks.ALIEN_RIFT_PORTAL.get()
            ).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CarnivorousTrapBlockEntity>> CARNIVOROUS_TRAP =
            BLOCK_ENTITIES.register("carnivorous_trap", () -> BlockEntityType.Builder.of(
                    CarnivorousTrapBlockEntity::new, ModBlocks.CARNIVOROUS_TRAP.get()
            ).build(null));

    private ModBlockEntities() {}
}
