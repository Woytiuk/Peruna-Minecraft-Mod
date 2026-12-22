package com.peruna.perunamod.realm;

import com.mojang.serialization.MapCodec;
import com.peruna.perunamod.godarmour.GodArmour;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;

/** The carved face. Right-click it in a god's full armour to enter the Divine Realm; anyone can use one there to go home. */
public class CarvedOakBlock extends HorizontalDirectionalBlock {
    private static final MapCodec<CarvedOakBlock> CODEC = simpleCodec(CarvedOakBlock::new);

    public CarvedOakBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level instanceof ServerLevel here)) return InteractionResult.SUCCESS;
        boolean goingHome = here.dimension() == SacredOak.DIVINE_REALM;
        // going home is never blocked, so losing the armour can't trap anyone in the realm
        if (!goingHome && !GodArmour.wearsFullSet(player)) {
            player.displayClientMessage(Component.translatable("block.peruna.carved_sacred_oak.refuses"), true);
            return InteractionResult.SUCCESS;
        }
        ServerLevel there = here.getServer().getLevel(goingHome ? Level.OVERWORLD : SacredOak.DIVINE_REALM);
        if (there == null) return InteractionResult.FAIL;

        BlockPos feet = player.blockPosition();
        there.getChunk(feet); // load it first: the height of an unloaded chunk reads as the bottom of the world
        int ground = there.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, feet.getX(), feet.getZ());
        player.teleportTo(there, feet.getX() + 0.5, ground, feet.getZ() + 0.5, Set.of(), player.getYRot(), player.getXRot(), true);
        return InteractionResult.SUCCESS;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    protected MapCodec<CarvedOakBlock> codec() {
        return CODEC;
    }
}
