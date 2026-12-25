package com.imperium.aeternum.client.render;

import com.imperium.aeternum.ImperiumMod;
import com.imperium.aeternum.combat.ArenaLionEntity;
import com.imperium.aeternum.combat.CombatContent;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.render.entity.FlyingItemEntityRenderer;
import net.minecraft.entity.EntityType;

/**
 * Client renderer registration entrypoint for MARS v2.0.0 3D projectiles, Roman Quadriga chariot, and Arena Lion.
 */
public final class CombatClientInit {
    private CombatClientInit() {
    }

    public static void initializeClient() {
        EntityRendererRegistry.register(CombatContent.PILUM_PROJECTILE, FlyingItemEntityRenderer::new);
        EntityRendererRegistry.register(CombatContent.RETE_PROJECTILE, FlyingItemEntityRenderer::new);
        EntityRendererRegistry.register(CombatContent.QUADRIGA, QuadrigaRenderer::new);
        ImperiumMod.LOGGER.info("Registered MARS v2.0.0 3D projectile & Quadriga client renderers.");
    }

    public static void registerLionRenderer(EntityType<ArenaLionEntity> lionEntityType) {
        EntityRendererRegistry.register(lionEntityType, ArenaLionRenderer::new);
    }
}
