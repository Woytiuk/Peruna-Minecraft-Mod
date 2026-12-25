package com.peruna.perunamod.hero;

import com.mojang.serialization.Codec;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** The heroes you can meet. A new one is an entry here, a texture, a name in the lang file, and quests in data/peruna/peruna/quest. */
public enum Hero implements StringRepresentable {
    HERACLES("heracles", Items.MACE),
    ILYA("ilya", Items.IRON_SWORD),
    ODYSSEUS("odysseus", Items.BOW),
    CU_CHULAINN("cu_chulainn", Items.TRIDENT);

    public static final Codec<Hero> CODEC = StringRepresentable.fromEnum(Hero::values);

    private final String name;
    final Item weapon;

    Hero(String name, Item weapon) {
        this.name = name;
        this.weapon = weapon;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    Component displayName() {
        return Component.translatable("hero.peruna." + name);
    }
}
