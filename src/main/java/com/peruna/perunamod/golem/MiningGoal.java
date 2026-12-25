package com.peruna.perunamod.golem;

import com.peruna.perunamod.item.ModTools;
import com.peruna.perunamod.util.ModTags;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import org.jetbrains.annotations.Nullable;

/**
 * Finds the nearest wanted ore around the work site, walks there or digs a tunnel, mines it, and carries full loads to the chest.
 * It only digs through blocks in the golem_can_dig tag, so it never eats into a building, and it leaves an ore alone rather than let lava or water in.
 */
class MiningGoal extends Goal {
    private static final int RANGE = 12;
    private static final int HEIGHT = 6;
    private static final double REACH = 3.5;
    /** Bronze pickaxe speed is 5 ticks per point of hardness. A golem takes its time. */
    private static final int TICKS_PER_HARDNESS = 12;
    private static final int GIVE_UP_AFTER = 20 * 45;
    /** One step takes well under a second, so after this long it has slipped or bumped into something. */
    private static final int STEP_TICKS = 40;

    private final BronzeGolem golem;
    private final Set<BlockPos> tooHard = new HashSet<>();
    @Nullable private BlockPos ore;
    @Nullable private BlockPos digging;
    /** The next step of the tunnel, once it has been cleared. */
    @Nullable private BlockPos step;
    private int dug;
    private int spent;
    private int stepping;
    private boolean unloading;

    MiningGoal(BronzeGolem golem) {
        this.golem = golem;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return golem.order() == BronzeGolem.Order.MINE;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        tooHard.clear();
        unloading = false;
        next(null);
    }

    @Override
    public void stop() {
        next(null);
        golem.getNavigation().stop();
    }

    private void next(@Nullable BlockPos ore) {
        if (digging != null) golem.level().destroyBlockProgress(golem.getId(), digging, -1);
        this.ore = ore;
        digging = null;
        step = null;
        dug = 0;
        spent = 0;
    }

    private void giveUpOnOre() {
        tooHard.add(ore);
        next(null);
    }

    @Override
    public void tick() {
        var level = (ServerLevel) golem.level();
        if (!EventHooks.canEntityGrief(level, golem)) golem.stopWork("not_allowed");
        else if (unloading) unload(level);
        else if (golem.isPackFull()) goUnload();
        else if (ore == null) findOre(level);
        else if (!isWanted(level.getBlockState(ore))) next(null);
        else if (++spent > GIVE_UP_AFTER) giveUpOnOre();
        else if (digging != null) dig(level);
        else if (isWithinReach(ore) && !isBlocked(level, ore)) digging = ore;
        else if (step != null) walkToStep();
        else if (golem.getNavigation().isDone()) tunnel(level);
    }

    private void findOre(ServerLevel level) {
        // a search looks at thousands of blocks, so not every tick
        if (golem.tickCount % 20 != 0) return;
        var found = BlockPos.findClosestMatch(golem.site(), RANGE, HEIGHT, pos -> !tooHard.contains(pos) && isWanted(level.getBlockState(pos)));
        if (found.isPresent()) {
            next(found.get().immutable());
            golem.getNavigation().moveTo(ore.getX() + 0.5, ore.getY(), ore.getZ() + 0.5, 1);
        } else if (golem.pack().isEmpty() || golem.store() == null) {
            golem.stopWork("no_more_ore");
        } else {
            goUnload();
        }
    }

    private boolean isWanted(BlockState state) {
        return golem.wanted().stream().anyMatch(ore -> state.is(ore.blocks)) && !state.is(ModTags.Blocks.INCORRECT_FOR_BRONZE_TOOL);
    }

    private boolean isWithinReach(BlockPos pos) {
        return golem.getEyePosition().distanceTo(Vec3.atCenterOf(pos)) <= REACH;
    }

    /** Something solid between the golem's eyes and the block, other than the block itself. */
    private boolean isBlocked(ServerLevel level, BlockPos pos) {
        var eyes = golem.getEyePosition();
        var ray = Vec3.atCenterOf(pos).subtract(eyes);
        for (double at = 0; at < 1; at += 0.1) {
            var seen = BlockPos.containing(eyes.add(ray.scale(at)));
            if (!seen.equals(pos) && isSolid(level, seen)) return true;
        }
        return false;
    }

    private static boolean isSolid(ServerLevel level, BlockPos pos) {
        return !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }

    // ---- digging

