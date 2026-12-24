package com.imperium.aeternum.client.gui;

import com.imperium.aeternum.config.ImperiumConfig;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/**
 * In-game Roman Settings Screen for ImperiumConfig (opened via [O] or Codex Imperii / Cursus Honorum).
 */
public class ImperiumConfigScreen extends Screen {
    private final Screen parent;

    public ImperiumConfigScreen(Screen parent) {
        super(Text.literal("IMPERIUM: AETERNUM — Einstellungen"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        ImperiumConfig cfg = ImperiumConfig.get();
        int cx = this.width / 2;
        int w = 260;

        addDrawableChild(ButtonWidget.builder(
                Text.literal("Gloria-XP Multiplikator: " + String.format("%.1fx", cfg.gloriaXpMultiplier)),
                b -> {
                    cfg.gloriaXpMultiplier = cfg.gloriaXpMultiplier >= 3.0 ? 0.5 : cfg.gloriaXpMultiplier + 0.5;
                    cfg.save();
                    clearChildren(); init();
                }).dimensions(cx - w / 2, 58, w, 22).build());

        addDrawableChild(ButtonWidget.builder(
                Text.literal("Arena Extra-Gegner pro Welle: +" + cfg.arenaExtraMobs),
                b -> {
                    cfg.arenaExtraMobs = (cfg.arenaExtraMobs + 1) % 6;
                    cfg.save();
                    clearChildren(); init();
                }).dimensions(cx - w / 2, 86, w, 22).build());

        addDrawableChild(ButtonWidget.builder(
                Text.literal("Fraktionskriege (SPQR vs Feinde): " + (cfg.enableFactionWarfare ? "AN" : "AUS")),
                b -> {
                    cfg.enableFactionWarfare = !cfg.enableFactionWarfare;
                    cfg.save();
                    clearChildren(); init();
                }).dimensions(cx - w / 2, 114, w, 22).build());

        addDrawableChild(ButtonWidget.builder(
                Text.literal("Eigene Römische .ogg-Sounds: " + (cfg.enableCustomSounds ? "AN" : "AUS")),
                b -> {
                    cfg.enableCustomSounds = !cfg.enableCustomSounds;
                    cfg.save();
                    clearChildren(); init();
                }).dimensions(cx - w / 2, 142, w, 22).build());

        addDrawableChild(ButtonWidget.builder(
                Text.literal("Starter-Codex beim Join: " + (cfg.giveStarterCodex ? "AN" : "AUS")),
                b -> {
                    cfg.giveStarterCodex = !cfg.giveStarterCodex;
                    cfg.save();
                    clearChildren(); init();
                }).dimensions(cx - w / 2, 170, w, 22).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("✔ Speichern & Zurück"), b -> {
            cfg.save();
            if (this.client != null) this.client.setScreen(parent);
        }).dimensions(cx - 80, 206, 160, 22).build());
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        this.renderBackground(ctx, mouseX, mouseY, delta);
        int pw = 310, ph = 220;
        int x0 = (this.width - pw) / 2;
        int y0 = 20;
        ctx.fill(x0 - 2, y0 - 2, x0 + pw + 2, y0 + ph + 2, 0xFFD8A838);
        ctx.fill(x0, y0, x0 + pw, y0 + ph, 0xF0221A14);
        ctx.drawCenteredTextWithShadow(this.textRenderer, "⚙ IMPERIUM: AETERNUM — Einstellungen", this.width / 2, y0 + 12, 0xFFF7D77E);
        ctx.drawCenteredTextWithShadow(this.textRenderer, "Gespeichert in config/imperium_aeternum.json", this.width / 2, y0 + 26, 0xFFB9AE9D);
        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
