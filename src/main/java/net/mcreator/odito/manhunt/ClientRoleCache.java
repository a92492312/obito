package net.mcreator.odito.manhunt;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Клиентское зеркало ролей, заполняется пакетом {@code RoleSyncPacket}.
 * Используется HUD-оверлеем для отрисовки трекера охотника / предупреждения спидраннеру.
 */
public final class ClientRoleCache {

    private static final Map<UUID, Integer> ROLES = new ConcurrentHashMap<>();
    private static boolean active = false;

    private ClientRoleCache() {
    }

    public static void setRoles(Map<UUID, Integer> roles, boolean isActive) {
        ROLES.clear();
        if (roles != null) {
            ROLES.putAll(roles);
        }
        active = isActive;
    }

    public static int getRole(UUID uuid) {
        return ROLES.getOrDefault(uuid, ManhuntRoles.NONE);
    }

    public static boolean isActive() {
        return active;
    }
}