    private void dig(ServerLevel level) {
        var state = level.getBlockState(digging);
        golem.getLookControl().setLookAt(Vec3.atCenterOf(digging));
        golem.getNavigation().stop();
        if (dug % 8 == 0) {
            golem.swing(InteractionHand.MAIN_HAND);
            level.playSound(null, digging, state.getSoundType().getHitSound(), golem.getSoundSource(), 0.5F, 0.8F);
        }
        int needed = Math.max(1, (int) (state.getDestroySpeed(level, digging) * TICKS_PER_HARDNESS));
        level.destroyBlockProgress(golem.getId(), digging, dug * 10 / needed);
        if (++dug < needed) return;

        if (EventHooks.onEntityDestroyBlock(golem, digging, state)) {
            var tool = new ItemStack(ModTools.BRONZE_PICKAXE.get());
            for (var drop : Block.getDrops(state, level, digging, level.getBlockEntity(digging), golem, tool)) {
                var left = golem.pack().addItem(drop);
                if (!left.isEmpty()) golem.spawnAtLocation(level, left);
            }
            level.destroyBlock(digging, false, golem);
        } else {
            tooHard.add(ore);
        }
        level.destroyBlockProgress(golem.getId(), digging, -1);
        digging = null;
        dug = 0;
    }

    /** Clears one more step towards the ore: level, a stair up or a stair down. */
    private void tunnel(ServerLevel level) {
        var at = golem.blockPosition();
        int dx = ore.getX() - at.getX(), dy = ore.getY() - at.getY(), dz = ore.getZ() - at.getZ();
        // right above or below: keep going the way it faces
        var way = dx == 0 && dz == 0 ? golem.getDirection() : Direction.getApproximateNearest(dx, 0, dz);
        var ahead = at.relative(way);
        var toClear = new ArrayList<>(List.of(ahead.above(), ahead));
        var next = ahead;
        if (dy > 1) {
            next = ahead.above();
            toClear = new ArrayList<>(List.of(at.above(2), ahead.above(2), ahead.above()));
        } else if (dy < 0) {
            next = ahead.below();
            toClear.add(next);
        }
        for (var pos : toClear) {
            if (!isSolid(level, pos)) continue;
            if (!level.getBlockState(pos).is(ModTags.Blocks.GOLEM_CAN_DIG) || isNextToFluid(level, pos)) giveUpOnOre();
            else digging = pos;
            return;
        }
        if (!isSolid(level, next.below())) giveUpOnOre(); // a drop
        else {
            step = next;
            stepping = 0;
        }
    }

    private static boolean isNextToFluid(ServerLevel level, BlockPos pos) {
        for (Direction side : Direction.values()) {
            var fluid = level.getFluidState(pos.relative(side));
            if (fluid.is(FluidTags.LAVA) || fluid.is(FluidTags.WATER)) return true;
        }
        return false;
    }

    private void walkToStep() {
        golem.getMoveControl().setWantedPosition(step.getX() + 0.5, step.getY(), step.getZ() + 0.5, 1);
        // there, or not getting there: either way the next step is worked out from where it stands now
        if (golem.blockPosition().equals(step) && golem.onGround() || ++stepping > STEP_TICKS) step = null;
    }

    // ---- the chest

    private void goUnload() {
        next(null);
        unloading = true;
    }

    private void unload(ServerLevel level) {
        var store = golem.store();
        var chest = store == null ? null : HopperBlockEntity.getContainerAt(level, store);
        if (chest == null) {
            golem.stopWork("no_chest");
            return;
        }
        if (golem.distanceToSqr(Vec3.atCenterOf(store)) > REACH * REACH) {
            if (golem.getNavigation().isDone()) golem.getNavigation().moveTo(store.getX() + 0.5, store.getY(), store.getZ() + 0.5, 1);
            // lost on the way back: turn up beside the chest, as a wolf turns up beside its owner
            if (++spent > GIVE_UP_AFTER) appearBeside(level, store);
            return;
        }
        var pack = golem.pack();
        for (int slot = 0; slot < pack.getContainerSize(); slot++) pack.setItem(slot, HopperBlockEntity.addItem(pack, chest, pack.getItem(slot), null));
        unloading = false;
        next(null);
        if (!pack.isEmpty()) golem.stopWork("chest_full");
    }

    private void appearBeside(ServerLevel level, BlockPos store) {
        spent = 0;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            var spot = store.relative(side);
            if (isSolid(level, spot) || isSolid(level, spot.above()) || !isSolid(level, spot.below())) continue;
            golem.teleportTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
            return;
        }
        golem.stopWork("no_chest");
    }
}
