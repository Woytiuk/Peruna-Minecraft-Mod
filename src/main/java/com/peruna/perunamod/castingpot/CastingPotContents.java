package com.peruna.perunamod.castingpot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;

/** How much iron and copper a Casting Pot holds. Stored on the item as the peruna:pot_contents component. */
public record CastingPotContents(int iron, int copper) {
    public static final int MAX = 64;
    public static final CastingPotContents EMPTY = new CastingPotContents(0, 0);

    public static final Codec<CastingPotContents> CODEC = RecordCodecBuilder.create(i -> i.group(
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("iron").forGetter(CastingPotContents::iron),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("copper").forGetter(CastingPotContents::copper)
    ).apply(i, CastingPotContents::new));

    public static final StreamCodec<ByteBuf, CastingPotContents> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, CastingPotContents::iron,
            ByteBufCodecs.VAR_INT, CastingPotContents::copper,
            CastingPotContents::new);

    public boolean canCast() {
        return iron > 0 && copper > 0;
    }

    public boolean isEmpty() {
        return iron == 0 && copper == 0;
    }

    public CastingPotContents afterCast() {
        return new CastingPotContents(iron - 1, copper - 1);
    }
}
