package com.peruna.perunamod.godarmour;

import java.util.function.Consumer;
import java.util.stream.Stream;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;

/** One god's armour: the tag its pieces are in, and what wearing all four does (called every tick). */
public record GodSet(TagKey<Item> pieces, Consumer<ServerPlayer> fullSetBonus) {
    public boolean isWornBy(LivingEntity entity) {
        return Stream.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET)
                .allMatch(slot -> entity.getItemBySlot(slot).is(pieces));
    }
}
