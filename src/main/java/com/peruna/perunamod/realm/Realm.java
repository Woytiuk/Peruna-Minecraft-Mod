package com.peruna.perunamod.realm;

import com.mojang.serialization.MapCodec;
import com.peruna.perunamod.Peruna;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * The Divine Realm: one island, the same in every world, with other islands far out past the edge.
 * Its shape, biomes and places are JSON and structure files in data/peruna, written by tools/realm.
 */
public final class Realm {
    private static final DeferredRegister<MapCodec<? extends DensityFunction>> DENSITY_FUNCTIONS =
            DeferredRegister.create(Registries.DENSITY_FUNCTION_TYPE, Peruna.MODID);
    private static final DeferredRegister<StructureType<?>> STRUCTURES = DeferredRegister.create(Registries.STRUCTURE_TYPE, Peruna.MODID);
    private static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, Peruna.MODID);
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, Peruna.MODID);

    static final DeferredHolder<StructureType<?>, StructureType<FixedStructure>> FIXED_STRUCTURE =
            STRUCTURES.register("fixed", () -> () -> FixedStructure.CODEC);
    static final DeferredHolder<StructurePieceType, StructurePieceType.StructureTemplateType> FIXED_PIECE =
            PIECES.register("fixed", () -> FixedStructure.Piece::new);

    /** Where a player was when they entered the realm, so going home takes them back there. Kept on death, because a bed in the realm can bring them back to it. */
    static final DeferredHolder<AttachmentType<?>, AttachmentType<GlobalPos>> CAME_FROM = ATTACHMENTS.register("came_from",
            () -> AttachmentType.builder(() -> GlobalPos.of(Level.OVERWORLD, BlockPos.ZERO)).serialize(GlobalPos.MAP_CODEC)
                    .copyOnDeath().build());

    public static void register(IEventBus modEventBus) {
        DENSITY_FUNCTIONS.register("distance", () -> Distance.CODEC);
        DENSITY_FUNCTIONS.register("grid", () -> Grid.CODEC);
        DENSITY_FUNCTIONS.register(modEventBus);
        STRUCTURES.register(modEventBus);
        PIECES.register(modEventBus);
        ATTACHMENTS.register(modEventBus);
    }

    private Realm() {}
}
