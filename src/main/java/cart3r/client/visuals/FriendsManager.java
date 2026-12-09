package cart3r.client.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.hit.EntityHitResult;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

/** Local-only friend markers; no server commands, packets or account data are used. */
public final class FriendsManager {
    private static final Set<UUID> FRIENDS = new LinkedHashSet<>();

    private FriendsManager() {}

    public static boolean isFriend(PlayerEntity player) {
        return player != null && isFriend(player.getUuid());
    }

    public static boolean isFriend(UUID id) {
        return id != null && FRIENDS.contains(id);
    }

    public static boolean toggle(PlayerEntity player) {
        if (player == null) return false;
        UUID id = player.getUuid();
        if (FRIENDS.remove(id)) return false;
        FRIENDS.add(id);
        return true;
    }

    public static boolean toggleCurrentTarget() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.crosshairTarget instanceof EntityHitResult hit && hit.getEntity() instanceof PlayerEntity player
                && player != client.player) {
            return toggle(player);
        }
        return false;
    }

    public static boolean isCurrentTargetFriend() {
        MinecraftClient client = MinecraftClient.getInstance();
        return client.crosshairTarget instanceof EntityHitResult hit
                && hit.getEntity() instanceof PlayerEntity player && isFriend(player);
    }

    public static String serialize() {
        return FRIENDS.stream().map(UUID::toString).collect(java.util.stream.Collectors.joining(","));
    }

    public static void load(String encoded) {
        FRIENDS.clear();
        if (encoded == null || encoded.isBlank()) return;
        for (String token : encoded.split(",")) {
            try { FRIENDS.add(UUID.fromString(token.trim())); }
            catch (IllegalArgumentException ignored) { }
        }
    }
}
