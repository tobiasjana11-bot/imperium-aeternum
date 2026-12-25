package com.imperium.aeternum.client.gui;

import com.imperium.aeternum.ImperiumMod;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.List;

/**
 * Illustrated Two-Page Roman Parchment Ingame Guidebook GUI for Codex Imperii,
 * powered by High-DPI Gemini Nano Banana 3 parchment & chapter fresco plates.
 */
public class CodexImperiiScreen extends Screen {
    private static final Identifier BOOK_SPREAD = ImperiumMod.id("textures/gui/codex_imperii_book.png");
    private static final int BOOK_TEX_W = 1024;
    private static final int BOOK_TEX_H = 682;

    private int page = 0;

    private record Chapter(String title, Identifier illustration, String caption, List<String> lines) {}

    private static final List<Chapter> CHAPTERS = List.of(
            new Chapter("I. Arcus Temporis", ImperiumMod.id("textures/gui/codex/chapter_01.png"),
                    "Via Appia & Legionen in Antiquitas",
                    List.of(
                            "Willkommen in IMPERIUM: AETERNUM!",
                            "",
                            "Tor in die Antike (imperium:antiquitas):",
                            "1. Travertin formen (Sandstein + Calcit).",
                            "2. Ignis Vestae schmieden (Gold + Lohe).",
                            "3. Rechtsklick auf Travertin errichtet",
                            "   den brennenden Triumphbogen!",
                            "4. Schleichen + Rechtsklick: Direktreise.",
                            "5. Befehl: /imperium dimension"
                    )),
            new Chapter("II. 10 Großmächte & 13 Biome", ImperiumMod.id("textures/gui/codex/chapter_02.png"),
                    "Römisches Castrum & Keltisches Heiligtum",
                    List.of(
                            "10 antike Völker in eigenen Biomen:",
                            "• SPQR: Latium, Zypressenhügel, Vesuv",
                            "• Karthago: Dünen & 3D-Kriegselefant",
                            "• Germania: Teutoburger Urwald",
                            "• Gallia & Kelten: Hochland & Druiden",
                            "• Parther: Kataphrakte der Steppe",
                            "• Ägypten: Nildelta & Pharaonengarde",
                            "• Hellas, Dacia, Numidien & Rebellen!"
                    )),
            new Chapter("III. Kolosseum & Boss-Wellen", ImperiumMod.id("textures/gui/codex/chapter_03.png"),
                    "Pompeji-Fresko: Triumph im Kolosseum",
                    List.of(
                            "Dein eigenes Travertin-Amphitheater:",
                            "1. Ara Arenae platzieren.",
                            "2. Schleichen + Rechtsklick (leere Hand)",
                            "   errichtet das elliptische Kolosseum!",
                            "3. Gladiatoren-Edikt startet 5 Wellen:",
                            "   • Bronze/Silber: Maximus Primus Palus",
                            "   • GOLD-Edikt: Hannibals Kriegselefant!",
                            "4. Sieg: Triumph-Truhe & Corona Aurea!"
                    )),
            new Chapter("IV. Cursus Honorum & Handel", ImperiumMod.id("textures/gui/codex/chapter_04.png"),
                    "Fresko: Alea Iacta Est am Rubikon",
                    List.of(
                            "Drücke [K] für den Cursus Honorum:",
                            "• Gloria-XP -> 7 Ränge bis Imperator.",
                            "• 18 Talente (Martis, Arenae, Imperii).",
                            "• 12 färbbare & trimmbare 1.21.4 Rüstungen!",
                            "",
                            "5 Römische Villager (Denar & Aureus):",
                            "• Fabrus, Lanista, Popinarius,",
                            "  Mercator & Praetor!"
                    )),
            new Chapter("V. Fresken, 64x HD & Iris PBR", ImperiumMod.id("textures/gui/codex/chapter_05.png"),
                    "Fresko: Flotte am Pharos von Alexandria",
                    List.of(
                            "Gemini Nano Banana 3 & Iris LabPBR 1.3:",
                            "• 7 platzierbare römische Wandfresken",
                            "  & Pompeji-Mosaike (Gemälde-Item)!",
                            "• 64x/32x HD Texturen mit _n & _s Maps",
                            "  für echte Marmor- & Gold-Reflexionen.",
                            "• 6 eigene .ogg-Sounds & Animationen.",
                            "",
                            "Drücke [O] für alle Mod-Einstellungen!"
                    ))
    );

