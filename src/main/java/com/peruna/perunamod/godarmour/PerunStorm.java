package com.peruna.perunamod.godarmour;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityStruckByLightningEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** What wearing Perun's full set does: lightning on every hit, no harm from lightning, and flight without rockets. */
final class PerunStorm {
    private static final float LIGHTNING_DAMAGE = 5; // the same as a real bolt

    // Melee hits and arrows. The bolt is only for show, so it can't start fires, hurt bystanders or charge creepers.
    private static void onHit(LivingIncomingDamageEvent event) {
        var source = event.getSource();
        var target = event.getEntity();
        if (!(target.level() instanceof ServerLevel level) || !(source.getEntity() instanceof Player attacker)) return;
        if (!source.is(DamageTypeTags.IS_PLAYER_ATTACK) && !(source.getDirectEntity() instanceof AbstractArrow)) return;
        // still flinching from the last hit: spam-clicking must not add bolts
        if (target.invulnerableTime > 10) return;
        if (!GodArmour.PERUN.isWornBy(attacker) || GodArmour.PERUN.isWornBy(target)) return;

        event.setAmount(event.getAmount() + LIGHTNING_DAMAGE);
        var bolt = new LightningBolt(EntityType.LIGHTNING_BOLT, level);
        bolt.setPos(target.position());
        bolt.setVisualOnly(true);
        level.addFreshEntity(bolt);
    }

    // Cancelling the strike itself also stops it setting the wearer on fire.
    private static void onStruck(EntityStruckByLightningEvent event) {
        if (event.getEntity() instanceof LivingEntity struck && GodArmour.PERUN.isWornBy(struck)) event.setCanceled(true);
    }

    // Holding forward while gliding pushes like a firework rocket that never burns out.
    // A player's own game decides how they move, so this runs there and not on the server.
    private static void onPlayerTick(PlayerTickEvent.Post event) {
        var player = event.getEntity();
        if (!player.isLocalPlayer() || !player.isFallFlying() || player.zza <= 0 || !GodArmour.PERUN.isWornBy(player)) return;
        var look = player.getLookAngle();
        var speed = player.getDeltaMovement();
        player.setDeltaMovement(speed.add(look.scale(0.1)).add(look.scale(1.5).subtract(speed).scale(0.5)));
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener(PerunStorm::onHit);
        NeoForge.EVENT_BUS.addListener(PerunStorm::onStruck);
        NeoForge.EVENT_BUS.addListener(PerunStorm::onPlayerTick);
    }

    private PerunStorm() {}
}
