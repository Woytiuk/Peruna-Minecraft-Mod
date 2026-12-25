package com.peruna.perunamod.magic;

import com.peruna.perunamod.util.ChoiceMenu;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Right-click with a gem block and pick a pattern: one block makes one carved gem. */
public class GemCarverBlock extends Block {
    public GemCarverBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        var element = level.registryAccess().lookupOrThrow(Element.REGISTRY).listElements().filter(each -> stack.is(each.value().gem())).findFirst();
        if (element.isEmpty()) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (!level.isClientSide()) {
            player.openMenu(new SimpleMenuProvider((id, inventory, opener) -> new Menu(id, inventory, ContainerLevelAccess.create(level, pos), element.get()),
                    Component.translatable("container.peruna.gem_carver")));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        // like the altar, it only answers an empty hand, so blocks can still be placed against it
        if (!player.getMainHandItem().isEmpty()) return InteractionResult.PASS;
        if (!level.isClientSide()) player.displayClientMessage(Component.translatable("block.peruna.gem_carver.wants"), true);
        return InteractionResult.SUCCESS;
    }

    static final class Menu extends ChoiceMenu {
        private final ContainerLevelAccess carver;
        private final Holder<Element> element;

        Menu(int id, Inventory inventory, ContainerLevelAccess carver, Holder<Element> element) {
            super(MenuType.GENERIC_9x1, id, inventory, 1, buttons(element));
            this.carver = carver;
            this.element = element;
        }

        private static List<ItemStack> buttons(Holder<Element> element) {
            return Arrays.stream(Carving.values()).map(carving -> new Gem(element, carving).toStack()).toList();
        }

        @Override
        protected void choose(int index, ItemStack choice, Player player) {
            var inventory = player.getInventory();
            if (!stillValid(player)) return;
            if (!player.hasInfiniteMaterials() && inventory.clearOrCountMatchingItems(stack -> stack.is(element.value().gem()), 1, player.inventoryMenu.getCraftSlots()) == 0) return;
            inventory.placeItemBackInInventory(choice.copy());
            carver.execute((level, pos) -> level.playSound(null, pos, SoundEvents.UI_STONECUTTER_TAKE_RESULT, SoundSource.BLOCKS, 1, 1.3F));
        }

        @Override
        public boolean stillValid(Player player) {
            return stillValid(carver, player, Magic.GEM_CARVER.get());
        }
    }
}
