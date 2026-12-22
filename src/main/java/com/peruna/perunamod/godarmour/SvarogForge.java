package com.peruna.perunamod.godarmour;

import com.mojang.serialization.Codec;
import com.peruna.perunamod.Peruna;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Unit;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Gear forged by Svarog's armour: never wears out while the full set is worn, brittle as gold without it. */
public final class SvarogForge {
    public static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Peruna.MODID);

    /** Marks a stack as Svarog-forged. It goes on any damageable item, so no copies of vanilla gear are needed. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> FORGED =
            COMPONENTS.registerComponentType("svarog_forged", builder -> builder
                    .persistent(Codec.unit(Unit.INSTANCE))
                    .networkSynchronized(StreamCodec.unit(Unit.INSTANCE)));

    private static final int GOLD_TOOL_DURABILITY = 32;

    static ItemStack forge(ItemStack gear) {
        gear.set(FORGED, Unit.INSTANCE);
        gear.set(DataComponents.MAX_DAMAGE, GOLD_TOOL_DURABILITY);
        return gear;
    }

    /** Called every tick for a full set's wearer. */
    static void mend(Container inventory) {
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.has(FORGED) && stack.isDamaged()) stack.setDamageValue(0);
        }
    }

    private SvarogForge() {}
}
