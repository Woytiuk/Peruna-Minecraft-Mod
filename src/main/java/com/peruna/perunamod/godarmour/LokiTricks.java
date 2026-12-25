package com.peruna.perunamod.godarmour;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/**
 * Hit a wearer of Loki's set and they are suddenly somewhere else, while everything that was after them turns on something else.
 * What the set does to staffs is in StaffItem.
 */
final class LokiTricks {
    private static final int RECHARGE = 20 * 10;
    private static final int JUMP = 8;
    private static final double FOOLED_WITHIN = 16;

    private static void onHurt(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer wearer) || !wearer.isAlive() || !(event.getSource().getEntity() instanceof LivingEntity attacker) || attacker == wearer) return;
        var chestplate = wearer.getItemBySlot(EquipmentSlot.CHEST);
        // the recharge shows on the chestplate, like an ender pearl's
        if (!GodArmour.LOKI.isWornBy(wearer) || wearer.getCooldowns().isOnCooldown(chestplate)) return;
        wearer.getCooldowns().addCooldown(chestplate, RECHARGE);
        vanish(wearer);
    }

    static void vanish(ServerPlayer wearer) {
        var level = (ServerLevel) wearer.level();
        var from = wearer.position();
        fool(level, wearer);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, from.x, from.y + 1, from.z, 40, 0.3, 0.6, 0.3, 0.02);
        for (int tries = 0; tries < 16; tries++) {
            double x = from.x + (wearer.getRandom().nextDouble() - 0.5) * 2 * JUMP, z = from.z + (wearer.getRandom().nextDouble() - 0.5) * 2 * JUMP;
            // looks for ground below, and refuses spots inside blocks or in liquid
            if (wearer.randomTeleport(x, from.y + 2, z, true)) break;
        }
        wearer.playNotifySound(SoundEvents.ILLUSIONER_MIRROR_MOVE, wearer.getSoundSource(), 1, 1);
    }

    /** Everything hunting the wearer goes for whatever else is nearest to it instead. */
    static void fool(ServerLevel level, LivingEntity wearer) {
        var near = level.getEntitiesOfClass(Mob.class, wearer.getBoundingBox().inflate(FOOLED_WITHIN));
        for (Mob hunter : near) {
            if (hunter.getTarget() != wearer) continue;
            hunter.setTarget(near.stream().filter(other -> other != hunter && other.isAlive()).min((a, b) -> Double.compare(a.distanceToSqr(hunter), b.distanceToSqr(hunter))).orElse(null));
        }
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener(LokiTricks::onHurt);
    }

    private LokiTricks() {}
}
