package com.imperium.aeternum.client.map;

import com.imperium.aeternum.map.RegionCatalog;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.biome.Biome;

/**
 * Renders two non-intrusive WoW-style HUD elements:
 *  A) Epic centered Zone Discovery Banner ("ENTDECKT: <Zone>") fading over 4.5 seconds.
 *  B) Compact top-left Zone & Compass Bar (kept clear of the top-right Quest Tracker!).
 */
public final class ZoneBannerHudOverlay implements HudRenderCallback {
    private static final long BANNER_DURATION_MS = 4500L;
    private static final long FADE_IN_MS = 500L;
    private static final long FADE_OUT_MS = 800L;

    private static String activeTitle = null;
    private static String activeSubtitle = null;
    private static int activeGloria = 0;
    private static int activeDiscovered = 0;
    private static int activeTotal = RegionCatalog.TOTAL_REGIONS;
    private static long bannerStartMs = 0L;

    public static void showDiscoveryBanner(
            String title,
            String subtitle,
            int gloriaAwarded,
            int discoveredCount,
            int totalRegions
    ) {
        activeTitle = title;
        activeSubtitle = subtitle;
        activeGloria = gloriaAwarded;
        activeDiscovered = discoveredCount;
        activeTotal = totalRegions;
        bannerStartMs = System.currentTimeMillis();
    }

    @Override
    public void onHudRender(DrawContext ctx, RenderTickCounter tickCounter) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null || mc.player == null || mc.world == null || mc.options.hudHidden) {
            return;
        }

        TextRenderer tr = mc.textRenderer;
        if (!mc.getDebugHud().shouldShowDebugHud()) {
            renderTopLeftCompassBar(ctx, mc, tr);
        }
        renderDiscoveryBanner(ctx, mc, tr);
    }

    private void renderTopLeftCompassBar(DrawContext ctx, MinecraftClient mc, TextRenderer tr) {
        BlockPos pos = mc.player.getBlockPos();
        RegistryEntry<Biome> biomeEntry = mc.world.getBiome(pos);
        String biomeId = biomeEntry.getKey()
                .map(k -> k.getValue().toString())
                .orElse("minecraft:plains");
        String zoneName = RegionCatalog.displayNameForBiome(biomeId);
        String dir = compassDirection(mc.player.getYaw());

        String text = "🧭 " + dir + "  |  " + zoneName + "  (" + pos.getX() + ", " + pos.getZ() + ")  [M] Karte";
        int w = tr.getWidth(text) + 12;
        int x = 8;
        int y = 8;

        // Subtle imperial parchment & gold border pill in top-left corner
        ctx.fill(x - 1, y - 1, x + w + 1, y + 15, 0xB8C99E3A);
        ctx.fill(x, y, x + w, y + 14, 0xB818120C);
        ctx.drawTextWithShadow(tr, text, x + 6, y + 3, 0xFFF3E4C2);
    }

    private void renderDiscoveryBanner(DrawContext ctx, MinecraftClient mc, TextRenderer tr) {
        if (activeTitle == null) return;

        long elapsed = System.currentTimeMillis() - bannerStartMs;
        if (elapsed >= BANNER_DURATION_MS) {
            activeTitle = null;
            return;
        }

        float alpha;
        if (elapsed < FADE_IN_MS) {
            alpha = elapsed / (float) FADE_IN_MS;
        } else if (elapsed > BANNER_DURATION_MS - FADE_OUT_MS) {
            alpha = (BANNER_DURATION_MS - elapsed) / (float) FADE_OUT_MS;
        } else {
            alpha = 1.0f;
        }
        alpha = Math.max(0.02f, Math.min(1.0f, alpha));

        int aText = ((int) (alpha * 255.0f)) << 24;
        int aBg = ((int) (alpha * 170.0f)) << 24;
        int aLine = ((int) (alpha * 235.0f)) << 24;

        int screenW = mc.getWindow().getScaledWidth();
        int centerX = screenW / 2;
        int topY = 44;

        String titleLine = "ENTDECKT: " + activeTitle;
        String subLine = activeSubtitle + "  ·  +" + activeGloria + " Gloria";
        String countLine = "Tabula Orbis: " + activeDiscovered + "/" + activeTotal + " Regionen";

        int boxW = Math.max(220, Math.max(tr.getWidth(titleLine) + 40, tr.getWidth(subLine) + 32));
        int boxH = 44;
        int leftX = centerX - boxW / 2;

        // Translucent dark imperial backdrop + golden ornamental divider lines
        ctx.fill(leftX, topY, leftX + boxW, topY + boxH, aBg | 0x16110B);
        ctx.fill(leftX + 10, topY, leftX + boxW - 10, topY + 2, aLine | 0xE6B948);
        ctx.fill(leftX + 10, topY + boxH - 2, leftX + boxW - 10, topY + boxH, aLine | 0xE6B948);

        ctx.drawCenteredTextWithShadow(tr, titleLine, centerX, topY + 7, aText | 0xFFD966);
        ctx.drawCenteredTextWithShadow(tr, subLine, centerX, topY + 20, aText | 0xF2E6CC);
        ctx.drawCenteredTextWithShadow(tr, countLine, centerX, topY + 32, aText | 0xCBB994);
    }

    /**
     * Converts Minecraft player yaw to German 8-way cardinal compass abbreviation.
     */
    public static String compassDirection(float yaw) {
        // Minecraft yaw: 0=S, 90=W, 180=N, 270=O
        float normalized = ((yaw % 360.0f) + 360.0f) % 360.0f;
        int sector = Math.round(normalized / 45.0f) % 8;
        return switch (sector) {
            case 0 -> "S";
            case 1 -> "SW";
            case 2 -> "W";
            case 3 -> "NW";
            case 4 -> "N";
            case 5 -> "NO";
            case 6 -> "O";
            case 7 -> "SO";
            default -> "N";
        };
    }
}
