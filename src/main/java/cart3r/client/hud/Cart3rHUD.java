package cart3r.client.hud;

import cart3r.client.Cart3rClient;
import cart3r.client.gui.Cart3rClickScreen;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.hit.EntityHitResult;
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

    private static final int TEXT = 0xFFFFF9FC;
    private static final int MUTED = 0xFFE7B8CA;
    private static final int ACCENT = 0xFFFF82B2;
    private static final int DEEP = 0xD90C0A10;
    private static final int EDGE = 0xFFFFB8D0;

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
            colors.add(0xFFFFB7D1);
        }

        // Size the card from its actual contents so long coordinates and ping
        // values never spill outside the background on different GUI scales.
        int screenWidth = client.getWindow().getScaledWidth();
        int availableWidth = Math.max(1, screenWidth - 20);
        int desiredWidth = 166;
        for (String line : lines) desiredWidth = Math.max(desiredWidth, client.textRenderer.getWidth(line) + 18);
        int width = Math.min(desiredWidth, availableWidth);
        int height = 54 + lines.size() * 15;
        int x = Math.max(0, Math.min(mainX, screenWidth - width));
        int y = Math.max(0, Math.min(mainY, client.getWindow().getScaledHeight() - height));

        drawPanel(context, x, y, width, height);
        // Render the actual local player's skin head (including its hat layer).
        context.fill(x + 6, y + 4, x + 27, y + 25, 0xFFFFB8D0);
        context.fill(x + 7, y + 5, x + 26, y + 24, 0xFF211722);
        PlayerSkinDrawer.draw(context, client.player.getSkinTextures(), x + 8, y + 6, 17);
        String profileName = client.player.getName().getString();
        String header = "CART3R  /  " + profileName;
        int headerMax = Math.max(1, width - (width >= 250 ? 154 : 42));
        context.drawTextWithShadow(client.textRenderer,
                Text.literal(client.textRenderer.trimToWidth(header, headerMax)),
                x + 32, y + 8, 0xFFFFA9C8);
        if (width >= 250) {
            context.drawTextWithShadow(client.textRenderer,
                    Text.literal("COSMIC GLASS  " + Cart3rClient.VERSION),
                    x + width - 112, y + 8, MUTED);
        }
        context.fill(x + 8, y + 27, x + width - 8, y + 28, EDGE);

        int lineY = y + 34;
        for (int i = 0; i < lines.size(); i++) {
            String visibleLine = client.textRenderer.trimToWidth(lines.get(i), Math.max(1, width - 18));
            context.drawTextWithShadow(client.textRenderer, Text.literal(visibleLine), x + 9, lineY, colors.get(i));
            lineY += 15;
        }

        if (showKeystrokes) {
            int kx = Math.max(0, Math.min(keysX, screenWidth - 64));
            int ky = Math.max(0, Math.min(keysY, client.getWindow().getScaledHeight() - 54));
            context.fill(kx - 3, ky - 3, kx + 63, ky + 53, 0xB90B080F);
            context.fill(kx, ky - 2, kx + 60, ky, 0x66FFB7D2);
            context.fill(kx + 2, ky + 2, kx + 58, ky + 4, 0x20FFFFFF);
            drawKey(context, client, kx + 18, ky, 24, 16, "W", client.options.forwardKey.isPressed());
            drawKey(context, client, kx, ky + 18, 24, 16, "A", client.options.leftKey.isPressed());
            drawKey(context, client, kx + 18, ky + 18, 24, 16, "S", client.options.backKey.isPressed());
            drawKey(context, client, kx + 36, ky + 18, 24, 16, "D", client.options.rightKey.isPressed());
            drawKey(context, client, kx, ky + 36, 34, 14, "SHIFT", client.options.sneakKey.isPressed());
            drawKey(context, client, kx + 36, ky + 36, 24, 14, "JUMP", client.options.jumpKey.isPressed());
        }

        if (showArmor) drawArmor(context, client);
        drawTargetInfo(context, client);
    }

    /** Premium target card follows the entity under the crosshair. */
    private static void drawTargetInfo(DrawContext context, MinecraftClient client) {
        if (!(client.crosshairTarget instanceof EntityHitResult hit)
                || !(hit.getEntity() instanceof LivingEntity target)
                || target.isRemoved() || !target.isAlive()) return;

        int width = 148, height = 48;
        int x = Math.min(client.getWindow().getScaledWidth() - width - 6,
                client.getWindow().getScaledWidth() / 2 + 14);
        int y = Math.min(client.getWindow().getScaledHeight() - height - 8,
                client.getWindow().getScaledHeight() / 2 + 14);
        x = Math.max(4, x); y = Math.max(4, y);
        long now = System.currentTimeMillis();
        double pulse = 0.5 + 0.5 * Math.sin(now / 310.0);
        int glow = 115 + (int)(65 * pulse);

        context.fill(x + 2, y, x + width - 2, y + height, 0xD90C0912);
        context.fill(x + 4, y + 2, x + width - 4, y + 4, 0x3DFFFFFF);
        context.fill(x, y + 3, x + 2, y + height - 3, 0xFFFF9FC2);
        context.fill(x + width - 2, y + 3, x + width, y + height - 3, 0xFFFF9FC2);
        context.fill(x + 3, y, x + width - 3, y + 1, (glow << 24) | 0x00FF8FB8);
        context.fill(x + 3, y + height - 1, x + width - 3, y + height, 0xFFFFC5DA);

        String name = client.textRenderer.trimToWidth(target.getDisplayName().getString(), 102);
        context.drawTextWithShadow(client.textRenderer, Text.literal(name), x + 8, y + 6, 0xFFFFF5FA);
        float maxHealth = Math.max(1.0f, target.getMaxHealth());
        float health = Math.max(0.0f, Math.min(maxHealth, target.getHealth()));
        int barWidth = (int)Math.round(104.0 * health / maxHealth);
        context.fill(x + 8, y + 20, x + 112, y + 24, 0xFF39212E);
        if (barWidth > 0) context.fill(x + 8, y + 20, x + 8 + barWidth, y + 24,
                health / maxHealth > 0.5f ? 0xFFFFA9CA : 0xFFFF6F91);
        String hp = String.format(java.util.Locale.ROOT, "%.1f / %.1f", health, maxHealth);
        context.drawTextWithShadow(client.textRenderer, Text.literal(hp), x + 8, y + 30, 0xFFFFD8E7);
        String distance = String.format(java.util.Locale.ROOT, "%.1fm",
                Math.sqrt(client.player.squaredDistanceTo(target)));
        context.drawTextWithShadow(client.textRenderer, Text.literal(distance), x + 116, y + 30, 0xFFE9B7CB);
    }

    /**
     * Cosmic Glass surface: layered translucent body, cool white specular
     * reflection and a slow moving rose highlight. Time-based animation keeps
     * the sweep smooth at different frame rates without per-frame allocations.
     */
    private static void drawPanel(DrawContext context, int x, int y, int width, int height) {
        context.fill(x + 3, y, x + width - 3, y + height, 0xC90D0A12);
        context.fill(x + 5, y + 2, x + width - 5, y + 5, 0x36FFFFFF);
        context.fill(x + 5, y + 5, x + width - 5, y + 6, 0x20FFB7D2);
        context.fill(x + 1, y + 2, x + 3, y + height - 2, DEEP);
        context.fill(x + width - 3, y + 2, x + width - 1, y + height - 2, DEEP);
        context.fill(x + 3, y, x + width - 3, y + 1, ACCENT);
        context.fill(x + 3, y + height - 1, x + width - 3, y + height, EDGE);
        context.fill(x, y + 4, x + 1, y + height - 4, EDGE);
        context.fill(x + width - 1, y + 4, x + width, y + height - 4, EDGE);
        context.fill(x + 5, y + height - 3, x + width - 5, y + height - 2, 0x24FFFFFF);
        if (width > 28) {
            double phase = (System.currentTimeMillis() % 3600L) / 3600.0;
            int sweepX = x + 6 + (int) Math.round(phase * (width - 18));
            context.fill(sweepX, y + 2, Math.min(x + width - 6, sweepX + 2), y + height - 2, 0x18FFFFFF);
            context.fill(sweepX + 2, y + 2, Math.min(x + width - 6, sweepX + 5), y + height - 2, 0x0CFFB7D2);
        }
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

        context.fill(panelX + 3, panelY, panelX + panelWidth - 3, panelY + panelHeight, 0xC90D0A12);
        context.fill(panelX + 6, panelY + 2, panelX + panelWidth - 6, panelY + 5, 0x2EFFFFFF);
        context.fill(panelX + 6, panelY + 5, panelX + panelWidth - 6, panelY + 6, 0x24FFB7D2);
        context.fill(panelX, panelY + 3, panelX + 3, panelY + panelHeight - 3, 0xE9090810);
        context.fill(panelX + panelWidth - 3, panelY + 3, panelX + panelWidth, panelY + panelHeight - 3, 0xE9090810);
        context.fill(panelX + 3, panelY, panelX + panelWidth - 3, panelY + 1, 0xFFFF82B2);
        context.fill(panelX + 3, panelY + panelHeight - 1, panelX + panelWidth - 3, panelY + panelHeight, EDGE);

        // Inventory armor order is boots, leggings, chestplate, helmet; display helmet first.
        for (int visualSlot = 0; visualSlot < 4; visualSlot++) {
            int armorIndex = 3 - visualSlot;
            ItemStack stack = client.player.getInventory().getArmorStack(armorIndex);
            int slotX = panelX + 6 + visualSlot * (slotWidth + gap);
            int slotY = panelY + 4;

            context.fill(slotX, slotY, slotX + slotWidth, slotY + slotHeight, 0xC51A111A);
            context.fill(slotX, slotY, slotX + slotWidth, slotY + 1, (glowAlpha << 24) | 0x00FFB7D2);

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
                            slotX + slotWidth / 2, slotY + 28, 0xFFFFA9C8);
                }
            } else {
                context.drawCenteredTextWithShadow(client.textRenderer, Text.literal("—"),
                        slotX + slotWidth / 2, slotY + 12, 0xFFB58D9F);
                context.drawCenteredTextWithShadow(client.textRenderer, Text.literal(Cart3rClickScreen.tr("EMPTY", "PUSTE")),
                        slotX + slotWidth / 2, slotY + 28, 0xFF756782);
            }
        }
    }

    private static void drawKey(DrawContext context, MinecraftClient client, int x, int y,
                                int width, int height, String label, boolean pressed) {
        context.fill(x, y, x + width, y + height, pressed ? 0xD96B3D5A : 0xA90B0912);
        context.fill(x + 1, y + 1, x + width - 1, y + 3, pressed ? 0x66FFD6E5 : 0x25FFFFFF);
        context.fill(x, y, x + width, y + 1, pressed ? 0xFFFFC2D9 : EDGE);
        context.fill(x, y + height - 1, x + width, y + height, 0x66C8799A);
        context.drawCenteredTextWithShadow(client.textRenderer, Text.literal(label),
                x + width / 2, y + (height - 8) / 2, TEXT);
    }
}
