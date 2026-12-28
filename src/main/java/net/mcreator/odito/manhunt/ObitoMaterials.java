package net.mcreator.odito.manhunt;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Tier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.item.crafting.Ingredient;

/** Материалы брони и оружия режима Обито. */
public final class ObitoMaterials {

    private ObitoMaterials() {
    }

    /** Маска Обито (только шлем). */
    public enum Mask implements ArmorMaterial {
        INSTANCE;

        @Override
        public int getDurabilityForType(ArmorItem.Type type) {
            return 12 * baseDurability(type);
        }

        @Override
        public int getDefenseForType(ArmorItem.Type type) {
            return type == ArmorItem.Type.HELMET ? 3 : 0;
        }

        @Override
        public int getEnchantmentValue() {
            return 15;
        }

        @Override
        public SoundEvent getEquipSound() {
            return SoundEvents.ARMOR_EQUIP_LEATHER;
        }

        @Override
        public Ingredient getRepairIngredient() {
            return Ingredient.of(Items.LEATHER);
        }

        @Override
        public String getName() {
            return "odito:obito_mask";
        }

        @Override
        public float getToughness() {
            return 0.0F;
        }

        @Override
        public float getKnockbackResistance() {
            return 0.0F;
        }
    }

    /** Плащ Акацуки (Тоби): нагрудник, поножи, ботинки. */
    public enum Tobi implements ArmorMaterial {
        INSTANCE;

        @Override
        public int getDurabilityForType(ArmorItem.Type type) {
            return 15 * baseDurability(type);
        }

        @Override
        public int getDefenseForType(ArmorItem.Type type) {
            return switch (type) {
                case HELMET -> 0;
                case CHESTPLATE -> 5;
                case LEGGINGS -> 4;
                case BOOTS -> 2;
            };
        }

        @Override
        public int getEnchantmentValue() {
            return 12;
        }

        @Override
        public SoundEvent getEquipSound() {
            return SoundEvents.ARMOR_EQUIP_LEATHER;
        }

        @Override
        public Ingredient getRepairIngredient() {
            return Ingredient.of(Items.LEATHER);
        }

        @Override
        public String getName() {
            return "odito:tobi";
        }

        @Override
        public float getToughness() {
            return 1.0F;
        }

        @Override
        public float getKnockbackResistance() {
            return 0.0F;
        }
    }

    /** Базовая прочность по слоту (относительная, как у ванильной кожи). */
    private static int baseDurability(ArmorItem.Type type) {
        return switch (type) {
            case HELMET -> 11;
            case CHESTPLATE -> 16;
            case LEGGINGS -> 15;
            case BOOTS -> 13;
        };
    }

    /** Уровни инструментов: кунай и гунбай. */
    public enum WeaponTier implements Tier {
        KUNAI(400, 6.0F, 1.0F, 15, Items.IRON_INGOT),
        GUNBAI(700, 7.0F, 3.0F, 12, Items.IRON_INGOT);

        private final int uses;
        private final float speed;
        private final float attackBonus;
        private final int enchantValue;
        private final net.minecraft.world.item.Item repair;

        WeaponTier(int uses, float speed, float attackBonus, int enchantValue,
                   net.minecraft.world.item.Item repair) {
            this.uses = uses;
            this.speed = speed;
            this.attackBonus = attackBonus;
            this.enchantValue = enchantValue;
            this.repair = repair;
        }

        @Override
        public int getUses() {
            return uses;
        }

        @Override
        public float getSpeed() {
            return speed;
        }

        @Override
        public float getAttackDamageBonus() {
            return attackBonus;
        }

        @Override
        public TagKey<Block> getIncorrectBlocksForDrops() {
            return BlockTags.INCORRECT_FOR_IRON_TOOL;
        }

        @Override
        public int getEnchantmentValue() {
            return enchantValue;
        }

        @Override
        public Ingredient getRepairIngredient() {
            return Ingredient.of(repair);
        }
    }
}