    public CodexImperiiScreen() {
        super(Text.literal("Codex Imperii"));
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int yBtn = Math.min(this.height - 28, 236);

        ButtonWidget prev = ButtonWidget.builder(Text.literal("◀ Zurück"), b -> {
            if (page > 0) { page--; clearChildren(); init(); }
        }).dimensions(cx - 165, yBtn, 86, 20).build();
        prev.active = page > 0;
        addDrawableChild(prev);

        addDrawableChild(ButtonWidget.builder(Text.literal("⚙ Einstellungen"), b -> {
            if (this.client != null) this.client.setScreen(new ImperiumConfigScreen(this));
        }).dimensions(cx - 58, yBtn, 116, 20).build());

        ButtonWidget next = ButtonWidget.builder(Text.literal("Weiter ▶"), b -> {
            if (page < CHAPTERS.size() - 1) { page++; clearChildren(); init(); }
        }).dimensions(cx + 79, yBtn, 86, 20).build();
        next.active = page < CHAPTERS.size() - 1;
        addDrawableChild(next);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        this.renderBackground(ctx, mouseX, mouseY, delta);
        int w = Math.min(410, this.width - 16);
        int h = Math.min(216, this.height - 46);
        int x0 = (this.width - w) / 2;
        int y0 = 12;

        // High-DPI Nano Banana 3 open leather-and-parchment Roman codex spread
        ctx.fill(x0 - 2, y0 - 2, x0 + w + 2, y0 + h + 2, 0xFFD8A838);
        ctx.drawTexture(RenderLayer::getGuiTextured, BOOK_SPREAD, x0, y0, 0.0f, 0.0f, w, h, BOOK_TEX_W, BOOK_TEX_H, BOOK_TEX_W, BOOK_TEX_H);

        Chapter ch = CHAPTERS.get(page);

        // Left page: High-Res Nano Banana 3 Chapter Fresco / Plate
        int leftX = x0 + 24;
        int leftW = (w / 2) - 36;
        int imgH = Math.min(134, h - 64);
        int imgY = y0 + 26;
        ctx.fill(leftX - 2, imgY - 2, leftX + leftW + 2, imgY + imgH + 2, 0xFF6E4B1F);
        ctx.drawTexture(RenderLayer::getGuiTextured, ch.illustration(), leftX, imgY, 0.0f, 0.0f, leftW, imgH, 512, 512, 512, 512);
        ctx.drawCenteredTextWithShadow(this.textRenderer, ch.caption(), leftX + leftW / 2, imgY + imgH + 8, 0xFFF3D58D);
        ctx.drawCenteredTextWithShadow(this.textRenderer, "Kapitel " + (page + 1) + " / " + CHAPTERS.size(), leftX + leftW / 2, imgY + imgH + 21, 0xFFD5C4A1);

        // Right page: Soft dark parchment reading glaze + crisp text
        int rightX = x0 + (w / 2) + 12;
        int rightW = (w / 2) - 34;
        ctx.fill(rightX - 6, y0 + 18, rightX + rightW + 6, y0 + h - 18, 0xB8211811);
        ctx.drawTextWithShadow(this.textRenderer, ch.title(), rightX, y0 + 24, 0xFFF7D77E);

        int ly = y0 + 42;
        for (String line : ch.lines()) {
            ctx.drawTextWithShadow(this.textRenderer, line, rightX, ly, 0xFFF2E9D8);
            ly += 13;
        }

        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}

