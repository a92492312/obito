package net.mcreator.odito.manhunt;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "odito", bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ObitoCommands {

    @SubscribeEvent
    public static void onRegister(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("obito")
                .then(Commands.literal("start")
                        .requires(src -> src.hasPermission(2))
                        .executes(ctx -> {
                            ManhuntRoles.start(ctx.getSource().getServer());
                            return 1;
                        }))
                .then(Commands.literal("stop")
                        .requires(src -> src.hasPermission(2))
                        .executes(ctx -> {
                            ManhuntRoles.stop(ctx.getSource().getServer());
                            ctx.getSource().sendSystemMessage(Component.literal("§5[Obito] §rОхота остановлена."));
                            return 1;
                        }))
                .then(Commands.literal("give")
                        .requires(src -> src.hasPermission(2))
                        .executes(ctx -> {
                            ManhuntRoles.giveKits(ctx.getSource().getServer());
                            ctx.getSource().sendSystemMessage(Component.literal("§5[Obito] §rСнаряжение стадий выдано."));
                            return 1;
                        }))
                .then(Commands.literal("status")
                        .executes(ctx -> {
                            ManhuntRoles.printStatus(ctx.getSource());
                            return 1;
                        }))
                .then(Commands.literal("power")
                        .then(Commands.literal("info")
                                .executes(ctx -> {
                                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                                    ctx.getSource().sendSystemMessage(Component.literal(
                                            "§5[Obito] §rСила: " + ObitoPower.get(p) + " — " + ObitoPower.stage(p).title()));
                                    return 1;
                                }))
                        .then(Commands.literal("set")
                                .requires(src -> src.hasPermission(2))
                                .then(Commands.argument("target", EntityArgument.player())
                                        .then(Commands.argument("amount", IntegerArgumentType.integer(0, 100000))
                                                .executes(ctx -> {
                                                    ServerPlayer p = EntityArgument.getPlayer(ctx, "target");
                                                    int amount = IntegerArgumentType.getInteger(ctx, "amount");
                                                    ObitoPower.setPower(p, amount);
                                                    ctx.getSource().sendSystemMessage(Component.literal(
                                                            "§5[Obito] §r" + p.getName().getString() + " → сила " + amount));
                                                    return 1;
                                                })))))
                .then(Commands.literal("role")
                        .then(Commands.literal("set")
                                .requires(src -> src.hasPermission(2))
                                .then(Commands.argument("target", EntityArgument.player())
                                        .then(Commands.argument("rolename", StringArgumentType.word())
                                                .executes(ctx -> {
                                                    ServerPlayer p = EntityArgument.getPlayer(ctx, "target");
                                                    String r = StringArgumentType.getString(ctx, "rolename").toLowerCase();
                                                    int role = switch (r) {
                                                        case "speedrunner", "runner", "sr" -> ManhuntRoles.SPEEDRUNNER;
                                                        case "hunter", "h" -> ManhuntRoles.HUNTER;
                                                        default -> ManhuntRoles.NONE;
                                                    };
                                                    ManhuntRoles.setRole(p, role);
                                                    String label = role == ManhuntRoles.SPEEDRUNNER ? "Спидраннер"
                                                            : role == ManhuntRoles.HUNTER ? "Охотник" : "Без роли";
                                                    ctx.getSource().sendSystemMessage(
                                                            Component.literal("§5[Obito] §r" + p.getName().getString() + " → " + label));
                                                    return 1;
                                                }))))
                        .then(Commands.literal("list")
                                .executes(ctx -> {
                                    ManhuntRoles.printStatus(ctx.getSource());
                                    return 1;
                                }))));
    }
}
