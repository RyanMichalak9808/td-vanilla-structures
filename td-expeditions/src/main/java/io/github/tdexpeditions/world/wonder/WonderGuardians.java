package io.github.tdexpeditions.world.wonder;

import io.github.tdexpeditions.Wonder;
import io.github.tdexpeditions.config.ExpeditionsConfig;
import io.github.tdmods.core.guardian.GuardianBossController;
import io.github.tdmods.core.guardian.GuardianSpec;
import net.minecraft.ChatFormatting;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.Map;

import static net.minecraft.world.item.enchantment.Enchantments.*;

/**
 * The boss, static elite guards and summoned goons of each wonder.
 *
 * <p>All four fights share one power level, in terms of a player in full Protection IV netherite with a Sharpness V
 * netherite sword on Hard: about 80 critical hits for a boss and 15 for an armored guard; a boss takes about 2.5 hearts
 * per hit, a guard 1.7 in melee and 1.25 with a bow or thrown trident. {@code WonderTest} checks this. When a value here
 * changes, raise {@link GuardianBossController#SPEC_TAG} so guardians in existing worlds get it too.
 */
public final class WonderGuardians {
    private WonderGuardians() {
    }

    // ---- Isle of Berk --------------------------------------------------------------------------------
    public static final GuardianSpec SKALLAGRIM = GuardianSpec.builder(EntityTypes.DROWNED, "Draugr Jarl Skallagrim", ChatFormatting.DARK_AQUA)
            .health(285).damage(0.2).knockbackResistance(0.85).speed(1.15)
            .armorSet(Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS, PROTECTION, 2)
            // Sharpness also counts for a thrown trident, which ignores the attack damage attribute.
            .gear(EquipmentSlot.MAINHAND, Items.TRIDENT, SHARPNESS, 24, CHANNELING, 1)
            .build();
    public static final GuardianSpec BERSERKER_SWORD = GuardianSpec.builder(EntityTypes.HUSK, "Berserker Draugr", ChatFormatting.AQUA)
            .health(78).damage(7.5).knockbackResistance(0.5).speed(1.15)
            .armorSet(Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS)
            .gear(EquipmentSlot.MAINHAND, Items.DIAMOND_SWORD, SHARPNESS, 4)
            .build();
    public static final GuardianSpec BERSERKER_TRIDENT = GuardianSpec.builder(EntityTypes.DROWNED, "Berserker Draugr", ChatFormatting.AQUA)
            .health(78).damage(0).knockbackResistance(0.5).speed(1.15)
            .armorSet(Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS)
            .gear(EquipmentSlot.MAINHAND, Items.TRIDENT, SHARPNESS, 9)
            .build();
    static final List<GuardianSpec> BERK_GOONS = List.of(
            goon(GuardianSpec.builder(EntityTypes.DROWNED, "Drowned Shield-Maiden", ChatFormatting.GRAY).health(40).speed(1.3)
                    .armorSet(Items.IRON_HELMET, Items.CHAINMAIL_CHESTPLATE, Items.CHAINMAIL_LEGGINGS, Items.IRON_BOOTS)
                    .gear(EquipmentSlot.MAINHAND, Items.IRON_SWORD).gear(EquipmentSlot.OFFHAND, Items.SHIELD)),
            goon(GuardianSpec.builder(EntityTypes.DROWNED, "Drowned Spear-Thrower", ChatFormatting.GRAY).health(38).speed(1.3)
                    .armorSet(Items.IRON_HELMET, Items.CHAINMAIL_CHESTPLATE, Items.CHAINMAIL_LEGGINGS, Items.IRON_BOOTS)
                    .gear(EquipmentSlot.MAINHAND, Items.TRIDENT)),
            goon(GuardianSpec.builder(EntityTypes.HUSK, "Draugr Husk", ChatFormatting.GRAY).health(42).speed(1.3)
                    .armorSet(Items.IRON_HELMET, Items.DIAMOND_CHESTPLATE, Items.CHAINMAIL_LEGGINGS, Items.IRON_BOOTS)
                    .gear(EquipmentSlot.MAINHAND, Items.IRON_SWORD)));

