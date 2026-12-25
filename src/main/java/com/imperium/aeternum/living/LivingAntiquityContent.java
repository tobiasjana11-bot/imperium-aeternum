package com.imperium.aeternum.living;

import com.imperium.aeternum.ImperiumMod;
import com.imperium.aeternum.registry.ModBlocks;
import com.imperium.aeternum.registry.ModItems;
import com.imperium.aeternum.talent.TalentManager;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.MapColor;
import net.minecraft.block.SlabBlock;
import net.minecraft.block.StairsBlock;
import net.minecraft.block.WallBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.function.Function;

/**
 * VESTA — Living Antiquity Content Registry & Interactive Roman Culture Systems (v2.0.0):
 * 1. Vineyard Trellises (GrapevineTrellisBlock) & Mediterranean Olive Groves (OliveLeavesBlock)
 * 2. CulinaPress Wine/Olive/Garum Pressing & Seamless Amphora -> VintageAmphora Conversion
 * 3. Vintage Amphora Cellar Aging (Terroir & Annorum Antiquum DataComponents + Bonus Gloria)
 * 4. Waterloggable Roman Aqueduct Irrigation (+50% Crop/Vineyard Growth in 8-Block Radius)
 * 5. Hypocaustum Thermal Baths ("Mens Sana in Corpore Sano" — 20 min Absorption II + Haste I + Regen I)
 * 6. Complete 9-Block Roman Builder Set (Travertine, Travertine Bricks & Carrara Marble Stairs/Slabs/Walls)
 */
public final class LivingAntiquityContent {

    /** Public StairsBlock wrapper to avoid protected StairsBlock constructor visibility issues. */
    public static class RomanStairsBlock extends StairsBlock {
        public RomanStairsBlock(BlockState baseBlockState, Settings settings) {
            super(baseBlockState, settings);
        }
    }

    // --- Living Antiquity Functional Blocks ---
    public static final Block GRAPEVINE_TRELLIS = registerBlock("grapevine_trellis", GrapevineTrellisBlock::new,
            AbstractBlock.Settings.create()
                    .mapColor(MapColor.DARK_GREEN)
                    .strength(1.5f, 3.0f)
                    .ticksRandomly()
                    .nonOpaque()
                    .sounds(BlockSoundGroup.WOOD));

    public static final Block OLIVE_LEAVES = registerBlock("olive_leaves", OliveLeavesBlock::new,
            AbstractBlock.Settings.create()
                    .mapColor(MapColor.PALE_GREEN)
                    .strength(0.3f)
                    .ticksRandomly()
                    .nonOpaque()
                    .sounds(BlockSoundGroup.GRASS));

    public static final Block VINTAGE_AMPHORA = registerBlock("vintage_amphora", VintageAmphoraBlock::new,
            AbstractBlock.Settings.create()
                    .mapColor(MapColor.TERRACOTTA_ORANGE)
                    .strength(1.5f, 5.0f)
                    .nonOpaque()
                    .sounds(BlockSoundGroup.DECORATED_POT));

    public static final Block AQUEDUCT_CHANNEL = registerBlock("aqueduct_channel", AqueductChannelBlock::new,
            AbstractBlock.Settings.create()
                    .mapColor(MapColor.PALE_YELLOW)
                    .strength(2.2f, 6.5f)
                    .requiresTool()
                    .ticksRandomly()
                    .nonOpaque()
                    .sounds(BlockSoundGroup.STONE));

    public static final Block HYPOCAUST_BLOCK = registerBlock("hypocaust_block", HypocaustBlock::new,
            AbstractBlock.Settings.create()
                    .mapColor(MapColor.ORANGE)
                    .strength(2.2f, 6.5f)
                    .requiresTool()
                    .ticksRandomly()
                    .luminance(state -> state.get(HypocaustBlock.HEATED) ? 9 : 0)
                    .sounds(BlockSoundGroup.STONE));

    // --- Roman Master Builder Set (9 Stairs, Slabs & Walls) ---
    public static final Block TRAVERTINE_STAIRS = registerBlock("travertine_stairs",
            s -> new RomanStairsBlock(ModBlocks.TRAVERTINE.getDefaultState(), s),
            AbstractBlock.Settings.create().mapColor(MapColor.PALE_YELLOW).strength(2.0f, 6.0f).requiresTool().sounds(BlockSoundGroup.STONE));

