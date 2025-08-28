package com.peruna.perunamod.item;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.neoforged.neoforge.registries.DeferredItem;

public class Consumables {
    //this is divine ambrosia but to lazy to go through and update all the files due to fairly tight coupling of them and the mess
    //so to sum it up to lazy ;)
    public static final DeferredItem<Item> CONSUMABLE = ModItems.ITEMS.registerSimpleItem(
            "consumable",
            new Item.Properties()
                .food(new FoodProperties.Builder()
                        .nutrition(3)
                        .saturationModifier(0.5f)
                        .alwaysEdible()
                        .build()
                )
                .component(
                DataComponents.CONSUMABLE,
                Consumable.builder()
                        .consumeSeconds(2f)
                        .onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(MobEffects.SATURATION, 200, 5)))
                        .onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1)))
                        .onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(MobEffects.HEALTH_BOOST, 200, 0)))
                        .onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(MobEffects.HASTE, 200, 0)))
                        .build()
                )
    );
}
