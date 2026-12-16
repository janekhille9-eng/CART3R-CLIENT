package cart3r.client.gui;

import cart3r.client.combat.AutoTotemModule;
import cart3r.client.combat.AutoTrapModule;
import cart3r.client.combat.AutoWebModule;
import cart3r.client.combat.CombatAssistModule;
import cart3r.client.combat.KillAuraModule;
import cart3r.client.visuals.AutoSpinModule;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.Supplier;

/**
 * Configuration for the combat helpers and Auto Spin. The screen is a scrollable list of rows
 * (module toggles, option toggles, cycle buttons and sliders) so new options are easy to add.
 * Combat options are intended for private worlds or servers that permit them.
 */
public final class Cart3rCheatScreen extends Screen {
    private static final int PURPLE = GlassUi.ACCENT;
    private static final int TEXT = GlassUi.TEXT;
    private static final int MUTED = GlassUi.DIM;
    private static final String[] MODULES = {"Kill Aura", "Aim Assist", "Trigger Bot", "Auto Trap",
            "Auto Web", "Auto Totem", "Auto Spin"};
    private static final String[] DESCRIPTIONS = {
            "Attacks visible players and hostile mobs in the selected range.",
            "Gently adjusts your view toward a nearby visible target.",
            "Attacks a living target already under your crosshair.",
            "Builds an enclosure using the selected solid block material.",
            "Places cobwebs around a nearby player.",
            "Moves a hotbar totem into your offhand when available.",
            "Spins your own player model (visual only, never sent to the server)."
    };

    private static boolean settingsLoaded;

    private final boolean[] enabled = new boolean[MODULES.length];
    private final List<Row> rows = new ArrayList<>();
    private Row dragging;
    private int scroll;

    public Cart3rCheatScreen() {
        super(Text.literal("CART3R CLIENT - CHEAT"));
        loadSettings();
        syncFromModules();
        buildRows();
    }

    // ------------------------------------------------------------ rows

    private static final class Row {
        static final int HEADER = 0, MODULE = 1, TOGGLE = 2, CYCLE = 3, SLIDER = 4;
        final int type;
        final String label;
        final String desc;
        final int index;
        BooleanSupplier flag;
        Runnable action;
        Supplier<String> value;
        DoubleSupplier frac;
        DoubleConsumer setFrac;

        Row(int type, String label, String desc, int index) {
            this.type = type;
            this.label = label;
            this.desc = desc;
            this.index = index;
        }

        int height() {
            return switch (type) {
                case HEADER -> 26;
                case MODULE -> 38;
                case SLIDER -> 40;
                default -> 24;
            };
        }
    }

    private void buildRows() {
        rows.clear();
        rows.add(new Row(Row.HEADER, "ACTIVE MODULES", "", 0));
        for (int i = 0; i < MODULES.length; i++) rows.add(new Row(Row.MODULE, MODULES[i], DESCRIPTIONS[i], i));

        rows.add(new Row(Row.HEADER, "KILL AURA", "", 0));
        rows.add(toggle("TARGET HOSTILE MOBS", () -> KillAuraModule.hostileMobs,
                () -> KillAuraModule.hostileMobs = !KillAuraModule.hostileMobs));
        rows.add(toggle("ATTACK THROUGH WALLS (SERVER MAY BLOCK IT)", () -> KillAuraModule.throughWalls,
                () -> KillAuraModule.throughWalls = !KillAuraModule.throughWalls));
        rows.add(cycle("ROTATION MODE", KillAuraModule::rotationModeName, KillAuraModule::cycleRotationMode));
        rows.add(slider("REACH", () -> String.format(Locale.ROOT, "%.1f blocks", KillAuraModule.reach),
                () -> (KillAuraModule.reach - 3.0F) / 3.0F, f -> KillAuraModule.setReach(3.0F + (float) f * 3.0F)));
        rows.add(slider("ROTATION SPEED (SMOOTH MODE)",
                () -> String.format(Locale.ROOT, "%.0f%%", (KillAuraModule.rotationSmoothing - 0.08F) / 0.37F * 100.0F),
                () -> (KillAuraModule.rotationSmoothing - 0.08F) / 0.37F,
                f -> KillAuraModule.setRotationSmoothing(0.08F + (float) f * 0.37F)));

        rows.add(new Row(Row.HEADER, "AUTO TRAP / AIM ASSIST", "", 0));
        rows.add(cycle("AUTO TRAP BLOCK", AutoTrapModule::getBlockModeName, AutoTrapModule::cycleBlockMode));
        rows.add(slider("AIM ASSIST STRENGTH",
                () -> String.format(Locale.ROOT, "%.0f%%", CombatAssistModule.aimStrength * 200.0F),
                () -> (CombatAssistModule.aimStrength - 0.05F) / 0.45F,
                f -> CombatAssistModule.setAimStrength(0.05F + (float) f * 0.45F)));

        rows.add(new Row(Row.HEADER, "AUTO SPIN", "", 0));
        rows.add(slider("SPIN SPEED",
                () -> String.format(Locale.ROOT, "%.0f deg/tick", AutoSpinModule.speed),
                () -> (AutoSpinModule.speed - 2.0F) / 43.0F,
                f -> AutoSpinModule.setSpeed(2.0F + (float) f * 43.0F)));
    }

