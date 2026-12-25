package com.imperium.aeternum.client.render;

import com.imperium.aeternum.ImperiumMod;
import com.imperium.aeternum.combat.QuadrigaEntity;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoRenderer;

public class QuadrigaModel extends GeoModel<QuadrigaEntity> {
    @Override
    public Identifier getModelResource(QuadrigaEntity animatable, @Nullable GeoRenderer<QuadrigaEntity> renderer) {
        return ImperiumMod.id("geo/quadriga.geo.json");
    }

    @Override
    public Identifier getTextureResource(QuadrigaEntity animatable, @Nullable GeoRenderer<QuadrigaEntity> renderer) {
        return ImperiumMod.id("textures/entity/quadriga.png");
    }

    @Override
    public Identifier getAnimationResource(QuadrigaEntity animatable) {
        return ImperiumMod.id("animations/quadriga.animation.json");
    }
}