    public static final Block TRAVERTINE_SLAB = registerBlock("travertine_slab", SlabBlock::new,
            AbstractBlock.Settings.create().mapColor(MapColor.PALE_YELLOW).strength(2.0f, 6.0f).requiresTool().sounds(BlockSoundGroup.STONE));

    public static final Block TRAVERTINE_WALL = registerBlock("travertine_wall", WallBlock::new,
            AbstractBlock.Settings.create().mapColor(MapColor.PALE_YELLOW).strength(2.0f, 6.0f).requiresTool().sounds(BlockSoundGroup.STONE));

    public static final Block TRAVERTINE_BRICKS_STAIRS = registerBlock("travertine_bricks_stairs",
            s -> new RomanStairsBlock(ModBlocks.TRAVERTINE_BRICKS.getDefaultState(), s),
            AbstractBlock.Settings.create().mapColor(MapColor.PALE_YELLOW).strength(2.2f, 6.5f).requiresTool().sounds(BlockSoundGroup.STONE));

    public static final Block TRAVERTINE_BRICKS_SLAB = registerBlock("travertine_bricks_slab", SlabBlock::new,
            AbstractBlock.Settings.create().mapColor(MapColor.PALE_YELLOW).strength(2.2f, 6.5f).requiresTool().sounds(BlockSoundGroup.STONE));

    public static final Block TRAVERTINE_BRICKS_WALL = registerBlock("travertine_bricks_wall", WallBlock::new,
            AbstractBlock.Settings.create().mapColor(MapColor.PALE_YELLOW).strength(2.2f, 6.5f).requiresTool().sounds(BlockSoundGroup.STONE));

    public static final Block CARRARA_MARBLE_STAIRS = registerBlock("carrara_marble_stairs",
            s -> new RomanStairsBlock(ModBlocks.CARRARA_MARBLE.getDefaultState(), s),
            AbstractBlock.Settings.create().mapColor(MapColor.WHITE).strength(2.5f, 7.0f).requiresTool().sounds(BlockSoundGroup.STONE));

    public static final Block CARRARA_MARBLE_SLAB = registerBlock("carrara_marble_slab", SlabBlock::new,
            AbstractBlock.Settings.create().mapColor(MapColor.WHITE).strength(2.5f, 7.0f).requiresTool().sounds(BlockSoundGroup.STONE));

    public static final Block CARRARA_MARBLE_WALL = registerBlock("carrara_marble_wall", WallBlock::new,
            AbstractBlock.Settings.create().mapColor(MapColor.WHITE).strength(2.5f, 7.0f).requiresTool().sounds(BlockSoundGroup.STONE));

    // --- BlockEntityTypes ---
    public static final BlockEntityType<VintageAmphoraBlockEntity> VINTAGE_AMPHORA_ENTITY =
            Registry.register(
                    Registries.BLOCK_ENTITY_TYPE,
                    ImperiumMod.id("vintage_amphora"),
                    FabricBlockEntityTypeBuilder.create(VintageAmphoraBlockEntity::new, VINTAGE_AMPHORA).build()
            );

    private static boolean initialized = false;

    private LivingAntiquityContent() {
    }

    private static Block registerBlock(String name, Function<AbstractBlock.Settings, Block> factory, AbstractBlock.Settings settings) {
        RegistryKey<Block> blockKey = RegistryKey.of(RegistryKeys.BLOCK, ImperiumMod.id(name));
        Block block = factory.apply(settings.registryKey(blockKey));
        Registry.register(Registries.BLOCK, blockKey, block);

        RegistryKey<Item> itemKey = RegistryKey.of(RegistryKeys.ITEM, ImperiumMod.id(name));
        Registry.register(Registries.ITEM, itemKey,
                new BlockItem(block, new Item.Settings().registryKey(itemKey).useBlockPrefixedTranslationKey()));
        return block;
    }

