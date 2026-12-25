package com.peruna.perunamod.boat;

import com.peruna.perunamod.Peruna;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** GameTest for the bronze boat. Run with ./gradlew runGameTestServer. */
final class BoatTests {
    private static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS = DeferredRegister.create(Registries.TEST_FUNCTION, Peruna.MODID);
    private static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BRONZE_BOAT =
            FUNCTIONS.register("bronze_boat", () -> BoatTests::bronzeBoat);

    static void register(IEventBus modEventBus) {
        FUNCTIONS.register(modEventBus);
        modEventBus.addListener(BoatTests::registerTests);
    }

    private static void registerTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(BRONZE_BOAT.getId());
        event.registerTest(BRONZE_BOAT.getId(), new FunctionGameTestInstance(BRONZE_BOAT.getKey(),
                new TestData<>(environment, ResourceLocation.withDefaultNamespace("empty"), 100, 0, true)));
    }

    // Takes fuel and gives the bucket back, won't sail itself without fuel or a driver, and steers and pushes the right way.
    private static void bronzeBoat(GameTestHelper helper) {
        var boat = helper.spawn(BronzeBoats.BRONZE_BOAT.get(), BlockPos.ZERO);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        boat.setAutopilot(player, true);
        helper.assertTrue(!boat.autopilot(), Component.literal("no fuel, no autopilot"));

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COAL, 2));
        boat.interact(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(boat.fuel() == 1600 && player.getMainHandItem().getCount() == 1, Component.literal("one coal burns 1600 ticks"));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.LAVA_BUCKET));
        boat.interact(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(boat.fuel() == 21600 && player.getInventory().countItem(Items.BUCKET) == 1, Component.literal("lava gives the bucket back"));

        boat.setAutopilot(player, true);
        helper.assertTrue(boat.autopilot(), Component.literal("sails itself with fuel"));
        boat.tick();
        helper.assertTrue(!boat.autopilot() && boat.fuel() == 21600, Component.literal("but not without a driver"));

        boat.setYRot(0); // south
        boat.steer(boat.blockPosition().west(50));
        helper.assertTrue(boat.getYRot() == 2, Component.literal("turns west, two degrees at a time"));
        boat.setYRot(90);
        boat.setDeltaMovement(0, 0, 0);
        boat.push(BronzeBoat.PUSH);
        helper.assertTrue(boat.getDeltaMovement().x < -0.039, Component.literal("and pushes the way it points"));
        helper.succeed();
    }

    private BoatTests() {}
}
