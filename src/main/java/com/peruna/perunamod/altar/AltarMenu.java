package com.peruna.perunamod.altar;

import com.peruna.perunamod.util.ChoiceMenu;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;

/** Asks which god a new altar is for. */
final class AltarMenu extends ChoiceMenu {
    private static final List<God> GODS = Stream.of(God.values()).filter(god -> god != God.NONE).toList();

    private final Level level;
    private final BlockPos altar;

    AltarMenu(int id, Inventory inventory, Level level, BlockPos altar) {
        super(MenuType.GENERIC_9x1, id, inventory, 1, GODS.stream().map(AltarMenu::button).toList());
        this.level = level;
        this.altar = altar;
    }

    static void open(Player player, Level level, BlockPos altar) {
        player.openMenu(new SimpleMenuProvider((id, inventory, opener) -> new AltarMenu(id, inventory, level, altar),
                Component.translatable("container.peruna.altar")));
    }

    private static ItemStack button(God god) {
        var button = god.icon();
        button.set(DataComponents.ITEM_NAME, god.displayName());
        button.set(DataComponents.LORE, new ItemLore(List.of(
                god.blessingText().copy().withStyle(style -> style.withItalic(false).withColor(ChatFormatting.GRAY)))));
        return button;
    }

    @Override
    protected void choose(int index, ItemStack choice, Player player) {
        // someone else may have dedicated or broken the altar while this menu was open
        if (!stillValid(player)) return;
        level.setBlockAndUpdate(altar, level.getBlockState(altar).setValue(AltarBlock.GOD, GODS.get(index)));
    }

    /** Once a god is chosen the menu is no longer valid, so the game closes it, for anyone else who had it open too. */
    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(level, altar), player, Altar.ALTAR.get())
                && level.getBlockState(altar).getValue(AltarBlock.GOD) == God.NONE;
    }
}
