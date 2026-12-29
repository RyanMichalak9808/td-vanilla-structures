package io.github.tdexpeditions.world.wonder;

import io.github.tdexpeditions.Wonder;
import io.github.tdexpeditions.config.ExpeditionsConfig;
import io.github.tdmods.core.build.BlockPalette;
import io.github.tdmods.core.build.StructurePlacer3D;
import io.github.tdmods.core.structure.LocalTerrain;
import io.github.tdmods.core.structure.StructurePlan;
import io.github.tdmods.core.structure.TerrainSampler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WritableBookContent;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.List;
import java.util.Optional;

/**
 * The Grand Mountain Archive: a 32-wide, 26-tall colonnade carved into a cliff above Y 135, its frieze pierced by
 * three stained-glass rose windows, opening into a three-storey vaulted library (36 x 44 x 26) dug deep into the
 * mountain. Galleries ring the library at each storey, joined by spiral stairs and crossed by suspended catwalks; an
 * enchanting atrium sits at its heart. Behind the speaker's dais, a lectern holds the Archivist's Key: turning its
 * page toggles a copper bulb, whose comparator opens the iron door of the hidden reliquary
 * ({@code archive_reliquary} loot).
 *
 * <p>Local frame: {@code +z} faces out of the cliff; {@code y = 0} is the walking level at the facade. The whole
 * width is symmetric about {@code x = -0.5}.
 */
public record ArchivePlan(Header header) implements StructurePlan {
    public static final Identifier TYPE = Wonder.GRAND_MOUNTAIN_ARCHIVE.identifier();
    static final int MIN_Y = 135, MAX_Y = 230;
    // Colonnade (outer x -16..15, 26 tall) and library (36 x 44 x 26).
    static final int COL_HALF = 15, COL_BACK = -25, COL_TOP = 24, FACADE_TOP = 25;
    static final int LIB_HALF = 18, LIB_FRONT = -28, LIB_BACK = -71, LIB_TOP = 25;
    static final int G1 = 8, G2 = 16, RING = 3;
    static final int REL_FRONT = -73, REL_BACK = -80, REL_HALF = 5, REL_TOP = 6;
    static final int DOOR_X = -1, BACK_WALL = -72;

    static final BlockPalette STONE = BlockPalette.builder()
            .add(Blocks.STONE_BRICKS, 50).add(Blocks.CRACKED_STONE_BRICKS, 10).add(Blocks.MOSSY_STONE_BRICKS, 10)
            .add(Blocks.TUFF_BRICKS, 20).add(Blocks.POLISHED_TUFF, 10).build();
    static final BlockPalette TUFF = BlockPalette.of(Blocks.CHISELED_TUFF);
    static final BlockPalette COPPER = BlockPalette.builder()
            .add(Blocks.CUT_COPPER.weathering().oxidized(), 70).add(Blocks.COPPER_BLOCK.weathering().oxidized(), 30).build();
    static final BlockPalette SHELVES = BlockPalette.builder().add(Blocks.BOOKSHELF, 80).add(Blocks.CHISELED_BOOKSHELF, 20).build();
    static final BlockPalette CLIFF = BlockPalette.builder()
            .add(Blocks.STONE, 50).add(Blocks.ANDESITE, 20).add(Blocks.TUFF, 15).add(Blocks.COBBLESTONE, 15).build();

    // ------------------------------------------------------------------------------------------------
    // Planning
    // ------------------------------------------------------------------------------------------------

    public static Optional<ArchivePlan> plan(TerrainSampler terrain, int x, int z, long seed) {
        return CliffSite.find(terrain, x, z, terrain.altitude().y(MIN_Y), terrain.altitude().y(MAX_Y), ArchivePlan::isGoodSite)
                .map(site -> new ArchivePlan(new Header(site.origin(), site.facing(), seed)));
    }

    /** Every column of an area where this wonder fits; see {@link CliffSite#scan}. */
    static List<int[]> scan(TerrainSampler terrain, int minX, int minZ) {
        return CliffSite.scan(terrain, minX, minZ, terrain.altitude().y(MIN_Y), terrain.altitude().y(MAX_Y), ArchivePlan::isGoodSite);
    }

