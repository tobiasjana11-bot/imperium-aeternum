package com.imperium.aeternum.client.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.List;

/**
 * Illustrated Roman Parchment Multi-Page Ingame Guidebook GUI for Codex Imperii.
 */
public class CodexImperiiScreen extends Screen {
    private int page = 0;

    private record Chapter(String title, List<String> lines) {}

    private static final List<Chapter> CHAPTERS = List.of(
            new Chapter("I. Arcus Temporis — Die Antike Welt", List.of(
                    "Willkommen in IMPERIUM: AETERNUM v1.2!",
                    "",
                    "So betrittst du die Antike Dimension (imperium:antiquitas):",
                    "1. Baue oder finde Travertin (Sandstein + Calcit).",
                    "2. Schmiede das Ignis Vestae (Gold + Lohenstaub + Feuerzeug).",
                    "3. Rechtsklick mit Ignis Vestae auf Travertin errichtet",
                    "   den brennenden Triumphbogen mit Portal!",
                    "4. Oder: Schleichen + Rechtsklick für Direkt-Reise.",
                    "5. Schnellbefehl: /imperium dimension"
            )),
            new Chapter("II. 10 Historische Fraktionen & 13 Biome", List.of(
                    "Jede Großmacht herrscht in ihrem eigenen Biom:",
                    "• SPQR (Verbündet): Latium, Zypressenhügel, Vesuv",
                    "• Karthago: Punische Dünen + 3D-Kriegselefant!",
                    "• Germania Magna: Teutoburger Wald (Berserker)",
                    "• Gallia & Kelten: Hochland (Krieger & Druiden)",
                    "• Parther & Sassaniden: Steppen (Kataphrakte)",
                    "• Ptolemäisches Ägypten: Nildelta (Khopesh-Wächter)",
                    "• Hellas, Dacia, Numidien & Bürgerkriegs-Rebellen!",
                    "Fraktionen bekämpfen sich live auf dem Schlachtfeld!"
            )),
            new Chapter("III. Amphitheater & 5-Wellen-Bosskämpfe", List.of(
                    "Errichte jederzeit dein eigenes Kolosseum:",
                    "1. Platziere die Ara Arenae (Arena-Altar).",
                    "2. Schleichen + Rechtsklick (leere Hand) baut ein",
                    "   elliptisches Travertin-Amphitheater rundherum!",
                    "3. Starte 5 Wellen mit einem Gladiatoren-Edikt:",
                    "   • Bronze / Silber -> Boss: Maximus, Primus Palus",
                    "   • GOLD-Edikt -> Boss: Hannibals 3D-Kriegselefant!",
                    "4. Sieg lässt die Triumph-Schatztruhe + Corona Aurea",
                    "   erscheinen & schaltet Erfolge frei!"
            )),
            new Chapter("IV. Cursus Honorum & 5 Antike Villager", List.of(
                    "Drücke [K] oder nutze die Tabula Honorum:",
                    "• Sammle Gloria-XP durch Kämpfe & Arena-Siege.",
                    "• Steige 7 Ränge auf (Tiro -> Imperator Aeternus).",
                    "• 18 echte Talente in Via Martis, Arenae & Imperii!",
                    "",
                    "5 neue Villager-Berufe (Denar-/Aureus-Handel):",
                    "• Fabrus (Feuerschale)   • Lanista (Ara Arenae)",
                    "• Popinarius (Culina)    • Mercator (Amphore)",
                    "• Praetor (Orichalcum-Block)"
            )),
            new Chapter("V. Iris Shaders, 32x HD & Einstellungen", List.of(
                    "v1.2 Pro-Studio Grafik & Audio:",
                    "• 32x32 HD Texturen + eingebettetes LabPBR 1.3",
                    "  (_n.png Normal/Parallax & _s.png Metallic/Glow)!",
                    "• Animiertes Portal, flackernde Feuerschalen & Erze.",
                    "• 6 eigene .ogg-Sounds (Kriegshorn, Elefant, Jubel).",
                    "• Tipp für Iris Shaders: In Complementary/BSL einfach",
                    "  'Integrated PBR / LabPBR' aktivieren!",
                    "",
                    "Drücke [O] für das IMPERIUM-Einstellungsmenü!"
            ))
    );

    public CodexImperiiScreen() {
        super(Text.literal("Codex Imperii"));
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int yBtn = Math.min(this.height - 34, 218);

        ButtonWidget prev = ButtonWidget.builder(Text.literal("◀ Zurück"), b -> {
            if (page > 0) { page--; clearChildren(); init(); }
        }).dimensions(cx - 150, yBtn, 82, 20).build();
        prev.active = page > 0;
        addDrawableChild(prev);

        addDrawableChild(ButtonWidget.builder(Text.literal("⚙ Einstellungen"), b -> {
            if (this.client != null) this.client.setScreen(new ImperiumConfigScreen(this));
        }).dimensions(cx - 56, yBtn, 112, 20).build());

        ButtonWidget next = ButtonWidget.builder(Text.literal("Weiter ▶"), b -> {
            if (page < CHAPTERS.size() - 1) { page++; clearChildren(); init(); }
        }).dimensions(cx + 68, yBtn, 82, 20).build();
        next.active = page < CHAPTERS.size() - 1;
        addDrawableChild(next);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        this.renderBackground(ctx, mouseX, mouseY, delta);
        int w = 340, h = 215;
        int x0 = (this.width - w) / 2;
        int y0 = 18;

        // Imperial Gold Border + Warm Roman Parchment Background
        ctx.fill(x0 - 3, y0 - 3, x0 + w + 3, y0 + h + 3, 0xFFD8A838);
        ctx.fill(x0, y0, x0 + w, y0 + h, 0xF4261E16);
        ctx.fill(x0 + 6, y0 + 6, x0 + w - 6, y0 + 28, 0xCC7A1B1E);

        Chapter ch = CHAPTERS.get(page);
        ctx.drawCenteredTextWithShadow(this.textRenderer, "📜 CODEX IMPERII — Seite " + (page + 1) + "/" + CHAPTERS.size(), this.width / 2, y0 + 13, 0xFFF7D77E);
        ctx.drawTextWithShadow(this.textRenderer, ch.title(), x0 + 16, y0 + 38, 0xFFE5B84B);

        int ly = y0 + 56;
        for (String line : ch.lines()) {
            ctx.drawTextWithShadow(this.textRenderer, line, x0 + 16, ly, 0xFFEFE6D6);
            ly += 13;
        }

        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
