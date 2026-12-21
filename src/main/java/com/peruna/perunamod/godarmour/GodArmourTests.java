package com.peruna.perunamod.godarmour;

import com.peruna.perunamod.Peruna;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** GameTests for god armour. Run with ./gradlew runGameTestServer. */
final class GodArmourTests {
    private static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, Peruna.MODID);

    private static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> GUARDIAN_IMMUNITY =
            FUNCTIONS.register("poseidon_guardian_immunity", () -> GodArmourTests::guardianImmunity);

    static void register(IEventBus modEventBus) {
        FUNCTIONS.register(modEventBus);
        modEventBus.addListener(GodArmourTests::registerTests);
    }

    private static void registerTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(ResourceLocation.fromNamespaceAndPath(Peruna.MODID, "god_armour"));
        event.registerTest(GUARDIAN_IMMUNITY.getId(), new FunctionGameTestInstance(GUARDIAN_IMMUNITY.getKey(),
                new TestData<>(environment, ResourceLocation.withDefaultNamespace("empty"), 100, 0, true)));
    }

    // Guardians can't hurt a full set's wearer; take one piece off and they can.
    private static void guardianImmunity(GameTestHelper helper) {
        var wearer = helper.spawn(EntityType.PIG, BlockPos.ZERO);
        var guardian = helper.spawn(EntityType.GUARDIAN, BlockPos.ZERO);
        var attack = helper.getLevel().damageSources().mobAttack(guardian);
        wearer.setItemSlot(EquipmentSlot.HEAD, new ItemStack(GodArmour.POSEIDON_HELMET.get()));
        wearer.setItemSlot(EquipmentSlot.CHEST, new ItemStack(GodArmour.POSEIDON_CHESTPLATE.get()));
        wearer.setItemSlot(EquipmentSlot.LEGS, new ItemStack(GodArmour.POSEIDON_LEGGINGS.get()));
        wearer.setItemSlot(EquipmentSlot.FEET, new ItemStack(GodArmour.POSEIDON_BOOTS.get()));
        helper.assertTrue(!wearer.hurtServer(helper.getLevel(), attack, 4), Component.literal("full set blocks guardian damage"));

        wearer.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        helper.assertTrue(wearer.hurtServer(helper.getLevel(), attack, 4), Component.literal("three pieces do not"));
        helper.succeed();
    }

    private GodArmourTests() {}
}
