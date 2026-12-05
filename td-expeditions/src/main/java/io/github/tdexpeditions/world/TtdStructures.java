package io.github.tdexpeditions.world;

import net.minecraft.resources.Identifier;

import java.util.List;

/**
 * Turbocharged Terrain Diffusion's own structures that Expeditions keeps clear of. Its Overboost mega-structures
 * (cliffside fortresses, mountain temples, valley bridges) favour the same cliffs and peaks as the megastructures and
 * wonders here, so neither lands on top of the other. Missing structure sets (TTD not installed) are ignored.
 */
public final class TtdStructures {
    public static final List<Identifier> KEEP_CLEAR_OF =
            List.of(Identifier.fromNamespaceAndPath("terrain-diffusion-mc", "overboost"));
    /** Radius of the keep-clear zone around a potential Overboost start, in chunks. */
    public static final int KEEP_CLEAR_CHUNKS = 8;

    private TtdStructures() {
    }
}
