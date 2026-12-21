package com.peruna.perunamod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.peruna.perunamod.castingpot.CastingPotItem;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lets a Casting Pot cook in a furnace and stay in the input slot.
 * Targets MC 1.21.8 AbstractFurnaceBlockEntity.canBurn / burn: recheck both on every Minecraft update.
 * The smelting recipe (peruna:bronze_from_casting_pot) decides the output; this only changes the input.
 */
@Mixin(AbstractFurnaceBlockEntity.class)
public abstract class FurnaceCastingPotMixin {
    // An empty pot must not light the furnace or cook.
    @Inject(method = "canBurn", at = @At("HEAD"), cancellable = true)
    private static void peruna$potNeedsMetal(RegistryAccess registryAccess, RecipeHolder<? extends AbstractCookingRecipe> recipe,
                                             SingleRecipeInput recipeInput, NonNullList<ItemStack> items, int maxStackSize,
                                             CallbackInfoReturnable<Boolean> cir) {
        if (!CastingPotItem.canCast(items.get(0))) cir.setReturnValue(false);
    }

    // Vanilla uses up the input here; a pot spends its metal instead and stays.
    @WrapOperation(method = "burn", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;shrink(I)V"))
    private static void peruna$keepPot(ItemStack input, int amount, Operation<Void> original) {
        if (input.getItem() instanceof CastingPotItem) CastingPotItem.consumeCast(input);
        else original.call(input, amount);
    }
}
