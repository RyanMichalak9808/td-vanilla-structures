package io.github.tdmods.core.build;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.vehicle.minecart.MinecartChest;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.loot.LootTable;

import java.util.Optional;
import java.util.function.Consumer;

/**
 * Places blocks in a rotated local coordinate frame, so a structure is designed once and generated facing any of the
 * four cardinal directions.
 *
 * <h2>Local frame</h2>
 * <ul>
 *   <li>{@code (0, 0, 0)} is the origin, normally the first free block above the surface at the structure centre.</li>
 *   <li>{@code +z} is "forward", the structure's {@link #facing()}; {@code -z} is the back.</li>
 *   <li>{@code +y} is up.</li>
 *   <li>{@code +x} is {@code facing.getCounterClockWise()} (for a structure facing south, +x is east, exactly like
 *       vanilla structure templates with {@link Rotation#NONE}).</li>
 * </ul>
 * Block states are written in local orientation (design everything as if facing south) and rotated with
 * {@link BlockState#rotate(Rotation)}, which handles stairs, logs, doors, trapdoors, ladders, chests, barrels,
 * furnaces, lecterns, beds, rails, tripwire, walls and fences.
 *
 * <h2>Modes</h2>
 * <ul>
 *   <li><b>Feature</b> ({@link #StructurePlacer3D(WorldGenLevel, RandomSource, BlockPos, Direction)}): writes anywhere
 *       the feature is allowed to (its 3x3 chunks).</li>
 *   <li><b>Clipped</b> ({@link #clipped}): for multi-chunk structures. Every write outside the clip box (the chunk being
 *       generated) is skipped, so the same build can run once per chunk.</li>
 *   <li><b>Measuring</b> ({@link #measuring}): touches no world; records the bounding box of every write.</li>
 * </ul>
 * Palette picks, ruin decay and loot seeds are derived from the block's world position, never from call order, so a
 * clipped build produces exactly the blocks a full build would, chunk by chunk.
 *
 * <h2>Terrain adaptation</h2>
 * {@link #fillFoundationDownward} (anti-floating), {@link #carveInteriorAir} (anti-burying) and
 * {@link #encaseAndCarve} (cave-proof shells for interiors dug into mountains).
 */
public final class StructurePlacer3D {
    private static final int FLAGS = Block.UPDATE_CLIENTS;
    private static final long PALETTE_SALT = 0x5DEECE66DL;
    private static final long DECAY_SALT = 0x2545F4914F6CDD1DL;
    private static final long LOOT_SALT = 0x9E3779B97F4A7C15L;
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    private final WorldGenLevel level;          // null when measuring
    private final RandomSource random;
    private final BlockPos origin;
    private final Direction facing;
    private final Rotation rotation;
    private final long blockSeed;
    private final BoundingBox clip;             // null = unclipped
    private final Bounds measure;               // non-null = measuring mode

    /** Feature mode. */
    public StructurePlacer3D(WorldGenLevel level, RandomSource random, BlockPos origin, Direction facing) {
        this(level, random, origin, facing, random.nextLong(), null, null);
    }

    private StructurePlacer3D(WorldGenLevel level, RandomSource random, BlockPos origin, Direction facing,
                              long blockSeed, BoundingBox clip, Bounds measure) {
        if (!facing.getAxis().isHorizontal()) {
            throw new IllegalArgumentException("Structures can only face a horizontal direction, got " + facing);
        }
        this.level = level;
        this.random = random;
        this.origin = origin.immutable();
        this.facing = facing;
        this.rotation = rotationFor(facing);
        this.blockSeed = blockSeed;
        this.clip = clip;
        this.measure = measure;
    }

    /** Clipped mode: only writes inside {@code clip} (the chunk being generated) take effect. */
    public static StructurePlacer3D clipped(WorldGenLevel level, BlockPos origin, Direction facing, long seed, BoundingBox clip) {
        return new StructurePlacer3D(level, RandomSource.create(seed), origin, facing, seed, clip, null);
    }

    /** Measuring mode: no world access; {@link #measuredBounds()} afterwards covers every write. */
    public static StructurePlacer3D measuring(BlockPos origin, Direction facing, long seed) {
        return new StructurePlacer3D(null, RandomSource.create(seed), origin, facing, seed, null, new Bounds());
    }

