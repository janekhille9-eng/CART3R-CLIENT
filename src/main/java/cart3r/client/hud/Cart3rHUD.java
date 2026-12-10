package cart3r.client.hud;

import cart3r.client.Cart3rClient;
import cart3r.client.gui.Cart3rClickScreen;
import cart3r.client.spotify.SpotifyManager;
import cart3r.client.combat.KillAuraModule;
import cart3r.client.combat.AutoTrapModule;
import cart3r.client.combat.AutoWebModule;
import cart3r.client.combat.AutoTotemModule;
import cart3r.client.combat.AutoArmorModule;
import cart3r.client.combat.TargetStrafeModule;
import cart3r.client.combat.BacktrackModule;
import cart3r.client.combat.CombatAssistModule;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

public final class Cart3rHUD {
    public static boolean enabled = true;
    public static boolean showCoordinates = true;
    public static boolean showKeystrokes = true;
    public static boolean showPing = true;
    public static boolean showCPS = true;
    public static boolean showArmor = true;
    public static boolean showEnabledModules = true;
    public static int mainX = 10, mainY = 10;
    public static int keysX = 190, keysY = 10;
    public static int armorX = -1, armorY = -1;

    private static final int TEXT = 0xFFF5F5F5;
    private static final int MUTED = 0xFFCCCCCC;
    private static final int PURPLE = 0x55FFFFFF;
    private static final int DEEP = 0x18FFFFFF;
    private static final int EDGE = 0x44FFFFFF;

    private Cart3rHUD() {}

    public static void register() {
        // Render after the complete vanilla HUD so the CART3R overlay remains visible
        // above status bars, chat and other vanilla HUD layers on 1.21.4.
        HudRenderCallback.EVENT.register(Cart3rHUD::render);
    }

    private static void render(DrawContext context, net.minecraft.client.render.RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!enabled || client.player == null || client.world == null || client.options.hudHidden) return;

        List<String> lines = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();
        int fps = client.getCurrentFps();
        lines.add("FPS  " + fps);
        colors.add(fps >= 120 ? 0xFF9FE6C0 : fps >= 60 ? TEXT : 0xFFFFA0B8);

        if (showCoordinates) {
            lines.add(String.format(java.util.Locale.ROOT, Cart3rClickScreen.tr("XYZ  %.1f  /  %.1f  /  %.1f", "XYZ  %.1f  /  %.1f  /  %.1f"),
                    client.player.getX(), client.player.getY(), client.player.getZ()));
            colors.add(MUTED);
        }

        if (showPing) {
            PlayerListEntry entry = client.getNetworkHandler() == null ? null
                    : client.getNetworkHandler().getPlayerListEntry(client.player.getUuid());
            int latency = entry == null ? -1 : entry.getLatency();
            lines.add(latency < 0 ? "PING  --" : "PING  " + latency + " ms");
            colors.add(latency < 0 ? MUTED : latency < 80 ? 0xFF9FE6C0 : latency < 160 ? 0xFFFFD58F : 0xFFFFA0B8);
        }

        if (showCPS) {
            lines.add(Cart3rClickScreen.tr("CPS  L ", "CPS  L ") + CPSCounter.getLeftCps() + Cart3rClickScreen.tr("  /  R ", "  /  P ") + CPSCounter.getRightCps());
            colors.add(0xFFD4B2FF);
        }

        // Size the card from its actual contents so long coordinates and ping
        // values never spill outside the background on different GUI scales.
        int screenWidth = client.getWindow().getScaledWidth();
        int availableWidth = Math.max(1, screenWidth - 20);
        int desiredWidth = 166;
        for (String line : lines) desiredWidth = Math.max(desiredWidth, client.textRenderer.getWidth(line) + 18);
        int width = Math.min(desiredWidth, availableWidth);
        int height = 48 + lines.size() * 14;
        int x = Math.max(0, Math.min(mainX, screenWidth - width));
        int y = Math.max(0, Math.min(mainY, client.getWindow().getScaledHeight() - height));

        drawGlassPanel(context, x, y, width, height, 7);
        context.drawTextWithShadow(client.textRenderer, Text.literal("CART3R"), x + 9, y + 7, 0xFFC9A3FF);
        if (width >= 190) {
            context.drawTextWithShadow(client.textRenderer, Text.literal("COSMIC GLASS  /  " + Cart3rClient.VERSION), x + 73, y + 7, MUTED);
        }
        context.fill(x + 8, y + 20, x + width - 8, y + 21, EDGE);

