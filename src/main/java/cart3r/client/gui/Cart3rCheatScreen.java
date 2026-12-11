package cart3r.client.gui;

import cart3r.client.Cart3rClient;
import cart3r.client.combat.CombatAssistModule;
import cart3r.client.combat.KillAuraModule;
import cart3r.client.combat.CrystalAuraModule;
import cart3r.client.combat.AutoTrapModule;
import cart3r.client.combat.AutoWebModule;
import cart3r.client.combat.AutoTotemModule;
import cart3r.client.combat.AutoArmorModule;
import cart3r.client.combat.TargetStrafeModule;
import cart3r.client.combat.BacktrackModule;
import cart3r.client.combat.SpinModule;
import cart3r.client.combat.NoSlowModule;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Configuration for the combat helpers that are actually implemented.
 * These options are intended for private worlds or servers that permit them.
 */
public final class Cart3rCheatScreen extends Screen {
    private static final int PURPLE = 0xFFFF72B6;
    private static final int TEXT = 0xFFFF72B6;
    private static final int MUTED = 0xFFFFB6D7;
    private static final int PANEL = 0x00000000;
    private static final String[] MODULES = {"Kill Aura", "Aim Assist", "Trigger Bot", "Auto Trap", "Auto Web", "Auto Totem", "Auto Armor", "Target Strafe", "Backtrack", "Spin", "Crystal Aura", "No Slow"};

    private final boolean[] enabled = new boolean[MODULES.length];
    private boolean draggingReach;
    private boolean draggingStrength;
    private boolean draggingSpinSpeed;
    private boolean draggingFov, draggingStrafeRadius, draggingStrafeSpeed;
    private boolean draggingSpinModuleSpeed;
    private boolean draggingTrapRange;
    private boolean killAuraModesExpanded;
    private int pendingKeybind = -1;

    public Cart3rCheatScreen() {
        super(Text.literal("CART3R CLIENT - CHEAT"));
        load();
    }

    private Path configPath() {
        return FabricLoader.getInstance().getConfigDir().resolve("cart3r-cheat.properties");
    }

    private void load() {
        Path path = configPath();
        if (Files.isRegularFile(path)) {
            Properties properties = new Properties();
            try (InputStream input = Files.newInputStream(path)) {
                properties.load(input);
                enabled[0] = Boolean.parseBoolean(properties.getProperty("module.kill_aura", "false"));
                enabled[1] = Boolean.parseBoolean(properties.getProperty("module.aim_assist", "false"));
                enabled[2] = Boolean.parseBoolean(properties.getProperty("module.trigger_bot", "false"));
                enabled[3] = Boolean.parseBoolean(properties.getProperty("module.auto_trap", "false"));
                enabled[4] = Boolean.parseBoolean(properties.getProperty("module.auto_web", "false"));
                enabled[5] = Boolean.parseBoolean(properties.getProperty("module.auto_totem", "false"));
                enabled[6] = Boolean.parseBoolean(properties.getProperty("module.auto_armor", "false"));
                enabled[7] = Boolean.parseBoolean(properties.getProperty("module.target_strafe", "false"));
                enabled[8] = Boolean.parseBoolean(properties.getProperty("module.backtrack", "false"));
                enabled[9] = Boolean.parseBoolean(properties.getProperty("module.spin", "false"));
                enabled[10] = Boolean.parseBoolean(properties.getProperty("module.crystal_aura", "false"));
                enabled[11] = Boolean.parseBoolean(properties.getProperty("module.no_slow", "false"));
                CrystalAuraModule.range = parseFloat(properties.getProperty("crystal.range"), 4.5F, 3.0F, 6.0F);
                CrystalAuraModule.placeDelay = parseInt(properties.getProperty("crystal.place_delay"), 4, 0, 20);
                CrystalAuraModule.breakDelay = parseInt(properties.getProperty("crystal.break_delay"), 2, 0, 20);
                AutoTrapModule.range = parseFloat(properties.getProperty("autotrap.range"), 4.5F, 3.0F, 4.5F);
                AutoTrapModule.delayTicks = parseInt(properties.getProperty("autotrap.delay"), 1, 0, 20);
                try { AutoTrapModule.buildMode = AutoTrapModule.BuildMode.valueOf(properties.getProperty("autotrap.build_mode", "STRICT")); }
                catch (IllegalArgumentException ignored) { AutoTrapModule.buildMode = AutoTrapModule.BuildMode.STRICT; }
                SpinModule.speed = parseFloat(properties.getProperty("spin.speed"), 8.0F, 0.5F, 30.0F);
                AutoTrapModule.blockMode = parseInt(properties.getProperty("autotrap.block_mode"), 0, 0, 4);
                KillAuraModule.setReach(parseFloat(properties.getProperty("killaura.reach"), 3.0F, 3.0F, 6.0F));
                KillAuraModule.hostileMobs = Boolean.parseBoolean(properties.getProperty("killaura.hostile_mobs", "true"));
                CombatAssistModule.setAimStrength(parseFloat(properties.getProperty("aimassist.strength"), 0.22F, 0.05F, 0.5F));
                KillAuraModule.throughWalls = Boolean.parseBoolean(properties.getProperty("killaura.through_walls", "false"));
                try { KillAuraModule.mode = KillAuraModule.Mode.valueOf(properties.getProperty("killaura.mode", "SINGLE")); }
                catch (IllegalArgumentException ignored) { KillAuraModule.mode = KillAuraModule.Mode.SINGLE; }
                KillAuraModule.ultraSpinFocus = Boolean.parseBoolean(properties.getProperty("killaura.ultra_spin_focus", "false"));
                KillAuraModule.spinSpeed = parseFloat(properties.getProperty("killaura.spin_speed"), 1.0F, 0.1F, 5.0F);
                KillAuraModule.maxFov = parseFloat(properties.getProperty("killaura.max_fov"), 180.0F, 15.0F, 360.0F);
                TargetStrafeModule.radius = parseFloat(properties.getProperty("targetstrafe.radius"), 2.4F, 1.2F, 4.5F);
                TargetStrafeModule.speed = parseFloat(properties.getProperty("targetstrafe.speed"), 0.045F, 0.01F, 0.12F);
                TargetStrafeModule.reverseDirection = Boolean.parseBoolean(properties.getProperty("targetstrafe.reverse", "false"));
            } catch (IOException exception) {
                System.err.println("[CART3R CLIENT] Could not load CHEAT settings: " + exception.getMessage());
            }
        }
        applyStates();
    }

