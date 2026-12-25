package com.peruna.perunamod.item;

import com.peruna.perunamod.altar.Altar;
import com.peruna.perunamod.arena.Arena;
import com.peruna.perunamod.Peruna;
import com.peruna.perunamod.block.ModBlocks;
import com.peruna.perunamod.castingpot.CastingPot;
import com.peruna.perunamod.forge.MythicForge;
import com.peruna.perunamod.godarmour.GodArmour;
import com.peruna.perunamod.godarmour.GodWeapons;
import com.peruna.perunamod.realm.SacredOak;
import com.peruna.perunamod.sacredsite.SacredSite;
import com.peruna.perunamod.boat.BronzeBoats;
import com.peruna.perunamod.golem.BronzeGolems;
import com.peruna.perunamod.magic.Magic;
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
                        //Food
                        output.accept(ModItems.AMBROSIA);
                        // Bronze
                        output.accept(CastingPot.CASTING_POT);
                        output.accept(ModItems.BRONZE);
                        output.accept(ModItems.BRONZEN);
                        output.accept(ModBlocks.BRONZE_BLOCK);
                        output.accept(ModTools.BRONZE_SWORD);
                        output.accept(ModTools.BRONZE_SHOVEL);
                        output.accept(ModTools.BRONZE_PICKAXE);
                        output.accept(ModTools.BRONZE_AXE);
                        output.accept(ModTools.BRONZE_HOE);
                        output.accept(ModItems.DIVINE_AMBROSIA);
                        output.accept(ModArmour.BRONZE_HELMET);
                        output.accept(ModArmour.BRONZE_CHESTPLATE);
                        output.accept(ModArmour.BRONZE_LEGGINGS);
                        output.accept(ModArmour.BRONZE_BOOTS);
                        //Celestial Bronze
                        output.accept(ModItems.CELESTIAL_BRONZE);
                        output.accept(SacredSite.LOGOS);
                        output.accept(MythicForge.FORGE_TEMPLATE);
                        output.accept(SacredSite.CELESTIAL_BRONZE_COMPASS);
                        output.accept(ModArmour.CELESTIAL_BRONZE_HELMET);
                        output.accept(ModArmour.CELESTIAL_BRONZE_CHESTPLATE);
                        output.accept(ModArmour.CELESTIAL_BRONZE_LEGGINGS);
                        output.accept(ModArmour.CELESTIAL_BRONZE_BOOTS);
                        output.accept(ModTools.CELESTIAL_BRONZE_SWORD);
                        output.accept(ModTools.CELESTIAL_BRONZE_SHOVEL);
                        output.accept(ModTools.CELESTIAL_BRONZE_PICKAXE);
                        output.accept(ModTools.CELESTIAL_BRONZE_AXE);
                        output.accept(ModTools.CELESTIAL_BRONZE_HOE);
                        //God weapons
                        output.accept(GodWeapons.PERUN_AXE);
                        output.accept(GodWeapons.POSEIDON_TRIDENT);
                        output.accept(GodWeapons.SVAROG_HAMMER);
                        //God armour
                        output.accept(GodArmour.POSEIDON_HELMET);
                        output.accept(GodArmour.POSEIDON_CHESTPLATE);
                        output.accept(GodArmour.POSEIDON_LEGGINGS);
                        output.accept(GodArmour.POSEIDON_BOOTS);
                        output.accept(GodArmour.SVAROG_HELMET);
                        output.accept(GodArmour.SVAROG_CHESTPLATE);
                        output.accept(GodArmour.SVAROG_LEGGINGS);
                        output.accept(GodArmour.SVAROG_BOOTS);
                        output.accept(GodArmour.SHARD_OF_PERUNA);
                        output.accept(GodArmour.PERUN_HELMET);
                        output.accept(GodArmour.PERUN_CHESTPLATE);
                        output.accept(GodArmour.PERUN_LEGGINGS);
                        output.accept(GodArmour.PERUN_BOOTS);
                        output.accept(GodArmour.SUN_DISC);
                        output.accept(GodArmour.RA_HELMET);
                        output.accept(GodArmour.RA_CHESTPLATE);
                        output.accept(GodArmour.RA_LEGGINGS);
                        output.accept(GodArmour.RA_BOOTS);
                        output.accept(GodArmour.MOON_DISC);
                        output.accept(GodArmour.KHONSU_HELMET);
                        output.accept(GodArmour.KHONSU_CHESTPLATE);
                        output.accept(GodArmour.KHONSU_LEGGINGS);
                        output.accept(GodArmour.KHONSU_BOOTS);
                        output.accept(GodArmour.MISTLETOE);
                        output.accept(GodArmour.LOKI_HELMET);
                        output.accept(GodArmour.LOKI_CHESTPLATE);
                        output.accept(GodArmour.LOKI_LEGGINGS);
                        output.accept(GodArmour.LOKI_BOOTS);
                        output.accept(Altar.ALTAR);
                        output.accept(Arena.GONG);
                        output.accept(SacredOak.LOG);
                        output.accept(SacredOak.IDOL);
                        output.accept(SacredOak.PLANKS);
                        output.accept(SacredOak.LEAVES);
                        output.accept(SacredOak.SAPLING);
                        //Boats and helpers
                        output.accept(BronzeBoats.BRONZE_BOAT_ITEM);
                        output.accept(BronzeGolems.BRONZE_GOLEM_ITEM);
                        //Magic
                        output.accept(Magic.GEM_CARVER);
                        output.accept(Magic.BRONZE_STAFF);
                        output.accept(Magic.CELESTIAL_BRONZE_STAFF);
                        Magic.addGems(itemDisplayParameters.holders(), output);
                    })).build());

    public static void register(IEventBus eventBus){
        CREATIVE_MODE_TAB.register(eventBus);
    }
}