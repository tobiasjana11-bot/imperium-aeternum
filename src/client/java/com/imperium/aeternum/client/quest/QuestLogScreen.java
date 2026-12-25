package com.imperium.aeternum.client.quest;

import com.imperium.aeternum.ImperiumMod;
import com.imperium.aeternum.map.WorldMapNetworking;
import com.imperium.aeternum.quest.*;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.List;

/**
 * World-of-Warcraft-inspired Roman Quest Log & Tutorial Campaign GUI ([L] Tabula Missionum),
 * rendered over the High-DPI Gemini Nano Banana 3 parchment-and-Orichalcum tablet.
 */
public class QuestLogScreen extends Screen {
    private static final Identifier BG_TEX = ImperiumMod.id("textures/gui/quest_log_bg.png");
    private static final int TEX_W = 1024;
    private static final int TEX_H = 576;

    private PlayerQuestData data;
    private QuestCategory selectedCategory = QuestCategory.CAMPAIGN;
    private String selectedQuestId = QuestCatalog.starterCampaignId();
    private int scrollOffset = 0;

    public QuestLogScreen(PlayerQuestData data) {
        super(Text.literal("Tabula Missionum — Quests & Kampagne"));
        this.data = data;
        if (!data.getTrackedQuestId().isEmpty()) {
            this.selectedQuestId = data.getTrackedQuestId();
            QuestDefinition def = QuestCatalog.byId(this.selectedQuestId);
            if (def != null) this.selectedCategory = def.category();
        }
    }

    public void updateData(PlayerQuestData updated) {
        this.data = updated;
        this.clearChildren();
        this.init();
    }

