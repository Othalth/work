package com.domainexpansion.domain;

import net.minecraft.sound.SoundEvent;
import com.domainexpansion.registry.ModSounds;

public enum DomainType {
    PERFECTION(
            "perfection",
            "Orb of Self-Embodiment of Perfection",
            "自閉円頓裹 (Jihēi Endonka)",
            "領域展開、自閉円頓裹!",
            14,
            1200,
            30,
            0xFFD946EF
    ),
    CHIMERA_SHADOW(
            "chimera_shadow",
            "Orb of Chimera Shadow Garden",
            "嵌合暗翳庭 (Kangō An'eitei)",
            "領域展開、嵌合暗翳庭!",
            14,
            1200,
            30,
            0xFF38BDF8
    ),
    DEADLY_SENTENCING(
            "deadly_sentencing",
            "Orb of Deadly Sentencing",
            "誅伏賜死 (Chūbuku Shisen)",
            "領域展開、誅伏賜死!",
            14,
            1200,
            30,
            0xFFF59E0B
    ),
    PROTECTION(
            "protection",
            "Orb of Protection",
            "守護領域 (Shugo Ryōiki)",
            "領域展開、守護領域!",
            6,
            1200,
            24,
            0xFF10B981
    ),
    PLAYERS_GOODNESS(
            "players_goodness",
            "Orb of Player's Goodness",
            "好意の領域 (Kōi no Ryōiki)",
            "領域展開、好意の領域!",
            13,
            1200,
            30,
            0xFF60A5FA
    );

    private final String id;
    private final String englishName;
    private final String japaneseName;
    private final String chantLine;
    private final int radius;
    private final int durationTicks;
    private final int castTicks;
    private final int hudColor;

    DomainType(String id, String englishName, String japaneseName, String chantLine,
               int radius, int durationTicks, int castTicks, int hudColor) {
        this.id = id;
        this.englishName = englishName;
        this.japaneseName = japaneseName;
        this.chantLine = chantLine;
        this.radius = radius;
        this.durationTicks = durationTicks;
        this.castTicks = castTicks;
        this.hudColor = hudColor;
    }

    public String getId() { return id; }
    public String getEnglishName() { return englishName; }
    public String getJapaneseName() { return japaneseName; }
    public String getChantLine() { return chantLine; }
    public int getRadius() { return radius; }
    public int getDurationTicks() { return durationTicks; }
    public int getCastTicks() { return castTicks; }
    public int getHudColor() { return hudColor; }

    public SoundEvent getVoiceSound() {
        return switch (this) {
            case PERFECTION -> ModSounds.DOMAIN_PERFECTION;
            case CHIMERA_SHADOW -> ModSounds.DOMAIN_CHIMERA;
            case DEADLY_SENTENCING -> ModSounds.DOMAIN_SENTENCING;
            case PROTECTION -> ModSounds.DOMAIN_PROTECTION;
            case PLAYERS_GOODNESS -> ModSounds.DOMAIN_GOODNESS;
        };
    }
}
