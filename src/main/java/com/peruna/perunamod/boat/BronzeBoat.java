package com.peruna.perunamod.boat;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Rows like any boat. Burning fuel makes it twice as fast, and lets it sail by itself: press jump to start and stop.
 * The autopilot holds its course, or steers for the place a compass in the driver's hand points to.
 */
public class BronzeBoat extends Boat {
    /** What a row adds each tick, so the engine doubles it. */
    static final double PUSH = 0.04;
    private static final float TURN_PER_TICK = 2;
    private static final int ARRIVED = 8;
    static final int MAX_FUEL = 20 * 60 * 20; // about one lava bucket

    private static final EntityDataAccessor<Integer> FUEL = SynchedEntityData.defineId(BronzeBoat.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> AUTOPILOT = SynchedEntityData.defineId(BronzeBoat.class, EntityDataSerializers.BOOLEAN);

    private boolean jumpWasDown;

    public BronzeBoat(EntityType<? extends Boat> type, Level level) {
        super(type, level, BronzeBoats.BRONZE_BOAT_ITEM);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(FUEL, 0);
        builder.define(AUTOPILOT, false);
    }

    int fuel() {
        return entityData.get(FUEL);
    }

    boolean autopilot() {
        return entityData.get(AUTOPILOT);
    }

    // ---- fuel

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        int burnTime = stack.getBurnTime(null, level().fuelValues());
        if (burnTime <= 0) return super.interact(player, hand);
        if (level().isClientSide()) return InteractionResult.SUCCESS;
        // a tank with any room takes the whole item, so a lava bucket is never refused for being a little too big
        if (fuel() < MAX_FUEL) {
            entityData.set(FUEL, fuel() + burnTime);
            var emptied = stack.getCraftingRemainder();
            stack.consume(1, player);
            if (!emptied.isEmpty() && !player.hasInfiniteMaterials()) player.getInventory().placeItemBackInInventory(emptied);
            playSound(SoundEvents.FURNACE_FIRE_CRACKLE, 1, 1);
        }
        player.displayClientMessage(Component.translatable("entity.peruna.bronze_boat.fuel", fuel() / 20 / 60, String.format("%02d", fuel() / 20 % 60)), true);
        return InteractionResult.SUCCESS_SERVER;
    }

    // ---- moving

    @Override
    public void tick() {
        var driver = getControllingPassenger();
        if (level() instanceof ServerLevel server) runEngine(server, driver);
        // the client of whoever is driving moves the boat, as with any boat
        else if (isLocalInstanceAuthoritative() && driver != null && fuel() > 0 && isInWater()) {
            // both oars move when rowing forward
            if (autopilot() || getPaddleState(PADDLE_LEFT) && getPaddleState(PADDLE_RIGHT)) push(autopilot() && !getPaddleState(PADDLE_LEFT) ? 2 * PUSH : PUSH);
            if (autopilot()) steer(destination(driver));
        }
        super.tick();
    }

    private void runEngine(ServerLevel server, @Nullable LivingEntity driver) {
        if (!(driver instanceof ServerPlayer player)) {
            setAutopilot(null, false);
            return;
        }
        var keys = player.getLastClientInput();
        if (keys.jump() && !jumpWasDown) setAutopilot(player, !autopilot());
        jumpWasDown = keys.jump();
        if (!autopilot() && !keys.forward()) return;

        if (fuel() == 0) {
            setAutopilot(player, false);
            return;
        }
        entityData.set(FUEL, fuel() - 1);
        var destination = destination(player);
        if (autopilot() && destination != null && destination.distToCenterSqr(getX(), destination.getY(), getZ()) < ARRIVED * ARRIVED) setAutopilot(player, false);
        if (tickCount % 5 == 0) {
            var stern = position().subtract(heading().scale(1.2));
            server.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, stern.x, getY() + 0.7, stern.z, 1, 0.05, 0.05, 0.05, 0.01);
        }
    }

    void setAutopilot(@Nullable Player player, boolean on) {
        if (on == autopilot()) return;
        if (on && fuel() == 0) {
            player.displayClientMessage(Component.translatable("entity.peruna.bronze_boat.no_fuel"), true);
            return;
        }
        entityData.set(AUTOPILOT, on);
        if (player != null) player.displayClientMessage(Component.translatable("entity.peruna.bronze_boat.autopilot_" + (on ? "on" : "off")), true);
    }

    void push(double amount) {
        setDeltaMovement(getDeltaMovement().add(heading().scale(amount)));
    }

    private Vec3 heading() {
        return Vec3.directionFromRotation(0, getYRot());
    }

    void steer(@Nullable BlockPos destination) {
        if (destination == null) return;
        float course = (float) (Mth.atan2(destination.getZ() + 0.5 - getZ(), destination.getX() + 0.5 - getX()) * Mth.RAD_TO_DEG) - 90;
        setYRot(getYRot() + Mth.clamp(Mth.wrapDegrees(course - getYRot()), -TURN_PER_TICK, TURN_PER_TICK));
    }

    /** Where a lodestone or Celestial Bronze Compass in either hand points, if that is in this dimension. */
    @Nullable
    private BlockPos destination(LivingEntity driver) {
        for (InteractionHand hand : InteractionHand.values()) {
            var tracker = driver.getItemInHand(hand).get(DataComponents.LODESTONE_TRACKER);
            if (tracker != null && tracker.target().isPresent() && tracker.target().get().dimension() == level().dimension()) return tracker.target().get().pos();
        }
        return null;
    }

    // ---- saving

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("fuel", fuel());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        entityData.set(FUEL, input.getIntOr("fuel", 0));
    }
}
