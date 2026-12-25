package com.peruna.perunamod.magic;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.peruna.perunamod.Peruna;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.RegistryFixedCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Item;

/**
 * What a gem's magic does. Each is a JSON file in data/peruna/peruna/element, so a datapack can add more; its name is element.peruna.(file name).
 *
 * @param gem     the block the Gem Carver cuts it from
 * @param colour  tints the gem and its magic
 * @param burn    seconds of fire on whatever is hit
 * @param freeze  ticks of freezing on whatever is hit
 * @param push    how hard whatever is hit is thrown away
 * @param curse   effects on whatever is hit
 * @param ward    effects on the caster, from a gem carved as a ward
 */
public record Element(Item gem, int colour, float damage, ResourceKey<DamageType> damageType, float burn, int freeze, float push,
        List<MobEffectInstance> curse, List<MobEffectInstance> ward) {
    public static final ResourceKey<Registry<Element>> REGISTRY = ResourceKey.createRegistryKey(ResourceLocation.fromNamespaceAndPath(Peruna.MODID, "element"));

    static final Codec<Element> DIRECT_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BuiltInRegistries.ITEM.byNameCodec().fieldOf("gem").forGetter(Element::gem),
            Codec.INT.fieldOf("colour").forGetter(Element::colour),
            Codec.FLOAT.fieldOf("damage").forGetter(Element::damage),
            ResourceKey.codec(Registries.DAMAGE_TYPE).fieldOf("damage_type").forGetter(Element::damageType),
            Codec.FLOAT.optionalFieldOf("burn", 0F).forGetter(Element::burn),
            Codec.INT.optionalFieldOf("freeze", 0).forGetter(Element::freeze),
            Codec.FLOAT.optionalFieldOf("push", 0F).forGetter(Element::push),
            MobEffectInstance.CODEC.listOf().optionalFieldOf("curse", List.of()).forGetter(Element::curse),
            MobEffectInstance.CODEC.listOf().optionalFieldOf("ward", List.of()).forGetter(Element::ward)).apply(instance, Element::new));

    static final Codec<Holder<Element>> CODEC = RegistryFixedCodec.create(REGISTRY);
    static final StreamCodec<RegistryFriendlyByteBuf, Holder<Element>> STREAM_CODEC = ByteBufCodecs.holderRegistry(REGISTRY);

    static Component name(Holder<Element> element) {
        return Component.translatable(element.unwrapKey().orElseThrow().location().toLanguageKey("element"));
    }
}
