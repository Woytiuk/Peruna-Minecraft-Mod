package com.peruna.perunamod.realm;

import com.peruna.perunamod.Peruna;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.UntintedParticleLeavesBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The sacred oak: a pale tree of the Divine Realm. Idols carved from it stand in the Overworld and lead there.
 * The tree's shape, where idols stand, the realm and its forest are JSON in data/peruna.
 */
public final class SacredOak {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Peruna.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Peruna.MODID);
    private static final DeferredRegister<PoiType> POIS =
            DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE, Peruna.MODID);

    public static final ResourceKey<Level> DIVINE_REALM = ResourceKey.create(Registries.DIMENSION, id("divine_realm"));
    public static final ResourceKey<ConfiguredFeature<?, ?>> TREE = ResourceKey.create(Registries.CONFIGURED_FEATURE, id("sacred_oak"));

    private static final int FALLING_LEAF_COLOUR = 0xFFE39A2D;

    public static final DeferredBlock<RotatedPillarBlock> LOG = BLOCKS.registerBlock("sacred_oak_log",
            RotatedPillarBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.PALE_OAK_LOG));
    // copied from planks, not a log: a log's map colour needs an axis, which this block doesn't have
    public static final DeferredBlock<CarvedOakBlock> CARVED = BLOCKS.registerBlock("carved_sacred_oak",
            CarvedOakBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.PALE_OAK_PLANKS).lightLevel(state -> 7));
    // breaks when pushed, like a door: a piston moving one half would split it
    public static final DeferredBlock<IdolBlock> IDOL = BLOCKS.registerBlock("sacred_oak_idol", IdolBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.PALE_OAK_PLANKS).noOcclusion().pushReaction(PushReaction.DESTROY).lightLevel(state -> 7));
    public static final DeferredBlock<Block> PLANKS = BLOCKS.registerBlock("sacred_oak_planks",
            Block::new, BlockBehaviour.Properties.ofFullCopy(Blocks.PALE_OAK_PLANKS));
    public static final DeferredBlock<UntintedParticleLeavesBlock> LEAVES = BLOCKS.registerBlock("sacred_oak_leaves",
            properties -> new UntintedParticleLeavesBlock(0.02F,
                    ColorParticleOption.create(ParticleTypes.TINTED_LEAVES, FALLING_LEAF_COLOUR), properties),
            BlockBehaviour.Properties.ofFullCopy(Blocks.CHERRY_LEAVES));
    public static final DeferredBlock<SaplingBlock> SAPLING = BLOCKS.registerBlock("sacred_oak_sapling",
            properties -> new SaplingBlock(new TreeGrower("peruna_sacred_oak", Optional.empty(), Optional.of(TREE), Optional.empty()), properties),
            BlockBehaviour.Properties.ofFullCopy(Blocks.CHERRY_SAPLING));

    /** Lets the game look up where faces are, the way it does for Nether portals. */
    static final DeferredHolder<PoiType, PoiType> FACE_POI = POIS.register("carved_face",
            () -> new PoiType(Stream.concat(CARVED.get().getStateDefinition().getPossibleStates().stream(),
                    IDOL.get().getStateDefinition().getPossibleStates().stream()
                            .filter(state -> state.getValue(IdolBlock.HALF) == DoubleBlockHalf.LOWER)).collect(Collectors.toSet()), 0, 1));

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(Peruna.MODID, path);
    }

    public static void register(IEventBus modEventBus) {
        BLOCKS.getEntries().forEach(ITEMS::registerSimpleBlockItem);
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        POIS.register(modEventBus);
        SacredOakTests.register(modEventBus);
    }

    private SacredOak() {}
}