    private static Row toggle(String label, BooleanSupplier flag, Runnable action) {
        Row r = new Row(Row.TOGGLE, label, "", 0);
        r.flag = flag;
        r.action = action;
        return r;
    }

    private static Row cycle(String label, Supplier<String> value, Runnable action) {
        Row r = new Row(Row.CYCLE, label, "", 0);
        r.value = value;
        r.action = action;
        return r;
    }

    private static Row slider(String label, Supplier<String> value, DoubleSupplier frac, DoubleConsumer set) {
        Row r = new Row(Row.SLIDER, label, "", 0);
        r.value = value;
        r.frac = frac;
        r.setFrac = set;
        return r;
    }

    // -------------------------------------------------------- settings

    private static Path configPath() {
        return FabricLoader.getInstance().getConfigDir().resolve("cart3r-cheat.properties");
    }

    /** Loads saved option values once at startup. Module on/off states are never restored. */
    public static void loadSettings() {
        if (settingsLoaded) return;
        settingsLoaded = true;
        Path path = configPath();
        if (!Files.isRegularFile(path)) return;
        Properties p = new Properties();
        try (InputStream input = Files.newInputStream(path)) {
            p.load(input);
            AutoTrapModule.blockMode = parseInt(p.getProperty("autotrap.block_mode"), 0, 0, 3);
            KillAuraModule.setReach(parseFloat(p.getProperty("killaura.reach"), 3.0F, 3.0F, 6.0F));
            KillAuraModule.hostileMobs = Boolean.parseBoolean(p.getProperty("killaura.hostile_mobs", "true"));
            KillAuraModule.throughWalls = Boolean.parseBoolean(p.getProperty("killaura.through_walls", "false"));
            KillAuraModule.rotationMode = parseInt(p.getProperty("killaura.rotation_mode"), 1, 0, 2);
            KillAuraModule.setRotationSmoothing(parseFloat(p.getProperty("killaura.rotation_speed"), 0.18F, 0.08F, 0.45F));
            CombatAssistModule.setAimStrength(parseFloat(p.getProperty("aimassist.strength"), 0.22F, 0.05F, 0.5F));
            AutoSpinModule.setSpeed(parseFloat(p.getProperty("autospin.speed"), 18.0F, 2.0F, 45.0F));
        } catch (IOException exception) {
            System.err.println("[CART3R CLIENT] Could not load CHEAT settings: " + exception.getMessage());
        }
    }

    private void syncFromModules() {
        enabled[0] = KillAuraModule.enabled;
        enabled[1] = CombatAssistModule.aimAssistEnabled;
        enabled[2] = CombatAssistModule.triggerBotEnabled;
        enabled[3] = AutoTrapModule.enabled;
        enabled[4] = AutoWebModule.enabled;
        enabled[5] = AutoTotemModule.enabled;
        enabled[6] = AutoSpinModule.enabled;
    }

    private void applyStates() {
        KillAuraModule.enabled = enabled[0];
        CombatAssistModule.aimAssistEnabled = enabled[1];
        CombatAssistModule.triggerBotEnabled = enabled[2];
        AutoTrapModule.enabled = enabled[3];
        AutoWebModule.enabled = enabled[4];
        AutoTotemModule.enabled = enabled[5];
        AutoSpinModule.enabled = enabled[6];
    }

