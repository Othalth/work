package com.domainexpansion.registry;

import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import com.domainexpansion.DomainExpansionMod;

public class ModSounds {
    public static final SoundEvent RYOIKI_TENKAI = registerSound("ryoiki_tenkai");
    public static final SoundEvent DOMAIN_PERFECTION = registerSound("domain_perfection");
    public static final SoundEvent DOMAIN_CHIMERA = registerSound("domain_chimera");
    public static final SoundEvent DOMAIN_SENTENCING = registerSound("domain_sentencing");
    public static final SoundEvent DOMAIN_PROTECTION = registerSound("domain_protection");
    public static final SoundEvent DOMAIN_GOODNESS = registerSound("domain_goodness");
    public static final SoundEvent DOMAIN_SHATTER = registerSound("domain_shatter");

    private static SoundEvent registerSound(String name) {
        Identifier id = Identifier.of(DomainExpansionMod.MOD_ID, name);
        return Registry.register(Registries.SOUND_EVENT, id, SoundEvent.of(id));
    }

    public static void register() {
        DomainExpansionMod.LOGGER.debug("Registered domain voice & shatter sounds");
    }
}
