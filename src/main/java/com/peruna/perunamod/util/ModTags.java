package com.peruna.perunamod.util;

import com.peruna.perunamod.Peruna;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

public class ModTags {
    public static class Blocks{
        public static final TagKey<Block> INCORRECT_FOR_BRONZE_TOOL = createTag("incorrect_for_bronze_tool");
        public static final TagKey<Block> INCORRECT_FOR_CELESTIAL_BRONZE_TOOL = createTag("incorrect_for_celestial_bronze_tool");
        // what a bronze golem may tunnel through
        public static final TagKey<Block> GOLEM_CAN_DIG = createTag("golem_can_dig");

        private static TagKey<Block> createTag(String name){
            return BlockTags.create(ResourceLocation.fromNamespaceAndPath(Peruna.MODID, name));
        }
    }

    public static class Items{
        public static final TagKey<Item> BRONZE_INGOTS = commonTag("ingots/bronze");
        public static final TagKey<Item> CELESTIAL_BRONZE_INGOTS = commonTag("ingots/celestial_bronze");
        // what a Casting Pot accepts as iron and copper
        public static final TagKey<Item> CASTING_POT_IRON = modTag("casting_pot/iron");
        public static final TagKey<Item> CASTING_POT_COPPER = modTag("casting_pot/copper");
        public static final TagKey<Item> POSEIDON_ARMOUR = modTag("god_armour/poseidon");
        public static final TagKey<Item> SVAROG_ARMOUR = modTag("god_armour/svarog");
        public static final TagKey<Item> PERUN_ARMOUR = modTag("god_armour/perun");
        public static final TagKey<Item> RA_ARMOUR = modTag("god_armour/ra");
        public static final TagKey<Item> KHONSU_ARMOUR = modTag("god_armour/khonsu");
        public static final TagKey<Item> LOKI_ARMOUR = modTag("god_armour/loki");

        // "c" is the shared namespace other mods use for common tags
        private static TagKey<Item> commonTag(String name){
            return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", name));
        }

        private static TagKey<Item> modTag(String name){
            return ItemTags.create(ResourceLocation.fromNamespaceAndPath(Peruna.MODID, name));
        }
    }
}
