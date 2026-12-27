package io.github.tdmods.core.unique;

import com.mojang.serialization.Codec;
import io.github.tdmods.core.TdCore;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Chunks that were told "no one-per-world structure starts here" while the spawn area was still loading, before any
 * site search had run. The searches then never pick a site in one of them, so that answer stays true. Saved with the
 * world ({@code data/td_core/spawn_chunks.dat}), because a search may only finish in a later session.
 */
public final class SpawnChunks extends SavedData {
    public static final Codec<SpawnChunks> CODEC = Codec.LONG_STREAM.xmap(
            chunks -> {
                SpawnChunks loaded = new SpawnChunks();
                chunks.forEach(loaded.chunks::add);
                return loaded;
            },
            saved -> saved.chunks.stream().mapToLong(Long::longValue));

    public static final SavedDataType<SpawnChunks> TYPE = new SavedDataType<>(
            TdCore.id("spawn_chunks"), SpawnChunks::new, CODEC, DataFixTypes.SAVED_DATA_COMMAND_STORAGE);

    private final Set<Long> chunks = ConcurrentHashMap.newKeySet();

    public void add(int chunkX, int chunkZ) {
        if (chunks.add(ChunkPos.pack(chunkX, chunkZ))) {
            setDirty();
        }
    }

    public boolean contains(int chunkX, int chunkZ) {
        return chunks.contains(ChunkPos.pack(chunkX, chunkZ));
    }
}
