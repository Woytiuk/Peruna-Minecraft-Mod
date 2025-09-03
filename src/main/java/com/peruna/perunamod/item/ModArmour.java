package com.peruna.perunamod.item;

import com.peruna.perunamod.Peruna;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.equipment.*;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;

public class ModArmour {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Peruna.MODID);

    // 1) Build the defense map in a static initializer
    private static final EnumMap<ArmorType, Integer> BRONZE_DEFENSE = new EnumMap<>(ArmorType.class);
    static {
        BRONZE_DEFENSE.put(ArmorType.BOOTS, 2);
        BRONZE_DEFENSE.put(ArmorType.LEGGINGS, 4);
        BRONZE_DEFENSE.put(ArmorType.CHESTPLATE, 6);
        BRONZE_DEFENSE.put(ArmorType.HELMET, 2);
    }

    // 2) The ArmorMaterial
    public static final ArmorMaterial BRONZE_ARMOR_MATERIAL = new ArmorMaterial(
            15,                                  // durability multiplier
            BRONZE_DEFENSE,                      // per-slot defense
            15,                                  // enchantability
            SoundEvents.ARMOR_EQUIP_GENERIC,     // equip sound
            0.0F,                                // toughness
            0.0F,                                // knockback resistance
            TagKey.create(Registries.ITEM,
                    ResourceLocation.fromNamespaceAndPath("c", "ingots/bronze")), // repair tag
            ResourceKey.create(EquipmentAssets.ROOT_ID,
                    ResourceLocation.fromNamespaceAndPath("peruna", "bronze"))    // equipment asset key
    );

    // 3) Items (example: helmet)
    public static final DeferredItem<Item> BRONZE_HELMET = ITEMS.registerItem(
            "bronze_helmet",
            props -> new Item(props.humanoidArmor(BRONZE_ARMOR_MATERIAL, ArmorType.HELMET))
    );
    public static final DeferredItem<Item> BRONZE_CHESTPLATE = ITEMS.registerItem(
            "bronze_chestplate",
            props -> new Item(props.humanoidArmor(BRONZE_ARMOR_MATERIAL, ArmorType.CHESTPLATE))
    );
    public static final DeferredItem<Item> BRONZE_LEGGINGS = ITEMS.registerItem(
            "bronze_leggings",
            props -> new Item(props.humanoidArmor(BRONZE_ARMOR_MATERIAL, ArmorType.LEGGINGS))
    );
    public static final DeferredItem<Item> BRONZE_BOOTS = ITEMS.registerItem(
            "bronze_boots",
            props -> new Item(props.humanoidArmor(BRONZE_ARMOR_MATERIAL, ArmorType.BOOTS))
    );
}
