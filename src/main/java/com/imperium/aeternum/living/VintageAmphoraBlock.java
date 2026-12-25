package com.imperium.aeternum.living;

import com.imperium.aeternum.registry.ModItems;
import com.imperium.aeternum.talent.TalentManager;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.IntProperty;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/**
 * Roman Vintage Wine Amphora (Amphora Vinaria Antiqua).
 * - Fill with 3x ModItems.GRAPES or 1x ModItems.MULSUM to seal with beeswax and record Origin Biome Terroir.
 * - Ages every 100 ticks over 3 stages into true Vintage Falernian Wine.
 * - Right-click with Glass Bottle (or empty hand at Stage 3 Grand Cru) to unseal, bottle with
 *   DataComponentTypes.CUSTOM_NAME & LORE (Terroir + Annorum Antiquum), and earn Bonus Gloria!
 */
public class VintageAmphoraBlock extends BlockWithEntity {
    public static final MapCodec<VintageAmphoraBlock> CODEC = createCodec(VintageAmphoraBlock::new);
    public static final BooleanProperty SEALED = BooleanProperty.of("sealed");
    public static final IntProperty VINTAGE_STAGE = IntProperty.of("vintage_stage", 0, 3);

    private static final VoxelShape AMPHORA_SHAPE = Block.createCuboidShape(3.0, 0.0, 3.0, 13.0, 16.0, 13.0);

    public VintageAmphoraBlock(Settings settings) {
        super(settings);
        this.setDefaultState(this.stateManager.getDefaultState()
                .with(SEALED, false)
                .with(VINTAGE_STAGE, 0));
    }

    @Override
    protected MapCodec<? extends BlockWithEntity> getCodec() {
        return CODEC;
    }

    @Override
    protected BlockRenderType getRenderType(BlockState state) {
        return BlockRenderType.MODEL;
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return AMPHORA_SHAPE;
    }

    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new VintageAmphoraBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        return world.isClient ? null : validateTicker(type, LivingAntiquityContent.VINTAGE_AMPHORA_ENTITY, VintageAmphoraBlockEntity::serverTick);
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (world.isClient) {
            return ActionResult.SUCCESS;
        }
        if (!(world instanceof ServerWorld serverWorld) || !(player instanceof ServerPlayerEntity serverPlayer)) {
            return ActionResult.PASS;
        }

        BlockEntity rawBe = world.getBlockEntity(pos);
        if (!(rawBe instanceof VintageAmphoraBlockEntity amphora)) {
            return ActionResult.PASS;
        }

        ItemStack held = player.getStackInHand(Hand.MAIN_HAND);

        // 1. Empty Amphora -> Fill with 3x Grapes or 1x Mulsum and seal with wax!
        if (!amphora.isSealed() || amphora.getVintageStage() == 0) {
            if (held.isOf(ModItems.GRAPES) && (player.isCreative() || held.getCount() >= 3)) {
                if (!player.isCreative()) {
                    held.decrement(3);
                }
                amphora.fillAndSeal(world, pos, 0);
                celebrateSealing(serverWorld, pos, serverPlayer, amphora);
                return ActionResult.SUCCESS;
            }
            if (held.isOf(ModItems.MULSUM)) {
                if (!player.isCreative()) {
                    held.decrement(1);
                }
                // Mulsum honey-must starts with +4 bonus fermentation progress
                amphora.fillAndSeal(world, pos, 4);
                celebrateSealing(serverWorld, pos, serverPlayer, amphora);
                return ActionResult.SUCCESS;
            }

            serverPlayer.sendMessage(
                    Text.translatable("message.imperium.vintage_amphora.empty_hint").formatted(Formatting.YELLOW),
                    true
            );
            return ActionResult.SUCCESS;
        }

