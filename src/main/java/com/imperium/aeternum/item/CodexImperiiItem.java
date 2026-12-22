package com.imperium.aeternum.item;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

/**
 * Codex Imperii — In-game Roman Guidebook explaining the Dimension Portal, Amphitheater, 10 Factions & Talent Tree.
 */
public class CodexImperiiItem extends Item {
    public CodexImperiiItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        if (!world.isClient) {
            user.sendMessage(Text.literal("════════ 🏛️ CODEX IMPERII ════════").formatted(Formatting.GOLD, Formatting.BOLD), false);
            user.sendMessage(Text.literal("1. Antike Welt: Nutze Ignis Vestae auf Travertin (Triumphbogen-Portal) oder Schleichen+Rechtsklick.").formatted(Formatting.YELLOW), false);
            user.sendMessage(Text.literal("2. Amphitheater-Arena: Platziere Ara Arenae → Schleichen+Rechtsklick baut das Kolosseum! Edikt einlegen startet 5 Boss-Wellen.").formatted(Formatting.YELLOW), false);
            user.sendMessage(Text.literal("3. Talentsystem: Drücke [K] oder nutze Tabula Honorum für den Cursus Honorum (18 Talente).").formatted(Formatting.YELLOW), false);
            user.sendMessage(Text.literal("4. 10 Fraktionen & 13 Biome: SPQR, Karthago (3D-Kriegselefant), Germanen, Kelten, Parther, Ägypten, Griechen, Daker, Bürgerkriegs-Rebellen, Numidier.").formatted(Formatting.YELLOW), false);
            user.sendMessage(Text.literal("5. Schnellbefehle: /imperium dimension | /imperium arena | /imperium gloria 500").formatted(Formatting.AQUA), false);
        }
        return ActionResult.SUCCESS;
    }
}
