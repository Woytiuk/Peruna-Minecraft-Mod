package com.peruna.perunamod.magic;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/** Does nothing by itself: it goes into a staff. */
public class CarvedGemItem extends Item {
    public CarvedGemItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        var gem = stack.get(Magic.GEM);
        return gem == null ? super.getName(stack) : gem.displayName();
    }

    // Deprecated, but still the hook vanilla calls: see CastingPotItem.
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        var gem = stack.get(Magic.GEM);
        if (gem != null) tooltip.accept(gem.carving().about().copy().withStyle(ChatFormatting.GRAY));
    }
}
