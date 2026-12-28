package net.mcreator.odito.manhunt;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.gui.overlay.RegisterGuiOverlaysEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import net.mcreator.odito.OditoMod;

@Mod.EventBusSubscriber(modid = OditoMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ObitoClientOverlays {

    @SubscribeEvent
    public static void register(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("obito_manhunt", ObitoManhuntOverlay::render);
    }
}
