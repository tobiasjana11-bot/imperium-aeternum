package com.imperium.aeternum.client.quest;

import com.imperium.aeternum.quest.PlayerQuestData;
import com.imperium.aeternum.quest.QuestCatalog;
import com.imperium.aeternum.quest.QuestDefinition;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;

/**
 * Classic World-of-Warcraft-style top-right HUD Quest Tracker showing the active tracked
 * campaign/side quest, live progress bar, and "[L] Belohnung abholen" prompt.
 */
public final class QuestHudOverlay implements HudRenderCallback {
    @Override
    public void onHudRender(DrawContext ctx, RenderTickCounter tickCounter) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden || mc.getDebugHud().shouldShowDebugHud()) return;

        PlayerQuestData data = QuestClientInit.CLIENT_QUESTS;
        String trackedId = data.getTrackedQuestId();
        if (trackedId.isEmpty()) return;

        QuestDefinition def = QuestCatalog.byId(trackedId);
        if (def == null || !data.isActive(trackedId)) return;

        int progress = data.getProgress(trackedId);
        boolean ready = data.isReadyToClaim(trackedId);

        int boxW = 176;
        int boxH = ready ? 52 : 44;
        int x0 = mc.getWindow().getScaledWidth() - boxW - 8;
        int y0 = 8;

        // Warm Roman dark parchment tracker box with golden left bar
        ctx.fill(x0, y0, x0 + boxW, y0 + boxH, 0xB81A140F);
        ctx.fill(x0, y0, x0 + 3, y0 + boxH, ready ? 0xFF47C96B : def.category().color);
        ctx.fill(x0, y0, x0 + boxW, y0 + 1, 0x88D4A838);

        String title = def.title().length() > 26 ? def.title().substring(0, 25) + "…" : def.title();
        ctx.drawTextWithShadow(mc.textRenderer, title, x0 + 7, y0 + 5, def.category().color);

        String obj = def.objectiveText();
        if (obj.length() > 23) obj = obj.substring(0, 22) + "…";
        ctx.drawTextWithShadow(mc.textRenderer, "• " + obj + " (" + progress + "/" + def.targetCount() + ")",
                x0 + 7, y0 + 17, ready ? 0xFF9BE6A8 : 0xFFEFE6D6);

        // Mini progress bar
        int barX = x0 + 7;
        int barY = y0 + 29;
        int barW = boxW - 14;
        ctx.fill(barX, barY, barX + barW, barY + 4, 0xFF0E0B08);
        int fillW = (int) (barW * Math.min(1.0f, progress / (float) Math.max(1, def.targetCount())));
        ctx.fill(barX, barY, barX + fillW, barY + 4, ready ? 0xFF47C96B : 0xFFE5B84B);

        String footer = ready ? "✔ Bereit! Drücke [L] für Belohnung" : "[L] Quest-Log  •  [M] Weltkarte";
        ctx.drawTextWithShadow(mc.textRenderer, footer, x0 + 7, y0 + 36, ready ? 0xFFFFE066 : 0xFFB8AA95);
    }
}
