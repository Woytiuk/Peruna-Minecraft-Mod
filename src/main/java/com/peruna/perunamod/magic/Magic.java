package com.peruna.perunamod.magic;

import com.peruna.perunamod.Peruna;
import com.peruna.perunamod.util.ModTags;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DataPackRegistryEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registers gems, staffs, the Gem Carver and the elements. What each element does is JSON: see {@link Element}. */
public final class Magic {
    private static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Peruna.MODID);
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Peruna.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Peruna.MODID);

    static final DeferredHolder<DataComponentType<?>, DataComponentType<Gem>> GEM = COMPONENTS.registerComponentType("gem",
            builder -> builder.persistent(Gem.CODEC).networkSynchronized(Gem.STREAM_CODEC));
    static final DeferredHolder<DataComponentType<?>, DataComponentType<List<Gem>>> STAFF_GEMS = COMPONENTS.registerComponentType("staff_gems",
            builder -> builder.persistent(Gem.CODEC.listOf()).networkSynchronized(Gem.STREAM_CODEC.apply(ByteBufCodecs.list())));

    public static final DeferredBlock<GemCarverBlock> GEM_CARVER = BLOCKS.registerBlock("gem_carver", GemCarverBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONECUTTER).noOcclusion());
    public static final DeferredItem<Item> CARVED_GEM = ITEMS.registerItem("carved_gem", CarvedGemItem::new);
    public static final DeferredItem<Item> BRONZE_STAFF = ITEMS.registerItem("bronze_staff", props -> new StaffItem(2, 1,
            props.durability(250).enchantable(15).repairable(ModTags.Items.BRONZE_INGOTS).useCooldown(1.5F)));
    public static final DeferredItem<Item> CELESTIAL_BRONZE_STAFF = ITEMS.registerItem("celestial_bronze_staff", props -> new StaffItem(4, 1.5F,
            props.durability(800).enchantable(30).repairable(ModTags.Items.CELESTIAL_BRONZE_INGOTS).useCooldown(1.5F)));

    /** One of every gem, for the creative tab. */
    public static void addGems(HolderLookup.Provider registries, CreativeModeTab.Output output) {
        registries.lookupOrThrow(Element.REGISTRY).listElements().forEach(element -> {
            for (Carving carving : Carving.values()) output.accept(new Gem(element, carving).toStack());
        });
    }

    private static void addRegistry(DataPackRegistryEvent.NewRegistry event) {
        event.dataPackRegistry(Element.REGISTRY, Element.DIRECT_CODEC, Element.DIRECT_CODEC); // clients need the colours and names
    }

    public static void register(IEventBus modEventBus) {
        ITEMS.registerSimpleBlockItem(GEM_CARVER);
        COMPONENTS.register(modEventBus);
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        modEventBus.addListener(Magic::addRegistry);
        MagicTests.register(modEventBus);
    }

    private Magic() {}
}
