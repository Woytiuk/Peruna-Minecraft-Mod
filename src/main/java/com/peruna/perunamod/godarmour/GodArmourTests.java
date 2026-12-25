package com.peruna.perunamod.godarmour;

import com.peruna.perunamod.Peruna;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** GameTests for god armour. Run with ./gradlew runGameTestServer. */
final class GodArmourTests {
    private static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, Peruna.MODID);

    private static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> GUARDIAN_IMMUNITY =
            FUNCTIONS.register("poseidon_guardian_immunity", () -> GodArmourTests::guardianImmunity);

    private static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> SVAROG_SET =
            FUNCTIONS.register("svarog_set", () -> GodArmourTests::svarogSet);

    private static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> SVAROG_FORGED_GEAR =
            FUNCTIONS.register("svarog_forged_gear", () -> GodArmourTests::svarogForgedGear);

    private static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> PERUN_LIGHTNING =
            FUNCTIONS.register("perun_lightning", () -> GodArmourTests::perunLightning);

    private static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> PERUN_ELYTRA_SLOT =
            FUNCTIONS.register("perun_elytra_slot", () -> GodArmourTests::perunElytraSlot);

    private static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> GOD_WEAPONS =
            FUNCTIONS.register("god_weapons", () -> GodArmourTests::godWeapons);

    private static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> SUN_AND_MOON =
            FUNCTIONS.register("sun_and_moon", () -> GodArmourTests::sunAndMoon);
    private static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOKI_FOOLS =
            FUNCTIONS.register("loki_fools", () -> GodArmourTests::lokiFools);

    static void register(IEventBus modEventBus) {
        FUNCTIONS.register(modEventBus);
        modEventBus.addListener(GodArmourTests::registerTests);
    }

    private static void registerTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(ResourceLocation.fromNamespaceAndPath(Peruna.MODID, "god_armour"));
        for (var test : List.of(GUARDIAN_IMMUNITY, SVAROG_SET, SVAROG_FORGED_GEAR, PERUN_LIGHTNING, PERUN_ELYTRA_SLOT, GOD_WEAPONS, SUN_AND_MOON, LOKI_FOOLS)) {
            event.registerTest(test.getId(), new FunctionGameTestInstance(test.getKey(),
                    new TestData<>(environment, ResourceLocation.withDefaultNamespace("empty"), 100, 0, true)));
        }
    }

    // Guardians can't hurt a full set's wearer; take one piece off and they can.
    private static void guardianImmunity(GameTestHelper helper) {
        var wearer = helper.spawn(EntityType.PIG, BlockPos.ZERO);
        var guardian = helper.spawn(EntityType.GUARDIAN, BlockPos.ZERO);
        var attack = helper.getLevel().damageSources().mobAttack(guardian);
        wear(wearer, GodArmour.POSEIDON_HELMET, GodArmour.POSEIDON_CHESTPLATE, GodArmour.POSEIDON_LEGGINGS, GodArmour.POSEIDON_BOOTS);
        helper.assertTrue(!wearer.hurtServer(helper.getLevel(), attack, 4), Component.literal("full set blocks guardian damage"));

        wearer.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        helper.assertTrue(wearer.hurtServer(helper.getLevel(), attack, 4), Component.literal("three pieces do not"));
        helper.succeed();
    }

    // The set is recognised, shortens burning without stopping it, and its effects stay on without being cut short.
    private static void svarogSet(GameTestHelper helper) {
        var wearer = helper.spawn(EntityType.PIG, BlockPos.ZERO);
        wear(wearer, GodArmour.SVAROG_HELMET, GodArmour.SVAROG_CHESTPLATE, GodArmour.SVAROG_LEGGINGS, GodArmour.SVAROG_BOOTS);
        helper.assertTrue(GodArmour.SVAROG.isWornBy(wearer), Component.literal("full set is recognised"));
        var effects = List.of(MobEffects.FIRE_RESISTANCE);
        helper.onEachTick(() -> GodArmour.giveEffects(wearer, effects, 0));
        // 70 ticks: past the first renewal, and equipment attributes have been applied
        helper.runAfterDelay(70, () -> {
            helper.assertTrue(wearer.hasEffect(MobEffects.FIRE_RESISTANCE), Component.literal("effect is still on"));
            wearer.igniteForTicks(100);
            helper.assertTrue(wearer.isOnFire() && wearer.getRemainingFireTicks() <= 21, Component.literal("burns for a fifth of the time"));
            helper.succeed();
        });
    }

    // The forge charges gold and gives a tool the armour mends; no click takes one for free.
    private static void svarogForgedGear(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var inventory = player.getInventory();
        var menu = new SvarogForgeMenu(0, inventory);
        int fortunePickaxe = 1;
        for (ClickType type : ClickType.values()) menu.clicked(fortunePickaxe, 0, type, player);
        helper.assertTrue(inventory.isEmpty() && menu.getCarried().isEmpty(), Component.literal("nothing is free"));

        inventory.add(new ItemStack(Items.GOLD_INGOT, SvarogForge.GOLD_COST + 1));
        menu.clicked(fortunePickaxe, 0, ClickType.PICKUP, player);
        menu.clicked(fortunePickaxe, 0, ClickType.PICKUP, player);
        helper.assertTrue(inventory.countItem(Items.GOLD_INGOT) == 1, Component.literal("charged once, then too poor"));
        helper.assertTrue(inventory.countItem(Items.GOLDEN_PICKAXE) == 1, Component.literal("one pickaxe forged"));

        var forged = inventory.getItem(inventory.findSlotMatchingItem(menu.getSlot(fortunePickaxe).getItem()));
        helper.assertTrue(forged.isCorrectToolForDrops(Blocks.DIAMOND_ORE.defaultBlockState()), Component.literal("mines diamonds"));
        var ordinary = new ItemStack(Items.GOLDEN_PICKAXE);
        forged.setDamageValue(31);
        ordinary.setDamageValue(31);
        SvarogForge.mend(new SimpleContainer(forged, ordinary));
        helper.assertTrue(forged.getDamageValue() == 0, Component.literal("forged gear is mended"));
        helper.assertTrue(ordinary.getDamageValue() == 31, Component.literal("ordinary gear is not"));
        helper.succeed();
    }

    // A full set adds a bolt's damage to each new hit but not to spam-clicks, and real bolts skip the wearer.
    private static void perunLightning(GameTestHelper helper) {
        var level = helper.getLevel();
        var wearer = helper.makeMockPlayer(GameType.SURVIVAL);
        var target = helper.spawn(EntityType.PIG, BlockPos.ZERO);
        wear(wearer, GodArmour.PERUN_HELMET, GodArmour.PERUN_CHESTPLATE, GodArmour.PERUN_LEGGINGS, GodArmour.PERUN_BOOTS);
        float health = target.getHealth();
        target.hurtServer(level, level.damageSources().playerAttack(wearer), 1);
        helper.assertTrue(target.getHealth() == health - 6, Component.literal("hit for 1 plus 5 lightning"));
        target.hurtServer(level, level.damageSources().playerAttack(wearer), 1);
        helper.assertTrue(target.getHealth() == health - 6, Component.literal("a second click adds nothing"));

        var bolt = new LightningBolt(EntityType.LIGHTNING_BOLT, level);
        helper.assertTrue(EventHooks.onEntityStruckByLightning(wearer, bolt), Component.literal("lightning skips the wearer"));
        helper.assertTrue(!EventHooks.onEntityStruckByLightning(target, bolt), Component.literal("but not anything else"));
        helper.succeed();
    }

    // The chestplate glides only with an elytra in it, gives the same elytra back, and can still be worn afterwards.
    private static void perunElytraSlot(GameTestHelper helper) {
        var chestplate = new ItemStack(GodArmour.PERUN_CHESTPLATE.get());
        var untouched = chestplate.copy();
        var elytra = new ItemStack(Items.ELYTRA);
        elytra.setDamageValue(100);
        helper.assertTrue(!chestplate.has(DataComponents.GLIDER), Component.literal("no elytra, no gliding"));
        PerunChestplateItem.insert(chestplate, elytra.copy());
        helper.assertTrue(chestplate.has(DataComponents.GLIDER), Component.literal("glides with an elytra"));
        helper.assertTrue(ItemStack.matches(PerunChestplateItem.takeOut(chestplate), elytra), Component.literal("the same elytra comes back"));
        helper.assertTrue(ItemStack.matches(chestplate, untouched), Component.literal("the chestplate is as it was"));
        helper.succeed();
    }

    // A strike hurts mobs near it but not its caller or a wearer of Perun's set; the hammer burns; the trident returns without an enchantment.
    private static void godWeapons(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var pig = helper.spawn(EntityType.PIG, BlockPos.ZERO);
        var perunsPig = helper.spawn(EntityType.PIG, BlockPos.ZERO);
        wear(perunsPig, GodArmour.PERUN_HELMET, GodArmour.PERUN_CHESTPLATE, GodArmour.PERUN_LEGGINGS, GodArmour.PERUN_BOOTS);
        player.setPos(pig.position());
        float health = player.getHealth();
        GodWeapons.hurtAround(level, player, pig.position(), 3, DamageTypes.LIGHTNING_BOLT, 4, struck -> {});
        helper.assertTrue(pig.getHealth() == pig.getMaxHealth() - 4, Component.literal("the strike hurts"));
        helper.assertTrue(perunsPig.getHealth() == perunsPig.getMaxHealth(), Component.literal("not through Perun's set"));

        var horse = helper.spawn(EntityType.HORSE, BlockPos.ZERO);
        horse.tameWithName(player);
        GodWeapons.hurtAround(level, player, horse.position(), 3, DamageTypes.PLAYER_ATTACK, 4, struck -> {});
        helper.assertTrue(horse.getHealth() == horse.getMaxHealth(), Component.literal("your own horse is spared"));
        horse.discard();

        var sheep = helper.spawn(EntityType.SHEEP, BlockPos.ZERO);
        player.setOnGround(true);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(GodWeapons.SVAROG_HAMMER.get()));
        GodWeapons.SVAROG_HAMMER.get().use(level, player, InteractionHand.MAIN_HAND);
        helper.assertTrue(sheep.isOnFire() && sheep.getHealth() < sheep.getMaxHealth(), Component.literal("the hammer burns what it hits"));
        helper.assertTrue(player.getHealth() == health && !player.isOnFire(), Component.literal("nothing hurts the one who called it"));

        var trident = new ItemStack(GodWeapons.POSEIDON_TRIDENT.get());
        trident.hurtEnemy(sheep, player);
        trident.postHurtEnemy(sheep, player);
        helper.assertTrue(trident.getDamageValue() == 1, Component.literal("hitting wears it down"));
        helper.assertTrue(!trident.isEnchanted() && EnchantmentHelper.getTridentReturnToOwnerAcceleration(level, trident, player) == 3, Component.literal("the trident returns"));
        helper.succeed();
    }

    // Ra has the whole day and Khonsu the whole night, never both, each climbing to its peak and back; at the peak the effects are level III.
    private static void sunAndMoon(GameTestHelper helper) {
        for (int time = 0; time < 24000; time += 100) {
            int sun = SunAndMoon.strength(time, SunAndMoon.NOON);
            int moon = SunAndMoon.strength(time, SunAndMoon.MIDNIGHT);
            boolean dusk = time % 12000 == 0;
            helper.assertTrue(dusk ? sun == 0 && moon == 0 : sun > 0 != moon > 0, Component.literal("one at a time, at " + time));
            helper.assertTrue(sun == SunAndMoon.strength(time + 24000L * 40, SunAndMoon.NOON) && moon == SunAndMoon.strength((time + 12000) % 24000, SunAndMoon.NOON), Component.literal("the same every day, and the moon mirrors the sun"));
        }
        helper.assertTrue(SunAndMoon.strength(100, SunAndMoon.NOON) == 1 && SunAndMoon.strength(3000, SunAndMoon.NOON) == 2 && SunAndMoon.strength(4500, SunAndMoon.NOON) == 3
                && SunAndMoon.strength(6000, SunAndMoon.NOON) == SunAndMoon.AT_PEAK, Component.literal("it climbs"));

        var pig = helper.spawn(EntityType.PIG, BlockPos.ZERO);
        GodArmour.giveEffects(pig, List.of(MobEffects.STRENGTH), 0);
        GodArmour.giveEffects(pig, List.of(MobEffects.STRENGTH), 2);
        helper.assertTrue(pig.getEffect(MobEffects.STRENGTH).getAmplifier() == 2, Component.literal("a stronger level takes over at once"));
        helper.succeed();
    }

    // What hunts the wearer turns on another mob, and leaves everything that wasn't hunting them alone.
    private static void lokiFools(GameTestHelper helper) {
        var wearer = helper.makeMockPlayer(GameType.SURVIVAL);
        var hunter = helper.spawn(EntityType.HUSK, BlockPos.ZERO);
        var bystander = helper.spawn(EntityType.COW, BlockPos.ZERO);
        wearer.setPos(hunter.position());
        hunter.setTarget(wearer);
        LokiTricks.fool(helper.getLevel(), wearer);
        helper.assertTrue(hunter.getTarget() == bystander, Component.literal("the husk goes for the cow"));
        helper.assertTrue(bystander.getTarget() == null, Component.literal("the cow does not care"));
        helper.succeed();
    }

    private static void wear(LivingEntity wearer, ItemLike helmet, ItemLike chestplate, ItemLike leggings, ItemLike boots) {
        wearer.setItemSlot(EquipmentSlot.HEAD, new ItemStack(helmet));
        wearer.setItemSlot(EquipmentSlot.CHEST, new ItemStack(chestplate));
        wearer.setItemSlot(EquipmentSlot.LEGS, new ItemStack(leggings));
        wearer.setItemSlot(EquipmentSlot.FEET, new ItemStack(boots));
    }

    private GodArmourTests() {}
}
