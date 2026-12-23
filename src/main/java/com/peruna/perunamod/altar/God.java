package com.peruna.perunamod.altar;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BonemealableBlock;

/**
 * The gods an altar can be dedicated to, and what each gives for a sacrifice.
 * A new god is one entry here, a model and blockstate line for its altar, and a name and blessing in the lang file.
 */
public enum God implements StringRepresentable {
    /** Not dedicated yet. */
    NONE("none", Items.AIR, (level, altar, player) -> false),
    CERES("ceres", Items.WHEAT, (level, altar, player) -> growCrops(level, altar)),
    // Luck III does for fishing what a Luck of the Sea III rod does, and adds to the rod's own
    POSEIDON("poseidon", Items.NAUTILUS_SHELL, (level, altar, player) -> player.addEffect(new MobEffectInstance(MobEffects.LUCK, minutes(5), 2))),
    PERUN("perun", Items.LIGHTNING_ROD, (level, altar, player) -> turnWeather(level)),
    SVAROG("svarog", Items.ANVIL, (level, altar, player) -> repairWorn(player)),
    MARS("mars", Items.SHIELD, (level, altar, player) -> player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, minutes(3), 1)));

    /** Returns false if there was nothing to do, so the sacrifice is not wasted. */
    @FunctionalInterface
    interface Blessing {
        boolean give(ServerLevel level, BlockPos altar, Player player);
    }

    private static final int CROP_RADIUS = 8;
    private static final int CROP_HEIGHT = 2;

    private final String name;
    private final Item icon;
    final Blessing blessing;

    God(String name, Item icon, Blessing blessing) {
        this.name = name;
        this.icon = icon;
        this.blessing = blessing;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    Component displayName() {
        return Component.translatable("god.peruna." + name);
    }

    Component blessingText() {
        return Component.translatable("god.peruna." + name + ".blessing");
    }

    ItemStack icon() {
        return new ItemStack(icon);
    }

    private static int minutes(int minutes) {
        return minutes * 60 * 20;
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

    /** Starts a thunderstorm, or ends one. Every dimension shares the Overworld's weather and only it can change it. */
    private static boolean turnWeather(ServerLevel level) {
        var overworld = level.getServer().overworld();
        boolean storm = !overworld.getLevelData().isThundering();
        overworld.setWeatherParameters(storm ? 0 : minutes(10), storm ? minutes(10) : 0, storm, storm);
        return true;
    }

    /** A quarter of each worn piece's durability. A full repair for three beef would make Mending pointless. */
    private static boolean repairWorn(Player player) {
        boolean repaired = false;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            var gear = player.getItemBySlot(slot);
            if (!slot.isArmor() || !gear.isDamaged()) continue;
            gear.setDamageValue(gear.getDamageValue() - Math.max(1, gear.getMaxDamage() / 4));
            repaired = true;
        }
        return repaired;
    }
}
