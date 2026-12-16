package cart3r.client.hud;

import cart3r.client.combat.AutoTotemModule;
import cart3r.client.combat.AutoTrapModule;
import cart3r.client.combat.AutoWebModule;
import cart3r.client.combat.CombatAssistModule;
import cart3r.client.combat.KillAuraModule;
import cart3r.client.gui.GlassUi;
import cart3r.client.spotify.SpotifyManager;
import cart3r.client.visuals.AutoSpinModule;
import cart3r.client.visuals.FakeLagSimulator;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Liquid-glass HUD: status bar, coordinates, music card, Keybinds list with key chips,
 * Potions list with timer rings, enable/disable toasts, BPS graph and custom status bars.
 * Purely cosmetic: it only reads game and module state.
 */
public final class GlassHud {
    public static boolean enabled = true;
    public static boolean showMusic = true;
    public static boolean showStats = true;
    public static boolean showKeybinds = true;
    public static boolean showBars = true;
    public static boolean showPotions = true;
    public static boolean showToasts = true;

    private static final int TEXT = GlassUi.TEXT;
    private static final int MUTED = GlassUi.MUTED;
    private static final int DIM = GlassUi.DIM;
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");

    private static final String[] MODULE_NAMES = {
            "KillAura", "AimAssist", "TriggerBot", "AutoTotem", "AutoTrap", "AutoWeb", "FakeLag", "AutoSpin"};
    private static final String[] MODULE_KEYS = {
            "key.cart3r.kill_aura", "key.cart3r.aim_assist", "key.cart3r.trigger_bot",
            "key.cart3r.auto_totem", "key.cart3r.auto_trap", "key.cart3r.auto_web",
            "key.cart3r.fake_lag_sim", "key.cart3r.auto_spin"};

    private record Toast(String text, long born) {}

    private static final List<Toast> TOASTS = new ArrayList<>();
    private static final Map<RegistryEntry<StatusEffect>, Integer> MAX_DURATION = new HashMap<>();
    private static final float[] SPEED_HISTORY = new float[40];
    private static boolean[] lastStates;
    private static float smoothSpeed;
    private static long lastSample;

    private GlassHud() {}

    public static void register() {
        HudRenderCallback.EVENT.register(GlassHud::render);
    }

    /** True when the custom bars are drawn, so the mixin can hide the vanilla ones. */
    public static boolean replacesStatusBars() {
        MinecraftClient mc = MinecraftClient.getInstance();
        return enabled && showBars && Cart3rHUD.enabled
                && mc.player != null && !mc.options.hudHidden
                && mc.interactionManager != null
                && mc.interactionManager.getCurrentGameMode().isSurvivalLike();
    }

