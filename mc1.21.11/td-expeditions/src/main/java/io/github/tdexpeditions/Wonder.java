package io.github.tdexpeditions;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.LootTable;

/** The four One-Per-World Wonders: each generates at most once per world, far from spawn. */
public enum Wonder {
    ISLE_OF_BERK("isle_of_berk", "berk_chieftain_vault", "Isle of Berk", "a deep ocean far from any shore"),
    ATLAS_MONOLITH("atlas_monolith", "celestial_vault", "Atlas Holding the World", "a broad, level basin or plateau"),
    GRAND_MOUNTAIN_ARCHIVE("grand_mountain_archive", "archive_reliquary", "Grand Mountain Archive", "a sheer cliff high in the mountains"),
    DWARVEN_KINGDOM("dwarven_kingdom", "dwarven_treasury", "Dwarven Kingdom", "the deep face of a great mountain");

    private final String id;
    private final ResourceKey<LootTable> lootTable;
    private final String displayName;
    private final String terrainDescription;

    Wonder(String id, String lootName, String displayName, String terrainDescription) {
        this.id = id;
        this.lootTable = ResourceKey.create(Registries.LOOT_TABLE, TdExpeditions.id("chests/" + lootName));
        this.displayName = displayName;
        this.terrainDescription = terrainDescription;
    }

    public String id() {
        return id;
    }

    public Identifier identifier() {
        return TdExpeditions.id(id);
    }

    public ResourceKey<LootTable> lootTable() {
        return lootTable;
    }

    public String displayName() {
        return displayName;
    }

    /** How clue fragment III describes the wonder's terrain. */
    public String terrainDescription() {
        return terrainDescription;
    }

    public static Wonder byId(String id) {
        for (Wonder w : values()) {
            if (w.id.equals(id)) {
                return w;
            }
        }
        return null;
    }
}
