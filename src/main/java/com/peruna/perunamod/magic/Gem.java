package com.peruna.perunamod.magic;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.peruna.perunamod.godarmour.GodWeapons;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.phys.Vec3;

/** A carved gem: an element, and the pattern that shapes it. A staff is a list of these. */
public record Gem(Holder<Element> element, Carving carving) {
    static final Codec<Gem> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Element.CODEC.fieldOf("element").forGetter(Gem::element),
            Carving.CODEC.fieldOf("carving").forGetter(Gem::carving)).apply(instance, Gem::new));
    static final StreamCodec<RegistryFriendlyByteBuf, Gem> STREAM_CODEC = StreamCodec.composite(
            Element.STREAM_CODEC, Gem::element, Carving.STREAM_CODEC.cast(), Gem::carving, Gem::new);

    private static final double BOLT_RANGE = 24;
    private static final double BOLT_RADIUS = 1.5;
    private static final double RING_RADIUS = 5;

    ItemStack toStack() {
        var stack = new ItemStack(Magic.CARVED_GEM.get());
        stack.set(Magic.GEM, this);
        stack.set(DataComponents.CUSTOM_MODEL_DATA, look());
        return stack;
    }

    /** The colour and shape for the item model, so new elements need no new models. */
    CustomModelData look() {
        return new CustomModelData(List.of(), List.of(), List.of(carving.getSerializedName()), List.of(element.value().colour()));
    }

    Component displayName() {
        return Component.translatable("item.peruna.carved_gem.named", Element.name(element), carving.displayName());
    }

    /** @param power multiplies the damage */
    void cast(ServerLevel level, Player caster, float power) {
        switch (carving) {
            case BOLT -> {
                var hit = ProjectileUtil.getHitResultOnViewVector(caster, target -> target instanceof LivingEntity && target.isPickable(), BOLT_RANGE).getLocation();
                var start = caster.getEyePosition().add(caster.getLookAngle()).subtract(0, 0.3, 0);
                for (double at = 0; at < 1; at += 0.4 / Math.max(1, start.distanceTo(hit))) sparkle(level, start.lerp(hit, at), 1, 0.03);
                sparkle(level, hit, 30, 0.5);
                strike(level, caster, hit, BOLT_RADIUS, power);
            }
            case RING -> {
                for (int angle = 0; angle < 360; angle += 6) {
                    var way = Vec3.directionFromRotation(0, angle);
                    for (double out = 1.5; out <= RING_RADIUS; out += 1.5) sparkle(level, caster.position().add(way.scale(out)).add(0, 0.3, 0), 1, 0.1);
                }
                strike(level, caster, caster.position(), RING_RADIUS, power);
            }
            case WARD -> {
                sparkle(level, caster.position().add(0, 1, 0), 40, 0.6);
                for (var effect : element.value().ward()) caster.addEffect(new MobEffectInstance(effect));
            }
        }
    }

    private void strike(ServerLevel level, Player caster, Vec3 centre, double radius, float power) {
        var magic = element.value();
        GodWeapons.hurtAround(level, caster, centre, radius, magic.damageType(), magic.damage() * power, target -> {
            if (magic.burn() > 0) target.igniteForSeconds(magic.burn());
            if (magic.freeze() > 0) target.setTicksFrozen(target.getTicksRequiredToFreeze() + magic.freeze());
            if (magic.push() > 0) target.knockback(magic.push(), caster.getX() - target.getX(), caster.getZ() - target.getZ());
            for (var effect : magic.curse()) target.addEffect(new MobEffectInstance(effect), caster);
            // the next gem in the staff strikes in the same moment, and would otherwise be shrugged off
            target.invulnerableTime = 0;
        });
    }

    private void sparkle(ServerLevel level, Vec3 at, int count, double spread) {
        level.sendParticles(new DustParticleOptions(element.value().colour(), 1.2F), at.x, at.y, at.z, count, spread, spread, spread, 0);
    }
}
