package io.github.tdexpeditions.world.mega;

import io.github.tdexpeditions.Expedition;
import io.github.tdexpeditions.Megastructure;
import io.github.tdmods.core.build.BlockPalette;
import io.github.tdmods.core.build.Builders;
import io.github.tdmods.core.build.Palettes;
import io.github.tdmods.core.build.StructurePlacer3D;
import io.github.tdmods.core.structure.LocalTerrain;
import io.github.tdmods.core.structure.StructurePlan;
import io.github.tdmods.core.structure.TerrainSampler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;

import java.util.Optional;

/**
 * The Great Valley Aqueduct &amp; Sunken Reservoir Fortress.
 *
 * <p>Local frame: origin on the valley floor, the aqueduct runs along local x from {@code -west} to {@code +east}
 * (60-120 blocks), {@code y = 0} is the valley floor. Two tiers of Roman arches carry a water channel:
 * <ul>
 *   <li>Tier 1 (y 0..15): 2-thick piers every 9 blocks with 15-block-tall semicircular arches between them.</li>
 *   <li>Tier 2 (y 16..22): smaller arches on the same piers.</li>
 *   <li>Deck (y 23): stone bricks with a 3-wide water channel (y 24) between parapets and an upside-down-stair
 *       cornice.</li>
 * </ul>
 * Piers stand on foundations down to the valley rock. At the east end, on the cliff, a 30x25 fortified water-gate
 * bastion receives the channel: a sunken reservoir courtyard, a three-storey barracks wing, an armory wing and a
 * waterwheel room, behind crenellated walls with a door out to the hillside.
 */
public record ValleyAqueductPlan(Header header, int west, int east) implements StructurePlan {
    public static final Identifier TYPE = Megastructure.VALLEY_AQUEDUCT.identifier();

    static final int DECK = 23, PIER_EVERY = 9, BASTION_L = 30, BASTION_HALF_W = 12;
    static final int MIN_SPAN = 60, MAX_SPAN = 120, MAX_ARM = 70;

    private static final BlockPalette STONE = Palettes.WEATHERED_STONE_BRICKS;

    // ------------------------------------------------------------------------------------------------
    // Planning
    // ------------------------------------------------------------------------------------------------

    public static Optional<ValleyAqueductPlan> plan(TerrainSampler terrain, int centerX, int centerZ, long seed) {
        int floor = terrain.surfaceY(centerX, centerZ);
        BlockPos origin = new BlockPos(centerX, floor, centerZ);
        Optional<ValleyAqueductPlan> best = Optional.empty();
        int bestScore = Integer.MAX_VALUE;
        for (Direction axis : new Direction[]{Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.NORTH}) {
            // Local +x = facing.getCounterClockWise() = axis.
            Direction facing = axis.getClockWise();
            LocalTerrain t = new LocalTerrain(terrain, origin, facing);
            int east = anchor(t, 1), west = anchor(t, -1);
            if (east < 0 || west < 0) {
                continue;
            }
            int span = east + west;
            if (span < MIN_SPAN || span > MAX_SPAN || !bastionFits(t, east)) {
                continue;
            }
            int score = Math.abs(span - 100);
            if (score < bestScore) {
                bestScore = score;
                best = Optional.of(new ValleyAqueductPlan(new Header(origin, facing, seed), west, east));
            }
        }
        return best;
    }

    /** Distance along local x (in direction {@code sign}) to where the valley side climbs to deck height. */
    private static int anchor(LocalTerrain t, int sign) {
        for (int d = 12; d <= MAX_ARM; d++) {
            if (t.surface(sign * d, 0) >= DECK - 1) {
                return d;
            }
        }
        return -1;
    }

    /** The bastion needs dry ground near deck level on the east cliff. */
    private static boolean bastionFits(LocalTerrain t, int east) {
        for (int x : new int[]{east + 4, east + 15, east + BASTION_L - 2}) {
            for (int z : new int[]{-BASTION_HALF_W, 0, BASTION_HALF_W}) {
                int s = t.surface(x, z);
                if (t.liquid(x, z) || s < DECK - 8 || s > DECK + 18) {
                    return false;
                }
            }
        }
        return true;
    }

