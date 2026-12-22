package com.imperium.aeternum.client.render;

import com.imperium.aeternum.ImperiumMod;
import com.imperium.aeternum.entity.PrimusPalusEntity;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class PrimusPalusModel extends GeoModel<PrimusPalusEntity> {
    @Override
    public Identifier getModelResource(PrimusPalusEntity animatable) {
        return ImperiumMod.id("geo/primus_palus.geo.json");
    }

    @Override
    public Identifier getTextureResource(PrimusPalusEntity animatable) {
        return ImperiumMod.id("textures/entity/primus_palus.png");
    }

    @Override
    public Identifier getAnimationResource(PrimusPalusEntity animatable) {
        return ImperiumMod.id("animations/primus_palus.animation.json");
    }
}
