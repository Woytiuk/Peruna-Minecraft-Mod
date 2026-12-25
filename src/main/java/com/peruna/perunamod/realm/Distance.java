package com.peruna.perunamod.realm;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/** How far a column is from the point (x, z). World generation JSON has no way to ask this, and the far islands start at a set distance from the realm's middle. */
record Distance(double x, double z) implements DensityFunction.SimpleFunction {
    static final MapCodec<Distance> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.DOUBLE.fieldOf("x").forGetter(Distance::x),
            Codec.DOUBLE.fieldOf("z").forGetter(Distance::z)
    ).apply(instance, Distance::new));
    private static final KeyDispatchDataCodec<Distance> KEY_CODEC = KeyDispatchDataCodec.of(CODEC);

    @Override
    public double compute(FunctionContext context) {
        return Math.hypot(context.blockX() - x, context.blockZ() - z);
    }

    @Override
    public double minValue() {
        return 0;
    }

    @Override
    public double maxValue() {
        return 1.0E8; // further than the world border
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return KEY_CODEC;
    }
}
