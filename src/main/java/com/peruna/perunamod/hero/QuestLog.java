package com.peruna.perunamod.hero;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceKey;

/** What a player has taken on, with how many mobs they have defeated for it, and what they have finished. Never changed in place. */
public record QuestLog(Map<ResourceKey<Quest>, Integer> active, Set<ResourceKey<Quest>> done) {
    static final QuestLog EMPTY = new QuestLog(Map.of(), Set.of());

    private static final Codec<ResourceKey<Quest>> QUEST = ResourceKey.codec(Quest.REGISTRY);
    static final MapCodec<QuestLog> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.unboundedMap(QUEST, Codec.INT).fieldOf("active").forGetter(QuestLog::active),
            QUEST.listOf().<Set<ResourceKey<Quest>>>xmap(Set::copyOf, List::copyOf).fieldOf("done").forGetter(QuestLog::done)).apply(instance, QuestLog::new));

    QuestLog with(ResourceKey<Quest> quest, int defeated) {
        var active = new HashMap<>(this.active);
        active.put(quest, defeated);
        return new QuestLog(Map.copyOf(active), done);
    }

    QuestLog finish(ResourceKey<Quest> quest) {
        var active = new HashMap<>(this.active);
        active.remove(quest);
        var done = new HashSet<>(this.done);
        done.add(quest);
        return new QuestLog(Map.copyOf(active), Set.copyOf(done));
    }
}
