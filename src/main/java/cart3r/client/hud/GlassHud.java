package cart3r.client.hud;

import cart3r.client.combat.AutoTotemModule;
import cart3r.client.gui.GlassUi;
import cart3r.client.combat.AutoTrapModule;
import cart3r.client.combat.AutoWebModule;
import cart3r.client.combat.CombatAssistModule;
import cart3r.client.combat.KillAuraModule;
import cart3r.client.spotify.SpotifyManager;
import cart3r.client.visuals.FakeLagSimulator;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.text.Text;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Purple "glass" HUD: coordinates pill, info bar, music card, RAM/speed panels,
 * module list and custom status bars. Purely cosmetic; reads state only.
 */
public final class GlassHud {
    public static boolean enabled = true;
    public static boolean showMusic = true;
    public static boolean showStats = true;
    public static boolean showKeybinds = true;
    public static boolean showBars = true;

    private static final int TEXT = 0xFFF4F0FF;
    private static final int MUTED = 0xFFB59CE0;
    private static final int DIM = 0xFF8A7AA8;
    private static final int ACCENT = 0xFFA66BFF;
    private static final int FILL = 0xD0130B24;
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");

    private static float smoothSpeed;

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

        drawCoords(context, mc, sw);
        drawInfoBar(context, mc, sw);
        if (showMusic) drawMusic(context, mc, sw);
        if (showStats) drawStats(context, mc, sh);
        if (showKeybinds) drawKeybinds(context, mc, sw, sh);
        if (replacesStatusBars()) drawBars(context, mc, sw, sh);
    }

    // ---------------------------------------------------------------- top

    private static void drawCoords(DrawContext c, MinecraftClient mc, int sw) {
        TextRenderer tr = mc.textRenderer;
        ClientPlayerEntity p = mc.player;
        String[] labels = {"x", "y", "z"};
        String[] values = {
                String.valueOf((int) Math.floor(p.getX())),
                String.valueOf((int) Math.floor(p.getY())),
                String.valueOf((int) Math.floor(p.getZ()))
        };
        int gap = 10;
        int total = gap * 2;
        for (int i = 0; i < 3; i++) total += tr.getWidth(labels[i]) + 4 + tr.getWidth(values[i]);
        int w = total + 24;
        int x = (sw - w) / 2;
        int y = 6;
        GlassUi.glass(c, x, y, w, 17, 6);
        int cx = x + 12;
        for (int i = 0; i < 3; i++) {
            c.drawTextWithShadow(tr, labels[i], cx, y + 5, MUTED);
            cx += tr.getWidth(labels[i]) + 4;
            c.drawTextWithShadow(tr, values[i], cx, y + 5, TEXT);
            cx += tr.getWidth(values[i]) + gap;
        }
    }

    private static void drawInfoBar(DrawContext c, MinecraftClient mc, int sw) {
        TextRenderer tr = mc.textRenderer;
        ClientPlayerEntity p = mc.player;
        String name = p.getName().getString();
        String fps = mc.getCurrentFps() + " FPS";
        String server = serverName(mc);
        String time = LocalTime.now().format(CLOCK);
        int head = 12;
        int sep = 14;
        int w = 10 + head + 5 + tr.getWidth(name) + sep + tr.getWidth(fps)
                + sep + tr.getWidth(server) + sep + tr.getWidth(time) + 10;
        int h = 20;
        int x = (sw - w) / 2;
        int y = 28;
        GlassUi.glass(c, x, y, w, h, 7);

        int cx = x + 10;
        PlayerSkinDrawer.draw(c, p.getSkinTextures(), cx, y + 4, head);
        cx += head + 5;
        c.drawTextWithShadow(tr, name, cx, y + 6, TEXT);
        cx += tr.getWidth(name);

        cx = separator(c, cx, y, h, sep);
        int fpsColor = mc.getCurrentFps() >= 120 ? 0xFF9FE6C0 : mc.getCurrentFps() >= 60 ? TEXT : 0xFFFFA0B8;
        c.drawTextWithShadow(tr, fps, cx, y + 6, fpsColor);
        cx += tr.getWidth(fps);

        cx = separator(c, cx, y, h, sep);
        c.drawTextWithShadow(tr, server, cx, y + 6, TEXT);
        cx += tr.getWidth(server);

        cx = separator(c, cx, y, h, sep);
        c.drawTextWithShadow(tr, time, cx, y + 6, MUTED);
    }

    private static int separator(DrawContext c, int cx, int y, int h, int sep) {
        c.fill(cx + sep / 2, y + 5, cx + sep / 2 + 1, y + h - 5, 0x50A66BFF);
        return cx + sep;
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
        int y = 54;
        GlassUi.glass(c, x, y, w, h, 7);

        // Cover placeholder (the manager exposes no artwork).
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

    // -------------------------------------------------------------- stats

    private static void drawStats(DrawContext c, MinecraftClient mc, int sh) {
        TextRenderer tr = mc.textRenderer;
        ClientPlayerEntity p = mc.player;

        Runtime rt = Runtime.getRuntime();
        float ram = Math.max(0f, Math.min(1f, (rt.totalMemory() - rt.freeMemory()) / (float) rt.maxMemory()));

        double dx = p.getX() - p.prevX;
        double dz = p.getZ() - p.prevZ;
        float raw = (float) (Math.sqrt(dx * dx + dz * dz) * 20.0);
        smoothSpeed += (raw - smoothSpeed) * 0.15F;

        int x = 8;
        int y = sh / 2 - 18;
        int w = 92;

        GlassUi.glass(c, x, y, w, 20, 5);
        c.drawTextWithShadow(tr, "RAM - " + Math.round(ram * 100) + "%", x + 7, y + 4, TEXT);
        c.fill(x + 7, y + 14, x + w - 7, y + 16, 0xFF2A1B45);
        c.fillGradient(x + 7, y + 14, x + 7 + Math.max(1, Math.round((w - 14) * ram)), y + 16,
                0xFFC9A3FF, 0xFF7A3DD8);

        int y2 = y + 25;
        GlassUi.glass(c, x, y2, w, 17, 5);
        c.drawTextWithShadow(tr, String.format(Locale.ROOT, "Speed - %.1f b/s", smoothSpeed),
                x + 7, y2 + 4, TEXT);
    }

    // ----------------------------------------------------------- keybinds

    private static void drawKeybinds(DrawContext c, MinecraftClient mc, int sw, int sh) {
        TextRenderer tr = mc.textRenderer;
        String[] names = {"Kill Aura", "Aim Assist", "Trigger Bot", "Auto Totem",
                "Auto Trap", "Auto Web", "Fake Lag"};
        boolean[] on = {KillAuraModule.enabled, CombatAssistModule.aimAssistEnabled,
                CombatAssistModule.triggerBotEnabled, AutoTotemModule.enabled,
                AutoTrapModule.enabled, AutoWebModule.enabled, FakeLagSimulator.enabled};

        int w = 88;
        int rowH = 11;
        int h = 18 + names.length * rowH;
        int x = sw - w - 8;
        int y = Math.max(2, Math.min(sh / 2 + 8, sh - h - 90));

        GlassUi.glass(c, x, y, w, h, 5);
        c.drawTextWithShadow(tr, "KEYBINDS", x + 7, y + 5, ACCENT);
        c.fill(x + 6, y + 15, x + w - 6, y + 16, 0x40A66BFF);

        for (int i = 0; i < names.length; i++) {
            int ry = y + 19 + i * rowH;
            c.drawTextWithShadow(tr, names[i], x + 7, ry, on[i] ? TEXT : DIM);
            int bx = x + w - 15;
            c.fill(bx, ry, bx + 8, ry + 8, on[i] ? 0xFFA66BFF : 0xFF2A1B45);
            c.fill(bx, ry, bx + 8, ry + 1, 0x60FFFFFF);
        }
    }

    // --------------------------------------------------------------- bars

    private static void drawBars(DrawContext c, MinecraftClient mc, int sw, int sh) {
        TextRenderer tr = mc.textRenderer;
        ClientPlayerEntity p = mc.player;
        int bw = 182;
        int x = (sw - bw) / 2;

        int armor = p.getArmor();
        bar(c, tr, x, sh - 58, bw, 10, armor / 20f, 0xFFEDE8F7, 0xFF9E97B3, armor + "/20");

        int hp = (int) Math.ceil(p.getHealth());
        int maxHp = (int) Math.ceil(p.getMaxHealth());
        bar(c, tr, x, sh - 46, 112, 10, p.getHealth() / Math.max(1f, p.getMaxHealth()),
                0xFF5BE07A, 0xFF2E9E48, hp + "/" + maxHp);

        int food = p.getHungerManager().getFoodLevel();
        bar(c, tr, x + 116, sh - 46, 66, 10, food / 20f, 0xFFC98F4F, 0xFF8A5A2B, food + "/20");

        String lvl = p.experienceLevel > 0 ? "Lvl " + p.experienceLevel : "";
        bar(c, tr, x, sh - 34, bw, 8, p.experienceProgress, 0xFFB07BFF, 0xFF6A33C7, lvl);
    }

    private static void bar(DrawContext c, TextRenderer tr, int x, int y, int w, int h,
                            float frac, int top, int bottom, String label) {
        frac = Math.max(0f, Math.min(1f, frac));
        GlassUi.rounded(c, x, y, w, h, 3, 0xE00E0818);
        int fw = Math.round(w * frac);
        if (fw > 2) c.fillGradient(x + 1, y + 1, x + fw - 1, y + h - 1, top, bottom);
        GlassUi.outline(c, x, y, w, h, 3, 0x906A3DB5);
        if (!label.isEmpty()) {
            c.drawCenteredTextWithShadow(tr, Text.literal(label), x + w / 2, y + (h - 8) / 2, TEXT);
        }
    }
}
