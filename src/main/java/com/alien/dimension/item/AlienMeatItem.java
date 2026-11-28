package com.alien.dimension.item;

import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;

public class AlienMeatItem extends Item {
    public enum CutType {
        STEAK, CHOP, FILET, HAUNCH, MORSEL
    }

    private final CutType cutType;
    private final boolean cooked;

    public AlienMeatItem(CutType cutType, boolean cooked, Properties properties) {
        super(properties.food(createFoodProperties(cutType, cooked)));
        this.cutType = cutType;
        this.cooked = cooked;
    }

    public CutType getCutType() {
        return cutType;
    }

    public boolean isCooked() {
        return cooked;
    }

    private static FoodProperties createFoodProperties(CutType cutType, boolean cooked) {
        int nutrition = switch (cutType) {
            case MORSEL -> cooked ? 3 : 1;
            case FILET -> cooked ? 6 : 2;
            case CHOP -> cooked ? 7 : 3;
            case STEAK -> cooked ? 8 : 3;
            case HAUNCH -> cooked ? 10 : 4;
        };
        float saturation = cooked ? 0.8f : 0.3f;

        FoodProperties.Builder builder = new FoodProperties.Builder()
                .nutrition(nutrition)
                .saturationModifier(saturation);
        if (cooked) {
            builder.fast();
        }
        return builder.build();
    }
}