    /**
     * A sub-frame (e.g. one house of a village) at local {@code (x, y, z)} facing local {@code localFacing}, sharing
     * this placer's world, clip, measurement and seed.
     */
    public StructurePlacer3D child(int x, int y, int z, Direction localFacing) {
        return new StructurePlacer3D(level, random, toWorld(x, y, z), toWorld(localFacing), blockSeed, clip, measure);
    }

    /** The rotation that turns a south-facing design into one facing {@code facing}. */
    public static Rotation rotationFor(Direction facing) {
        return switch (facing) {
            case WEST -> Rotation.CLOCKWISE_90;
            case NORTH -> Rotation.CLOCKWISE_180;
            case EAST -> Rotation.COUNTERCLOCKWISE_90;
            default -> Rotation.NONE;
        };
    }

    /** Local-to-world transform without a placer (for planning at structure-start time). */
    public static BlockPos toWorld(BlockPos origin, Direction facing, int x, int y, int z) {
        return toWorld(origin, rotationFor(facing), x, y, z);
    }

    /**
     * {@code origin.offset(new BlockPos(x, y, z).rotate(rotation))} with the rotation done in ints, so one
     * {@link BlockPos} is made per position instead of three (same result as BlockPos#rotate).
     */
    private static BlockPos toWorld(BlockPos origin, Rotation rotation, int x, int y, int z) {
        int rx, rz;
        switch (rotation) {
            case CLOCKWISE_90 -> { rx = -z; rz = x; }
            case CLOCKWISE_180 -> { rx = -x; rz = -z; }
            case COUNTERCLOCKWISE_90 -> { rx = z; rz = -x; }
            default -> { rx = x; rz = z; }
        }
        return new BlockPos(origin.getX() + rx, origin.getY() + y, origin.getZ() + rz);
    }

    public WorldGenLevel level() {
        return level;
    }

    public RandomSource random() {
        return random;
    }

    public BlockPos origin() {
        return origin;
    }

    public Direction facing() {
        return facing;
    }

    public Rotation rotation() {
        return rotation;
    }

    public boolean isMeasuring() {
        return measure != null;
    }

    public Optional<BoundingBox> measuredBounds() {
        return measure == null ? Optional.empty() : measure.box();
    }

    // ------------------------------------------------------------------------------------------------
    // Coordinate transforms
    // ------------------------------------------------------------------------------------------------

    public BlockPos toWorld(int x, int y, int z) {
        return toWorld(origin, rotation, x, y, z);
    }

    /**
     * True when this is a clipped build and the local box {@code [min..max]} (inclusive) lies wholly outside the clip,
     * so nothing in it can be written. Big structures are rebuilt once per chunk they overlap, so most of their boxes
     * miss any one chunk: skipping those outright saves the per-block hashing, rotation and position work (output
     * unchanged, since every write outside the clip is dropped anyway).
     */
    private boolean boxOutsideClip(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        if (clip == null || measure != null) {
            return false;
        }
        BlockPos a = toWorld(minX, minY, minZ);
        BlockPos b = toWorld(maxX, maxY, maxZ);
        return Math.max(a.getX(), b.getX()) < clip.minX() || Math.min(a.getX(), b.getX()) > clip.maxX()
                || Math.max(a.getY(), b.getY()) < clip.minY() || Math.min(a.getY(), b.getY()) > clip.maxY()
                || Math.max(a.getZ(), b.getZ()) < clip.minZ() || Math.min(a.getZ(), b.getZ()) > clip.maxZ();
    }

    /** True when a write at world {@code pos} is certain to be dropped by the clip (never when measuring). */
    private boolean clippedAway(BlockPos pos) {
        return measure == null && clip != null && !clip.isInside(pos);
    }

    /** Converts a direction from the local (south-facing design) frame into the world frame. */
    public Direction toWorld(Direction local) {
        return rotation.rotate(local);
    }

    public BlockState rotate(BlockState localState) {
        return localState.rotate(rotation);
    }

    // ------------------------------------------------------------------------------------------------
    // Low-level world access (all mode handling lives here)
    // ------------------------------------------------------------------------------------------------

    private boolean writable(BlockPos pos) {
        return (clip == null || clip.isInside(pos)) && !level.isOutsideBuildHeight(pos.getY());
    }

    private boolean columnWritable(BlockPos pos) {
        return clip == null || (pos.getX() >= clip.minX() && pos.getX() <= clip.maxX()
                && pos.getZ() >= clip.minZ() && pos.getZ() <= clip.maxZ());
    }

