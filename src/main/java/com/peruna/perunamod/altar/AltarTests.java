package com.peruna.perunamod.altar;

import com.peruna.perunamod.Peruna;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** GameTests for the altar. Run with ./gradlew runGameTestServer. */
final class AltarTests {
    private static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, Peruna.MODID);

    private static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> SACRIFICES =
            FUNCTIONS.register("altar_sacrifices", () -> AltarTests::sacrifices);

    static void register(IEventBus modEventBus) {
        FUNCTIONS.register(modEventBus);
        modEventBus.addListener(AltarTests::registerTests);
    }

    private static void registerTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(SACRIFICES.getId());
        event.registerTest(SACRIFICES.getId(), new FunctionGameTestInstance(SACRIFICES.getKey(),
                new TestData<>(environment, ResourceLocation.withDefaultNamespace("empty"), 100, 0, true)));
    }

    // Each god takes one sacrifice and gives their blessing. Ceres takes nothing when no crop can grow.
    private static void sacrifices(GameTestHelper helper) {
        var level = helper.getLevel();
        var altar = helper.absolutePos(BlockPos.ZERO).above();
        var wheat = altar.east();
        level.setBlockAndUpdate(altar, Altar.ALTAR.get().defaultBlockState());
        level.setBlockAndUpdate(wheat.below(), Blocks.FARMLAND.defaultBlockState());
        level.setBlockAndUpdate(wheat, Blocks.WHEAT.defaultBlockState());
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var hit = new BlockHitResult(Vec3.atCenterOf(altar), Direction.UP, altar, false);

        var carrots = new ItemStack(Items.GOLDEN_CARROT, 3);
        level.getBlockState(altar).useItemOn(carrots, level, player, InteractionHand.MAIN_HAND, hit);
        helper.assertTrue(((CropBlock) Blocks.WHEAT).isMaxAge(level.getBlockState(wheat)), Component.literal("wheat is fully grown"));
        helper.assertTrue(carrots.getCount() == 2, Component.literal("one carrot taken"));
        level.getBlockState(altar).useItemOn(carrots, level, player, InteractionHand.MAIN_HAND, hit);
        helper.assertTrue(carrots.getCount() == 2, Component.literal("nothing to grow, nothing taken"));

        var fish = new ItemStack(Items.PUFFERFISH);
        level.getBlockState(altar).useItemOn(fish, level, player, InteractionHand.MAIN_HAND, hit);
        helper.assertTrue(player.hasEffect(MobEffects.LUCK) && fish.isEmpty(), Component.literal("luck for a pufferfish"));
        helper.succeed();
    }

    private AltarTests() {}
}
