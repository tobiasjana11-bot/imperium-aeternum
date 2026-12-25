package com.imperium.aeternum.client.gui;

import com.imperium.aeternum.ImperiumMod;
import com.imperium.aeternum.network.ImperiumNetworking;
import com.imperium.aeternum.talent.CursusHonorumData;
import com.imperium.aeternum.talent.TalentNode;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

import java.util.List;

/**
 * Roman Marble & Gold Cursus Honorum Talent Tree GUI (opened with [K] or Tabula Honorum),
 * rendered over a High-DPI Gemini Nano Banana 3 carved marble & Orichalcum tablet.
 */
public class CursusHonorumScreen extends Screen {
    private static final Identifier TABLET_BG = ImperiumMod.id("textures/gui/cursus_honorum_bg.png");
    private static final int TEX_W = 1024;
    private static final int TEX_H = 576;

    private CursusHonorumData data;

    public CursusHonorumScreen(CursusHonorumData data) {
        super(Text.translatable("gui.imperium.cursus_honorum.title"));
        this.data = data;
    }

    public void updateData(CursusHonorumData updated) {
        this.data = updated;
        this.clearChildren();
        this.init();
    }

    @Override
    protected void init() {
        int panelW = Math.min(440, this.width - 16);
        int startX = (this.width - panelW) / 2;
        int colW = (panelW - 44) / 3;
        int startY = 66;

        TalentNode.Branch[] branches = TalentNode.Branch.values();
        for (int b = 0; b < branches.length; b++) {
            List<TalentNode> nodes = TalentNode.byBranch(branches[b]);
            int colX = startX + 16 + b * (colW + 6);
            for (int row = 0; row < nodes.size(); row++) {
                TalentNode node = nodes.get(row);
                int y = startY + row * 27;
                boolean unlocked = data.hasTalent(node);
                boolean canUnlock = data.canUnlock(node);

                String prefix = unlocked ? "✔ " : (canUnlock ? "★ " : "🔒 ");
                String label = prefix + node.title + (unlocked ? "" : " (" + node.cost + "P)");

                Text tooltipText = Text.literal(node.title).formatted(Formatting.GOLD, Formatting.BOLD)
                        .append(Text.literal("\n" + node.description).formatted(Formatting.GRAY))
                        .append(Text.literal("\nKosten: " + node.cost + " Talentpunkt(e) | Stufe " + (node.tier + 1))
                                .formatted(unlocked ? Formatting.GREEN : Formatting.YELLOW));

                ButtonWidget btn = ButtonWidget.builder(Text.literal(label), button -> {
                    if (data.canUnlock(node)) {
                        ClientPlayNetworking.send(new ImperiumNetworking.UnlockTalentPayload(node.id));
                    }
                }).dimensions(colX, y, colW, 21).tooltip(Tooltip.of(tooltipText)).build();
                btn.active = canUnlock;
                this.addDrawableChild(btn);
            }
        }

        this.addDrawableChild(ButtonWidget.builder(Text.literal("⚙ Einstellungen"), b -> {
            if (this.client != null) this.client.setScreen(new ImperiumConfigScreen(this));
        }).dimensions(this.width / 2 - 115, this.height - 28, 108, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Schließen"), b -> this.close())
                .dimensions(this.width / 2 + 5, this.height - 28, 108, 20).build());
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        this.renderBackground(ctx, mouseX, mouseY, delta);

        int panelW = Math.min(440, this.width - 16);
        int panelH = Math.min(254, this.height - 20);
        int x0 = (this.width - panelW) / 2;
        int y0 = 10;

        // High-DPI Gemini Nano Banana 3 Marble & Gold Tablet + subtle dark readability veil
        ctx.fill(x0 - 2, y0 - 2, x0 + panelW + 2, y0 + panelH + 2, 0xFFD4A838);
        ctx.drawTexture(RenderLayer::getGuiTextured, TABLET_BG, x0, y0, 0.0f, 0.0f, panelW, panelH, TEX_W, TEX_H, TEX_W, TEX_H);
        ctx.fill(x0 + 10, y0 + 8, x0 + panelW - 10, y0 + panelH - 10, 0xA81B1510);

        // Header banner
        ctx.drawCenteredTextWithShadow(this.textRenderer, "🏛️ CURSUS HONORUM — IMPERIUM: AETERNUM", this.width / 2, y0 + 11, 0xFFF2C85B);
        String stats = "Rang: " + data.getRank().title + "   |   Gloria-XP: " + data.getGloria() + "   |   Freie Punkte: " + data.getAvailablePoints();
        ctx.drawCenteredTextWithShadow(this.textRenderer, stats, this.width / 2, y0 + 25, 0xFFEAE2CE);

        // Branch column headers
        int colW = (panelW - 44) / 3;
        TalentNode.Branch[] branches = TalentNode.Branch.values();
        for (int b = 0; b < branches.length; b++) {
            int cx = x0 + 16 + b * (colW + 6) + colW / 2;
            ctx.drawCenteredTextWithShadow(this.textRenderer, branches[b].displayName, cx, y0 + 42, 0xFF000000 | branches[b].color);
        }

        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}

