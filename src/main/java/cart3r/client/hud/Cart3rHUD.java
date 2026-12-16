package cart3r.client.hud;

import cart3r.client.Cart3rClient;
import cart3r.client.gui.Cart3rClickScreen;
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
    public static int mainX = 10, mainY = 10;
    public static int keysX = 190, keysY = 10;
    public static int armorX = -1, armorY = -1;

    private static final int TEXT = 0xFFF5F5F5;
    private static final int MUTED = 0xFFBFC3C8;
    private static final int PURPLE = 0x44FFFFFF;
    private static final int DEEP = 0x66101010;
    private static final int EDGE = 0x66FFFFFF;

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
            colors.add(0xFFE5E5E5);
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
        context.drawTextWithShadow(client.textRenderer, Text.literal("CART3R"), x + 9, y + 7, 0xFFF0F0F0);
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
            drawGlassPanel(context, kx - 3, ky - 3, 66, 56);
            drawKey(context, client, kx + 18, ky, 24, 16, "W", client.options.forwardKey.isPressed());
            drawKey(context, client, kx, ky + 18, 24, 16, "A", client.options.leftKey.isPressed());
            drawKey(context, client, kx + 18, ky + 18, 24, 16, "S", client.options.backKey.isPressed());
            drawKey(context, client, kx + 36, ky + 18, 24, 16, "D", client.options.rightKey.isPressed());
            drawKey(context, client, kx, ky + 36, 34, 14, "SHIFT", client.options.sneakKey.isPressed());
            drawKey(context, client, kx + 36, ky + 36, 24, 14, "JUMP", client.options.jumpKey.isPressed());
        }

        if (showArmor) drawArmor(context, client);
    }

    /** Neutral clear-glass surface used only by in-game HUD widgets. */
    private static void drawGlassPanel(DrawContext context, int x, int y, int width, int height) {
        context.fill(x, y, x + width, y + height, 0x54101010);
        context.fill(x + 1, y + 1, x + width - 1, y + 2, 0x55FFFFFF);
        context.fill(x + 1, y + 2, x + 2, y + height - 2, 0x44FFFFFF);
        context.fill(x + width - 2, y + 2, x + width - 1, y + height - 2, 0x22FFFFFF);
        context.fill(x + 2, y + height - 2, x + width - 2, y + height - 1, 0x33FFFFFF);
        context.fill(x + 3, y + 3, x + width - 3, y + 4, 0x18FFFFFF);
    }

    private static void drawPanel(DrawContext context, int x, int y, int width, int height) {
        drawGlassPanel(context, x, y, width, height);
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

        drawGlassPanel(context, panelX, panelY, panelWidth, panelHeight);

        // Inventory armor order is boots, leggings, chestplate, helmet; display helmet first.
        for (int visualSlot = 0; visualSlot < 4; visualSlot++) {
            int armorIndex = 3 - visualSlot;
            ItemStack stack = client.player.getInventory().getArmorStack(armorIndex);
            int slotX = panelX + 6 + visualSlot * (slotWidth + gap);
            int slotY = panelY + 4;

            context.fill(slotX, slotY, slotX + slotWidth, slotY + slotHeight, 0x40101010);
            context.fill(slotX + 1, slotY + 1, slotX + slotWidth - 1, slotY + 2, 0x44FFFFFF);
            context.fill(slotX, slotY, slotX + slotWidth, slotY + 1, 0x33FFFFFF);
            context.fill(slotX, slotY + slotHeight - 1, slotX + slotWidth, slotY + slotHeight, 0x22FFFFFF);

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
                        slotX + slotWidth / 2, slotY + 12, 0xFF92979D);
                context.drawCenteredTextWithShadow(client.textRenderer, Text.literal(Cart3rClickScreen.tr("EMPTY", "PUSTE")),
                        slotX + slotWidth / 2, slotY + 28, 0xFF756782);
            }
        }
    }

    private static void drawKey(DrawContext context, MinecraftClient client, int x, int y,
                                int width, int height, String label, boolean pressed) {
        context.fill(x, y, x + width, y + height, pressed ? 0x88777777 : 0x50101010);
        context.fill(x + 1, y + 1, x + width - 1, y + 3, 0x33FFFFFF);
        context.fill(x, y, x + width, y + 1, pressed ? 0x99FFFFFF : EDGE);
        context.fill(x, y + height - 1, x + width, y + height, 0x33FFFFFF);
        context.drawCenteredTextWithShadow(client.textRenderer, Text.literal(label),
                x + width / 2, y + (height - 8) / 2, TEXT);
    }
}
