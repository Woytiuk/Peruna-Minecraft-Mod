package com.peruna.perunamod.golem;

import com.peruna.perunamod.Peruna;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registers the bronze golem. What it can do is in {@link BronzeGolem}, how it mines in {@link MiningGoal}. */
public final class BronzeGolems {
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Peruna.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Peruna.MODID);

    // under a block wide and two tall, so it fits the tunnels it digs
    public static final DeferredHolder<EntityType<?>, EntityType<BronzeGolem>> BRONZE_GOLEM = ENTITIES.register("bronze_golem",
            id -> EntityType.Builder.of(BronzeGolem::new, MobCategory.MISC).sized(0.8F, 1.5F).fireImmune().clientTrackingRange(10)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

    public static final DeferredItem<Item> BRONZE_GOLEM_ITEM = ITEMS.registerItem("bronze_golem", props -> new BronzeGolemItem(props.stacksTo(16)));

    public static void register(IEventBus modEventBus) {
        ENTITIES.register(modEventBus);
        ITEMS.register(modEventBus);
        modEventBus.addListener(BronzeGolems::addAttributes);
        GolemTests.register(modEventBus);
    }

    private static void addAttributes(EntityAttributeCreationEvent event) {
        event.put(BRONZE_GOLEM.get(), BronzeGolem.attributes().build());
    }

    private BronzeGolems() {}
}