    private void write(BlockPos pos, BlockState worldState) {
        if (measure != null) {
            measure.include(pos);
        } else if (writable(pos)) {
            level.setBlock(pos, worldState, FLAGS);
        }
    }

    /** Reads a block; outside the clip box (or when measuring) everything reads as air. */
    private BlockState read(BlockPos pos) {
        if (measure != null || (clip != null && !clip.isInside(pos)) || level.isOutsideBuildHeight(pos.getY())) {
            return AIR;
        }
        return level.getBlockState(pos);
    }

    private long hash(BlockPos pos, long salt) {
        long h = blockSeed ^ salt;
        h = mix(h ^ pos.getX() * 0x9E3779B97F4A7C15L);
        h = mix(h ^ pos.getY() * 0xC2B2AE3D27D4EB4FL);
        return mix(h ^ pos.getZ() * 0x165667B19E3779F9L);
    }

    private static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    /** A position-seeded chance in [0, 1): the same block always gets the same roll. */
    public float chanceAt(int x, int y, int z, long salt) {
        return (hash(toWorld(x, y, z), salt) >>> 40) * 0x1.0p-24f;
    }

    // ------------------------------------------------------------------------------------------------
    // Reading
    // ------------------------------------------------------------------------------------------------

    /**
     * True if this placer may write somewhere in local column {@code (x, z)}: always when measuring or unclipped,
     * otherwise only inside the clip box. Large builds use it to skip whole columns outside the current chunk.
     */
    public boolean isColumnWritable(int x, int z) {
        return measure != null || columnWritable(toWorld(x, 0, z));
    }

    public BlockState get(int x, int y, int z) {
        return read(toWorld(x, y, z));
    }

    public boolean isReplaceable(int x, int y, int z) {
        return isReplaceable(get(x, y, z));
    }

    public static boolean isReplaceable(BlockState state) {
        return (state.isAir() || state.canBeReplaced()) && state.getFluidState().isEmpty();
    }

    /**
     * Solid, natural ground a foundation can rest on: stone, dirt, sand, snow blocks, etc. (a full collision cube that
     * is not a fluid, leaves or logs). Air, fluids, leaves, logs and plants are not solid terrain.
     */
    public static boolean isSolidTerrain(BlockGetter level, BlockPos pos, BlockState state) {
        return !state.isAir()
                && state.getFluidState().isEmpty()
                && !state.canBeReplaced()
                && !state.is(BlockTags.LEAVES)
                && !state.is(BlockTags.LOGS)
                && state.isCollisionShapeFullBlock(level, pos);
    }

    /** {@link #isSolidTerrain(BlockGetter, BlockPos, BlockState)} at local {@code (x, y, z)}. */
    public boolean isSolidTerrain(int x, int y, int z) {
        BlockPos pos = toWorld(x, y, z);
        BlockState state = read(pos);
        return !state.isAir() && isSolidTerrain(level, pos, state);
    }

    /**
     * Local y of the first free block above the surface at local column {@code (x, z)}. Only meaningful for columns
     * this placer may write (in clipped/measuring mode other columns report 0).
     */
    public int surfaceY(int x, int z) {
        BlockPos world = toWorld(x, 0, z);
        if (measure != null || !columnWritable(world)) {
            return 0;
        }
        return SiteSurvey.surfaceY(level, world.getX(), world.getZ()) - origin.getY();
    }

    // ------------------------------------------------------------------------------------------------
    // Site validation in the local frame (feature mode)
    // ------------------------------------------------------------------------------------------------

    /** Samples corners, edge midpoints and the centre of the local rectangle {@code [minX..maxX] x [minZ..maxZ]}. */
    public SiteSurvey surveyCorners(int minX, int minZ, int maxX, int maxZ) {
        SiteSurvey.Accumulator acc = new SiteSurvey.Accumulator(level, origin);
        int midX = (minX + maxX) / 2;
        int midZ = (minZ + maxZ) / 2;
        for (int x : new int[]{minX, midX, maxX}) {
            for (int z : new int[]{minZ, midZ, maxZ}) {
                BlockPos world = toWorld(x, 0, z);
                acc.sample(world.getX(), world.getZ());
            }
        }
        return acc.result();
    }

