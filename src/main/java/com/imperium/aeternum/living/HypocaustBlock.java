package com.imperium.aeternum.living;

import com.imperium.aeternum.registry.ModBlocks;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CampfireBlock;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;
import net.minecraft.world.tick.ScheduledTickView;

import java.util.List;

/**
 * Roman Thermal Bath Underfloor Heating (Hypocaustum / Suspensura).
 * When a ModBlocks.ROMAN_BRAZIER, fire, campfire, magma, or lava sits beneath this block,
 * warm steam rises through overlying bathwater and grants bathers the 20-minute (24,000 ticks)
 * Roman blessing "Mens Sana in Corpore Sano" (Absorption II + Haste I + Regeneration I).
 */
public class HypocaustBlock extends Block {
    public static final MapCodec<HypocaustBlock> CODEC = createCodec(HypocaustBlock::new);
    public static final BooleanProperty HEATED = BooleanProperty.of("heated");
    public static final int BLESSING_DURATION_TICKS = 24000; // 20 full minutes

    public HypocaustBlock(Settings settings) {
        super(settings);
        this.setDefaultState(this.stateManager.getDefaultState().with(HEATED, false));
    }

    @Override
    protected MapCodec<? extends Block> getCodec() {
        return CODEC;
    }

    public static boolean hasHeatSourceBelow(WorldView world, BlockPos pos) {
        for (int depth = 1; depth <= 2; depth++) {
            BlockState below = world.getBlockState(pos.down(depth));
            if (isValidHeatSource(below)) {
                return true;
            }
        }
        return false;
    }

    public static boolean isValidHeatSource(BlockState state) {
        if (state.isOf(ModBlocks.ROMAN_BRAZIER)
                || state.isOf(Blocks.FIRE)
                || state.isOf(Blocks.SOUL_FIRE)
                || state.isOf(Blocks.MAGMA_BLOCK)
                || state.isOf(Blocks.LAVA)) {
            return true;
        }
        if (state.isOf(Blocks.CAMPFIRE) || state.isOf(Blocks.SOUL_CAMPFIRE)) {
            return !state.contains(CampfireBlock.LIT) || state.get(CampfireBlock.LIT);
        }
        return false;
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        return this.getDefaultState().with(HEATED, hasHeatSourceBelow(ctx.getWorld(), ctx.getBlockPos()));
    }

    @Override
    protected void onBlockAdded(BlockState state, World world, BlockPos pos, BlockState oldState, boolean notify) {
        super.onBlockAdded(state, world, pos, oldState, notify);
        if (!world.isClient) {
            boolean heated = hasHeatSourceBelow(world, pos);
            if (state.get(HEATED) != heated) {
                world.setBlockState(pos, state.with(HEATED, heated), Block.NOTIFY_ALL);
            }
            if (heated) {
                world.scheduleBlockTick(pos, this, 40);
            }
        }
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
        boolean heated = hasHeatSourceBelow(world, pos);
        if (heated) {
            tickView.scheduleBlockTick(pos, this, 40);
        }
        return state.with(HEATED, heated);
    }

    @Override
    protected boolean hasRandomTicks(BlockState state) {
        return true;
    }

