package io.github.tdexpeditions;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.storage.loot.LootTable;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * The six expedition structures. Single source of truth for each one's id, loot table, biome tag and placed feature,
 * shared by the config, the placement modifier, the feature classes and registration.
 */
public enum Expedition {
    SKY_WATCHER_OBSERVATORY("sky_watcher_observatory", "observatory"),
    CLIFF_MINE_ENTRANCE("cliff_mine_entrance", "cliff_mine"),
    ABANDONED_LUMBER_MILL("abandoned_lumber_mill", "lumber_mill"),
    CANYON_BARRICADE("canyon_barricade", "canyon_barricade"),
    HIGHLAND_CAIRN("highland_cairn", "traveler_bunker"),
    LEVIATHAN_RIBCAGE("leviathan_ribcage", "excavation");

    private static final Map<String, Expedition> BY_ID =
            Arrays.stream(values()).collect(Collectors.toUnmodifiableMap(Expedition::id, Function.identity()));

    private final String id;
    private final ResourceKey<LootTable> lootTable;
    private final TagKey<Biome> biomeTag;
    private final ResourceKey<PlacedFeature> placedFeature;

    Expedition(String id, String lootName) {
        this.id = id;
        this.lootTable = ResourceKey.create(Registries.LOOT_TABLE, TdExpeditions.id("chests/" + lootName));
        this.biomeTag = TagKey.create(Registries.BIOME, TdExpeditions.id("has_expedition/" + id));
        this.placedFeature = ResourceKey.create(Registries.PLACED_FEATURE, TdExpeditions.id(id));
    }

    public static Expedition byId(String id) {
        return BY_ID.get(id);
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

    /** {@code #td_expeditions:has_expedition/<id>}: the biomes the structure is injected into. */
    public TagKey<Biome> biomeTag() {
        return biomeTag;
    }

    public ResourceKey<PlacedFeature> placedFeature() {
        return placedFeature;
    }
}