    // ------------------------------------------------------------------------------------------------
    // Persistence
    // ------------------------------------------------------------------------------------------------

    public static ValleyAqueductPlan load(Header header, CompoundTag data) {
        return new ValleyAqueductPlan(header, data.getIntOr("west", 40), data.getIntOr("east", 40));
    }

    @Override
    public Identifier type() {
        return TYPE;
    }

    @Override
    public void save(CompoundTag data) {
        data.putInt("west", west);
        data.putInt("east", east);
    }

    // ------------------------------------------------------------------------------------------------
    // Building
    // ------------------------------------------------------------------------------------------------

    @Override
    public void build(StructurePlacer3D p) {
        buildAqueduct(p);
        buildBastion(p, east);
    }

    /** Underside of a 7-wide semicircular arch springing at {@code spring}: u = 0..6 across the opening. */
    static int archUnderside(int u, int spring) {
        return spring + (int) Math.floor(Math.sqrt(Math.max(0, 12.25 - (u - 3) * (u - 3))));
    }

    private void buildAqueduct(StructurePlacer3D p) {
        for (int x = -west - 1; x < east; x++) {
            int phase = Math.floorMod(x + west, PIER_EVERY);
            boolean pier = phase < 2 || x == -west - 1;
            int u = phase - 2;
            p.carveInteriorAir(x, DECK + 1, -4, x, DECK + 4, 4);
            for (int z = -3; z <= 3; z++) {
                for (int y = 0; y < DECK; y++) {
                    boolean tier1 = y <= 15;
                    boolean solid = pier || y >= archUnderside(u, tier1 ? 11 : 18) || y == 15 || y == 16;
                    if (solid && pier && (y == 15 || y == 0)) {
                        p.place(x, y, z, Blocks.CHISELED_STONE_BRICKS);
                    } else if (solid) {
                        p.place(x, y, z, STONE);
                    }
                }
                if (pier) {
                    p.fillFoundationDownward(x, -1, z, 64, Palettes.FOUNDATION);
                }
                p.place(x, DECK, z, STONE);
            }
            // Channel: parapets, water, cornice.
            for (int z : new int[]{-3, -2, 2, 3}) {
                p.place(x, DECK + 1, z, STONE);
            }
            p.placeDecayed(x, DECK + 2, -2, BlockPalette.of(Blocks.STONE_BRICK_WALL), 0.1F);
            p.placeDecayed(x, DECK + 2, 2, BlockPalette.of(Blocks.STONE_BRICK_WALL), 0.1F);
            for (int z = -1; z <= 1; z++) {
                if (x == -west - 1) {
                    p.place(x, DECK + 1, z, STONE); // closes the channel's west end
                } else {
                    p.place(x, DECK + 1, z, Blocks.WATER);
                }
            }
            p.place(x, DECK - 1, -4, Blocks.STONE_BRICK_STAIRS.defaultBlockState()
                    .setValue(StairBlock.FACING, Direction.SOUTH).setValue(StairBlock.HALF, Half.TOP));
            p.place(x, DECK - 1, 4, Blocks.STONE_BRICK_STAIRS.defaultBlockState()
                    .setValue(StairBlock.FACING, Direction.NORTH).setValue(StairBlock.HALF, Half.TOP));
        }
    }

