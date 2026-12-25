package com.imperium.aeternum.client.render;

import com.imperium.aeternum.ImperiumMod;
import com.imperium.aeternum.entity.FactionWarriorEntity;
import com.imperium.aeternum.item.PilumItem;
import net.minecraft.client.render.entity.BipedEntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.feature.ArmorFeatureRenderer;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import net.minecraft.item.BowItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ShieldItem;
import net.minecraft.util.Arm;
import net.minecraft.util.Identifier;

/**
 * Minecraft 1.21.4 BipedEntityRenderer for all humanoid faction warriors & arena fighters.
 * Registers ArmorFeatureRenderer with EquipmentRenderer so all 12 historical 1.21.4 armor sets render visibly!
 */
public class FactionWarriorRenderer extends BipedEntityRenderer<FactionWarriorEntity, BipedEntityRenderState, BipedEntityModel<BipedEntityRenderState>> {
    private final Identifier texture;

    public FactionWarriorRenderer(EntityRendererFactory.Context ctx, String textureName) {
        super(ctx, new BipedEntityModel<>(ctx.getPart(EntityModelLayers.PLAYER)), 0.5f);
        this.texture = ImperiumMod.id("textures/entity/" + textureName + ".png");
        this.addFeature(new ArmorFeatureRenderer<>(
                this,
                new BipedEntityModel<>(ctx.getPart(EntityModelLayers.PLAYER_INNER_ARMOR)),
                new BipedEntityModel<>(ctx.getPart(EntityModelLayers.PLAYER_OUTER_ARMOR)),
                ctx.getEquipmentRenderer()
        ));
    }

    @Override
    protected BipedEntityModel.ArmPose getArmPose(FactionWarriorEntity entity, Arm arm) {
        ItemStack stack = arm == entity.getMainArm() ? entity.getMainHandStack() : entity.getOffHandStack();
        if (stack.isEmpty()) {
            return BipedEntityModel.ArmPose.EMPTY;
        }
        if (entity.isAttacking()) {
            if (stack.getItem() instanceof BowItem) {
                return BipedEntityModel.ArmPose.BOW_AND_ARROW;
            }
            if (stack.getItem() instanceof PilumItem && arm == entity.getMainArm()) {
                return BipedEntityModel.ArmPose.THROW_SPEAR;
            }
        }
        if (entity.isBlocking() && stack.getItem() instanceof ShieldItem) {
            return BipedEntityModel.ArmPose.BLOCK;
        }
        return BipedEntityModel.ArmPose.ITEM;
    }

    @Override
    public BipedEntityRenderState createRenderState() {
        return new BipedEntityRenderState();
    }

    @Override
    public Identifier getTexture(BipedEntityRenderState state) {
        return texture;
    }
}

