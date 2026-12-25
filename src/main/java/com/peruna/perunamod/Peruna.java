package com.peruna.perunamod;

import com.peruna.perunamod.altar.Altar;
import com.peruna.perunamod.arena.Arena;
import com.peruna.perunamod.block.ModBlocks;
import com.peruna.perunamod.boat.BronzeBoats;
import com.peruna.perunamod.castingpot.CastingPot;
import com.peruna.perunamod.forge.MythicForge;
import com.peruna.perunamod.godarmour.GodArmour;
import com.peruna.perunamod.golem.BronzeGolems;
import com.peruna.perunamod.hero.Heroes;
import com.peruna.perunamod.item.ModArmour;
import com.peruna.perunamod.item.ModCreativeModTabs;
import com.peruna.perunamod.item.ModItems;
import com.peruna.perunamod.item.ModTools;
import com.peruna.perunamod.magic.Magic;
import com.peruna.perunamod.oracle.Oracle;
import com.peruna.perunamod.realm.Realm;
import com.peruna.perunamod.realm.SacredOak;
import com.peruna.perunamod.sacredsite.SacredSite;
import com.mojang.logging.LogUtils;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import org.slf4j.Logger;

// The value here should match an entry in the META-INF/neoforge.mods.toml file
@Mod(Peruna.MODID)
public class Peruna {
    public static final String MODID = "peruna";
    public static final Logger LOGGER = LogUtils.getLogger();

    public Peruna(IEventBus modEventBus) {
        ModCreativeModTabs.register(modEventBus);

        ModItems.register(modEventBus);
        ModBlocks.register(modEventBus);
        ModTools.ITEMS.register(modEventBus);
        ModArmour.ITEMS.register(modEventBus);
        CastingPot.register(modEventBus);
        Realm.register(modEventBus);
        SacredSite.register(modEventBus);
        MythicForge.register(modEventBus);
        GodArmour.register(modEventBus);
        SacredOak.register(modEventBus);
        Altar.register(modEventBus);
        Oracle.register(modEventBus);
        BronzeBoats.register(modEventBus);
        BronzeGolems.register(modEventBus);
        Heroes.register(modEventBus);
        Magic.register(modEventBus);
        Arena.register(modEventBus);

        modEventBus.addListener(this::addCreative);
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if(event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(ModItems.BRONZE);
            event.accept(ModItems.BRONZEN);
            event.accept(ModItems.CELESTIAL_BRONZE);
        }
        if(event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) {
            event.accept(ModBlocks.BRONZE_BLOCK);
        }
    }
}
