package com.peruna.perunamod.util;

import java.util.List;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

/** A chest whose items are buttons: clicking one picks it. Clients see a normal chest; all the rules run on the server. */
public abstract class ChoiceMenu extends ChestMenu {
    private final int size;

    protected ChoiceMenu(MenuType<?> type, int id, Inventory inventory, int rows, List<ItemStack> choices) {
        super(type, id, inventory, new SimpleContainer(rows * 9), rows);
        size = rows * 9;
        for (int slot = 0; slot < choices.size(); slot++) getContainer().setItem(slot, choices.get(slot));
    }

    protected abstract void choose(int index, ItemStack choice, Player player);

    @Override
    public void clicked(int slot, int button, ClickType type, Player player) {
        if (slot >= 0 && slot < size) {
            var choice = getSlot(slot).getItem();
            if (!choice.isEmpty() && (type == ClickType.PICKUP || type == ClickType.QUICK_MOVE)) choose(slot, choice, player);
        } else if (type != ClickType.QUICK_MOVE && type != ClickType.PICKUP_ALL) {
            // shift-click would put the player's items in the display, and double-click would take from it for free
            super.clicked(slot, button, type, player);
        }
    }
}
