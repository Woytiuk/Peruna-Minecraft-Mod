package com.peruna.perunamod.realm;

import com.peruna.perunamod.godarmour.GodArmour;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.levelgen.Heightmap;

/** Moves a player between the world they came from and the one place where everyone arrives in the Divine Realm. */
final class RealmTravel {
    private static final int IDOL_SEARCH = 128; // the distance Nether portals link over
    /** The idol in the south of the island. It is part of the island's structures, and is put back here if someone took it. */
    static final BlockPos ARRIVAL = new BlockPos(0, 101, 209);

    /** Right-clicking an idol. A god's full armour is needed to enter the realm, but not to leave it. */
    static InteractionResult use(Level level, Player player) {
        if (!(level instanceof ServerLevel here)) return InteractionResult.SUCCESS;
        boolean goingHome = here.dimension() == SacredOak.DIVINE_REALM;
        // going home is never blocked, so losing the armour can't trap anyone in the realm
        if (!goingHome && !GodArmour.wearsFullSet(player)) {
            player.displayClientMessage(Component.translatable("block.peruna.sacred_oak_idol.refuses"), true);
            return InteractionResult.SUCCESS;
        }
        if (goingHome) {
            // no place to go back to if they came by command, or from a dimension that is gone: then it is the world spawn
            GlobalPos from = player.getExistingData(Realm.CAME_FROM)
                    .filter(saved -> here.getServer().getLevel(saved.dimension()) != null)
                    .orElseGet(() -> GlobalPos.of(Level.OVERWORLD, here.getServer().overworld().getSharedSpawnPos()));
            ServerLevel home = here.getServer().getLevel(from.dimension());
            // never makes an idol here: they are worth Logos, so going home must not leave one behind
            send(player, home, findIdol(home, from.pos()).map(idol -> inFrontOf(home, idol))
                    .orElseGet(() -> isOpen(home, from.pos()) ? from.pos() : surface(home, from.pos())));
        } else {
            ServerLevel realm = here.getServer().getLevel(SacredOak.DIVINE_REALM);
            if (realm == null) return InteractionResult.FAIL;
            player.setData(Realm.CAME_FROM, GlobalPos.of(here.dimension(), player.blockPosition()));
            send(player, realm, inFrontOf(realm, findOrPlaceIdol(realm, ARRIVAL)));
        }
        return InteractionResult.SUCCESS;
    }

    private static void send(Player player, ServerLevel there, BlockPos feet) {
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

    private static BlockPos placeIdol(ServerLevel level, BlockPos base) {
        if (!level.getBlockState(base.below()).isFaceSturdy(level, base.below(), Direction.UP)) {
            level.setBlockAndUpdate(base.below(), Blocks.DIRT.defaultBlockState());
        }
        DoublePlantBlock.placeAt(level, SacredOak.IDOL.get().defaultBlockState(), base, Block.UPDATE_ALL);
        return base;
    }

    /** The ground in front of an idol. Not the surface height, which would be on top of any branch overhead. */
    static BlockPos inFrontOf(ServerLevel level, BlockPos idol) {
        BlockPos feet = idol.relative(level.getBlockState(idol).getValue(IdolBlock.FACING));
        if (!isOpen(level, feet)) return surface(level, feet); // built over
        for (int drop = 0; drop < 6 && level.isEmptyBlock(feet.below()); drop++) feet = feet.below();
        if (!level.isEmptyBlock(feet.below())) return feet;
        // facing a long fall or the void: stand on top of the idol instead, if there is room under what is above it
        return isOpen(level, idol.above(2)) && isOpen(level, idol.above(3)) ? idol.above(2) : surface(level, idol);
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
