package com.peruna.perunamod.sacredsite;

import com.peruna.perunamod.Peruna;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registers what the Sacred site feature adds: Logos and the compass that finds the site. */
public final class SacredSite {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Peruna.MODID);

    public static final DeferredItem<Item> LOGOS = ITEMS.registerSimpleItem("logos");

    public static final DeferredItem<CelestialBronzeCompassItem> CELESTIAL_BRONZE_COMPASS =
            ITEMS.registerItem("celestial_bronze_compass", CelestialBronzeCompassItem::new, new Item.Properties().stacksTo(1));

    /** Structures the compass points at; data/peruna/tags/worldgen/structure/sacred_site.json. */
    public static final TagKey<Structure> SACRED_SITE_TAG =
            TagKey.create(Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath(Peruna.MODID, "sacred_site"));

    public static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
    }

    private SacredSite() {}
}
