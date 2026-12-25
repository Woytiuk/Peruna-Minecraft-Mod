package com.peruna.perunamod.godarmour;

import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/**
 * Ra's strength follows the sun and Khonsu's the moon: nothing in the other's half of the day, then level I, II, and around the peak III,
 * one more than a beacon or potion gives. In the minute around noon or midnight every hit also bursts over everything near.
 */
final class SunAndMoon {
    static final int NOON = 6000;
    static final int MIDNIGHT = 18000;
    static final int AT_PEAK = 4;
    private static final int DAY = 24000;

    private static final double BURST_RADIUS = 4;
    private static final float BURST_DAMAGE = 8;

    /** 0 to 4, by how far the time of day is from the peak: under 6000 ticks, 4000, 2000 and 600. */
    static int strength(long time, int peak) {
        long away = Math.abs(Math.floorMod(time - peak + DAY / 2, DAY) - DAY / 2);
        return away <= 600 ? AT_PEAK : away <= 2000 ? 3 : away <= 4000 ? 2 : away < 6000 ? 1 : 0;
    }

    private static int strength(Player wearer, int peak) {
        // the Nether and the End have no sun or moon
        return wearer.level().dimensionType().hasFixedTime() ? 0 : strength(wearer.level().getDayTime(), peak);
    }

    static void shine(ServerPlayer wearer, int peak) {
        int strength = strength(wearer, peak);
        if (strength == 0) return;
        GodArmour.giveEffects(wearer, GodArmour.BEACON_EFFECTS, Math.min(strength, 3) - 1);
        if (peak == NOON) GodArmour.giveEffects(wearer, List.of(MobEffects.FIRE_RESISTANCE), 0);
        else giveNightVision(wearer);
        if (Math.floorMod(wearer.level().getDayTime() - peak, DAY) == DAY - 600) {
            wearer.displayClientMessage(Component.translatable("item.peruna." + (peak == NOON ? "ra" : "khonsu") + ".peak"), true);
        }
    }

    /** It blinks through its last ten seconds, so it is renewed before those. */
    private static void giveNightVision(ServerPlayer wearer) {
        Holder<MobEffect> effect = MobEffects.NIGHT_VISION;
        var current = wearer.getEffect(effect);
        if (current == null || current.endsWithin(220)) wearer.addEffect(new MobEffectInstance(effect, 400, 0, true, false, true));
    }

    // After the hit has landed, so the burst can't take its place
    private static void onHit(LivingDamageEvent.Post event) {
        var source = event.getSource();
        if (!(source.getEntity() instanceof Player attacker) || !(attacker.level() instanceof ServerLevel level)) return;
        if (!source.is(DamageTypeTags.IS_PLAYER_ATTACK) && !(source.getDirectEntity() instanceof AbstractArrow)) return;
        if (GodArmour.RA.isWornBy(attacker) && strength(attacker, NOON) == AT_PEAK) burst(level, attacker, event, DamageTypes.IN_FIRE);
        if (GodArmour.KHONSU.isWornBy(attacker) && strength(attacker, MIDNIGHT) == AT_PEAK) burst(level, attacker, event, DamageTypes.FREEZE);
    }

    private static void burst(ServerLevel level, Player attacker, LivingDamageEvent.Post event, ResourceKey<DamageType> type) {
        var centre = event.getEntity().position();
        var fire = type == DamageTypes.IN_FIRE;
        level.sendParticles(fire ? ParticleTypes.FLAME : ParticleTypes.END_ROD, centre.x, centre.y + 1, centre.z, 40, 1, 0.5, 1, 0.15);
        GodWeapons.hurtAround(level, attacker, centre, BURST_RADIUS, type, BURST_DAMAGE, target -> {
            if (fire) target.igniteForSeconds(4);
            else target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 1), attacker);
        });
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener(SunAndMoon::onHit);
    }

    private SunAndMoon() {}
}
