package com.peruna.perunamod.magic;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

/** The pattern cut into a gem decides where its magic goes. */
public enum Carving implements StringRepresentable {
    /** A blast at whatever you look at. */
    BOLT,
    /** A burst all around you. */
    RING,
    /** Helps you instead of hurting others. */
    WARD;

    static final Codec<Carving> CODEC = StringRepresentable.fromEnum(Carving::values);
    static final StreamCodec<ByteBuf, Carving> STREAM_CODEC = ByteBufCodecs.idMapper(id -> values()[id], Carving::ordinal);

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    Component displayName() {
        return Component.translatable("carving.peruna." + getSerializedName());
    }

    Component about() {
        return Component.translatable("carving.peruna." + getSerializedName() + ".about");
    }
}
