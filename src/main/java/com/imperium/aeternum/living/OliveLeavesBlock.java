package com.imperium.aeternum.living;

import com.imperium.aeternum.registry.ModItems;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Fertilizable;
import net.minecraft.block.LeavesBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;
import net.minecraft.world.event.GameEvent;

/**
 * Mediterranean Olive Leaves (Folia Olivae) — grows from young foliage (0) through flowering (1)
 * to olive-laden boughs (2), allowing right-click plucking of ModItems.OLIVES!
 */
public class OliveLeavesBlock extends LeavesBlock implements Fertilizable {
    public static final MapCodec<OliveLeavesBlock> OLIVE_CODEC = createCodec(OliveLeavesBlock::new);
    public static final IntProperty OLIVES_STAGE = IntProperty.of("olives", 0, 2);
    public static final int MAX_OLIVES_STAGE = 2;

    public OliveLeavesBlock(Settings settings) {
        super(settings);
        this.setDefaultState(this.getDefaultState().with(OLIVES_STAGE, 0));
    }

    @Override
    public MapCodec<? extends LeavesBlock> getCodec() {
        return OLIVE_CODEC;
    }

    @Override
    protected boolean hasRandomTicks(BlockState state) {
        return state.get(OLIVES_STAGE) < MAX_OLIVES_STAGE || super.hasRandomTicks(state);
    }

    @Override
    protected void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        super.randomTick(state, world, pos, random);
        // Only grow fruit if the leaf block did not decay
        if (world.getBlockState(pos).isOf(this)) {
            int stage = state.get(OLIVES_STAGE);
            if (stage < MAX_OLIVES_STAGE && world.getBaseLightLevel(pos.up(), 0) >= 9) {
                boolean irrigated = AqueductChannelBlock.isIrrigatedByAqueduct(world, pos, 8);
                int rollBound = irrigated ? 10 : 15;
                if (random.nextInt(rollBound) < 2) {
                    BlockState next = world.getBlockState(pos).with(OLIVES_STAGE, stage + 1);
                    world.setBlockState(pos, next, Block.NOTIFY_LISTENERS);
                    world.emitGameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Emitter.of(next));
                }
            }
        }
    }

    @Override
    protected ActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (state.get(OLIVES_STAGE) < MAX_OLIVES_STAGE && stack.isOf(Items.BONE_MEAL)) {
            return ActionResult.PASS;
        }
        return super.onUseWithItem(stack, state, world, pos, player, hand, hit);
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (state.get(OLIVES_STAGE) == MAX_OLIVES_STAGE) {
            if (!world.isClient) {
                int count = 2 + world.random.nextInt(2); // 2-3 ModItems.OLIVES
                Block.dropStack(world, pos, new ItemStack(ModItems.OLIVES, count));
                world.playSound(null, pos, SoundEvents.BLOCK_SWEET_BERRY_BUSH_PICK_BERRIES,
                        SoundCategory.BLOCKS, 1.0f, 0.9f + world.random.nextFloat() * 0.25f);
                BlockState reset = state.with(OLIVES_STAGE, 0);
                world.setBlockState(pos, reset, Block.NOTIFY_LISTENERS);
                world.emitGameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Emitter.of(player, reset));
            }
            return ActionResult.SUCCESS;
        }
        return super.onUse(state, world, pos, player, hit);
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        BlockState base = super.getPlacementState(ctx);
        return base != null ? base.with(OLIVES_STAGE, 0) : this.getDefaultState();
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(OLIVES_STAGE);
    }

    @Override
    public boolean isFertilizable(WorldView world, BlockPos pos, BlockState state) {
        return state.get(OLIVES_STAGE) < MAX_OLIVES_STAGE;
    }

    @Override
    public boolean canGrow(World world, Random random, BlockPos pos, BlockState state) {
        return true;
    }

    @Override
    public void grow(ServerWorld world, Random random, BlockPos pos, BlockState state) {
        int next = Math.min(MAX_OLIVES_STAGE, state.get(OLIVES_STAGE) + 1);
        world.setBlockState(pos, state.with(OLIVES_STAGE, next), Block.NOTIFY_LISTENERS);
    }
}
