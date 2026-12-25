package com.peruna.perunamod.hero;

import com.peruna.perunamod.Peruna;
import com.peruna.perunamod.sacredsite.SacredSite;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** GameTest for the heroes' quests. Run with ./gradlew runGameTestServer. */
final class HeroTests {
    private static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS = DeferredRegister.create(Registries.TEST_FUNCTION, Peruna.MODID);
    private static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> QUESTS = FUNCTIONS.register("hero_quests", () -> HeroTests::quests);

    static void register(IEventBus modEventBus) {
        FUNCTIONS.register(modEventBus);
        modEventBus.addListener(HeroTests::registerTests);
    }

    private static void registerTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(QUESTS.getId());
        event.registerTest(QUESTS.getId(), new FunctionGameTestInstance(QUESTS.getKey(),
                new TestData<>(environment, ResourceLocation.withDefaultNamespace("empty"), 100, 0, true)));
    }

    // Kills only count once the quest is taken, nothing is handed in early, each reward comes once, and the next quest follows.
    private static void quests(GameTestHelper helper) {
        var level = helper.getLevel();
        var hero = helper.spawn(Heroes.HERO.get(), BlockPos.ZERO);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(hero.position());
        for (Hero each : Hero.values()) helper.assertTrue(Heroes.next(player, each).isPresent(), Component.literal(each + " has a quest"));

        var hydra = Heroes.next(player, Hero.HERACLES).orElseThrow();
        int goal = hydra.value().defeat().orElseThrow().count();
        defeatSpiders(helper, player, 1);
        helper.assertTrue(player.getData(Heroes.QUESTS).active().isEmpty(), Component.literal("nothing counts yet"));
        var early = press(hero, player);
        helper.assertTrue(player.getData(Heroes.QUESTS).active().get(hydra.key()) == 0, Component.literal("quest taken"));
        defeatSpiders(helper, player, goal - 1);
        press(hero, player);
        helper.assertTrue(player.getInventory().isEmpty(), Component.literal("one short, no reward"));
        defeatSpiders(helper, player, 2);
        press(hero, player);
        int rewards = hydra.value().rewards().size();
        helper.assertTrue(player.getInventory().getNonEquipmentItems().stream().filter(stack -> !stack.isEmpty()).count() == rewards && player.totalExperience == hydra.value().xp(), Component.literal("rewarded"));
        early.clicked(8, 0, ClickType.PICKUP, player);
        helper.assertTrue(player.totalExperience == hydra.value().xp(), Component.literal("a menu left open can't pay twice"));

        player.getInventory().clearContent();
        press(hero, player); // the second labour: golden apples
        player.getInventory().add(new ItemStack(Items.GOLDEN_APPLE, 2));
        press(hero, player);
        helper.assertTrue(player.getInventory().countItem(Items.GOLDEN_APPLE) == 2, Component.literal("two apples are not enough"));
        player.getInventory().add(new ItemStack(Items.GOLDEN_APPLE, 5));
        press(hero, player);
        helper.assertTrue(player.getInventory().countItem(Items.GOLDEN_APPLE) == 4 && player.getInventory().countItem(SacredSite.LOGOS.get()) == 1, Component.literal("three apples for a Logos"));

        helper.assertTrue(!hero.hurtServer(level, level.damageSources().playerAttack(player), 5), Component.literal("players can't hurt a hero"));
        helper.succeed();
    }

    private static HeroMenu press(HeroEntity hero, Player player) {
        var menu = new HeroMenu(0, player.getInventory(), hero, Heroes.next(player, hero.hero()).orElseThrow());
        menu.clicked(8, 0, ClickType.PICKUP, player);
        return menu;
    }

    private static void defeatSpiders(GameTestHelper helper, Player player, int count) {
        for (int i = 0; i < count; i++) helper.spawn(EntityType.SPIDER, BlockPos.ZERO).hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 1000);
    }

    private HeroTests() {}
}
