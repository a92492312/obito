package net.mcreator.odito.client;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import net.mcreator.odito.OditoMod;

@Mod.EventBusSubscriber(modid = OditoMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ObitoKeyRegistry {

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        TechniqueKeyBindings.init();
        event.register(TechniqueKeyBindings.castKey);
        event.register(TechniqueKeyBindings.nextKey);
        event.register(TechniqueKeyBindings.shieldKey);
    }
}
