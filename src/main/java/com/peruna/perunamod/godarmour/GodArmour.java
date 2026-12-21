package com.peruna.perunamod.godarmour;

import com.peruna.perunamod.Peruna;
import com.peruna.perunamod.item.ModArmour;
import com.peruna.perunamod.util.ModTags;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registers the god armour sets and their full-set bonuses. */
public final class GodArmour {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Peruna.MODID);

    // Same stats as celestial bronze: the upgrade is the abilities.
    private static final ArmorMaterial BASE = ModArmour.CELESTIAL_BRONZE_ARMOR_MATERIAL;
    private static final ArmorMaterial POSEIDON_MATERIAL = new ArmorMaterial(
            BASE.durability(), BASE.defense(), BASE.enchantmentValue(), BASE.equipSound(),
            BASE.toughness(), BASE.knockbackResistance(), BASE.repairIngredient(),
            ResourceKey.create(EquipmentAssets.ROOT_ID, ResourceLocation.fromNamespaceAndPath(Peruna.MODID, "poseidon")));

    // No armour texture on the helmet, so the game draws its 3D item model on the head, like a carved pumpkin:
    // models/item/poseidon_helmet_worn.json, editable in Blockbench.
    public static final DeferredItem<Item> POSEIDON_HELMET = ITEMS.registerItem("poseidon_helmet",
            props -> new Item(poseidonProperties(props, "poseidon_helmet", ArmorType.HELMET)
                    .component(DataComponents.EQUIPPABLE,
                            Equippable.builder(EquipmentSlot.HEAD).setEquipSound(BASE.equipSound()).build())));
    public static final DeferredItem<Item> POSEIDON_CHESTPLATE = poseidonPiece("poseidon_chestplate", ArmorType.CHESTPLATE);
    public static final DeferredItem<Item> POSEIDON_LEGGINGS = poseidonPiece("poseidon_leggings", ArmorType.LEGGINGS);
    public static final DeferredItem<Item> POSEIDON_BOOTS = poseidonPiece("poseidon_boots", ArmorType.BOOTS);

    // the six beacon effects, plus dolphin-speed swimming and endless air
    private static final List<Holder<MobEffect>> WATER_EFFECTS = List.of(MobEffects.SPEED, MobEffects.HASTE,
            MobEffects.RESISTANCE, MobEffects.JUMP_BOOST, MobEffects.STRENGTH, MobEffects.REGENERATION,
            MobEffects.DOLPHINS_GRACE, MobEffects.WATER_BREATHING);

    static final GodSet POSEIDON = new GodSet(ModTags.Items.POSEIDON_ARMOUR, player -> {
        if (player.isInWater()) giveWaterEffects(player);
    });
    private static final List<GodSet> SETS = List.of(POSEIDON);

    private static DeferredItem<Item> poseidonPiece(String name, ArmorType type) {
        return ITEMS.registerItem(name, props -> new Item(poseidonProperties(props, name, type)));
    }

    // Each piece gives +1 breathing and +1 attack knockback, so a full set gives 4 of each.
    // Water movement is a quarter each: a full set reaches the game's cap of 1, the same as Depth Strider III.
    private static Item.Properties poseidonProperties(Item.Properties props, String name, ArmorType type) {
        // the id must differ per piece, or the pieces would replace each other's bonus instead of stacking
        var id = ResourceLocation.fromNamespaceAndPath(Peruna.MODID, name);
        var bonus = new AttributeModifier(id, 1, AttributeModifier.Operation.ADD_VALUE);
        var swim = new AttributeModifier(id, 0.25, AttributeModifier.Operation.ADD_VALUE);
        var slot = EquipmentSlotGroup.bySlot(type.getSlot());
        return props
                .humanoidArmor(POSEIDON_MATERIAL, type)
                .attributes(POSEIDON_MATERIAL.createAttributes(type)
                        .withModifierAdded(Attributes.OXYGEN_BONUS, bonus, slot)
                        .withModifierAdded(Attributes.ATTACK_KNOCKBACK, bonus, slot)
                        .withModifierAdded(Attributes.WATER_MOVEMENT_EFFICIENCY, swim, slot));
    }

    private static void giveWaterEffects(ServerPlayer player) {
        // Regeneration heals once per 50 ticks of its own timer; refreshing more often would stop it healing.
        if (player.tickCount % 50 != 0) return;
        for (var effect : WATER_EFFECTS) player.addEffect(new MobEffectInstance(effect, 100, 0, true, false, true));
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        for (GodSet set : SETS) if (set.isWornBy(player)) set.fullSetBonus().accept(player);
    }

    private static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getSource().getEntity() instanceof Guardian && POSEIDON.isWornBy(event.getEntity())) event.setCanceled(true);
    }

    public static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
        GodArmourTests.register(modEventBus);
        NeoForge.EVENT_BUS.addListener(GodArmour::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(GodArmour::onIncomingDamage);
    }

    private GodArmour() {}
}
