package com.peruna.perunamod.realm;

import com.peruna.perunamod.Peruna;
import com.peruna.perunamod.sacredsite.SacredSite;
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
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** GameTests for the sacred oak. Run with ./gradlew runGameTestServer. */
final class SacredOakTests {
    private static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, Peruna.MODID);

    private static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> IDOL_DROPS_ONE_LOGOS =
            FUNCTIONS.register("idol_drops_one_logos", () -> SacredOakTests::idolDropsOneLogos);

    private static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> SILK_TOUCH_MOVES_IDOL =
            FUNCTIONS.register("silk_touch_moves_idol", () -> SacredOakTests::silkTouchMovesIdol);

    private static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> ARRIVALS_SHARE_ONE_IDOL =
            FUNCTIONS.register("arrivals_share_one_idol", () -> SacredOakTests::arrivalsShareOneIdol);

    private static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> REALM_IS_COMPLETE =
            FUNCTIONS.register("realm_is_complete", () -> SacredOakTests::realmIsComplete);

    private static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> NOBODY_ARRIVES_IN_MID_AIR =
            FUNCTIONS.register("nobody_arrives_in_mid_air", () -> SacredOakTests::nobodyArrivesInMidAir);

    static void register(IEventBus modEventBus) {
        FUNCTIONS.register(modEventBus);
        modEventBus.addListener(SacredOakTests::registerTests);
    }

    private static void registerTests(RegisterGameTestsEvent event) {
        // one environment each, so they run one after the other: an idol from one would be found by the other
        for (var test : List.of(IDOL_DROPS_ONE_LOGOS, SILK_TOUCH_MOVES_IDOL, ARRIVALS_SHARE_ONE_IDOL, REALM_IS_COMPLETE, NOBODY_ARRIVES_IN_MID_AIR)) {
            var environment = event.registerEnvironment(test.getId());
            event.registerTest(test.getId(), new FunctionGameTestInstance(test.getKey(),
                    new TestData<>(environment, ResourceLocation.withDefaultNamespace("empty"), 100, 0, true)));
        }
    }

    // World generation places both halves, and chopping either one takes the whole idol and gives exactly one Logos.
    private static void idolDropsOneLogos(GameTestHelper helper) {
        var level = helper.getLevel();
        var base = helper.absolutePos(BlockPos.ZERO).above();
        level.setBlockAndUpdate(base.below(), Blocks.DIRT.defaultBlockState());
        var idol = level.registryAccess().lookupOrThrow(Registries.CONFIGURED_FEATURE).getOrThrow(
                ResourceKey.create(Registries.CONFIGURED_FEATURE, ResourceLocation.fromNamespaceAndPath(Peruna.MODID, "sacred_oak_idol"))).value();
        helper.assertTrue(idol.place(level, level.getChunkSource().getGenerator(), level.getRandom(), base), Component.literal("the idol is placed"));
        helper.assertTrue(level.getBlockState(base).is(SacredOak.IDOL.get()) && level.getBlockState(base.above()).is(SacredOak.IDOL.get()),
                Component.literal("two blocks high"));

        level.destroyBlock(base.above(), true);
        helper.assertTrue(level.isEmptyBlock(base), Component.literal("the bottom half goes too"));
        int logos = level.getEntitiesOfClass(ItemEntity.class, new AABB(base).inflate(3)).stream()
                .filter(drop -> drop.getItem().is(SacredSite.LOGOS.get())).mapToInt(drop -> drop.getItem().getCount()).sum();
        helper.assertTrue(logos == 1, Component.literal("one Logos"));
        helper.succeed();
    }

    // Silk Touch gives the idol instead of Logos, whichever half is hit, and never both.
    private static void silkTouchMovesIdol(GameTestHelper helper) {
        var level = helper.getLevel();
        var base = helper.absolutePos(BlockPos.ZERO).above();
        level.setBlockAndUpdate(base.below(), Blocks.STONE.defaultBlockState());
        DoublePlantBlock.placeAt(level, SacredOak.IDOL.get().defaultBlockState(), base, Block.UPDATE_ALL);
        var axe = new ItemStack(Items.DIAMOND_AXE);
        axe.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), 1);
        for (BlockPos half : List.of(base, base.above())) {
            var drops = Block.getDrops(level.getBlockState(half), level, half, null, null, axe);
            helper.assertTrue(drops.size() == 1 && drops.getFirst().is(SacredOak.IDOL.get().asItem()), Component.literal("one idol, nothing else"));
        }
        level.removeBlock(base, false);
        helper.assertTrue(level.isEmptyBlock(base.above()), Component.literal("no half left behind"));
        helper.succeed();
    }

    // Arriving makes one idol and later arrivals use it: if each made its own, every trip would be free Logos.
    private static void arrivalsShareOneIdol(GameTestHelper helper) {
        var level = helper.getLevel();
        var near = helper.absolutePos(BlockPos.ZERO);
        var idol = RealmTravel.findOrPlaceIdol(level, near);
        helper.assertTrue(level.getBlockState(idol).is(SacredOak.IDOL.get()), Component.literal("an idol to arrive at"));
        // the game records where idols are a moment after they are placed
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(RealmTravel.findOrPlaceIdol(level, near).equals(idol), Component.literal("the same idol again"));
            helper.succeed();
        });
    }

    // The realm's places are files the JSON names; a missing one would only leave a hole. And players must arrive at an idol that is really there.
    private static void realmIsComplete(GameTestHelper helper) {
        var level = helper.getLevel();
        var templates = level.getServer().getStructureManager();
        boolean idol = false;
        for (var structure : level.registryAccess().lookupOrThrow(Registries.STRUCTURE)) {
            if (!(structure instanceof FixedStructure place)) continue;
            for (var part : place.parts) {
                var template = templates.get(part.template());
                helper.assertTrue(template.isPresent(), Component.literal("missing " + part.template()));
                idol |= template.get().filterBlocks(part.pos(), new StructurePlaceSettings(), SacredOak.IDOL.get()).stream()
                        .anyMatch(block -> block.pos().equals(RealmTravel.ARRIVAL));
            }
        }
        helper.assertTrue(idol, Component.literal("an idol at the arrival point"));
        var land = level.registryAccess().lookupOrThrow(Registries.DENSITY_FUNCTION).getOrThrow(
                ResourceKey.create(Registries.DENSITY_FUNCTION, ResourceLocation.fromNamespaceAndPath(Peruna.MODID, "realm/top"))).value();
        double height = land.compute(new DensityFunction.SinglePointContext(RealmTravel.ARRIVAL.getX(), 0, RealmTravel.ARRIVAL.getZ()));
        helper.assertTrue(height == RealmTravel.ARRIVAL.getY() - 0.5, Component.literal("level ground under it"));
        helper.succeed();
    }

    // An idol moved to the edge of the island may face the void.
    private static void nobodyArrivesInMidAir(GameTestHelper helper) {
        var level = helper.getLevel();
        var idol = helper.absolutePos(BlockPos.ZERO).above(20);
        level.setBlockAndUpdate(idol.below(), Blocks.STONE.defaultBlockState());
        DoublePlantBlock.placeAt(level, SacredOak.IDOL.get().defaultBlockState(), idol, Block.UPDATE_ALL);
        helper.assertTrue(RealmTravel.inFrontOf(level, idol).equals(idol.above(2)), Component.literal("on top of the idol, not over the drop"));
        level.setBlockAndUpdate(idol.north().below(), Blocks.STONE.defaultBlockState());
        helper.assertTrue(RealmTravel.inFrontOf(level, idol).equals(idol.north()), Component.literal("in front of it when there is a floor"));
        helper.succeed();
    }

    private SacredOakTests() {}
}
