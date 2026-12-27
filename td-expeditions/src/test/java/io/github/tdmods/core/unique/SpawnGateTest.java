package io.github.tdmods.core.unique;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.NbtOps;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** While spawn loads, chunks are answered at once, and the searches later keep out of exactly those chunks. */
class SpawnGateTest {
    @AfterEach
    void open() {
        UniqueStructures.openSpawnGate();
    }

    @Test
    void chunksAskedWhileSpawnLoadsNeverHoldASite() {
        SpawnChunks spawn = new SpawnChunks();
        UniqueStructures.closeSpawnGate();
        assertTrue(UniqueStructures.ruledOutBySpawn(spawn, 288, -48), "a spawn chunk must not wait for a search");
        UniqueStructures.openSpawnGate();
        assertTrue(UniqueStructures.ruledOutBySpawn(spawn, 288, -48), "the answer must not change later");
        assertFalse(UniqueStructures.ruledOutBySpawn(spawn, 300, -48), "chunks asked after spawn need the search");
        assertFalse(spawn.contains(300, -48));

        // Saved with the world, for a search that finishes in a later session.
        SpawnChunks loaded = SpawnChunks.CODEC.parse(NbtOps.INSTANCE,
                SpawnChunks.CODEC.encodeStart(NbtOps.INSTANCE, spawn).getOrThrow()).getOrThrow();
        SpiralSearch.SiteRule rule = UniqueStructures.avoidSpawn((terrain, x, z) -> Optional.of(new BlockPos(x, 70, z)), loaded);
        assertEquals(Optional.empty(), rule.test(null, 288 * 16 + 15, -48 * 16));
        assertEquals(Optional.of(new BlockPos(289 * 16, 70, -48 * 16)), rule.test(null, 289 * 16, -48 * 16));
    }
}