    private void applyStates() {
        KillAuraModule.enabled = enabled[0];
        CombatAssistModule.aimAssistEnabled = enabled[1];
        CombatAssistModule.triggerBotEnabled = enabled[2];
        AutoTrapModule.enabled = enabled[3];
        AutoWebModule.enabled = enabled[4];
        AutoTotemModule.enabled = enabled[5];
        AutoArmorModule.enabled = enabled[6];
        TargetStrafeModule.enabled = enabled[7];
        BacktrackModule.enabled = enabled[8];
        SpinModule.enabled = enabled[9];
        CrystalAuraModule.enabled = enabled[10];
        NoSlowModule.enabled = enabled[11];
    }

    /** Persist the live module states after a keybind toggles a module. */
    public static void syncAndSaveModuleStates() {
        Path path = FabricLoader.getInstance().getConfigDir().resolve("cart3r-cheat.properties");
        Properties properties = new Properties();
        if (Files.isRegularFile(path)) {
            try (InputStream input = Files.newInputStream(path)) {
                properties.load(input);
            } catch (IOException exception) {
                System.err.println("[CART3R CLIENT] Could not read CHEAT settings before keybind save: " + exception.getMessage());
            }
        }
        properties.setProperty("module.kill_aura", Boolean.toString(KillAuraModule.enabled));
        properties.setProperty("module.aim_assist", Boolean.toString(CombatAssistModule.aimAssistEnabled));
        properties.setProperty("module.trigger_bot", Boolean.toString(CombatAssistModule.triggerBotEnabled));
        properties.setProperty("module.auto_trap", Boolean.toString(AutoTrapModule.enabled));
        properties.setProperty("module.auto_web", Boolean.toString(AutoWebModule.enabled));
        properties.setProperty("module.auto_totem", Boolean.toString(AutoTotemModule.enabled));
        properties.setProperty("module.auto_armor", Boolean.toString(AutoArmorModule.enabled));
        properties.setProperty("module.target_strafe", Boolean.toString(TargetStrafeModule.enabled));
        properties.setProperty("module.backtrack", Boolean.toString(BacktrackModule.enabled));
        properties.setProperty("module.spin", Boolean.toString(SpinModule.enabled));
        properties.setProperty("module.crystal_aura", Boolean.toString(CrystalAuraModule.enabled));
        properties.setProperty("module.no_slow", Boolean.toString(NoSlowModule.enabled));
        try {
            Files.createDirectories(path.getParent());
            Path temp = path.resolveSibling("cart3r-cheat.properties.tmp");
            try (OutputStream output = Files.newOutputStream(temp)) {
                properties.store(output, "CART3R CLIENT combat settings");
            }
            try {
                Files.move(temp, path, java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                        java.nio.file.StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException ignored) {
                Files.move(temp, path, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException exception) {
            System.err.println("[CART3R CLIENT] Could not save CHEAT settings after keybind: " + exception.getMessage());
        }
    }

    private void save() {
        Properties properties = new Properties();
        properties.setProperty("module.kill_aura", Boolean.toString(enabled[0]));
        properties.setProperty("module.aim_assist", Boolean.toString(enabled[1]));
        properties.setProperty("module.trigger_bot", Boolean.toString(enabled[2]));
        properties.setProperty("module.auto_trap", Boolean.toString(enabled[3]));
        properties.setProperty("module.auto_web", Boolean.toString(enabled[4]));
        properties.setProperty("module.auto_totem", Boolean.toString(enabled[5]));
        properties.setProperty("module.auto_armor", Boolean.toString(enabled[6]));
        properties.setProperty("module.target_strafe", Boolean.toString(enabled[7]));
        properties.setProperty("module.backtrack", Boolean.toString(enabled[8]));
        properties.setProperty("module.spin", Boolean.toString(enabled[9]));
        properties.setProperty("module.crystal_aura", Boolean.toString(enabled[10]));
        properties.setProperty("module.no_slow", Boolean.toString(enabled[11]));
        properties.setProperty("spin.speed", Float.toString(SpinModule.speed));
        properties.setProperty("autotrap.block_mode", Integer.toString(AutoTrapModule.blockMode));
        properties.setProperty("autotrap.range", Double.toString(AutoTrapModule.range));
        properties.setProperty("autotrap.delay", Integer.toString(AutoTrapModule.delayTicks));
        properties.setProperty("autotrap.build_mode", AutoTrapModule.buildMode.name());
        properties.setProperty("crystal.range", Double.toString(CrystalAuraModule.range));
        properties.setProperty("crystal.place_delay", Integer.toString(CrystalAuraModule.placeDelay));
        properties.setProperty("crystal.break_delay", Integer.toString(CrystalAuraModule.breakDelay));
        properties.setProperty("killaura.reach", Float.toString(KillAuraModule.reach));
        properties.setProperty("killaura.hostile_mobs", Boolean.toString(KillAuraModule.hostileMobs));
        properties.setProperty("killaura.through_walls", Boolean.toString(KillAuraModule.throughWalls));
        properties.setProperty("killaura.mode", KillAuraModule.mode.name());
        properties.setProperty("killaura.ultra_spin_focus", Boolean.toString(KillAuraModule.ultraSpinFocus));
        properties.setProperty("killaura.spin_speed", Float.toString(KillAuraModule.spinSpeed));
        properties.setProperty("killaura.max_fov", Float.toString(KillAuraModule.maxFov));
        properties.setProperty("targetstrafe.radius", Double.toString(TargetStrafeModule.radius));
        properties.setProperty("targetstrafe.speed", Double.toString(TargetStrafeModule.speed));
        properties.setProperty("targetstrafe.reverse", Boolean.toString(TargetStrafeModule.reverseDirection));
        properties.setProperty("aimassist.strength", Float.toString(CombatAssistModule.aimStrength));
        try {
            Files.createDirectories(configPath().getParent());
            Path temp = configPath().resolveSibling("cart3r-cheat.properties.tmp");
            try (OutputStream output = Files.newOutputStream(temp)) {
                properties.store(output, "CART3R CLIENT combat settings");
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
            int parsed = Integer.parseInt(value);
            return Math.max(min, Math.min(max, parsed));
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

    private int panelWidth() {
        return Math.max(300, Math.min(560, width - 24));
    }

    private int panelHeight() {
        return Math.min(800, height - 24);
    }

    private int panelLeft() {
        return (width - panelWidth()) / 2;
    }

    private int panelTop() {
        return (height - panelHeight()) / 2;
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        // Keep the live Minecraft world visible through the fully transparent Liquid Glass menu.
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        // Screen.render draws the vanilla background; it must run before our UI,
        // otherwise its final background pass paints over the entire CHEAT panel.
        super.render(context, mouseX, mouseY, delta);
        context.fill(0, 0, width, height, 0x18000000);
        int left = panelLeft();
        int top = panelTop();
        int panelW = panelWidth();
        int panelH = panelHeight();

        context.fill(left, top, left + panelW, top + panelH, 0xA51A101E);
        context.fill(left + 3, top + 3, left + panelW - 3, top + panelH - 3, 0x701F1425);
        context.fill(left + 4, top, left + panelW - 4, top + 1, 0x44FFFFFF);
        context.fill(left + 4, top + panelH - 1, left + panelW - 4, top + panelH, 0x33FFD0E6);
        context.fill(left, top + 4, left + 1, top + panelH - 4, 0x22FFD0E6);
        context.fill(left + panelW - 1, top + 4, left + panelW, top + panelH - 4, 0x22FFD0E6);
        context.fill(left + 3, top + 2, left + panelW - 3, top + 4, PURPLE);
        context.drawTextWithShadow(textRenderer, Text.literal("CART3R CLIENT  /  CHEAT"),
                left + 18, top + 15, 0xFFD4B2FF);
        context.drawTextWithShadow(textRenderer, Text.literal(pendingKeybind >= 0 ? "PRESS A KEY TO BIND  •  ESC TO CANCEL" : "ACTIVE MODULES  •  CLICK [KEY] TO REBIND"),
                left + 18, top + 43, PURPLE);

        for (int i = 0; i < MODULES.length; i++) {
            int x = left + 18;
            int y = top + 68 + i * 22;
            boolean hovered = mouseX >= x && mouseX <= left + panelW - 18
                    && mouseY >= y - 4 && mouseY <= y + 21;
            if (hovered) { context.fill(x - 5, y - 4, left + panelW - 13, y + 21, 0x00000000); context.fill(x - 5, y - 4, x - 3, y + 29, 0xFFFF72B6); }
            context.fill(x, y, x + 14, y + 1, 0x55FFD0E6);
            context.fill(x, y + 13, x + 14, y + 14, 0x33FFD0E6);
            context.drawTextWithShadow(textRenderer, Text.literal(enabled[i] ? "✓" : "×"),
                    x + 2, y + 2, TEXT);
            context.drawTextWithShadow(textRenderer, Text.literal(MODULES[i]),
                    x + 24, y, enabled[i] ? TEXT : MUTED);
            var keyBinding = Cart3rClient.getCombatKeyBinding(i);
            String keyName = keyBinding == null ? "?" : keyBinding.getBoundKeyLocalizedText().getString();
            context.drawTextWithShadow(textRenderer, Text.literal(pendingKeybind == i ? "[PRESS]" : "[" + keyName + "]"),
                    left + panelW - 112, y + 2, pendingKeybind == i ? TEXT : MUTED);
            context.drawTextWithShadow(textRenderer, Text.literal(enabled[i] ? "ON" : "OFF"),
                    left + panelW - 48, y + 2, enabled[i] ? 0xFFB98AE8 : MUTED);
        }


        int reachY = top + 399;
        context.drawTextWithShadow(textRenderer, Text.literal("KILL AURA REACH"),
                left + 18, reachY, PURPLE);
        context.drawTextWithShadow(textRenderer,
                Text.literal(String.format(java.util.Locale.ROOT, "%.1f blocks", KillAuraModule.reach)),
                left + panelW - 112, reachY, TEXT);
        drawSlider(context, left + 170, left + panelW - 32, reachY + 22,
                (KillAuraModule.reach - 3.0F) / 3.0F);

        int mobToggleY = top + 352;
        context.fill(left + 18, mobToggleY, left + 32, mobToggleY + 14,
                KillAuraModule.hostileMobs ? 0xFF603C7F : 0xFF29242F);
        context.drawTextWithShadow(textRenderer, Text.literal(KillAuraModule.hostileMobs ? "✓" : "×"),
                left + 20, mobToggleY + 2, TEXT);
        context.drawTextWithShadow(textRenderer, Text.literal("TARGET HOSTILE MOBS"),
                left + 40, mobToggleY + 2, KillAuraModule.hostileMobs ? TEXT : MUTED);

        int wallToggleY = top + 375;
        context.fill(left + 18, wallToggleY, left + 32, wallToggleY + 14,
                KillAuraModule.throughWalls ? 0xFF603C7F : 0xFF29242F);
        context.drawTextWithShadow(textRenderer, Text.literal(KillAuraModule.throughWalls ? "✓" : "×"),
                left + 20, wallToggleY + 2, TEXT);
        context.drawTextWithShadow(textRenderer, Text.literal("ATTACK THROUGH WALLS (SERVER MAY BLOCK IT)"),
                left + 40, wallToggleY + 2, KillAuraModule.throughWalls ? TEXT : MUTED);

        context.drawTextWithShadow(textRenderer, Text.literal("AUTO TRAP BLOCK: " + AutoTrapModule.getBlockModeName() + "  >"),
                left + 18, top + 437, PURPLE);

        int strengthY = top + 459;
        context.drawTextWithShadow(textRenderer, Text.literal("AIM ASSIST STRENGTH"),
                left + 18, strengthY, PURPLE);
        context.drawTextWithShadow(textRenderer,
                Text.literal(String.format(java.util.Locale.ROOT, "%.0f%%", CombatAssistModule.aimStrength * 200.0F)),
                left + panelW - 72, strengthY, TEXT);
        drawSlider(context, left + 170, left + panelW - 32, strengthY + 22,
                (CombatAssistModule.aimStrength - 0.05F) / 0.45F);

        int modeY = top + 500;
        context.drawTextWithShadow(textRenderer, Text.literal("KILL AURA MODE  >  " + KillAuraModule.getModeName()
                + "   (RIGHT-CLICK TO OPEN)"), left + 18, modeY, PURPLE);
        if (killAuraModesExpanded) {
            String[] modeLabels = {"SINGLE", "SWITCH", "MULTI", "SILENT / LEGIT", "TICK / SNAP", "SILENT (LOCAL)", "LOCK VIEW", "SMOOTH"};
            for (int i = 0; i < KillAuraModule.Mode.values().length; i++) {
                int rowY = modeY + 17 + i * 21;
                boolean selected = KillAuraModule.mode == KillAuraModule.Mode.values()[i];
                context.fill(left + 18, rowY, left + panelW - 18, rowY + 19,
                        selected ? 0xD85A294B : 0xD82A2030);
                context.fill(left + 18, rowY, left + 20, rowY + 19, selected ? 0xFFFF72B6 : 0x886E5268);
                context.drawTextWithShadow(textRenderer, Text.literal(modeLabels[i]),
                        left + 28, rowY + 5, selected ? TEXT : MUTED);
            }
        }

        int spinY = top + 542;
        context.drawTextWithShadow(textRenderer, Text.literal("AUTO TRAP RANGE"), left + 18, spinY, PURPLE);
        context.drawTextWithShadow(textRenderer, Text.literal(String.format(java.util.Locale.ROOT, "%.1f blocks", AutoTrapModule.range)), left + panelW - 112, spinY, TEXT);
        drawSlider(context, left + 170, left + panelW - 32, spinY + 20, (float)((AutoTrapModule.range - 3.0) / 1.5));

        int spinSpeedY = top + 570;
        context.drawTextWithShadow(textRenderer, Text.literal("CRYSTAL PLACE DELAY"),
                left + 18, spinSpeedY, PURPLE);
        context.drawTextWithShadow(textRenderer,
                Text.literal(CrystalAuraModule.placeDelay + " ticks"),
                left + panelW - 72, spinSpeedY, TEXT);
        drawSlider(context, left + 170, left + panelW - 32, spinSpeedY + 22,
                CrystalAuraModule.placeDelay / 20.0F);
        
        int fovY = top + 600;
        context.drawTextWithShadow(textRenderer, Text.literal("CRYSTAL BREAK DELAY"), left + 18, fovY, PURPLE);
        context.drawTextWithShadow(textRenderer, Text.literal(CrystalAuraModule.breakDelay + " ticks"), left + panelW - 72, fovY, TEXT);
        drawSlider(context, left + 170, left + panelW - 32, fovY + 20, CrystalAuraModule.breakDelay / 20.0F);

        int strafeRadiusY = top + 635;
        context.drawTextWithShadow(textRenderer, Text.literal("CRYSTAL AURA RANGE"), left + 18, strafeRadiusY, PURPLE);
        context.drawTextWithShadow(textRenderer, Text.literal(String.format(java.util.Locale.ROOT, "%.1f blocks", CrystalAuraModule.range)), left + panelW - 112, strafeRadiusY, TEXT);
        drawSlider(context, left + 170, left + panelW - 32, strafeRadiusY + 20, (float)((CrystalAuraModule.range - 3.0) / 3.0));

        int strafeSpeedY = top + 670;
        context.drawTextWithShadow(textRenderer, Text.literal("STRAFE ORBIT SPEED"), left + 18, strafeSpeedY, PURPLE);
        context.drawTextWithShadow(textRenderer, Text.literal(String.format(java.util.Locale.ROOT, "%.2fx", TargetStrafeModule.speed / 0.045)), left + panelW - 72, strafeSpeedY, TEXT);
        drawSlider(context, left + 170, left + panelW - 32, strafeSpeedY + 20, (float)((TargetStrafeModule.speed - 0.01) / 0.11));

        int reverseY = top + 705;
        context.fill(left + 18, reverseY, left + 32, reverseY + 14, TargetStrafeModule.reverseDirection ? 0x66FF72B6 : 0x22000000);
        context.drawTextWithShadow(textRenderer, Text.literal(TargetStrafeModule.reverseDirection ? "✓" : "×"), left + 20, reverseY + 2, TEXT);
        context.drawTextWithShadow(textRenderer, Text.literal("REVERSE STRAFE DIRECTION"), left + 40, reverseY + 2, TargetStrafeModule.reverseDirection ? TEXT : MUTED);

        int spinModuleSpeedY = top + 327;
        context.drawTextWithShadow(textRenderer, Text.literal("AUTO TRAP DELAY"), left + 18, spinModuleSpeedY, PURPLE);
        context.drawTextWithShadow(textRenderer, Text.literal(AutoTrapModule.delayTicks + " ticks"), left + panelW - 72, spinModuleSpeedY, TEXT);
        drawSlider(context, left + 170, left + panelW - 32, spinModuleSpeedY + 14, AutoTrapModule.delayTicks / 20.0F);

        int buttonY = top + panelH - 34;
        context.fill(left + 18, buttonY - 5, left + 112, buttonY - 4, 0x55FFFFFF);
        context.fill(left + 18, buttonY + 16, left + 112, buttonY + 17, 0x33FFD0E6);
        context.drawCenteredTextWithShadow(textRenderer, Text.literal("BACK"),
                left + 65, buttonY + 1, TEXT);
        context.drawTextWithShadow(textRenderer,
                Text.literal("Use only where combat automation is permitted."),
                left + 126, buttonY + 1, MUTED);
    }

    private void drawSlider(DrawContext context, int x0, int x1, int y, float amount) {
        float clamped = Math.max(0.0F, Math.min(1.0F, amount));
        int knob = x0 + Math.round((x1 - x0) * clamped);
        context.fill(x0, y, x1, y + 1, 0x44FFFFFF);
        context.fill(x0, y, knob, y + 4, PURPLE);
        context.fill(knob - 4, y - 4, knob + 5, y + 8, 0xFFD8B8FF);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int left = panelLeft();
        int modeHeaderY = topForMode();
        if (button == 1 && mouseX >= left + 12 && mouseX <= left + panelWidth() - 12
                && mouseY >= modeHeaderY - 4 && mouseY <= modeHeaderY + 16) {
            killAuraModesExpanded = !killAuraModesExpanded;
            return true;
        }
        int top = panelTop();
        int blockModeRowY = top + 437;
        if (button == 1 && mouseX >= left + 16 && mouseX <= left + panelWidth() - 16
                && mouseY >= blockModeRowY - 4 && mouseY <= blockModeRowY + 18) {
            AutoTrapModule.cycleBuildMode(); save(); return true;
        }
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);
        int panelW = panelWidth();
        int buttonY = top + panelHeight() - 34;
        if (mouseX >= left + 18 && mouseX <= left + 112
                && mouseY >= buttonY - 5 && mouseY <= buttonY + 17) {
            client.setScreen(new Cart3rClickScreen());
            return true;
        }

        int spinModuleSpeedY = top + 327;
        int spinSliderX0 = left + 170, spinSliderX1 = left + panelW - 32;
        if (mouseY >= spinModuleSpeedY - 5 && mouseY <= spinModuleSpeedY + 25
                && mouseX >= spinSliderX0 - 8 && mouseX <= spinSliderX1 + 8) {
            draggingSpinModuleSpeed = true;
            updateSpinModuleSpeed(mouseX, spinSliderX0, spinSliderX1);
            save();
            return true;
        }

        int mobToggleY = top + 352;
        if (mouseX >= left + 16 && mouseX <= left + panelWidth() - 16
                && mouseY >= mobToggleY - 2 && mouseY <= mobToggleY + 18) {
            KillAuraModule.hostileMobs = !KillAuraModule.hostileMobs;
            save();
            return true;
        }
        int wallToggleY = top + 375;
        if (mouseX >= left + 16 && mouseX <= left + panelWidth() - 16
                && mouseY >= wallToggleY - 2 && mouseY <= wallToggleY + 18) {
            KillAuraModule.throughWalls = !KillAuraModule.throughWalls;
            save();
            return true;
        }

        int reachY = top + 399;
        int strengthY = top + 459;
        int blockModeY = top + 437;
        int modeY = top + 500;
        if (killAuraModesExpanded && mouseY >= modeY + 17 && mouseY < modeY + 17 + KillAuraModule.Mode.values().length * 21
                && mouseX >= left + 18 && mouseX <= left + panelW - 18) {
            int selectedIndex = (int)((mouseY - (modeY + 17)) / 21);
            if (selectedIndex >= 0 && selectedIndex < KillAuraModule.Mode.values().length) {
                KillAuraModule.setMode(KillAuraModule.Mode.values()[selectedIndex]);
                killAuraModesExpanded = false;
                save();
                return true;
            }
        }
        int fovY = top + 600, strafeRadiusY = top + 635, strafeSpeedY = top + 670, reverseY = top + 705;
        int sliderX0 = left + 170, sliderX1 = left + panelW - 32;
        if (mouseY >= fovY - 5 && mouseY <= fovY + 25 && mouseX >= sliderX0 - 8 && mouseX <= sliderX1 + 8) {
            draggingFov = true; updateFov(mouseX, sliderX0, sliderX1); save(); return true;
        }
        if (mouseY >= strafeRadiusY - 5 && mouseY <= strafeRadiusY + 25 && mouseX >= sliderX0 - 8 && mouseX <= sliderX1 + 8) {
            draggingStrafeRadius = true; updateStrafeRadius(mouseX, sliderX0, sliderX1); save(); return true;
        }
        if (mouseY >= strafeSpeedY - 5 && mouseY <= strafeSpeedY + 25 && mouseX >= sliderX0 - 8 && mouseX <= sliderX1 + 8) {
            draggingStrafeSpeed = true; updateStrafeSpeed(mouseX, sliderX0, sliderX1); save(); return true;
        }
        if (mouseX >= left + 16 && mouseX <= left + panelW - 16 && mouseY >= reverseY - 3 && mouseY <= reverseY + 18) {
            TargetStrafeModule.reverseDirection = !TargetStrafeModule.reverseDirection; save(); return true;
        }
        int spinY = top + 542;
        if (mouseY >= spinY - 6 && mouseY <= spinY + 26
                && mouseX >= sliderX0 - 8 && mouseX <= sliderX1 + 8) {
            draggingTrapRange = true; updateTrapRange(mouseX, sliderX0, sliderX1); save(); return true;
        }
        int spinSpeedY = top + 570;
        if (mouseY >= spinSpeedY - 7 && mouseY <= spinSpeedY + 28
                && mouseX >= sliderX0 - 8 && mouseX <= sliderX1 + 8) {
            draggingSpinSpeed = true;
            updateSpinSpeed(mouseX, sliderX0, sliderX1);
            save();
            return true;
        }
        if (mouseX >= left + 16 && mouseX <= left + panelWidth() - 16
                && mouseY >= blockModeY - 4 && mouseY <= blockModeY + 18) {
            AutoTrapModule.cycleBlockMode();
            save();
            return true;
        }

        int x0 = left + 170;
        int x1 = left + panelW - 32;
        if (mouseY >= reachY - 7 && mouseY <= reachY + 12 && mouseX >= x0 - 8 && mouseX <= x1 + 8) {
            draggingReach = true;
            updateReach(mouseX, x0, x1);
            save();
            return true;
        }
        if (mouseY >= strengthY - 7 && mouseY <= strengthY + 12 && mouseX >= x0 - 8 && mouseX <= x1 + 8) {
            draggingStrength = true;
            updateStrength(mouseX, x0, x1);
            save();
            return true;
        }

        for (int i = 0; i < MODULES.length; i++) {
            int y = top + 68 + i * 22;
            if (mouseX >= left + panelW - 118 && mouseX <= left + panelW - 58
                    && mouseY >= y - 4 && mouseY <= y + 18) {
                pendingKeybind = i;
                return true;
            }
            if (mouseX >= left + 13 && mouseX <= left + panelW - 13
                    && mouseY >= y - 4 && mouseY <= y + 18) {
                enabled[i] = !enabled[i];
                applyStates();
                save();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }


    private int topForMode() { return panelTop() + 500; }

    private void updateSpinModuleSpeed(double mouseX, int x0, int x1) {
        float amount = (float)((mouseX - x0) / (double)(x1 - x0));
        AutoTrapModule.delayTicks = Math.round(Math.max(0.0F, Math.min(1.0F, amount)) * 20.0F);
    }

    private void updateTrapRange(double mouseX, int x0, int x1) {
        float amount = (float)((mouseX - x0) / (double)(x1 - x0));
        AutoTrapModule.range = 3.0 + Math.max(0.0F, Math.min(1.0F, amount)) * 1.5;
    }

    private void updateFov(double mouseX, int x0, int x1) {
        float amount = (float)((mouseX - x0) / (double)(x1 - x0));
        CrystalAuraModule.breakDelay = Math.round(Math.max(0.0F, Math.min(1.0F, amount)) * 20.0F);
    }
    private void updateStrafeRadius(double mouseX, int x0, int x1) {
        float amount = (float)((mouseX - x0) / (double)(x1 - x0));
        CrystalAuraModule.range = 3.0 + Math.max(0.0F, Math.min(1.0F, amount)) * 3.0;
    }
    private void updateStrafeSpeed(double mouseX, int x0, int x1) {
        float amount = (float)((mouseX - x0) / (double)(x1 - x0));
        TargetStrafeModule.speed = 0.01 + Math.max(0.0F, Math.min(1.0F, amount)) * 0.11;
    }

    private void updateReach(double mouseX, int x0, int x1) {
        float amount = (float) ((mouseX - x0) / (double) (x1 - x0));
        KillAuraModule.setReach(3.0F + Math.max(0.0F, Math.min(1.0F, amount)) * 3.0F);
    }

    private void updateSpinSpeed(double mouseX, int x0, int x1) {
        float amount = (float) ((mouseX - x0) / (double) (x1 - x0));
        CrystalAuraModule.placeDelay = Math.round(Math.max(0.0F, Math.min(1.0F, amount)) * 20.0F);
    }

    private void updateStrength(double mouseX, int x0, int x1) {
        float amount = (float) ((mouseX - x0) / (double) (x1 - x0));
        CombatAssistModule.setAimStrength(0.05F + Math.max(0.0F, Math.min(1.0F, amount)) * 0.45F);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (button == 0 && draggingSpinModuleSpeed) {
            int left = panelLeft(); updateSpinModuleSpeed(mouseX, left + 170, left + panelWidth() - 32); return true;
        }
        if (button == 0 && draggingTrapRange) {
            int left = panelLeft(); updateTrapRange(mouseX, left + 170, left + panelWidth() - 32); return true;
        }
        if (button == 0 && (draggingFov || draggingStrafeRadius || draggingStrafeSpeed)) {
            int left = panelLeft(), x0 = left + 170, x1 = left + panelWidth() - 32;
            if (draggingFov) updateFov(mouseX, x0, x1);
            if (draggingStrafeRadius) updateStrafeRadius(mouseX, x0, x1);
            if (draggingStrafeSpeed) updateStrafeSpeed(mouseX, x0, x1);
            return true;
        }
        if (button == 0 && draggingSpinSpeed) {
            int left = panelLeft();
            updateSpinSpeed(mouseX, left + 170, left + panelWidth() - 32);
            return true;
        }
        if (button == 0 && (draggingReach || draggingStrength)) {
            int left = panelLeft();
            int x0 = left + 170;
            int x1 = left + panelWidth() - 32;
            if (draggingReach) updateReach(mouseX, x0, x1);
            if (draggingStrength) updateStrength(mouseX, x0, x1);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && draggingSpinModuleSpeed) { draggingSpinModuleSpeed = false; save(); return true; }
        if (button == 0 && draggingTrapRange) { draggingTrapRange = false; save(); return true; }
        if (button == 0 && (draggingFov || draggingStrafeRadius || draggingStrafeSpeed)) {
            draggingFov = draggingStrafeRadius = draggingStrafeSpeed = false;
            save(); return true;
        }
        if (button == 0 && draggingSpinSpeed) {
            draggingSpinSpeed = false;
            save();
            return true;
        }
        if (button == 0 && (draggingReach || draggingStrength)) {
            draggingReach = false;
            draggingStrength = false;
            save();
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (pendingKeybind >= 0) {
            if (keyCode == 256) { pendingKeybind = -1; return true; }
            var binding = Cart3rClient.getCombatKeyBinding(pendingKeybind);
            if (binding != null) {
                binding.setBoundKey(InputUtil.fromKeyCode(keyCode, scanCode));
                net.minecraft.client.option.KeyBinding.updateKeysByCode();
                if (client != null) client.options.write();
            }
            pendingKeybind = -1;
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
