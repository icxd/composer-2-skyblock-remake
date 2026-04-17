package dev.icxd.skyblock.utils;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

public final class Color {
    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacyAmpersand();

    private Color() {
    }

    public static Component legacy(String input) {
        return LEGACY.deserialize(input == null ? "" : input);
    }
}