    private void save() {
        Properties p = new Properties();
        p.setProperty("autotrap.block_mode", Integer.toString(AutoTrapModule.blockMode));
        p.setProperty("killaura.reach", Float.toString(KillAuraModule.reach));
        p.setProperty("killaura.hostile_mobs", Boolean.toString(KillAuraModule.hostileMobs));
        p.setProperty("killaura.through_walls", Boolean.toString(KillAuraModule.throughWalls));
        p.setProperty("killaura.rotation_mode", Integer.toString(KillAuraModule.rotationMode));
        p.setProperty("killaura.rotation_speed", Float.toString(KillAuraModule.rotationSmoothing));
        p.setProperty("aimassist.strength", Float.toString(CombatAssistModule.aimStrength));
        p.setProperty("autospin.speed", Float.toString(AutoSpinModule.speed));
        try {
            Files.createDirectories(configPath().getParent());
            Path temp = configPath().resolveSibling("cart3r-cheat.properties.tmp");
            try (OutputStream output = Files.newOutputStream(temp)) {
                p.store(output, "CART3R CLIENT combat settings");
            }
            try {
                Files.move(temp, configPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                        java.nio.file.StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException ignored) {
                Files.move(temp, configPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException exception) {
            System.err.println("[CART3R CLIENT] Could not save CHEAT settings: " + exception.getMessage());
        }
    }

    private static int parseInt(String value, int fallback, int min, int max) {
        try {
            return Math.max(min, Math.min(max, Integer.parseInt(value)));
        } catch (RuntimeException ignored) {
            return fallback;
        }
    }

    private static float parseFloat(String value, float fallback, float min, float max) {
        try {
            float parsed = Float.parseFloat(value);
            return Float.isFinite(parsed) ? Math.max(min, Math.min(max, parsed)) : fallback;
        } catch (RuntimeException ignored) {
            return fallback;
        }
    }

    // ---------------------------------------------------------- layout

    private int panelWidth() { return Math.max(300, Math.min(560, width - 24)); }
    private int panelHeight() { return Math.min(620, height - 24); }
    private int panelLeft() { return (width - panelWidth()) / 2; }
    private int panelTop() { return (height - panelHeight()) / 2; }
    private int contentTop() { return panelTop() + 40; }
    private int contentBottom() { return panelTop() + panelHeight() - 44; }

    private int totalHeight() {
        int total = 0;
        for (Row r : rows) total += r.height();
        return total;
    }

    private int maxScroll() {
        return Math.max(0, totalHeight() - (contentBottom() - contentTop()));
    }

    private int sliderX0() { return panelLeft() + 18; }
    private int sliderX1() { return panelLeft() + panelWidth() - 32; }

    // ---------------------------------------------------------- render

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        // Screen.render draws the vanilla background; it must run before our UI,
        // otherwise its final background pass paints over the entire CHEAT panel.
        super.render(context, mouseX, mouseY, delta);
        GlassUi.backdrop(context, width, height, System.currentTimeMillis());
        scroll = Math.max(0, Math.min(scroll, maxScroll()));
        int left = panelLeft();
        int top = panelTop();
        int panelW = panelWidth();
        int panelH = panelHeight();

        GlassUi.glass(context, left, top, panelW, panelH, 8);
        context.drawTextWithShadow(textRenderer, Text.literal("CART3R CLIENT  /  CHEAT"),
                left + 18, top + 15, GlassUi.MUTED);

        int cTop = contentTop();
        int cBottom = contentBottom();
        context.enableScissor(left, cTop, left + panelW, cBottom);
        int y = cTop - scroll;
        for (Row r : rows) {
            int h = r.height();
            if (y + h >= cTop && y <= cBottom) {
                boolean hovered = mouseY >= Math.max(y, cTop) && mouseY < Math.min(y + h, cBottom)
                        && mouseX >= left && mouseX <= left + panelW;
                drawRow(context, r, left, y, panelW, hovered);
            }
            y += h;
        }
        context.disableScissor();

        int max = maxScroll();
        if (max > 0) {
            int trackH = cBottom - cTop;
            int thumbH = Math.max(18, trackH * trackH / (trackH + max));
            int thumbY = cTop + (int) ((trackH - thumbH) * (scroll / (float) max));
            GlassUi.rounded(context, left + panelW - 9, cTop, 3, trackH, 1, 0x30FFFFFF);
            GlassUi.rounded(context, left + panelW - 9, thumbY, 3, thumbH, 1, 0x90FFFFFF);
        }

        int buttonY = top + panelH - 34;
        GlassUi.card(context, left + 18, buttonY - 5, 94, 22, 0xFF241539);
        context.drawCenteredTextWithShadow(textRenderer, Text.literal("BACK"), left + 65, buttonY + 1, TEXT);
        context.drawTextWithShadow(textRenderer,
                Text.literal("Use only where combat automation is permitted."),
                left + 126, buttonY + 1, MUTED);
    }

    private void drawRow(DrawContext c, Row r, int left, int y, int panelW, boolean hovered) {
        int x = left + 18;
        int right = left + panelW - 18;
        switch (r.type) {
            case Row.HEADER -> {
                c.drawTextWithShadow(textRenderer, Text.literal(r.label), x, y + 10, PURPLE);
                c.fill(x, y + 22, right, y + 23, 0x30FFFFFF);
            }
            case Row.MODULE -> {
                boolean on = enabled[r.index];
                if (hovered) c.fill(x - 5, y, right + 5, y + 36, 0x24FFFFFF);
                GlassUi.rounded(c, x, y + 5, 14, 14, 3, on ? PURPLE : GlassUi.TRACK);
                c.drawTextWithShadow(textRenderer, Text.literal(on ? "✓" : "×"), x + 2, y + 7,
                        on ? 0xFF1A0F2E : MUTED);
                c.drawTextWithShadow(textRenderer, Text.literal(r.label), x + 24, y + 4, on ? TEXT : MUTED);
                c.drawTextWithShadow(textRenderer, Text.literal(r.desc), x + 24, y + 18, MUTED);
                String state = on ? "ON" : "OFF";
                c.drawTextWithShadow(textRenderer, Text.literal(state),
                        right - textRenderer.getWidth(state), y + 6, on ? 0xFFC9A3FF : MUTED);
            }
            case Row.TOGGLE -> {
                boolean on = r.flag.getAsBoolean();
                if (hovered) c.fill(x - 5, y, right + 5, y + 22, 0x24FFFFFF);
                GlassUi.rounded(c, x, y + 4, 14, 14, 3, on ? PURPLE : GlassUi.TRACK);
                c.drawTextWithShadow(textRenderer, Text.literal(on ? "✓" : "×"), x + 2, y + 6,
                        on ? 0xFF1A0F2E : MUTED);
                c.drawTextWithShadow(textRenderer, Text.literal(r.label), x + 22, y + 7, on ? TEXT : MUTED);
            }
            case Row.CYCLE -> {
                if (hovered) c.fill(x - 5, y, right + 5, y + 22, 0x24FFFFFF);
                c.drawTextWithShadow(textRenderer, Text.literal(r.label), x, y + 7, PURPLE);
                String value = r.value.get();
                int chipW = textRenderer.getWidth(value) + 16;
                GlassUi.chip(c, right - chipW, y + 3, chipW, 16, true);
                c.drawTextWithShadow(textRenderer, Text.literal(value), right - chipW + 8, y + 7, TEXT);
            }
            case Row.SLIDER -> {
                c.drawTextWithShadow(textRenderer, Text.literal(r.label), x, y + 6, PURPLE);
                String value = r.value.get();
                c.drawTextWithShadow(textRenderer, Text.literal(value),
                        right - textRenderer.getWidth(value), y + 6, TEXT);
                GlassUi.slider(c, sliderX0(), sliderX1(), y + 26, (float) r.frac.getAsDouble());
            }
            default -> { }
        }
    }

    // ----------------------------------------------------------- mouse

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);
        int left = panelLeft();
        int buttonY = panelTop() + panelHeight() - 34;
        if (mouseX >= left + 18 && mouseX <= left + 112 && mouseY >= buttonY - 5 && mouseY <= buttonY + 17) {
            client.setScreen(new Cart3rClickScreen());
            return true;
        }

        int cTop = contentTop();
        int cBottom = contentBottom();
        if (mouseY < cTop || mouseY > cBottom || mouseX < left || mouseX > left + panelWidth()) {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        int y = cTop - scroll;
        for (Row r : rows) {
            int h = r.height();
            if (mouseY >= y && mouseY < y + h) {
                switch (r.type) {
                    case Row.MODULE -> {
                        enabled[r.index] = !enabled[r.index];
                        applyStates();
                        save();
                        return true;
                    }
                    case Row.TOGGLE, Row.CYCLE -> {
                        r.action.run();
                        save();
                        return true;
                    }
                    case Row.SLIDER -> {
                        if (mouseY >= y + 14) {
                            dragging = r;
                            updateSlider(r, mouseX);
                            return true;
                        }
                    }
                    default -> { }
                }
                break;
            }
            y += h;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void updateSlider(Row r, double mouseX) {
        double f = (mouseX - sliderX0()) / (double) (sliderX1() - sliderX0());
        r.setFrac.accept(Math.max(0.0, Math.min(1.0, f)));
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (button == 0 && dragging != null) {
            updateSlider(dragging, mouseX);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && dragging != null) {
            dragging = null;
            save();
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        scroll = Math.max(0, Math.min(maxScroll(), scroll - (int) (verticalAmount * 22)));
        return true;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