    /** Open air in front, a cliff over the facade and at least 50 blocks of mountain rock behind it. */
    static boolean isGoodSite(LocalTerrain t) {
        // Cheapest, most selective checks first: a cliff right behind the facade and open ground right in front.
        if (t.surface(0, -12) < FACADE_TOP - 4 || t.surface(0, 6) > 2) {
            return false;
        }
        if (!CliffSite.openFront(t, 14, 12)) {
            return false;
        }
        if (t.surface(-1, -24) < FACADE_TOP + 2 || t.surface(-14, -12) < 14 || t.surface(13, -12) < 14) {
            return false;
        }
        // At least 50 blocks of mountain rock standing over the library behind the facade; deeper in, the
        // library's 3-block shell seals any part that rises above a thinner ridge.
        return CliffSite.rockBehind(t, -LIB_HALF - 3, LIB_HALF + 2, -10, -50, LIB_TOP + 4)
                && CliffSite.rockBehind(t, -LIB_HALF, LIB_HALF - 1, -55, REL_BACK, LIB_TOP / 2);
    }

    public static ArchivePlan load(Header header, CompoundTag data) {
        return new ArchivePlan(header);
    }

    @Override
    public Identifier type() {
        return TYPE;
    }

    @Override
    public void save(CompoundTag data) {
    }

    // ------------------------------------------------------------------------------------------------
    // Volumes
    // ------------------------------------------------------------------------------------------------

    static double cx(int x) {
        return Math.abs(x + 0.5);
    }

    static boolean inColonnade(int x, int y, int z) {
        if (y < 0 || y > COL_TOP || z > -1 || z < COL_BACK) {
            return false;
        }
        double hw = y <= 18 ? COL_HALF : COL_HALF - (y - 18) * 2.0;
        return cx(x) <= hw;
    }

    static boolean inLibrary(int x, int y, int z) {
        if (y < 0 || y > LIB_TOP || z > LIB_FRONT || z < LIB_BACK) {
            return false;
        }
        double hw = y <= 21 ? LIB_HALF : LIB_HALF - (y - 21) * 2.5;
        return cx(x) <= hw;
    }

    static boolean inLibraryDoor(int x, int y, int z) {
        return z <= COL_BACK - 1 && z >= LIB_FRONT + 1 && cx(x) <= 3 && y >= 0 && y <= 9;
    }

    static boolean inReliquary(int x, int y, int z) {
        return z <= REL_FRONT && z >= REL_BACK && cx(x) <= REL_HALF && y >= 0 && y <= REL_TOP;
    }

    static boolean interior(int x, int y, int z) {
        return inColonnade(x, y, z) || inLibrary(x, y, z) || inLibraryDoor(x, y, z) || inReliquary(x, y, z);
    }

    /** Gallery floors: a ring three blocks wide around the library walls at each upper storey. */
    static boolean onGalleryRing(int x, int z) {
        return cx(x) > LIB_HALF - RING || z > LIB_FRONT - RING || z < LIB_BACK + RING;
    }

    static boolean onCatwalk(int x, int z) {
        return Math.abs(z + 40) <= 1 || Math.abs(z + 50) <= 1 || Math.abs(z + 60) <= 1 || (cx(x) <= 1 && z <= -38 && z >= -62);
    }

    // ------------------------------------------------------------------------------------------------
    // Building
    // ------------------------------------------------------------------------------------------------

    @Override
    public void build(StructurePlacer3D p) {
        buildForecourt(p);
        p.encaseAndCarve(-LIB_HALF - 4, -3, REL_BACK - 3, LIB_HALF + 3, LIB_TOP + 3, -1, ArchivePlan::interior, CLIFF, STONE);
        Sculpt.line(p, -LIB_HALF - 2, -1, REL_BACK - 1, LIB_HALF + 1, LIB_TOP + 1, -1, ArchivePlan::interior,
                (x, y, z) -> y == -1 ? BlockPalette.of(Blocks.POLISHED_DEEPSLATE) : STONE);
        buildFacade(p);
        buildColonnade(p);
        buildLibrary(p);
        buildDaisAndReliquary(p);
        populate(p);
    }

    private void buildForecourt(StructurePlacer3D p) {
        for (int x = -LIB_HALF; x <= LIB_HALF - 1; x++) {
            for (int z = 1; z <= 12; z++) {
                p.carveInteriorAir(x, 0, z, x, 36, z);
                p.place(x, -1, z, (x + z) % 4 == 0 ? TUFF : STONE);
                p.fillFoundationDownward(x, -2, z, 40, CLIFF);
            }
        }
        for (int x = -LIB_HALF; x <= LIB_HALF - 1; x += 4) {
            p.place(x, 0, 12, Blocks.STONE_BRICK_WALL);
            p.place(x, 1, 12, Blocks.LANTERN);
        }
        p.walkway(-1, 0, 13, -1, -14, 27, 2, Blocks.STONE_BRICKS.defaultBlockState(), Blocks.STONE_BRICK_STAIRS,
                Blocks.STONE_BRICK_WALL.defaultBlockState(), STONE, Blocks.LANTERN.defaultBlockState(), 5);
    }

