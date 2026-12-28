package net.mcreator.odito.manhunt;

import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SwordItem;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import net.mcreator.odito.OditoMod;

/**
 * Регистрация предметов режима: ТОЛЬКО броня и оружие.
 * Техники Обито — способности (см. {@link ObitoTechnique}), предметами не являются.
 * Класс не управляется MCreator (нет в metadata.files), поэтому не стирается при регенерации.
 */
public final class ManhuntRegistrar {

    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, OditoMod.MODID);

    // Стадия 1 — Генин
    public static final RegistryObject<Item> KONOHA_JACKET = armor("konoha_jacket",
            ObitoMaterials.Armor.KONOHA, ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> KUNAI = ITEMS.register("kunai",
            () -> new SwordItem(ObitoMaterials.WeaponTier.KUNAI, 3, -2.4F, new Item.Properties()));

    // Стадия 2 — Спиральный Зецу
    public static final RegistryObject<Item> ZETSU_ARMOR = armor("zetsu_armor",
            ObitoMaterials.Armor.ZETSU, ArmorItem.Type.CHESTPLATE);

    // Стадия 3 — Тигровая маска
    public static final RegistryObject<Item> TIGER_MASK = armor("tiger_mask",
            ObitoMaterials.Armor.TIGER, ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> TOBI_ROBE = armor("tobi_robe",
            ObitoMaterials.Armor.TOBI, ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> CHAKRA_CHAINS = ITEMS.register("chakra_chains",
            () -> new SwordItem(ObitoMaterials.WeaponTier.KUNAI, 4, -2.6F, new Item.Properties()));

    // Стадия 4 — Тоби в оранжевой маске
    public static final RegistryObject<Item> ORANGE_MASK = armor("orange_mask",
            ObitoMaterials.Armor.ORANGE, ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> TOBI_LEGGINGS = armor("tobi_leggings",
            ObitoMaterials.Armor.TOBI, ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> TOBI_BOOTS = armor("tobi_boots",
            ObitoMaterials.Armor.TOBI, ArmorItem.Type.BOOTS);

    // Стадия 5 — Белая маска и Риннеган
    public static final RegistryObject<Item> WHITE_MASK = armor("white_mask",
            ObitoMaterials.Armor.WHITE, ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> GUNBAI = ITEMS.register("gunbai",
            () -> new AxeItem(ObitoMaterials.WeaponTier.GUNBAI, 6.0F, -3.1F, new Item.Properties()));

    // Стадия 7 — Джубито
    public static final RegistryObject<Item> NUNOBOKO = ITEMS.register("nunoboko",
            () -> new SwordItem(ObitoMaterials.WeaponTier.GUNBAI, 9, -2.8F, new Item.Properties()));

    private static RegistryObject<Item> armor(String name, ArmorMaterial material, ArmorItem.Type type) {
        return ITEMS.register(name, () -> new ArmorItem(material, type, new Item.Properties()));
    }

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
    }
}
