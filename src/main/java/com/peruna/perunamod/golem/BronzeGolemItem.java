package com.peruna.perunamod.golem;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

/** Set it down and it wakes up, belonging to whoever placed it. */
public class BronzeGolemItem extends Item {
    public BronzeGolemItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!(context.getLevel() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
        var player = context.getPlayer();
        var golem = BronzeGolems.BRONZE_GOLEM.get().spawn(level, context.getItemInHand(), player,
                context.getClickedPos().relative(context.getClickedFace()), EntitySpawnReason.SPAWN_ITEM_USE, false, false);
        if (golem == null) return InteractionResult.FAIL;
        if (player != null) {
            // not tame(), which would also give the advancement for taming an animal
            golem.setTame(true, true);
            golem.setOwner(player);
        }
        context.getItemInHand().consume(1, player);
        return InteractionResult.SUCCESS_SERVER;
    }
}
