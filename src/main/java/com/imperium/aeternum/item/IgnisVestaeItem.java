package com.imperium.aeternum.item;

import com.imperium.aeternum.registry.ModBlocks;
import com.imperium.aeternum.world.ImperiumDimension;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Ignis Vestae — Sacred Flame of Vesta.
 * - Right-click on Travertine: builds & ignites an Arcus Temporis (Roman Triumphal Arch Portal) to imperium:antiquitas!
 * - Sneak + Right-click anywhere: directly teleports between Overworld and the Ancient World!
 */
public class IgnisVestaeItem extends Item {
    public IgnisVestaeItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        World world = context.getWorld();
        BlockPos pos = context.getBlockPos();
        if (!world.isClient && world.getBlockState(pos).isOf(ModBlocks.TRAVERTINE)) {
            ImperiumDimension.buildTriumphalArchPortal(world, pos.up());
            if (context.getPlayer() != null) {
                context.getPlayer().playSound(SoundEvents.ITEM_FLINTANDSTEEL_USE, 1.0f, 1.0f);
                context.getPlayer().sendMessage(Text.literal("🔥 Der Arcus Temporis wurde entzündet! Tritt hindurch in die Antike Welt!").formatted(Formatting.GOLD), false);
            }
            return ActionResult.SUCCESS;
        }
        return ActionResult.PASS;
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        if (!world.isClient && user.isSneaking() && user instanceof ServerPlayerEntity serverPlayer) {
            ImperiumDimension.toggleAntiquitasDimension(serverPlayer);
            return ActionResult.SUCCESS;
        }
        return ActionResult.PASS;
    }
}
