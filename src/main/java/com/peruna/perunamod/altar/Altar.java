package com.peruna.perunamod.altar;

import com.peruna.perunamod.Peruna;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registers the altar. What each god does is in {@link God}. */
public final class Altar {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Peruna.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Peruna.MODID);

    public static final DeferredBlock<AltarBlock> ALTAR = BLOCKS.registerBlock("altar", AltarBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.POLISHED_DIORITE).noOcclusion());

    public static void register(IEventBus modEventBus) {
        ITEMS.registerSimpleBlockItem(ALTAR);
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        AltarTests.register(modEventBus);
    }

    private Altar() {}
}