    // ---- Atlas Holding the World ------------------------------------------------------------------------
    public static final GuardianSpec AETHELON = GuardianSpec.builder(EntityTypes.WITHER_SKELETON, "Aethelon, Warden of the Sphere", ChatFormatting.GOLD)
            .health(260).damage(10.5).knockbackResistance(0.90).speed(1.15)
            .armorSet(Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS, PROTECTION, 2)
            .gear(EquipmentSlot.MAINHAND, Items.NETHERITE_SWORD, SHARPNESS, 5, KNOCKBACK, 2)
            .build();
    public static final GuardianSpec SENTINEL_BREEZE = GuardianSpec.builder(EntityTypes.BREEZE, "Sky-Pillar Sentinel", ChatFormatting.YELLOW)
            .health(75).armor(8).knockbackResistance(0.4)
            .build();
    public static final GuardianSpec SENTINEL_STRAY = GuardianSpec.builder(EntityTypes.STRAY, "Sky-Pillar Sentinel", ChatFormatting.YELLOW)
            .health(78).knockbackResistance(0.5).speed(1.1)
            .armorSet(Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS)
            .gear(EquipmentSlot.MAINHAND, Items.BOW, POWER, 10, PUNCH, 2)
            .build();
    static final List<GuardianSpec> ATLAS_GOONS = List.of(
            goon(GuardianSpec.builder(EntityTypes.BREEZE, "Gale-Bound Acolyte", ChatFormatting.GRAY).health(36)),
            goon(GuardianSpec.builder(EntityTypes.SKELETON, "Gale-Bound Acolyte", ChatFormatting.GRAY).health(40).speed(1.2)
                    .armorSet(Items.IRON_HELMET, Items.CHAINMAIL_CHESTPLATE, Items.CHAINMAIL_LEGGINGS, Items.IRON_BOOTS)
                    .gear(EquipmentSlot.MAINHAND, Items.BOW, PUNCH, 1)));

    // ---- Grand Mountain Archive -------------------------------------------------------------------------
    public static final GuardianSpec BLIND_ARCHIVIST = GuardianSpec.builder(EntityTypes.STRAY, "The Blind Archivist", ChatFormatting.DARK_PURPLE)
            .health(270).knockbackResistance(0.80).speed(1.1)
            .armorSet(Items.NETHERITE_HELMET, Items.DIAMOND_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.DIAMOND_BOOTS, PROTECTION, 2)
            .gear(EquipmentSlot.MAINHAND, Items.BOW, POWER, 20, PUNCH, 2, FLAME, 1)
            .build();
    public static final GuardianSpec SILENCE_STRAY = GuardianSpec.builder(EntityTypes.STRAY, "Silence-Bound Sentinel", ChatFormatting.LIGHT_PURPLE)
            .health(78).knockbackResistance(0.5).speed(1.1)
            .armorSet(Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS)
            .gear(EquipmentSlot.MAINHAND, Items.BOW, POWER, 10)
            .build();
    public static final GuardianSpec SILENCE_WITHER = GuardianSpec.builder(EntityTypes.WITHER_SKELETON, "Silence-Bound Sentinel", ChatFormatting.LIGHT_PURPLE)
            .health(78).damage(7.5).knockbackResistance(0.6).speed(1.1)
            .armorSet(Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS)
            .gear(EquipmentSlot.MAINHAND, Items.DIAMOND_SWORD, SHARPNESS, 4)
            .build();
    static final List<GuardianSpec> ARCHIVE_GOONS = List.of(
            goon(GuardianSpec.builder(EntityTypes.STRAY, "Ink-Bound Sentinel", ChatFormatting.GRAY).health(40).speed(1.2)
                    .armorSet(Items.IRON_HELMET, Items.CHAINMAIL_CHESTPLATE, Items.CHAINMAIL_LEGGINGS, Items.IRON_BOOTS)
                    .gear(EquipmentSlot.MAINHAND, Items.BOW)),
            goon(GuardianSpec.builder(EntityTypes.VEX, "Ink-Bound Vex", ChatFormatting.GRAY).health(35)
                    .gear(EquipmentSlot.MAINHAND, Items.IRON_SWORD)),
            goon(GuardianSpec.builder(EntityTypes.VEX, "Ink-Bound Vex", ChatFormatting.GRAY).health(35)
                    .gear(EquipmentSlot.MAINHAND, Items.IRON_SWORD)));

