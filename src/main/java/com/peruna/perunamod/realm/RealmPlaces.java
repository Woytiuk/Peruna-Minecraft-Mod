package com.peruna.perunamod.realm;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;

/**
 * Everything built in the realm, each part at its own set position. Runs once for every chunk and places what falls inside it.
 * A feature, like the End's pillars, and not a structure: those are left out of worlds made with "Generate Structures" off.
 */
final class RealmPlaces extends Feature<RealmPlaces.Config> {
    private static final int PART_SIZE = 48; // tools/realm cuts the places into parts no bigger than this

    RealmPlaces() {
        super(Config.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> context) {
        var level = context.level();
        var chunk = new ChunkPos(context.origin());
        var box = new BoundingBox(chunk.getMinBlockX(), level.getMinY(), chunk.getMinBlockZ(), chunk.getMaxBlockX(), level.getMaxY(), chunk.getMaxBlockZ());
        // known shape: place the blocks exactly as saved, instead of letting each one react to neighbours that are not there yet
        var settings = new StructurePlaceSettings().setKnownShape(true).setBoundingBox(box);
        boolean placed = false;
        for (Part part : context.config().parts()) {
            BlockPos pos = part.pos();
            if (!box.intersects(pos.getX(), pos.getZ(), pos.getX() + PART_SIZE - 1, pos.getZ() + PART_SIZE - 1)) continue;
            var template = level.getLevel().getStructureManager().get(part.template())
                    .orElseThrow(() -> new IllegalStateException("Peruna is missing the structure file " + part.template()));
            placed |= template.placeInWorld(level, pos, pos, settings, context.random(), Block.UPDATE_CLIENTS);
        }
        return placed;
    }

    record Config(List<Part> parts) implements FeatureConfiguration {
        static final Codec<Config> CODEC = Part.CODEC.listOf().fieldOf("parts").xmap(Config::new, Config::parts).codec();
    }

    record Part(ResourceLocation template, BlockPos pos) {
        static final Codec<Part> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ResourceLocation.CODEC.fieldOf("template").forGetter(Part::template),
                BlockPos.CODEC.fieldOf("pos").forGetter(Part::pos)
        ).apply(instance, Part::new));
    }
}
