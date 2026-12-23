package com.imperium.aeternum.registry;

import com.imperium.aeternum.ImperiumMod;
import com.imperium.aeternum.block.AntiquitasPortalBlock;
import com.imperium.aeternum.block.ArenaAltarBlock;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.MapColor;
import net.minecraft.block.PillarBlock;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.sound.BlockSoundGroup;

import java.util.function.Function;

public final class ModBlocks {
    public static final Block TRAVERTINE = register("travertine", Block::new,
            AbstractBlock.Settings.create().mapColor(MapColor.PALE_YELLOW).strength(2.0f, 6.0f).requiresTool().sounds(BlockSoundGroup.STONE));
    public static final Block POLISHED_TRAVERTINE = register("polished_travertine", Block::new,
            AbstractBlock.Settings.create().mapColor(MapColor.PALE_YELLOW).strength(2.0f, 6.0f).requiresTool().sounds(BlockSoundGroup.STONE));
    public static final Block TRAVERTINE_BRICKS = register("travertine_bricks", Block::new,
            AbstractBlock.Settings.create().mapColor(MapColor.PALE_YELLOW).strength(2.2f, 6.5f).requiresTool().sounds(BlockSoundGroup.STONE));
    public static final Block ROMAN_PILLAR = register("roman_pillar", PillarBlock::new,
            AbstractBlock.Settings.create().mapColor(MapColor.PALE_YELLOW).strength(2.2f, 6.5f).requiresTool().sounds(BlockSoundGroup.STONE));
    public static final Block CARRARA_MARBLE = register("carrara_marble", Block::new,
            AbstractBlock.Settings.create().mapColor(MapColor.WHITE).strength(2.5f, 7.0f).requiresTool().sounds(BlockSoundGroup.STONE));
    public static final Block TERRACOTTA_TILES = register("terracotta_tiles", Block::new,
            AbstractBlock.Settings.create().mapColor(MapColor.ORANGE).strength(1.8f, 5.0f).requiresTool().sounds(BlockSoundGroup.STONE));
    public static final Block ROMAN_MOSAIC_EAGLE = register("roman_mosaic_eagle", Block::new,
            AbstractBlock.Settings.create().mapColor(MapColor.RED).strength(2.0f, 6.0f).requiresTool().sounds(BlockSoundGroup.STONE));
    public static final Block ROMAN_MOSAIC_WAVE = register("roman_mosaic_wave", Block::new,
            AbstractBlock.Settings.create().mapColor(MapColor.BLUE).strength(2.0f, 6.0f).requiresTool().sounds(BlockSoundGroup.STONE));
    public static final Block ROMAN_MOSAIC_SUN = register("roman_mosaic_sun", Block::new,
            AbstractBlock.Settings.create().mapColor(MapColor.GOLD).strength(2.0f, 6.0f).requiresTool().sounds(BlockSoundGroup.STONE));
    public static final Block OPUS_RETICULATUM = register("opus_reticulatum", Block::new,
            AbstractBlock.Settings.create().mapColor(MapColor.STONE_GRAY).strength(2.2f, 6.0f).requiresTool().sounds(BlockSoundGroup.STONE));
    public static final Block ARENA_SAND = register("arena_sand", Block::new,
            AbstractBlock.Settings.create().mapColor(MapColor.PALE_YELLOW).strength(0.6f).sounds(BlockSoundGroup.SAND));
    public static final Block ORICHALCUM_ORE = register("orichalcum_ore", Block::new,
            AbstractBlock.Settings.create().mapColor(MapColor.DEEPSLATE_GRAY).strength(4.0f, 8.0f).requiresTool().sounds(BlockSoundGroup.STONE));
    public static final Block ORICHALCUM_BLOCK = register("orichalcum_block", Block::new,
            AbstractBlock.Settings.create().mapColor(MapColor.GOLD).strength(5.0f, 10.0f).requiresTool().sounds(BlockSoundGroup.METAL));
    public static final Block ARENA_ALTAR = register("arena_altar", ArenaAltarBlock::new,
            AbstractBlock.Settings.create().mapColor(MapColor.GOLD).strength(4.5f, 1200.0f).luminance(s -> 10).sounds(BlockSoundGroup.STONE));
    public static final Block CULINA_PRESS = register("culina_press", Block::new,
            AbstractBlock.Settings.create().mapColor(MapColor.OAK_TAN).strength(2.5f, 6.0f).sounds(BlockSoundGroup.WOOD));
    public static final Block ROMAN_BRAZIER = register("roman_brazier", Block::new,
            AbstractBlock.Settings.create().mapColor(MapColor.GOLD).strength(3.0f, 6.0f).luminance(s -> 15).nonOpaque().sounds(BlockSoundGroup.METAL));
    public static final Block AMPHORA_BLOCK = register("amphora_block", Block::new,
            AbstractBlock.Settings.create().mapColor(MapColor.TERRACOTTA_ORANGE).strength(1.2f, 4.0f).nonOpaque().sounds(BlockSoundGroup.DECORATED_POT));
    public static final Block ANTIQUITAS_PORTAL = register("antiquitas_portal", AntiquitasPortalBlock::new,
            AbstractBlock.Settings.create().mapColor(MapColor.GOLD).noCollision().nonOpaque().strength(-1.0f, 3600000.0f).luminance(s -> 14).sounds(BlockSoundGroup.GLASS));

    private static Block register(String name, Function<AbstractBlock.Settings, Block> factory, AbstractBlock.Settings settings) {
        RegistryKey<Block> blockKey = RegistryKey.of(RegistryKeys.BLOCK, ImperiumMod.id(name));
        Block block = factory.apply(settings.registryKey(blockKey));
        Registry.register(Registries.BLOCK, blockKey, block);

        RegistryKey<Item> itemKey = RegistryKey.of(RegistryKeys.ITEM, ImperiumMod.id(name));
        Registry.register(Registries.ITEM, itemKey, new BlockItem(block, new Item.Settings().registryKey(itemKey).useBlockPrefixedTranslationKey()));
        return block;
    }

    public static void initialize() {
        ImperiumMod.LOGGER.info("Registered 18 IMPERIUM: AETERNUM blocks.");
    }
}
