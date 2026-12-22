package com.peruna.perunamod.godarmour;

import com.mojang.serialization.Codec;
import com.peruna.perunamod.Peruna;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Unit;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.GrindstoneEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Svarog's forge: wearing his full set, right-click with a gold ingot to pick from a list of max-enchanted gold tools.
 * They never wear out while the full set is worn, and have plain gold durability without it.
 */
public final class SvarogForge {
    private static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Peruna.MODID);

    /** Marks a stack as Svarog-forged, so the armour mends it. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> FORGED =
            COMPONENTS.registerComponentType("svarog_forged", builder -> builder
                    .persistent(Codec.unit(Unit.INSTANCE))
                    .networkSynchronized(StreamCodec.unit(Unit.INSTANCE)));

    static final int GOLD_COST = 3;

    /** Everything the menu offers, in order. No Unbreaking or Mending: without the armour these should break fast. */
    static List<ItemStack> choices(HolderLookup.Provider registries) {
        var choices = new ArrayList<ItemStack>();
        for (Item tool : List.of(Items.GOLDEN_PICKAXE, Items.GOLDEN_AXE, Items.GOLDEN_SHOVEL, Items.GOLDEN_HOE)) {
            choices.add(forgeTool(registries, tool, Map.of(Enchantments.EFFICIENCY, 5, Enchantments.SILK_TOUCH, 1)));
            choices.add(forgeTool(registries, tool, Map.of(Enchantments.EFFICIENCY, 5, Enchantments.FORTUNE, 3)));
        }
        for (var damage : List.of(Enchantments.SHARPNESS, Enchantments.SMITE, Enchantments.BANE_OF_ARTHROPODS)) {
            choices.add(forge(registries, Items.GOLDEN_SWORD, Map.of(damage, 5,
                    Enchantments.LOOTING, 3, Enchantments.SWEEPING_EDGE, 3, Enchantments.FIRE_ASPECT, 2)));
        }
        return choices;
    }

    private static ItemStack forge(HolderLookup.Provider registries, Item item, Map<ResourceKey<Enchantment>, Integer> enchantments) {
        var stack = new ItemStack(item);
        stack.set(FORGED, Unit.INSTANCE);
        var lookup = registries.lookupOrThrow(Registries.ENCHANTMENT);
        enchantments.forEach((enchantment, level) -> stack.enchant(lookup.getOrThrow(enchantment), level));
        return stack;
    }

    private static ItemStack forgeTool(HolderLookup.Provider registries, Item item, Map<ResourceKey<Enchantment>, Integer> enchantments) {
        var stack = forge(registries, item, enchantments);
        Tool gold = stack.get(DataComponents.TOOL);
        // A gold tool's first rule is "no drops from anything that needs stone or better"; without it, Fortune works on diamonds.
        stack.set(DataComponents.TOOL, new Tool(gold.rules().subList(1, gold.rules().size()),
                gold.defaultMiningSpeed(), gold.damagePerBlock(), gold.canDestroyBlocksInCreative()));
        return stack;
    }

    /** Called every tick for a full set's wearer. */
    static void mend(Container inventory) {
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.has(FORGED) && stack.isDamaged()) stack.setDamageValue(0);
        }
    }

    private static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (!event.getItemStack().is(Items.GOLD_INGOT) || !GodArmour.SVAROG.isWornBy(event.getEntity())) return;
        if (!event.getLevel().isClientSide()) {
            event.getEntity().openMenu(new SimpleMenuProvider((id, inventory, player) -> new SvarogForgeMenu(id, inventory),
                    Component.translatable("container.peruna.svarog_forge", GOLD_COST)));
        }
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
    }

    // Otherwise three gold ingots would buy a max-enchanted tool to grind down for a pile of XP.
    private static void onGrindstone(GrindstoneEvent.OnPlaceItem event) {
        if (event.getTopItem().has(FORGED) || event.getBottomItem().has(FORGED)) event.setCanceled(true);
    }

    static void register(IEventBus modEventBus) {
        COMPONENTS.register(modEventBus);
        NeoForge.EVENT_BUS.addListener(SvarogForge::onRightClickItem);
        NeoForge.EVENT_BUS.addListener(SvarogForge::onGrindstone);
    }

    private SvarogForge() {}
}
