package com.peruna.perunamod.godarmour;

import com.peruna.perunamod.Peruna;
import com.peruna.perunamod.item.ModTools;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.Weapon;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredItem;

/** One weapon for each god. They wear and repair like celestial bronze; the upgrade is what they do. */
public final class GodWeapons {
    public static final DeferredItem<Item> PERUN_AXE = weapon("perun_axe",
            props -> new PerunAxeItem(props.useCooldown(3)));
    public static final DeferredItem<Item> POSEIDON_TRIDENT = weapon("poseidon_trident",
            props -> new PoseidonTridentItem(heavy(props, -2.9F).component(DataComponents.TOOL, TridentItem.createToolProperties())));
    public static final DeferredItem<Item> SVAROG_HAMMER = weapon("svarog_hammer",
            props -> new SvarogHammerItem(heavy(props, -3.4F).component(DataComponents.TOOL, MaceItem.createToolProperties()).useCooldown(5)));

    private static DeferredItem<Item> weapon(String name, Function<Item.Properties, Item> factory) {
        var power = Component.translatable("item.peruna." + name + ".power").withStyle(style -> style.withItalic(false).withColor(ChatFormatting.GRAY));
        return GodArmour.ITEMS.registerItem(name, props -> factory.apply(props.component(DataComponents.LORE, new ItemLore(List.of(power)))));
    }

    /** The trident and hammer: as tough as celestial bronze tools, and hitting as hard as the celestial sword. */
    private static Item.Properties heavy(Item.Properties props, float attackSpeed) {
        var material = ModTools.CELESTIAL_BRONZE_MATERIAL;
        // the WEAPON component is what makes hitting things wear it down
        return props.component(DataComponents.WEAPON, new Weapon(1)).durability(material.durability()).enchantable(material.enchantmentValue()).repairable(material.repairItems())
                .attributes(ItemAttributeModifiers.builder()
                        .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, 10, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                        .add(Attributes.ATTACK_SPEED, new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, attackSpeed, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                        .build());
    }

    /** Hurts everything alive around a point except the attacker, their pets and team, and armour stands. */
    public static void hurtAround(ServerLevel level, Player attacker, Vec3 centre, double radius, ResourceKey<DamageType> type, float damage, Consumer<LivingEntity> onHurt) {
        var source = new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(type), attacker);
        for (var target : level.getEntitiesOfClass(LivingEntity.class, new AABB(centre, centre).inflate(radius))) {
            if (target == attacker || target.isAlliedTo(attacker) || target instanceof ArmorStand) continue;
            // a tamed horse doesn't count as an ally the way a wolf does
            if (target instanceof OwnableEntity pet && pet.getOwner() == attacker) continue;
            if (target.getBoundingBox().distanceToSqr(centre) > radius * radius) continue; // the search box has corners, a blast doesn't
            if (target.hurtServer(level, source, damage)) onHurt.accept(target);
        }
    }

    static void register() {} // loads the class, so the weapons join GodArmour.ITEMS before it is registered

    private GodWeapons() {}
}