        int lineY = y + 27;
        for (int i = 0; i < lines.size(); i++) {
            String visibleLine = client.textRenderer.trimToWidth(lines.get(i), Math.max(1, width - 18));
            context.drawTextWithShadow(client.textRenderer, Text.literal(visibleLine), x + 9, lineY, colors.get(i));
            lineY += 14;
        }

        if (showKeystrokes) {
            int kx = Math.max(0, Math.min(keysX, screenWidth - 64));
            int ky = Math.max(0, Math.min(keysY, client.getWindow().getScaledHeight() - 54));
            drawGlassPanel(context, kx - 3, ky - 3, 66, 56, 6);
            context.fill(kx + 7, ky - 2, kx + 53, ky - 1, 0x22FFFFFF);
            context.fill(kx + 8, ky + 2, kx + 52, ky + 3, 0x18FFFFFF);
            drawKey(context, client, kx + 18, ky, 24, 16, "W", client.options.forwardKey.isPressed());
            drawKey(context, client, kx, ky + 18, 24, 16, "A", client.options.leftKey.isPressed());
            drawKey(context, client, kx + 18, ky + 18, 24, 16, "S", client.options.backKey.isPressed());
            drawKey(context, client, kx + 36, ky + 18, 24, 16, "D", client.options.rightKey.isPressed());
            drawKey(context, client, kx, ky + 36, 34, 14, "SHIFT", client.options.sneakKey.isPressed());
            drawKey(context, client, kx + 36, ky + 36, 24, 14, "JUMP", client.options.jumpKey.isPressed());
        }

