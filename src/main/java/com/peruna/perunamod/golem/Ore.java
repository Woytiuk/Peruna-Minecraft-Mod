package com.peruna.perunamod.golem;

import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.Tags;

/** What a golem can be told to mine: one button in its menu each. The tags take in deepslate ores and other mods' ores. */
enum Ore {
    COAL(Items.COAL, BlockTags.COAL_ORES),
    COPPER(Items.RAW_COPPER, BlockTags.COPPER_ORES),
    IRON(Items.RAW_IRON, BlockTags.IRON_ORES),
    GOLD(Items.RAW_GOLD, BlockTags.GOLD_ORES),
    REDSTONE(Items.REDSTONE, BlockTags.REDSTONE_ORES),
    LAPIS(Items.LAPIS_LAZULI, BlockTags.LAPIS_ORES),
    DIAMOND(Items.DIAMOND, BlockTags.DIAMOND_ORES),
    EMERALD(Items.EMERALD, BlockTags.EMERALD_ORES),
    QUARTZ(Items.QUARTZ, Tags.Blocks.ORES_QUARTZ);

    final Item icon;
    final TagKey<Block> blocks;

    Ore(Item icon, TagKey<Block> blocks) {
        this.icon = icon;
        this.blocks = blocks;
    }
}
