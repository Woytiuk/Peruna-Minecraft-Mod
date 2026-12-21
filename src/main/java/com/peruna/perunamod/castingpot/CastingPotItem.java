package com.peruna.perunamod.castingpot;

import com.peruna.perunamod.util.ModTags;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/**
 * Holds up to a stack each of iron and copper, filled like a bundle.
 * In a furnace, FurnaceCastingPotMixin turns 1 iron + 1 copper into 1 bronze per cook
 * and keeps the pot in the input slot until it wears out.
 */
public class CastingPotItem extends Item {
    public CastingPotItem(Properties properties) {
        super(properties);
    }

    public static CastingPotContents contents(ItemStack pot) {
        return pot.getOrDefault(CastingPot.CONTENTS, CastingPotContents.EMPTY);
    }

    // --- furnace hooks (called from FurnaceCastingPotMixin) ---

    /** False only for a pot that is missing iron or copper, so the furnace won't light or cook it. */
    public static boolean canCast(ItemStack input) {
        return !(input.getItem() instanceof CastingPotItem) || contents(input).canCast();
    }

    /** Replaces the furnace using up its input: spend the metal, wear the pot. */
    public static void consumeCast(ItemStack pot) {
        pot.set(CastingPot.CONTENTS, contents(pot).afterCast());
        int damage = pot.getDamageValue() + 1;
        if (damage >= pot.getMaxDamage()) {
            // shortcut: metal still inside a pot that breaks is lost (the furnace hook has no level to drop it in); drop it if players complain
            pot.shrink(1);
        } else {
            pot.setDamageValue(damage);
        }
    }

    // --- bundle-style filling ---

    /** Pot on the cursor, clicked on a slot: left-click pulls metal in, right-click on an empty slot empties the pot. */
    @Override
    public boolean overrideStackedOnOther(ItemStack pot, Slot slot, ClickAction action, Player player) {
        if (pot.getCount() != 1) return false;
        ItemStack inSlot = slot.getItem();
        if (action == ClickAction.PRIMARY && !inSlot.isEmpty()) {
            int room = room(pot, inSlot);
            if (room == 0) return false; // not iron or copper, or full: normal click
            ItemStack taken = slot.safeTake(inSlot.getCount(), room, player);
            add(pot, taken, taken.getCount());
            player.playSound(SoundEvents.BUNDLE_INSERT, 0.8F, 1.0F);
            changed(player);
            return true;
        }
        if (action == ClickAction.SECONDARY && inSlot.isEmpty() && !contents(pot).isEmpty()) {
            ItemStack left = slot.safeInsert(takeOut(pot));
            add(pot, left, left.getCount());
            player.playSound(SoundEvents.BUNDLE_REMOVE_ONE, 0.8F, 1.0F);
            changed(player);
            return true;
        }
        return false;
    }

    /** Metal on the cursor, clicked on the pot: left-click puts it in, right-click with an empty cursor takes metal out. */
    @Override
    public boolean overrideOtherStackedOnMe(ItemStack pot, ItemStack carried, Slot slot, ClickAction action, Player player, SlotAccess access) {
        if (pot.getCount() != 1 || !slot.allowModification(player)) return false;
        if (action == ClickAction.PRIMARY && !carried.isEmpty()) {
            int room = room(pot, carried);
            if (room == 0) return false;
            add(pot, carried, room);
            carried.shrink(room);
            player.playSound(SoundEvents.BUNDLE_INSERT, 0.8F, 1.0F);
            changed(player);
            return true;
        }
        if (action == ClickAction.SECONDARY && carried.isEmpty() && !contents(pot).isEmpty()) {
            access.set(takeOut(pot));
            player.playSound(SoundEvents.BUNDLE_REMOVE_ONE, 0.8F, 1.0F);
            changed(player);
            return true;
        }
        return false;
    }

    // Deprecated in 1.21.8, but still the hook vanilla calls: TooltipProvider components only run for vanilla's own list.
    @Override
    public void appendHoverText(ItemStack pot, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        CastingPotContents c = contents(pot);
        tooltip.accept(Component.translatable("item.peruna.casting_pot.iron", c.iron(), CastingPotContents.MAX).withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable("item.peruna.casting_pot.copper", c.copper(), CastingPotContents.MAX).withStyle(ChatFormatting.GRAY));
    }

    /** How many of this stack fit in the pot; 0 if it isn't iron or copper. */
    private static int room(ItemStack pot, ItemStack metal) {
        CastingPotContents c = contents(pot);
        if (metal.is(ModTags.Items.CASTING_POT_IRON)) return Math.min(metal.getCount(), CastingPotContents.MAX - c.iron());
        if (metal.is(ModTags.Items.CASTING_POT_COPPER)) return Math.min(metal.getCount(), CastingPotContents.MAX - c.copper());
        return 0;
    }

    private static void add(ItemStack pot, ItemStack metal, int count) {
        if (count <= 0) return;
        CastingPotContents c = contents(pot);
        pot.set(CastingPot.CONTENTS, metal.is(ModTags.Items.CASTING_POT_IRON)
                ? new CastingPotContents(c.iron() + count, c.copper())
                : new CastingPotContents(c.iron(), c.copper() + count));
    }

    /** Takes all of one metal out, iron first. */
    private static ItemStack takeOut(ItemStack pot) {
        // shortcut: the pot stores counts, not items, so metal always comes back as vanilla ingots; store the item if other mods' metals must come back out
        CastingPotContents c = contents(pot);
        if (c.iron() > 0) {
            pot.set(CastingPot.CONTENTS, new CastingPotContents(0, c.copper()));
            return new ItemStack(Items.IRON_INGOT, c.iron());
        }
        pot.set(CastingPot.CONTENTS, new CastingPotContents(c.iron(), 0));
        return new ItemStack(Items.COPPER_INGOT, c.copper());
    }

    private static void changed(Player player) {
        if (player.containerMenu != null) player.containerMenu.slotsChanged(player.getInventory());
    }
}
