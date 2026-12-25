package com.peruna.perunamod.arena;

import com.peruna.perunamod.Peruna;
import com.peruna.perunamod.sacredsite.SacredSite;
import com.peruna.perunamod.util.TestLand;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.GameType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** GameTest for the arena. Run with ./gradlew runGameTestServer. */
final class ArenaTests {
    private static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS = DeferredRegister.create(Registries.TEST_FUNCTION, Peruna.MODID);
    private static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> FIGHT = FUNCTIONS.register("arena_fight", () -> ArenaTests::fight);

    static void register(IEventBus modEventBus) {
        FUNCTIONS.register(modEventBus);
        modEventBus.addListener(ArenaTests::registerTests);
    }

    private static void registerTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(FIGHT.getId());
        event.registerTest(FIGHT.getId(), new FunctionGameTestInstance(FIGHT.getKey(), new TestData<>(environment, ResourceLocation.withDefaultNamespace("empty"), 200, 0, true)));
    }

    // Every wave comes only once the last one is down, the winner is paid once, and a fight nobody stays for clears itself away.
    private static void fight(GameTestHelper helper) {
        var level = helper.getLevel();
        var spot = helper.absolutePos(BlockPos.ZERO).offset(0, 0, -64); // clear of the other tests' arenas
        TestLand.load(level, spot);
        for (var pos : BlockPos.betweenClosed(spot.offset(-11, 0, -11), spot.offset(11, 4, 11))) level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        for (var pos : BlockPos.betweenClosed(spot.offset(-11, -1, -11), spot.offset(11, -1, 11))) level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(spot, Arena.GONG.get().defaultBlockState());
        var gong = (ArenaGongEntity) level.getBlockEntity(spot);
        var player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.CREATIVE); // so nothing can hurt it
        player.teleportTo(spot.getX() + 0.5, spot.getY() + 2, spot.getZ() + 0.5);

        helper.runAfterDelay(20, () -> {
            int waves = (int) level.registryAccess().lookupOrThrow(Wave.REGISTRY).listElements().count();
            gong.strike(level, player);
            for (int wave = 1; wave <= waves; wave++) {
                helper.assertTrue(gong.wave() == wave && !gong.fighters().isEmpty(), Component.literal("wave " + wave + " is here"));
                tick(gong, level, 200);
                helper.assertTrue(gong.wave() == wave, Component.literal("and the next waits for it"));
                defeat(gong, level);
                tick(gong, level, 100);
            }
            helper.assertTrue(gong.wave() == 0, Component.literal("the fight is over"));
            helper.assertTrue(player.getInventory().contains(stack -> stack.is(SacredSite.LOGOS)), Component.literal("the winner is paid"));
            gong.strike(level, player);
            helper.assertTrue(gong.wave() == 0, Component.literal("and has to wait for another"));

            level.setBlockAndUpdate(spot, Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(spot, Arena.GONG.get().defaultBlockState());
            var second = (ArenaGongEntity) level.getBlockEntity(spot);
            second.strike(level, player);
            var left = List.copyOf(second.fighters());
            player.teleportTo(spot.getX() + 60, spot.getY(), spot.getZ());
            tick(second, level, 220);
            helper.assertTrue(second.wave() == 0 && left.stream().allMatch(id -> level.getEntity(id) == null), Component.literal("nobody left, nothing left"));
            level.getServer().getPlayerList().remove(player);
            helper.succeed();
        });
    }

    private static void tick(ArenaGongEntity gong, ServerLevel level, int ticks) {
        for (int i = 0; i < ticks; i++) gong.tick(level);
    }

    private static void defeat(ArenaGongEntity gong, ServerLevel level) {
        for (var id : List.copyOf(gong.fighters())) if (level.getEntity(id) instanceof LivingEntity fighter) fighter.kill(level);
    }

    private ArenaTests() {}
}
