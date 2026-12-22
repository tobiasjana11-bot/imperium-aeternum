package com.imperium.aeternum.client.render;

import com.imperium.aeternum.ImperiumMod;
import com.imperium.aeternum.entity.PrimusPalusEntity;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoRenderer;

public class PrimusPalusModel extends GeoModel<PrimusPalusEntity> {
    @Override
    public Identifier getModelResource(PrimusPalusEntity animatable, @Nullable GeoRenderer<PrimusPalusEntity> renderer) {
        return ImperiumMod.id("geo/primus_palus.geo.json");
    }

    @Override
    public Identifier getTextureResource(PrimusPalusEntity animatable, @Nullable GeoRenderer<PrimusPalusEntity> renderer) {
        return ImperiumMod.id("textures/entity/primus_palus.png");
    }

    @Override
    public Identifier getAnimationResource(PrimusPalusEntity animatable) {
        return ImperiumMod.id("animations/primus_palus.animation.json");
    }
}
