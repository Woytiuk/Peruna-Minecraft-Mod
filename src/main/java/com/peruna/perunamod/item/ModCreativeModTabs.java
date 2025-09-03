package com.peruna.perunamod.item;

import com.peruna.perunamod.Peruna;
import com.peruna.perunamod.block.ModBlocks;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public class ModCreativeModTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TAB =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Peruna.MODID);

    public static final Supplier<CreativeModeTab> PERUNA_CREATIVE_MOD_TAB = CREATIVE_MODE_TAB.register("peruna_creative_mode_tab",
            () -> CreativeModeTab.builder().icon(() -> new ItemStack(ModItems.BRONZE.get())).title(Component.translatable("creativetab.perunamod.peruna_items"))
                    .displayItems(((itemDisplayParameters, output) -> {
                        output.accept(ModItems.BRONZE);
                        output.accept(ModItems.BRONZEN);
                        output.accept(ModBlocks.BRONZE_BLOCK);
                        output.accept(ModItems.AMBROSIA);
                        output.accept(ModItems.BRONZE_SWORD);
                        output.accept(ModItems.BRONZE_SHOVEL);
                        output.accept(ModItems.BRONZE_PICKAXE);
                        output.accept(ModItems.BRONZE_AXE);
                        output.accept(ModItems.BRONZE_HOE);
                        output.accept(ModItems.CONSUMABLE);
                        output.accept(ModItems.BRONZE_HELMET);
                        output.accept(ModItems.BRONZE_CHESTPLATE);
                        output.accept(ModItems.BRONZE_LEGGINGS);
                        output.accept(ModItems.BRONZE_BOOTS);
                    })).build());

    public static void register(IEventBus eventBus){
        CREATIVE_MODE_TAB.register(eventBus);
    }
}
