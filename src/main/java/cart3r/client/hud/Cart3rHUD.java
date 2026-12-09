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
    public static int mainScale = 100, keysScale = 100, armorScale = 100;

    public static void nextMainScale() { mainScale = mainScale >= 150 ? 75 : mainScale + 5; }
    public static void nextKeysScale() { keysScale = keysScale >= 150 ? 75 : keysScale + 5; }
    public static void nextArmorScale() { armorScale = armorScale >= 150 ? 75 : armorScale + 5; }

    private static final int TEXT = 0xFFFF72B6;
    private static final int MUTED = 0xFFFFA8CE;
    private static final int PURPLE = 0xFFFF8FC4;
    private static final int DEEP = 0x66FFFFFF;
    private static final int EDGE = 0xCCFFFFFF;

    private Cart3rHUD() {}\n\n    private static Text hudText(String value) {\n        return Text.literal(value).styled(style -> style.withBold(true).withItalic(true).withColor(0xFFFF72B6));\n    }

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
        colors.add(fps >= 120 ? 0xFFFF72B6 : fps >= 60 ? TEXT : 0xFFFF72B6);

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
            colors.add(latency < 0 ? MUTED : latency < 80 ? 0xFFFF72B6 : latency < 160 ? 0xFFFFD58F : 0xFFFF72B6);
        }

        if (showCPS) {
            lines.add(Cart3rClickScreen.tr("CPS  L ", "CPS  L ") + CPSCounter.getLeftCps() + Cart3rClickScreen.tr("  /  R ", "  /  P ") + CPSCounter.getRightCps());
            colors.add(0xFFFF72B6);
        }

        // Size the card from its actual contents so long coordinates and ping
        // values never spill outside the background on different GUI scales.
        int screenWidth = client.getWindow().getScaledWidth();
        int availableWidth = Math.max(1, screenWidth - 20);
        int desiredWidth = 166;
        for (String line : lines) desiredWidth = Math.max(desiredWidth, client.textRenderer.getWidth(line) + 18);
        int width = Math.min(desiredWidth, availableWidth);
        int height = 48 + lines.size() * 14;
        float mainScaleFactor = mainScale / 100.0f;
        int scaledWidth = Math.round(width * mainScaleFactor);
        int scaledHeight = Math.round(height * mainScaleFactor);
        int x = Math.max(0, Math.min(mainX, screenWidth - scaledWidth));
        int y = Math.max(0, Math.min(mainY, client.getWindow().getScaledHeight() - scaledHeight));

        context.getMatrices().push();
        context.getMatrices().translate(x, y, 0.0f);
        context.getMatrices().scale(mainScaleFactor, mainScaleFactor, 1.0f);
        context.getMatrices().translate(-x, -y, 0.0f);
        drawPanel(context, x, y, width, height);
        context.drawTextWithShadow(client.textRenderer, hudText("CART3R"), x + 9, y + 7, 0xFFFF72B6);
        if (width >= 190) {
            context.drawTextWithShadow(client.textRenderer, hudText("COSMIC GLASS  /  " + Cart3rClient.VERSION), x + 73, y + 7, MUTED);
        }
        context.fill(x + 8, y + 20, x + width - 8, y + 21, EDGE);

        int lineY = y + 27;
        for (int i = 0; i < lines.size(); i++) {
            String visibleLine = client.textRenderer.trimToWidth(lines.get(i), Math.max(1, width - 18));
            context.drawTextWithShadow(client.textRenderer, hudText(visibleLine), x + 9, lineY, colors.get(i));
            lineY += 14;
        }
        context.getMatrices().pop();

        if (showKeystrokes) {
            float keysScaleFactor = keysScale / 100.0f;
            int kx = Math.max(0, Math.min(keysX, screenWidth - Math.round(64 * keysScaleFactor)));
            int ky = Math.max(0, Math.min(keysY, client.getWindow().getScaledHeight() - Math.round(54 * keysScaleFactor)));
            context.getMatrices().push();
            context.getMatrices().translate(kx, ky, 0.0f);
            context.getMatrices().scale(keysScaleFactor, keysScaleFactor, 1.0f);
            context.getMatrices().translate(-kx, -ky, 0.0f);
            context.fill(kx - 3, ky - 3, kx + 63, ky + 53, 0x99FFFFFF);
            context.fill(kx, ky - 2, kx + 60, ky, 0x66D9B7FF);
            context.fill(kx + 2, ky + 2, kx + 58, ky + 4, 0x20FFFFFF);
            drawKey(context, client, kx + 18, ky, 24, 16, "W", client.options.forwardKey.isPressed());
            drawKey(context, client, kx, ky + 18, 24, 16, "A", client.options.leftKey.isPressed());
            drawKey(context, client, kx + 18, ky + 18, 24, 16, "S", client.options.backKey.isPressed());
            drawKey(context, client, kx + 36, ky + 18, 24, 16, "D", client.options.rightKey.isPressed());
            drawKey(context, client, kx, ky + 36, 34, 14, "SHIFT", client.options.sneakKey.isPressed());
            drawKey(context, client, kx + 36, ky + 36, 24, 14, "JUMP", client.options.jumpKey.isPressed());
            context.getMatrices().pop();
        }

        if (showArmor) drawArmor(context, client);
    }

    private static void drawPanel(DrawContext context, int x, int y, int width, int height) {
        context.fill(x + 3, y, x + width - 3, y + height, 0xB8FFFFFF);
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
        float armorScaleFactor = armorScale / 100.0f;
        int scaledPanelWidth = Math.round(panelWidth * armorScaleFactor);
        int scaledPanelHeight = Math.round(panelHeight * armorScaleFactor);
        int panelX = armorX < 0 ? Math.max(4, (screenWidth - scaledPanelWidth) / 2) : Math.max(0, Math.min(armorX, screenWidth - scaledPanelWidth));
        int panelY = armorY < 0 ? Math.max(4, screenHeight - scaledPanelHeight - 34) : Math.max(0, Math.min(armorY, screenHeight - scaledPanelHeight));
        context.getMatrices().push();
        context.getMatrices().translate(panelX, panelY, 0.0f);
        context.getMatrices().scale(armorScaleFactor, armorScaleFactor, 1.0f);
        context.getMatrices().translate(-panelX, -panelY, 0.0f);

        long now = System.currentTimeMillis();
        double pulse = (Math.sin(now / 420.0) + 1.0) * 0.5;
        int glowAlpha = 90 + (int) (90 * pulse);

        context.fill(panelX + 3, panelY, panelX + panelWidth - 3, panelY + panelHeight, 0x99FFFFFF);
        context.fill(panelX + 6, panelY + 2, panelX + panelWidth - 6, panelY + 5, 0x2EFFFFFF);
        context.fill(panelX + 6, panelY + 5, panelX + panelWidth - 6, panelY + 6, 0x247F6AB0);
        context.fill(panelX, panelY + 3, panelX + 3, panelY + panelHeight - 3, 0x99FFFFFF);
        context.fill(panelX + panelWidth - 3, panelY + 3, panelX + panelWidth, panelY + panelHeight - 3, 0x99FFFFFF);
        context.fill(panelX + 3, panelY, panelX + panelWidth - 3, panelY + 1, 0x99FFFFFF);
        context.fill(panelX + 3, panelY + panelHeight - 1, panelX + panelWidth - 3, panelY + panelHeight, EDGE);

        // Inventory armor order is boots, leggings, chestplate, helmet; display helmet first.
        for (int visualSlot = 0; visualSlot < 4; visualSlot++) {
            int armorIndex = 3 - visualSlot;
            ItemStack stack = client.player.getInventory().getArmorStack(armorIndex);
            int slotX = panelX + 6 + visualSlot * (slotWidth + gap);
            int slotY = panelY + 4;

            context.fill(slotX, slotY, slotX + slotWidth, slotY + slotHeight, 0xA8FFFFFF);
            context.fill(slotX, slotY, slotX + slotWidth, slotY + 1, (glowAlpha << 24) | 0x00A978D8);

            if (!stack.isEmpty()) {
                context.drawItem(stack, slotX + 5, slotY + 2);
                context.drawStackOverlay(client.textRenderer, stack, slotX + 5, slotY + 2);

                if (stack.isDamageable()) {
                    double remaining = Math.max(0.0, Math.min(1.0,
                            1.0 - (double) stack.getDamage() / stack.getMaxDamage()));
                    int percent = (int) Math.round(remaining * 100.0);
                    int barWidth = (int) Math.round(20 * remaining);
                    int color = remaining > 0.5 ? 0xFFFFA8CE : remaining > 0.2 ? 0xFFFF8FC4 : 0xFFFF4F9B;

                    context.fill(slotX + 3, slotY + 22, slotX + 23, slotY + 24, 0x66FFFFFF);
                    if (barWidth > 0) {
                        context.fill(slotX + 3, slotY + 22, slotX + 3 + barWidth, slotY + 24, color);
                    }
                    if (remaining <= 0.2) {
                        int warningAlpha = 130 + (int) (125 * pulse);
                        context.fill(slotX, slotY, slotX + 1, slotY + slotHeight,
                                (warningAlpha << 24) | 0x00E87591);
                    }
                    context.drawCenteredTextWithShadow(client.textRenderer, hudText(percent + "%"),
                            slotX + slotWidth / 2, slotY + 28, color);
                } else {
                    context.drawCenteredTextWithShadow(client.textRenderer, hudText("∞"),
                            slotX + slotWidth / 2, slotY + 28, 0xFFFF72B6);
                }
            } else {
                context.drawCenteredTextWithShadow(client.textRenderer, hudText("—"),
                        slotX + slotWidth / 2, slotY + 12, 0xFF756782);
                context.drawCenteredTextWithShadow(client.textRenderer, hudText(Cart3rClickScreen.tr("EMPTY", "PUSTE")),
                        slotX + slotWidth / 2, slotY + 28, 0xFF756782);
            }
        }
        context.getMatrices().pop();
    }

    private static void drawKey(DrawContext context, MinecraftClient client, int x, int y,
                                int width, int height, String label, boolean pressed) {
        context.fill(x, y, x + width, y + height, pressed ? 0xC95A347B : 0xA6FFFFFF);
        context.fill(x + 1, y + 1, x + width - 1, y + 3, pressed ? 0x55F0D8FF : 0x25FFFFFF);
        context.fill(x, y, x + width, y + 1, pressed ? 0xFFFFA8CE : EDGE);
        context.fill(x, y + height - 1, x + width, y + height, 0x557E62A7);
        context.drawCenteredTextWithShadow(client.textRenderer, hudText(label),
                x + width / 2, y + (height - 8) / 2, TEXT);
    }
}
