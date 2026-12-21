package com.peruna.perunamod.castingpot;

import com.peruna.perunamod.Peruna;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registers everything the Casting Pot feature adds. */
public final class CastingPot {
    public static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Peruna.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Peruna.MODID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<CastingPotContents>> CONTENTS =
            COMPONENTS.registerComponentType("pot_contents", builder -> builder
                    .persistent(CastingPotContents.CODEC)
                    .networkSynchronized(CastingPotContents.STREAM_CODEC));

    public static final DeferredItem<CastingPotItem> CASTING_POT =
            ITEMS.registerItem("casting_pot", CastingPotItem::new, new Item.Properties().durability(128));

    public static void register(IEventBus modEventBus) {
        COMPONENTS.register(modEventBus);
        ITEMS.register(modEventBus);
        CastingPotTests.register(modEventBus);
    }

    private CastingPot() {}
}
