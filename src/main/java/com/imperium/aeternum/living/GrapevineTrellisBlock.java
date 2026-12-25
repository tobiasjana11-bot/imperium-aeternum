package com.imperium.aeternum.living;

import com.imperium.aeternum.registry.ModItems;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Fertilizable;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;
import net.minecraft.world.event.GameEvent;

/**
 * Roman Vineyard Trellis (Vinea Romana) — 4 growth stages (AGE 0..3).
 * Right-click at full maturity (AGE = 3) harvests 2-3 Roman Grapes and resets to stage 1.
 * Receives +50% accelerated growth when irrigated by a nearby water-carrying AqueductChannelBlock.
 */
public class GrapevineTrellisBlock extends Block implements Fertilizable {
    public static final MapCodec<GrapevineTrellisBlock> CODEC = createCodec(GrapevineTrellisBlock::new);
    public static final IntProperty AGE = Properties.AGE_3;
    public static final int MAX_AGE = Properties.AGE_3_MAX;

    private static final VoxelShape SHAPE = Block.createCuboidShape(2.0, 0.0, 2.0, 14.0, 16.0, 14.0);

    public GrapevineTrellisBlock(Settings settings) {
        super(settings);
        this.setDefaultState(this.stateManager.getDefaultState().with(AGE, 0));
    }

    @Override
    protected MapCodec<? extends Block> getCodec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    @Override
    protected boolean hasRandomTicks(BlockState state) {
        return state.get(AGE) < MAX_AGE;
    }

    @Override
    protected void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        int age = state.get(AGE);
        if (age < MAX_AGE && world.getBaseLightLevel(pos.up(), 0) >= 9) {
            boolean irrigated = AqueductChannelBlock.isIrrigatedByAqueduct(world, pos, 8);
            // Base chance 1/4 (25%); +50% faster when aqueduct-irrigated (37.5%)
            int rollBound = irrigated ? 8 : 12;
            if (random.nextInt(rollBound) < 3) {
                BlockState next = state.with(AGE, age + 1);
                world.setBlockState(pos, next, Block.NOTIFY_LISTENERS);
                world.emitGameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Emitter.of(next));
            }
        }
    }

    @Override
    protected ActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (state.get(AGE) < MAX_AGE && stack.isOf(Items.BONE_MEAL)) {
            return ActionResult.PASS;
        }
        return super.onUseWithItem(stack, state, world, pos, player, hand, hit);
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        int age = state.get(AGE);
        if (age == MAX_AGE) {
            if (!world.isClient) {
                int count = 2 + world.random.nextInt(2); // 2-3 ModItems.GRAPES
                Block.dropStack(world, pos, new ItemStack(ModItems.GRAPES, count));
                world.playSound(null, pos, SoundEvents.BLOCK_SWEET_BERRY_BUSH_PICK_BERRIES,
                        SoundCategory.BLOCKS, 1.0f, 0.85f + world.random.nextFloat() * 0.3f);
                BlockState resetState = state.with(AGE, 1);
                world.setBlockState(pos, resetState, Block.NOTIFY_LISTENERS);
                world.emitGameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Emitter.of(player, resetState));
            }
            return ActionResult.SUCCESS;
        }
        return super.onUse(state, world, pos, player, hit);
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(AGE);
    }

    @Override
    public boolean isFertilizable(WorldView world, BlockPos pos, BlockState state) {
        return state.get(AGE) < MAX_AGE;
    }

    @Override
    public boolean canGrow(World world, Random random, BlockPos pos, BlockState state) {
        return true;
    }

    @Override
    public void grow(ServerWorld world, Random random, BlockPos pos, BlockState state) {
        int nextAge = Math.min(MAX_AGE, state.get(AGE) + 1);
        world.setBlockState(pos, state.with(AGE, nextAge), Block.NOTIFY_LISTENERS);
    }
}
