package com.peruna.perunamod.sacredsite;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.LodestoneTracker;
import net.minecraft.world.level.Level;

/** Right-click finds the nearest Sacred site and points the vanilla compass needle at it. */
public class CelestialBronzeCompassItem extends Item {
    // shortcut: searches 100 chunks around the player only, widen if the ring spacing in the structure_set grows
    private static final int SEARCH_RADIUS_CHUNKS = 100;

    public CelestialBronzeCompassItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
        BlockPos site = server.findNearestMapStructure(SacredSite.SACRED_SITE_TAG, player.blockPosition(), SEARCH_RADIUS_CHUNKS, false);
        if (site == null) {
            player.displayClientMessage(Component.translatable("item.peruna.celestial_bronze_compass.none"), true);
            return InteractionResult.FAIL;
        }
        ItemStack stack = player.getItemInHand(hand);
        // tracked=false: the needle keeps pointing even though no lodestone block stands there
        stack.set(DataComponents.LODESTONE_TRACKER, new LodestoneTracker(Optional.of(GlobalPos.of(level.dimension(), site)), false));
        return InteractionResult.SUCCESS;
    }
}