    /**
     * Call from ImperiumMod.onInitialize() after ModBlocks.initialize() and ModItems.initialize().
     * Idempotent so duplicate calls are harmless.
     */
    public static void initialize() {
        if (initialized) {
            return;
        }
        initialized = true;

        // 1. Add all 14 Living Antiquity & Roman Builder blocks to the Imperium Creative Tab
        RegistryKey<ItemGroup> mainGroupKey = RegistryKey.of(RegistryKeys.ITEM_GROUP, ImperiumMod.id("main"));
        ItemGroupEvents.modifyEntriesEvent(mainGroupKey).register(entries -> {
            entries.add(GRAPEVINE_TRELLIS);
            entries.add(OLIVE_LEAVES);
            entries.add(VINTAGE_AMPHORA);
            entries.add(AQUEDUCT_CHANNEL);
            entries.add(HYPOCAUST_BLOCK);
            entries.add(TRAVERTINE_STAIRS);
            entries.add(TRAVERTINE_SLAB);
            entries.add(TRAVERTINE_WALL);
            entries.add(TRAVERTINE_BRICKS_STAIRS);
            entries.add(TRAVERTINE_BRICKS_SLAB);
            entries.add(TRAVERTINE_BRICKS_WALL);
            entries.add(CARRARA_MARBLE_STAIRS);
            entries.add(CARRARA_MARBLE_SLAB);
            entries.add(CARRARA_MARBLE_WALL);
        });

        // 2. Register CulinaPress & AmphoraBlock right-click interactions without touching ModBlocks!
        UseBlockCallback.EVENT.register(LivingAntiquityContent::onUseBlock);

        // 3. Lightweight thermal bath tick check every 40 ticks for players immersed in Hypocaustum pools
        ServerTickEvents.END_SERVER_TICK.register(LivingAntiquityContent::tickThermalBathers);

        ImperiumMod.LOGGER.info("VESTA Living Antiquity initialized: 14 blocks, Vintage Amphora aging, Culina Press, Aqueduct irrigation & Hypocaustum baths.");
    }

    private static ActionResult onUseBlock(PlayerEntity player, World world, Hand hand, BlockHitResult hit) {
        if (hand != Hand.MAIN_HAND || player.isSpectator()) {
            return ActionResult.PASS;
        }
        BlockPos pos = hit.getBlockPos();
        BlockState state = world.getBlockState(pos);
        ItemStack held = player.getStackInHand(hand);

        // A) CulinaPress: 3x GRAPES -> MULSUM, 3x OLIVES -> MORETUM, 2x COD/SALMON -> GARUM
        if (state.isOf(ModBlocks.CULINA_PRESS)) {
            return handleCulinaPress(player, world, pos, held);
        }

        // B) ModBlocks.AMPHORA_BLOCK seamless conversion into filled & sealed VintageAmphoraBlock!
        if (state.isOf(ModBlocks.AMPHORA_BLOCK) && (held.isOf(ModItems.GRAPES) || held.isOf(ModItems.MULSUM))) {
            return handleAmphoraConversion(player, world, pos, held);
        }

        return ActionResult.PASS;
    }

