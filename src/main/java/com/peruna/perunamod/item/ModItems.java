package com.peruna.perunamod.item;

import com.peruna.perunamod.Peruna;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Peruna.MODID);

    public static final DeferredItem<Item> BRONZE =
            ITEMS.register("bronze", rl ->
                    new Item(new Item.Properties()
                            .setId(ResourceKey.create(Registries.ITEM, rl))
                    )
            );

    public static final DeferredItem<Item> BRONZEN =
            ITEMS.register("bronzen" ,
                    rl -> new Item(new Item.Properties()
                            .setId(ResourceKey.create(Registries.ITEM, rl)))
            );

    public static final DeferredItem<Item> CELESTIAL_BRONZE =
            ITEMS.register("celestial_bronze" ,
                    rl -> new Item(new Item.Properties()
                            .setId(ResourceKey.create(Registries.ITEM, rl)))
                    );

    public static final DeferredItem<Item> AMBROSIA =
            ITEMS.register("ambrosia" ,
                    //important to remember to add the .food(ModFoodProperties.WHATEVER)
                    rl -> new Item(new Item.Properties().food(ModFoodProperties.AMBROSIA)
                            .setId(ResourceKey.create(Registries.ITEM, rl))));

    public static final DeferredItem<Item> DIVINE_AMBROSIA = ITEMS.registerSimpleItem(
            "divine_ambrosia",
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

    public static void register(IEventBus eventBus){
        ITEMS.register(eventBus);
    }
}
