package com.imperium.aeternum.client.render;

import com.imperium.aeternum.entity.WarElephantEntity;
import net.minecraft.client.render.entity.EntityRendererFactory;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class WarElephantRenderer extends GeoEntityRenderer<WarElephantEntity> {
    public WarElephantRenderer(EntityRendererFactory.Context renderManager) {
        super(renderManager, new WarElephantModel());
        this.shadowRadius = 1.6f;
    }
}
