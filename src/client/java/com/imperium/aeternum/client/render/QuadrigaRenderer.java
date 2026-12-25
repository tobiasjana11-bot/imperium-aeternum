package com.imperium.aeternum.client.render;

import com.imperium.aeternum.combat.QuadrigaEntity;
import net.minecraft.client.render.entity.EntityRendererFactory;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public class QuadrigaRenderer extends GeoEntityRenderer<QuadrigaEntity> {
    public QuadrigaRenderer(EntityRendererFactory.Context renderManager) {
        super(renderManager, new QuadrigaModel());
        this.shadowRadius = 1.15f;
        this.addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }
}
