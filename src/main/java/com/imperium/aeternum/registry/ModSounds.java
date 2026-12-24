package com.imperium.aeternum.registry;

import com.imperium.aeternum.ImperiumMod;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

/**
 * Custom synthesized & mastered Minecraft .ogg sound events for IMPERIUM: AETERNUM v1.2.0.
 */
public final class ModSounds {
    public static final SoundEvent WAR_HORN = register("war_horn");
    public static final SoundEvent ARENA_CROWD_ROAR = register("arena_crowd_roar");
    public static final SoundEvent ELEPHANT_TRUMPET = register("elephant_trumpet");
    public static final SoundEvent PORTAL_HUM = register("portal_hum");
    public static final SoundEvent GLADIUS_CLASH = register("gladius_clash");
    public static final SoundEvent TRIUMPH_FANFARE = register("triumph_fanfare");

    private static SoundEvent register(String name) {
        Identifier id = ImperiumMod.id(name);
        return Registry.register(Registries.SOUND_EVENT, id, SoundEvent.of(id));
    }

    public static void initialize() {
        ImperiumMod.LOGGER.info("Registered 6 custom IMPERIUM: AETERNUM .ogg sound events.");
    }
}
