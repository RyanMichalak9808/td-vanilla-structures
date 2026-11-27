package io.github.tdmods.core;

import net.minecraft.resources.Identifier;

/** Shared constants for the TD mod family. td-core is a pure library: it has no entrypoint of its own. */
public final class TdCore {
    public static final String MOD_ID = "td_core";

    private TdCore() {
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}
