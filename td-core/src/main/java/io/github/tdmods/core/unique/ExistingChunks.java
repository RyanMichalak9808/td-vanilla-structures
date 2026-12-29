package io.github.tdmods.core.unique;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.visitors.CollectFields;
import net.minecraft.nbt.visitors.FieldSelector;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Tells which chunks an earlier session already generated. A structure can't be added to those any more, so the site
 * searches keep out of them. Chunks generated while a search runs need no check: they are only generated once the
 * search has passed them.
 *
 * <p>Only region files that existed when the world was loaded are read. That is enough, and Minecraft would otherwise
 * create an empty region file for every far region that is asked about.
 */
final class ExistingChunks {
    private static final Logger LOGGER = LoggerFactory.getLogger("td_core");
    /** Region files of Minecraft ({@code r.0.0.mca}) and of storage mods such as Intercooler ({@code r.0.0.linear}). */
    private static final Pattern REGION_FILE = Pattern.compile("r\\.(-?\\d+)\\.(-?\\d+)\\..+");
    /** A structure reaches at most this many chunks from its start chunk (Minecraft's own limit). */
    static final int CLEARANCE = 8;

    private enum State { NONE, STARTS_ONLY, GENERATED }

    private final ServerLevel level;
    private final Set<Long> regions = new HashSet<>();
    private final Map<Long, State> known = new ConcurrentHashMap<>();
    private boolean warned;

    /** Lists the world's region files. Call while the world loads, before any chunk is saved. */
    ExistingChunks(ServerLevel level) {
        this.level = level;
        Path folder = DimensionType.getStorageFolder(level.dimension(), level.getServer().getWorldPath(LevelResource.ROOT)).resolve("region");
        if (!Files.isDirectory(folder)) {
            return; // a new world
        }
        try (DirectoryStream<Path> files = Files.newDirectoryStream(folder)) {
            for (Path file : files) {
                Matcher name = REGION_FILE.matcher(file.getFileName().toString());
                if (name.matches()) {
                    regions.add(ChunkPos.pack(Integer.parseInt(name.group(1)), Integer.parseInt(name.group(2))));
                }
            }
        } catch (IOException e) {
            LOGGER.warn("Could not list {}; wonder sites may land in chunks that already exist", folder, e);
        }
    }

    private State state(int chunkX, int chunkZ) {
        if (!regions.contains(ChunkPos.pack(chunkX >> 5, chunkZ >> 5))) {
            return State.NONE;
        }
        long key = ChunkPos.pack(chunkX, chunkZ);
        State state = known.get(key);
        if (state == null) {
            known.put(key, state = read(new ChunkPos(chunkX, chunkZ)));
        }
        return state;
    }

    private State read(ChunkPos pos) {
        CollectFields fields = new CollectFields(new FieldSelector(StringTag.TYPE, "Status"));
        try {
            level.getChunkSource().chunkScanner().scanChunk(pos, fields).get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new CancellationException("site search interrupted");
        } catch (ExecutionException e) {
            if (!warned) {
                warned = true;
                LOGGER.warn("Could not read chunk {}; no wonder will be placed near it", pos, e.getCause());
            }
            return State.GENERATED;
        }
        if (!(fields.getResult() instanceof CompoundTag chunk)) {
            return State.NONE;
        }
        return switch (chunk.getString("Status").orElse("")) {
            case "", "minecraft:empty", "empty" -> State.NONE;
            // Knows its own structures, but not yet those of its neighbours: only a site in this very chunk is too late.
            case "minecraft:structure_starts", "structure_starts" -> State.STARTS_ONLY;
            default -> State.GENERATED;
        };
    }

    /** Whether this chunk is generated, so no site within {@link #CLEARANCE} chunks of it can be used. */
    boolean generated(int chunkX, int chunkZ) {
        return state(chunkX, chunkZ) == State.GENERATED;
    }

    /** Whether a structure starting in this chunk would be built completely. */
    boolean clearAround(int chunkX, int chunkZ) {
        if (state(chunkX, chunkZ) != State.NONE) {
            return false;
        }
        // The outer edge first: it is where generated land begins.
        for (int r = CLEARANCE; r > 0; r--) {
            for (int d = -r; d <= r; d++) {
                if (generated(chunkX + d, chunkZ - r) || generated(chunkX + d, chunkZ + r)
                        || generated(chunkX - r, chunkZ + d) || generated(chunkX + r, chunkZ + d)) {
                    return false;
                }
            }
        }
        return true;
    }
}
