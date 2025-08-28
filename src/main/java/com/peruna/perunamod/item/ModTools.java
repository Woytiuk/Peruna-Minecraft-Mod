package com.peruna.perunamod.item;

import com.peruna.perunamod.Peruna;
import com.peruna.perunamod.util.ModTags;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.common.Tags;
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
            Tags.Items.INGOTS_COPPER
    );

    public static final DeferredItem<Item> BRONZE_SWORD = ModItems.ITEMS.registerItem(
            "bronze_sword",
            props -> new Item(
                    props.sword(
                            BRONZE_MATERIAL,
                            3.0f,
                            -1.0f
                    )
            )
    );
    public static final DeferredItem<Item> BRONZE_SHOVEL = ModItems.ITEMS.registerItem(
            "bronze_shovel",
            props -> new ShovelItem(BRONZE_MATERIAL, 0.0f, 3.0f, props)
    );
    public static final DeferredItem<Item> BRONZE_HOE = ModItems.ITEMS.registerItem(
            "bronze_hoe",
            props -> new HoeItem(BRONZE_MATERIAL, 0.0f, 3.0f, props)
    );
    public static final DeferredItem<Item> BRONZE_AXE = ModItems.ITEMS.registerItem(
            "bronze_axe",
            props -> new AxeItem(BRONZE_MATERIAL, 2.0f, 3.0f, props)
    );
    public static final DeferredItem<Item> BRONZE_PICKAXE = ModItems.ITEMS.registerItem(
            "bronze_pickaxe",
            props -> new Item(
                    props.pickaxe(
                            BRONZE_MATERIAL,
                            2.0f,
                            -1.0f
                    )
            )
    );



}
