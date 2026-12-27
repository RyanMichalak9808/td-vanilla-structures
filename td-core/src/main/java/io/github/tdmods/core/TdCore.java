package io.github.tdmods.core;

import io.github.tdmods.core.mc.McRingPlacement;
import io.github.tdmods.core.structure.PlannedPiece;
import io.github.tdmods.core.unique.UniquePlacement;
import io.github.tdmods.core.guardian.GuardianBossController;
import net.fabricmc.api.ModInitializer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

/** Shared library for the TD mod family. Registers the planned structure piece, the one-per-world
 * placement and the guardian boss controller. */
public final class TdCore implements ModInitializer {
    public static final String MOD_ID = "td_core";

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        Registry.register(BuiltInRegistries.STRUCTURE_PIECE, PlannedPiece.ID, PlannedPiece.TYPE);
        McRingPlacement.register(UniquePlacement.TYPE_ID, UniquePlacement.CODEC);
        GuardianBossController.register();
    }
}
