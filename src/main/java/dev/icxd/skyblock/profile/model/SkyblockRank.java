package dev.icxd.skyblock.profile.model;

import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;

public enum SkyblockRank {
    DEFAULT("&7", NamedTextColor.GRAY, NamedTextColor.GRAY, 2),
    VIP("&a[VIP] ", NamedTextColor.GREEN, NamedTextColor.WHITE, 3),
    VIP_PLUS("&a[VIP&6+&a] ", NamedTextColor.GREEN, NamedTextColor.WHITE, 3),
    MVP("&b[MVP] ", NamedTextColor.AQUA, NamedTextColor.WHITE, 3),
    MVP_PLUS("&b[MVP&c+&b] ", NamedTextColor.AQUA, NamedTextColor.WHITE, 3),
    MVP_PLUS_PLUS("&6[MVP&c++&6] ", NamedTextColor.GOLD, NamedTextColor.WHITE, 3),
    YOUTUBE("&c[&fYOUTUBE&c] ", NamedTextColor.RED, NamedTextColor.WHITE, 5),
    STAFF("&c[&6ዞ&c] ", NamedTextColor.RED, NamedTextColor.WHITE, 5);

    private final String prefix;
    private final TextColor nameColor, chatColor;
    private final int maxProfiles;

    SkyblockRank(String prefix, TextColor nameColor, TextColor chatColor, int maxProfiles) {
        this.prefix = prefix;
        this.nameColor = nameColor;
        this.chatColor = chatColor;
        this.maxProfiles = maxProfiles;
    }

    public String prefix() {
        return prefix;
    }

    public TextColor nameColor() {
        return nameColor;
    }

    public TextColor chatColor() {
        return chatColor;
    }

    public int maxProfiles() {
        return maxProfiles;
    }
}