    // ---- Dwarven Kingdom --------------------------------------------------------------------------------
    public static final GuardianSpec THRAIN = GuardianSpec.builder(EntityTypes.VINDICATOR, "Thrain, Iron-Bound Vault Warden", ChatFormatting.RED)
            // Slower than a sprinting player, like the guards: there has to be a way to back off.
            .health(260).damage(8.5).knockbackResistance(0.85).speed(0.9).followRange(28).homeRadius(3)
            .armorSet(Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS, PROTECTION, 2)
            .gear(EquipmentSlot.MAINHAND, Items.NETHERITE_AXE, SHARPNESS, 5)
            .build();
    public static final GuardianSpec FORGE_GUARD = GuardianSpec.builder(EntityTypes.VINDICATOR, "Royal Forge-Guard", ChatFormatting.GOLD)
            .health(78).damage(5.5).knockbackResistance(0.6).speed(0.9).followRange(20).homeRadius(3)
            .armorSet(Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS)
            .gear(EquipmentSlot.MAINHAND, Items.DIAMOND_AXE, SHARPNESS, 4)
            .build();
    public static final GuardianSpec RUNE_EVOKER = GuardianSpec.builder(EntityTypes.EVOKER, "Rune-Keeper of the Deep", ChatFormatting.GOLD)
            .health(80).armor(6).knockbackResistance(0.5).followRange(28).homeRadius(3)
            .build();
    static final List<GuardianSpec> DWARVEN_GOONS = List.of(
            goon(GuardianSpec.builder(EntityTypes.VINDICATOR, "Deep-Mine Thrall", ChatFormatting.GRAY).health(42).speed(1.1)
                    .armorSet(Items.IRON_HELMET, Items.CHAINMAIL_CHESTPLATE, Items.CHAINMAIL_LEGGINGS, Items.IRON_BOOTS)
                    .gear(EquipmentSlot.MAINHAND, Items.IRON_AXE)),
            goon(GuardianSpec.builder(EntityTypes.WITHER_SKELETON, "Deep-Mine Thrall", ChatFormatting.GRAY).health(40).speed(1.1)
                    .armorSet(Items.IRON_HELMET, Items.CHAINMAIL_CHESTPLATE, Items.CHAINMAIL_LEGGINGS, Items.IRON_BOOTS)
                    .gear(EquipmentSlot.MAINHAND, Items.IRON_PICKAXE)));

    public static final Map<Wonder, List<GuardianSpec>> GOONS = Map.of(
            Wonder.ISLE_OF_BERK, BERK_GOONS,
            Wonder.ATLAS_MONOLITH, ATLAS_GOONS,
            Wonder.GRAND_MOUNTAIN_ARCHIVE, ARCHIVE_GOONS,
            Wonder.DWARVEN_KINGDOM, DWARVEN_GOONS);

    /** The guardians each wonder is built with, by wonder id: the boss first, then its guards. */
    public static final Map<String, List<GuardianSpec>> PLACED = Map.of(
            Wonder.ISLE_OF_BERK.id(), List.of(SKALLAGRIM, BERSERKER_SWORD, BERSERKER_TRIDENT),
            Wonder.ATLAS_MONOLITH.id(), List.of(AETHELON, SENTINEL_BREEZE, SENTINEL_STRAY),
            Wonder.GRAND_MOUNTAIN_ARCHIVE.id(), List.of(BLIND_ARCHIVIST, SILENCE_STRAY, SILENCE_WITHER),
            Wonder.DWARVEN_KINGDOM.id(), List.of(THRAIN, FORGE_GUARD, RUNE_EVOKER));

    private static GuardianSpec goon(GuardianSpec.Builder builder) {
        return builder.build();
    }

    public static void register() {
        GOONS.forEach((wonder, goons) -> GuardianBossController.registerGoons(wonder.id(), goons));
        GuardianUpdate.register();
        GuardianBossController.setWavesEnabled(() -> ExpeditionsConfig.get().bossSummonWaves);
    }
}
