package plugin.ap.dialogAuth.database;

import java.util.UUID;

public record LogSession(UUID uuid, String version, String address, long expireDate) {}