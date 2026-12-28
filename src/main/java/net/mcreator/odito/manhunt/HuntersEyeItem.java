package net.mcreator.odito.manhunt;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;

/**
 * «Глаз Охотника» — предмет охотника. Постоянный трекинг цели рисуется в HUD
 * (см. {@link ObitoManhuntOverlay}); по ПКМ предмет пингует точные координаты
 * спидраннера в чат (аналог компаса из manhunt).
 */
public class HuntersEyeItem extends Item {

    public HuntersEyeItem() {
        super(new Item.Properties().stacksTo(1).rarity(Rarity.RARE));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level world, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!world.isClientSide && player instanceof ServerPlayer sp) {
            ServerPlayer target = ManhuntRoles.findSpeedrunnerNearest(sp);
            if (target == null) {
                sp.sendSystemMessage(Component.literal("§5[Глаз Охотника] §rНет живой цели (спидраннера)."));
            } else {
                BlockPos p = target.blockPosition();
                double d = sp.distanceTo(target);
                sp.sendSystemMessage(Component.literal(String.format(
                        "§5[Глаз Охотника] §rЦель §f%s§r: x=%d, y=%d, z=%d, дистанция §c%.0f§r блоков",
                        target.getName().getString(), p.getX(), p.getY(), p.getZ(), d)));
            }
        }
        return InteractionResultHolder.success(stack);
    }
}
