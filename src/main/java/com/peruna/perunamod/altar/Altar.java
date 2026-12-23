package com.peruna.perunamod.altar;

import com.peruna.perunamod.Peruna;
import com.peruna.perunamod.util.ModTags;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The altar, and what each god gives for a sacrifice. A new god is one entry in GODS, a tag file and a name in the lang file. */
public final class Altar {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Peruna.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Peruna.MODID);

    public static final DeferredBlock<AltarBlock> ALTAR = BLOCKS.registerBlock("altar", AltarBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.POLISHED_DIORITE).noOcclusion());

    /** Returns false if there was nothing to do, so the sacrifice is not wasted. */
    @FunctionalInterface
    interface Blessing {
        boolean give(ServerLevel level, BlockPos altar, Player player);
    }

    record God(String name, TagKey<Item> sacrifices, Blessing blessing) {
        Component displayName() {
            return Component.translatable("god.peruna." + name);
        }
    }

    private static final int CROP_RADIUS = 8;
    private static final int CROP_HEIGHT = 2;
    private static final int LUCK_TICKS = 5 * 60 * 20;

    private static final List<God> GODS = List.of(
            new God("ceres", ModTags.Items.SACRIFICE_CERES, (level, altar, player) -> growCrops(level, altar)),
            // Luck III does for fishing what a Luck of the Sea III rod does, and adds to the rod's own
            new God("poseidon", ModTags.Items.SACRIFICE_POSEIDON,
                    (level, altar, player) -> player.addEffect(new MobEffectInstance(MobEffects.LUCK, LUCK_TICKS, 2))));

    static Optional<God> acceptedBy(ItemStack sacrifice) {
        return GODS.stream().filter(god -> sacrifice.is(god.sacrifices())).findFirst();
    }

    private static boolean growCrops(ServerLevel level, BlockPos altar) {
        boolean grew = false;
        for (BlockPos pos : BlockPos.betweenClosed(altar.offset(-CROP_RADIUS, -CROP_HEIGHT, -CROP_RADIUS),
                altar.offset(CROP_RADIUS, CROP_HEIGHT, CROP_RADIUS))) {
            // Bone meal until it stops working, so every crop follows its own rules. Some doses do nothing, hence the spare tries.
            for (int dose = 0; dose < 20; dose++) {
                var state = level.getBlockState(pos);
                if (!state.is(BlockTags.CROPS) || !(state.getBlock() instanceof BonemealableBlock crop)
                        || !crop.isValidBonemealTarget(level, pos, state)) break;
                crop.performBonemeal(level, level.getRandom(), pos.immutable(), state);
                if (dose == 0) level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 3, 0.3, 0.3, 0.3, 0);
                grew = true;
            }
        }
        return grew;
    }

    public static void register(IEventBus modEventBus) {
        ITEMS.registerSimpleBlockItem(ALTAR);
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        AltarTests.register(modEventBus);
    }

    private Altar() {}
}
