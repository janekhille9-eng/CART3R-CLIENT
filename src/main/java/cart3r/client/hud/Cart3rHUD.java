package cart3r.client.hud;

import cart3r.client.Cart3rClient;
import cart3r.client.combat.KillAuraModule;
import cart3r.client.combat.SpinModule;
import cart3r.client.combat.NoSlowdownModule;
import cart3r.client.combat.AutoTrapModule;
import cart3r.client.combat.AutoWebModule;
import cart3r.client.combat.AutoTotemModule;
import cart3r.client.combat.CombatAssistModule;
import cart3r.client.visuals.FakeLagSimulator;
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
    public static boolean showKeybinds = true;
    public static boolean showPotions = true;
    public static boolean showActiveModules = true;
    public static int activeModulesX = -1, activeModulesY = 92;
    public static int mainX = 10, mainY = 10;
    public static int keysX = 190, keysY = 10;
    public static int armorX = -1, armorY = -1;
    public static int keybindsX = 10, keybindsY = 180;
    public static int potionsX = -1, potionsY = 10;

    private static final int TEXT = 0xFFF4F0FF;
    private static final int MUTED = 0xFFB7A9C9;
    private static final int PURPLE = 0xFFFF72B6;
    private static final int DEEP = 0xE9090810;
    private static final int EDGE = 0xFF5A2442;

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
            colors.add(0xFFFFA9D0);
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
        context.drawTextWithShadow(client.textRenderer, Text.literal("CART3R"), x + 9, y + 7, 0xFFFFB8D8);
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
        if (showKeybinds) drawKeybinds(context, client);
        if (showPotions) drawPotions(context, client);
        if (showActiveModules) drawActiveModules(context, client);
    }

    /** Compact left-side list of configured CART3R combat binds. */
    private static void drawKeybinds(DrawContext context, MinecraftClient client) {
        String[] names = {"KILLAURA", "AIM ASSIST", "TRIGGER BOT", "AUTO TRAP", "AUTO WEB", "AUTO TOTEM"};
        int count = 0;
        for (int i = 0; i < names.length; i++) {
            var key = Cart3rClient.getCombatModuleKey(i);
            if (key != null) count++;
        }
        int width = 112;
        int height = 22 + count * 13;
        int x = Math.max(2, Math.min(keybindsX, client.getWindow().getScaledWidth() - width - 2));
        int y = Math.max(2, Math.min(keybindsY, client.getWindow().getScaledHeight() - height - 2));
        drawPanel(context, x, y, width, height);
        context.drawTextWithShadow(client.textRenderer, Text.literal("KEYBINDS"), x + 7, y + 5, 0xFFFF72B6);
        int rowY = y + 19;
        for (int i = 0; i < names.length; i++) {
            var key = Cart3rClient.getCombatModuleKey(i);
            if (key == null) continue;
            String value = key.getBoundKeyLocalizedText().getString();
            context.drawTextWithShadow(client.textRenderer, Text.literal(names[i]), x + 7, rowY, MUTED);
            int keyWidth = client.textRenderer.getWidth(value);
            context.drawTextWithShadow(client.textRenderer, Text.literal(value), x + width - keyWidth - 7,
                    rowY, 0xFFFFB8D8);
            rowY += 13;
        }
    }

    /** Active potion effects, anchored to the right edge by default. */
    private static void drawPotions(DrawContext context, MinecraftClient client) {
        var effects = client.player.getStatusEffects();
        if (effects.isEmpty()) return;
        int width = 142;
        int rowHeight = 17;
        int height = 18 + effects.size() * rowHeight;
        int screenWidth = client.getWindow().getScaledWidth();
        int screenHeight = client.getWindow().getScaledHeight();
        int x = potionsX < 0 ? Math.max(2, screenWidth - width - 10)
                : Math.max(2, Math.min(potionsX, screenWidth - width - 2));
        int y = Math.max(2, Math.min(potionsY, screenHeight - height - 2));
        drawPanel(context, x, y, width, height);
        context.drawTextWithShadow(client.textRenderer, Text.literal("POTIONS"), x + 7, y + 5, 0xFFFF72B6);
        int rowY = y + 19;
        for (var effect : effects) {
            String name = effect.getEffectType().value().getName().getString();
            String amplifier = effect.getAmplifier() > 0 ? " " + toRoman(effect.getAmplifier() + 1) : "";
            int seconds = Math.max(0, effect.getDuration() / 20);
            String time = String.format(java.util.Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
            int color = effect.getEffectType().value().getColor();
            context.fill(x + 7, rowY + 2, x + 11, rowY + 11, 0xFF000000 | color);
            context.drawTextWithShadow(client.textRenderer,
                    Text.literal(client.textRenderer.trimToWidth(name + amplifier, 82)), x + 15, rowY, TEXT);
            int tw = client.textRenderer.getWidth(time);
            context.drawTextWithShadow(client.textRenderer, Text.literal(time), x + width - tw - 7,
                    rowY, MUTED);
            rowY += rowHeight;
        }
    }

    /** Live list of enabled CART3R modules; empty modules are omitted. */
    private static void drawActiveModules(DrawContext context, MinecraftClient client) {
        List<String> active = new ArrayList<>();
        if (KillAuraModule.enabled) active.add("KILL AURA");
        if (CombatAssistModule.aimAssistEnabled) active.add("AIM ASSIST");
        if (CombatAssistModule.triggerBotEnabled) active.add("TRIGGER BOT");
        if (AutoTrapModule.enabled) active.add("AUTO TRAP");
        if (AutoWebModule.enabled) active.add("AUTO WEB");
        if (AutoTotemModule.enabled) active.add("AUTO TOTEM");
        if (SpinModule.enabled) active.add("SPIN");
        if (NoSlowdownModule.enabled) active.add("NO SLOWDOWN");
        if (FakeLagSimulator.enabled) active.add("FAKE LAG SIM");
        if (active.isEmpty()) return;

        int width = 126;
        for (String name : active) width = Math.max(width, client.textRenderer.getWidth(name) + 22);
        int height = 20 + active.size() * 13;
        int sw = client.getWindow().getScaledWidth();
        int sh = client.getWindow().getScaledHeight();
        int x = activeModulesX < 0 ? Math.max(2, sw - width - 10)
                : Math.max(2, Math.min(activeModulesX, sw - width - 2));
        int y = Math.max(2, Math.min(activeModulesY, sh - height - 2));
        drawPanel(context, x, y, width, height);
        context.drawTextWithShadow(client.textRenderer, Text.literal("ACTIVE MODULES"), x + 7, y + 5, 0xFFFF72B6);
        int rowY = y + 18;
        for (String name : active) {
            context.fill(x + 7, rowY + 3, x + 10, rowY + 10, 0xFFFF72B6);
            context.drawTextWithShadow(client.textRenderer, Text.literal(name), x + 15, rowY, TEXT);
            rowY += 13;
        }
    }

    private static String toRoman(int level) {
        return switch (level) { case 1 -> "I"; case 2 -> "II"; case 3 -> "III"; case 4 -> "IV";
            case 5 -> "V"; case 6 -> "VI"; case 7 -> "VII"; case 8 -> "VIII"; case 9 -> "IX";
            case 10 -> "X"; default -> Integer.toString(level); };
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
        context.fill(panelX + 3, panelY, panelX + panelWidth - 3, panelY + 1, 0xFFFF72B6);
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
                            slotX + slotWidth / 2, slotY + 28, 0xFFFFB8D8);
                }
            } else {
                context.drawCenteredTextWithShadow(client.textRenderer, Text.literal("—"),
                        slotX + slotWidth / 2, slotY + 12, 0xFFB65A88);
                context.drawCenteredTextWithShadow(client.textRenderer, Text.literal(Cart3rClickScreen.tr("EMPTY", "PUSTE")),
                        slotX + slotWidth / 2, slotY + 28, 0xFFB65A88);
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
