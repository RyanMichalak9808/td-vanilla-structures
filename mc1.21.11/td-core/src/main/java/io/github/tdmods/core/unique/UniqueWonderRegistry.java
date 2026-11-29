package io.github.tdmods.core.unique;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.tdmods.core.TdCore;
import net.minecraft.core.BlockPos;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * World-level saved data ({@code data/td_core_unique_wonders.dat} in the Overworld's save) recording where each one-per-world structure was
 * resolved and whether its structure start has been created. Once a site is recorded it is reused on every later
 * load, so a structure can never move or appear twice, even if config or terrain rules change later.
 */
public final class UniqueWonderRegistry extends SavedData {
    /**
     * One structure's record. {@code site} is empty when the search found no valid site within its radius; that
     * result is kept too, so the search is not repeated on every load.
     */
    public record Entry(Optional<BlockPos> site, boolean generated) {
        public static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
                BlockPos.CODEC.optionalFieldOf("site").forGetter(Entry::site),
                Codec.BOOL.optionalFieldOf("generated", false).forGetter(Entry::generated)
        ).apply(i, Entry::new));
    }

    public static final Codec<UniqueWonderRegistry> CODEC = Codec.unboundedMap(Codec.STRING, Entry.CODEC)
            .xmap(UniqueWonderRegistry::new, r -> Map.copyOf(r.entries));

    // Saved data needs a data fixer type to load; command storage's fixer leaves unknown data untouched.
    public static final SavedDataType<UniqueWonderRegistry> TYPE = new SavedDataType<>(
            "td_core_unique_wonders", UniqueWonderRegistry::new, CODEC, DataFixTypes.SAVED_DATA_COMMAND_STORAGE);

    private final Map<String, Entry> entries = new ConcurrentHashMap<>();

    public UniqueWonderRegistry() {
    }

    private UniqueWonderRegistry(Map<String, Entry> entries) {
        this.entries.putAll(entries);
    }

    public Optional<Entry> get(String id) {
        return Optional.ofNullable(entries.get(id));
    }

    public Map<String, Entry> entries() {
        return Map.copyOf(entries);
    }

    /** Records a resolved site. Ignored if the structure already has one: a resolved site is final. */
    public synchronized void resolve(String id, Optional<BlockPos> site) {
        if (!entries.containsKey(id)) {
            entries.put(id, new Entry(site, false));
            setDirty();
        }
    }

    /**
     * Marks a structure's start as created. Returns false if it was already generated, which callers use to refuse
     * a second start.
     */
    public synchronized boolean markGenerated(String id, BlockPos site) {
        Entry entry = entries.get(id);
        if (entry != null && entry.generated()) {
            return entry.site().map(site::equals).orElse(false);
        }
        entries.put(id, new Entry(Optional.of(site), true));
        setDirty();
        return true;
    }
}
