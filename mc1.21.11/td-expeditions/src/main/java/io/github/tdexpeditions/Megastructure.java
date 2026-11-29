package io.github.tdexpeditions;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.LootTable;

/** The four multi-chunk megastructures (real Minecraft structures, unlike the six single-chunk features). */
public enum Megastructure {
    GREAT_HALL("great_hall", "great_hall_vault"),
    TITANS_STAIRWAY("titans_stairway", "sky_citadel"),
    VALLEY_AQUEDUCT("valley_aqueduct", "aqueduct_fortress"),
    CALDERA_COLOSSEUM("caldera_colosseum", "colosseum_vault");

    private final String id;
    private final ResourceKey<LootTable> lootTable;

    Megastructure(String id, String lootName) {
        this.id = id;
        this.lootTable = ResourceKey.create(Registries.LOOT_TABLE, TdExpeditions.id("chests/" + lootName));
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
}
