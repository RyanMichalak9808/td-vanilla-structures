package io.github.tdexpeditions.loot;

import io.github.tdexpeditions.Wonder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;

import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * Writes the clue books that lead players to the One-Per-World Wonders. Each book names one wonder and holds one of
 * four fragments; together they narrow the search to a small area:
 * <ol>
 *   <li><b>I. Quadrant and bearing</b>: only the cardinal or intercardinal direction from (0, 0);</li>
 *   <li><b>II. Band</b>: a 1,200-block band on one axis. The axis and the band's alignment are fixed per world seed
 *       and wonder, so every copy of fragment II for a wonder names the same band;</li>
 *   <li><b>III. Half-plane, elevation and terrain</b>: which side of 0 the <em>other</em> axis lies on, the site's
 *       elevation (to 10 blocks) and the kind of terrain;</li>
 *   <li><b>IV. Distance</b>: the distance from (0, 0), rounded to 500 blocks.</li>
 * </ol>
 * Minecraft's compass: north is -Z, east is +X.
 */
public final class WonderClueGenerator {
    public static final int BAND_WIDTH = 1200;
    public static final int DISTANCE_STEP = 500;
    private static final String[] POINTS = {"Northern", "North-Eastern", "Eastern", "South-Eastern", "Southern",
            "South-Western", "Western", "North-Western"};
    private static final String[] NUMERALS = {"I", "II", "III", "IV"};
    private static final String AUTHOR = "A Wandering Cartographer";

    private WonderClueGenerator() {
    }

    /** A written clue: the book's title and its pages as plain text. */
    public record Clue(Wonder wonder, int fragment, String title, List<String> pages) {
    }

    /** Fragment II's axis for this world and wonder: true = the band is on X, false = on Z. */
    public static boolean bandOnX(long worldSeed, Wonder wonder) {
        return new Random(io.github.tdmods.core.unique.SpiralSearch.mix(worldSeed ^ wonder.id().hashCode() ^ 0x5EEDC1E5L)).nextBoolean();
    }

    /** Fragment II's band as {min, max} (inclusive) on its axis. Fixed per world seed and wonder. */
    public static int[] band(long worldSeed, Wonder wonder, BlockPos site) {
        boolean onX = bandOnX(worldSeed, wonder);
        int coordinate = onX ? site.getX() : site.getZ();
        int offset = new Random(io.github.tdmods.core.unique.SpiralSearch.mix(worldSeed ^ wonder.id().hashCode() ^ 0xB4AD0FF5L)).nextInt(BAND_WIDTH);
        int min = Math.floorDiv(coordinate - offset, BAND_WIDTH) * BAND_WIDTH + offset;
        return new int[]{min, min + BAND_WIDTH - 1};
    }

    /** Bearing from (0, 0) in compass degrees: 0 = north (-Z), 90 = east (+X). */
    public static double bearing(BlockPos site) {
        double degrees = Math.toDegrees(Math.atan2(site.getX(), -site.getZ()));
        return degrees < 0 ? degrees + 360 : degrees;
    }

    public static String compassPoint(double bearing) {
        return POINTS[(int) Math.round(bearing / 45.0) & 7];
    }

    public static int roundedDistance(BlockPos site) {
        return (int) Math.round(Math.hypot(site.getX(), site.getZ()) / DISTANCE_STEP) * DISTANCE_STEP;
    }

    /** Writes fragment {@code fragment} (1..4) for {@code wonder}, whose site is {@code site}. */
    public static Clue clue(Wonder wonder, int fragment, BlockPos site, long worldSeed) {
        String name = wonder.displayName();
        String title = shorten(name) + " " + NUMERALS[fragment - 1];
        String intro = "Fragment " + NUMERALS[fragment - 1] + " of IV\n\nOf the " + name + ", which stands but once in all the world:\n\n";
        String body = switch (fragment) {
            case 1 -> {
                yield "Seek it far into the " + compassPoint(bearing(site))
                        + " reaches, as seen from the world's heart (0, 0).";
            }
            case 2 -> {
                boolean onX = bandOnX(worldSeed, wonder);
                int[] band = band(worldSeed, wonder, site);
                yield "Its stones rest where " + (onX ? "X" : "Z") + " lies between " + format(band[0]) + " and "
                        + format(band[1]) + ". Count your steps upon that axis.";
            }
            case 3 -> {
                boolean bandX = bandOnX(worldSeed, wonder);
                String axis = bandX ? "Z" : "X";
                int c = bandX ? site.getZ() : site.getX();
                String side = bandX ? (c < 0 ? "north" : "south") : (c < 0 ? "west" : "east");
                int elevation = Math.round(site.getY() / 10.0F) * 10;
                yield "It lies where " + axis + " is " + (c < 0 ? "below" : "above") + " zero, to the " + side
                        + " of the world's heart, near height Y " + elevation + ", upon " + wonder.terrainDescription() + ".";
            }
            case 4 -> "From the world's heart it is some " + format(roundedDistance(site))
                    + " blocks distant, give or take two hundred and fifty.";
            default -> throw new IllegalArgumentException("Fragment must be 1..4: " + fragment);
        };
        return new Clue(wonder, fragment, title, List.of(intro + body));
    }

    /** The clue as a signed, original written book. */
    public static ItemStack book(Clue clue) {
        ItemStack stack = new ItemStack(Items.WRITTEN_BOOK);
        List<Filterable<Component>> pages = clue.pages().stream()
                .map(text -> Filterable.passThrough((Component) Component.literal(text)))
                .toList();
        stack.set(DataComponents.WRITTEN_BOOK_CONTENT,
                new WrittenBookContent(Filterable.passThrough(clue.title()), AUTHOR, 0, pages, true));
        stack.set(DataComponents.LORE, new net.minecraft.world.item.component.ItemLore(List.of(
                Component.literal("A clue to the " + clue.wonder().displayName()).withStyle(ChatFormatting.GOLD))));
        return stack;
    }

    private static String shorten(String name) {
        String s = name.length() > 26 ? name.substring(0, 26).trim() : name;
        return s;
    }

    private static String format(int value) {
        return String.format(Locale.ROOT, "%,d", value);
    }
}
