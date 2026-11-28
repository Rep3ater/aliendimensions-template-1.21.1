package com.alien.dimension.registry;

import com.alien.dimension.Aliendimensions;
import com.alien.dimension.item.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.WrittenBookContent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;

/**
 * Registers all Alien Dimensions items, block items, procedural gear, species spawn eggs, and Creative Tab.
 */
public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Aliendimensions.MODID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Aliendimensions.MODID);

    // Exploration Tools & Procedurally Crafted Gear
    public static final DeferredItem<XenobiologyScannerItem> XENOBIOLOGY_SCANNER = ITEMS.registerItem(
            "xenobiology_scanner", XenobiologyScannerItem::new, new Item.Properties().stacksTo(1));

    public static final DeferredItem<RiftCatalystItem> RIFT_CATALYST = ITEMS.registerItem(
            "rift_catalyst", RiftCatalystItem::new, new Item.Properties().stacksTo(1));

    public static final DeferredItem<AlienSpawnEggItem> ALIEN_SPAWN_EGG = ITEMS.registerItem(
            "alien_spawn_egg", AlienSpawnEggItem::new, new Item.Properties().stacksTo(64));

    public static final DeferredItem<XenoBladeItem> XENO_BLADE = ITEMS.registerItem(
            "xeno_blade", XenoBladeItem::new, new Item.Properties().stacksTo(1));

    public static final DeferredItem<XenoPickaxeItem> XENO_PICKAXE = ITEMS.registerItem(
            "xeno_pickaxe", XenoPickaxeItem::new, new Item.Properties().stacksTo(1));

    public static final DeferredItem<XenoTonicItem> XENO_TONIC = ITEMS.registerItem(
            "xeno_tonic", XenoTonicItem::new, new Item.Properties().stacksTo(16));

    // Procedural Meat Cuts & Organ Products
    public static final DeferredItem<AlienMeatItem> RAW_ALIEN_STEAK = ITEMS.registerItem(
            "raw_alien_steak", p -> new AlienMeatItem(AlienMeatItem.CutType.STEAK, false, p), new Item.Properties().stacksTo(64));
    public static final DeferredItem<AlienMeatItem> COOKED_ALIEN_STEAK = ITEMS.registerItem(
            "cooked_alien_steak", p -> new AlienMeatItem(AlienMeatItem.CutType.STEAK, true, p), new Item.Properties().stacksTo(64));
    public static final DeferredItem<AlienMeatItem> RAW_ALIEN_CHOP = ITEMS.registerItem(
            "raw_alien_chop", p -> new AlienMeatItem(AlienMeatItem.CutType.CHOP, false, p), new Item.Properties().stacksTo(64));
    public static final DeferredItem<AlienMeatItem> COOKED_ALIEN_CHOP = ITEMS.registerItem(
            "cooked_alien_chop", p -> new AlienMeatItem(AlienMeatItem.CutType.CHOP, true, p), new Item.Properties().stacksTo(64));
    public static final DeferredItem<AlienMeatItem> RAW_ALIEN_FILET = ITEMS.registerItem(
            "raw_alien_filet", p -> new AlienMeatItem(AlienMeatItem.CutType.FILET, false, p), new Item.Properties().stacksTo(64));
    public static final DeferredItem<AlienMeatItem> COOKED_ALIEN_FILET = ITEMS.registerItem(
            "cooked_alien_filet", p -> new AlienMeatItem(AlienMeatItem.CutType.FILET, true, p), new Item.Properties().stacksTo(64));
    public static final DeferredItem<AlienMeatItem> RAW_ALIEN_HAUNCH = ITEMS.registerItem(
            "raw_alien_haunch", p -> new AlienMeatItem(AlienMeatItem.CutType.HAUNCH, false, p), new Item.Properties().stacksTo(64));
    public static final DeferredItem<AlienMeatItem> COOKED_ALIEN_HAUNCH = ITEMS.registerItem(
            "cooked_alien_haunch", p -> new AlienMeatItem(AlienMeatItem.CutType.HAUNCH, true, p), new Item.Properties().stacksTo(64));
    public static final DeferredItem<AlienMeatItem> RAW_ALIEN_MORSEL = ITEMS.registerItem(
            "raw_alien_morsel", p -> new AlienMeatItem(AlienMeatItem.CutType.MORSEL, false, p), new Item.Properties().stacksTo(64));
    public static final DeferredItem<AlienMeatItem> COOKED_ALIEN_MORSEL = ITEMS.registerItem(
            "cooked_alien_morsel", p -> new AlienMeatItem(AlienMeatItem.CutType.MORSEL, true, p), new Item.Properties().stacksTo(64));

    public static final DeferredItem<Item> ALIEN_CHITIN_PLATE = ITEMS.registerItem(
            "alien_chitin_plate", Item::new, new Item.Properties().stacksTo(64));
    public static final DeferredItem<Item> KAIJU_HEART_CORE = ITEMS.registerItem(
            "kaiju_heart_core", Item::new, new Item.Properties().stacksTo(1).fireResistant());

    // Primate Tribe Cultural Masks
    public static final DeferredItem<AlienMaskItem> PRIMATE_MASK_SHAMAN = ITEMS.registerItem(
            "primate_mask_shaman", p -> new AlienMaskItem(AlienMaskItem.MaskType.SHAMAN, p), new Item.Properties().stacksTo(1));
    public static final DeferredItem<AlienMaskItem> PRIMATE_MASK_WARRIOR = ITEMS.registerItem(
            "primate_mask_warrior", p -> new AlienMaskItem(AlienMaskItem.MaskType.WARRIOR, p), new Item.Properties().stacksTo(1));
    public static final DeferredItem<AlienMaskItem> PRIMATE_MASK_ELDER = ITEMS.registerItem(
            "primate_mask_elder", p -> new AlienMaskItem(AlienMaskItem.MaskType.ELDER, p), new Item.Properties().stacksTo(1));
    public static final DeferredItem<AlienMaskItem> PRIMATE_MASK_FORAGER = ITEMS.registerItem(
            "primate_mask_forager", p -> new AlienMaskItem(AlienMaskItem.MaskType.FORAGER, p), new Item.Properties().stacksTo(1));

    // Block Items
    public static final DeferredItem<BlockItem> ALIEN_TURF = ITEMS.registerSimpleBlockItem("alien_turf", ModBlocks.ALIEN_TURF);
    public static final DeferredItem<BlockItem> ALIEN_SOIL = ITEMS.registerSimpleBlockItem("alien_soil", ModBlocks.ALIEN_SOIL);
    public static final DeferredItem<BlockItem> ALIEN_STONE = ITEMS.registerSimpleBlockItem("alien_stone", ModBlocks.ALIEN_STONE);
    public static final DeferredItem<BlockItem> ALIEN_DEEP_STONE = ITEMS.registerSimpleBlockItem("alien_deep_stone", ModBlocks.ALIEN_DEEP_STONE);
    public static final DeferredItem<BlockItem> ALIEN_SAND = ITEMS.registerSimpleBlockItem("alien_sand", ModBlocks.ALIEN_SAND);
    public static final DeferredItem<BlockItem> ALIEN_CRYSTAL_BLOCK = ITEMS.registerSimpleBlockItem("alien_crystal_block", ModBlocks.ALIEN_CRYSTAL_BLOCK);
    public static final DeferredItem<BlockItem> ALIEN_CRYSTAL_SPIRE = ITEMS.registerSimpleBlockItem("alien_crystal_spire", ModBlocks.ALIEN_CRYSTAL_SPIRE);
    public static final DeferredItem<BlockItem> THERMAL_VENT = ITEMS.registerSimpleBlockItem("thermal_vent", ModBlocks.THERMAL_VENT);
    public static final DeferredItem<BlockItem> ORGANIC_DETRITUS = ITEMS.registerSimpleBlockItem("organic_detritus", ModBlocks.ORGANIC_DETRITUS);

    public static final DeferredItem<BlockItem> ALIEN_STEM = ITEMS.registerSimpleBlockItem("alien_stem", ModBlocks.ALIEN_STEM);
    public static final DeferredItem<BlockItem> ALIEN_CANOPY = ITEMS.registerSimpleBlockItem("alien_canopy", ModBlocks.ALIEN_CANOPY);
    public static final DeferredItem<BlockItem> ALIEN_CAP = ITEMS.registerSimpleBlockItem("alien_cap", ModBlocks.ALIEN_CAP);
    public static final DeferredItem<BlockItem> ALIEN_BULB = ITEMS.registerSimpleBlockItem("alien_bulb", ModBlocks.ALIEN_BULB);
    public static final DeferredItem<BlockItem> ALIEN_FROND = ITEMS.registerSimpleBlockItem("alien_frond", ModBlocks.ALIEN_FROND);
    public static final DeferredItem<BlockItem> ALIEN_SPORE_BLOOM = ITEMS.registerSimpleBlockItem("alien_spore_bloom", ModBlocks.ALIEN_SPORE_BLOOM);
    public static final DeferredItem<BlockItem> ALIEN_TENDRIL = ITEMS.registerSimpleBlockItem("alien_tendril", ModBlocks.ALIEN_TENDRIL);
    public static final DeferredItem<BlockItem> ALIEN_REED = ITEMS.registerSimpleBlockItem("alien_reed", ModBlocks.ALIEN_REED);
    public static final DeferredItem<BlockItem> ALIEN_GLOW_MOSS = ITEMS.registerSimpleBlockItem("alien_glow_moss", ModBlocks.ALIEN_GLOW_MOSS);
    public static final DeferredItem<BlockItem> ALIEN_TALL_REED = ITEMS.registerSimpleBlockItem("alien_tall_reed", ModBlocks.ALIEN_TALL_REED);
    public static final DeferredItem<BlockItem> ALIEN_FRUITING_SHRUB = ITEMS.registerSimpleBlockItem("alien_fruiting_shrub", ModBlocks.ALIEN_FRUITING_SHRUB);
    public static final DeferredItem<BlockItem> ALIEN_HANGING_CLUSTER = ITEMS.registerSimpleBlockItem("alien_hanging_cluster", ModBlocks.ALIEN_HANGING_CLUSTER);
    public static final DeferredItem<BlockItem> ALIEN_LUM_FERN = ITEMS.registerSimpleBlockItem("alien_lum_fern", ModBlocks.ALIEN_LUM_FERN);

    public static final DeferredItem<BlockItem> CARNIVOROUS_TRAP = ITEMS.registerSimpleBlockItem("carnivorous_trap", ModBlocks.CARNIVOROUS_TRAP);
    public static final DeferredItem<BlockItem> MYCELIAL_SPORE_POD = ITEMS.registerSimpleBlockItem("mycelial_spore_pod", ModBlocks.MYCELIAL_SPORE_POD);
    public static final DeferredItem<BlockItem> ALIEN_FUNGAL_SHELF = ITEMS.registerSimpleBlockItem("alien_fungal_shelf", ModBlocks.ALIEN_FUNGAL_SHELF);
    public static final DeferredItem<BlockItem> ALIEN_BONE_FOSSIL = ITEMS.registerSimpleBlockItem("alien_bone_fossil", ModBlocks.ALIEN_BONE_FOSSIL);
    public static final DeferredItem<BlockItem> ALIEN_PLANKS = ITEMS.registerSimpleBlockItem("alien_planks", ModBlocks.ALIEN_PLANKS);
    public static final DeferredItem<BlockItem> ALIEN_BRICKS = ITEMS.registerSimpleBlockItem("alien_bricks", ModBlocks.ALIEN_BRICKS);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> ALIEN_TAB = CREATIVE_TABS.register("alien_tab",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.aliendimensions"))
                    .withTabsBefore(CreativeModeTabs.COMBAT)
                    .icon(() -> XENOBIOLOGY_SCANNER.get().getDefaultInstance())
                    .displayItems((params, output) -> {
                        output.accept(XENOBIOLOGY_SCANNER.get());
                        output.accept(RIFT_CATALYST.get());
                        output.accept(XENO_BLADE.get());
                        output.accept(XENO_PICKAXE.get());
                        output.accept(XENO_TONIC.get());
                        output.accept(RAW_ALIEN_STEAK.get());
                        output.accept(COOKED_ALIEN_STEAK.get());
                        output.accept(RAW_ALIEN_CHOP.get());
                        output.accept(COOKED_ALIEN_CHOP.get());
                        output.accept(RAW_ALIEN_FILET.get());
                        output.accept(COOKED_ALIEN_FILET.get());
                        output.accept(RAW_ALIEN_HAUNCH.get());
                        output.accept(COOKED_ALIEN_HAUNCH.get());
                        output.accept(RAW_ALIEN_MORSEL.get());
                        output.accept(COOKED_ALIEN_MORSEL.get());
                        output.accept(ALIEN_CHITIN_PLATE.get());
                        output.accept(KAIJU_HEART_CORE.get());
                        output.accept(PRIMATE_MASK_SHAMAN.get());
                        output.accept(PRIMATE_MASK_WARRIOR.get());
                        output.accept(PRIMATE_MASK_ELDER.get());
                        output.accept(PRIMATE_MASK_FORAGER.get());

                        // Pre-signed example codices ready to throw into any Nether Portal!
                        output.accept(createCodexBook("Vespera Prime", "Dr. Aris Thorne",
                                "Deep twilight beneath a red star. Umbrella canopies glow over herding grazers and chitinous sifters."));
                        output.accept(createCodexBook("Aerolith Horizon", "Dr. Lyra Vance",
                                "Low-gravity floating islands drifting beneath a ringed gas giant. Gliders ride warm spore updrafts."));
                        output.accept(createCodexBook("Sulfur Caldera VII", "Xenobiology Corps",
                                "Ancient karst spires and hydrothermal chimneys where armored megafauna and commensals thrive."));

                        output.accept(CARNIVOROUS_TRAP.get());
                        output.accept(MYCELIAL_SPORE_POD.get());
                        output.accept(ALIEN_FUNGAL_SHELF.get());
                        output.accept(ALIEN_CRYSTAL_SPIRE.get());
                        output.accept(ALIEN_BONE_FOSSIL.get());
                        output.accept(ALIEN_TURF.get());
                        output.accept(ALIEN_SOIL.get());
                        output.accept(ALIEN_STONE.get());
                        output.accept(ALIEN_DEEP_STONE.get());
                        output.accept(ALIEN_SAND.get());
                        output.accept(ALIEN_CRYSTAL_BLOCK.get());
                        output.accept(THERMAL_VENT.get());
                        output.accept(ORGANIC_DETRITUS.get());
                        output.accept(ALIEN_STEM.get());
                        output.accept(ALIEN_PLANKS.get());
                        output.accept(ALIEN_BRICKS.get());
                        output.accept(ALIEN_CANOPY.get());
                        output.accept(ALIEN_CAP.get());
                        output.accept(ALIEN_BULB.get());
                        output.accept(ALIEN_FROND.get());
                        output.accept(ALIEN_SPORE_BLOOM.get());
                        output.accept(ALIEN_TENDRIL.get());
                        output.accept(ALIEN_REED.get());
                        output.accept(ALIEN_GLOW_MOSS.get());
                        output.accept(ALIEN_TALL_REED.get());
                        output.accept(ALIEN_FRUITING_SHRUB.get());
                        output.accept(ALIEN_HANGING_CLUSTER.get());
                        output.accept(ALIEN_LUM_FERN.get());
                    }).build());

    private static ItemStack createCodexBook(String title, String author, String text) {
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        WrittenBookContent content = new WrittenBookContent(
                Filterable.passThrough(title),
                author,
                0,
                List.of(Filterable.passThrough(Component.literal(text))),
                true
        );
        book.set(DataComponents.WRITTEN_BOOK_CONTENT, content);
        return book;
    }

    private ModItems() {}
}
