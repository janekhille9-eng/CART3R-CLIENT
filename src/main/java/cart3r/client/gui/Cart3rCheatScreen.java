package cart3r.client.gui;

import cart3r.client.combat.CombatAssistModule;
import cart3r.client.combat.KillAuraModule;
import cart3r.client.combat.AutoTrapModule;
import cart3r.client.combat.AutoWebModule;
import cart3r.client.combat.AutoTotemModule;
import cart3r.client.combat.NoHurtSlowdownModule;
import cart3r.client.combat.SpinModule;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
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
    private static final int PURPLE = 0xFFFF5FAF;
    private static final int TEXT = 0xFFF5F0FF;
    private static final int MUTED = 0xFFE7B7CF;
    private static final int PANEL = 0xE90A0712;
    private static final String[] MODULES = {"Kill Aura", "Aim Assist", "Trigger Bot", "Auto Trap", "Auto Web", "Auto Totem", "No Hurt Slowdown", "Auto Spin"};

    private final boolean[] enabled = new boolean[MODULES.length];
    private boolean draggingReach;
    private int selectedModule = -1;
    private boolean draggingStrength;
    private boolean draggingFov;
    private boolean draggingSmoothing;
    private boolean draggingAttackSpeed;
    private boolean draggingSpinSpeed;
    private boolean draggingTrapRange;
    private boolean draggingTrapDelay;

    public Cart3rCheatScreen() {
        super(Text.literal("CART3R CLIENT - CHEAT"));
        load();
    }

    private Path configPath() {
        return FabricLoader.getInstance().getConfigDir().resolve("cart3r-cheat.properties");
    }

    /** Persist runtime toggles changed through Minecraft key bindings as well as this screen. */
    public static void saveRuntimeModuleStates() {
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
        properties.setProperty("module.no_hurt_slowdown", Boolean.toString(NoHurtSlowdownModule.enabled));
        properties.setProperty("module.auto_spin", Boolean.toString(SpinModule.enabled));
        try {
            Files.createDirectories(path.getParent());
            try (OutputStream output = Files.newOutputStream(path)) {
                properties.store(output, "CART3R CLIENT combat settings");
            }
        } catch (IOException exception) {
            System.err.println("[CART3R CLIENT] Could not save keybind CHEAT states: " + exception.getMessage());
        }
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
                enabled[6] = Boolean.parseBoolean(properties.getProperty("module.no_hurt_slowdown", "false"));
                enabled[7] = Boolean.parseBoolean(properties.getProperty("module.auto_spin", "false"));
                SpinModule.setSpeed(parseFloat(properties.getProperty("spin.speed"), 12.0F, 1.0F, 45.0F));
                SpinModule.reverse = Boolean.parseBoolean(properties.getProperty("spin.reverse", "false"));
                AutoTrapModule.blockMode = parseInt(properties.getProperty("autotrap.block_mode"), 0, 0, 3);
                AutoTrapModule.trapStyle = parseInt(properties.getProperty("autotrap.style"), 0, 0, 2);
                AutoTrapModule.setRange(parseFloat(properties.getProperty("autotrap.range"), 4.5F, 2.0F, 6.0F));
                AutoTrapModule.setPlacementDelay(parseInt(properties.getProperty("autotrap.delay"), 3, 1, 10));
                KillAuraModule.targetPlayers = Boolean.parseBoolean(properties.getProperty("killaura.target_players", "true"));
                KillAuraModule.setReach(parseFloat(properties.getProperty("killaura.reach"), 3.0F, 3.0F, 6.0F));
                KillAuraModule.hostileMobs = Boolean.parseBoolean(properties.getProperty("killaura.hostile_mobs", "true"));
                KillAuraModule.setFov(parseFloat(properties.getProperty("killaura.fov"), 180.0F, 10.0F, 360.0F));
                KillAuraModule.setRotationSmoothing(parseFloat(properties.getProperty("killaura.rotation_smoothing"), 0.35F, 0.05F, 0.45F));
                KillAuraModule.setAttackCooldownThreshold(parseFloat(properties.getProperty("killaura.attack_cooldown"), 1.0F, 0.1F, 1.0F));
                try {
                    KillAuraModule.targetPriority = KillAuraModule.TargetPriority.valueOf(
                            properties.getProperty("killaura.target_priority", "SMALLEST_ANGLE"));
                } catch (IllegalArgumentException ignored) {
                    KillAuraModule.targetPriority = KillAuraModule.TargetPriority.NEAREST;
                }
                CombatAssistModule.setAimStrength(parseFloat(properties.getProperty("aimassist.strength"), 0.22F, 0.05F, 0.5F));
                try {
                    KillAuraModule.rotationMode = KillAuraModule.RotationMode.valueOf(
                            properties.getProperty("killaura.rotation_mode", "STANDARD"));
                } catch (IllegalArgumentException ignored) {
                    KillAuraModule.rotationMode = KillAuraModule.RotationMode.STANDARD;
                }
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
        NoHurtSlowdownModule.enabled = enabled[6];
        SpinModule.enabled = enabled[7];
    }

    private void save() {
        Properties properties = new Properties();
        properties.setProperty("module.kill_aura", Boolean.toString(enabled[0]));
        properties.setProperty("module.aim_assist", Boolean.toString(enabled[1]));
        properties.setProperty("module.trigger_bot", Boolean.toString(enabled[2]));
        properties.setProperty("module.auto_trap", Boolean.toString(enabled[3]));
        properties.setProperty("module.auto_web", Boolean.toString(enabled[4]));
        properties.setProperty("module.auto_totem", Boolean.toString(enabled[5]));
        properties.setProperty("module.no_hurt_slowdown", Boolean.toString(enabled[6]));
        properties.setProperty("module.auto_spin", Boolean.toString(enabled[7]));
        properties.setProperty("spin.speed", Float.toString(SpinModule.speed));
        properties.setProperty("spin.reverse", Boolean.toString(SpinModule.reverse));
        properties.setProperty("autotrap.block_mode", Integer.toString(AutoTrapModule.blockMode));
        properties.setProperty("autotrap.style", Integer.toString(AutoTrapModule.trapStyle));
        properties.setProperty("autotrap.range", Double.toString(AutoTrapModule.range));
        properties.setProperty("autotrap.delay", Integer.toString(AutoTrapModule.placementDelay));
        properties.setProperty("killaura.target_players", Boolean.toString(KillAuraModule.targetPlayers));
        properties.setProperty("killaura.reach", Float.toString(KillAuraModule.reach));
        properties.setProperty("killaura.hostile_mobs", Boolean.toString(KillAuraModule.hostileMobs));
        properties.setProperty("killaura.fov", Float.toString(KillAuraModule.fovDegrees));
        properties.setProperty("killaura.rotation_smoothing", Float.toString(KillAuraModule.rotationSmoothing));
        properties.setProperty("killaura.attack_cooldown", Float.toString(KillAuraModule.attackCooldownThreshold));
        properties.setProperty("killaura.target_priority", KillAuraModule.targetPriority.name());
        properties.setProperty("killaura.rotation_mode", KillAuraModule.rotationMode.name());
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
        return Math.min(560, height - 24);
    }

    private int panelLeft() {
        return (width - panelWidth()) / 2;
    }

    private int panelTop() {
        return (height - panelHeight()) / 2;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        // Screen.render draws the vanilla background; it must run before our UI,
        // otherwise its final background pass paints over the entire CHEAT panel.
        super.render(context, mouseX, mouseY, delta);
        context.fill(0, 0, width, height, 0xB9000000);
        int left = panelLeft();
        int top = panelTop();
        int panelW = panelWidth();
        int panelH = panelHeight();

        context.fill(left, top, left + panelW, top + panelH, PANEL);
        context.fill(left + 3, top + 2, left + panelW - 3, top + 4, PURPLE);
        context.drawTextWithShadow(textRenderer, Text.literal("CART3R CLIENT  /  CHEAT"),
                left + 18, top + 15, 0xFFD4B2FF);
        context.drawTextWithShadow(textRenderer, Text.literal("ACTIVE MODULES"),
                left + 18, top + 43, PURPLE);

        for (int i = 0; i < MODULES.length; i++) {
            int x = left + 18;
            int y = top + 68 + i * 23;
            boolean selected = selectedModule == i;
            boolean hovered = mouseX >= x && mouseX <= left + panelW - 18
                    && mouseY >= y - 4 && mouseY <= y + 19;
            if (selected || hovered) context.fill(x - 5, y - 5, left + panelW - 13, y + 20,
                    selected ? 0x77FF5FAF : 0x33FF5FAF);
            context.drawTextWithShadow(textRenderer, Text.literal(MODULES[i]),
                    x + 2, y + 2, selected ? TEXT : MUTED);
            context.fill(left + panelW - 31, y + 5, left + panelW - 23, y + 13,
                    enabled[i] ? PURPLE : 0xFF514653);
        }

        int detailY = top + 250;
        context.fill(left + 14, detailY - 8, left + panelW - 14, detailY - 7, 0x66FF5FAF);
        if (selectedModule < 0) {
            context.drawTextWithShadow(textRenderer, Text.literal("SELECT A MODULE"),
                    left + 18, detailY + 5, PURPLE);
        } else {
            context.drawTextWithShadow(textRenderer, Text.literal(MODULES[selectedModule].toUpperCase(java.util.Locale.ROOT)),
                    left + 18, detailY + 3, PURPLE);
            context.drawTextWithShadow(textRenderer, Text.literal(enabled[selectedModule] ? "ENABLED  •  CLICK TO DISABLE" : "DISABLED  •  CLICK TO ENABLE"),
                    left + 18, detailY + 25, enabled[selectedModule] ? TEXT : MUTED);
            if (selectedModule == 0) {
                context.drawTextWithShadow(textRenderer, Text.literal("REACH"), left + 18, detailY + 55, MUTED);
                context.drawTextWithShadow(textRenderer, Text.literal(String.format(java.util.Locale.ROOT, "%.1f blocks", KillAuraModule.reach)),
                        left + panelW - 112, detailY + 55, TEXT);
                drawSlider(context, left + 18, left + panelW - 24, detailY + 78,
                        (KillAuraModule.reach - 3.0F) / 3.0F);
                context.drawTextWithShadow(textRenderer, Text.literal(
                        (KillAuraModule.targetPlayers ? "✓ PLAYERS" : "× PLAYERS") + "    " +
                        (KillAuraModule.hostileMobs ? "✓ HOSTILE MOBS" : "× HOSTILE MOBS")),
                        left + 18, detailY + 96, MUTED);
                context.drawTextWithShadow(textRenderer, Text.literal("ROTATION MODE: " + KillAuraModule.rotationMode.displayName() + "  >"),
                        left + 18, detailY + 120, TEXT);
                context.drawTextWithShadow(textRenderer, Text.literal("PRIORITY: " + KillAuraModule.targetPriority.name().replace('_', ' ') + "  >"),
                        left + 18, detailY + 144, TEXT);
                context.drawTextWithShadow(textRenderer, Text.literal("FOV: " + Math.round(KillAuraModule.fovDegrees) + "°"),
                        left + 18, detailY + 166, MUTED);
                drawSlider(context, left + 18, left + panelW - 24, detailY + 187,
                        (KillAuraModule.fovDegrees - 10.0F) / 350.0F);
                context.drawTextWithShadow(textRenderer, Text.literal("ROTATION SMOOTHING: " + Math.round(KillAuraModule.rotationSmoothing * 100) + "%"),
                        left + 18, detailY + 202, MUTED);
                drawSlider(context, left + 18, left + panelW - 24, detailY + 223,
                        (KillAuraModule.rotationSmoothing - 0.05F) / 0.40F);
                context.drawTextWithShadow(textRenderer, Text.literal("ATTACK SPEED / COOLDOWN: " + Math.round(KillAuraModule.attackCooldownThreshold * 100) + "%"),
                        left + 18, detailY + 238, MUTED);
                drawSlider(context, left + 18, left + panelW - 24, detailY + 259,
                        (KillAuraModule.attackCooldownThreshold - 0.1F) / 0.9F);
            } else if (selectedModule == 1) {
                context.drawTextWithShadow(textRenderer, Text.literal("AIM STRENGTH"), left + 18, detailY + 55, MUTED);
                context.drawTextWithShadow(textRenderer, Text.literal(String.format(java.util.Locale.ROOT, "%.0f%%", CombatAssistModule.aimStrength * 200.0F)),
                        left + panelW - 72, detailY + 55, TEXT);
                drawSlider(context, left + 18, left + panelW - 24, detailY + 78,
                        (CombatAssistModule.aimStrength - 0.05F) / 0.45F);
            } else if (selectedModule == 7) {
                context.drawTextWithShadow(textRenderer, Text.literal("SPIN SPEED"), left + 18, detailY + 55, MUTED);
                context.drawTextWithShadow(textRenderer, Text.literal(String.format(java.util.Locale.ROOT, "%.0f°/tick", SpinModule.speed)),
                        left + panelW - 88, detailY + 55, TEXT);
                drawSlider(context, left + 18, left + panelW - 24, detailY + 78,
                        (SpinModule.speed - 1.0F) / 44.0F);
                context.drawTextWithShadow(textRenderer, Text.literal("DIRECTION: " +
                        (SpinModule.reverse ? "COUNTER-CLOCKWISE" : "CLOCKWISE") + "  >"),
                        left + 18, detailY + 96, TEXT);
            } else if (selectedModule == 3) {
                context.drawTextWithShadow(textRenderer, Text.literal("TARGET RANGE"), left + 18, detailY + 55, MUTED);
                context.drawTextWithShadow(textRenderer, Text.literal(String.format(java.util.Locale.ROOT, "%.1f blocks", AutoTrapModule.range)),
                        left + panelW - 112, detailY + 55, TEXT);
                drawSlider(context, left + 18, left + panelW - 24, detailY + 78,
                        (float) ((AutoTrapModule.range - 2.0) / 4.0));
                context.drawTextWithShadow(textRenderer, Text.literal("BLOCK MODE: " + AutoTrapModule.getBlockModeName() + "  >"),
                        left + 18, detailY + 96, TEXT);
                context.drawTextWithShadow(textRenderer, Text.literal("TRAP STYLE: " + AutoTrapModule.getTrapStyleName() + "  >"),
                        left + 18, detailY + 120, TEXT);
                context.drawTextWithShadow(textRenderer, Text.literal("PLACEMENT DELAY: " + AutoTrapModule.placementDelay + " TICKS"),
                        left + 18, detailY + 144, MUTED);
                drawSlider(context, left + 18, left + panelW - 24, detailY + 166,
                        (AutoTrapModule.placementDelay - 1.0F) / 9.0F);
            } else {
                context.drawTextWithShadow(textRenderer, Text.literal("NO ADDITIONAL SETTINGS"),
                        left + 18, detailY + 58, MUTED);
            }
        }

        int buttonY = top + panelH - 34;
        context.fill(left + 18, buttonY - 5, left + 112, buttonY + 17, 0xFF392747);
        context.drawCenteredTextWithShadow(textRenderer, Text.literal("BACK"),
                left + 65, buttonY + 1, TEXT);
        context.drawTextWithShadow(textRenderer,
                Text.literal("Use only where combat automation is permitted."),
                left + 126, buttonY + 1, MUTED);
    }

    private void drawSlider(DrawContext context, int x0, int x1, int y, float amount) {
        float clamped = Math.max(0.0F, Math.min(1.0F, amount));
        int knob = x0 + Math.round((x1 - x0) * clamped);
        context.fill(x0, y, x1, y + 4, 0xFF302638);
        context.fill(x0, y, knob, y + 4, PURPLE);
        context.fill(knob - 4, y - 4, knob + 5, y + 8, 0xFFD8B8FF);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);
        int left = panelLeft();
        int top = panelTop();
        int panelW = panelWidth();
        int buttonY = top + panelHeight() - 34;
        if (mouseX >= left + 18 && mouseX <= left + 112
                && mouseY >= buttonY - 5 && mouseY <= buttonY + 17) {
            client.setScreen(new Cart3rClickScreen());
            return true;
        }

        for (int i = 0; i < MODULES.length; i++) {
            int y = top + 68 + i * 23;
            if (mouseX >= left + 13 && mouseX <= left + panelW - 13
                    && mouseY >= y - 4 && mouseY <= y + 19) {
                selectedModule = i;
                return true;
            }
        }

        int detailY = top + 250;
        if (selectedModule >= 0 && mouseX >= left + 14 && mouseX <= left + panelW - 14) {
            if (mouseY >= detailY + 18 && mouseY <= detailY + 43) {
                enabled[selectedModule] = !enabled[selectedModule];
                applyStates();
                save();
                return true;
            }
            if (selectedModule == 0) {
                if (mouseY >= detailY + 91 && mouseY <= detailY + 114) {
                    if (mouseX < left + panelW / 2) KillAuraModule.setTargetPlayers(!KillAuraModule.targetPlayers);
                    else KillAuraModule.hostileMobs = !KillAuraModule.hostileMobs;
                    save(); return true;
                }
                if (mouseY >= detailY + 115 && mouseY <= detailY + 140) {
                    KillAuraModule.cycleRotationMode(); save(); return true;
                }
                if (mouseY >= detailY + 140 && mouseY <= detailY + 163) {
                    KillAuraModule.cycleTargetPriority(); save(); return true;
                }
                int x0 = left + 18, x1 = left + panelW - 24;
                if (mouseY >= detailY + 178 && mouseY <= detailY + 196 && mouseX >= x0 - 8 && mouseX <= x1 + 8) {
                    draggingFov = true; updateFov(mouseX, x0, x1); save(); return true;
                }
                if (mouseY >= detailY + 214 && mouseY <= detailY + 232 && mouseX >= x0 - 8 && mouseX <= x1 + 8) {
                    draggingSmoothing = true; updateSmoothing(mouseX, x0, x1); save(); return true;
                }
                if (mouseY >= detailY + 252 && mouseY <= detailY + 272 && mouseX >= x0 - 8 && mouseX <= x1 + 8) {
                    draggingAttackSpeed = true; updateAttackSpeed(mouseX, x0, x1); save(); return true;
                }
                if (mouseY >= detailY + 70 && mouseY <= detailY + 88 && mouseX >= x0 - 8 && mouseX <= x1 + 8) {
                    draggingReach = true; updateReach(mouseX, x0, x1); save(); return true;
                }
            } else if (selectedModule == 7) {
                if (mouseY >= detailY + 91 && mouseY <= detailY + 114) {
                    SpinModule.reverse = !SpinModule.reverse;
                    save();
                    return true;
                }
                int x0 = left + 18, x1 = left + panelW - 24;
                if (mouseY >= detailY + 70 && mouseY <= detailY + 88 && mouseX >= x0 - 8 && mouseX <= x1 + 8) {
                    draggingSpinSpeed = true;
                    updateSpinSpeed(mouseX, x0, x1);
                    save();
                    return true;
                }
            } else if (selectedModule == 1) {
                int x0 = left + 18, x1 = left + panelW - 24;
                if (mouseY >= detailY + 70 && mouseY <= detailY + 88 && mouseX >= x0 - 8 && mouseX <= x1 + 8) {
                    draggingStrength = true; updateStrength(mouseX, x0, x1); save(); return true;
                }
            } else if (selectedModule == 3) {
                int x0 = left + 18, x1 = left + panelW - 24;
                if (mouseY >= detailY + 70 && mouseY <= detailY + 88 && mouseX >= x0 - 8 && mouseX <= x1 + 8) {
                    draggingTrapRange = true; updateTrapRange(mouseX, x0, x1); save(); return true;
                }
                if (mouseY >= detailY + 91 && mouseY <= detailY + 114) {
                    AutoTrapModule.cycleBlockMode(); save(); return true;
                }
                if (mouseY >= detailY + 115 && mouseY <= detailY + 140) {
                    AutoTrapModule.cycleTrapStyle(); save(); return true;
                }
                if (mouseY >= detailY + 158 && mouseY <= detailY + 176 && mouseX >= x0 - 8 && mouseX <= x1 + 8) {
                    draggingTrapDelay = true; updateTrapDelay(mouseX, x0, x1); save(); return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void updateFov(double mouseX, int x0, int x1) {
        float amount = (float) ((mouseX - x0) / (double) (x1 - x0));
        KillAuraModule.setFov(10.0F + Math.max(0.0F, Math.min(1.0F, amount)) * 350.0F);
    }

    private void updateAttackSpeed(double mouseX, int x0, int x1) {
        float amount = (float) ((mouseX - x0) / (double) (x1 - x0));
        KillAuraModule.setAttackCooldownThreshold(0.1F + Math.max(0.0F, Math.min(1.0F, amount)) * 0.9F);
    }

    private void updateSmoothing(double mouseX, int x0, int x1) {
        float amount = (float) ((mouseX - x0) / (double) (x1 - x0));
        KillAuraModule.setRotationSmoothing(0.05F + Math.max(0.0F, Math.min(1.0F, amount)) * 0.40F);
    }

    private void updateReach(double mouseX, int x0, int x1) {
        float amount = (float) ((mouseX - x0) / (double) (x1 - x0));
        KillAuraModule.setReach(3.0F + Math.max(0.0F, Math.min(1.0F, amount)) * 3.0F);
    }

    private void updateSpinSpeed(double mouseX, int x0, int x1) {
        float amount = (float) ((mouseX - x0) / (double) (x1 - x0));
        SpinModule.setSpeed(1.0F + Math.max(0.0F, Math.min(1.0F, amount)) * 44.0F);
    }

    private void updateTrapRange(double mouseX, int x0, int x1) {
        float amount = (float) ((mouseX - x0) / (double) (x1 - x0));
        AutoTrapModule.setRange(2.0 + Math.max(0.0F, Math.min(1.0F, amount)) * 4.0);
    }

    private void updateTrapDelay(double mouseX, int x0, int x1) {
        float amount = (float) ((mouseX - x0) / (double) (x1 - x0));
        AutoTrapModule.setPlacementDelay(1 + Math.round(Math.max(0.0F, Math.min(1.0F, amount)) * 9.0F));
    }

    private void updateStrength(double mouseX, int x0, int x1) {
        float amount = (float) ((mouseX - x0) / (double) (x1 - x0));
        CombatAssistModule.setAimStrength(0.05F + Math.max(0.0F, Math.min(1.0F, amount)) * 0.45F);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (button == 0 && (draggingReach || draggingStrength || draggingFov || draggingSmoothing || draggingAttackSpeed || draggingSpinSpeed || draggingTrapRange || draggingTrapDelay)) {
            int left = panelLeft();
            int x0 = left + 18;
            int x1 = left + panelWidth() - 24;
            if (draggingReach) updateReach(mouseX, x0, x1);
            if (draggingStrength) updateStrength(mouseX, x0, x1);
            if (draggingFov) updateFov(mouseX, x0, x1);
            if (draggingSmoothing) updateSmoothing(mouseX, x0, x1);
            if (draggingAttackSpeed) updateAttackSpeed(mouseX, x0, x1);
            if (draggingSpinSpeed) updateSpinSpeed(mouseX, x0, x1);
            if (draggingTrapRange) updateTrapRange(mouseX, x0, x1);
            if (draggingTrapDelay) updateTrapDelay(mouseX, x0, x1);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && (draggingReach || draggingStrength || draggingFov || draggingSmoothing || draggingAttackSpeed || draggingSpinSpeed || draggingTrapRange || draggingTrapDelay)) {
            draggingReach = false;
            draggingStrength = false;
            draggingFov = false;
            draggingSmoothing = false;
            draggingAttackSpeed = false;
            draggingSpinSpeed = false;
            draggingTrapRange = false;
            draggingTrapDelay = false;
            save();
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
