package com.peruna.perunamod.realm;

import com.peruna.perunamod.Peruna;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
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

    static void register(IEventBus modEventBus) {
        FUNCTIONS.register(modEventBus);
        modEventBus.addListener(SacredOakTests::registerTests);
    }

    private static void registerTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(ResourceLocation.fromNamespaceAndPath(Peruna.MODID, "sacred_oak"));
        event.registerTest(CUT_OAK_HAS_FACE.getId(), new FunctionGameTestInstance(CUT_OAK_HAS_FACE.getKey(),
                new TestData<>(environment, ResourceLocation.withDefaultNamespace("empty"), 100, 0, true)));
    }

    // Without its face, a cut-down oak would be no way into the realm.
    private static void cutOakHasFace(GameTestHelper helper) {
        var level = helper.getLevel();
        var roots = helper.absolutePos(BlockPos.ZERO).above();
        level.setBlockAndUpdate(roots.below(), Blocks.DIRT.defaultBlockState());
        var tree = level.registryAccess().lookupOrThrow(Registries.CONFIGURED_FEATURE).getOrThrow(
                ResourceKey.create(Registries.CONFIGURED_FEATURE, ResourceLocation.fromNamespaceAndPath(Peruna.MODID, "cut_sacred_oak"))).value();
        helper.assertTrue(tree.place(level, level.getChunkSource().getGenerator(), level.getRandom(), roots), Component.literal("the cut oak grows"));
        helper.assertTrue(level.getBlockState(roots).is(SacredOak.LOG.get()), Component.literal("log at the bottom"));
        helper.assertTrue(level.getBlockState(roots.above()).is(SacredOak.CARVED.get()), Component.literal("face above it"));
        helper.succeed();
    }

    private SacredOakTests() {}
}
