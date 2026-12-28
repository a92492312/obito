package net.mcreator.odito.manhunt;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import net.mcreator.odito.OditoMod;

/**
 * Регистрация кастомных предметов и эффектов режима manhunt.
 * Этот класс НЕ управляется MCreator (нет в metadata.files), поэтому
 * его содержимое не стирается при пересборке рабочего пространства.
 */
public final class ManhuntRegistrar {

    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, OditoMod.MODID);
    public static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, OditoMod.MODID);

    public static final RegistryObject<Item> KAMUI_MANGEKYO =
            ITEMS.register("kamui_mangekyo", net.mcreator.odito.item.KamuiMangekyoItem::new);
    public static final RegistryObject<Item> HUNTERS_EYE =
            ITEMS.register("hunters_eye", net.mcreator.odito.manhunt.HuntersEyeItem::new);
    public static final RegistryObject<MobEffect> PHASING =
            EFFECTS.register("phasing", net.mcreator.odito.potion.PhasingMobEffect::new);

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
        EFFECTS.register(bus);
    }
}
