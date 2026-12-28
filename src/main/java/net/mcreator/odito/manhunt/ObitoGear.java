package net.mcreator.odito.manhunt;

import java.util.List;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.registries.RegistryObject;

/**
 * Броня и оружие, открываемые стадиями. Это единственные предметы режима —
 * техники предметами не являются.
 */
public final class ObitoGear {

    private ObitoGear() {
    }

    public static List<RegistryObject<Item>> forStage(ObitoStage stage) {
        return switch (stage) {
            case GENIN -> List.of(ManhuntRegistrar.OBITO_MASK, ManhuntRegistrar.KUNAI);
            case CHUNIN -> List.of(ManhuntRegistrar.TOBI_ROBE, ManhuntRegistrar.GUNBAI);
            case MANGEKYO -> List.of(ManhuntRegistrar.TOBI_LEGGINGS);
            case KAMUI_DIMENSION -> List.of(ManhuntRegistrar.TOBI_BOOTS);
            case JUUBI, INFINITE_TSUKUYOMI -> List.of();
        };
    }

    /** Выдать всё снаряжение стадий ≤ upTo, которого ещё нет в инвентаре. */
    public static void grantUpTo(ServerPlayer player, ObitoStage upTo) {
        for (ObitoStage stage : ObitoStage.values()) {
            if (stage.ordinal() > upTo.ordinal()) {
                break;
            }
            for (RegistryObject<Item> entry : forStage(stage)) {
                Item item = entry.get();
                if (player.getInventory().hasAnyMatching(s -> s.is(item))) {
                    continue;
                }
                ItemStack stack = new ItemStack(item);
                if (!player.getInventory().add(stack)) {
                    player.drop(stack, false);
                }
            }
        }
    }
}
