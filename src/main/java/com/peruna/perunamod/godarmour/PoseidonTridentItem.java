package com.peruna.perunamod.godarmour;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/**
 * A trident that always comes back to the hand that threw it: Loyalty III is part of it, so it takes up no enchantment and can't be ground off.
 * shortcut: in flight it looks like a vanilla trident, because the game never tells the client which item was thrown; give it its own entity to change that
 */
public class PoseidonTridentItem extends TridentItem {
    private static final int LOYALTY = 3;

    public PoseidonTridentItem(Properties properties) {
        super(properties);
    }

    // NeoForge wants these two to agree.
    @Override
    public int getEnchantmentLevel(ItemStack stack, Holder<Enchantment> enchantment) {
        int level = super.getEnchantmentLevel(stack, enchantment);
        return enchantment.is(Enchantments.LOYALTY) ? Math.max(level, LOYALTY) : level;
    }

    @Override
    public ItemEnchantments getAllEnchantments(ItemStack stack, HolderLookup.RegistryLookup<Enchantment> lookup) {
        var all = new ItemEnchantments.Mutable(super.getAllEnchantments(stack, lookup));
        lookup.get(Enchantments.LOYALTY).ifPresent(loyalty -> all.upgrade(loyalty, LOYALTY));
        return all.toImmutable();
    }
}
