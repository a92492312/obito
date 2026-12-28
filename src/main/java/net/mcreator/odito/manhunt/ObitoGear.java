package net.mcreator.odito.manhunt;

import java.util.List;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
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
            case GENIN -> List.of(ManhuntRegistrar.KONOHA_JACKET, ManhuntRegistrar.KUNAI);
            case ZETSU -> List.of(ManhuntRegistrar.ZETSU_ARMOR);
            case TIGER -> List.of(ManhuntRegistrar.TIGER_MASK, ManhuntRegistrar.TOBI_ROBE,
                    ManhuntRegistrar.CHAKRA_CHAINS);
            case TOBI -> List.of(ManhuntRegistrar.ORANGE_MASK, ManhuntRegistrar.TOBI_LEGGINGS,
                    ManhuntRegistrar.TOBI_BOOTS);
            case PAIN -> List.of(ManhuntRegistrar.WHITE_MASK, ManhuntRegistrar.GUNBAI);
            case NO_MASK, SIX_PATHS -> List.of();
            case JUUBI -> List.of(ManhuntRegistrar.NUNOBOKO);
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
