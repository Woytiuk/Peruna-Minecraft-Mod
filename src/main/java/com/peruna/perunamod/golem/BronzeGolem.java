package com.peruna.perunamod.golem;

import com.mojang.serialization.Codec;
import com.peruna.perunamod.util.ModTags;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

/**
 * A mining helper. Its owner's right-click opens its orders: follow, stay, or mine the chosen ores around the spot where the order was given,
 * carrying them to a chest. It is a tamed animal to the game, which is where owning, following and teleporting along come from.
 */
public class BronzeGolem extends TamableAnimal {
    enum Order implements StringRepresentable {
        FOLLOW, STAY, MINE;

        static final Codec<Order> CODEC = StringRepresentable.fromEnum(Order::values);

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    private static final int HEAL_PER_INGOT = 10;

    private final SimpleContainer pack = new SimpleContainer(27) {
        @Override
        public boolean stillValid(Player player) {
            return isAlive() && player.distanceToSqr(BronzeGolem.this) < 64;
        }
    };
    private Order order = Order.FOLLOW;
    private Set<Ore> wanted = EnumSet.noneOf(Ore.class);
    /** Where the order to mine was given: the middle of the area it works in. */
    @Nullable private BlockPos site;
    @Nullable private BlockPos store;

    public BronzeGolem(EntityType<? extends BronzeGolem> type, Level level) {
        super(type, level);
    }

    static AttributeSupplier.Builder attributes() {
        return createAnimalAttributes().add(Attributes.MAX_HEALTH, 30).add(Attributes.ARMOR, 8).add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.5).add(Attributes.STEP_HEIGHT, 1.1);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new MiningGoal(this));
        goalSelector.addGoal(2, new FollowOwnerGoal(this, 1.2, 6, 2) {
            @Override
            public boolean canUse() {
                return order == Order.FOLLOW && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return order == Order.FOLLOW && super.canContinueToUse();
            }
        });
        goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 6));
    }

    // ---- orders

    Order order() {
        return order;
    }

    Set<Ore> wanted() {
        return wanted;
    }

    SimpleContainer pack() {
        return pack;
    }

    BlockPos site() {
        return site == null ? blockPosition() : site;
    }

    @Nullable
    BlockPos store() {
        return store;
    }

    void setStore(@Nullable BlockPos chest) {
        store = chest;
    }

    void give(Order order) {
        this.order = order;
        site = order == Order.MINE ? blockPosition() : null;
        getNavigation().stop();
    }

    void toggle(Ore ore) {
        if (!wanted.remove(ore)) wanted.add(ore);
    }

    boolean isPackFull() {
        return pack.getItems().stream().noneMatch(ItemStack::isEmpty);
    }

    /** Stops work and says why, so nobody waits for a golem that has nothing left to do. */
    void stopWork(String reason) {
        give(Order.STAY);
        if (getOwner() instanceof Player owner) owner.displayClientMessage(Component.translatable("entity.peruna.bronze_golem." + reason, getDisplayName()), false);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (stack.is(ModTags.Items.BRONZE_INGOTS) && getHealth() < getMaxHealth()) {
            if (!level().isClientSide()) {
                heal(HEAL_PER_INGOT);
                stack.consume(1, player);
                playSound(SoundEvents.IRON_GOLEM_REPAIR, 1, 1.4F);
            }
            return InteractionResult.SUCCESS;
        }
        if (level().isClientSide()) return InteractionResult.SUCCESS;
        if (isOwnedBy(player)) GolemMenu.open(player, this);
        else player.displayClientMessage(Component.translatable("entity.peruna.bronze_golem.not_yours"), true);
        return InteractionResult.SUCCESS_SERVER;
    }

    // ---- not much of an animal

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        return null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.IRON_GOLEM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.IRON_GOLEM_DEATH;
    }

    @Override
    protected void dropEquipment(ServerLevel level) {
        super.dropEquipment(level);
        Containers.dropContents(level, this, pack);
    }

    // ---- saving

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        pack.storeAsItemList(output.list("pack", ItemStack.CODEC));
        output.store("order", Order.CODEC, order);
        output.store("wanted", Codec.STRING.listOf(), wanted.stream().map(Ore::name).toList());
        output.storeNullable("site", BlockPos.CODEC, site);
        output.storeNullable("store", BlockPos.CODEC, store);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        pack.fromItemList(input.listOrEmpty("pack", ItemStack.CODEC));
        order = input.read("order", Order.CODEC).orElse(Order.FOLLOW);
        List<String> names = input.read("wanted", Codec.STRING.listOf()).orElse(List.of());
        wanted = EnumSet.noneOf(Ore.class);
        for (Ore ore : Ore.values()) if (names.contains(ore.name())) wanted.add(ore);
        site = input.read("site", BlockPos.CODEC).orElse(null);
        store = input.read("store", BlockPos.CODEC).orElse(null);
    }
}
