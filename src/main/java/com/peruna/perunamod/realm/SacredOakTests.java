package com.peruna.perunamod.realm;

import com.peruna.perunamod.Peruna;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** GameTests for the sacred oak. Run with ./gradlew runGameTestServer. */
final class SacredOakTests {
    private static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, Peruna.MODID);

    private static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CUT_OAK_HAS_FACE =
            FUNCTIONS.register("cut_sacred_oak_has_face", () -> SacredOakTests::cutOakHasFace);

    private static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> ARRIVALS_SHARE_ONE_FACE =
            FUNCTIONS.register("arrivals_share_one_face", () -> SacredOakTests::arrivalsShareOneFace);

    static void register(IEventBus modEventBus) {
        FUNCTIONS.register(modEventBus);
        modEventBus.addListener(SacredOakTests::registerTests);
    }

    private static void registerTests(RegisterGameTestsEvent event) {
        // one environment each, so they run one after the other: a face from one would be found by the other
        for (var test : List.of(CUT_OAK_HAS_FACE, ARRIVALS_SHARE_ONE_FACE)) {
            var environment = event.registerEnvironment(test.getId());
            event.registerTest(test.getId(), new FunctionGameTestInstance(test.getKey(),
                    new TestData<>(environment, ResourceLocation.withDefaultNamespace("empty"), 100, 0, true)));
        }
    }

    // Without its face, a cut-down oak would be no way into the realm.
    private static void cutOakHasFace(GameTestHelper helper) {
        var level = helper.getLevel();
        var roots = helper.absolutePos(BlockPos.ZERO).above();
        level.setBlockAndUpdate(roots.below(), Blocks.DIRT.defaultBlockState());
        var tree = level.registryAccess().lookupOrThrow(Registries.CONFIGURED_FEATURE).getOrThrow(
                ResourceKey.create(Registries.CONFIGURED_FEATURE, ResourceLocation.fromNamespaceAndPath(Peruna.MODID, "cut_sacred_oak"))).value();
        helper.assertTrue(tree.place(level, level.getChunkSource().getGenerator(), level.getRandom(), roots), Component.literal("the cut oak grows"));
        helper.assertTrue(isFace(level, roots.above(2)) || isFace(level, roots.above(3)), Component.literal("face on the third or fourth block"));
        helper.succeed();
    }

    // Arriving makes one face and later arrivals use it: if each made its own, every trip would be free Logos.
    private static void arrivalsShareOneFace(GameTestHelper helper) {
        var level = helper.getLevel();
        var near = helper.absolutePos(BlockPos.ZERO);
        var face = RealmTravel.findOrCarveFace(level, near);
        helper.assertTrue(isFace(level, face), Component.literal("a face to arrive at"));
        // the game records where faces are a moment after they are placed
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(RealmTravel.findOrCarveFace(level, near).equals(face), Component.literal("the same face again"));
            helper.succeed();
        });
    }

    private static boolean isFace(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).is(SacredOak.CARVED.get());
    }

    private SacredOakTests() {}
}
