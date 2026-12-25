package com.peruna.perunamod.golem;

import com.peruna.perunamod.util.ChoiceMenu;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.block.entity.HopperBlockEntity;

/** The golem's orders. The top row says what to do, the bottom row which ores to mine; whatever is on glows. */
final class GolemMenu extends ChoiceMenu {
    private static final int FOLLOW = 0, STAY = 1, MINE = 2, STORE = 4, PACK = 8, ORES = 9;
    private static final int CHEST_RANGE = 6;

    private final BronzeGolem golem;

    GolemMenu(int id, Inventory inventory, BronzeGolem golem) {
        super(MenuType.GENERIC_9x2, id, inventory, 2, List.of());
        this.golem = golem;
        refresh();
    }

    static void open(Player player, BronzeGolem golem) {
        player.openMenu(new SimpleMenuProvider((id, inventory, opener) -> new GolemMenu(id, inventory, golem), golem.getDisplayName()));
    }

    private void refresh() {
        var order = golem.order();
        set(FOLLOW, Items.LEAD, "follow", order == BronzeGolem.Order.FOLLOW);
        set(STAY, Items.ARMOR_STAND, "stay", order == BronzeGolem.Order.STAY);
        set(MINE, Items.IRON_PICKAXE, "mine", order == BronzeGolem.Order.MINE);
        var store = golem.store();
        set(STORE, Items.CHEST, "store", store != null, store == null ? Component.translatable("container.peruna.golem.store.none")
                : Component.translatable("container.peruna.golem.store.at", store.getX(), store.getY(), store.getZ()));
        set(PACK, Items.BUNDLE, "pack", false);
        for (Ore ore : Ore.values()) {
            var button = new ItemStack(ore.icon);
            glow(button, golem.wanted().contains(ore));
            getContainer().setItem(ORES + ore.ordinal(), button);
        }
    }

    private void set(int slot, Item icon, String name, boolean on) {
        set(slot, icon, name, on, Component.translatable("container.peruna.golem." + name + ".about"));
    }

    private void set(int slot, Item icon, String name, boolean on, Component about) {
        var button = new ItemStack(icon);
        button.set(DataComponents.ITEM_NAME, Component.translatable("container.peruna.golem." + name));
        button.set(DataComponents.LORE, new ItemLore(List.of(about.copy().withStyle(style -> style.withItalic(false).withColor(ChatFormatting.GRAY)))));
        glow(button, on);
        getContainer().setItem(slot, button);
    }

    private static void glow(ItemStack button, boolean on) {
        button.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, on);
    }

    @Override
    protected void choose(int slot, ItemStack choice, Player player) {
        if (!stillValid(player)) return;
        switch (slot) {
            case FOLLOW -> golem.give(BronzeGolem.Order.FOLLOW);
            case STAY -> golem.give(BronzeGolem.Order.STAY);
            case MINE -> {
                if (golem.wanted().isEmpty()) player.displayClientMessage(Component.translatable("container.peruna.golem.choose_ore"), false);
                else golem.give(BronzeGolem.Order.MINE);
            }
            case STORE -> golem.setStore(nearestChest());
            case PACK -> {
                player.openMenu(new SimpleMenuProvider((id, inventory, opener) -> ChestMenu.threeRows(id, inventory, golem.pack()), golem.getDisplayName()));
                return;
            }
            default -> golem.toggle(Ore.values()[slot - ORES]);
        }
        refresh();
    }

    private BlockPos nearestChest() {
        return BlockPos.findClosestMatch(golem.blockPosition(), CHEST_RANGE, 2, pos -> HopperBlockEntity.getContainerAt(golem.level(), pos) != null)
                .map(BlockPos::immutable).orElse(null);
    }

    @Override
    public boolean stillValid(Player player) {
        return golem.isAlive() && player.distanceToSqr(golem) < 64;
    }
}