    private void buildFacade(StructurePlacer3D p) {
        int[] columns = {-14, -9, -4, 3, 8, 13};
        for (int x = -COL_HALF - 1; x <= COL_HALF; x++) {
            for (int y = 0; y <= FACADE_TOP + 2; y++) {
                boolean column = false;
                for (int c : columns) {
                    column |= c == x;
                }
                if (y <= 10 && !column && cx(x) <= COL_HALF) {
                    p.place(x, y, 0, Blocks.AIR); // the open colonnade
                } else if (y == 11 || y == FACADE_TOP) {
                    p.place(x, y, 0, COPPER);
                } else if (column && y <= 10) {
                    p.place(x, y, 0, y == 10 ? COPPER : y == 0 ? TUFF : BlockPalette.of(Blocks.STONE_BRICKS));
                } else {
                    p.place(x, y, 0, y > FACADE_TOP ? TUFF : STONE);
                }
            }
        }
        roseWindow(p, -0.5, 18, 5.5);
        roseWindow(p, -10.5, 18, 3.5);
        roseWindow(p, 9.5, 18, 3.5);
    }

    private static void roseWindow(StructurePlacer3D p, double wx, double wy, double r) {
        for (int x = (int) Math.floor(wx - r - 1); x <= Math.ceil(wx + r + 1); x++) {
            for (int y = (int) Math.floor(wy - r - 1); y <= Math.ceil(wy + r + 1); y++) {
                double dx = x - wx, dy = y - wy, d = Math.hypot(dx, dy);
                if (d > r + 1) {
                    continue;
                }
                if (d > r) {
                    p.place(x, y, 0, TUFF); // carved frame
                    continue;
                }
                double angle = Math.atan2(dy, dx);
                boolean spoke = d > 1.2 && Math.abs(Math.sin(angle * 4)) < 0.22;
                BlockState glass = spoke ? Blocks.CHISELED_TUFF.defaultBlockState()
                        : d < r * 0.35 ? Blocks.STAINED_GLASS.yellow().defaultBlockState()
                        : d < r * 0.7 ? Blocks.STAINED_GLASS.red().defaultBlockState()
                        : Blocks.STAINED_GLASS.blue().defaultBlockState();
                p.place(x, y, 0, glass);
            }
        }
    }

    private void buildColonnade(StructurePlacer3D p) {
        for (int z = -1; z >= COL_BACK; z--) {
            for (int x = -COL_HALF; x <= COL_HALF - 1; x++) {
                p.place(x, -1, z, cx(x) <= 3 ? BlockPalette.of(Blocks.POLISHED_TUFF) : STONE);
            }
        }
        // Two inner rows of columns rising into the vault, with copper capitals.
        for (int z = -6; z >= COL_BACK + 1; z -= 6) {
            for (int x : new int[]{-9, 8}) {
                for (int y = 0; y <= 20; y++) {
                    p.place(x, y, z, y == 0 || y == 20 ? TUFF : y == 19 ? COPPER : BlockPalette.of(Blocks.STONE_BRICKS));
                }
            }
        }
        for (int z = -3; z >= COL_BACK; z -= 4) {
            p.place(-1, COL_TOP, z, Blocks.IRON_CHAIN);
            p.place(-1, COL_TOP - 1, z, Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
        }
        // Librarians' lecterns along the colonnade.
        for (int[] l : LECTERNS) {
            p.place(l[0], 0, l[1], Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, Direction.SOUTH));
        }
        // The library doorway: a copper-trimmed arch.
        for (int y = 0; y <= 10; y++) {
            for (int x : new int[]{-5, 4}) {
                p.place(x, y, COL_BACK, y % 3 == 0 ? COPPER : TUFF);
            }
        }
        for (int x = -5; x <= 4; x++) {
            p.place(x, 10, COL_BACK, COPPER);
        }
    }

    static final int[][] LECTERNS = {{-13, -4}, {12, -4}, {-13, -20}, {12, -20}};