    private static void buildBastion(StructurePlacer3D p, int a) {
        int x0 = a, x1 = a + BASTION_L - 1, w = BASTION_HALF_W;
        int top = DECK + 12;
        p.carveInteriorAir(x0, DECK + 1, -w - 1, x1 + 2, top + 2, w + 1);
        for (int x = x0; x <= x1; x++) {
            for (int z = -w; z <= w; z++) {
                p.place(x, DECK, z, STONE);
                p.fillFoundationDownward(x, DECK - 1, z, 64, Palettes.FOUNDATION);
            }
        }
        p.framedBox(x0, -w, x1, w, DECK + 1, top, BlockPalette.of(Blocks.CHISELED_STONE_BRICKS), STONE, 6);
        for (int x = x0; x <= x1; x++) {
            for (int z = -w; z <= w; z++) {
                boolean wall = x <= x0 + 1 || x >= x1 - 1 || Math.abs(z) >= w - 1;
                if (wall && (x + z) % 2 == 0) {
                    p.placeDecayed(x, top + 1, z, BlockPalette.of(Blocks.STONE_BRICK_WALL), 0.1F);
                }
            }
        }
        buildReservoir(p, x0);
        buildWing(p, x0 + 2, x0 + 20, -w + 2, -w + 5, -w + 6, true);   // barracks
        buildWing(p, x0 + 2, x0 + 20, w - 5, w - 2, w - 6, false);     // armory
        buildWheelRoom(p, x0 + 21, x1 - 2, w);
        // Door out to the hillside.
        BlockState door = Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.EAST);
        p.carveInteriorAir(x1 - 1, DECK + 1, 0, x1 + 2, DECK + 3, 0);
        p.place(x1 - 1, DECK + 1, 0, door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        p.place(x1 - 1, DECK + 2, 0, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
    }

    /** The sunken reservoir courtyard, fed by the channel through a water-gate in the west wall. */
    private static void buildReservoir(StructurePlacer3D p, int x0) {
        int rx0 = x0 + 7, rx1 = x0 + 20;
        for (int x = rx0 - 1; x <= rx1 + 1; x++) {
            for (int z = -5; z <= 5; z++) {
                boolean rim = x == rx0 - 1 || x == rx1 + 1 || Math.abs(z) == 5;
                for (int y = DECK - 5; y <= DECK; y++) {
                    if (rim || y == DECK - 5) {
                        p.place(x, y, z, STONE);
                    } else {
                        p.place(x, y, z, y == DECK ? Blocks.AIR.defaultBlockState() : Blocks.WATER.defaultBlockState());
                    }
                }
            }
        }
        // Water-gate: the channel runs through the wall and spills into the reservoir.
        for (int x = x0; x < rx0; x++) {
            for (int z = -1; z <= 1; z++) {
                p.place(x, DECK + 1, z, Blocks.WATER);
                p.place(x, DECK + 2, z, Blocks.AIR);
                p.place(x, DECK + 3, z, Blocks.AIR);
            }
            p.place(x, DECK + 1, -2, STONE);
            p.place(x, DECK + 1, 2, STONE);
        }
        for (int z = -1; z <= 1; z++) {
            p.place(rx0, DECK, z, Blocks.WATER);
        }
        p.place(x0, DECK + 4, 0, Blocks.STONE_BRICK_STAIRS.defaultBlockState()
                .setValue(StairBlock.FACING, Direction.EAST).setValue(StairBlock.HALF, Half.TOP));
        // Colonnade standing on the reservoir rim (the wing partitions are at z = +-6).
        for (int x = rx0 - 1; x <= rx1 + 1; x += 4) {
            for (int z : new int[]{-5, 5}) {
                for (int y = DECK + 1; y <= DECK + 3; y++) {
                    p.place(x, y, z, Blocks.STONE_BRICK_WALL);
                }
                p.place(x, DECK + 4, z, Blocks.LANTERN);
            }
        }
    }

    /**
     * A three-storey wing along x [xa..xb], rooms between z [za..zb] (nearer the outer wall), partition wall at
     * {@code partitionZ}. Barracks get bunks and chests; the armory gets weapon racks, smithing gear and barrels.
     */
    private static void buildWing(StructurePlacer3D p, int xa, int xb, int za, int zb, int partitionZ, boolean barracks) {
        int lo = Math.min(za, zb), hi = Math.max(za, zb);
        for (int x = xa; x <= xb; x++) {
            for (int y = DECK + 1; y <= DECK + 12; y++) {
                boolean doorway = (x == xa + 4 || x == xb - 4) && (y - DECK - 1) % 4 <= 1;
                if (doorway) {
                    p.place(x, y, partitionZ, Blocks.AIR);
                } else {
                    p.place(x, y, partitionZ, STONE);
                }
            }
        }
        for (int floor : new int[]{DECK + 4, DECK + 8}) {
            for (int x = xa; x <= xb; x++) {
                for (int z = lo; z <= hi; z++) {
                    if (!(x == xa && z == (barracks ? hi : lo))) {
                        p.place(x, floor, z, Blocks.SPRUCE_PLANKS);
                    }
                }
            }
        }
        for (int x = xa; x <= xb; x++) {
            for (int z = lo; z <= hi; z++) {
                p.place(x, DECK + 12, z, Blocks.STONE_BRICK_SLAB);
            }
        }
        // Ladder in the corner by the outer wall.
        int ladderZ = barracks ? hi : lo;
        BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.EAST);
        for (int y = DECK + 1; y <= DECK + 11; y++) {
            p.place(xa, y, ladderZ, ladder);
        }
        for (int storey = 0; storey < 3; storey++) {
            int y = DECK + 1 + storey * 4;
            if (barracks) {
                Direction headDir = za < zb ? Direction.NORTH : Direction.SOUTH;
                for (int x = xa + 2; x <= xb - 2; x += 3) {
                    BlockState bed = Blocks.BED.blue().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, headDir);
                    int headZ = headDir == Direction.NORTH ? lo : hi;
                    int footZ = headDir == Direction.NORTH ? lo + 1 : hi - 1;
                    p.place(x, y, footZ, bed.setValue(BlockStateProperties.BED_PART, BedPart.FOOT));
                    p.place(x, y, headZ, bed.setValue(BlockStateProperties.BED_PART, BedPart.HEAD));
                }
                p.placeLootContainer(xb, y, lo + 1, Blocks.CHEST.defaultBlockState()
                        .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST), Megastructure.VALLEY_AQUEDUCT.lootTable());
            } else {
                for (int x = xa + 2; x <= xb - 2; x += 4) {
                    Decor.weaponRack(p, x, y, hi);
                }
                p.place(xa + 4, y, lo, Blocks.SMITHING_TABLE);
                p.place(xa + 6, y, lo, Blocks.GRINDSTONE);
                p.place(xa + 8, y, lo, Blocks.ANVIL);
                p.placeLootContainer(xb, y, lo + 1, Blocks.BARREL.defaultBlockState()
                        .setValue(BlockStateProperties.FACING, Direction.UP), Expedition.CANYON_BARRICADE.lootTable());
            }
            p.place(xb - 1, y + 2, lo + 1, Decor.hangingLantern());
        }
    }

    /** The waterwheel room: a trough fed from the reservoir turns a wheel whose axle runs into the east wall. */
    private static void buildWheelRoom(StructurePlacer3D p, int xa, int xb, int w) {
        for (int z = -w + 2; z <= w - 2; z++) {
            for (int y = DECK + 1; y <= DECK + 12; y++) {
                boolean doorway = z == 8 && y <= DECK + 2;
                if (doorway) {
                    p.place(xa, y, z, Blocks.AIR);
                } else {
                    p.place(xa, y, z, STONE);
                }
            }
        }
        int wheelX = xa + 3;
        Builders.waterwheel(p, wheelX, DECK + 5, 0, DECK + 1);
        for (int x = wheelX - 1; x <= wheelX + 1; x++) {
            for (int z = -5; z <= 5; z++) {
                p.place(x, DECK, z, Blocks.WATER);
                p.place(x, DECK - 1, z, STONE);
            }
        }
        BlockState axle = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        for (int x = wheelX + 1; x <= xb; x++) {
            p.place(x, DECK + 5, 0, axle);
        }
        p.place(xa + 1, DECK + 3, 8, Blocks.LANTERN);
    }
}
