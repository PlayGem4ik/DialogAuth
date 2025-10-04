package plugin.ap.dialogAuth.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.plugin.bootstrap.BootstrapContext;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import plugin.ap.dialogAuth.config.ConfigManager;
import plugin.ap.dialogAuth.database.DataManager;
import plugin.ap.dialogAuth.utils.Formatter;

import javax.xml.crypto.Data;
import java.util.List;

public class CommandImpl {
    private final Plugin plugin;
    private final ConfigManager configManager;
    private final DataManager dataManager;
    private final LiteralArgumentBuilder<CommandSourceStack> root;
    private final LiteralArgumentBuilder<CommandSourceStack> root1;

    public CommandImpl(Plugin plugin, ConfigManager configManager, DataManager dataManager) {
        this.plugin = plugin;
        this.configManager = configManager;
        this.dataManager = dataManager;

        Command<CommandSourceStack> insufficientArgs = ctx -> {
            ctx.getSource().getSender().sendMessage(Component.text("Недостаточно аргументов!").color(TextColor.color(255, 105, 109)));

            return 1;
        };

        this.root = Commands.literal("changepassword").executes(insufficientArgs);

        RequiredArgumentBuilder<CommandSourceStack, String> currentPassword = Commands.argument("current_password", StringArgumentType.string()).executes(insufficientArgs);
        RequiredArgumentBuilder<CommandSourceStack, String> newPassword = Commands
                .argument("new_password", StringArgumentType.string())
                .executes(ctx -> {
                    CommandSender sender = ctx.getSource().getSender();

                    if (sender instanceof Player player) {
                        String currentPass = ctx.getArgument("current_password", String.class);
                        String newPass = ctx.getArgument("new_password", String.class);

                        if (dataManager.isValid(player, currentPass)) {
                            dataManager.insertPassword(player, newPass);
                            player.sendMessage(Formatter.format("<green>Успешно!"));
                        } else {
                            player.sendMessage(Formatter.format("<red>Неверный пароль..."));
                        }
                    }

                    return 1;
                })
                ;

        currentPassword.then(newPassword);

        this.root.then(currentPassword);

        this.root1 = Commands.literal("dialogauth").executes(ctx -> {
            CommandSender sender = ctx.getSource().getSender();

            configManager.reload();
            sender.sendMessage(Formatter.format(configManager.getConfig().getString("messages.success")));

            return 1;
        });
    }

    public void register() {
        plugin.getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS.newHandler(event -> {
            event.registrar().register(root.build(), configManager.getConfig().getStringList("commands.aliases"));
            event.registrar().register(root1.build());
        }));
    }
}
