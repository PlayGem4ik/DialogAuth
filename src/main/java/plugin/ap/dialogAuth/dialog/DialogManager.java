package plugin.ap.dialogAuth.dialog;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.input.TextDialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import plugin.ap.dialogAuth.config.ConfigManager;
import plugin.ap.dialogAuth.database.DataManager;
import plugin.ap.dialogAuth.utils.Formatter;

import java.util.List;

public class DialogManager {
    private static final String REMEMBER_ME_KEY = "remember_me";
    private static final String PASSWORD_KEY = "password";

    private static final ClickCallback.Options CALLBACK = ClickCallback.Options.builder()
            .lifetime(ClickCallback.DEFAULT_LIFETIME)
            .uses(ClickCallback.UNLIMITED_USES)
            .build();

    private final DataManager dataManager;
    private final ConfigManager configManager;

    public DialogManager(DataManager dataManager, ConfigManager configManager) {
        this.dataManager = dataManager;
        this.configManager = configManager;
    }

    private DialogInput getRememberMeInput() {
        return DialogInput
                .bool(REMEMBER_ME_KEY, Formatter.format(configManager.getConfig().getString("messages.remember-me-input")))
                .initial(true)
                .build();
    }

    public DialogInput getPasswordInput() {
        final ConfigurationSection messagesSection = configManager.getConfig().getConfigurationSection("messages");
        final ConfigurationSection passwordSection = configManager.getConfig().getConfigurationSection("password");

        return DialogInput
                .text(PASSWORD_KEY, Formatter.format(messagesSection.getString("password-input")))
                .width(passwordSection.getInt("width"))
                .multiline(TextDialogInput.MultilineOptions.create(passwordSection.getInt("max-lines"), passwordSection.getInt("height")))
                .maxLength(passwordSection.getInt("max-length"))
                .build();
    }

    private ActionButton getSendButton(Player player) {
        final ConfigurationSection section = configManager.getConfig().getConfigurationSection("messages");

        boolean hasPassword = dataManager.hasPassword(player);

        final Component text = Formatter.format(section.getString(hasPassword ? "auth-button" : "reg-button"));
        final Component tooltip = Formatter.format(section.getString(hasPassword ? "auth-tooltip" : "reg-tooltip"));

        final DialogAction.CustomClickAction action =
                hasPassword
                        ?
                        DialogAction.customClick(((response, audience) -> {
                            Player viewer = (Player) audience;

                            boolean passed = dataManager.isValid(viewer, response.getText(PASSWORD_KEY));
                            if (passed) {
                                if (response.getBoolean(REMEMBER_ME_KEY)) {
                                    dataManager.insertSession(viewer);
                                }

                                viewer.sendMessage(Formatter.format(section.getString("success")));
                                viewer.closeDialog();
                            } else {
                                viewer.kick(Formatter.format(section.getString("failure")));
                            }
                        }), CALLBACK)
                        :
                        DialogAction.customClick(((response, audience) -> {
                            Player viewer = (Player) audience;

                            dataManager.insertPassword(viewer, response.getText(PASSWORD_KEY));

                            if (response.getBoolean(REMEMBER_ME_KEY)) {
                                dataManager.insertSession(player);
                            }
                        }), CALLBACK)

        ;

        return ActionButton.builder(text)
                .tooltip(tooltip)
                .action(action)
                .build();
    }

    private Dialog getAuthDialog(Player player) {
        Component title = Formatter.format(configManager.getConfig().getString(dataManager.hasPassword(player) ? "messages.auth-title" : "messages.reg-title"));

        return Dialog.create(factory -> {
            factory.empty()
                    .base(DialogBase.builder(title)
                            .inputs(List.of(getRememberMeInput(), getPasswordInput()))
                            .canCloseWithEscape(false)
                            .build())
                    .type(DialogType.notice(getSendButton(player)))
                    ;
        });
    }

    public void openAuth(Player player) {
        player.showDialog(getAuthDialog(player));
    }

    public DataManager getDataManager() {
        return dataManager;
    }
}
