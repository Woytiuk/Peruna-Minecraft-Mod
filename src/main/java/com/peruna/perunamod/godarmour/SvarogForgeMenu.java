package com.peruna.perunamod.godarmour;

import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** A two-row chest showing what Svarog's forge can make. Clients see a normal chest; all the rules run on the server. */
final class SvarogForgeMenu extends ChestMenu {
    private static final int SIZE = 18;

    SvarogForgeMenu(int id, Inventory inventory) {
        super(MenuType.GENERIC_9x2, id, inventory, new SimpleContainer(SIZE), 2);
        int slot = 0;
        for (ItemStack choice : SvarogForge.choices(inventory.player.registryAccess())) getContainer().setItem(slot++, choice);
    }

    @Override
    public void clicked(int slot, int button, ClickType type, Player player) {
        if (slot >= 0 && slot < SIZE) {
            if (type == ClickType.PICKUP || type == ClickType.QUICK_MOVE) buy(getSlot(slot).getItem(), player);
        } else if (type != ClickType.QUICK_MOVE && type != ClickType.PICKUP_ALL) {
            // shift-click would put the player's items in the display, and double-click would take from it for free
            super.clicked(slot, button, type, player);
        }
    }

    private static void buy(ItemStack choice, Player player) {
        var inventory = player.getInventory();
        if (choice.isEmpty() || inventory.countItem(Items.GOLD_INGOT) < SvarogForge.GOLD_COST) return;
        ContainerHelper.clearOrCountMatchingItems(inventory, stack -> stack.is(Items.GOLD_INGOT), SvarogForge.GOLD_COST, false);
        inventory.placeItemBackInInventory(choice.copy());
    }

    @Override
    public boolean stillValid(Player player) {
        return GodArmour.SVAROG.isWornBy(player);
    }
}
