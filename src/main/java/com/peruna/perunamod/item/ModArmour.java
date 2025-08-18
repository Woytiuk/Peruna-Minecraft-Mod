package com.peruna.perunamod.item;

import com.peruna.perunamod.Peruna;
import net.minecraft.Util;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.extensions.IDataComponentMapBuilderExtensions;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;

public class ModArmour {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Peruna.MODID);

    public static final ArmorMaterial BRONZE_ARMOUR_MATERIAL= new ArmorMaterial(
            15,
            Util.make(new EnumMap<>(ArmorType.class), map -> {
                //map.put(ArmorItem.Type.BOOTS, 2);
                //map.put(ArmorItem.Type.LEGGINGS, 4);
                //map.put(ArmorItem.Type.CHESTPLATE, 6);
                //map.put(ArmorItem.Type.HELMET, 2);
                //map.put(ArmorItem.Type.BODY, 4);
            }),
            20,
            SoundEvents.ARMOR_EQUIP_IRON,
            0,
            0,
            Tags.Items.INGOTS_IRON,
            ResourceKey.create(EquipmentAssets.ROOT_ID, ResourceLocation.fromNamespaceAndPath("peruna", "bronze"))
    );
    public static final DeferredItem<Item> BRONZE_HELM = ITEMS.registerItem(
            "bronze_helm",
            props -> new Item(
                    props.humanoidArmor(
                            BRONZE_ARMOUR_MATERIAL,
                            ArmorType.HELMET
                    )
            )
    );
    public static final DeferredItem<Item> BRONZE_CHEST = ITEMS.registerItem(
            "bronze_chestplate",
            props -> new Item(
                    props.humanoidArmor(
                            BRONZE_ARMOUR_MATERIAL,
                            ArmorType.CHESTPLATE)
            )
    );
    public static final DeferredItem<Item> BRONZE_LEGS = ITEMS.registerItem(
            "bronze_leggings",
            props -> new Item(
                    props.humanoidArmor(
                            BRONZE_ARMOUR_MATERIAL,
                            ArmorType.LEGGINGS)
            )
    );
    public static final DeferredItem<Item> BRONZE_BOOTS = ITEMS.registerItem(
            "bronze_boots",
            props -> new Item(
                    props.humanoidArmor(
                            BRONZE_ARMOUR_MATERIAL,
                            ArmorType.BOOTS)
            )
    );


}
