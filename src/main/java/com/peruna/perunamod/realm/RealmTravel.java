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
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** Moves a player between the Overworld and the Divine Realm. Works like a Nether portal: use a face near the far side, or make one. */
final class RealmTravel {
    private static final int FACE_SEARCH = 128; // the distance Nether portals link over
    private static final int TREE_SEARCH = 16;

    /** Right-clicking an idol or a carved face. A god's full armour is needed to enter the realm, but not to leave it. */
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
        // Only the realm makes new faces: they are worth Logos, so going home must not leave one behind.
        Optional<BlockPos> face = there.dimension() == SacredOak.DIVINE_REALM
                ? Optional.of(findOrCarveFace(there, near)) : findFace(there, near);
        BlockPos feet = face.map(found -> inFrontOf(there, found)).orElseGet(() -> surface(there, near));
        player.teleportTo(there, feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, Set.of(), player.getYRot(), player.getXRot(), true);
    }

    static BlockPos findOrCarveFace(ServerLevel level, BlockPos near) {
        return findFace(level, near).orElseGet(() -> {
            Optional<BlockPos> trunk = findTrunk(level, near);
            if (trunk.isEmpty()) return placeIdol(level, near);
            BlockPos face = trunk.get().above(2);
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
                .filter(pos -> isFace(level.getBlockState(pos)));
    }

    static boolean isFace(BlockState state) {
        return state.is(SacredOak.CARVED.get()) || state.is(SacredOak.IDOL.get());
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

    /** Nowhere near a tree, such as out at sea: leave an idol, standing on dirt because it needs some. */
    private static BlockPos placeIdol(ServerLevel level, BlockPos near) {
        BlockPos base = surface(level, near);
        level.setBlockAndUpdate(base.below(), Blocks.DIRT.defaultBlockState());
        DoublePlantBlock.placeAt(level, SacredOak.IDOL.get().defaultBlockState(), base, Block.UPDATE_ALL);
        return base;
    }

    /** The ground in front of a face. Not the surface height, which would be on top of any branch overhead. */
    private static BlockPos inFrontOf(ServerLevel level, BlockPos face) {
        BlockPos feet = face.relative(level.getBlockState(face).getValue(HorizontalDirectionalBlock.FACING));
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
