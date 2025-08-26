package com.peruna.perunamod.item;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;

public class ModFoodProperties {
    public static final FoodProperties AMBROSIA = new FoodProperties.Builder().nutrition(5).saturationModifier(1.0f)
            //.onConsume(() -> new MobEffectInstance(MobEffects.HEALTH_BOOST, 400), 0.5)
            .build();
}
