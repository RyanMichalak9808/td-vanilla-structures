package io.github.tdmods.core.guardian;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * A guardian mob: its type, visible name, boosted attributes and enchanted gear. Applying a spec makes the mob
 * persistent and sets every equipment drop chance to 0, so guardians never drop their gear (the structure's loot is
 * the reward). Every value is stored in the mob's own saved data (attribute base values, equipment, name, tags), so a
 * guardian is unchanged after a save and reload.
 *
 * @param maxHealth   absolute max health
 * @param attackDamage absolute attack damage, or a negative value to keep the type's default
 * @param armor       absolute armor points (added to whatever the gear gives)
 * @param knockbackResistance 0..1
 * @param speedMultiplier multiplier on the type's base movement speed
 * @param followRange how far it notices players, and how far away guards of its own kind come to help it
 * @param homeRadius  how far it strolls from where it was placed while nobody is around, or 0 for no limit
 */
public record GuardianSpec(EntityType<? extends Mob> type, String name, ChatFormatting color, double maxHealth,
                           double attackDamage, double armor, double knockbackResistance, double speedMultiplier,
                           double followRange, int homeRadius, Map<EquipmentSlot, Gear> gear) {

    /** One enchantment and its level. Levels above the vanilla maximum are applied as given. */
    public record Ench(ResourceKey<Enchantment> enchantment, int level) {
    }

    /** One piece of gear. */
    public record Gear(Item item, List<Ench> enchantments) {
        public ItemStack create(RegistryAccess registries) {
            ItemStack stack = new ItemStack(item);
            Registry<Enchantment> lookup = registries.lookupOrThrow(Registries.ENCHANTMENT);
            for (Ench e : enchantments) {
                lookup.get(e.enchantment()).ifPresent(holder -> stack.enchant(holder, e.level()));
            }
            return stack;
        }
    }

    public static Builder builder(EntityType<? extends Mob> type, String name, ChatFormatting color) {
        return new Builder(type, name, color);
    }

    /**
     * Applies this spec to a mob: a new one before it is added to the world, or a saved one from an older version (every
     * value is set outright, so applying a spec again never adds up). The mob ends up at full health.
     */
    public void apply(Mob mob, RegistryAccess registries) {
        mob.setPersistenceRequired();
        mob.setCustomName(Component.literal(name).withStyle(color));
        mob.setCustomNameVisible(true);
        mob.addTag(GuardianBossController.SPEC_TAG);
        if (mob instanceof Zombie zombie) {
            zombie.setBaby(false);
        }
        AttributeInstance health = mob.getAttribute(Attributes.MAX_HEALTH);
        if (health != null) {
            health.removeModifiers(); // a zombie may have spawned as a "leader" with up to four times the health
        }
        setBase(mob, Attributes.MAX_HEALTH, maxHealth);
        if (attackDamage >= 0) {
            setBase(mob, Attributes.ATTACK_DAMAGE, attackDamage);
        }
        setBase(mob, Attributes.ARMOR, armor);
        setBase(mob, Attributes.KNOCKBACK_RESISTANCE, knockbackResistance);
        AttributeInstance speed = mob.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.setBaseValue(DefaultAttributes.getSupplier(type).getBaseValue(Attributes.MOVEMENT_SPEED) * speedMultiplier);
        }
        setBase(mob, Attributes.FOLLOW_RANGE, followRange);
        if (homeRadius > 0) {
            mob.setHomeTo(mob.blockPosition(), homeRadius);
        }
        mob.setHealth(mob.getMaxHealth());
        for (Map.Entry<EquipmentSlot, Gear> e : gear.entrySet()) {
            mob.setItemSlot(e.getKey(), e.getValue().create(registries));
        }
        for (EquipmentSlot slot : EquipmentSlot.VALUES) {
            mob.setDropChance(slot, 0.0F);
        }
    }

    private static void setBase(Mob mob, Holder<Attribute> attribute, double value) {
        AttributeInstance instance = mob.getAttribute(attribute);
        if (instance != null) {
            instance.setBaseValue(value);
        }
    }

    public static final class Builder {
        private final EntityType<? extends Mob> type;
        private final String name;
        private final ChatFormatting color;
        private double maxHealth = 40, attackDamage = -1, armor = 0, knockbackResistance = 0, speed = 1, followRange = 40;
        private int homeRadius;
        private final Map<EquipmentSlot, Gear> gear = new EnumMap<>(EquipmentSlot.class);

        private Builder(EntityType<? extends Mob> type, String name, ChatFormatting color) {
            this.type = type;
            this.name = name;
            this.color = color;
        }

        public Builder health(double v) {
            maxHealth = v;
            return this;
        }

        public Builder damage(double v) {
            attackDamage = v;
            return this;
        }

        public Builder armor(double v) {
            armor = v;
            return this;
        }

        public Builder knockbackResistance(double v) {
            knockbackResistance = v;
            return this;
        }

        public Builder speed(double multiplier) {
            speed = multiplier;
            return this;
        }

        public Builder followRange(double blocks) {
            followRange = blocks;
            return this;
        }

        public Builder homeRadius(int blocks) {
            homeRadius = blocks;
            return this;
        }

        /** Equips {@code item} in {@code slot}; enchantments are given as alternating key, level pairs. */
        public Builder gear(EquipmentSlot slot, Item item, Object... enchantments) {
            List<Ench> list = new ArrayList<>();
            for (int i = 0; i + 1 < enchantments.length; i += 2) {
                @SuppressWarnings("unchecked")
                ResourceKey<Enchantment> key = (ResourceKey<Enchantment>) enchantments[i];
                list.add(new Ench(key, (Integer) enchantments[i + 1]));
            }
            gear.put(slot, new Gear(item, List.copyOf(list)));
            return this;
        }

        /** Four armor pieces of one material tier, each with the same enchantments. */
        public Builder armorSet(Item helmet, Item chest, Item legs, Item boots, Object... enchantments) {
            gear(EquipmentSlot.HEAD, helmet, enchantments);
            gear(EquipmentSlot.CHEST, chest, enchantments);
            gear(EquipmentSlot.LEGS, legs, enchantments);
            return gear(EquipmentSlot.FEET, boots, enchantments);
        }

        public GuardianSpec build() {
            return new GuardianSpec(type, name, color, maxHealth, attackDamage, armor, knockbackResistance, speed, followRange, homeRadius,
                    Map.copyOf(gear));
        }
    }
}
