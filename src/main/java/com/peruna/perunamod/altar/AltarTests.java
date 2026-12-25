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
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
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
            FUNCTIONS.register("altar_sacrifices", () -> helper -> helper.runAfterDelay(20, () -> sacrifices(helper))); // wheat needs light, which a new chunk gets a moment late

    static void register(IEventBus modEventBus) {
        FUNCTIONS.register(modEventBus);
        modEventBus.addListener(AltarTests::registerTests);
    }

    private static void registerTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(SACRIFICES.getId());
        event.registerTest(SACRIFICES.getId(), new FunctionGameTestInstance(SACRIFICES.getKey(),
                new TestData<>(environment, ResourceLocation.withDefaultNamespace("empty"), 100, 0, true)));
    }

    // The menu dedicates the altar once. Then it takes the right amount of meat, and none when there is nothing to give.
    private static void sacrifices(GameTestHelper helper) {
        var level = helper.getLevel();
        var altar = helper.absolutePos(BlockPos.ZERO).above();
        var wheat = altar.east();
        level.setBlockAndUpdate(altar, Altar.ALTAR.get().defaultBlockState());
        level.setBlockAndUpdate(wheat.below(), Blocks.FARMLAND.defaultBlockState());
        level.setBlockAndUpdate(wheat, Blocks.WHEAT.defaultBlockState());
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(Vec3.atBottomCenterOf(altar.above()));

        var menu = new AltarMenu(0, player.getInventory(), level, altar);
        var otherMenu = new AltarMenu(1, player.getInventory(), level, altar);
        helper.assertTrue(menu.stillValid(player), Component.literal("a new altar asks for a god"));
        menu.clicked(0, 0, ClickType.PICKUP, player);
        helper.assertTrue(level.getBlockState(altar).getValue(AltarBlock.GOD) == God.CERES, Component.literal("dedicated to Ceres"));
        helper.assertTrue(!menu.stillValid(player), Component.literal("and the menu closes"));
        otherMenu.clicked(1, 0, ClickType.PICKUP, player);
        helper.assertTrue(level.getBlockState(altar).getValue(AltarBlock.GOD) == God.CERES, Component.literal("a menu opened earlier can't change it"));
        helper.assertTrue(player.getInventory().isEmpty() && menu.getCarried().isEmpty(), Component.literal("the button stays in the menu"));

        var beef = new ItemStack(Items.BEEF, 2);
        offer(level, altar, player, beef);
        helper.assertTrue(beef.getCount() == 2 && !isGrown(level, wheat), Component.literal("two beef are not enough"));
        beef.setCount(7);
        offer(level, altar, player, beef);
        helper.assertTrue(beef.getCount() == 4 && isGrown(level, wheat), Component.literal("three beef grow the wheat"));
        offer(level, altar, player, beef);
        helper.assertTrue(beef.getCount() == 4, Component.literal("nothing to grow, nothing taken"));

        var helmet = new ItemStack(Items.IRON_HELMET);
        helmet.setDamageValue(10);
        player.setItemSlot(EquipmentSlot.HEAD, helmet);
        var shield = new ItemStack(Items.SHIELD);
        shield.setDamageValue(10);
        player.setItemSlot(EquipmentSlot.OFFHAND, shield);
        level.setBlockAndUpdate(altar, Altar.ALTAR.get().defaultBlockState().setValue(AltarBlock.GOD, God.SVAROG));
        var chicken = new ItemStack(Items.CHICKEN, 6);
        offer(level, altar, player, chicken);
        helper.assertTrue(chicken.isEmpty() && !player.getItemBySlot(EquipmentSlot.HEAD).isDamaged(), Component.literal("six chicken repair the helmet"));
        helper.assertTrue(player.getOffhandItem().getDamageValue() == 10, Component.literal("but not what is held"));

        level.setBlockAndUpdate(altar, Blocks.STONE.defaultBlockState());
        otherMenu.clicked(1, 0, ClickType.PICKUP, player);
        helper.assertTrue(level.getBlockState(altar).is(Blocks.STONE), Component.literal("a click after the altar is broken does nothing"));
        helper.succeed();
    }

    private static void offer(ServerLevel level, BlockPos altar, Player player, ItemStack meat) {
        level.getBlockState(altar).useItemOn(meat, level, player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(altar), Direction.UP, altar, false));
    }

    private static boolean isGrown(ServerLevel level, BlockPos wheat) {
        return ((CropBlock) Blocks.WHEAT).isMaxAge(level.getBlockState(wheat));
    }

    private AltarTests() {}
}
