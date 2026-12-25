package com.imperium.aeternum.client.map;

import com.imperium.aeternum.ImperiumMod;
import com.imperium.aeternum.map.PlayerMapData;
import com.imperium.aeternum.map.RegionCatalog;
import com.imperium.aeternum.map.RegionDefinition;
import com.imperium.aeternum.map.WorldMapNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

import java.util.*;

/**
 * Tabula Orbis — Interactive World-of-Warcraft-style Discoverable World Map GUI ([M]),
 * featuring a Fog-of-War exploration canvas (pan, zoom, right-click golden pins, hover tooltips)
 * and the 13-Region Imperium Atlas with Grand Explorer progress tracking.
 */
public class WorldMapScreen extends Screen {
    private static final Identifier MAP_BG = ImperiumMod.id("textures/gui/world_map_bg.png");
    private static final int TEX_W = 1024;
    private static final int TEX_H = 576;

    private static final int MIN_CELL_PX = 4;
    private static final int MAX_CELL_PX = 24;

    private WorldMapNetworking.SyncMapPayload data;
    private final Map<Long, String> cellLookup = new HashMap<>();
    private final Set<String> discoveredRegions = new HashSet<>();

    private int activeTab = 0; // 0 = Fog-of-War Map, 1 = 13-Region Imperium Atlas
    private double camCellX;
    private double camCellZ;
    private int cellPixels = 10;
    private boolean dragging = false;

    // Cached layout coordinates for mouse interaction
    private int panelX, panelY, panelW, panelH;
    private int mapX, mapY, mapW, mapH;

    public WorldMapScreen(WorldMapNetworking.SyncMapPayload data) {
        super(Text.translatable("gui.imperium.world_map.title"));
        this.data = data;
        this.camCellX = data.playerX() / (double) PlayerMapData.CELL_SIZE;
        this.camCellZ = data.playerZ() / (double) PlayerMapData.CELL_SIZE;
        rebuildLookups();
    }

    public void updateData(WorldMapNetworking.SyncMapPayload updated) {
        this.data = updated;
        rebuildLookups();
        this.clearChildren();
        this.init();
    }

    private void rebuildLookups() {
        cellLookup.clear();
        for (WorldMapNetworking.CellEntry cell : data.cells()) {
            cellLookup.put(PlayerMapData.packCell(cell.cellX(), cell.cellZ()), cell.biomeId());
        }
        discoveredRegions.clear();
        discoveredRegions.addAll(data.discoveredRegions());
    }

    private void computeLayout() {
        this.panelW = Math.min(464, this.width - 16);
        this.panelH = Math.min(272, this.height - 16);
        this.panelX = (this.width - panelW) / 2;
        this.panelY = (this.height - panelH) / 2;

        this.mapX = panelX + 14;
        this.mapY = panelY + 52;
        this.mapW = panelW - 28;
        this.mapH = panelH - 86;
    }

