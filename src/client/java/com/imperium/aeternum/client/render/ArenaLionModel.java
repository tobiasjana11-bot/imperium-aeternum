package com.imperium.aeternum.client.render;

import com.imperium.aeternum.ImperiumMod;
import com.imperium.aeternum.combat.ArenaLionEntity;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoRenderer;

public class ArenaLionModel extends GeoModel<ArenaLionEntity> {
    @Override
    public Identifier getModelResource(ArenaLionEntity animatable, @Nullable GeoRenderer<ArenaLionEntity> renderer) {
        return ImperiumMod.id("geo/arena_lion.geo.json");
    }

    @Override
    public Identifier getTextureResource(ArenaLionEntity animatable, @Nullable GeoRenderer<ArenaLionEntity> renderer) {
        return ImperiumMod.id("textures/entity/arena_lion.png");
    }

    @Override
    public Identifier getAnimationResource(ArenaLionEntity animatable) {
        return ImperiumMod.id("animations/arena_lion.animation.json");
    }
}
