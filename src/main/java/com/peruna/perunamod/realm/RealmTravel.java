package com.peruna.perunamod.realm;

import com.peruna.perunamod.godarmour.GodArmour;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.levelgen.Heightmap;

/** Moves a player between the Overworld and the Divine Realm. Works like a Nether portal: use an idol near the far side, or make one. */
final class RealmTravel {
    private static final int IDOL_SEARCH = 128; // the distance Nether portals link over
    private static final int GROUND_SEARCH = 16;

    /** Right-clicking an idol. A god's full armour is needed to enter the realm, but not to leave it. */
    static InteractionResult use(Level level, Player player) {
        if (!(level instanceof ServerLevel here)) return InteractionResult.SUCCESS;
        boolean goingHome = here.dimension() == SacredOak.DIVINE_REALM;
        // going home is never blocked, so losing the armour can't trap anyone in the realm
        if (!goingHome && !GodArmour.wearsFullSet(player)) {
            player.displayClientMessage(Component.translatable("block.peruna.sacred_oak_idol.refuses"), true);
            return InteractionResult.SUCCESS;
        }
        ServerLevel there = here.getServer().getLevel(goingHome ? Level.OVERWORLD : SacredOak.DIVINE_REALM);
        if (there == null) return InteractionResult.FAIL;

        send(player, there);
        return InteractionResult.SUCCESS;
    }

    private static void send(Player player, ServerLevel there) {
        BlockPos near = player.blockPosition();
        // Only the realm makes new idols: they are worth Logos, so going home must not leave one behind.
        Optional<BlockPos> idol = there.dimension() == SacredOak.DIVINE_REALM
                ? Optional.of(findOrPlaceIdol(there, near)) : findIdol(there, near);
        BlockPos feet = idol.map(found -> inFrontOf(there, found)).orElseGet(() -> surface(there, near));
        player.teleportTo(there, feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, Set.of(), player.getYRot(), player.getXRot(), true);
    }

    static BlockPos findOrPlaceIdol(ServerLevel level, BlockPos near) {
        return findIdol(level, near).orElseGet(() -> placeIdol(level, near));
    }

    private static Optional<BlockPos> findIdol(ServerLevel level, BlockPos near) {
        PoiManager idols = level.getPoiManager();
        idols.ensureLoadedAndValid(level, near, IDOL_SEARCH);
        return idols.findClosest(type -> type.is(SacredOak.IDOL_POI.getKey()), near, IDOL_SEARCH, PoiManager.Occupancy.ANY)
                .filter(pos -> level.getBlockState(pos).is(SacredOak.IDOL.get()));
    }

    private static BlockPos placeIdol(ServerLevel level, BlockPos near) {
        // the nearest open ground, because in the forest the surface is often the top of a tree
        BlockPos base = surface(level, BlockPos.findClosestMatch(near, GROUND_SEARCH, 0,
                column -> level.getBlockState(surface(level, column).below()).is(BlockTags.DIRT)).orElse(near));
        // out at sea there is only water to stand on
        if (!level.getBlockState(base.below()).isFaceSturdy(level, base.below(), Direction.UP)) {
            level.setBlockAndUpdate(base.below(), Blocks.DIRT.defaultBlockState());
        }
        Direction front = Direction.Plane.HORIZONTAL.stream()
                .filter(side -> isOpen(level, base.relative(side))).findFirst().orElse(Direction.NORTH);
        DoublePlantBlock.placeAt(level, SacredOak.IDOL.get().defaultBlockState().setValue(IdolBlock.FACING, front), base, Block.UPDATE_ALL);
        return base;
    }

    /** The ground in front of an idol. Not the surface height, which would be on top of any branch overhead. */
    private static BlockPos inFrontOf(ServerLevel level, BlockPos idol) {
        BlockPos feet = idol.relative(level.getBlockState(idol).getValue(IdolBlock.FACING));
        if (!isOpen(level, feet)) return surface(level, feet); // built over
        for (int drop = 0; drop < 6 && level.isEmptyBlock(feet.below()); drop++) feet = feet.below();
        return feet;
    }

    /** Room to stand: air, or something like grass that a player walks through. */
    private static boolean isOpen(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }

    private static BlockPos surface(ServerLevel level, BlockPos column) {
        level.getChunk(column); // load it first: the height of an unloaded chunk reads as the bottom of the world
        return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
    }

    private RealmTravel() {}
}
