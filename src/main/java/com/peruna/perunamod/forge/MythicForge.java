package com.peruna.perunamod.forge;

import com.peruna.perunamod.Peruna;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registers the Mythic Forge template. The forging itself is smithing_transform recipe JSON. */
public final class MythicForge {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Peruna.MODID);

    public static final DeferredItem<Item> FORGE_TEMPLATE = ITEMS.registerSimpleItem("forge_template");

    public static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
    }

    private MythicForge() {}
}
