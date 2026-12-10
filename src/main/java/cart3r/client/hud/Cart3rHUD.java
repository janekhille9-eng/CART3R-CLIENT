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

    private static final int TEXT = 0xFFF4F0FF;
    private static final int MUTED = 0xFFB7A9C9;
    private static final int PURPLE = 0xFF8D55C7;
    private static final int DEEP = 0xE9090810;
    private static final int EDGE = 0xFF39234F;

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

        drawPanel(context, x, y, width, height);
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
            context.fill(kx - 3, ky - 3, kx + 63, ky + 53, 0x990B0814);
            context.fill(kx, ky - 2, kx + 60, ky, 0x66D9B7FF);
            context.fill(kx + 2, ky + 2, kx + 58, ky + 4, 0x20FFFFFF);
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

        // Soft rounded silhouette built from layered rectangles (no external textures/shaders).
        context.fill(x + 8, y, x + cardWidth - 8, y + cardHeight, 0xB90A0812);
        context.fill(x + 3, y + 4, x + cardWidth - 3, y + cardHeight - 4, 0xB90A0812);
        context.fill(x + 10, y + 2, x + cardWidth - 10, y + 4, 0x45FFFFFF);
        context.fill(x + 12, y + 5, x + cardWidth - 12, y + 6, 0x20FFFFFF);
        context.fill(x + 12, y + cardHeight - 2, x + cardWidth - 12, y + cardHeight - 1, 0x66F28AB8);

        int discX = x + 13;
        int discY = y + 10;
        context.fill(discX + 1, discY, discX + 19, discY + 18, 0xFF211421);
        context.fill(discX + 3, discY + 2, discX + 17, discY + 16, 0xFFB94D82);
        context.fill(discX + 7, discY + 6, discX + 13, discY + 12, 0xFFFFD8E8);
        context.fill(discX + 9, discY + 8, discX + 11, discY + 10, 0xFF7C315A);

        int textX = x + 42;
        int textWidth = Math.max(40, cardWidth - 92);
        String safeTitle = client.textRenderer.trimToWidth(title, textWidth);
        String safeSubtitle = client.textRenderer.trimToWidth(subtitle, textWidth);
        context.drawTextWithShadow(client.textRenderer, Text.literal(safeTitle), textX, y + 10, 0xFFFFC5DF);
        context.drawTextWithShadow(client.textRenderer, Text.literal(safeSubtitle), textX, y + 25, 0xFFE7D6E1);

        String playback = connected && SpotifyManager.isPlaying() ? "Ⅱ" : "▶";
        context.drawCenteredTextWithShadow(client.textRenderer, Text.literal(playback),
                x + cardWidth - 25, y + 17, 0xFFFFA9CC);
        context.drawTextWithShadow(client.textRenderer, Text.literal("SPOTIFY"),
                x + cardWidth - 65, y + 5, 0xFFBDA7B8);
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

        // Translucent dark glass with a subtle pink edge and top reflection.
        context.fill(x + 4, y, x + panelWidth - 4, y + panelHeight, 0xB90C0913);
        context.fill(x + 2, y + 3, x + panelWidth - 2, y + panelHeight - 3, 0xB90C0913);
        context.fill(x + 8, y + 2, x + panelWidth - 8, y + 4, 0x55FFFFFF);
        context.fill(x + 7, y, x + panelWidth - 7, y + 1, 0xCCF28FBE);
        context.fill(x + 7, y + panelHeight - 1, x + panelWidth - 7, y + panelHeight, 0x99D66B9D);

        String header = "ACTIVE  " + active.size();
        context.drawTextWithShadow(client.textRenderer, Text.literal(header),
                x + 8, y + 5, 0xFFFFAFCF);
        context.fill(x + 7, y + 17, x + panelWidth - 7, y + 18, 0x44FFFFFF);

        if (active.isEmpty()) {
            context.drawTextWithShadow(client.textRenderer,
                    Text.literal(Cart3rClickScreen.tr("No modules active", "Brak aktywnych")),
                    x + 8, y + 23, 0xFFB7A9C9);
            return;
        }

        int lineY = y + 22;
        for (String name : active) {
            context.fill(x + 8, lineY + 3, x + 12, lineY + 7, 0xFFFF8FBE);
            String visible = client.textRenderer.trimToWidth(name, Math.max(1, panelWidth - 29));
            context.drawTextWithShadow(client.textRenderer, Text.literal(visible),
                    x + 17, lineY, 0xFFFFD3E5);
            lineY += lineHeight;
        }
    }

    private static void drawPanel(DrawContext context, int x, int y, int width, int height) {
        context.fill(x + 3, y, x + width - 3, y + height, 0xB90D0A16);
        context.fill(x + 5, y + 2, x + width - 5, y + 5, 0x247F6AB0);
        context.fill(x + 5, y + 5, x + width - 5, y + 6, 0x16FFFFFF);
        context.fill(x + 1, y + 2, x + 3, y + height - 2, DEEP);
        context.fill(x + width - 3, y + 2, x + width - 1, y + height - 2, DEEP);
        context.fill(x + 3, y, x + width - 3, y + 1, PURPLE);
        context.fill(x + 3, y + height - 1, x + width - 3, y + height, EDGE);
        context.fill(x, y + 4, x + 1, y + height - 4, EDGE);
        context.fill(x + width - 1, y + 4, x + width, y + height - 4, EDGE);
        context.fill(x + 5, y + height - 3, x + width - 5, y + height - 2, 0x22FFFFFF);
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

        context.fill(panelX + 3, panelY, panelX + panelWidth - 3, panelY + panelHeight, 0xB90D0A16);
        context.fill(panelX + 6, panelY + 2, panelX + panelWidth - 6, panelY + 5, 0x2EFFFFFF);
        context.fill(panelX + 6, panelY + 5, panelX + panelWidth - 6, panelY + 6, 0x247F6AB0);
        context.fill(panelX, panelY + 3, panelX + 3, panelY + panelHeight - 3, 0xE9090810);
        context.fill(panelX + panelWidth - 3, panelY + 3, panelX + panelWidth, panelY + panelHeight - 3, 0xE9090810);
        context.fill(panelX + 3, panelY, panelX + panelWidth - 3, panelY + 1, 0xFF8D55C7);
        context.fill(panelX + 3, panelY + panelHeight - 1, panelX + panelWidth - 3, panelY + panelHeight, EDGE);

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
        context.fill(x, y, x + width, y + height, pressed ? 0xC95A347B : 0xA90B0912);
        context.fill(x + 1, y + 1, x + width - 1, y + 3, pressed ? 0x55F0D8FF : 0x25FFFFFF);
        context.fill(x, y, x + width, y + 1, pressed ? 0xFFD8B5FF : EDGE);
        context.fill(x, y + height - 1, x + width, y + height, 0x557E62A7);
        context.drawCenteredTextWithShadow(client.textRenderer, Text.literal(label),
                x + width / 2, y + (height - 8) / 2, TEXT);
    }
}
