package cart3r.client.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Compact CART3R-styled player list shown while the vanilla list key is held. */
public final class PlayerListVisuals {
    public static boolean enabled = false;
    private static final int PANEL = 0xE90A0712;
    private static final int PURPLE = 0xFFB98AE8;
    private static final int TEXT = 0xFFF5F0FF;
    private static final int MUTED = 0xFFB9AFC5;

    private PlayerListVisuals() {}

    public static void render(DrawContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayNetworkHandler network = client.getNetworkHandler();
        if (!enabled || client.player == null || network == null || client.options.hudHidden) return;

        List<PlayerListEntry> entries = new ArrayList<>(network.getListedPlayerListEntries());
        entries.sort(Comparator.comparing(entry -> entry.getProfile().getName(), String.CASE_INSENSITIVE_ORDER));
        int shown = Math.min(entries.size(), 12);
        int width = 246;
        int height = 34 + shown * 19 + (entries.size() > shown ? 18 : 0);
        int x = (client.getWindow().getScaledWidth() - width) / 2;
        int y = 18;

        context.fill(x + 3, y, x + width - 3, y + height, PANEL);
        context.fill(x, y + 3, x + 3, y + height - 3, PANEL);
        context.fill(x + width - 3, y + 3, x + width, y + height - 3, PANEL);
        context.fill(x + 3, y, x + width - 3, y + 2, PURPLE);
        context.fill(x + 3, y + height - 2, x + width - 3, y + height, 0xFF49305F);

        context.drawTextWithShadow(client.textRenderer, Text.literal("CART3R  •  ONLINE"),
                x + 10, y + 8, 0xFFD8B8FF);
        String count = Integer.toString(entries.size());
        context.drawTextWithShadow(client.textRenderer, Text.literal(count),
                x + width - 10 - client.textRenderer.getWidth(count), y + 8, TEXT);
        context.fill(x + 10, y + 25, x + width - 10, y + 26, 0xFF49305F);

        for (int i = 0; i < shown; i++) {
            PlayerListEntry entry = entries.get(i);
            int rowY = y + 31 + i * 19;
            if ((i & 1) == 0) context.fill(x + 7, rowY - 2, x + width - 7, rowY + 16, 0x351B1425);

            String name = entry.getDisplayName() == null
                    ? entry.getProfile().getName()
                    : entry.getDisplayName().getString();
            boolean friend = FriendsManager.isFriend(client.world == null ? null : client.world.getPlayerByUuid(entry.getProfile().getId()));
            name = client.textRenderer.trimToWidth((friend ? "✦ " : "") + name, 164);
            int nameColor = friend ? 0xFF8FE0B2
                    : client.player.getUuid().equals(entry.getProfile().getId()) ? 0xFFE0C4FF : TEXT;
            context.drawTextWithShadow(client.textRenderer, Text.literal(name), x + 12, rowY + 2, nameColor);

            int latency = entry.getLatency();
            String ping = latency < 0 ? "--" : latency + "ms";
            int pingColor = latency < 0 ? MUTED : latency < 80 ? 0xFF8FE0B2 : latency < 160 ? 0xFFE8D18C : 0xFFFF9BB8;
            context.fill(x + width - 55, rowY + 6, x + width - 51, rowY + 10, pingColor);
            context.drawTextWithShadow(client.textRenderer, Text.literal(ping),
                    x + width - 44, rowY + 2, pingColor);
        }

        if (entries.size() > shown) {
            String more = "+" + (entries.size() - shown) + " more";
            context.drawTextWithShadow(client.textRenderer, Text.literal(more),
                    x + 12, y + 31 + shown * 19, MUTED);
        }
    }
}