    /** Samples every column of the local rectangle {@code [minX..maxX] x [minZ..maxZ]}. */
    public SiteSurvey surveyGrid(int minX, int minZ, int maxX, int maxZ) {
        SiteSurvey.Accumulator acc = new SiteSurvey.Accumulator(level, origin);
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                BlockPos world = toWorld(x, 0, z);
                acc.sample(world.getX(), world.getZ());
            }
        }
        return acc.result();
    }

    // ------------------------------------------------------------------------------------------------
    // Writing
    // ------------------------------------------------------------------------------------------------

    /** Places a block (given in local orientation) unconditionally. */
    public void place(int x, int y, int z, BlockState localState) {
        BlockPos pos = toWorld(x, y, z);
        if (clippedAway(pos)) {
            return;
        }
        write(pos, rotate(localState));
    }

    public void place(int x, int y, int z, Block block) {
        place(x, y, z, block.defaultBlockState());
    }

    /** Places a palette block chosen from the block's position (deterministic). */
    public void place(int x, int y, int z, BlockPalette palette) {
        BlockPos pos = toWorld(x, y, z);
        if (clippedAway(pos)) {
            return;
        }
        write(pos, rotate(palette.pick(hash(pos, PALETTE_SALT))));
    }

    /** Places only where the current block is air or replaceable (grass, flowers, snow layers). */
    public boolean placeIfReplaceable(int x, int y, int z, BlockState localState) {
        if (!isReplaceable(x, y, z)) {
            return false;
        }
        place(x, y, z, localState);
        return true;
    }

    public boolean placeIfReplaceable(int x, int y, int z, BlockPalette palette) {
        if (!isReplaceable(x, y, z)) {
            return false;
        }
        place(x, y, z, palette);
        return true;
    }

    /** Ruin decay: skips the block with probability {@code decayChance} (use 0.10-0.15 on upper edges). */
    public void placeDecayed(int x, int y, int z, BlockPalette palette, float decayChance) {
        if (chanceAt(x, y, z, DECAY_SALT) >= decayChance) {
            place(x, y, z, palette);
        }
    }

    /** Ruin decay on an existing build: knocks the block out (to air) with probability {@code chance}. */
    public void decay(int x, int y, int z, float chance) {
        if (chanceAt(x, y, z, DECAY_SALT ^ 1) < chance) {
            place(x, y, z, AIR);
        }
    }

    /** Fills the local box (inclusive) with a palette. */
    public void fill(int minX, int minY, int minZ, int maxX, int maxY, int maxZ, BlockPalette palette) {
        if (boxOutsideClip(minX, minY, minZ, maxX, maxY, maxZ)) {
            return;
        }
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    place(x, y, z, palette);
                }
            }
        }
    }

    public void fill(int minX, int minY, int minZ, int maxX, int maxY, int maxZ, BlockState localState) {
        fill(minX, minY, minZ, maxX, maxY, maxZ, BlockPalette.of(localState));
    }

    /** Replaces only solid terrain at the position (used for ore veins and fossils embedded in rock). */
    public void replaceSolidTerrain(int x, int y, int z, BlockState localState) {
        if (measure != null || isSolidTerrain(x, y, z)) {
            place(x, y, z, localState);
        }
    }

    /**
     * Anti-burying: clears the local box (inclusive) to air so hillsides never clip into interiors. Fluids are cleared
     * too, so a structure carved into a riverbank stays dry.
     */
    public void carveInteriorAir(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        if (boxOutsideClip(minX, minY, minZ, maxX, maxY, maxZ)) {
            return;
        }
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    BlockPos pos = toWorld(x, y, z);
                    if (measure != null || !read(pos).isAir()) {
                        write(pos, AIR);
                    }
                }
            }
        }
    }

    /**
     * Anti-floating: fills downward from local {@code startY} (inclusive) until it reaches solid terrain, so a structure
     * built over a drop on a steep ridge sits on a proper skirt instead of hovering. Water, leaves and plants are filled
     * through. Returns the number of blocks placed (0 if {@code startY} is already solid ground).
     */
    public int fillFoundationDownward(int x, int startY, int z, int maxDepth, BlockPalette palette) {
        int placed = 0;
        for (int y = startY; y > startY - maxDepth; y--) {
            BlockPos pos = toWorld(x, y, z);
            if (measure == null) {
                if (!columnWritable(pos) || level.isOutsideBuildHeight(pos.getY())) {
                    break;
                }
                BlockState state = level.getBlockState(pos);
                if (isSolidTerrain(level, pos, state)) {
                    break;
                }
            }
            write(pos, rotate(palette.pick(hash(pos, PALETTE_SALT))));
            placed++;
        }
        return placed;
    }

    /** Local predicate deciding which cells of an encasement box are interior (carved to air). */
    @FunctionalInterface
    public interface Interior {
        boolean contains(int x, int y, int z);
    }

    /**
     * Cave-proof interiors: within the local box {@code [min..max]} (the interior plus a shell margin), carves every
     * {@code interior} cell to air and seals every other cell:
     * <ul>
     *   <li>below the column's surface, any non-solid cell (cave air, aquifer water or lava, gravel pockets...) becomes
     *       {@code rock}, so caves and ravines can never open into the walls, floor or ceiling;</li>
     *   <li>at or above the surface (a thin peak or the cliff face), cells within {@link #EXPOSED_SHELL} blocks of
     *       the interior become {@code masonry}, so the interior is still fully enclosed by a shell that follows its
     *       shape, instead of a hole or a rectangular slab.</li>
     * </ul>
     * Natural solid rock is kept as-is. Reads are limited to each column being written, so this is safe in clipped
     * builds.
     */
    public void encaseAndCarve(int minX, int minY, int minZ, int maxX, int maxY, int maxZ,
                               Interior interior, BlockPalette rock, BlockPalette masonry) {
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                BlockPos column = toWorld(x, 0, z);
                if (measure == null && !columnWritable(column)) {
                    continue;
                }
                int surface = measure != null ? Integer.MAX_VALUE
                        : SiteSurvey.surfaceY(level, column.getX(), column.getZ()) - origin.getY();
                for (int y = minY; y <= maxY; y++) {
                    BlockPos pos = toWorld(x, y, z);
                    if (interior.contains(x, y, z)) {
                        if (measure != null || !read(pos).isAir()) {
                            write(pos, AIR);
                        }
                    } else if (y >= surface) {
                        // Exposed shell hugs the interior (within EXPOSED_SHELL blocks) instead of filling the box,
                        // so a vault poking out of a slope gets a rounded rock cap, not a rectangular slab.
                        if (measure != null || nearInterior(interior, x, y, z, EXPOSED_SHELL)) {
                            write(pos, rotate(masonry.pick(hash(pos, PALETTE_SALT))));
                        }
                    } else if (measure != null || !isSolidTerrain(level, pos, read(pos))) {
                        write(pos, rotate(rock.pick(hash(pos, PALETTE_SALT))));
                    }
                }
            }
        }
    }

    /** Thickness of the masonry shell where an encased interior rises above the terrain surface. */
    public static final int EXPOSED_SHELL = 3;

    private static boolean nearInterior(Interior interior, int x, int y, int z, int margin) {
        for (int dx = -margin; dx <= margin; dx++) {
            for (int dy = -margin; dy <= margin; dy++) {
                for (int dz = -margin; dz <= margin; dz++) {
                    if (interior.contains(x + dx, y + dy, z + dz)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    // ------------------------------------------------------------------------------------------------
    // Shapes
    // ------------------------------------------------------------------------------------------------

    /** True if local column {@code (x, z)} lies in a disc of the given radius (smoothed so small discs look round). */
    public static boolean inDisc(int x, int z, double radius) {
        return x * x + z * z <= radius * radius + radius * 0.5;
    }

    /** True if local column {@code (x, z)} lies on the one-block-wide ring of the given radius. */
    public static boolean onRing(int x, int z, double radius) {
        double d2 = x * x + z * z;
        return d2 >= (radius - 0.5) * (radius - 0.5) && d2 <= (radius + 0.5) * (radius + 0.5);
    }

    public void disc(int y, double radius, BlockPalette palette) {
        int r = (int) Math.ceil(radius);
        if (boxOutsideClip(-r, y, -r, r, y, r)) {
            return;
        }
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                if (inDisc(x, z, radius)) {
                    place(x, y, z, palette);
                }
            }
        }
    }

    /** A solid ellipsoid centred at local {@code (cx, cy, cz)} with radii {@code rx, ry, rz} (for sculpture). */
    public void ellipsoid(double cx, double cy, double cz, double rx, double ry, double rz, BlockPalette palette) {
        if (boxOutsideClip((int) Math.floor(cx - rx), (int) Math.floor(cy - ry), (int) Math.floor(cz - rz),
                (int) Math.ceil(cx + rx), (int) Math.ceil(cy + ry), (int) Math.ceil(cz + rz))) {
            return;
        }
        for (int x = (int) Math.floor(cx - rx); x <= (int) Math.ceil(cx + rx); x++) {
            for (int y = (int) Math.floor(cy - ry); y <= (int) Math.ceil(cy + ry); y++) {
                for (int z = (int) Math.floor(cz - rz); z <= (int) Math.ceil(cz + rz); z++) {
                    double dx = (x - cx) / rx, dy = (y - cy) / ry, dz = (z - cz) / rz;
                    if (dx * dx + dy * dy + dz * dz <= 1.0) {
                        place(x, y, z, palette);
                    }
                }
            }
        }
    }

    /**
     * A capsule (a rod with rounded ends) from {@code (x0, y0, z0)} to {@code (x1, y1, z1)}, its radius tapering from
     * {@code r0} to {@code r1}: limbs, necks, tails and horns for sculpture.
     */
    public void capsule(double x0, double y0, double z0, double x1, double y1, double z1, double r0, double r1,
                        BlockPalette palette) {
        double rMax = Math.max(r0, r1);
        if (boxOutsideClip((int) Math.floor(Math.min(x0, x1) - rMax), (int) Math.floor(Math.min(y0, y1) - rMax),
                (int) Math.floor(Math.min(z0, z1) - rMax), (int) Math.ceil(Math.max(x0, x1) + rMax),
                (int) Math.ceil(Math.max(y0, y1) + rMax), (int) Math.ceil(Math.max(z0, z1) + rMax))) {
            return;
        }
        double length = Math.sqrt((x1 - x0) * (x1 - x0) + (y1 - y0) * (y1 - y0) + (z1 - z0) * (z1 - z0));
        int steps = Math.max(1, (int) Math.ceil(length * 2));
        for (int i = 0; i <= steps; i++) {
            double t = i / (double) steps, r = r0 + (r1 - r0) * t;
            ellipsoid(x0 + (x1 - x0) * t, y0 + (y1 - y0) * t, z0 + (z1 - z0) * t, r, r, r, palette);
        }
    }

    /**
     * A framed rectangular shell, never a flat boxy wall: 2x2 corner pillars and 1x2 intermediate pillars (every
     * {@code pillarSpacing} blocks) stand on the outer rectangle {@code [minX..maxX] x [minZ..maxZ]}, while the infill
     * wall sits one block behind them on the rectangle inset by one. The interior is the rectangle inset by two.
     * Leave {@code pillarSpacing <= 0} for corner pillars only.
     */
    public void framedBox(int minX, int minZ, int maxX, int maxZ, int minY, int maxY,
                          BlockPalette pillar, BlockPalette infill, int pillarSpacing) {
        int iMinX = minX + 1, iMaxX = maxX - 1, iMinZ = minZ + 1, iMaxZ = maxZ - 1;
        for (int y = minY; y <= maxY; y++) {
            for (int x = iMinX; x <= iMaxX; x++) {
                place(x, y, iMinZ, infill);
                place(x, y, iMaxZ, infill);
            }
            for (int z = iMinZ + 1; z < iMaxZ; z++) {
                place(iMinX, y, z, infill);
                place(iMaxX, y, z, infill);
            }
            for (int[] c : new int[][]{{minX, minZ, 1, 1}, {maxX, minZ, -1, 1}, {minX, maxZ, 1, -1}, {maxX, maxZ, -1, -1}}) {
                int cx = c[0], cz = c[1], sx = c[2], sz = c[3];
                place(cx, y, cz, pillar);
                place(cx + sx, y, cz, pillar);
                place(cx, y, cz + sz, pillar);
                place(cx + sx, y, cz + sz, pillar);
            }
            if (pillarSpacing > 0) {
                for (int x = minX + pillarSpacing; x < maxX - 1; x += pillarSpacing) {
                    place(x, y, minZ, pillar);
                    place(x, y, iMinZ, pillar);
                    place(x, y, maxZ, pillar);
                    place(x, y, iMaxZ, pillar);
                }
                for (int z = minZ + pillarSpacing; z < maxZ - 1; z += pillarSpacing) {
                    place(minX, y, z, pillar);
                    place(iMinX, y, z, pillar);
                    place(maxX, y, z, pillar);
                    place(iMaxX, y, z, pillar);
                }
            }
        }
    }

    /**
     * Stair trim (eaves, sills, buttress caps) along a straight local line from {@code (x0, z0)} to {@code (x1, z1)},
     * each stair facing {@code localFacing}; {@code upsideDown} gives an overhanging eave/corbel.
     */
    public void stairTrim(int x0, int z0, int x1, int z1, int y, Block stairs, Direction localFacing, boolean upsideDown) {
        BlockState state = stairs.defaultBlockState()
                .setValue(StairBlock.FACING, localFacing)
                .setValue(StairBlock.HALF, upsideDown ? Half.TOP : Half.BOTTOM);
        int dx = Integer.signum(x1 - x0), dz = Integer.signum(z1 - z0);
        int x = x0, z = z0;
        while (true) {
            placeIfReplaceable(x, y, z, state);
            if (x == x1 && z == z1) {
                break;
            }
            x += dx;
            z += dz;
        }
    }

    /**
     * An auto-graded walkway from walking position {@code (x0, y0, z0)} to {@code (x1, y1, z1)}: first along x, then
     * along z. Height is interpolated over the path; every one-block change becomes a stair facing the climb. The deck
     * is {@code 2 * halfWidth + 1} wide with fence railings on both sides, headroom is carved, and log stilts are
     * driven down to solid ground every 4 blocks, so the same call makes a ground-level path, a staircase or a bridge.
     * If the climb is steeper than one block per step, the last stretch is steeper (callers should avoid that).
     */
    public void walkway(int x0, int y0, int z0, int x1, int y1, int z1, int halfWidth,
                        BlockState deck, Block stairs, BlockState railing, BlockPalette stilts) {
        walkway(x0, y0, z0, x1, y1, z1, halfWidth, deck, stairs, railing, stilts, null, 0);
    }

    /** {@link #walkway} that also sets {@code lamp} on both railings every {@code lampEvery} steps. */
    public void walkway(int x0, int y0, int z0, int x1, int y1, int z1, int halfWidth,
                        BlockState deck, Block stairs, BlockState railing, BlockPalette stilts,
                        BlockState lamp, int lampEvery) {
        int steps = Math.abs(x1 - x0) + Math.abs(z1 - z0);
        if (steps == 0) {
            return;
        }
        int[][] path = new int[steps + 1][3];
        int x = x0, z = z0;
        for (int i = 0; i <= steps; i++) {
            path[i][0] = x;
            path[i][2] = z;
            path[i][1] = y0 + (int) Math.round((y1 - y0) * (double) i / steps);
            if (i < steps) {
                if (x != x1) {
                    x += Integer.signum(x1 - x);
                } else {
                    z += Integer.signum(z1 - z);
                }
            }
        }
        for (int i = 0; i <= steps; i++) {
            int[] here = path[i];
            int[] next = path[Math.min(i + 1, steps)];
            int[] prev = path[Math.max(i - 1, 0)];
            Direction travel = i < steps ? direction(here, next) : direction(prev, here);
            Direction side = travel.getClockWise();
            int walkY = here[1];
            BlockState surfaceBlock = deck;
            if (i > 0 && here[1] > prev[1]) {
                surfaceBlock = stairs.defaultBlockState().setValue(StairBlock.FACING, direction(prev, here));
            } else if (i < steps && next[1] < here[1]) {
                surfaceBlock = stairs.defaultBlockState().setValue(StairBlock.FACING, direction(next, here));
            }
            for (int w = -halfWidth - 1; w <= halfWidth + 1; w++) {
                int cx = here[0] + side.getStepX() * w;
                int cz = here[2] + side.getStepZ() * w;
                boolean edge = Math.abs(w) == halfWidth + 1;
                carveInteriorAir(cx, walkY, cz, cx, walkY + 2, cz);
                if (edge) {
                    place(cx, walkY - 1, cz, deck);
                    place(cx, walkY, cz, railing);
                    if (lamp != null && lampEvery > 0 && i % lampEvery == 0) {
                        place(cx, walkY + 1, cz, lamp);
                    }
                    if (i % 4 == 0) {
                        fillFoundationDownward(cx, walkY - 2, cz, 48, stilts);
                    }
                } else {
                    place(cx, walkY - 1, cz, surfaceBlock);
                }
            }
        }
    }

    private static Direction direction(int[] from, int[] to) {
        int dx = to[0] - from[0], dz = to[2] - from[2];
        if (dx > 0) return Direction.EAST;
        if (dx < 0) return Direction.WEST;
        return dz > 0 ? Direction.SOUTH : Direction.NORTH;
    }

    // ------------------------------------------------------------------------------------------------
    // Loot and entities (entities spawn only in the pass whose clip box contains them, never when measuring)
    // ------------------------------------------------------------------------------------------------

    /** Places a container (chest, barrel, ...) in local orientation and assigns it a loot table. */
    public void placeLootContainer(int x, int y, int z, BlockState localState, ResourceKey<LootTable> lootTable) {
        place(x, y, z, localState);
        BlockPos pos = toWorld(x, y, z);
        if (measure == null && writable(pos)) {
            RandomizableContainer.setBlockEntityLootTable(level, RandomSource.create(hash(pos, LOOT_SALT)), pos, lootTable);
        }
    }

    /**
     * Spawns an entity standing at local {@code (x, y, z)}, facing the structure's front. Mobs are equipped as if
     * naturally spawned; {@code configure} runs before the entity is added (e.g. to set a villager profession).
     */
    public <T extends Entity> T spawnEntity(EntityType<T> type, int x, int y, int z, Consumer<T> configure) {
        BlockPos pos = toWorld(x, y, z);
        if (measure != null || !writable(pos)) {
            return null;
        }
        T entity = type.create(level.getLevel(), EntitySpawnReason.STRUCTURE);
        if (entity == null) {
            return null;
        }
        entity.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        float yaw = facing.toYRot();
        entity.setYRot(yaw);
        entity.setYHeadRot(yaw);
        if (entity instanceof Mob mob) {
            mob.setYBodyRot(yaw);
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), EntitySpawnReason.STRUCTURE, null);
        }
        configure.accept(entity);
        level.addFreshEntityWithPassengers(entity);
        return entity;
    }

    /** Spawns a persistent (never despawning) mob at local {@code (x, y, z)}. */
    public <T extends Mob> T spawnPersistentMob(EntityType<T> type, int x, int y, int z) {
        return spawnEntity(type, x, y, z, Mob::setPersistenceRequired);
    }

    /**
     * Spawns a structure's guardian boss at local {@code (x, y, z)}: a persistent, visibly named mob with boosted
     * attributes and enchanted gear that never drops, tagged {@code td_boss:<wonderId>} so
     * {@link io.github.tdmods.core.guardian.GuardianBossController} lets it summon waves of goons.
     */
    public Mob spawnGuardianBoss(io.github.tdmods.core.guardian.GuardianSpec spec, String wonderId, int x, int y, int z) {
        return spawnEntity(spec.type(), x, y, z, mob -> {
            spec.apply(mob, level.registryAccess());
            mob.addTag(io.github.tdmods.core.guardian.GuardianBossController.GUARDIAN_TAG);
            mob.addTag(io.github.tdmods.core.guardian.GuardianBossController.BOSS_TAG_PREFIX + wonderId);
        });
    }

    /** Spawns a static elite guard (same treatment as a boss, without summoning), tagged {@code td_elite:<wonderId>}. */
    public Mob spawnEliteGuard(io.github.tdmods.core.guardian.GuardianSpec spec, String wonderId, int x, int y, int z) {
        return spawnEntity(spec.type(), x, y, z, mob -> {
            spec.apply(mob, level.registryAccess());
            mob.addTag(io.github.tdmods.core.guardian.GuardianBossController.GUARDIAN_TAG);
            mob.addTag(io.github.tdmods.core.guardian.GuardianBossController.ELITE_TAG_PREFIX + wonderId);
        });
    }

    /** Spawns a chest minecart with a loot table at local {@code (x, y, z)} (place it on a rail). */
    public void spawnChestMinecart(EntityType<MinecartChest> type, int x, int y, int z, ResourceKey<LootTable> lootTable) {
        BlockPos pos = toWorld(x, y, z);
        spawnEntity(type, x, y, z, cart -> {
            cart.setContainerLootTable(lootTable);
            cart.setContainerLootTableSeed(hash(pos, LOOT_SALT));
        });
    }

    /** Running bounding box of every write (measuring mode). */
    private static final class Bounds {
        private int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        private int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;

        void include(BlockPos pos) {
            minX = Math.min(minX, pos.getX());
            minY = Math.min(minY, pos.getY());
            minZ = Math.min(minZ, pos.getZ());
            maxX = Math.max(maxX, pos.getX());
            maxY = Math.max(maxY, pos.getY());
            maxZ = Math.max(maxZ, pos.getZ());
        }

        Optional<BoundingBox> box() {
            return minX > maxX ? Optional.empty() : Optional.of(new BoundingBox(minX, minY, minZ, maxX, maxY, maxZ));
        }
    }
}
