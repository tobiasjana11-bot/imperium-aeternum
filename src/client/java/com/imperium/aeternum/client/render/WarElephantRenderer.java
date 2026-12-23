package com.imperium.aeternum.client.render;

import com.imperium.aeternum.entity.WarElephantEntity;
import net.minecraft.client.render.entity.EntityRendererFactory;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public class WarElephantRenderer extends GeoEntityRenderer<WarElephantEntity> {
    public WarElephantRenderer(EntityRendererFactory.Context renderManager) {
        super(renderManager, new WarElephantModel());
        this.shadowRadius = 1.85f;
        this.addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }
}
