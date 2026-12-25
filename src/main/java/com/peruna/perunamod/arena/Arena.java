package com.peruna.perunamod.arena;

import com.peruna.perunamod.Peruna;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DataPackRegistryEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registers the arena gong and the waves it calls: see {@link ArenaGongEntity} and {@link Wave}. */
public final class Arena {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Peruna.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Peruna.MODID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Peruna.MODID);

    public static final DeferredBlock<ArenaGongBlock> GONG = BLOCKS.registerBlock("arena_gong", ArenaGongBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.BELL).noOcclusion());
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ArenaGongEntity>> GONG_ENTITY = BLOCK_ENTITIES.register("arena_gong",
            () -> new BlockEntityType<>(ArenaGongEntity::new, GONG.get()));

    private static void addRegistry(DataPackRegistryEvent.NewRegistry event) {
        event.dataPackRegistry(Wave.REGISTRY, Wave.CODEC);
    }

    public static void register(IEventBus modEventBus) {
        ITEMS.registerSimpleBlockItem(GONG);
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITIES.register(modEventBus);
        modEventBus.addListener(Arena::addRegistry);
        ArenaTests.register(modEventBus);
    }

    private Arena() {}
}
