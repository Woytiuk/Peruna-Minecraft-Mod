package com.peruna.perunamod.arena;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.peruna.perunamod.Peruna;
import java.util.List;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;

/** One round in the arena. Each is a JSON file in data/peruna/peruna/arena_wave, fought lowest order first, so a datapack can add or change them. */
public record Wave(int order, List<Group> fighters) {
    public static final ResourceKey<Registry<Wave>> REGISTRY = ResourceKey.createRegistryKey(ResourceLocation.fromNamespaceAndPath(Peruna.MODID, "arena_wave"));

    public record Group(EntityType<?> mob, int count) {
        static final Codec<Group> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                BuiltInRegistries.ENTITY_TYPE.byNameCodec().fieldOf("mob").forGetter(Group::mob),
                Codec.intRange(1, 100).fieldOf("count").forGetter(Group::count)).apply(instance, Group::new));
    }

    static final Codec<Wave> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("order").forGetter(Wave::order),
            Group.CODEC.listOf(1, 100).fieldOf("fighters").forGetter(Wave::fighters)).apply(instance, Wave::new));
}