    private static ActionResult handleCulinaPress(PlayerEntity player, World world, BlockPos pos, ItemStack held) {
        boolean isGrapes = held.isOf(ModItems.GRAPES);
        boolean isOlives = held.isOf(ModItems.OLIVES);
        boolean isFish = held.isOf(Items.COD) || held.isOf(Items.SALMON);

        if (!isGrapes && !isOlives && !isFish) {
            return ActionResult.PASS;
        }

        int required = isFish ? 2 : 3;
        if (!player.isCreative() && held.getCount() < required) {
            if (!world.isClient && player instanceof ServerPlayerEntity sp) {
                sp.sendMessage(Text.translatable("message.imperium.culina_press.hint").formatted(Formatting.YELLOW), true);
            }
            return ActionResult.SUCCESS;
        }

        if (world.isClient) {
            return ActionResult.SUCCESS;
        }

        if (!(world instanceof ServerWorld serverWorld) || !(player instanceof ServerPlayerEntity serverPlayer)) {
            return ActionResult.PASS;
        }

        if (!player.isCreative()) {
            held.decrement(required);
        }

        if (isGrapes) {
            player.getInventory().offerOrDrop(new ItemStack(ModItems.MULSUM, 1));
            serverWorld.playSound(null, pos, SoundEvents.BLOCK_HONEY_BLOCK_SLIDE, SoundCategory.BLOCKS, 1.0f, 1.05f);
            serverWorld.playSound(null, pos, SoundEvents.ITEM_BOTTLE_FILL, SoundCategory.BLOCKS, 0.9f, 1.0f);
            serverWorld.spawnParticles(ParticleTypes.SPLASH, pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5, 12, 0.25, 0.1, 0.25, 0.04);
            serverWorld.spawnParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 6, 0.25, 0.15, 0.25, 0.02);
            TalentManager.addGloria(serverPlayer, 2);
            serverPlayer.sendMessage(Text.translatable("message.imperium.culina_press.mulsum").formatted(Formatting.GOLD), true);
        } else if (isOlives) {
            player.getInventory().offerOrDrop(new ItemStack(ModItems.MORETUM, 1));
            serverWorld.playSound(null, pos, SoundEvents.BLOCK_COMPOSTER_FILL_SUCCESS, SoundCategory.BLOCKS, 1.0f, 0.95f);
            serverWorld.playSound(null, pos, SoundEvents.BLOCK_GRINDSTONE_USE, SoundCategory.BLOCKS, 0.5f, 1.25f);
            serverWorld.spawnParticles(ParticleTypes.COMPOSTER, pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5, 10, 0.25, 0.1, 0.25, 0.03);
            TalentManager.addGloria(serverPlayer, 2);
            serverPlayer.sendMessage(Text.translatable("message.imperium.culina_press.moretum").formatted(Formatting.GREEN), true);
        } else {
            player.getInventory().offerOrDrop(new ItemStack(ModItems.GARUM, 1));
            serverWorld.playSound(null, pos, SoundEvents.BLOCK_BREWING_STAND_BREW, SoundCategory.BLOCKS, 0.95f, 1.0f);
            serverWorld.playSound(null, pos, SoundEvents.ENTITY_GENERIC_SPLASH, SoundCategory.BLOCKS, 0.6f, 1.15f);
            serverWorld.spawnParticles(ParticleTypes.BUBBLE_POP, pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5, 12, 0.25, 0.1, 0.25, 0.03);
            TalentManager.addGloria(serverPlayer, 3);
            serverPlayer.sendMessage(Text.translatable("message.imperium.culina_press.garum").formatted(Formatting.AQUA), true);
        }

        return ActionResult.SUCCESS;
    }

    private static ActionResult handleAmphoraConversion(PlayerEntity player, World world, BlockPos pos, ItemStack held) {
        boolean isGrapes = held.isOf(ModItems.GRAPES);
        int required = isGrapes ? 3 : 1;
        if (!player.isCreative() && held.getCount() < required) {
            if (!world.isClient && player instanceof ServerPlayerEntity sp) {
                sp.sendMessage(Text.translatable("message.imperium.vintage_amphora.empty_hint").formatted(Formatting.YELLOW), true);
            }
            return ActionResult.SUCCESS;
        }

        if (world.isClient) {
            return ActionResult.SUCCESS;
        }
        if (!(world instanceof ServerWorld serverWorld) || !(player instanceof ServerPlayerEntity serverPlayer)) {
            return ActionResult.PASS;
        }

        if (!player.isCreative()) {
            held.decrement(required);
        }

        BlockState sealedState = VINTAGE_AMPHORA.getDefaultState()
                .with(VintageAmphoraBlock.SEALED, true)
                .with(VintageAmphoraBlock.VINTAGE_STAGE, 1);
        world.setBlockState(pos, sealedState, Block.NOTIFY_ALL);

        BlockEntity be = world.getBlockEntity(pos);
        if (be instanceof VintageAmphoraBlockEntity vintageBe) {
            vintageBe.fillAndSeal(world, pos, isGrapes ? 0 : 4);
            VintageAmphoraBlock.celebrateSealing(serverWorld, pos, serverPlayer, vintageBe);
        }

        return ActionResult.SUCCESS;
    }

    private static void tickThermalBathers(MinecraftServer server) {
        if (server.getTicks() % 40 != 0) {
            return;
        }
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            if (!player.isTouchingWater()) {
                continue;
            }
            ServerWorld world = player.getServerWorld();
            BlockPos base = player.getBlockPos();
            boolean inWarmBath = false;
            outer:
            for (int dy = 0; dy >= -4; dy--) {
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        BlockPos check = base.add(dx, dy, dz);
                        BlockState st = world.getBlockState(check);
                        if (st.isOf(HYPOCAUST_BLOCK) && (st.get(HypocaustBlock.HEATED) || HypocaustBlock.hasHeatSourceBelow(world, check))) {
                            inWarmBath = true;
                            break outer;
                        }
                    }
                }
            }
            if (inWarmBath) {
                HypocaustBlock.applyMensSanaBlessing(player);
            }
        }
    }
}
