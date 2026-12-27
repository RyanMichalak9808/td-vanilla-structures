package io.github.tdmods.core.unique;

import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CancellationException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Searches hold while chunks generate, but never against a chunk that waits for them, and never forever. */
class SearchPauseTest {
    private static final Identifier A = Identifier.fromNamespaceAndPath("test", "a");
    private static final Identifier B = Identifier.fromNamespaceAndPath("test", "b");
    private static final long SECOND = TimeUnit.SECONDS.toNanos(1);

    private final AtomicLong now = new AtomicLong(-5 * SECOND); // nanoTime may be negative
    private final SearchPause pause = new SearchPause(now::get);

    @Test
    void holdsWhileChunksGenerateAndResumesWhenQuiet() {
        assertFalse(pause.holds(A), "nothing has generated yet");
        pause.chunkSeen();
        assertTrue(pause.holds(A));
        now.addAndGet(59 * SECOND);
        assertTrue(pause.holds(A), "a slow terrain tile is not quiet");
        now.addAndGet(SECOND);
        assertFalse(pause.holds(A));
        pause.chunkSeen();
        assertTrue(pause.holds(A));
    }

    @Test
    void runsForAChunkThatWaitsForIt() {
        pause.chunkSeen();
        pause.startWaiting(A);
        pause.startWaiting(A);
        assertFalse(pause.holds(A));
        assertTrue(pause.holds(B), "only the search the chunk needs");
        pause.doneWaiting(A);
        assertFalse(pause.holds(A), "another chunk still waits");
        pause.doneWaiting(A);
        assertTrue(pause.holds(A));
    }

    @Test
    void getsATurnWhenGenerationNeverStops() {
        int ran = 0;
        for (int s = 0; s < 3600; s++) {
            pause.chunkSeen();
            if (!pause.holds(A)) {
                ran++;
            }
            now.addAndGet(SECOND);
        }
        assertTrue(ran >= 5 * 60 && ran <= 6 * 60, "ran " + ran + " s of an hour");
    }

    @Test
    void stopsWithTheServerWhileHeld() {
        pause.chunkSeen();
        Thread.currentThread().interrupt();
        assertThrows(CancellationException.class, () -> pause.awaitTurn(A));
        assertTrue(Thread.interrupted());
    }
}
