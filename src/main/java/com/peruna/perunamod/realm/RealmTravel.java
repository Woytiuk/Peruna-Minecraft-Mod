package com.peruna.perunamod.realm;

import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

/** Moves a player between the Overworld and the Divine Realm. Works like a Nether portal: use a face near the far side, or make one. */
final class RealmTravel {
    private static final int FACE_SEARCH = 128; // the distance Nether portals link over
    private static final int TREE_SEARCH = 16;

    static void send(Player player, ServerLevel there) {
        BlockPos near = player.blockPosition();
        // Only the realm makes new faces: they are worth Logos, so going home must not leave one behind.
        Optional<BlockPos> face = there.dimension() == SacredOak.DIVINE_REALM
                ? Optional.of(findOrCarveFace(there, near)) : findFace(there, near);
        BlockPos feet = face.map(found -> inFrontOf(there, found)).orElseGet(() -> surface(there, near));
        player.teleportTo(there, feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, Set.of(), player.getYRot(), player.getXRot(), true);
    }

    static BlockPos findOrCarveFace(ServerLevel level, BlockPos near) {
        return findFace(level, near).orElseGet(() -> {
            BlockPos face = findTrunk(level, near).orElseGet(() -> plantTrunk(level, near)).above(2);
            Direction front = Direction.Plane.HORIZONTAL.stream()
                    .filter(side -> level.isEmptyBlock(face.relative(side))).findFirst().orElse(Direction.NORTH);
            level.setBlockAndUpdate(face, SacredOak.CARVED.get().defaultBlockState().setValue(CarvedOakBlock.FACING, front));
            return face;
        });
    }

    private static Optional<BlockPos> findFace(ServerLevel level, BlockPos near) {
        PoiManager faces = level.getPoiManager();
        faces.ensureLoadedAndValid(level, near, FACE_SEARCH);
        return faces.findClosest(type -> type.is(SacredOak.FACE_POI.getKey()), near, FACE_SEARCH, PoiManager.Occupancy.ANY)
                .filter(pos -> level.getBlockState(pos).is(SacredOak.CARVED.get()));
    }

    /** The lowest log of the nearest sacred oak: at least four logs standing on dirt, which rules out branches. */
    private static Optional<BlockPos> findTrunk(ServerLevel level, BlockPos near) {
        BlockPos closest = null;
        for (BlockPos column : BlockPos.betweenClosed(near.offset(-TREE_SEARCH, 0, -TREE_SEARCH), near.offset(TREE_SEARCH, 0, TREE_SEARCH))) {
            var pos = surface(level, column).below().mutable();
            int logs = 0;
            for (; level.getBlockState(pos).is(SacredOak.LOG.get()); pos.move(Direction.DOWN)) logs++;
            if (logs < 4 || !level.getBlockState(pos).is(BlockTags.DIRT)) continue;
            if (closest == null || pos.atY(0).distSqr(near.atY(0)) < closest.atY(0).distSqr(near.atY(0))) closest = pos.above();
        }
        return Optional.ofNullable(closest);
    }

    /** Nowhere near a tree, such as out at sea: leave a bare trunk to carve. */
    private static BlockPos plantTrunk(ServerLevel level, BlockPos near) {
        BlockPos base = surface(level, near);
        level.setBlockAndUpdate(base.below(), Blocks.DIRT.defaultBlockState());
        for (int y = 0; y < 4; y++) level.setBlockAndUpdate(base.above(y), SacredOak.LOG.get().defaultBlockState());
        return base;
    }

    /** The ground in front of a face. Not the surface height, which would be on top of any branch overhead. */
    private static BlockPos inFrontOf(ServerLevel level, BlockPos face) {
        BlockPos feet = face.relative(level.getBlockState(face).getValue(CarvedOakBlock.FACING));
        if (!level.isEmptyBlock(feet)) return surface(level, feet); // built over
        for (int drop = 0; drop < 6 && level.isEmptyBlock(feet.below()); drop++) feet = feet.below();
        return feet;
    }

    private static BlockPos surface(ServerLevel level, BlockPos column) {
        level.getChunk(column); // load it first: the height of an unloaded chunk reads as the bottom of the world
        return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
    }

    private RealmTravel() {}
}