        // 2. Sealed & Aging/Aged Amphora -> Inspect or Unseal & Bottle!
        boolean hasBottle = held.isOf(Items.GLASS_BOTTLE);
        boolean canOpenWithoutBottle = !player.isSneaking() && held.isEmpty() && amphora.getVintageStage() >= 3;

        if (!player.isSneaking() && (hasBottle || canOpenWithoutBottle)) {
            int maxYield = amphora.getBottleYield();
            int bottlesToFill = maxYield;
            if (hasBottle && !player.isCreative()) {
                bottlesToFill = Math.min(maxYield, held.getCount());
                held.decrement(bottlesToFill);
            }

            ItemStack vintageWine = amphora.createVintageWineStack(bottlesToFill);
            int bonusGloria = amphora.getBonusGloriaReward();
            String annorum = VintageAmphoraBlockEntity.formatAnnorumGrade(amphora.getVintageStage(), amphora.getAgingProgress());
            String terroir = VintageAmphoraBlockEntity.formatTerroirShort(amphora.getTerroirBiomeId());

            amphora.resetEmpty(world, pos);
            player.getInventory().offerOrDrop(vintageWine);

            serverWorld.playSound(null, pos, SoundEvents.ITEM_BOTTLE_FILL, SoundCategory.BLOCKS, 1.0f, 1.0f);
            serverWorld.playSound(null, pos, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.BLOCKS, 0.9f, 1.15f);
            serverWorld.spawnParticles(ParticleTypes.HAPPY_VILLAGER,
                    pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5,
                    12, 0.25, 0.25, 0.25, 0.05);

            if (bonusGloria > 0) {
                TalentManager.addGloria(serverPlayer, bonusGloria);
            }
            serverPlayer.sendMessage(
                    Text.translatable("message.imperium.vintage_amphora.bottled", terroir, annorum, bonusGloria)
                            .formatted(Formatting.GOLD),
                    false
            );
            return ActionResult.SUCCESS;
        }

        // Cellar Master Inspection Status
        String terroir = VintageAmphoraBlockEntity.formatTerroirShort(amphora.getTerroirBiomeId());
        String annorum = VintageAmphoraBlockEntity.formatAnnorumGrade(amphora.getVintageStage(), amphora.getAgingProgress());
        int pct = Math.min(100, (amphora.getAgingProgress() * 100) / VintageAmphoraBlockEntity.STAGE_3_THRESHOLD);
        serverPlayer.sendMessage(
                Text.translatable("message.imperium.vintage_amphora.status", terroir, annorum, pct)
                        .formatted(Formatting.AQUA),
                true
        );
        return ActionResult.SUCCESS;
    }

    public static void celebrateSealing(ServerWorld world, BlockPos pos, ServerPlayerEntity player, VintageAmphoraBlockEntity amphora) {
        world.playSound(null, pos, SoundEvents.ITEM_HONEYCOMB_WAX_ON, SoundCategory.BLOCKS, 1.0f, 0.95f);
        world.playSound(null, pos, SoundEvents.BLOCK_DECORATED_POT_INSERT, SoundCategory.BLOCKS, 1.0f, 0.9f);
        world.spawnParticles(ParticleTypes.WAX_ON,
                pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5,
                10, 0.22, 0.2, 0.22, 0.03);
        String terroir = VintageAmphoraBlockEntity.formatTerroirShort(amphora.getTerroirBiomeId());
        player.sendMessage(
                Text.translatable("message.imperium.vintage_amphora.sealed", terroir).formatted(Formatting.GOLD),
                true
        );
    }

    @Override
    protected void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.isOf(newState.getBlock())) {
            BlockEntity rawBe = world.getBlockEntity(pos);
            if (rawBe instanceof VintageAmphoraBlockEntity amphora && amphora.isSealed() && amphora.getVintageStage() > 0) {
                Block.dropStack(world, pos, amphora.createVintageWineStack(1));
            }
            super.onStateReplaced(state, world, pos, newState, moved);
        }
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(SEALED, VINTAGE_STAGE);
    }
}
