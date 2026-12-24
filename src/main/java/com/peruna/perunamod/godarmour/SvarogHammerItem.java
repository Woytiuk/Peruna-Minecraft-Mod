package com.peruna.perunamod.godarmour;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.level.Level;

/** Hits harder the further you fall, like a mace. Right-click to strike the ground as an anvil: everything near is thrown back, burning. */
public class SvarogHammerItem extends MaceItem {
    private static final double RADIUS = 4;
    private static final float DAMAGE = 8;
    private static final float BURN_SECONDS = 5;

    public SvarogHammerItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!player.onGround()) return InteractionResult.FAIL;
        if (level instanceof ServerLevel server) {
            var ground = player.position();
            // no fire is placed, so it can't burn a build down
            GodWeapons.hurtAround(server, player, ground, RADIUS, DamageTypes.PLAYER_ATTACK, DAMAGE, struck -> {
                struck.igniteForSeconds(BURN_SECONDS);
                struck.knockback(1, ground.x - struck.getX(), ground.z - struck.getZ());
            });
            server.sendParticles(ParticleTypes.LAVA, ground.x, ground.y + 0.2, ground.z, 40, RADIUS / 2, 0.1, RADIUS / 2, 0);
            server.playSound(null, player.blockPosition(), SoundEvents.ANVIL_LAND, player.getSoundSource(), 1, 0.6F);
            player.getItemInHand(hand).hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
        }
        return InteractionResult.SUCCESS;
    }
}