    @Override
    protected void init() {
        computeLayout();

        int tabW = (panelW - 36) / 2;
        int tabY = panelY + 28;

        ButtonWidget fogTab = ButtonWidget.builder(
                Text.literal((activeTab == 0 ? "▶ " : "") + "🗺️ Entdeckungskarte"),
                b -> {
                    activeTab = 0;
                    clearChildren();
                    init();
                }
        ).dimensions(panelX + 14, tabY, tabW, 20).build();
        fogTab.active = (activeTab != 0);
        addDrawableChild(fogTab);

        ButtonWidget atlasTab = ButtonWidget.builder(
                Text.literal((activeTab == 1 ? "▶ " : "") + "🏛️ Imperium-Atlas (" + discoveredRegions.size() + "/13)"),
                b -> {
                    activeTab = 1;
                    clearChildren();
                    init();
                }
        ).dimensions(panelX + 22 + tabW, tabY, tabW, 20).build();
        atlasTab.active = (activeTab != 1);
        addDrawableChild(atlasTab);

        int btnY = panelY + panelH - 27;
        if (activeTab == 0) {
            addDrawableChild(ButtonWidget.builder(Text.literal("−"), b -> adjustZoom(-2))
                    .dimensions(panelX + 14, btnY, 22, 18).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("+"), b -> adjustZoom(2))
                    .dimensions(panelX + 40, btnY, 22, 18).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("◎ Zentrieren"), b -> centerOnPlayer())
                    .dimensions(panelX + 68, btnY, 92, 18).build());
        }

        addDrawableChild(ButtonWidget.builder(Text.literal("Schließen"), b -> this.close())
                .dimensions(panelX + panelW - 94, btnY, 80, 18).build());
    }

    private void adjustZoom(int delta) {
        this.cellPixels = Math.max(MIN_CELL_PX, Math.min(MAX_CELL_PX, this.cellPixels + delta));
    }

    private void centerOnPlayer() {
        this.camCellX = data.playerX() / (double) PlayerMapData.CELL_SIZE;
        this.camCellZ = data.playerZ() / (double) PlayerMapData.CELL_SIZE;
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        this.renderBackground(ctx, mouseX, mouseY, delta);
        computeLayout();

        // Outer Imperial Gold border + High-DPI Gemini Nano Banana 3 World Map Parchment
        ctx.fill(panelX - 2, panelY - 2, panelX + panelW + 2, panelY + panelH + 2, 0xFFD4A838);
        ctx.drawTexture(RenderLayer::getGuiTextured, MAP_BG, panelX, panelY, 0.0f, 0.0f, panelW, panelH, TEX_W, TEX_H, TEX_W, TEX_H);
        ctx.fill(panelX + 6, panelY + 6, panelX + panelW - 6, panelY + panelH - 6, 0x9C1A140E);

        // Header
        int pct = (int) Math.round((discoveredRegions.size() * 100.0) / RegionCatalog.TOTAL_REGIONS);
        ctx.drawCenteredTextWithShadow(
                this.textRenderer,
                "🗺️ TABULA ORBIS — WELTKARTE DER ANTIKE  (" + discoveredRegions.size() + "/13 · " + pct + "%)",
                this.width / 2,
                panelY + 12,
                0xFFF4CE6A
        );

        if (activeTab == 0) {
            renderFogOfWarMap(ctx, mouseX, mouseY);
        } else {
            renderImperiumAtlas(ctx);
        }

        super.render(ctx, mouseX, mouseY, delta);

        // Render hover tooltip on top of widgets in Fog-of-War view
        if (activeTab == 0 && isInsideMap(mouseX, mouseY)) {
            renderMapHoverTooltip(ctx, mouseX, mouseY);
        }
    }

    private void renderFogOfWarMap(DrawContext ctx, int mouseX, int mouseY) {
        // Golden frame around map viewport
        ctx.fill(mapX - 1, mapY - 1, mapX + mapW + 1, mapY + mapH + 1, 0xFFC89D3C);

        ctx.enableScissor(mapX, mapY, mapX + mapW, mapY + mapH);

        // Undiscovered Fog-of-War antique parchment mist
        ctx.fill(mapX, mapY, mapX + mapW, mapY + mapH, 0xCC2A2018);

        double centerScreenX = mapX + mapW / 2.0;
        double centerScreenY = mapY + mapH / 2.0;

        // Subtle cartographic coordinate grid
        int gridStepCells = cellPixels < 8 ? 4 : 2;
        int minCellX = (int) Math.floor(camCellX - (mapW / 2.0) / cellPixels) - 1;
        int maxCellX = (int) Math.ceil(camCellX + (mapW / 2.0) / cellPixels) + 1;
        int minCellZ = (int) Math.floor(camCellZ - (mapH / 2.0) / cellPixels) - 1;
        int maxCellZ = (int) Math.ceil(camCellZ + (mapH / 2.0) / cellPixels) + 1;

        for (int gx = (minCellX / gridStepCells) * gridStepCells; gx <= maxCellX; gx += gridStepCells) {
            int sx = (int) Math.round(centerScreenX + (gx - camCellX) * cellPixels);
            if (sx >= mapX && sx < mapX + mapW) {
                ctx.fill(sx, mapY, sx + 1, mapY + mapH, 0x1FD8BA78);
            }
        }
        for (int gz = (minCellZ / gridStepCells) * gridStepCells; gz <= maxCellZ; gz += gridStepCells) {
            int sy = (int) Math.round(centerScreenY + (gz - camCellZ) * cellPixels);
            if (sy >= mapY && sy < mapY + mapH) {
                ctx.fill(mapX, sy, mapX + mapW, sy + 1, 0x1FD8BA78);
            }
        }

        // Render discovered 64x64 cells
        for (WorldMapNetworking.CellEntry cell : data.cells()) {
            int cx = cell.cellX();
            int cz = cell.cellZ();
            if (cx < minCellX || cx > maxCellX || cz < minCellZ || cz > maxCellZ) continue;

            int sx = (int) Math.floor(centerScreenX + (cx - camCellX) * cellPixels);
            int sy = (int) Math.floor(centerScreenY + (cz - camCellZ) * cellPixels);
            int ex = sx + cellPixels;
            int ey = sy + cellPixels;

            int color = RegionCatalog.colorForBiome(cell.biomeId());
            ctx.fill(sx, sy, ex, ey, color);

            // Delicate parchment cell contour when zoomed in
            if (cellPixels >= 6) {
                ctx.fill(sx, sy, ex, sy + 1, 0x281B120A);
                ctx.fill(sx, sy, sx + 1, ey, 0x281B120A);
            }
        }

        // Render golden waypoint pins
        for (WorldMapNetworking.PinEntry pin : data.pins()) {
            int px = (int) Math.round(centerScreenX + (pin.x() / (double) PlayerMapData.CELL_SIZE - camCellX) * cellPixels);
            int py = (int) Math.round(centerScreenY + (pin.z() / (double) PlayerMapData.CELL_SIZE - camCellZ) * cellPixels);
            if (px < mapX - 8 || px > mapX + mapW + 8 || py < mapY - 8 || py > mapY + mapH + 8) continue;

            // Golden diamond pin with dark outline
            ctx.fill(px - 3, py - 3, px + 4, py + 4, 0xFF1A120A);
            ctx.fill(px - 2, py - 2, px + 3, py + 3, 0xFFFFD84D);
            ctx.fill(px - 1, py - 1, px + 2, py + 2, 0xFFFFF2B0);

            if (cellPixels >= 8 && !pin.label().isEmpty()) {
                ctx.drawCenteredTextWithShadow(this.textRenderer, pin.label(), px, py - 12, 0xFFFFE58A);
            }
        }

        // Render player marker (Gold & Imperial Crimson directional arrow)
        int playerSx = (int) Math.round(centerScreenX + (data.playerX() / (double) PlayerMapData.CELL_SIZE - camCellX) * cellPixels);
        int playerSy = (int) Math.round(centerScreenY + (data.playerZ() / (double) PlayerMapData.CELL_SIZE - camCellZ) * cellPixels);
        renderPlayerArrow(ctx, playerSx, playerSy, data.playerYaw());

        // Subtle compass rose in top-right corner of viewport
        ctx.drawTextWithShadow(this.textRenderer, "N", mapX + mapW - 14, mapY + 4, 0xFFF4CE6A);

        // Legend / controls hint inside bottom-left of viewport
        String hint = "Ziehen: Schwenken | Rad: Zoom | Rechtsklick: Gold-Wegpunkt";
        ctx.fill(mapX + 4, mapY + mapH - 13, mapX + Math.min(mapW - 4, this.textRenderer.getWidth(hint) + 10), mapY + mapH - 2, 0x9916100A);
        ctx.drawTextWithShadow(this.textRenderer, hint, mapX + 7, mapY + mapH - 11, 0xFFD9CBA8);

        ctx.disableScissor();

        // Bottom info line next to buttons
        String posInfo = "Pos: (" + data.playerX() + ", " + data.playerZ() + ") · " + RegionCatalog.displayNameForBiome(data.currentBiomeId());
        ctx.drawTextWithShadow(this.textRenderer, posInfo, panelX + 168, panelY + panelH - 22, 0xFFEAE0C8);
    }

    private void renderPlayerArrow(DrawContext ctx, int cx, int cy, float yawDeg) {
        // Minecraft yaw: 0 = South (+Z), 90 = West (-X), 180 = North (-Z), 270 = East (+X)
        double rad = Math.toRadians(yawDeg);
        double dirX = -Math.sin(rad);
        double dirZ = Math.cos(rad);

        int tipX = cx + (int) Math.round(dirX * 6.0);
        int tipY = cy + (int) Math.round(dirZ * 6.0);

        // Outer gold halo
        ctx.fill(cx - 4, cy - 4, cx + 5, cy + 5, 0xAA1A0E08);
        ctx.fill(cx - 3, cy - 3, cx + 4, cy + 4, 0xFFFFD147);
        // Crimson inner core
        ctx.fill(cx - 2, cy - 2, cx + 3, cy + 3, 0xFFC92A2A);
        // Directional gold nose
        ctx.fill(tipX - 1, tipY - 1, tipX + 2, tipY + 2, 0xFFFFF0A6);
    }

    private void renderMapHoverTooltip(DrawContext ctx, int mouseX, int mouseY) {
        double centerScreenX = mapX + mapW / 2.0;
        double centerScreenY = mapY + mapH / 2.0;
        double worldCellX = camCellX + (mouseX - centerScreenX) / cellPixels;
        double worldCellZ = camCellZ + (mouseY - centerScreenY) / cellPixels;
        int cellX = (int) Math.floor(worldCellX);
        int cellZ = (int) Math.floor(worldCellZ);
        int blockX = (int) Math.floor(worldCellX * PlayerMapData.CELL_SIZE);
        int blockZ = (int) Math.floor(worldCellZ * PlayerMapData.CELL_SIZE);

        List<Text> lines = new ArrayList<>();
        String biomeId = cellLookup.get(PlayerMapData.packCell(cellX, cellZ));
        if (biomeId != null) {
            Optional<RegionDefinition> reg = RegionCatalog.byBiomeId(biomeId);
            if (reg.isPresent()) {
                RegionDefinition r = reg.get();
                lines.add(Text.literal("🏛️ " + r.displayName()).formatted(Formatting.GOLD, Formatting.BOLD));
                lines.add(Text.literal(r.subtitle()).formatted(Formatting.YELLOW));
                lines.add(Text.literal("Monument: " + r.signatureMonument() + " · Rang: " + r.recommendedRank()).formatted(Formatting.GRAY));
            } else {
                lines.add(Text.literal("🗺️ " + RegionCatalog.displayNameForBiome(biomeId)).formatted(Formatting.GOLD));
            }
            lines.add(Text.literal("Koordinaten: X=" + blockX + ", Z=" + blockZ).formatted(Formatting.AQUA));
            lines.add(Text.literal("Rechtsklick: Goldenen Wegpunkt setzen").formatted(Formatting.DARK_GRAY));
        } else {
            lines.add(Text.literal("🌫️ Unentdecktes Gebiet").formatted(Formatting.DARK_GRAY, Formatting.ITALIC));
            lines.add(Text.literal("Koordinaten: X=" + blockX + ", Z=" + blockZ).formatted(Formatting.GRAY));
        }

        // Mention any nearby waypoint pin
        for (WorldMapNetworking.PinEntry pin : data.pins()) {
            if (Math.abs(pin.x() - blockX) <= 48 && Math.abs(pin.z() - blockZ) <= 48) {
                lines.add(Text.literal("📍 Wegpunkt: " + pin.label() + " (" + pin.x() + ", " + pin.z() + ")")
                        .formatted(Formatting.GOLD));
                break;
            }
        }

        ctx.drawTooltip(this.textRenderer, lines, mouseX, mouseY);
    }

    private void renderImperiumAtlas(DrawContext ctx) {
        List<RegionDefinition> all = RegionCatalog.all();
        int colW = (mapW - 8) / 2;
        int rowH = 22;
        int leftCount = 7;

        for (int i = 0; i < all.size(); i++) {
            RegionDefinition reg = all.get(i);
            boolean discovered = discoveredRegions.contains(reg.biomeId());
            int col = i < leftCount ? 0 : 1;
            int row = i < leftCount ? i : (i - leftCount);

            int rx = mapX + col * (colW + 8);
            int ry = mapY + row * rowH;

            // Card background
            int bgColor = discovered ? 0xCC2C2316 : 0xAA1C1612;
            int borderColor = discovered ? 0xFFD4A838 : 0xFF4A3D30;
            ctx.fill(rx, ry, rx + colW, ry + rowH - 2, borderColor);
            ctx.fill(rx + 1, ry + 1, rx + colW - 1, ry + rowH - 3, bgColor);

            // Region color swatch
            int swatchColor = discovered ? reg.argbColor() : 0xFF332B24;
            ctx.fill(rx + 4, ry + 4, rx + 14, ry + rowH - 6, swatchColor);

            if (discovered) {
                String title = "✔ " + reg.displayName() + " (" + reg.recommendedRank() + ")";
                String sub = reg.faction() + " · " + reg.signatureMonument();
                ctx.drawTextWithShadow(this.textRenderer, trimToWidth(title, colW - 22), rx + 18, ry + 2, 0xFFF5D061);
                ctx.drawTextWithShadow(this.textRenderer, trimToWidth(sub, colW - 22), rx + 18, ry + 11, 0xFFD6CCB8);
            } else {
                ctx.drawTextWithShadow(this.textRenderer, "❓ Unentdecktes Gebiet", rx + 18, ry + 2, 0xFF8C7E6E);
                ctx.drawTextWithShadow(this.textRenderer, "Erkunde imperium:antiquitas!", rx + 18, ry + 11, 0xFF695E52);
            }
        }

        // Grand Explorer 100% progress bar at bottom of Atlas
        int barX = mapX;
        int barY = mapY + mapH - 24;
        int barW = mapW;
        int barH = 18;

        int found = discoveredRegions.size();
        int total = RegionCatalog.TOTAL_REGIONS;
        int fillW = (int) Math.round((barW - 4) * (Math.min(found, total) / (double) total));

        ctx.fill(barX, barY, barX + barW, barY + barH, 0xFFD4A838);
        ctx.fill(barX + 1, barY + 1, barX + barW - 1, barY + barH - 1, 0xFF1F1812);
        if (fillW > 0) {
            ctx.fill(barX + 2, barY + 2, barX + 2 + fillW, barY + barH - 2, found >= total ? 0xFF45A852 : 0xFFD4A032);
        }

        String progressText = found >= total
                ? "🏆 WELTENTDECKER DER ANTIKE ABGESCHLOSSEN! (13/13 · +500 Gloria & 5 Aurei)"
                : "🏆 Weltentdecker: " + found + "/" + total + " Regionen — Belohnung bei 100%: +500 Gloria & 5 Aurei";
        ctx.drawCenteredTextWithShadow(this.textRenderer, progressText, barX + barW / 2, barY + 5, 0xFFFFF4D1);
    }

    private String trimToWidth(String text, int maxWidth) {
        if (this.textRenderer.getWidth(text) <= maxWidth) return text;
        return this.textRenderer.trimToWidth(text, Math.max(8, maxWidth - 6)) + "…";
    }

    private boolean isInsideMap(double mx, double my) {
        return mx >= mapX && mx <= mapX + mapW && my >= mapY && my <= mapY + mapH;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (activeTab == 0 && isInsideMap(mouseX, mouseY)) {
            if (button == 0) {
                this.dragging = true;
                return true;
            }
            if (button == 1) {
                // Right-click on discovered cell places a golden waypoint pin!
                double centerScreenX = mapX + mapW / 2.0;
                double centerScreenY = mapY + mapH / 2.0;
                double worldCellX = camCellX + (mouseX - centerScreenX) / cellPixels;
                double worldCellZ = camCellZ + (mouseY - centerScreenY) / cellPixels;
                int cellX = (int) Math.floor(worldCellX);
                int cellZ = (int) Math.floor(worldCellZ);
                String biomeId = cellLookup.get(PlayerMapData.packCell(cellX, cellZ));
                if (biomeId != null) {
                    int blockX = (int) Math.floor(worldCellX * PlayerMapData.CELL_SIZE);
                    int blockZ = (int) Math.floor(worldCellZ * PlayerMapData.CELL_SIZE);
                    String label = RegionCatalog.displayNameForBiome(biomeId);
                    ClientPlayNetworking.send(new WorldMapNetworking.AddMapPinPayload(blockX, blockZ, label));
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0) {
            this.dragging = false;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (activeTab == 0 && dragging && button == 0) {
            this.camCellX -= deltaX / cellPixels;
            this.camCellZ -= deltaY / cellPixels;
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (activeTab == 0 && isInsideMap(mouseX, mouseY)) {
            adjustZoom(verticalAmount > 0 ? 2 : -2);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
