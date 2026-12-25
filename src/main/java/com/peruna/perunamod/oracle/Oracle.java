package com.peruna.perunamod.oracle;

import com.google.common.collect.ImmutableSet;
import com.peruna.perunamod.Peruna;
import com.peruna.perunamod.altar.Altar;
import com.peruna.perunamod.castingpot.CastingPot;
import com.peruna.perunamod.forge.MythicForge;
import com.peruna.perunamod.item.ModItems;
import com.peruna.perunamod.realm.SacredOak;
import com.peruna.perunamod.sacredsite.SacredSite;
import java.util.List;
import java.util.Set;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerTrades.ItemListing;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.BasicItemListing;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.village.VillagerTradesEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The Oracle: a villager who works at an altar and trades in things the rest of a village has no use for. */
public final class Oracle {
    private static final DeferredRegister<PoiType> POI_TYPES = DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE, Peruna.MODID);
    private static final DeferredRegister<VillagerProfession> PROFESSIONS = DeferredRegister.create(Registries.VILLAGER_PROFESSION, Peruna.MODID);

    // One Oracle to an altar, whichever god it is for. The acquirable_job_site tag is what lets a jobless villager claim it.
    static final DeferredHolder<PoiType, PoiType> ALTAR = POI_TYPES.register("oracle",
            () -> new PoiType(Set.copyOf(Altar.ALTAR.get().getStateDefinition().getPossibleStates()), 1, 1));

    static final DeferredHolder<VillagerProfession, VillagerProfession> ORACLE = PROFESSIONS.register("oracle",
            () -> new VillagerProfession(Component.translatable("entity.minecraft.villager.peruna.oracle"),
                    site -> site.is(ALTAR.getKey()), site -> site.is(ALTAR.getKey()), ImmutableSet.of(), ImmutableSet.of(), SoundEvents.VILLAGER_WORK_CLERIC));

    /** A villager offers two of these per level, picked at random. */
    private static void addTrades(VillagerTradesEvent event) {
        if (event.getType() != ORACLE.getKey()) return;
        var trades = event.getTrades();
        trades.get(1).addAll(List.of(
                buys(Items.BEEF, 10, 16, 2),
                buys(Items.WHEAT, 20, 16, 2),
                sells(2, Items.HONEYCOMB, 3, 12, 1)));
        trades.get(2).addAll(List.of(
                buys(ModItems.BRONZE, 4, 12, 10),
                sells(8, CastingPot.CASTING_POT, 1, 3, 10),
                sells(6, Items.NAUTILUS_SHELL, 1, 6, 5)));
        trades.get(3).addAll(List.of(
                sells(5, Items.PHANTOM_MEMBRANE, 2, 12, 10),
                sells(6, ModItems.AMBROSIA, 1, 6, 10),
                sells(12, SacredOak.SAPLING, 1, 4, 15)));
        trades.get(4).addAll(List.of(
                sells(36, SacredSite.LOGOS, 1, 2, 30),
                sells(16, ModItems.DIVINE_AMBROSIA, 1, 4, 15)));
        trades.get(5).addAll(List.of(
                sells(48, Items.HEART_OF_THE_SEA, 1, 1, 30),
                sells(24, MythicForge.FORGE_TEMPLATE, 1, 3, 30)));
    }

    private static ItemListing buys(ItemLike item, int count, int uses, int xp) {
        return new BasicItemListing(new ItemStack(item, count), new ItemStack(Items.EMERALD), uses, xp, 0.05F);
    }

    private static ItemListing sells(int emeralds, ItemLike item, int count, int uses, int xp) {
        return new BasicItemListing(emeralds, new ItemStack(item, count), uses, xp, 0.05F);
    }

    public static void register(IEventBus modEventBus) {
        POI_TYPES.register(modEventBus);
        PROFESSIONS.register(modEventBus);
        NeoForge.EVENT_BUS.addListener(Oracle::addTrades);
        OracleTests.register(modEventBus);
    }

    private Oracle() {}
}
