package com.imperium.aeternum.client;

import com.imperium.aeternum.client.gui.ImperiumConfigScreen;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

/**
 * Optional ModMenu integration entrypoint opening the High-DPI Tabula Cerata ImperiumConfigScreen.
 */
public final class ImperiumModMenuIntegration implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return ImperiumConfigScreen::new;
    }
}
