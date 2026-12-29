package io.github.tdmods.core.unique;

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
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Tells which land an earlier session already generated. A structure can't be added there any more, so the site
 * searches keep out of it. Chunks generated while a search runs need no check: they are only generated once the search
 * has passed them.
 *
 * <p>It goes by the names of the region files (32 x 32 chunks each) that existed when the world was loaded, and never
 * opens one: storage mods such as Intercooler load a whole region into memory to answer for a single chunk. So a region
 * that is only partly generated counts as generated.
 */
final class ExistingChunks {
    private static final Logger LOGGER = LoggerFactory.getLogger("td_core");
    /** Region files of Minecraft ({@code r.0.0.mca}) and of storage mods such as Intercooler ({@code r.0.0.linear}). */
    private static final Pattern REGION_FILE = Pattern.compile("r\\.(-?\\d+)\\.(-?\\d+)\\..+");
    /** The size of an .mca file that holds no chunks. Looking up a structure can leave such files behind. */
    private static final long EMPTY_MCA_BYTES = 8192;
    /** A structure reaches at most this many chunks from its start chunk (Minecraft's own limit). */
    static final int CLEARANCE = 8;

    private final Set<Long> regions = new HashSet<>();

    /** Lists the world's region files. Call while the world loads, before any chunk is saved. */
    ExistingChunks(ServerLevel level) {
        Path folder = DimensionType.getStorageFolder(level.dimension(), level.getServer().getWorldPath(LevelResource.ROOT)).resolve("region");
        if (!Files.isDirectory(folder)) {
            return; // a new world
        }
        try (DirectoryStream<Path> files = Files.newDirectoryStream(folder)) {
            for (Path file : files) {
                String fileName = file.getFileName().toString();
                Matcher name = REGION_FILE.matcher(fileName);
                if (name.matches() && !(fileName.endsWith(".mca") && Files.size(file) <= EMPTY_MCA_BYTES)) {
                    regions.add(ChunkPos.pack(Integer.parseInt(name.group(1)), Integer.parseInt(name.group(2))));
                }
            }
        } catch (IOException e) {
            LOGGER.warn("Could not list {}; wonder sites may land in chunks that already exist", folder, e);
        }
    }

    /** Whether this chunk's region was already generated, so no site within {@link #CLEARANCE} chunks of it can be used. */
    boolean generated(int chunkX, int chunkZ) {
        return regions.contains(ChunkPos.pack(chunkX >> 5, chunkZ >> 5));
    }

    /** Whether a structure starting in this chunk would be built completely. */
    boolean clearAround(int chunkX, int chunkZ) {
        // The clearance is narrower than a region, so its corners touch every region it reaches.
        return !generated(chunkX - CLEARANCE, chunkZ - CLEARANCE) && !generated(chunkX + CLEARANCE, chunkZ - CLEARANCE)
                && !generated(chunkX - CLEARANCE, chunkZ + CLEARANCE) && !generated(chunkX + CLEARANCE, chunkZ + CLEARANCE);
    }
}
