package com.peruna.perunamod.item;

import com.peruna.perunamod.Peruna;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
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

    public static final DeferredItem<Item> AMBROSIA =
            ITEMS.register("ambrosia" ,
                    //important to remember to add the .food(ModFoodProperties.WHATEVER)
                    rl -> new Item(new Item.Properties().food(ModFoodProperties.AMBROSIA)
                            .setId(ResourceKey.create(Registries.ITEM, rl))));

    public static final DeferredItem<Item> CONSUMABLE = Consumables.CONSUMABLE;

    public static final DeferredItem<Item> BRONZE_SWORD = ModTools.BRONZE_SWORD;
    public static final DeferredItem<Item> BRONZE_SHOVEL = ModTools.BRONZE_SHOVEL;
    public static final DeferredItem<Item> BRONZE_HOE = ModTools.BRONZE_HOE;
    public static final DeferredItem<Item> BRONZE_PICKAXE = ModTools.BRONZE_PICKAXE;
    public static final DeferredItem<Item> BRONZE_AXE = ModTools.BRONZE_AXE;

    public static final DeferredItem<Item> BRONZE_HELMET = ModArmour.BRONZE_HELMET;
    public static final DeferredItem<Item> BRONZE_CHESTPLATE = ModArmour.BRONZE_CHESTPLATE;
    public static final DeferredItem<Item> BRONZE_LEGGINGS = ModArmour.BRONZE_LEGGINGS;
    public static final DeferredItem<Item> BRONZE_BOOTS = ModArmour.BRONZE_BOOTS;

    public static void register(IEventBus eventBus){
        ITEMS.register(eventBus);
    }
}
