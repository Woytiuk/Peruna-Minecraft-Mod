package com.peruna.perunamod.hero;

import com.peruna.perunamod.util.ChoiceMenu;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ItemLore;

/** A hero's current quest: its title, what they want, what they give, and one button to take it on or hand it in. */
final class HeroMenu extends ChoiceMenu {
    private static final int TITLE = 0, GOALS = 2, REWARDS = 5, BUTTON = 8;

    private final HeroEntity hero;
    private final Holder.Reference<Quest> quest;

    HeroMenu(int id, Inventory inventory, HeroEntity hero, Holder.Reference<Quest> quest) {
        super(MenuType.GENERIC_9x1, id, inventory, 1, List.of());
        this.hero = hero;
        this.quest = quest;
        show(inventory.player);
    }

    static void open(Player player, HeroEntity hero) {
        var quest = Heroes.next(player, hero.hero());
        if (quest.isEmpty()) {
            say(player, hero, Component.translatable("hero.peruna.nothing_left"));
            return;
        }
        player.openMenu(new SimpleMenuProvider((id, inventory, opener) -> new HeroMenu(id, inventory, hero, quest.get()), hero.getDisplayName()));
    }

    private static void say(Player player, HeroEntity hero, Component words) {
        player.displayClientMessage(Component.translatable("chat.type.text", hero.getDisplayName(), words), false);
    }

    private void show(Player player) {
        var taken = player.getData(Heroes.QUESTS).active().get(quest.key());
        var items = getContainer();
        items.setItem(TITLE, label(Items.WRITTEN_BOOK, Quest.title(quest.key())));

        int slot = GOALS;
        for (var wanted : quest.value().bring()) {
            var icon = new ItemStack(wanted.ingredient().items().findFirst().orElseThrow());
            var goal = label(icon.getItem(), Component.translatable("quest.peruna.bring", wanted.count(), icon.getHoverName()),
                    Component.translatable("quest.peruna.count", Math.min(wanted.count(), Quest.count(player.getInventory(), wanted)), wanted.count()));
            goal.setCount(Math.min(wanted.count(), goal.getMaxStackSize()));
            items.setItem(slot++, goal);
        }
        if (quest.value().defeat().isPresent()) {
            var defeat = quest.value().defeat().get();
            items.setItem(slot, label(Items.IRON_SWORD, Component.translatable("quest.peruna.defeat", defeat.count(), defeat.mobs().get(0).value().getDescription()),
                    Component.translatable("quest.peruna.count", taken == null ? 0 : taken, defeat.count())));
        }

        slot = REWARDS;
        for (var reward : quest.value().rewards()) items.setItem(slot++, reward.copy());

        String step = taken == null ? "accept" : isMet(player) ? "hand_in" : "not_yet";
        items.setItem(BUTTON, label(taken == null ? Items.WRITABLE_BOOK : isMet(player) ? Items.LIME_DYE : Items.GRAY_DYE, Component.translatable("quest.peruna." + step)));
    }

    private static ItemStack label(Item icon, Component name, Component... lines) {
        var stack = new ItemStack(icon);
        stack.set(DataComponents.ITEM_NAME, name);
        stack.set(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        stack.set(DataComponents.LORE, new ItemLore(List.of(lines).stream().<Component>map(line -> line.copy().withStyle(style -> style.withItalic(false).withColor(ChatFormatting.GRAY))).toList()));
        return stack;
    }

    private boolean isMet(Player player) {
        return quest.value().isMet(player.getInventory(), player.getData(Heroes.QUESTS).active().getOrDefault(quest.key(), 0));
    }

    @Override
    protected void choose(int slot, ItemStack choice, Player player) {
        if (slot != BUTTON || !stillValid(player)) return;
        var log = player.getData(Heroes.QUESTS);
        if (log.done().contains(quest.key())) return;
        if (!log.active().containsKey(quest.key())) {
            player.setData(Heroes.QUESTS, log.with(quest.key(), 0));
            say(player, hero, Quest.story(quest.key()));
        } else if (isMet(player)) {
            quest.value().takeItems(player.getInventory());
            player.setData(Heroes.QUESTS, log.finish(quest.key()));
            for (var reward : quest.value().rewards()) player.getInventory().placeItemBackInInventory(reward.copy());
            player.giveExperiencePoints(quest.value().xp());
            hero.playSound(SoundEvents.PLAYER_LEVELUP, 1, 1);
            say(player, hero, Component.translatable("hero.peruna.thanks"));
        } else {
            return;
        }
        player.closeContainer();
    }

    @Override
    public boolean stillValid(Player player) {
        return hero.isAlive() && player.distanceToSqr(hero) < 64;
    }
}
