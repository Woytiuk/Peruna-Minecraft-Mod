package com.peruna.perunamod.realm;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

/**
 * A structure that stands at one set place in every world, unlike vanilla's, which are scattered by the seed.
 * It is cut into parts because the game only looks for a structure within 8 chunks of its centre.
 */
public class FixedStructure extends Structure {
    static final MapCodec<FixedStructure> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            settingsCodec(instance),
            BlockPos.CODEC.fieldOf("centre").forGetter(structure -> structure.centre),
            Part.CODEC.listOf().fieldOf("parts").forGetter(structure -> structure.parts)
    ).apply(instance, FixedStructure::new));

    private final BlockPos centre;
    final List<Part> parts;

    private FixedStructure(StructureSettings settings, BlockPos centre, List<Part> parts) {
        super(settings);
        this.centre = centre;
        this.parts = parts;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        if (!context.chunkPos().equals(new ChunkPos(centre))) return Optional.empty();
        return Optional.of(new GenerationStub(centre, pieces ->
                parts.forEach(part -> pieces.addPiece(new Piece(context.structureTemplateManager(), part)))));
    }

    @Override
    public StructureType<?> type() {
        return Realm.FIXED_STRUCTURE.get();
    }

    record Part(ResourceLocation template, BlockPos pos) {
        static final Codec<Part> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ResourceLocation.CODEC.fieldOf("template").forGetter(Part::template),
                BlockPos.CODEC.fieldOf("pos").forGetter(Part::pos)
        ).apply(instance, Part::new));
    }

    static class Piece extends TemplateStructurePiece {
        private Piece(StructureTemplateManager templates, Part part) {
            super(Realm.FIXED_PIECE.get(), 0, templates, part.template(), part.template().toString(), settings(), part.pos());
        }

        Piece(StructureTemplateManager templates, CompoundTag tag) {
            super(Realm.FIXED_PIECE.get(), tag, templates, id -> settings());
        }

        // known shape: place the blocks exactly as saved, instead of letting each one react to neighbours that are not there yet
        private static StructurePlaceSettings settings() {
            return new StructurePlaceSettings().setKnownShape(true);
        }

        @Override
        protected void handleDataMarker(String name, BlockPos pos, ServerLevelAccessor level, RandomSource random, BoundingBox box) {}
    }
}
