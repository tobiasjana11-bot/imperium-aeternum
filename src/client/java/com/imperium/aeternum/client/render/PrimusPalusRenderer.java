package com.imperium.aeternum.client.render;

import com.imperium.aeternum.entity.PrimusPalusEntity;
import net.minecraft.client.render.entity.EntityRendererFactory;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class PrimusPalusRenderer extends GeoEntityRenderer<PrimusPalusEntity> {
    public PrimusPalusRenderer(EntityRendererFactory.Context renderManager) {
        super(renderManager, new PrimusPalusModel());
        this.shadowRadius = 0.7f;
    }
}