    @Override
    protected void init() {
        int panelW = Math.min(448, this.width - 16);
        int panelH = Math.min(256, this.height - 20);
        int x0 = (this.width - panelW) / 2;
        int y0 = (this.height - panelH) / 2;

        // Top category tabs (Campaign / Side / Repeatable)
        int tabW = 92;
        int tabStartX = x0 + 22;
        int tabY = y0 + 22;
        QuestCategory[] cats = QuestCategory.values();
        for (int i = 0; i < cats.length; i++) {
            QuestCategory cat = cats[i];
            String prefix = (cat == selectedCategory) ? "▶ " : "";
            ButtonWidget tab = ButtonWidget.builder(Text.literal(prefix + cat.displayName), b -> {
                selectedCategory = cat;
                scrollOffset = 0;
                List<QuestDefinition> list = QuestCatalog.byCategory(cat);
                if (!list.isEmpty()) selectedQuestId = list.get(0).id();
                clearChildren();
                init();
            }).dimensions(tabStartX + i * (tabW + 4), tabY, tabW, 18).build();
            addDrawableChild(tab);
        }

        // Shortcut button to WoW World Map [M]
        addDrawableChild(ButtonWidget.builder(Text.literal("🗺️ Karte [M]"), b ->
                ClientPlayNetworking.send(new WorldMapNetworking.RequestMapPayload(true)))
                .dimensions(x0 + panelW - 96, tabY, 76, 18).build());

        // Left column: Quest list (up to 6 visible rows + scroll arrows)
        List<QuestDefinition> list = QuestCatalog.byCategory(selectedCategory);
        if (list.stream().noneMatch(q -> q.id().equals(selectedQuestId)) && !list.isEmpty()) {
            selectedQuestId = list.get(0).id();
        }
        int leftX = x0 + 20;
        int leftW = (panelW / 2) - 30;
        int rowY = y0 + 48;
        int maxVisible = 6;
        int maxOffset = Math.max(0, list.size() - maxVisible);
        if (scrollOffset > maxOffset) scrollOffset = maxOffset;

        for (int i = 0; i < Math.min(maxVisible, list.size() - scrollOffset); i++) {
            QuestDefinition q = list.get(scrollOffset + i);
            String badge;
            if (data.isReadyToClaim(q.id())) {
                badge = "✔ ";
            } else if (data.isActive(q.id())) {
                badge = q.id().equals(data.getTrackedQuestId()) ? "★ " : "● ";
            } else if (data.isCompleted(q.id()) && q.category() != QuestCategory.REPEATABLE) {
                badge = "✓ ";
            } else if (data.isAvailable(q)) {
                badge = "[!] ";
            } else {
                badge = "🔒 ";
            }
            String shortTitle = q.title().length() > 23 ? q.title().substring(0, 22) + "…" : q.title();
            ButtonWidget qBtn = ButtonWidget.builder(Text.literal(badge + shortTitle), b -> {
                selectedQuestId = q.id();
                clearChildren();
                init();
            }).dimensions(leftX, rowY + i * 24, leftW, 20).build();
            addDrawableChild(qBtn);
        }

        if (list.size() > maxVisible) {
            ButtonWidget up = ButtonWidget.builder(Text.literal("▲"), b -> {
                if (scrollOffset > 0) { scrollOffset--; clearChildren(); init(); }
            }).dimensions(leftX, y0 + panelH - 30, 36, 16).build();
            up.active = scrollOffset > 0;
            addDrawableChild(up);

            ButtonWidget down = ButtonWidget.builder(Text.literal("▼"), b -> {
                if (scrollOffset < maxOffset) { scrollOffset++; clearChildren(); init(); }
            }).dimensions(leftX + 42, y0 + panelH - 30, 36, 16).build();
            down.active = scrollOffset < maxOffset;
            addDrawableChild(down);
        }

        // Right column: Contextual Action Buttons (Claim / Accept / Track)
        QuestDefinition sel = QuestCatalog.byId(selectedQuestId);
        int rightX = x0 + (panelW / 2) + 12;
        int rightW = (panelW / 2) - 32;
        int actY = y0 + panelH - 32;
        if (sel != null) {
            if (data.isReadyToClaim(sel.id())) {
                addDrawableChild(ButtonWidget.builder(Text.literal("🏆 Belohnung einfordern!"), b ->
                        ClientPlayNetworking.send(new QuestNetworking.QuestActionPayload("CLAIM", sel.id())))
                        .dimensions(rightX, actY, rightW, 20).build());
            } else if (data.isAvailable(sel)) {
                addDrawableChild(ButtonWidget.builder(Text.literal("📜 Quest annehmen"), b ->
                        ClientPlayNetworking.send(new QuestNetworking.QuestActionPayload("ACCEPT", sel.id())))
                        .dimensions(rightX, actY, rightW, 20).build());
            } else if (data.isActive(sel.id())) {
                boolean tracked = sel.id().equals(data.getTrackedQuestId());
                ButtonWidget trackBtn = ButtonWidget.builder(
                        Text.literal(tracked ? "📌 Aktiv im HUD verfolgt" : "📌 Im HUD verfolgen"),
                        b -> ClientPlayNetworking.send(new QuestNetworking.QuestActionPayload("TRACK", sel.id())))
                        .dimensions(rightX, actY, rightW, 20).build();
                trackBtn.active = !tracked;
                addDrawableChild(trackBtn);
            }
        }
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        this.renderBackground(ctx, mouseX, mouseY, delta);

        int panelW = Math.min(448, this.width - 16);
        int panelH = Math.min(256, this.height - 20);
        int x0 = (this.width - panelW) / 2;
        int y0 = (this.height - panelH) / 2;

        // High-DPI Gemini Nano Banana 3 WoW Quest Tablet
        ctx.fill(x0 - 2, y0 - 2, x0 + panelW + 2, y0 + panelH + 2, 0xFFD4A838);
        ctx.drawTexture(RenderLayer::getGuiTextured, BG_TEX, x0, y0, 0.0f, 0.0f, panelW, panelH, TEX_W, TEX_H, TEX_W, TEX_H);

        // Header title
        ctx.drawCenteredTextWithShadow(this.textRenderer, "📜 TABULA MISSIONUM — Kampagne & Quests", this.width / 2, y0 + 8, 0xFFF7D77E);

        // Right column details
        QuestDefinition sel = QuestCatalog.byId(selectedQuestId);
        int rightX = x0 + (panelW / 2) + 12;
        int rightW = (panelW / 2) - 32;
        if (sel != null) {
            int cy = y0 + 48;
            ctx.drawTextWithShadow(this.textRenderer, sel.title(), rightX, cy, sel.category().color);
            cy += 13;

            // Story flavor text (wrapped)
            List<OrderedText> storyLines = this.textRenderer.wrapLines(Text.literal(sel.story()), rightW);
            for (int i = 0; i < Math.min(4, storyLines.size()); i++) {
                ctx.drawTextWithShadow(this.textRenderer, storyLines.get(i), rightX, cy, 0xFFEAE0CE);
                cy += 10;
            }
            cy += 5;

            // Tutorial Hint Box
            ctx.drawTextWithShadow(this.textRenderer, "💡 Anleitung:", rightX, cy, 0xFFF2C85B);
            cy += 10;
            List<OrderedText> hintLines = this.textRenderer.wrapLines(Text.literal(sel.tutorialHint()), rightW);
            for (int i = 0; i < Math.min(3, hintLines.size()); i++) {
                ctx.drawTextWithShadow(this.textRenderer, hintLines.get(i), rightX, cy, 0xFFCFE6FF);
                cy += 10;
            }
            cy += 6;

            // Progress bar
            int prog = data.isCompleted(sel.id()) && !data.isActive(sel.id()) ? sel.targetCount() : data.getProgress(sel.id());
            ctx.drawTextWithShadow(this.textRenderer, "🎯 " + sel.objectiveText() + " (" + prog + "/" + sel.targetCount() + ")", rightX, cy, 0xFFFFFFFF);
            cy += 11;
            int barW = rightW;
            ctx.fill(rightX, cy, rightX + barW, cy + 7, 0xFF14100C);
            int fillW = (int) (barW * Math.min(1.0f, prog / (float) Math.max(1, sel.targetCount())));
            ctx.fill(rightX, cy, rightX + fillW, cy + 7, prog >= sel.targetCount() ? 0xFF47C96B : 0xFFE5B84B);
            cy += 12;

            // Reward preview
            ctx.drawTextWithShadow(this.textRenderer, "🎁 Belohnung:", rightX, cy, 0xFFF7D77E);
            cy += 10;
            List<OrderedText> rewLines = this.textRenderer.wrapLines(Text.literal(sel.rewardSummary()), rightW);
            for (int i = 0; i < Math.min(2, rewLines.size()); i++) {
                ctx.drawTextWithShadow(this.textRenderer, rewLines.get(i), rightX, cy, 0xFF9BE6A8);
                cy += 10;
            }
        }

        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
