package com.imperium.aeternum.client.render;

import com.imperium.aeternum.ImperiumMod;
import com.imperium.aeternum.entity.WarElephantEntity;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class WarElephantModel extends GeoModel<WarElephantEntity> {
    @Override
    public Identifier getModelResource(WarElephantEntity animatable) {
        return ImperiumMod.id("geo/war_elephant.geo.json");
    }

    @Override
    public Identifier getTextureResource(WarElephantEntity animatable) {
        return ImperiumMod.id("textures/entity/war_elephant.png");
    }

    @Override
    public Identifier getAnimationResource(WarElephantEntity animatable) {
        return ImperiumMod.id("animations/war_elephant.animation.json");
    }
}
