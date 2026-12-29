package io.github.tdmods.core.world;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.level.LevelHeightAccessor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.function.Supplier;

/**
 * Optional hooks into Turbocharged Terrain Diffusion (mod id {@code terrain-diffusion-mc}, 3.x), looked up by
 * reflection so the TD mods still load without it.
 *
 * <ul>
 *   <li>{@link #farLookup}: runs a long-range terrain search inside TTD's far-lookup scope, where heights of terrain
 *       nobody has generated come from the coarse map instead of a full AI tile build per probe.</li>
 *   <li>{@link #worldScale}: the active world scale (1-6). TTD stretches heights above sea level by the scale and
 *       deepens the world floor by 80 blocks per step.</li>
 * </ul>
 */
public final class TerrainDiffusionCompat {
    public static final String MOD_ID = "terrain-diffusion-mc";
    public static final int MIN_SCALE = 1, MAX_SCALE = 6;
    private static final Logger LOGGER = LoggerFactory.getLogger("td_core");

    private static final MethodHandle BEGIN_FAR_LOOKUP;
    private static final MethodHandle END_FAR_LOOKUP;
    private static final MethodHandle CURRENT_SCALE;
    private static final MethodHandle LOW_PRIORITY;
    private static final MethodHandle TILE_SURFACE;

    static {
        MethodHandle begin = null, end = null, scale = null, low = null, surface = null;
        if (FabricLoader.getInstance().isModLoaded(MOD_ID)) {
            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            try {
                Class<?> provider = Class.forName("com.github.xandergos.terraindiffusionmc.pipeline.LocalTerrainProvider", false,
                        TerrainDiffusionCompat.class.getClassLoader());
                begin = lookup.findStatic(provider, "beginFarLookup", MethodType.methodType(void.class));
                end = lookup.findStatic(provider, "endFarLookup", MethodType.methodType(void.class));
            } catch (ReflectiveOperationException | LinkageError e) {
                LOGGER.warn("Terrain Diffusion has no far-lookup scope; wonder site searches will build full terrain", e);
                begin = end = null;
            }
            try {
                Class<?> provider = Class.forName("com.github.xandergos.terraindiffusionmc.pipeline.LocalTerrainProvider", false,
                        TerrainDiffusionCompat.class.getClassLoader());
                low = lookup.findStatic(provider, "lowPriority", MethodType.methodType(Object.class, Supplier.class));
            } catch (ReflectiveOperationException | LinkageError e) {
                LOGGER.warn("Terrain Diffusion has no low-priority queue; wonder site searches will compete with chunk generation", e);
            }
            try {
                Class<?> columns = Class.forName("com.github.xandergos.terraindiffusionmc.world.TerrainColumns", false,
                        TerrainDiffusionCompat.class.getClassLoader());
                surface = lookup.findStatic(columns, "surfaceY", MethodType.methodType(int.class, int.class, int.class));
            } catch (ReflectiveOperationException | LinkageError e) {
                LOGGER.warn("Terrain Diffusion's tiles can't be read directly; cliff wonder searches will only sample them", e);
            }
            try {
                Class<?> manager = Class.forName("com.github.xandergos.terraindiffusionmc.world.WorldScaleManager", false,
                        TerrainDiffusionCompat.class.getClassLoader());
                scale = lookup.findStatic(manager, "getCurrentScale", MethodType.methodType(int.class));
            } catch (ReflectiveOperationException | LinkageError e) {
                LOGGER.warn("Could not read Terrain Diffusion's world scale; it will be inferred from the world depth", e);
            }
        }
        BEGIN_FAR_LOOKUP = begin;
        END_FAR_LOOKUP = end;
        CURRENT_SCALE = scale;
        LOW_PRIORITY = low;
        TILE_SURFACE = surface;
    }

    /** Whether {@link #tileSurface} works in this game. */
    public static boolean hasTileSurface() {
        return TILE_SURFACE != null;
    }

    /**
     * The ground (or sea floor) height of a column straight from its finished terrain tile, which is built first if
     * needed. Cheap enough to read a whole tile. It leaves out caves, so confirm with the chunk generator before use.
     */
    public static int tileSurface(int x, int z) {
        try {
            return (int) TILE_SURFACE.invokeExact(x, z);
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    /**
     * Runs {@code work} on this thread with every terrain tile it asks TTD for queued behind all normal requests (real
     * chunks, the player's surroundings), the way TTD's Distant Horizons LODs are. Background searches use this so they
     * never hold up world loading. Without TTD it just runs {@code work}.
     */
    @SuppressWarnings("unchecked")
    public static <T> T lowPriority(Supplier<T> work) {
        if (LOW_PRIORITY == null) {
            return work.get();
        }
        try {
            return (T) (Object) LOW_PRIORITY.invokeExact(work);
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    private TerrainDiffusionCompat() {
    }

    /** Whether {@link #farLookup} actually approximates far terrain (TTD 3.x is installed). */
    public static boolean hasFarLookup() {
        return BEGIN_FAR_LOOKUP != null && END_FAR_LOOKUP != null;
    }

    /**
     * Runs {@code work} inside TTD's far-lookup scope on this thread, or just runs it without TTD. Only searches may
     * use this: terrain read inside the scope is approximate, so nothing that places blocks may run in it.
     */
    public static <T> T farLookup(Supplier<T> work) {
        if (!hasFarLookup()) {
            return work.get();
        }
        try {
            BEGIN_FAR_LOOKUP.invokeExact();
        } catch (Throwable t) {
            return work.get();
        }
        try {
            return work.get();
        } finally {
            try {
                END_FAR_LOOKUP.invokeExact();
            } catch (Throwable ignored) {
                // the scope also expires on its own after two minutes
            }
        }
    }

    /**
     * The world scale of a Terrain Diffusion world: TTD's own value when it is installed, otherwise inferred from the
     * world floor (-64 at scale 1, 80 blocks deeper per step). Only meaningful for Terrain Diffusion worlds.
     */
    public static int worldScale(LevelHeightAccessor level) {
        if (CURRENT_SCALE != null) {
            try {
                return clamp((int) CURRENT_SCALE.invokeExact());
            } catch (Throwable ignored) {
                // fall through to the inference
            }
        }
        return level == null ? 2 : clamp(1 + Math.floorDiv(-64 - level.getMinY(), 80));
    }

    private static int clamp(int scale) {
        return Math.max(MIN_SCALE, Math.min(MAX_SCALE, scale));
    }
}
