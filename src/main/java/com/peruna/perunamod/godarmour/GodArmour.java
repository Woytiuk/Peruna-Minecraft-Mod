package com.peruna.perunamod.godarmour;

import com.peruna.perunamod.Peruna;
import com.peruna.perunamod.item.ModArmour;
import com.peruna.perunamod.util.ModTags;
import java.util.List;
import java.util.function.Function;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAsset;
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

    /** An attribute bonus every piece of a set carries. The pieces stack, so a full set gives four times the amount. */
    private record Bonus(Holder<Attribute> attribute, double amount, AttributeModifier.Operation operation) {}

    private static final Bonus[] POSEIDON_BONUSES = {
            new Bonus(Attributes.OXYGEN_BONUS, 1, AttributeModifier.Operation.ADD_VALUE),
            new Bonus(Attributes.ATTACK_KNOCKBACK, 1, AttributeModifier.Operation.ADD_VALUE),
            // a full set reaches the game's cap of 1, the same as Depth Strider III
            new Bonus(Attributes.WATER_MOVEMENT_EFFICIENCY, 0.25, AttributeModifier.Operation.ADD_VALUE)};
    // Burns 20% shorter per piece. Not 25%: a full set must still catch fire, or its bonus would never start.
    private static final Bonus[] SVAROG_BONUSES = {
            new Bonus(Attributes.BURNING_TIME, -0.2, AttributeModifier.Operation.ADD_MULTIPLIED_BASE)};

    public static final DeferredItem<Item> POSEIDON_HELMET = piece("poseidon", ArmorType.HELMET, POSEIDON_BONUSES);
    public static final DeferredItem<Item> POSEIDON_CHESTPLATE = piece("poseidon", ArmorType.CHESTPLATE, POSEIDON_BONUSES);
    public static final DeferredItem<Item> POSEIDON_LEGGINGS = piece("poseidon", ArmorType.LEGGINGS, POSEIDON_BONUSES);
    public static final DeferredItem<Item> POSEIDON_BOOTS = piece("poseidon", ArmorType.BOOTS, POSEIDON_BONUSES);

    public static final DeferredItem<Item> SVAROG_HELMET = piece("svarog", ArmorType.HELMET, SVAROG_BONUSES);
    public static final DeferredItem<Item> SVAROG_CHESTPLATE = piece("svarog", ArmorType.CHESTPLATE, SVAROG_BONUSES);
    public static final DeferredItem<Item> SVAROG_LEGGINGS = piece("svarog", ArmorType.LEGGINGS, SVAROG_BONUSES);
    public static final DeferredItem<Item> SVAROG_BOOTS = piece("svarog", ArmorType.BOOTS, SVAROG_BONUSES);

    public static final DeferredItem<Item> SHARD_OF_PERUNA = ITEMS.registerSimpleItem("shard_of_peruna");
    public static final DeferredItem<Item> PERUN_HELMET = piece("perun", ArmorType.HELMET);
    public static final DeferredItem<Item> PERUN_CHESTPLATE = piece("perun", ArmorType.CHESTPLATE, PerunChestplateItem::new);
    public static final DeferredItem<Item> PERUN_LEGGINGS = piece("perun", ArmorType.LEGGINGS);
    // 24% less fall damage, the same as Feather Falling II, and it adds to the enchantment
    public static final DeferredItem<Item> PERUN_BOOTS = piece("perun", ArmorType.BOOTS,
            new Bonus(Attributes.FALL_DAMAGE_MULTIPLIER, -0.24, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));

    // Ra burns for less time, Khonsu sneaks faster: a full set as fast as Swift Sneak III would
    private static final Bonus RA_BONUS = new Bonus(Attributes.BURNING_TIME, -0.2, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
    private static final Bonus KHONSU_BONUS = new Bonus(Attributes.SNEAKING_SPEED, 0.1125, AttributeModifier.Operation.ADD_VALUE);
    public static final DeferredItem<Item> SUN_DISC = ITEMS.registerSimpleItem("sun_disc");
    public static final DeferredItem<Item> RA_HELMET = piece("ra", ArmorType.HELMET, RA_BONUS);
    public static final DeferredItem<Item> RA_CHESTPLATE = piece("ra", ArmorType.CHESTPLATE, RA_BONUS);
    public static final DeferredItem<Item> RA_LEGGINGS = piece("ra", ArmorType.LEGGINGS, RA_BONUS);
    public static final DeferredItem<Item> RA_BOOTS = piece("ra", ArmorType.BOOTS, RA_BONUS);
    public static final DeferredItem<Item> MOON_DISC = ITEMS.registerSimpleItem("moon_disc");
    public static final DeferredItem<Item> KHONSU_HELMET = piece("khonsu", ArmorType.HELMET, KHONSU_BONUS);
    public static final DeferredItem<Item> KHONSU_CHESTPLATE = piece("khonsu", ArmorType.CHESTPLATE, KHONSU_BONUS);
    public static final DeferredItem<Item> KHONSU_LEGGINGS = piece("khonsu", ArmorType.LEGGINGS, KHONSU_BONUS);
    public static final DeferredItem<Item> KHONSU_BOOTS = piece("khonsu", ArmorType.BOOTS, KHONSU_BONUS);
    /** Sometimes falls from sacred oak leaves. */
    public static final DeferredItem<Item> MISTLETOE = ITEMS.registerSimpleItem("mistletoe");
    public static final DeferredItem<Item> LOKI_HELMET = piece("loki", ArmorType.HELMET);
    public static final DeferredItem<Item> LOKI_CHESTPLATE = piece("loki", ArmorType.CHESTPLATE);
    public static final DeferredItem<Item> LOKI_LEGGINGS = piece("loki", ArmorType.LEGGINGS);
    public static final DeferredItem<Item> LOKI_BOOTS = piece("loki", ArmorType.BOOTS);

    static final List<Holder<MobEffect>> BEACON_EFFECTS = List.of(MobEffects.SPEED, MobEffects.HASTE,
            MobEffects.RESISTANCE, MobEffects.JUMP_BOOST, MobEffects.STRENGTH, MobEffects.REGENERATION);

    static final GodSet POSEIDON = new GodSet(ModTags.Items.POSEIDON_ARMOUR, player -> {
        if (!player.isInWater()) return;
        giveEffects(player, BEACON_EFFECTS);
        giveEffects(player, List.of(MobEffects.DOLPHINS_GRACE, MobEffects.WATER_BREATHING));
    });
    static final GodSet SVAROG = new GodSet(ModTags.Items.SVAROG_ARMOUR, player -> {
        SvarogForge.mend(player.getInventory());
        if (!player.isOnFire() && !player.isInLava()) return;
        giveEffects(player, BEACON_EFFECTS);
        giveEffects(player, List.of(MobEffects.FIRE_RESISTANCE));
    });
    // Perun's bonuses answer hits, strikes and gliding instead of ticking: see PerunStorm.
    static final GodSet PERUN = new GodSet(ModTags.Items.PERUN_ARMOUR, player -> {});
    static final GodSet RA = new GodSet(ModTags.Items.RA_ARMOUR, player -> SunAndMoon.shine(player, SunAndMoon.NOON));
    static final GodSet KHONSU = new GodSet(ModTags.Items.KHONSU_ARMOUR, player -> SunAndMoon.shine(player, SunAndMoon.MIDNIGHT));
    // Loki's bonuses answer hits and staffs: see LokiTricks and StaffItem.
    public static final GodSet LOKI = new GodSet(ModTags.Items.LOKI_ARMOUR, player -> {});
    private static final List<GodSet> SETS = List.of(POSEIDON, SVAROG, PERUN, RA, KHONSU, LOKI);

    public static boolean wearsFullSet(LivingEntity entity) {
        return SETS.stream().anyMatch(set -> set.isWornBy(entity));
    }

    /** Perun's chestplate with an elytra in it: the same armour, plus wings. */
    static final Equippable PERUN_WINGED = Equippable.builder(EquipmentSlot.CHEST)
            .setEquipSound(BASE.equipSound()).setAsset(equipmentAsset("perun_winged")).build();

    private static ResourceKey<EquipmentAsset> equipmentAsset(String name) {
        return ResourceKey.create(EquipmentAssets.ROOT_ID, ResourceLocation.fromNamespaceAndPath(Peruna.MODID, name));
    }

    private static DeferredItem<Item> piece(String god, ArmorType type, Bonus... bonuses) {
        return piece(god, type, Item::new, bonuses);
    }

    private static DeferredItem<Item> piece(String god, ArmorType type, Function<Item.Properties, Item> factory, Bonus... bonuses) {
        String name = god + "_" + type.getName();
        // the id must differ per piece, or the pieces would replace each other's bonus instead of stacking
        var id = ResourceLocation.fromNamespaceAndPath(Peruna.MODID, name);
        var material = new ArmorMaterial(BASE.durability(), BASE.defense(), BASE.enchantmentValue(), BASE.equipSound(),
                BASE.toughness(), BASE.knockbackResistance(), BASE.repairIngredient(),
                equipmentAsset(god));
        return ITEMS.registerItem(name, props -> {
            var attributes = material.createAttributes(type);
            for (Bonus bonus : bonuses) {
                attributes = attributes.withModifierAdded(bonus.attribute(),
                        new AttributeModifier(id, bonus.amount(), bonus.operation()), EquipmentSlotGroup.bySlot(type.getSlot()));
            }
            props.humanoidArmor(material, type).attributes(attributes);
            // No armour texture on helmets, so the game draws their 3D item model on the head, like a carved pumpkin:
            // models/item/<god>_helmet_worn.json, editable in Blockbench.
            if (type == ArmorType.HELMET) {
                props.component(DataComponents.EQUIPPABLE,
                        Equippable.builder(EquipmentSlot.HEAD).setEquipSound(BASE.equipSound()).build());
            }
            return factory.apply(props);
        });
    }

    private static void giveEffects(LivingEntity wearer, List<Holder<MobEffect>> effects) {
        giveEffects(wearer, effects, 0);
    }

    /** Called every tick: starts each effect at once, then renews it when 50 ticks are left. */
    static void giveEffects(LivingEntity wearer, List<Holder<MobEffect>> effects, int amplifier) {
        for (var effect : effects) {
            var current = wearer.getEffect(effect);
            // Regeneration heals once per 50 ticks of its own timer; renewing sooner would stop it healing.
            if (current == null || current.getAmplifier() < amplifier || current.endsWithin(50)) {
                wearer.addEffect(new MobEffectInstance(effect, 100, amplifier, true, false, true));
            }
        }
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        for (GodSet set : SETS) if (set.isWornBy(player)) set.fullSetBonus().accept(player);
    }

    private static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getSource().getEntity() instanceof Guardian && POSEIDON.isWornBy(event.getEntity())) event.setCanceled(true);
    }

    public static void register(IEventBus modEventBus) {
        GodWeapons.register();
        ITEMS.register(modEventBus);
        SvarogForge.register(modEventBus);
        PerunStorm.register();
        SunAndMoon.register();
        LokiTricks.register();
        GodArmourTests.register(modEventBus);
        NeoForge.EVENT_BUS.addListener(GodArmour::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(GodArmour::onIncomingDamage);
    }

    private GodArmour() {}
}
