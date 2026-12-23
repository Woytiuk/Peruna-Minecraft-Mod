package com.peruna.perunamod.godarmour;

import com.peruna.perunamod.util.ChoiceMenu;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Shows what Svarog's forge can make, and sells it for gold. */
final class SvarogForgeMenu extends ChoiceMenu {
    SvarogForgeMenu(int id, Inventory inventory) {
        super(MenuType.GENERIC_9x2, id, inventory, 2, SvarogForge.choices(inventory.player.registryAccess()));
    }

    @Override
    protected void choose(int index, ItemStack choice, Player player) {
        var inventory = player.getInventory();
        if (inventory.countItem(Items.GOLD_INGOT) < SvarogForge.GOLD_COST) return;
        ContainerHelper.clearOrCountMatchingItems(inventory, stack -> stack.is(Items.GOLD_INGOT), SvarogForge.GOLD_COST, false);
        inventory.placeItemBackInInventory(choice.copy());
    }

    @Override
    public boolean stillValid(Player player) {
        return GodArmour.SVAROG.isWornBy(player);
    }
}
