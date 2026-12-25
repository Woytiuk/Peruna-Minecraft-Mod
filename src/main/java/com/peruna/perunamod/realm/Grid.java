package com.peruna.perunamod.realm;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.nio.ByteBuffer;
import java.util.Base64;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * A map of numbers, one for every 4 blocks, centred on x=0 z=0. It holds the realm's land, which tools/realm works out:
 * rivers, roads and coasts can't be written as world generation JSON, and vanilla's noise would change them with the seed.
 * World generation only asks for a height every 4 blocks and fills in between, so nothing is lost.
 */
final class Grid implements DensityFunction.SimpleFunction {
    static final MapCodec<Grid> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.DOUBLE.fieldOf("scale").forGetter(grid -> grid.scale),
            Codec.DOUBLE.fieldOf("outside").forGetter(grid -> grid.outside),
            Codec.STRING.fieldOf("values").forGetter(grid -> grid.encoded)
    ).apply(instance, Grid::new));
    private static final KeyDispatchDataCodec<Grid> KEY_CODEC = KeyDispatchDataCodec.of(CODEC);

    private final double scale;
    private final double outside;
    private final String encoded;
    private final short[] values;
    private final int size;

    private Grid(double scale, double outside, String encoded) {
        this.scale = scale;
        this.outside = outside;
        this.encoded = encoded;
        byte[] bytes = Base64.getDecoder().decode(encoded);
        values = new short[bytes.length / 2];
        ByteBuffer.wrap(bytes).asShortBuffer().get(values);
        size = (int) Math.sqrt(values.length);
    }

    @Override
    public double compute(FunctionContext context) {
        int x = (context.blockX() >> 2) + size / 2;
        int z = (context.blockZ() >> 2) + size / 2;
        return x < 0 || z < 0 || x >= size || z >= size ? outside : values[x * size + z] * scale;
    }

    @Override
    public double minValue() {
        return Math.min(outside, Short.MIN_VALUE * scale);
    }

    @Override
    public double maxValue() {
        return Math.max(outside, Short.MAX_VALUE * scale);
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return KEY_CODEC;
    }
}
