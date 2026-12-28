package net.mcreator.odito.manhunt;

import net.minecraft.world.item.ArmorItem;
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
    public static final RegistryObject<Item> OBITO_MASK =
            ITEMS.register("obito_mask", () -> new ArmorItem(ObitoMaterials.Mask.INSTANCE,
                    ArmorItem.Type.HELMET, new Item.Properties()));
    public static final RegistryObject<Item> KUNAI =
            ITEMS.register("kunai", () -> new SwordItem(ObitoMaterials.WeaponTier.KUNAI, 3, -2.4F,
                    new Item.Properties()));

    // Стадия 2 — Чунин
    public static final RegistryObject<Item> TOBI_ROBE =
            ITEMS.register("tobi_robe", () -> new ArmorItem(ObitoMaterials.Tobi.INSTANCE,
                    ArmorItem.Type.CHESTPLATE, new Item.Properties()));
    public static final RegistryObject<Item> GUNBAI =
            ITEMS.register("gunbai", () -> new AxeItem(ObitoMaterials.WeaponTier.GUNBAI, 6.0F, -3.1F,
                    new Item.Properties()));

    // Стадия 3 — Мангэкё
    public static final RegistryObject<Item> TOBI_LEGGINGS =
            ITEMS.register("tobi_leggings", () -> new ArmorItem(ObitoMaterials.Tobi.INSTANCE,
                    ArmorItem.Type.LEGGINGS, new Item.Properties()));

    // Стадия 4 — Измерение Камуи
    public static final RegistryObject<Item> TOBI_BOOTS =
            ITEMS.register("tobi_boots", () -> new ArmorItem(ObitoMaterials.Tobi.INSTANCE,
                    ArmorItem.Type.BOOTS, new Item.Properties()));

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
    }
}
