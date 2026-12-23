package com.peruna.perunamod.godarmour;

import com.peruna.perunamod.item.ModTools;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;

/** Right-click to call lightning down on whatever you are looking at, in any weather. */
public class PerunAxeItem extends AxeItem {
    private static final double RANGE = 48;
    private static final double RADIUS = 3; // the same reach as a real bolt
    private static final float DAMAGE = 10;

    public PerunAxeItem(Properties properties) {
        super(ModTools.CELESTIAL_BRONZE_MATERIAL, 8.0F, -3.0F, properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        var aim = ProjectileUtil.getHitResultOnViewVector(player, target -> target instanceof LivingEntity && target.isPickable(), RANGE);
        if (aim.getType() == HitResult.Type.MISS) return InteractionResult.FAIL;
        if (level instanceof ServerLevel server) {
            PerunStorm.showBolt(server, aim.getLocation());
            GodWeapons.hurtAround(server, player, aim.getLocation(), RADIUS, DamageTypes.LIGHTNING_BOLT, DAMAGE, struck -> {});
            player.getItemInHand(hand).hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
        }
        return InteractionResult.SUCCESS;
    }
}
