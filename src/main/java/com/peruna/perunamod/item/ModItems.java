package com.peruna.perunamod.item;

import com.peruna.perunamod.Peruna;
import net.minecraft.Util;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;

import static com.peruna.perunamod.item.ModFoodProperties.AMBROSIA;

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

    public static final DeferredItem<Item> AMBROSIA =
            ITEMS.register("ambrosia" ,
                    //important to remember to add the .food(ModFoodProperties.WHATEVER)
                    rl -> new Item(new Item.Properties().food(ModFoodProperties.AMBROSIA)
                            .setId(ResourceKey.create(Registries.ITEM, rl))));

    public static final DeferredItem<Item> CONSUMABLE = Consumables.CONSUMABLE;

    public static void register(IEventBus eventBus){
        ITEMS.register(eventBus);
    }
}
