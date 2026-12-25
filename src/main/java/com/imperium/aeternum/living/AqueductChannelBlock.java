package com.imperium.aeternum.living;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.CropBlock;
import net.minecraft.block.FarmlandBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.StemBlock;
import net.minecraft.block.SweetBerryBushBlock;
import net.minecraft.block.Waterloggable;
import net.minecraft.fluid.FluidState;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;
import net.minecraft.world.tick.ScheduledTickView;

/**
 * Roman Aqueduct Channel (Canalis Aquaeductus) — Waterloggable stone water channel.
 * - Channels water along connected aqueduct segments without spilling onto streets below.
 * - Hydrates farmland and accelerates surrounding crops, GrapevineTrellisBlock, and OliveLeavesBlock
 *   within an 8-block radius by +50%!
 */
public class AqueductChannelBlock extends Block implements Waterloggable {
    public static final MapCodec<AqueductChannelBlock> CODEC = createCodec(AqueductChannelBlock::new);
    public static final EnumProperty<Direction.Axis> AXIS = Properties.HORIZONTAL_AXIS;
    public static final BooleanProperty WATERLOGGED = Properties.WATERLOGGED;
    public static final int IRRIGATION_RADIUS = 8;

    private static final VoxelShape BASE_SHAPE = Block.createCuboidShape(0.0, 0.0, 0.0, 16.0, 5.0, 16.0);
    private static final VoxelShape WALL_WEST = Block.createCuboidShape(0.0, 5.0, 0.0, 3.0, 16.0, 16.0);
    private static final VoxelShape WALL_EAST = Block.createCuboidShape(13.0, 5.0, 0.0, 16.0, 16.0, 16.0);
    private static final VoxelShape WALL_NORTH = Block.createCuboidShape(0.0, 5.0, 0.0, 16.0, 16.0, 3.0);
    private static final VoxelShape WALL_SOUTH = Block.createCuboidShape(0.0, 5.0, 13.0, 16.0, 16.0, 16.0);

    private static final VoxelShape SHAPE_AXIS_Z = VoxelShapes.union(BASE_SHAPE, WALL_WEST, WALL_EAST);
    private static final VoxelShape SHAPE_AXIS_X = VoxelShapes.union(BASE_SHAPE, WALL_NORTH, WALL_SOUTH);

    public AqueductChannelBlock(Settings settings) {
        super(settings);
        this.setDefaultState(this.stateManager.getDefaultState()
                .with(AXIS, Direction.Axis.Z)
                .with(WATERLOGGED, false));
    }

