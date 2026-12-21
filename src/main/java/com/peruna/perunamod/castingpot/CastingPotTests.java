package com.peruna.perunamod.castingpot;

import com.peruna.perunamod.Peruna;
import com.peruna.perunamod.item.ModItems;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** GameTests for the Casting Pot. Run with ./gradlew runGameTestServer. */
public final class CastingPotTests {
    static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, Peruna.MODID);

    static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CASTS_BRONZE =
            FUNCTIONS.register("casts_bronze", () -> CastingPotTests::castsBronze);

    static void register(IEventBus modEventBus) {
        FUNCTIONS.register(modEventBus);
        modEventBus.addListener(CastingPotTests::registerTests);
    }

    private static void registerTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(ResourceLocation.fromNamespaceAndPath(Peruna.MODID, "default"));
        event.registerTest(CASTS_BRONZE.getId(), new FunctionGameTestInstance(CASTS_BRONZE.getKey(),
                new TestData<>(environment, ResourceLocation.withDefaultNamespace("empty"), 600, 0, true)));
    }

    // A pot with 2 iron + 2 copper casts 2 bronze and stays in the furnace, empty, with 2 damage.
    private static void castsBronze(GameTestHelper helper) {
        BlockPos pos = BlockPos.ZERO;
        helper.setBlock(pos, Blocks.FURNACE);
        FurnaceBlockEntity furnace = helper.getBlockEntity(pos, FurnaceBlockEntity.class);
        ItemStack pot = new ItemStack(CastingPot.CASTING_POT.get());
        pot.set(CastingPot.CONTENTS, new CastingPotContents(2, 2));
        furnace.setItem(0, pot);
        furnace.setItem(1, new ItemStack(Items.COAL));

        helper.succeedWhen(() -> {
            ItemStack out = furnace.getItem(2);
            helper.assertTrue(out.is(ModItems.BRONZE.get()), Component.literal("output is bronze"));
            helper.assertValueEqual(2, out.getCount(), Component.literal("bronze cast"));
            ItemStack left = furnace.getItem(0);
            helper.assertTrue(left.is(CastingPot.CASTING_POT.get()), Component.literal("pot stays in the furnace"));
            helper.assertValueEqual(CastingPotContents.EMPTY, CastingPotItem.contents(left), Component.literal("pot contents"));
            helper.assertValueEqual(2, left.getDamageValue(), Component.literal("pot damage"));
        });
    }

    private CastingPotTests() {}
}
