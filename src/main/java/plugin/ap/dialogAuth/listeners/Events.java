package plugin.ap.dialogAuth.listeners;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.mindrot.jbcrypt.BCrypt;
import plugin.ap.dialogAuth.database.DataManager;
import plugin.ap.dialogAuth.dialog.DialogManager;
import plugin.ap.dialogAuth.database.LogSession;

import java.util.Set;
import java.util.stream.Collectors;

public class Events implements Listener {
    private final DataManager dataManager;
    private final DialogManager dialogManager;

    public Events(DataManager dataManager, DialogManager dialogManager) {
        this.dataManager = dataManager;
        this.dialogManager = dialogManager;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Player player = e.getPlayer();

        Set<LogSession> sessions = dataManager.getSessions()
                .stream()
                .filter(session -> {
                    if (session.expireDate() <= System.currentTimeMillis()) {
                        dataManager.removeSession(session);
                        return false;
                    }

                    return session.uuid().equals(player.getUniqueId())
                            && BCrypt.checkpw(player.getAddress().getAddress().getHostAddress(), session.address())
                            && session.version().equals(String.format("%d-%s", player.getProtocolVersion(), player.getClientBrandName()));
                })
                .collect(Collectors.toSet());

        if (sessions.isEmpty() || !dataManager.hasPassword(player)) {
            dialogManager.openAuth(player);
        }
    }
}
