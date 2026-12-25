package com.peruna.perunamod.golem;

import com.peruna.perunamod.Peruna;
import com.peruna.perunamod.util.TestLand;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** GameTest for the bronze golem. Run with ./gradlew runGameTestServer. */
final class GolemTests {
    private static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS = DeferredRegister.create(Registries.TEST_FUNCTION, Peruna.MODID);
    private static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MINES_AND_STORES =
            FUNCTIONS.register("golem_mines_and_stores", () -> GolemTests::minesAndStores);

    static void register(IEventBus modEventBus) {
        FUNCTIONS.register(modEventBus);
        modEventBus.addListener(GolemTests::registerTests);
    }

    private static void registerTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(MINES_AND_STORES.getId());
        event.registerTest(MINES_AND_STORES.getId(), new FunctionGameTestInstance(MINES_AND_STORES.getKey(),
                new TestData<>(environment, ResourceLocation.withDefaultNamespace("empty"), 2400, 0, true)));
    }

    // Ordered through its menu, a golem digs to iron that is higher up and coal that is lower down in a block of stone, brings both to the chest,
    // and leaves alone the ore behind planks, the ore behind lava and the ore it wasn't asked for.
    private static void minesAndStores(GameTestHelper helper) {
        var level = helper.getLevel();
        // far from its own arena: the arenas stand side by side, and this much stone would bury the other tests
        var start = helper.absolutePos(BlockPos.ZERO).offset(0, 2, 64);
        TestLand.load(level, start);
        for (var pos : BlockPos.betweenClosed(start.offset(-8, -6, -8), start.offset(8, 6, 8))) level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
        for (var pos : BlockPos.betweenClosed(start.offset(-1, 0, -1), start.offset(1, 2, 1))) level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        var chest = start.offset(-1, 0, 0);
        level.setBlockAndUpdate(chest, Blocks.CHEST.defaultBlockState());
        level.setBlockAndUpdate(start.offset(6, 3, 0), Blocks.IRON_ORE.defaultBlockState());
        level.setBlockAndUpdate(start.offset(1, -4, 6), Blocks.DEEPSLATE_COAL_ORE.defaultBlockState());
        var diamond = start.offset(3, 0, 1);
        level.setBlockAndUpdate(diamond, Blocks.DIAMOND_ORE.defaultBlockState());
        var walled = start.offset(-6, 0, -6);
        for (var pos : BlockPos.betweenClosed(walled.offset(-1, -1, -1), walled.offset(1, 1, 1))) level.setBlockAndUpdate(pos, Blocks.OAK_PLANKS.defaultBlockState());
        level.setBlockAndUpdate(walled, Blocks.IRON_ORE.defaultBlockState());
        var hot = start.offset(5, 0, -6);
        for (var pos : BlockPos.betweenClosed(hot.offset(-1, -1, -1), hot.offset(1, 1, 1))) level.setBlockAndUpdate(pos, Blocks.LAVA.defaultBlockState());
        level.setBlockAndUpdate(hot, Blocks.IRON_ORE.defaultBlockState());

        var golem = BronzeGolems.BRONZE_GOLEM.get().spawn(level, start, EntitySpawnReason.COMMAND);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(golem.position());
        var menu = new GolemMenu(0, player.getInventory(), golem);
        menu.clicked(2, 0, ClickType.PICKUP, player);
        helper.assertTrue(golem.order() == BronzeGolem.Order.FOLLOW, Component.literal("won't mine before it knows what"));
        menu.clicked(9 + Ore.IRON.ordinal(), 0, ClickType.PICKUP, player);
        menu.clicked(9 + Ore.COAL.ordinal(), 0, ClickType.PICKUP, player);
        menu.clicked(4, 0, ClickType.PICKUP, player);
        helper.assertTrue(chest.equals(golem.store()), Component.literal("finds the chest"));
        menu.clicked(2, 0, ClickType.PICKUP, player);

        helper.succeedWhen(() -> {
            helper.assertTrue(golem.order() == BronzeGolem.Order.STAY, Component.literal("stops when it is done, now at " + golem.blockPosition().subtract(start) + " carrying " + golem.pack().getItem(0)));
            var stored = (ChestBlockEntity) level.getBlockEntity(chest);
            helper.assertTrue(stored.countItem(Items.RAW_IRON) == 1 && stored.countItem(Items.COAL) == 1, Component.literal("one iron and one coal in the chest"));
            helper.assertTrue(level.getBlockState(diamond).is(Blocks.DIAMOND_ORE), Component.literal("diamond not asked for"));
            helper.assertTrue(level.getBlockState(walled).is(Blocks.IRON_ORE) && level.getBlockState(hot).is(Blocks.IRON_ORE), Component.literal("ore behind planks and lava left alone"));
            helper.assertTrue(golem.pack().isEmpty() && golem.isAlive(), Component.literal("empty pack, golem in one piece"));
        });
    }

    private GolemTests() {}
}
