package com.peruna.perunamod.altar;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Dedicated to one god when placed. Right-click with enough raw meat for that god's blessing. Break and place it again to change god. */
public class AltarBlock extends Block {
    private static final VoxelShape SHAPE = Shapes.or(Block.box(1, 0, 1, 15, 3, 15), Block.box(3, 3, 3, 13, 11, 13), Block.box(0, 11, 0, 16, 16, 16));

    static final EnumProperty<God> GOD = EnumProperty.create("god", God.class);

    /** Raw meat any god accepts, and how much of it. The lang file's "wants" line spells this out. */
    private static final Map<Item, Integer> SACRIFICES = Map.of(Items.BEEF, 3, Items.PORKCHOP, 3, Items.CHICKEN, 6);

    public AltarBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(GOD, God.NONE));
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (placer instanceof ServerPlayer player) AltarMenu.open(player, level, pos);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        God god = state.getValue(GOD);
        Integer cost = SACRIFICES.get(stack.getItem());
        if (god == God.NONE || cost == null) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;

        String reply;
        if (stack.getCount() < cost) {
            reply = "wants";
        } else if (!god.blessing.give(server, pos, player)) {
            reply = "refused";
        } else {
            reply = "accepted";
            stack.consume(cost, player);
            server.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 30, 0.2, 0.1, 0.2, 0.03);
            server.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1, 1);
        }
        tell(player, reply, god);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        God god = state.getValue(GOD);
        // a dedicated altar only answers an empty hand, so blocks can still be placed against it
        if (god != God.NONE && !player.getMainHandItem().isEmpty()) return InteractionResult.PASS;
        if (!level.isClientSide()) {
            if (god == God.NONE) AltarMenu.open(player, level, pos);
            else tell(player, "wants", god);
        }
        return InteractionResult.SUCCESS;
    }

    private static void tell(Player player, String reply, God god) {
        player.displayClientMessage(Component.translatable("block.peruna.altar." + reply, god.displayName()), true);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(GOD);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}