    private static void render(DrawContext context, RenderTickCounter tickCounter) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!enabled || !Cart3rHUD.enabled || mc.player == null || mc.world == null
                || mc.options.hudHidden) return;

        int sw = mc.getWindow().getScaledWidth();
        int sh = mc.getWindow().getScaledHeight();
        long now = System.currentTimeMillis();

        updateSpeed(mc.player, now);
        updateToasts(moduleStates(), now);

        drawTopBar(context, mc, sw);
        drawCoords(context, mc, sw);
        if (showMusic) drawMusic(context, mc, sw);
        if (showStats) drawBps(context, mc, sw, sh);
        if (showKeybinds) drawKeybinds(context, mc, sh);
        if (showPotions) drawPotions(context, mc, sw);
        if (showToasts) drawToasts(context, mc, sw, sh, now);
        if (replacesStatusBars()) drawBars(context, mc, sw, sh);
    }

    // ------------------------------------------------------------ state

    private static boolean[] moduleStates() {
        return new boolean[]{
                KillAuraModule.enabled, CombatAssistModule.aimAssistEnabled,
                CombatAssistModule.triggerBotEnabled, AutoTotemModule.enabled,
                AutoTrapModule.enabled, AutoWebModule.enabled, FakeLagSimulator.enabled,
                AutoSpinModule.enabled};
    }

    private static void updateSpeed(ClientPlayerEntity p, long now) {
        double dx = p.getX() - p.prevX;
        double dz = p.getZ() - p.prevZ;
        float raw = (float) (Math.sqrt(dx * dx + dz * dz) * 20.0);
        smoothSpeed += (raw - smoothSpeed) * 0.15F;
        if (now - lastSample >= 250L) {
            lastSample = now;
            System.arraycopy(SPEED_HISTORY, 1, SPEED_HISTORY, 0, SPEED_HISTORY.length - 1);
            SPEED_HISTORY[SPEED_HISTORY.length - 1] = smoothSpeed;
        }
    }

    private static void updateToasts(boolean[] now, long ms) {
        if (lastStates == null || lastStates.length != now.length) {
            lastStates = now.clone();
            return;
        }
        for (int i = 0; i < now.length; i++) {
            if (lastStates[i] != now[i]) {
                TOASTS.add(new Toast(MODULE_NAMES[i] + (now[i] ? " enabled" : " disabled"), ms));
            }
        }
        lastStates = now.clone();
        TOASTS.removeIf(t -> ms - t.born() > 2600L);
        while (TOASTS.size() > 3) TOASTS.remove(0);
    }

    // ---------------------------------------------------------------- top

    private static void drawTopBar(DrawContext c, MinecraftClient mc, int sw) {
        TextRenderer tr = mc.textRenderer;
        ClientPlayerEntity p = mc.player;
        PlayerListEntry entry = mc.getNetworkHandler() == null ? null
                : mc.getNetworkHandler().getPlayerListEntry(p.getUuid());
        int latency = entry == null ? -1 : entry.getLatency();
        String[] parts = {
                latency < 0 ? "-- ms" : latency + " ms",
                mc.getCurrentFps() + " FPS",
                serverName(mc),
                p.getName().getString(),
                LocalTime.now().format(CLOCK)};

        int sep = 12;
        int w = 6 + 16 + 8 + 10 + sep * (parts.length - 1);
        for (String s : parts) w += tr.getWidth(s);
        int h = 18;
        int x = (sw - w) / 2;
        int y = 5;
        GlassUi.glass(c, x, y, w, h, 8);

        GlassUi.chip(c, x + 4, y + 3, 16, 12, true);
        c.drawCenteredTextWithShadow(tr, Text.literal("C"), x + 12, y + 5, TEXT);

        int cx = x + 6 + 16 + 8;
        for (int i = 0; i < parts.length; i++) {
            c.drawTextWithShadow(tr, parts[i], cx, y + 5, i == 0 ? MUTED : TEXT);
            cx += tr.getWidth(parts[i]);
            if (i < parts.length - 1) {
                c.fill(cx + sep / 2, y + 4, cx + sep / 2 + 1, y + h - 4, 0x30FFFFFF);
                cx += sep;
            }
        }
    }

    private static void drawCoords(DrawContext c, MinecraftClient mc, int sw) {
        TextRenderer tr = mc.textRenderer;
        ClientPlayerEntity p = mc.player;
        String s = "x " + (int) Math.floor(p.getX()) + "   y " + (int) Math.floor(p.getY())
                + "   z " + (int) Math.floor(p.getZ());
        int w = tr.getWidth(s) + 20;
        int x = (sw - w) / 2;
        int y = 27;
        GlassUi.glass(c, x, y, w, 15, 6);
        c.drawTextWithShadow(tr, s, x + 10, y + 4, MUTED);
    }

    private static String serverName(MinecraftClient mc) {
        ServerInfo info = mc.getCurrentServerEntry();
        String s = info != null ? info.address : (mc.isInSingleplayer() ? "singleplayer" : "local");
        return s.length() > 22 ? s.substring(0, 22) : s;
    }

    // -------------------------------------------------------------- music

    private static void drawMusic(DrawContext c, MinecraftClient mc, int sw) {
        if (!SpotifyManager.isPlaying()) return;
        TextRenderer tr = mc.textRenderer;
        int w = 132;
        int h = 36;
        int x = (sw - w) / 2;
        int y = 46;
        GlassUi.glass(c, x, y, w, h, 7);

        // Cover placeholder (the manager exposes no artwork yet).
        c.fillGradient(x + 5, y + 5, x + 31, y + 31, 0xFFB07BFF, 0xFF5B2FA3);

        int tx = x + 37;
        int maxText = w - 43;
        c.drawTextWithShadow(tr, tr.trimToWidth(SpotifyManager.getTrack(), maxText), tx, y + 5, TEXT);
        c.drawTextWithShadow(tr, tr.trimToWidth(SpotifyManager.getArtist(), maxText), tx, y + 15, DIM);

        int cy = y + 25;
        int mid = tx + maxText / 2;
        c.drawCenteredTextWithShadow(tr, Text.literal("<"), mid - 22, cy, MUTED);
        c.drawCenteredTextWithShadow(tr, Text.literal("||"), mid, cy, TEXT);
        c.drawCenteredTextWithShadow(tr, Text.literal(">"), mid + 22, cy, MUTED);
    }

    // ----------------------------------------------------------- keybinds

    private static String keyLabel(MinecraftClient mc, String translationKey) {
        for (KeyBinding kb : mc.options.allKeys) {
            if (kb.getTranslationKey().equals(translationKey)) {
                if (kb.isUnbound()) return "-";
                String s = kb.getBoundKeyLocalizedText().getString();
                return s.length() > 5 ? s.substring(0, 5) : s;
            }
        }
        return "-";
    }

    private static void drawKeybinds(DrawContext c, MinecraftClient mc, int sh) {
        TextRenderer tr = mc.textRenderer;
        boolean[] on = moduleStates();
        int n = MODULE_NAMES.length;
        String[] keys = new String[n];
        int maxRow = 0;
        for (int i = 0; i < n; i++) {
            keys[i] = keyLabel(mc, MODULE_KEYS[i]);
            maxRow = Math.max(maxRow, tr.getWidth(MODULE_NAMES[i]) + 10 + 3 + tr.getWidth(keys[i]) + 8);
        }
        int w = Math.max(maxRow, tr.getWidth("Keybinds") + 34) + 12;
        int rowH = 15;
        int h = 22 + n * rowH + 3;
        int x = 8;
        int y = Math.max(50, sh / 2 - h / 2);

        GlassUi.glass(c, x, y, w, h, 7);
        c.drawTextWithShadow(tr, "Keybinds", x + 8, y + 6, TEXT);
        // tiny keyboard icon
        GlassUi.chip(c, x + w - 21, y + 5, 14, 10, false);
        for (int i = 0; i < 3; i++) c.fill(x + w - 18 + i * 3, y + 8, x + w - 17 + i * 3, y + 9, MUTED);
        c.fill(x + w - 18, y + 11, x + w - 10, y + 12, MUTED);

        for (int i = 0; i < n; i++) {
            int ry = y + 22 + i * rowH;
            int nameW = tr.getWidth(MODULE_NAMES[i]) + 10;
            GlassUi.chip(c, x + 6, ry, nameW, 13, on[i]);
            c.drawTextWithShadow(tr, MODULE_NAMES[i], x + 11, ry + 3, on[i] ? TEXT : DIM);
            int keyW = tr.getWidth(keys[i]) + 8;
            GlassUi.chip(c, x + 6 + nameW + 3, ry, keyW, 13, false);
            c.drawTextWithShadow(tr, keys[i], x + 6 + nameW + 3 + 4, ry + 3, MUTED);
        }
    }

    // ------------------------------------------------------------ potions

    private static String effectLabel(StatusEffectInstance e) {
        String name = e.getEffectType().value().getName().getString();
        return e.getAmplifier() > 0 ? name + " " + (e.getAmplifier() + 1) : name;
    }

    private static void drawPotions(DrawContext c, MinecraftClient mc, int sw) {
        List<StatusEffectInstance> list = new ArrayList<>(mc.player.getStatusEffects());
        MAX_DURATION.keySet().removeIf(k -> list.stream().noneMatch(e -> e.getEffectType().equals(k)));
        if (list.isEmpty()) return;
        list.sort(Comparator.comparing((StatusEffectInstance e) -> effectLabel(e)));

        TextRenderer tr = mc.textRenderer;
        int maxText = tr.getWidth("Potions");
        for (StatusEffectInstance e : list) maxText = Math.max(maxText, tr.getWidth(effectLabel(e)));
        int w = 6 + 9 + 4 + maxText + 8 + 10 + 6;
        int rowH = 16;
        int h = 20 + list.size() * rowH + 2;
        int x = sw - w - 6;
        int y = 30;

        GlassUi.glass(c, x, y, w, h, 7);
        c.drawTextWithShadow(tr, "Potions", x + 8, y + 6, TEXT);

        for (int i = 0; i < list.size(); i++) {
            StatusEffectInstance e = list.get(i);
            int ry = y + 20 + i * rowH;
            RegistryEntry<StatusEffect> type = e.getEffectType();

            Identifier id = type.getKey().map(k -> k.getValue()).orElse(null);
            if (id != null) {
                c.drawGuiTexture(RenderLayer::getGuiTextured,
                        Identifier.of(id.getNamespace(), "mob_effect/" + id.getPath()),
                        x + 6, ry + 1, 9, 9);
            }
            c.drawTextWithShadow(tr, effectLabel(e), x + 19, ry + 2, TEXT);

            int dur = e.getDuration();
            int max = MAX_DURATION.merge(type, dur, Math::max);
            float frac = e.isInfinite() ? 1f : Math.max(0f, Math.min(1f, dur / (float) Math.max(1, max)));
            ring(c, x + w - 11, ry + 6, 4, frac, 0xFFE6ECFF, 0x40FFFFFF);
        }
    }

    private static void ring(DrawContext c, int cx, int cy, int radius, float frac, int on, int off) {
        int steps = 28;
        for (int i = 0; i < steps; i++) {
            double a = -Math.PI / 2 + 2 * Math.PI * i / steps;
            int px = cx + (int) Math.round(Math.cos(a) * radius);
            int py = cy + (int) Math.round(Math.sin(a) * radius);
            c.fill(px, py, px + 1, py + 1, i < frac * steps ? on : off);
        }
    }

    // ------------------------------------------------------------- toasts

    private static void drawToasts(DrawContext c, MinecraftClient mc, int sw, int sh, long now) {
        TextRenderer tr = mc.textRenderer;
        int count = TOASTS.size();
        for (int j = 0; j < count; j++) {
            Toast t = TOASTS.get(j);
            int w = tr.getWidth(t.text()) + 36;
            int x = (sw - w) / 2;
            int y = sh - 96 - (count - 1 - j) * 22;
            GlassUi.glass(c, x, y, w, 17, 7);
            c.drawTextWithShadow(tr, t.text(), x + 10, y + 5, TEXT);
            spinner(c, x + w - 12, y + 8, now);
        }
    }

    private static void spinner(DrawContext c, int cx, int cy, long ms) {
        int head = (int) ((ms / 80L) % 8L);
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * 2 * i / 8 - Math.PI / 2;
            int px = cx + (int) Math.round(Math.cos(a) * 4);
            int py = cy + (int) Math.round(Math.sin(a) * 4);
            int alpha = 255 - Math.floorMod(head - i, 8) * 28;
            c.fill(px - 1, py - 1, px + 1, py + 1, (alpha << 24) | 0xFFFFFF);
        }
    }

    // ---------------------------------------------------------------- bps

    private static void drawBps(DrawContext c, MinecraftClient mc, int sw, int sh) {
        TextRenderer tr = mc.textRenderer;
        int w = 96;
        int h = 32;
        int x = sw - w - 6;
        int y = sh - 114;
        GlassUi.glass(c, x, y, w, h, 7);
        c.drawTextWithShadow(tr, String.format(Locale.ROOT, "%.1f BPS", smoothSpeed), x + 8, y + 5, TEXT);
        for (int i = 0; i < SPEED_HISTORY.length; i++) {
            int bh = Math.min(8, Math.round(SPEED_HISTORY[i]));
            if (bh < 1) continue;
            c.fill(x + 8 + i * 2, y + h - 5 - bh, x + 8 + i * 2 + 1, y + h - 5, 0xB0DCE6FF);
        }
    }

    // --------------------------------------------------------------- bars

    private static void drawBars(DrawContext c, MinecraftClient mc, int sw, int sh) {
        TextRenderer tr = mc.textRenderer;
        ClientPlayerEntity p = mc.player;
        int bw = 182;
        int x = (sw - bw) / 2;

        int armor = p.getArmor();
        bar(c, tr, x, sh - 58, bw, 10, armor / 20f, 0xFFE4ECF8, 0xFFA9B8CC, String.valueOf(armor));

        int hp = (int) Math.ceil(p.getHealth());
        bar(c, tr, x, sh - 46, 112, 10, p.getHealth() / Math.max(1f, p.getMaxHealth()),
                0xFFE85565, 0xFFB02A3A, String.valueOf(hp));

        int food = p.getHungerManager().getFoodLevel();
        bar(c, tr, x + 116, sh - 46, 66, 10, food / 20f, 0xFFF2B04A, 0xFFC87A1C, String.valueOf(food));

        String lvl = p.experienceLevel > 0 ? "Lvl " + p.experienceLevel : "";
        bar(c, tr, x, sh - 34, bw, 8, p.experienceProgress, 0xFFB9C8FF, 0xFF6F86E0, lvl);
    }

    private static void bar(DrawContext c, TextRenderer tr, int x, int y, int w, int h,
                            float frac, int top, int bottom, String label) {
        frac = Math.max(0f, Math.min(1f, frac));
        GlassUi.rounded(c, x, y, w, h, 3, 0xB0101218);
        int fw = Math.round(w * frac);
        if (fw > 2) c.fillGradient(x + 1, y + 1, x + fw - 1, y + h - 1, top, bottom);
        GlassUi.outline(c, x, y, w, h, 3, 0x40FFFFFF);
        if (!label.isEmpty()) {
            c.drawCenteredTextWithShadow(tr, Text.literal(label), x + w / 2, y + (h - 8) / 2, TEXT);
        }
    }
}