        if (showArmor) drawArmor(context, client);
        drawSpotifyLockScreenWidget(context, client);
        if (showEnabledModules) drawEnabledModules(context, client);
    }

    /** Compact lock-screen-inspired Spotify glass card, anchored at the top center of the game HUD. */
    private static void drawSpotifyLockScreenWidget(DrawContext context, MinecraftClient client) {
        int screenWidth = client.getWindow().getScaledWidth();
        int cardWidth = Math.min(286, Math.max(190, screenWidth - 16));
        int cardHeight = 46;
        int x = (screenWidth - cardWidth) / 2;
        int y = 8;
        boolean connected = SpotifyManager.isConnected();
        String title = connected ? SpotifyManager.getTrack() : "Spotify • press F8 to connect";
        String subtitle = connected
                ? (SpotifyManager.getArtist().isBlank() ? SpotifyManager.getAlbum() : SpotifyManager.getArtist())
                : "CART3R MUSIC";
        if (title == null || title.isBlank()) title = "Nothing playing";
        if (subtitle == null) subtitle = "";

        // Nearly transparent neutral glass surface, rendered in the game HUD.
        drawGlassPanel(context, x, y, cardWidth, cardHeight, 9);

        int discX = x + 13;
        int discY = y + 10;
        drawGlassPanel(context, discX, discY, 20, 18, 8);
        context.fill(discX + 9, discY + 8, discX + 11, discY + 10, 0x88FFFFFF);

        int textX = x + 42;
        int textWidth = Math.max(40, cardWidth - 92);
        String safeTitle = client.textRenderer.trimToWidth(title, textWidth);
        String safeSubtitle = client.textRenderer.trimToWidth(subtitle, textWidth);
        context.drawTextWithShadow(client.textRenderer, Text.literal(safeTitle), textX, y + 10, 0xFFF5F5F5);
        context.drawTextWithShadow(client.textRenderer, Text.literal(safeSubtitle), textX, y + 25, 0xFFCCCCCC);

        String playback = connected && SpotifyManager.isPlaying() ? "Ⅱ" : "▶";
        context.drawCenteredTextWithShadow(client.textRenderer, Text.literal(playback),
                x + cardWidth - 25, y + 17, 0xFFFFFFFF);
        context.drawTextWithShadow(client.textRenderer, Text.literal("SPOTIFY"),
                x + cardWidth - 65, y + 5, 0xFFBFBFBF);
    }

    /**
     * Compact glass status stack beside the crosshair. Only enabled modules are
     * listed, so the player can see the current combat state without opening a menu.
     */
    private static void drawEnabledModules(DrawContext context, MinecraftClient client) {
        List<String> active = new ArrayList<>();
        if (KillAuraModule.enabled) active.add("Kill Aura");
        if (CombatAssistModule.aimAssistEnabled) active.add("Aim Assist");
        if (CombatAssistModule.triggerBotEnabled) active.add("Trigger Bot");
        if (AutoTrapModule.enabled) active.add("Auto Trap");
        if (AutoWebModule.enabled) active.add("Auto Web");
        if (AutoTotemModule.enabled) active.add("Auto Totem");
        if (AutoArmorModule.enabled) active.add("Auto Armor");
        if (TargetStrafeModule.enabled) active.add("Target Strafe");
        if (BacktrackModule.enabled) active.add("Backtrack");

        int screenWidth = client.getWindow().getScaledWidth();
        int screenHeight = client.getWindow().getScaledHeight();
        int lineHeight = 12;
        int panelWidth = 116;
        for (String name : active) {
            panelWidth = Math.max(panelWidth, Math.min(164, client.textRenderer.getWidth(name) + 34));
        }
        panelWidth = Math.min(panelWidth, Math.max(90, screenWidth - 12));
        int rowCount = Math.max(1, active.size());
        int panelHeight = 22 + rowCount * lineHeight;
        int x = Math.min(screenWidth - panelWidth - 6, screenWidth / 2 + 17);
        x = Math.max(4, x);
        int y = Math.max(4, Math.min(screenHeight - panelHeight - 4,
                screenHeight / 2 - panelHeight / 2));

        // Rounded clear-glass overlay beside the crosshair, never in the menu.
        drawGlassPanel(context, x, y, panelWidth, panelHeight, 8);
        String header = "ACTIVE  " + active.size();
        context.drawTextWithShadow(client.textRenderer, Text.literal(header),
                x + 8, y + 5, 0xFFF5F5F5);
        context.fill(x + 7, y + 17, x + panelWidth - 7, y + 18, 0x22FFFFFF);

        if (active.isEmpty()) {
            context.drawTextWithShadow(client.textRenderer,
                    Text.literal(Cart3rClickScreen.tr("No modules active", "Brak aktywnych")),
                    x + 8, y + 23, 0xFFB7A9C9);
            return;
        }

        int lineY = y + 22;
        for (String name : active) {
            context.fill(x + 8, lineY + 3, x + 12, lineY + 7, 0x99FFFFFF);
            String visible = client.textRenderer.trimToWidth(name, Math.max(1, panelWidth - 29));
            context.drawTextWithShadow(client.textRenderer, Text.literal(visible),
                    x + 17, lineY, 0xFFEAEAEA);
            lineY += lineHeight;
        }
    }

    private static void drawPanel(DrawContext context, int x, int y, int width, int height) {
        drawGlassPanel(context, x, y, width, height, 8);
    }

    /** Neutral near-clear glass with rounded corners, a faint outline and a white reflection. */
    private static void drawGlassPanel(DrawContext context, int x, int y, int width, int height, int radius) {
        int r = Math.max(1, Math.min(radius, Math.min(width, height) / 2));
        for (int row = 0; row < height; row++) {
            int inset = 0;
            if (row < r) {
                int dy = r - row;
                inset = r - (int) Math.floor(Math.sqrt(Math.max(0, r * r - dy * dy)));
            } else if (row >= height - r) {
                int dy = row - (height - r - 1);
                inset = r - (int) Math.floor(Math.sqrt(Math.max(0, r * r - dy * dy)));
            }
            int left = x + inset;
            int right = x + width - inset;
            if (right <= left) continue;
            context.fill(left, y + row, right, y + row + 1, 0x12FFFFFF);
            if (row == 0 || row == height - 1 || inset > 0) {
                context.fill(left, y + row, left + 1, y + row + 1, 0x44FFFFFF);
                context.fill(right - 1, y + row, right, y + row + 1, 0x44FFFFFF);
            }
        }
        context.fill(x + r, y, x + width - r, y + 1, 0x55FFFFFF);
        if (height > 2) context.fill(x + r, y + 1, x + width - r, y + 2, 0x18FFFFFF);
    }

    /** Draws equipped armor with animated accents and exact remaining durability percentages. */
    private static void drawArmor(DrawContext context, MinecraftClient client) {
        int slotWidth = 26;
        int slotHeight = 39;
        int gap = 4;
        int panelWidth = slotWidth * 4 + gap * 3 + 12;
        int panelHeight = 48;
        int screenWidth = client.getWindow().getScaledWidth();
        int screenHeight = client.getWindow().getScaledHeight();
        if (screenWidth < panelWidth + 8 || screenHeight < panelHeight + 8) return;
        int panelX = armorX < 0 ? Math.max(4, (screenWidth - panelWidth) / 2) : Math.max(0, Math.min(armorX, screenWidth - panelWidth));
        int panelY = armorY < 0 ? Math.max(4, screenHeight - panelHeight - 34) : Math.max(0, Math.min(armorY, screenHeight - panelHeight));

        long now = System.currentTimeMillis();
        double pulse = (Math.sin(now / 420.0) + 1.0) * 0.5;
        int glowAlpha = 90 + (int) (90 * pulse);

        drawGlassPanel(context, panelX, panelY, panelWidth, panelHeight, 7);

        // Inventory armor order is boots, leggings, chestplate, helmet; display helmet first.
        for (int visualSlot = 0; visualSlot < 4; visualSlot++) {
            int armorIndex = 3 - visualSlot;
            ItemStack stack = client.player.getInventory().getArmorStack(armorIndex);
            int slotX = panelX + 6 + visualSlot * (slotWidth + gap);
            int slotY = panelY + 4;

            context.fill(slotX, slotY, slotX + slotWidth, slotY + slotHeight, 0xB51C1426);
            context.fill(slotX, slotY, slotX + slotWidth, slotY + 1, (glowAlpha << 24) | 0x00A978D8);

            if (!stack.isEmpty()) {
                context.drawItem(stack, slotX + 5, slotY + 2);
                context.drawStackOverlay(client.textRenderer, stack, slotX + 5, slotY + 2);

                if (stack.isDamageable()) {
                    double remaining = Math.max(0.0, Math.min(1.0,
                            1.0 - (double) stack.getDamage() / stack.getMaxDamage()));
                    int percent = (int) Math.round(remaining * 100.0);
                    int barWidth = (int) Math.round(20 * remaining);
                    int color = remaining > 0.5 ? 0xFF9BDB9B : remaining > 0.2 ? 0xFFE6C16D : 0xFFE87591;

                    context.fill(slotX + 3, slotY + 22, slotX + 23, slotY + 24, 0xFF30283A);
                    if (barWidth > 0) {
                        context.fill(slotX + 3, slotY + 22, slotX + 3 + barWidth, slotY + 24, color);
                    }
                    if (remaining <= 0.2) {
                        int warningAlpha = 130 + (int) (125 * pulse);
                        context.fill(slotX, slotY, slotX + 1, slotY + slotHeight,
                                (warningAlpha << 24) | 0x00E87591);
                    }
                    context.drawCenteredTextWithShadow(client.textRenderer, Text.literal(percent + "%"),
                            slotX + slotWidth / 2, slotY + 28, color);
                } else {
                    context.drawCenteredTextWithShadow(client.textRenderer, Text.literal("∞"),
                            slotX + slotWidth / 2, slotY + 28, 0xFFC9A3FF);
                }
            } else {
                context.drawCenteredTextWithShadow(client.textRenderer, Text.literal("—"),
                        slotX + slotWidth / 2, slotY + 12, 0xFF756782);
                context.drawCenteredTextWithShadow(client.textRenderer, Text.literal(Cart3rClickScreen.tr("EMPTY", "PUSTE")),
                        slotX + slotWidth / 2, slotY + 28, 0xFF756782);
            }
        }
    }

    private static void drawKey(DrawContext context, MinecraftClient client, int x, int y,
                                int width, int height, String label, boolean pressed) {
        drawGlassPanel(context, x, y, width, height, 4);
        if (pressed) context.fill(x + 4, y + 2, x + width - 4, y + 3, 0x44FFFFFF);
        context.drawCenteredTextWithShadow(client.textRenderer, Text.literal(label),
                x + width / 2, y + (height - 8) / 2, TEXT);
    }
}
