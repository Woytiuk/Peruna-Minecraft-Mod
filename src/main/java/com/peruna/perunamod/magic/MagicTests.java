package com.peruna.perunamod.magic;

import com.peruna.perunamod.Peruna;
import com.peruna.perunamod.util.TestLand;
import java.util.function.Consumer;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** GameTest for magic. Run with ./gradlew runGameTestServer. */
final class MagicTests {
    private static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS = DeferredRegister.create(Registries.TEST_FUNCTION, Peruna.MODID);
    private static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> GEMS_AND_STAFFS = FUNCTIONS.register("gems_and_staffs", () -> TestLand.around(MagicTests::gemsAndStaffs));

    static void register(IEventBus modEventBus) {
        FUNCTIONS.register(modEventBus);
        modEventBus.addListener(MagicTests::registerTests);
    }

    private static void registerTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(GEMS_AND_STAFFS.getId());
        event.registerTest(GEMS_AND_STAFFS.getId(), new FunctionGameTestInstance(GEMS_AND_STAFFS.getKey(),
                new TestData<>(environment, ResourceLocation.withDefaultNamespace("empty"), 100, 0, true)));
    }

    // One block carves one gem. A staff takes only as many as it has room for, gives them back, and casts them all at once.
    private static void gemsAndStaffs(GameTestHelper helper) {
        var level = helper.getLevel();
        var spot = helper.absolutePos(BlockPos.ZERO);
        for (var pos : BlockPos.betweenClosed(spot.offset(-3, 0, -3), spot.offset(3, 3, 8))) level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        for (var pos : BlockPos.betweenClosed(spot.offset(-3, -1, -3), spot.offset(3, -1, 8))) level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
        var carver = spot.offset(-2, 0, 0);
        level.setBlockAndUpdate(carver, Magic.GEM_CARVER.get().defaultBlockState());
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(spot.getBottomCenter());

        var ice = element(helper, "ice");
        var fire = element(helper, "fire");
        var air = element(helper, "air");
        player.getInventory().add(new ItemStack(Items.LAPIS_BLOCK));
        var menu = new GemCarverBlock.Menu(0, player.getInventory(), ContainerLevelAccess.create(level, carver), ice);
        menu.clicked(0, 0, ClickType.PICKUP, player);
        menu.clicked(0, 0, ClickType.PICKUP, player);
        helper.assertTrue(player.getInventory().countItem(Magic.CARVED_GEM.get()) == 1 && player.getInventory().countItem(Items.LAPIS_BLOCK) == 0, Component.literal("one block, one gem"));
        player.getInventory().clearContent();

        var staff = new ItemStack(Magic.BRONZE_STAFF.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, staff);
        var slot = new Slot(player.getInventory(), 0, 0, 0);
        for (Gem gem : new Gem[] {new Gem(ice, Carving.BOLT), new Gem(air, Carving.WARD), new Gem(fire, Carving.BOLT)}) {
            var carried = gem.toStack();
            staff.getItem().overrideOtherStackedOnMe(staff, carried, slot, ClickAction.PRIMARY, player, SlotAccess.NULL);
            helper.assertTrue(carried.isEmpty() == (gem.element() != fire), Component.literal("room for two"));
        }
        var cursor = new ItemStack[] {ItemStack.EMPTY};
        staff.getItem().overrideOtherStackedOnMe(staff, ItemStack.EMPTY, slot, ClickAction.SECONDARY, player, SlotAccess.of(() -> cursor[0], stack -> cursor[0] = stack));
        helper.assertTrue(new Gem(air, Carving.WARD).equals(cursor[0].get(Magic.GEM)) && StaffItem.gems(staff).size() == 1, Component.literal("the last gem comes back out"));
        staff.getItem().overrideOtherStackedOnMe(staff, new Gem(fire, Carving.BOLT).toStack(), slot, ClickAction.PRIMARY, player, SlotAccess.NULL);

        var target = helper.spawn(EntityType.COW, new BlockPos(0, 0, 4));
        target.setNoAi(true);
        player.lookAt(EntityAnchorArgument.Anchor.EYES, target.getBoundingBox().getCenter());
        staff.use(level, player, InteractionHand.MAIN_HAND);
        float expected = target.getMaxHealth() - ice.value().damage() - fire.value().damage();
        helper.assertTrue(target.getHealth() == expected, Component.literal("both bolts hurt: " + target.getHealth() + " not " + expected));
        helper.assertTrue(target.isOnFire() && target.hasEffect(MobEffects.SLOWNESS), Component.literal("and leave it burning and bound"));
        helper.assertTrue(player.getHealth() == player.getMaxHealth() && staff.getDamageValue() == 2, Component.literal("the caster is fine and the staff wears by two"));

        new Gem(air, Carving.WARD).cast(level, player, 1);
        helper.assertTrue(player.hasEffect(MobEffects.SLOW_FALLING), Component.literal("an air ward glides"));
        helper.succeed();
    }

    private static Holder<Element> element(GameTestHelper helper, String name) {
        return helper.getLevel().registryAccess().lookupOrThrow(Element.REGISTRY).getOrThrow(ResourceKey.create(Element.REGISTRY, ResourceLocation.fromNamespaceAndPath(Peruna.MODID, name)));
    }

    private MagicTests() {}
}
