package com.peruna.perunamod.block;

import com.peruna.perunamod.Peruna;
import com.peruna.perunamod.item.ModItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Function;
import java.util.function.Supplier;

public class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Peruna.MODID);

    public static final DeferredBlock<Block> BRONZE_BLOCK =
            registerBlock("bronze_block", rl ->
                    new Block(BlockBehaviour.Properties.of()
                            .setId(ResourceKey.create(Registries.BLOCK, rl))
                            .strength(3.0F, 6.0F)
                            .requiresCorrectToolForDrops()
                            .sound(SoundType.IRON)
                    )
            );

    //public static final DeferredBlock<Block> BLOCK_CELESTIAL_BRONZE = registerBlock("block_celestial_bronze", () -> new Block(BlockBehaviour.Properties.of().strength(4f).requiresCorrectToolForDrops().sound(SoundType.IRON)));

    private static <T extends Block> DeferredBlock<T> registerBlock(String name, Function<ResourceLocation, T> factory) {
        DeferredBlock<T> reg = BLOCKS.register(name, factory);
        // IMPORTANT: set the item id using the RL passed by the registry
        ModItems.ITEMS.register(name, rl ->
                new BlockItem(
                        reg.get(),
                        new Item.Properties().setId(ResourceKey.create(Registries.ITEM, rl))
                )
        );
        return reg;
    }
    /*private static <T extends Block> void registerBlockItem(String name, DeferredBlock<T> block){
        ModItems.ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
    }*/

    public static void register(IEventBus eventBus){
        BLOCKS.register(eventBus);
    }
}
