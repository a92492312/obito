package net.mcreator.odito.manhunt;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;

/** Материалы брони и оружия режима Обито. */
public final class ObitoMaterials {

    private ObitoMaterials() {
    }

    /**
     * Броня по частям тела. Защита задаётся по слотам; слоты без защиты = 0.
     * Имя материала — путь к текстурам {@code textures/models/armor/<name>_layer_N.png}.
     */
    public enum Armor implements ArmorMaterial {
        KONOHA("konoha", 0, 3, 0, 0),
        ZETSU("zetsu", 0, 5, 0, 0),
        TIGER("tiger", 3, 0, 0, 0),
        TOBI("tobi", 0, 5, 4, 2),
        ORANGE("orange", 3, 0, 0, 0),
        WHITE("white", 4, 0, 0, 0);

        private final String materialName;
        private final int helmet;
        private final int chest;
        private final int legs;
        private final int boots;

        Armor(String materialName, int helmet, int chest, int legs, int boots) {
            this.materialName = materialName;
            this.helmet = helmet;
            this.chest = chest;
            this.legs = legs;
            this.boots = boots;
        }

        @Override
        public int getDurabilityForType(ArmorItem.Type type) {
            return 14 * baseDurability(type);
        }

        @Override
        public int getDefenseForType(ArmorItem.Type type) {
            return switch (type) {
                case HELMET -> helmet;
                case CHESTPLATE -> chest;
                case LEGGINGS -> legs;
                case BOOTS -> boots;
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
            return "odito:" + materialName;
        }

        @Override
        public float getToughness() {
            return this == TOBI || this == ZETSU ? 1.0F : 0.0F;
        }

        @Override
        public float getKnockbackResistance() {
            return 0.0F;
        }

        private static int baseDurability(ArmorItem.Type type) {
            return switch (type) {
                case HELMET -> 11;
                case CHESTPLATE -> 16;
                case LEGGINGS -> 15;
                case BOOTS -> 13;
            };
        }
    }

    /** Уровни оружия: кунай, гунбай и цепи/меч — подбираются по силе. */
    public enum WeaponTier implements Tier {
        KUNAI(400, 6.0F, 1.0F, 15, Items.IRON_INGOT),
        GUNBAI(700, 7.0F, 3.0F, 12, Items.IRON_INGOT);

        private final int uses;
        private final float speed;
        private final float attackBonus;
        private final int enchantValue;
        private final Item repair;

        WeaponTier(int uses, float speed, float attackBonus, int enchantValue, Item repair) {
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

        /** Уровень добычи в Forge 1.20.1 (0 дерево, 1 камень, 2 железо). */
        @Override
        public int getLevel() {
            return 2;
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