    @Override
    protected void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        boolean heated = hasHeatSourceBelow(world, pos);
        if (state.get(HEATED) != heated) {
            world.setBlockState(pos, state.with(HEATED, heated), Block.NOTIFY_ALL);
        }
        if (heated) {
            pulseThermalBath(world, pos);
            world.scheduleBlockTick(pos, this, 40);
        }
    }

    @Override
    protected void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        boolean heated = hasHeatSourceBelow(world, pos);
        if (state.get(HEATED) != heated) {
            world.setBlockState(pos, state.with(HEATED, heated), Block.NOTIFY_ALL);
        }
        if (heated) {
            pulseThermalBath(world, pos);
            world.scheduleBlockTick(pos, this, 40);
        }
    }

    private static void pulseThermalBath(ServerWorld world, BlockPos pos) {
        int waterSurfaceOffset = findWaterSurfaceAbove(world, pos);
        if (waterSurfaceOffset <= 0) {
            return;
        }
        BlockPos surfaceWaterPos = pos.up(waterSurfaceOffset);
        // Spawn warm rising steam and thermal bubbles through the overlying water
        world.spawnParticles(ParticleTypes.BUBBLE_POP,
                surfaceWaterPos.getX() + 0.5, surfaceWaterPos.getY() + 0.9, surfaceWaterPos.getZ() + 0.5,
                3, 0.3, 0.05, 0.3, 0.01);
        world.spawnParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                surfaceWaterPos.getX() + 0.5, surfaceWaterPos.getY() + 1.05, surfaceWaterPos.getZ() + 0.5,
                1, 0.2, 0.05, 0.2, 0.006);

        // Bless any player bathing in the warm thermal water above this hypocaust tile
        Box bathZone = new Box(
                pos.getX() - 0.5, pos.getY() + 1.0, pos.getZ() - 0.5,
                pos.getX() + 1.5, pos.getY() + waterSurfaceOffset + 1.5, pos.getZ() + 1.5
        );
        List<ServerPlayerEntity> bathers = world.getEntitiesByClass(
                ServerPlayerEntity.class, bathZone, PlayerEntity::isTouchingWater);
        for (ServerPlayerEntity bather : bathers) {
            applyMensSanaBlessing(bather);
        }
    }

    public static int findWaterSurfaceAbove(WorldView world, BlockPos hypocaustPos) {
        int maxWaterOffset = 0;
        for (int dy = 1; dy <= 4; dy++) {
            BlockPos check = hypocaustPos.up(dy);
            if (world.getFluidState(check).isIn(FluidTags.WATER)) {
                maxWaterOffset = dy;
            } else {
                break;
            }
        }
        return maxWaterOffset;
    }

    /**
     * Applies the 20-minute (24,000 ticks) Roman Thermal Bath Blessing:
     * "Mens Sana in Corpore Sano" (Absorption II + Haste I + Regeneration I).
     */
    public static void applyMensSanaBlessing(ServerPlayerEntity player) {
        StatusEffectInstance currentAbs = player.getStatusEffect(StatusEffects.ABSORPTION);
        boolean freshAnnouncement = (currentAbs == null || currentAbs.getAmplifier() < 1 || currentAbs.getDuration() < 22000);

        player.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, BLESSING_DURATION_TICKS, 1, true, true, true));
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.HASTE, BLESSING_DURATION_TICKS, 0, true, true, true));
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, BLESSING_DURATION_TICKS, 0, true, true, true));

        if (freshAnnouncement) {
            player.getServerWorld().playSound(null, player.getBlockPos(),
                    SoundEvents.BLOCK_BEACON_POWER_SELECT, SoundCategory.PLAYERS, 0.75f, 1.2f);
            player.sendMessage(
                    Text.translatable("message.imperium.hypocaust.blessing").formatted(Formatting.GOLD),
                    true
            );
        }
    }

    @Override
    public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
        if (!state.get(HEATED) && !hasHeatSourceBelow(world, pos)) {
            return;
        }
        int waterTop = findWaterSurfaceAbove(world, pos);
        if (waterTop > 0) {
            double x = pos.getX() + 0.2 + random.nextDouble() * 0.6;
            double z = pos.getZ() + 0.2 + random.nextDouble() * 0.6;
            world.addParticle(ParticleTypes.BUBBLE_COLUMN_UP, x, pos.getY() + 1.1, z, 0.0, 0.06, 0.0);
            if (random.nextInt(2) == 0) {
                world.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                        x, pos.getY() + waterTop + 0.95, z,
                        0.0, 0.025 + random.nextDouble() * 0.015, 0.0);
            }
        } else if (random.nextInt(4) == 0) {
            double x = pos.getX() + 0.25 + random.nextDouble() * 0.5;
            double z = pos.getZ() + 0.25 + random.nextDouble() * 0.5;
            world.addParticle(ParticleTypes.SMOKE, x, pos.getY() + 1.02, z, 0.0, 0.02, 0.0);
        }
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(HEATED);
    }
}
