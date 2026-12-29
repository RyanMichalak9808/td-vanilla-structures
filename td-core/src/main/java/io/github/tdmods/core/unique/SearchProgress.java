package io.github.tdmods.core.unique;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.tdmods.core.TdCore;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * How far each unfinished site search has got ({@code data/td_core/search_progress.dat}), so it carries on there after a
 * restart. After a crash it may be a few minutes old; then those places are simply searched again.
 */
public final class SearchProgress extends SavedData {
    /**
     * The next place to search. {@code method} names the search and the settings it ran with; progress from any other
     * method is ignored and that search starts over.
     */
    public record Entry(String method, double radius, double at) {
        public static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("method").forGetter(Entry::method),
                Codec.DOUBLE.fieldOf("radius").forGetter(Entry::radius),
                Codec.DOUBLE.fieldOf("at").forGetter(Entry::at)
        ).apply(i, Entry::new));
    }

    public static final Codec<SearchProgress> CODEC = Codec.unboundedMap(Codec.STRING, Entry.CODEC).xmap(entries -> {
        SearchProgress loaded = new SearchProgress();
        loaded.entries.putAll(entries);
        return loaded;
    }, saved -> Map.copyOf(saved.entries));

    public static final SavedDataType<SearchProgress> TYPE = new SavedDataType<>(
            TdCore.id("search_progress"), SearchProgress::new, CODEC, DataFixTypes.SAVED_DATA_COMMAND_STORAGE);

    private final Map<String, Entry> entries = new ConcurrentHashMap<>();

    public Optional<Entry> get(String id, String method) {
        return Optional.ofNullable(entries.get(id)).filter(e -> e.method().equals(method));
    }

    public void put(String id, Entry entry) {
        entries.put(id, entry);
        setDirty();
    }

    public void remove(String id) {
        if (entries.remove(id) != null) {
            setDirty();
        }
    }
}
