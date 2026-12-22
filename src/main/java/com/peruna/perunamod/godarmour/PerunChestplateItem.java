package com.peruna.perunamod.godarmour;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.component.TooltipDisplay;

/** A chestplate with one extra slot, for an elytra. It only glides, and only shows wings, while the elytra is in it. */
public class PerunChestplateItem extends Item {
    public PerunChestplateItem(Properties properties) {
        super(properties);
    }

    static ItemStack elytra(ItemStack chestplate) {
        return chestplate.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyOne();
    }

    static void insert(ItemStack chestplate, ItemStack elytra) {
        // the elytra is kept whole, so it comes back with its own wear and enchantments
        chestplate.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(elytra)));
        chestplate.set(DataComponents.GLIDER, Unit.INSTANCE);
        chestplate.set(DataComponents.EQUIPPABLE, GodArmour.PERUN_WINGED);
    }

    static ItemStack takeOut(ItemStack chestplate) {
        ItemStack elytra = elytra(chestplate);
        chestplate.remove(DataComponents.CONTAINER);
        chestplate.remove(DataComponents.GLIDER);
        // back to the item's own value; removing it would leave a chestplate that can't be worn
        chestplate.set(DataComponents.EQUIPPABLE, chestplate.getPrototype().get(DataComponents.EQUIPPABLE));
        return elytra;
    }

    /** Works like the Casting Pot: left-click an elytra onto it to insert, right-click with an empty cursor to take it out. */
    @Override
    public boolean overrideOtherStackedOnMe(ItemStack chestplate, ItemStack carried, Slot slot, ClickAction action, Player player, SlotAccess access) {
        if (!slot.allowModification(player)) return false;
        boolean empty = elytra(chestplate).isEmpty();
        if (action == ClickAction.PRIMARY && empty && carried.is(Items.ELYTRA)) {
            insert(chestplate, carried.split(1));
            player.playSound(SoundEvents.BUNDLE_INSERT, 0.8F, 1.0F);
            return true;
        }
        if (action == ClickAction.SECONDARY && !empty && carried.isEmpty()) {
            access.set(takeOut(chestplate));
            player.playSound(SoundEvents.BUNDLE_REMOVE_ONE, 0.8F, 1.0F);
            return true;
        }
        return false;
    }

    // With an elytra inside, vanilla already lists it. Deprecated, but still the hook vanilla calls: see CastingPotItem.
    @Override
    public void appendHoverText(ItemStack chestplate, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        if (elytra(chestplate).isEmpty()) {
            tooltip.accept(Component.translatable("item.peruna.perun_chestplate.empty").withStyle(ChatFormatting.GRAY));
        }
    }
}
