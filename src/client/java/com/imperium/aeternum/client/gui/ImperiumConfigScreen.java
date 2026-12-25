package com.imperium.aeternum.client.gui;

import com.imperium.aeternum.ImperiumMod;
import com.imperium.aeternum.config.ImperiumConfig;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/**
 * In-game Roman Tabula Cerata Settings Screen for ImperiumConfig (opened via [O] or Codex Imperii / Cursus Honorum),
 * backed by a High-DPI Gemini Nano Banana 3 carved bronze-and-walnut wax tablet texture.
 */
public class ImperiumConfigScreen extends Screen {
    private static final Identifier WAX_TABLET_BG = ImperiumMod.id("textures/gui/config_tablet.png");
    private static final int TEX_W = 1024;
    private static final int TEX_H = 768;

    private final Screen parent;

    public ImperiumConfigScreen(Screen parent) {
        super(Text.literal("IMPERIUM: AETERNUM — Einstellungen"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        ImperiumConfig cfg = ImperiumConfig.get();
        int cx = this.width / 2;
        int w = 244;

        addDrawableChild(ButtonWidget.builder(
                Text.literal("Gloria-XP Multiplikator: " + String.format("%.1fx", cfg.gloriaXpMultiplier)),
                b -> {
                    cfg.gloriaXpMultiplier = cfg.gloriaXpMultiplier >= 3.0 ? 0.5 : cfg.gloriaXpMultiplier + 0.5;
                    cfg.save();
                    clearChildren(); init();
                }).dimensions(cx - w / 2, 60, w, 21).build());

        addDrawableChild(ButtonWidget.builder(
                Text.literal("Arena Extra-Gegner pro Welle: +" + cfg.arenaExtraMobs),
                b -> {
                    cfg.arenaExtraMobs = (cfg.arenaExtraMobs + 1) % 6;
                    cfg.save();
                    clearChildren(); init();
                }).dimensions(cx - w / 2, 86, w, 21).build());

        addDrawableChild(ButtonWidget.builder(
                Text.literal("Fraktionskriege (SPQR vs Feinde): " + (cfg.enableFactionWarfare ? "AN" : "AUS")),
                b -> {
                    cfg.enableFactionWarfare = !cfg.enableFactionWarfare;
                    cfg.save();
                    clearChildren(); init();
                }).dimensions(cx - w / 2, 112, w, 21).build());

        addDrawableChild(ButtonWidget.builder(
                Text.literal("Eigene Römische .ogg-Sounds: " + (cfg.enableCustomSounds ? "AN" : "AUS")),
                b -> {
                    cfg.enableCustomSounds = !cfg.enableCustomSounds;
                    cfg.save();
                    clearChildren(); init();
                }).dimensions(cx - w / 2, 138, w, 21).build());

        addDrawableChild(ButtonWidget.builder(
                Text.literal("Starter-Codex beim Join: " + (cfg.giveStarterCodex ? "AN" : "AUS")),
                b -> {
                    cfg.giveStarterCodex = !cfg.giveStarterCodex;
                    cfg.save();
                    clearChildren(); init();
                }).dimensions(cx - w / 2, 164, w, 21).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("✔ Speichern & Zurück"), b -> {
            cfg.save();
            if (this.client != null) this.client.setScreen(parent);
        }).dimensions(cx - 80, 196, 160, 20).build());
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        this.renderBackground(ctx, mouseX, mouseY, delta);
        int pw = 330, ph = 228;
        int x0 = (this.width - pw) / 2;
        int y0 = 14;
        ctx.fill(x0 - 2, y0 - 2, x0 + pw + 2, y0 + ph + 2, 0xFFD8A838);
        ctx.drawTexture(RenderLayer::getGuiTextured, WAX_TABLET_BG, x0, y0, 0.0f, 0.0f, pw, ph, TEX_W, TEX_H, TEX_W, TEX_H);
        ctx.drawCenteredTextWithShadow(this.textRenderer, "⚙ TABULA CERATA — Einstellungen", this.width / 2, y0 + 22, 0xFFF7D77E);
        ctx.drawCenteredTextWithShadow(this.textRenderer, "config/imperium_aeternum.json", this.width / 2, y0 + 35, 0xFFC8BCA8);
        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}

