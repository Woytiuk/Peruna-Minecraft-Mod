package com.peruna.perunamod.boat;

import com.peruna.perunamod.Peruna;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BoatItem;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registers the bronze boat. How it moves is in {@link BronzeBoat}. */
public final class BronzeBoats {
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Peruna.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Peruna.MODID);

    // the same size as a vanilla boat
    public static final DeferredHolder<EntityType<?>, EntityType<BronzeBoat>> BRONZE_BOAT = ENTITIES.register("bronze_boat",
            id -> EntityType.Builder.<BronzeBoat>of(BronzeBoat::new, MobCategory.MISC).noLootTable().sized(1.375F, 0.5625F).eyeHeight(0.5625F)
                    .clientTrackingRange(10).build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

    public static final DeferredItem<Item> BRONZE_BOAT_ITEM = ITEMS.registerItem("bronze_boat",
            props -> new BoatItem(BRONZE_BOAT.get(), props.stacksTo(1)));

    public static void register(IEventBus modEventBus) {
        ENTITIES.register(modEventBus);
        ITEMS.register(modEventBus);
        BoatTests.register(modEventBus);
    }

    private BronzeBoats() {}
}
