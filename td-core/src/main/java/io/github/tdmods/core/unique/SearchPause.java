package io.github.tdmods.core.unique;

import io.github.tdmods.core.structure.TerrainSampler;
import io.github.tdmods.core.world.TdAltitude;
import net.minecraft.resources.Identifier;

import java.util.Map;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.LockSupport;
import java.util.function.LongSupplier;

/**
 * Pauses the site searches while chunks are being generated. A search's terrain requests already wait behind those of
 * chunks, but one that has started can't be interrupted, and without a GPU it can take over half a minute.
 *
 * <p>A pause only ever delays a search. A chunk that needs a search's answer still waits for it, and that search runs
 * for as long as the chunk waits. During generation that never stops, each search still gets a turn now and then.
 */
final class SearchPause {
    /** Chunks count as being generated until none was started or finished for this long; one terrain tile may take 40 s. */
    static final long QUIET_NANOS = TimeUnit.SECONDS.toNanos(60);
    /** A search is held for at most this long at a time... */
    static final long MAX_PAUSE_NANOS = TimeUnit.MINUTES.toNanos(10);
    /** ...and then runs for this long, whatever the chunks do. */
    static final long TURN_NANOS = TimeUnit.SECONDS.toNanos(60);
    private static final long POLL_NANOS = TimeUnit.MILLISECONDS.toNanos(50);

    /** One search's state. Only its own thread writes the two times. */
    private static final class Search {
        final AtomicInteger waitingChunks = new AtomicInteger();
        boolean held;
        long heldSince;
        boolean onTurn;
        long turnStarted;
    }

    private final LongSupplier clock;
    private final Map<Identifier, Search> searches = new ConcurrentHashMap<>();
    private volatile boolean anyChunk;
    private volatile long lastChunk;
    private volatile boolean stopped;

    SearchPause(LongSupplier clock) {
        this.clock = clock;
    }

    /** A chunk was started or finished. */
    void chunkSeen() {
        lastChunk = clock.getAsLong();
        anyChunk = true;
    }

    /** A chunk starts waiting for this search. Pair with {@link #doneWaiting}. */
    void startWaiting(Identifier id) {
        search(id).waitingChunks.incrementAndGet();
    }

    void doneWaiting(Identifier id) {
        search(id).waitingChunks.decrementAndGet();
    }

    private Search search(Identifier id) {
        return searches.computeIfAbsent(id, key -> new Search());
    }

    /** Whether this search has to hold now. Called by the search's own thread only. */
    boolean holds(Identifier id) {
        Search search = search(id);
        long now = clock.getAsLong();
        if (!anyChunk || now - lastChunk >= QUIET_NANOS || search.waitingChunks.get() > 0) {
            search.held = false;
            return false;
        }
        if (search.onTurn) {
            if (now - search.turnStarted < TURN_NANOS) {
                return false;
            }
            search.onTurn = false;
        }
        if (!search.held) {
            search.held = true;
            search.heldSince = now;
        } else if (now - search.heldSince >= MAX_PAUSE_NANOS) {
            search.held = false;
            search.onTurn = true;
            search.turnStarted = now;
            return false;
        }
        return true;
    }

    /** The server stops: every search ends at its next question about the terrain. */
    void stop() {
        stopped = true;
    }

    private void checkStopped(Identifier id) {
        if (stopped) {
            throw new CancellationException("site search for " + id + " stopped");
        }
    }

    /** Returns once this search may run; throws if the server is stopping. */
    void awaitTurn(Identifier id) {
        checkStopped(id);
        while (holds(id)) {
            checkStopped(id);
            LockSupport.parkNanos(POLL_NANOS);
            if (Thread.currentThread().isInterrupted()) {
                throw new CancellationException("site search for " + id + " interrupted");
            }
        }
    }

    /** The same terrain, but every question first waits for this search's turn. */
    TerrainSampler pausing(Identifier id, TerrainSampler terrain) {
        return new TerrainSampler() {
            @Override
            public int surfaceY(int x, int z) {
                awaitTurn(id);
                return terrain.surfaceY(x, z);
            }

            @Override
            public boolean isLiquid(int x, int z) {
                awaitTurn(id);
                return terrain.isLiquid(x, z);
            }

            @Override
            public int floorY(int x, int z) {
                awaitTurn(id);
                return terrain.floorY(x, z);
            }

            @Override
            public TdAltitude altitude() {
                return terrain.altitude();
            }
        };
    }
}
