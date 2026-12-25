package com.imperium.aeternum.client.render;

import com.imperium.aeternum.combat.ArenaLionEntity;
import net.minecraft.client.render.entity.EntityRendererFactory;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public class ArenaLionRenderer extends GeoEntityRenderer<ArenaLionEntity> {
    public ArenaLionRenderer(EntityRendererFactory.Context renderManager) {
        super(renderManager, new ArenaLionModel());
        this.shadowRadius = 0.7f;
        this.addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }
}
