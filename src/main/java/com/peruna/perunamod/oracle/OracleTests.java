package com.peruna.perunamod.oracle;

import com.peruna.perunamod.Peruna;
import com.peruna.perunamod.altar.Altar;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** GameTest for the Oracle. Run with ./gradlew runGameTestServer. */
final class OracleTests {
    private static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS = DeferredRegister.create(Registries.TEST_FUNCTION, Peruna.MODID);
    private static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> TAKES_THE_JOB =
            FUNCTIONS.register("oracle_takes_the_job", () -> OracleTests::takesTheJob);

    static void register(IEventBus modEventBus) {
        FUNCTIONS.register(modEventBus);
        modEventBus.addListener(OracleTests::registerTests);
    }

    private static void registerTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(TAKES_THE_JOB.getId());
        event.registerTest(TAKES_THE_JOB.getId(), new FunctionGameTestInstance(TAKES_THE_JOB.getKey(),
                new TestData<>(environment, ResourceLocation.withDefaultNamespace("empty"), 600, 0, true)));
    }

    // A jobless villager next to an altar becomes an Oracle by itself, and has something to sell at every level.
    private static void takesTheJob(GameTestHelper helper) {
        var level = helper.getLevel();
        var ground = helper.absolutePos(BlockPos.ZERO).above();
        level.setBlockAndUpdate(ground.east(), Altar.ALTAR.get().defaultBlockState());
        var villager = helper.spawn(EntityType.VILLAGER, BlockPos.ZERO.above());
        var trades = VillagerTrades.TRADES.get(Oracle.ORACLE.getKey());
        for (int rank = 1; rank <= 5; rank++) {
            helper.assertTrue(trades.get(rank).length >= 2, Component.literal("two trades at level " + rank));
            for (var trade : trades.get(rank)) helper.assertTrue(trade.getOffer(villager, level.getRandom()) != null, Component.literal("a real offer"));
        }
        helper.runAtTickTime(300, () -> {
            var pos = ground.east(); var brain = villager.getBrain(); var path = villager.getNavigation().createPath(pos, 1);
            Peruna.LOGGER.warn("DIAG state={} poi={} villager={} on={} below={} data={} potential={} activity={} path={} time={}", level.getBlockState(pos), level.getPoiManager().getType(pos), villager.position(), pos,
                    level.getBlockState(villager.blockPosition().below()), villager.getVillagerData(), brain.getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.POTENTIAL_JOB_SITE), brain.getActiveNonCoreActivity(), path == null ? null : path.canReach(), level.getDayTime());
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(villager.getVillagerData().profession().is(Oracle.ORACLE.getKey()), Component.literal("takes the job"));
            helper.assertTrue(villager.getOffers().size() == 2, Component.literal("offers two trades"));
        });
    }

    private OracleTests() {}
}
