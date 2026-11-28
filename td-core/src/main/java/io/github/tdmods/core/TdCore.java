package io.github.tdmods.core;

import io.github.tdmods.core.structure.PlannedPiece;
import net.fabricmc.api.ModInitializer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

/** Shared library for the TD mod family. Registers the one structure piece type every planned structure uses. */
public final class TdCore implements ModInitializer {
    public static final String MOD_ID = "td_core";

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        Registry.register(BuiltInRegistries.STRUCTURE_PIECE, PlannedPiece.ID, PlannedPiece.TYPE);
    }
}