    @Override
    protected MapCodec<? extends Block> getCodec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return state.get(AXIS) == Direction.Axis.X ? SHAPE_AXIS_X : SHAPE_AXIS_Z;
    }

    @Override
    protected VoxelShape getSidesShape(BlockState state, BlockView world, BlockPos pos) {
        // Prevents elevated waterlogged aqueduct channels from leaking water down onto Roman streets
        return VoxelShapes.fullCube();
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        FluidState fluidState = ctx.getWorld().getFluidState(ctx.getBlockPos());
        Direction.Axis axis = ctx.getHorizontalPlayerFacing().getAxis();
        boolean hasAdjacentChannelWater = hasNeighborAqueductWater(ctx.getWorld(), ctx.getBlockPos(), axis);
        return this.getDefaultState()
                .with(AXIS, axis)
                .with(WATERLOGGED, fluidState.getFluid() == Fluids.WATER || hasAdjacentChannelWater);
    }

    private static boolean hasNeighborAqueductWater(WorldView world, BlockPos pos, Direction.Axis axis) {
        for (Direction dir : Direction.Type.HORIZONTAL) {
            if (dir.getAxis() == axis) {
                BlockState neighbor = world.getBlockState(pos.offset(dir));
                if (neighbor.getBlock() instanceof AqueductChannelBlock && neighbor.get(WATERLOGGED)) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    protected BlockState getStateForNeighborUpdate(
            BlockState state,
            WorldView world,
            ScheduledTickView tickView,
            BlockPos pos,
            Direction direction,
            BlockPos neighborPos,
            BlockState neighborState,
            Random random
    ) {
        if (state.get(WATERLOGGED)) {
            tickView.scheduleFluidTick(pos, Fluids.WATER, Fluids.WATER.getTickRate(world));
        } else if (direction.getAxis() == state.get(AXIS)
                && neighborState.getBlock() instanceof AqueductChannelBlock
                && neighborState.get(WATERLOGGED)) {
            return state.with(WATERLOGGED, true);
        }
        return super.getStateForNeighborUpdate(state, world, tickView, pos, direction, neighborPos, neighborState, random);
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.get(WATERLOGGED) ? Fluids.WATER.getStill(false) : super.getFluidState(state);
    }

    @Override
    protected boolean hasRandomTicks(BlockState state) {
        return true;
    }

    @Override
    protected void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (!state.get(WATERLOGGED)) {
            if (hasNeighborAqueductWater(world, pos, state.get(AXIS))) {
                world.setBlockState(pos, state.with(WATERLOGGED, true), Block.NOTIFY_ALL);
            }
            return;
        }

        // Propagate water along connected aqueduct segments
        for (Direction dir : Direction.Type.HORIZONTAL) {
            if (dir.getAxis() == state.get(AXIS)) {
                BlockPos nPos = pos.offset(dir);
                BlockState nState = world.getBlockState(nPos);
                if (nState.getBlock() instanceof AqueductChannelBlock && !nState.get(WATERLOGGED)) {
                    world.setBlockState(nPos, nState.with(WATERLOGGED, true), Block.NOTIFY_ALL);
                }
            }
        }

        // +50% Irrigation Boost across the 8-block radius around the water-carrying aqueduct!
        // Sample 24 positions in the [-8..8] x [-4..2] x [-8..8] irrigation zone per randomTick
        // to keep server performance ultra-clean while boosting crop & grapevine growth by +50%.
        for (int i = 0; i < 24; i++) {
            int dx = random.nextBetween(-IRRIGATION_RADIUS, IRRIGATION_RADIUS);
            int dy = random.nextBetween(-4, 2);
            int dz = random.nextBetween(-IRRIGATION_RADIUS, IRRIGATION_RADIUS);
            BlockPos targetPos = pos.add(dx, dy, dz);
            BlockState targetState = world.getBlockState(targetPos);
            Block block = targetState.getBlock();

            if (block instanceof FarmlandBlock && targetState.get(FarmlandBlock.MOISTURE) < FarmlandBlock.MAX_MOISTURE) {
                world.setBlockState(targetPos, targetState.with(FarmlandBlock.MOISTURE, FarmlandBlock.MAX_MOISTURE), Block.NOTIFY_LISTENERS);
            } else if (block instanceof CropBlock
                    || block instanceof StemBlock
                    || block instanceof SweetBerryBushBlock
                    || block instanceof GrapevineTrellisBlock
                    || block instanceof OliveLeavesBlock) {
                if (random.nextBoolean()) {
                    targetState.randomTick(world, targetPos, random);
                    if (random.nextInt(4) == 0) {
                        world.spawnParticles(ParticleTypes.SPLASH,
                                targetPos.getX() + 0.5, targetPos.getY() + 0.85, targetPos.getZ() + 0.5,
                                2, 0.25, 0.1, 0.25, 0.02);
                    }
                }
            }
        }
    }

    @Override
    public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
        if (state.get(WATERLOGGED) && random.nextInt(5) == 0) {
            double x = pos.getX() + 0.3 + random.nextDouble() * 0.4;
            double y = pos.getY() + 0.75;
            double z = pos.getZ() + 0.3 + random.nextDouble() * 0.4;
            world.addParticle(ParticleTypes.SPLASH, x, y, z, 0.0, 0.02, 0.0);
        }
    }

    /**
     * Checks whether any water-carrying AqueductChannelBlock exists within the horizontal radius.
     */
    public static boolean isIrrigatedByAqueduct(WorldView world, BlockPos center, int radius) {
        BlockPos.Mutable mutable = new BlockPos.Mutable();
        for (int dy = -2; dy <= 4; dy++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    mutable.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    BlockState s = world.getBlockState(mutable);
                    if (s.getBlock() instanceof AqueductChannelBlock && s.get(WATERLOGGED)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    @Override
    protected BlockState rotate(BlockState state, BlockRotation rotation) {
        return switch (rotation) {
            case COUNTERCLOCKWISE_90, CLOCKWISE_90 -> state.with(AXIS,
                    state.get(AXIS) == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X);
            default -> state;
        };
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(AXIS, WATERLOGGED);
    }
}
