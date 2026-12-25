package com.peruna.perunamod.realm;

import com.mojang.serialization.MapCodec;
import com.peruna.perunamod.Peruna;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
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
    private static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, Peruna.MODID);
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, Peruna.MODID);

    /** Where a player was when they entered the realm, so going home takes them back there. Kept on death, because a bed in the realm can bring them back to it. */
    static final DeferredHolder<AttachmentType<?>, AttachmentType<GlobalPos>> CAME_FROM = ATTACHMENTS.register("came_from",
            () -> AttachmentType.builder(() -> GlobalPos.of(Level.OVERWORLD, BlockPos.ZERO)).serialize(GlobalPos.MAP_CODEC)
                    .copyOnDeath().build());

    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Peruna.MODID);
    /** Placed in the labyrinth by its structure file. */
    public static final DeferredHolder<EntityType<?>, EntityType<Minotaur>> MINOTAUR = ENTITIES.register("minotaur",
            id -> EntityType.Builder.of(Minotaur::new, MobCategory.MONSTER).sized(1.2F, 2.8F).eyeHeight(2.4F).clientTrackingRange(10)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

    private static void addAttributes(EntityAttributeCreationEvent event) {
        event.put(MINOTAUR.get(), Minotaur.attributes().build());
    }

    public static void register(IEventBus modEventBus) {
        ENTITIES.register(modEventBus);
        modEventBus.addListener(Realm::addAttributes);
        DENSITY_FUNCTIONS.register("distance", () -> Distance.CODEC);
        DENSITY_FUNCTIONS.register("grid", () -> Grid.CODEC);
        DENSITY_FUNCTIONS.register(modEventBus);
        FEATURES.register("realm_places", RealmPlaces::new);
        FEATURES.register(modEventBus);
        ATTACHMENTS.register(modEventBus);
    }

    private Realm() {}
}
