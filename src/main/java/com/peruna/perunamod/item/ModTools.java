package com.peruna.perunamod.item;

import com.peruna.perunamod.Peruna;
import com.peruna.perunamod.util.ModTags;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModTools {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Peruna.MODID);

    public static final ToolMaterial BRONZE_MATERIAL = new ToolMaterial(
            ModTags.Blocks.INCORRECT_FOR_BRONZE_TOOL,
            400,
            7f,
            2f,
            22,
            ModTags.Items.BRONZE_INGOTS
    );

    public static final DeferredItem<Item> BRONZE_SWORD = ITEMS.registerItem(
            "bronze_sword",
            props -> new Item(props.sword(BRONZE_MATERIAL, 3.0f, -1.0f))
    );
    public static final DeferredItem<Item> BRONZE_SHOVEL = ITEMS.registerItem(
            "bronze_shovel",
            props -> new ShovelItem(BRONZE_MATERIAL, 0.0f, -3.0f, props)
    );
    public static final DeferredItem<Item> BRONZE_HOE = ITEMS.registerItem(
            "bronze_hoe",
            props -> new HoeItem(BRONZE_MATERIAL, 0.0f, -1.0f, props)
    );
    public static final DeferredItem<Item> BRONZE_AXE = ITEMS.registerItem(
            "bronze_axe",
            props -> new AxeItem(BRONZE_MATERIAL, 2.0f, -3.1f, props)
    );
    public static final DeferredItem<Item> BRONZE_PICKAXE = ITEMS.registerItem(
            "bronze_pickaxe",
            props -> new Item(props.pickaxe(BRONZE_MATERIAL, 2.0f, -1.0f))
    );

    public static final ToolMaterial CELESTIAL_BRONZE_MATERIAL = new ToolMaterial(
            ModTags.Blocks.INCORRECT_FOR_CELESTIAL_BRONZE_TOOL,
            800,
            14f,
            4f,
            30,
            ModTags.Items.CELESTIAL_BRONZE_INGOTS
    );

    public static final DeferredItem<Item> CELESTIAL_BRONZE_SWORD = ITEMS.registerItem(
            "celestial_bronze_sword",
            props -> new Item(props.sword(CELESTIAL_BRONZE_MATERIAL, 6.0f, -2.0f))
    );
    public static final DeferredItem<Item> CELESTIAL_BRONZE_SHOVEL = ITEMS.registerItem(
            "celestial_bronze_shovel",
            props -> new ShovelItem(CELESTIAL_BRONZE_MATERIAL, 0.0f, -3.0f, props)
    );
    public static final DeferredItem<Item> CELESTIAL_BRONZE_HOE = ITEMS.registerItem(
            "celestial_bronze_hoe",
            props -> new HoeItem(CELESTIAL_BRONZE_MATERIAL, 0.0f, 0.0f, props)
    );
    public static final DeferredItem<Item> CELESTIAL_BRONZE_AXE = ITEMS.registerItem(
            "celestial_bronze_axe",
            props -> new AxeItem(CELESTIAL_BRONZE_MATERIAL, 8.0f, -3.0f, props)
    );
    public static final DeferredItem<Item> CELESTIAL_BRONZE_PICKAXE = ITEMS.registerItem(
            "celestial_bronze_pickaxe",
            props -> new Item(props.pickaxe(CELESTIAL_BRONZE_MATERIAL, 2.0f, -2.8f))
    );

}
