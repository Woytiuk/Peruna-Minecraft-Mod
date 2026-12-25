package com.peruna.perunamod.hero;

import com.peruna.perunamod.Peruna;
import java.util.Comparator;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.registries.DataPackRegistryEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Registers the heroes and their quests, and keeps count of what players defeat for them. */
public final class Heroes {
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Peruna.MODID);
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, Peruna.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<HeroEntity>> HERO = ENTITIES.register("hero",
            id -> EntityType.Builder.of(HeroEntity::new, MobCategory.MISC).sized(0.6F, 1.8F).eyeHeight(1.62F).clientTrackingRange(10)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

    static final Supplier<AttachmentType<QuestLog>> QUESTS = ATTACHMENTS.register("quests",
            () -> AttachmentType.builder(() -> QuestLog.EMPTY).serialize(QuestLog.CODEC).copyOnDeath().build());

    /** The first quest of this hero's that the player has not finished, or nothing once they are all done. */
    static Optional<Holder.Reference<Quest>> next(Player player, Hero hero) {
        var done = player.getData(QUESTS).done();
        return player.registryAccess().lookupOrThrow(Quest.REGISTRY).listElements()
                .filter(quest -> quest.value().hero() == hero && !done.contains(quest.key()))
                .min(Comparator.comparingInt(quest -> quest.value().order()));
    }

    private static void onDeath(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide() || !(event.getSource().getEntity() instanceof Player player)) return;
        var quests = player.registryAccess().lookupOrThrow(Quest.REGISTRY);
        var log = player.getData(QUESTS);
        for (var active : log.active().entrySet()) {
            // a quest can be gone if the datapack it came from was removed
            var goal = quests.get(active.getKey()).flatMap(quest -> quest.value().defeat()).orElse(null);
            if (goal == null || active.getValue() >= goal.count() || !event.getEntity().getType().is(goal.mobs())) continue;
            int defeated = active.getValue() + 1;
            player.setData(QUESTS, player.getData(QUESTS).with(active.getKey(), defeated));
            player.displayClientMessage(Component.translatable("quest.peruna.progress", Quest.title(active.getKey()), defeated, goal.count()), true);
        }
    }

    private static void addRegistry(DataPackRegistryEvent.NewRegistry event) {
        event.dataPackRegistry(Quest.REGISTRY, Quest.CODEC);
    }

    private static void addAttributes(EntityAttributeCreationEvent event) {
        event.put(HERO.get(), HeroEntity.attributes().build());
    }

    public static void register(IEventBus modEventBus) {
        ENTITIES.register(modEventBus);
        ATTACHMENTS.register(modEventBus);
        modEventBus.addListener(Heroes::addRegistry);
        modEventBus.addListener(Heroes::addAttributes);
        NeoForge.EVENT_BUS.addListener(Heroes::onDeath);
        HeroTests.register(modEventBus);
    }

    private Heroes() {}
}
