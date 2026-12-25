package com.peruna.perunamod.magic;

import com.peruna.perunamod.godarmour.GodArmour;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/** Holds carved gems in layers and casts them all at once, so the mix is the spell. Better metal holds more gems and strikes harder. */
public class StaffItem extends Item {
    private static final int COOLDOWN = 30;

    private final int layers;
    private final float power;

    public StaffItem(int layers, float power, Properties properties) {
        super(properties);
        this.layers = layers;
        this.power = power;
    }

    static List<Gem> gems(ItemStack staff) {
        return staff.getOrDefault(Magic.STAFF_GEMS, List.of());
    }

    private static void set(ItemStack staff, List<Gem> gems) {
        if (gems.isEmpty()) {
            staff.remove(Magic.STAFF_GEMS);
            staff.remove(DataComponents.CUSTOM_MODEL_DATA);
        } else {
            staff.set(Magic.STAFF_GEMS, List.copyOf(gems));
            staff.set(DataComponents.CUSTOM_MODEL_DATA, gems.getLast().look()); // the newest gem sits on top
        }
    }

    /** Works like the Casting Pot: left-click a gem onto it to add a layer, right-click with an empty cursor to take the last one out. */
    @Override
    public boolean overrideOtherStackedOnMe(ItemStack staff, ItemStack carried, Slot slot, ClickAction action, Player player, SlotAccess access) {
        if (!slot.allowModification(player)) return false;
        var gems = new ArrayList<>(gems(staff));
        if (action == ClickAction.PRIMARY && carried.has(Magic.GEM) && gems.size() < layers) {
            gems.add(carried.split(1).get(Magic.GEM));
            set(staff, gems);
            player.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.8F, 1.2F);
            return true;
        }
        if (action == ClickAction.SECONDARY && carried.isEmpty() && !gems.isEmpty()) {
            access.set(gems.removeLast().toStack());
            set(staff, gems);
            player.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.8F, 0.8F);
            return true;
        }
        return false;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        var staff = player.getItemInHand(hand);
        var gems = gems(staff);
        if (gems.isEmpty()) return InteractionResult.PASS;
        boolean tricks = GodArmour.LOKI.isWornBy(player);
        player.getCooldowns().addCooldown(staff, tricks ? COOLDOWN / 2 : COOLDOWN);
        if (level instanceof ServerLevel server) {
            for (Gem gem : gems) gem.cast(server, player, power);
            if (tricks) wildGem(server).ifPresent(gem -> gem.cast(server, player, power));
            server.playSound(null, player.blockPosition(), SoundEvents.ILLUSIONER_CAST_SPELL, player.getSoundSource(), 0.7F, 1.4F);
            staff.hurtAndBreak(gems.size(), player, LivingEntity.getSlotForHand(hand));
        }
        return InteractionResult.SUCCESS;
    }

    /** With Loki there is always one more spell than you put in, and nobody knows which. Never a ward: a trick should be seen. */
    private static Optional<Gem> wildGem(ServerLevel level) {
        return level.registryAccess().lookupOrThrow(Element.REGISTRY).getRandom(level.random)
                .map(element -> new Gem(element, level.random.nextBoolean() ? Carving.BOLT : Carving.RING));
    }

    // Deprecated, but still the hook vanilla calls: see CastingPotItem.
    @Override
    public void appendHoverText(ItemStack staff, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        var gems = gems(staff);
        tooltip.accept(Component.translatable("item.peruna.staff.gems", gems.size(), layers).withStyle(ChatFormatting.GRAY));
        for (Gem gem : gems) tooltip.accept(Component.literal(" ").append(gem.displayName()).withColor(gem.element().value().colour()));
        if (gems.isEmpty()) tooltip.accept(Component.translatable("item.peruna.staff.empty").withStyle(ChatFormatting.GRAY));
    }
}
