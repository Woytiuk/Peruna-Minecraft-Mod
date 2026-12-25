package com.peruna.perunamod.hero;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.peruna.perunamod.Peruna;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.crafting.SizedIngredient;

/**
 * One thing a hero asks for: items to bring, mobs to defeat, or both. Each is a JSON file in data/peruna/peruna/quest, so a datapack can add more.
 * A hero gives theirs one at a time, lowest order first. The title and story are quest.peruna.(file name) and .story in the lang file.
 */
public record Quest(Hero hero, int order, List<SizedIngredient> bring, Optional<Defeat> defeat, List<ItemStack> rewards, int xp) {
    public static final ResourceKey<Registry<Quest>> REGISTRY = ResourceKey.createRegistryKey(ResourceLocation.fromNamespaceAndPath(Peruna.MODID, "quest"));

    public record Defeat(HolderSet<EntityType<?>> mobs, int count) {
        static final Codec<Defeat> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                RegistryCodecs.homogeneousList(Registries.ENTITY_TYPE).fieldOf("mobs").forGetter(Defeat::mobs),
                Codec.intRange(1, Integer.MAX_VALUE).fieldOf("count").forGetter(Defeat::count)).apply(instance, Defeat::new));
    }

    public static final Codec<Quest> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Hero.CODEC.fieldOf("hero").forGetter(Quest::hero),
            Codec.INT.fieldOf("order").forGetter(Quest::order),
            SizedIngredient.NESTED_CODEC.listOf().optionalFieldOf("bring", List.of()).forGetter(Quest::bring),
            Defeat.CODEC.optionalFieldOf("defeat").forGetter(Quest::defeat),
            ItemStack.CODEC.listOf().fieldOf("rewards").forGetter(Quest::rewards),
            Codec.INT.optionalFieldOf("xp", 0).forGetter(Quest::xp)).apply(instance, Quest::new));

    static Component title(ResourceKey<Quest> quest) {
        return Component.translatable(quest.location().toLanguageKey("quest"));
    }

    static Component story(ResourceKey<Quest> quest) {
        return Component.translatable(quest.location().toLanguageKey("quest") + ".story");
    }

    boolean isMet(Inventory inventory, int defeated) {
        return defeat.map(goal -> defeated >= goal.count).orElse(true) && bring.stream().allMatch(items -> count(inventory, items) >= items.count());
    }

    static int count(Inventory inventory, SizedIngredient items) {
        int count = 0;
        for (var stack : inventory) if (items.ingredient().test(stack)) count += stack.getCount();
        return count;
    }

    void takeItems(Inventory inventory) {
        for (var items : bring) inventory.clearOrCountMatchingItems(items.ingredient()::test, items.count(), inventory.player.inventoryMenu.getCraftSlots());
    }
}