    private void buildLibrary(StructurePlacer3D p) {
        // Floor: dark oak with a stone aisle.
        for (int x = -LIB_HALF; x <= LIB_HALF - 1; x++) {
            for (int z = LIB_FRONT; z >= LIB_BACK; z--) {
                p.place(x, -1, z, cx(x) <= 2 ? BlockPalette.of(Blocks.POLISHED_DEEPSLATE) : BlockPalette.of(Blocks.DARK_OAK_PLANKS));
            }
        }
        // Wall shelves on every storey.
        for (int y = 0; y <= 21; y++) {
            if (y == G1 || y == G2) {
                continue;
            }
            for (int z = LIB_FRONT; z >= LIB_BACK; z--) {
                p.place(-LIB_HALF, y, z, SHELVES);
                p.place(LIB_HALF - 1, y, z, SHELVES);
            }
            for (int x = -LIB_HALF; x <= LIB_HALF - 1; x++) {
                if (cx(x) > 3 || y > 9) {
                    p.place(x, y, LIB_FRONT, SHELVES);
                }
                if (cx(x) > 6 || y > 6) {
                    p.place(x, y, LIB_BACK, SHELVES);
                }
            }
        }
        // Galleries and catwalks.
        for (int level : new int[]{G1, G2}) {
            for (int x = -LIB_HALF + 1; x <= LIB_HALF - 2; x++) {
                for (int z = LIB_FRONT - 1; z >= LIB_BACK + 1; z--) {
                    boolean ring = onGalleryRing(x, z);
                    boolean walk = ring || (level == G2 && onCatwalk(x, z));
                    if (walk) {
                        p.place(x, level, z, Blocks.DARK_OAK_PLANKS);
                    }
                    boolean edge = walk && !(onGalleryRing(x + 1, z) && onGalleryRing(x - 1, z) && onGalleryRing(x, z + 1) && onGalleryRing(x, z - 1))
                            && !(level == G2 && onCatwalk(x, z) && !ring && (onCatwalk(x + 1, z) && onCatwalk(x - 1, z) && onCatwalk(x, z + 1) && onCatwalk(x, z - 1)));
                    if (edge) {
                        p.place(x, level + 1, z, Blocks.DARK_OAK_FENCE);
                    }
                }
            }
        }
        // Spiral stairs in two corners, through both galleries.
        for (int[] s : new int[][]{{-14, -33}, {13, -66}}) {
            Sculpt.carve(p, s[0] - 3, 0, s[1] - 3, s[0] + 3, G2 + 2, s[1] + 3,
                    (x, y, z) -> Math.hypot(x - s[0], z - s[1]) <= 2.5);
            Sculpt.spiralStair(p, s[0], s[1], 0, G2 + 1, 2, Blocks.DARK_OAK_STAIRS, BlockPalette.of(Blocks.STRIPPED_DARK_OAK_LOG));
        }
        // Free-standing shelf stacks on the ground floor, clear of the atrium.
        for (int z = -33; z >= -66; z -= 4) {
            if (z > -44 && z < -42 || (z <= -42 && z >= -54)) {
                continue;
            }
            for (int x = -12; x <= -6; x++) {
                stack(p, x, z);
                stack(p, -1 - x, z);
            }
        }
        // The enchanting atrium.
        int az = -48;
        p.place(-1, 0, az, Blocks.ENCHANTING_TABLE);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if ((Math.abs(dx) == 2 || Math.abs(dz) == 2) && !(dx == 0 && dz == 2)) {
                    p.place(-1 + dx, 0, az + dz, Blocks.BOOKSHELF);
                    p.place(-1 + dx, 1, az + dz, Math.abs(dx) == 2 && Math.abs(dz) == 2
                            ? Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.CANDLES, 3).setValue(BlockStateProperties.LIT, true)
                            : Blocks.BOOKSHELF.defaultBlockState());
                }
            }
        }
        // Chandeliers.
        for (int z : new int[]{-36, -48, -60}) {
            for (int y = 20; y <= LIB_TOP; y++) {
                p.place(-1, y, z, Blocks.IRON_CHAIN);
            }
            p.place(-1, 19, z, Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
        }
    }

    private static void stack(StructurePlacer3D p, int x, int z) {
        for (int y = 0; y <= 3; y++) {
            p.place(x, y, z, SHELVES);
        }
        p.place(x, 4, z, Blocks.DARK_OAK_SLAB);
    }

    private void buildDaisAndReliquary(StructurePlacer3D p) {
        for (int x = -6; x <= 5; x++) {
            for (int z = -66; z >= LIB_BACK; z--) {
                p.place(x, 0, z, Blocks.POLISHED_TUFF);
            }
            p.place(x, 0, -66, BerkPlan.stair(Blocks.STONE_BRICK_STAIRS, Direction.NORTH));
        }
        // The back wall around the reliquary door: stone, with the hidden mechanism set into it.
        for (int x = -REL_HALF - 1; x <= REL_HALF; x++) {
            for (int y = 1; y <= 6; y++) {
                p.place(x, y, BACK_WALL, STONE);
            }
        }
        p.place(DOOR_X - 2, 1, LIB_BACK, Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, Direction.SOUTH)
                .setValue(LecternBlock.HAS_BOOK, true));
        placeKey(p, DOOR_X - 2, 1, LIB_BACK);
        p.place(DOOR_X - 2, 1, BACK_WALL, Blocks.COPPER_BULB.weathering().oxidized().defaultBlockState());
        p.place(DOOR_X - 1, 1, BACK_WALL, Blocks.COMPARATOR.defaultBlockState().setValue(ComparatorBlock.FACING, Direction.WEST));
        p.place(DOOR_X - 1, 2, BACK_WALL, TUFF);
        BerkPlan.door(p, DOOR_X, 1, BACK_WALL, Blocks.IRON_DOOR, Direction.SOUTH, false);
        p.place(DOOR_X + 1, 1, BACK_WALL, TUFF);
        // The reliquary.
        for (int x = -REL_HALF; x <= REL_HALF - 1; x++) {
            for (int z = REL_FRONT; z >= REL_BACK; z--) {
                p.place(x, 0, z, (x + z) % 2 == 0 ? Blocks.GOLD_BLOCK : Blocks.POLISHED_DEEPSLATE);
            }
            p.place(x, REL_TOP, REL_BACK, SHELVES);
        }
        p.place(-1, 0, REL_BACK, Blocks.CHISELED_TUFF);
        p.placeLootContainer(-1, 1, REL_BACK, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH),
                Wonder.GRAND_MOUNTAIN_ARCHIVE.lootTable());
        for (int x : new int[]{-4, 3}) {
            p.place(x, 1, REL_BACK, Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.CANDLES, 4).setValue(BlockStateProperties.LIT, true));
            p.place(x, 1, REL_FRONT - 2, Blocks.END_ROD);
        }
        p.place(-1, REL_TOP, (REL_FRONT + REL_BACK) / 2, Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
    }

    /** Puts the two-page Archivist's Key on the lectern; turning its page opens the reliquary. */
    private static void placeKey(StructurePlacer3D p, int x, int y, int z) {
        if (p.isMeasuring() || !p.isColumnWritable(x, z)) {
            return;
        }
        BlockPos pos = p.toWorld(x, y, z);
        try {
            if (p.level().getBlockEntity(pos) instanceof LecternBlockEntity lectern) {
                ItemStack book = new ItemStack(Items.WRITABLE_BOOK);
                book.set(DataComponents.WRITABLE_BOOK_CONTENT, new WritableBookContent(List.of(
                        Filterable.passThrough("The Archivist's Key\n\nWhat is written here is kept. Turn the page, and the keeper's door will answer."),
                        Filterable.passThrough("The reliquary stands open. Turn back the page to seal it again."))));
                lectern.setBook(book, null);
            }
        } catch (RuntimeException ignored) {
            // A lectern without its book is still a lectern: players can place any two-page book on it.
        }
    }

    private void populate(StructurePlacer3D p) {
        if (!ExpeditionsConfig.get().spawnMobs) {
            return;
        }
        String id = Wonder.GRAND_MOUNTAIN_ARCHIVE.id();
        p.spawnGuardianBoss(WonderGuardians.BLIND_ARCHIVIST, id, -1, 1, -68);
        int[][] sentinels = {{-17, G1 + 1, -45}, {16, G1 + 1, -55}, {-17, G2 + 1, -60}, {16, G2 + 1, -36}, {-1, 0, -56}};
        for (int i = 0; i < sentinels.length; i++) {
            p.spawnEliteGuard(i % 2 == 0 ? WonderGuardians.SILENCE_STRAY : WonderGuardians.SILENCE_WITHER, id,
                    sentinels[i][0], sentinels[i][1], sentinels[i][2]);
        }
        for (int[] l : LECTERNS) {
            p.spawnEntity(EntityTypes.VILLAGER, l[0], 0, l[1] - 1, v -> {
                v.setPersistenceRequired();
                v.setVillagerData(v.getVillagerData().withProfession(v.level().registryAccess(), VillagerProfession.LIBRARIAN).withLevel(3));
            });
        }
        for (int x : new int[]{-10, 9}) {
            p.spawnEntity(EntityTypes.IRON_GOLEM, x, 0, 6, g -> g.setPersistenceRequired());
        }
    }
}
