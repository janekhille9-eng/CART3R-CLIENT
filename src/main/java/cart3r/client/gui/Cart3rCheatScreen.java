package cart3r.client.gui;

import cart3r.client.combat.CombatAssistModule;
import cart3r.client.combat.KillAuraModule;
import cart3r.client.combat.SpinModule;
import cart3r.client.combat.NoSlowdownModule;
import cart3r.client.combat.AutoTrapModule;
import cart3r.client.combat.AutoWebModule;
import cart3r.client.combat.AutoTotemModule;
import cart3r.client.Cart3rClient;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;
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
    private static final int PURPLE = 0xFFFF72B6;
    private static final int TEXT = 0xFFF5F0FF;
    private static final int MUTED = 0xFFE45A9D;
    private static final int PANEL = 0xF20D0A18;
    private static final String[] MODULES = {"Kill Aura", "Aim Assist", "Trigger Bot", "Auto Trap", "Auto Web", "Auto Totem", "Spin", "No Slowdown"};
    private static final String[] DESCRIPTIONS = {
            "Attacks visible players and hostile mobs in the selected range.",
            "Gently adjusts your view toward a nearby visible target.",
            "Attacks a living target already under your crosshair.",
            "Builds an enclosure using the selected solid block material.",
            "Places cobwebs around a nearby player.",
            "Moves a hotbar totem into your offhand when available.",
            "Removes the vanilla item-use movement slowdown."
    };

    private final boolean[] enabled = new boolean[MODULES.length];
    private boolean draggingReach;
    private boolean draggingStrength;
    private boolean draggingSmoothing;
    private boolean draggingSpinSpeed;
    private boolean draggingTrapSpeed;
    private boolean rotationModeDropdownOpen;
    private int listeningForBind = -1;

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
                enabled[6] = Boolean.parseBoolean(properties.getProperty("module.spin", "false"));
                enabled[7] = Boolean.parseBoolean(properties.getProperty("module.no_slowdown", "false"));
                AutoTrapModule.blockMode = parseInt(properties.getProperty("autotrap.block_mode"), 0, 0, 3);
                AutoTrapModule.buildMode = parseInt(properties.getProperty("autotrap.build_mode"), 0, 0, 1);
                AutoTrapModule.buildDelayTicks = parseInt(properties.getProperty("autotrap.build_delay"), 3, 1, 10);
                KillAuraModule.setReach(parseFloat(properties.getProperty("killaura.reach"), 3.0F, 3.0F, 6.0F));
                KillAuraModule.hostileMobs = Boolean.parseBoolean(properties.getProperty("killaura.hostile_mobs", "true"));
                CombatAssistModule.setAimStrength(parseFloat(properties.getProperty("aimassist.strength"), 0.22F, 0.05F, 0.5F));
                KillAuraModule.throughWalls = Boolean.parseBoolean(properties.getProperty("killaura.through_walls", "false"));
                KillAuraModule.setRotationSmoothing(parseFloat(properties.getProperty("killaura.rotation_smoothing"), 0.18F, 0.02F, 1.0F));
                SpinModule.setSpeed(parseFloat(properties.getProperty("spin.speed"), 12.0F, 1.0F, 45.0F));
                try {
                    KillAuraModule.rotationMode = KillAuraModule.RotationMode.valueOf(
                            properties.getProperty("killaura.rotation_mode", "SNAP"));
                } catch (IllegalArgumentException ignored) {
                    KillAuraModule.rotationMode = KillAuraModule.RotationMode.SNAP;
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
        SpinModule.enabled = enabled[6];
        NoSlowdownModule.enabled = enabled[7];
    }

    private void save() {
        Properties properties = new Properties();
        properties.setProperty("module.kill_aura", Boolean.toString(enabled[0]));
        properties.setProperty("module.aim_assist", Boolean.toString(enabled[1]));
        properties.setProperty("module.trigger_bot", Boolean.toString(enabled[2]));
        properties.setProperty("module.auto_trap", Boolean.toString(enabled[3]));
        properties.setProperty("module.auto_web", Boolean.toString(enabled[4]));
        properties.setProperty("module.auto_totem", Boolean.toString(enabled[5]));
        properties.setProperty("module.spin", Boolean.toString(enabled[6]));
        properties.setProperty("module.no_slowdown", Boolean.toString(enabled[7]));
        properties.setProperty("autotrap.block_mode", Integer.toString(AutoTrapModule.blockMode));
        properties.setProperty("autotrap.build_mode", Integer.toString(AutoTrapModule.buildMode));
        properties.setProperty("autotrap.build_delay", Integer.toString(AutoTrapModule.buildDelayTicks));
        properties.setProperty("killaura.reach", Float.toString(KillAuraModule.reach));
        properties.setProperty("killaura.hostile_mobs", Boolean.toString(KillAuraModule.hostileMobs));
        properties.setProperty("killaura.through_walls", Boolean.toString(KillAuraModule.throughWalls));
        properties.setProperty("killaura.rotation_mode", KillAuraModule.rotationMode.name());
        properties.setProperty("killaura.rotation_smoothing", Float.toString(KillAuraModule.rotationSmoothing));
        properties.setProperty("spin.speed", Float.toString(SpinModule.speed));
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
        return Math.min(620, height - 24);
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
                left + 18, top + 15, 0xFFFFB8D8);
        context.drawTextWithShadow(textRenderer, Text.literal("ACTIVE MODULES"),
                left + 18, top + 43, PURPLE);

        for (int i = 0; i < MODULES.length; i++) {
            int x = left + 18;
            int y = top + 68 + i * 30;
            boolean hovered = mouseX >= x && mouseX <= left + panelW - 18
                    && mouseY >= y - 5 && mouseY <= y + 30;
            if (hovered) context.fill(x - 5, y - 5, left + panelW - 13, y + 31, 0x55B93C7F);
            context.fill(x, y, x + 14, y + 14, enabled[i] ? 0xFFB83D7E : 0xFF29242F);
            context.drawTextWithShadow(textRenderer, Text.literal(enabled[i] ? "✓" : "×"),
                    x + 2, y + 2, TEXT);
            context.drawTextWithShadow(textRenderer, Text.literal(MODULES[i]),
                    x + 24, y, enabled[i] ? TEXT : MUTED);
            context.drawTextWithShadow(textRenderer, Text.literal(enabled[i] ? "ON" : "OFF"),
                    left + panelW - 48, y + 2, enabled[i] ? 0xFFFF9BCB : MUTED);
            var moduleKey = Cart3rClient.getCombatModuleKey(i);
            if (moduleKey != null) {
                String bindLabel = listeningForBind == i ? "[ PRESS KEY ]"
                        : "[" + moduleKey.getBoundKeyLocalizedText().getString() + "]";
                context.fill(left + panelW - 116, y - 3, left + panelW - 16, y + 17,
                        listeningForBind == i ? 0xFF9B3269 : 0xAA29212F);
                context.drawCenteredTextWithShadow(textRenderer, Text.literal(bindLabel),
                        left + panelW - 66, y + 1, listeningForBind == i ? 0xFFFFFFFF : 0xFFFFB8E8);
            }
        }

        int reachY = top + 392;
        context.drawTextWithShadow(textRenderer, Text.literal("KILL AURA REACH"),
                left + 18, reachY, PURPLE);
        context.drawTextWithShadow(textRenderer,
                Text.literal(String.format(java.util.Locale.ROOT, "%.1f blocks", KillAuraModule.reach)),
                left + panelW - 112, reachY, TEXT);
        drawSlider(context, left + 170, left + panelW - 32, reachY + 22,
                (KillAuraModule.reach - 3.0F) / 3.0F);

        int smoothingY = top + 416;
        context.drawTextWithShadow(textRenderer, Text.literal("ROTATION SMOOTHING"),
                left + 18, smoothingY, PURPLE);
        context.drawTextWithShadow(textRenderer,
                Text.literal(String.format(java.util.Locale.ROOT, "%.0f%%", KillAuraModule.rotationSmoothing * 100.0F)),
                left + panelW - 72, smoothingY, TEXT);
        drawSlider(context, left + 170, left + panelW - 32, smoothingY + 22,
                (KillAuraModule.rotationSmoothing - 0.02F) / 0.98F);

        int spinSpeedY = top + 440;
        context.drawTextWithShadow(textRenderer, Text.literal("SPIN SPEED"),
                left + 18, spinSpeedY, PURPLE);
        context.drawTextWithShadow(textRenderer,
                Text.literal(String.format(java.util.Locale.ROOT, "%.0f°/tick", SpinModule.speed)),
                left + panelW - 88, spinSpeedY, TEXT);
        drawSlider(context, left + 170, left + panelW - 32, spinSpeedY + 22,
                (SpinModule.speed - 1.0F) / 44.0F);

        context.drawTextWithShadow(textRenderer,
                Text.literal("KILL AURA MODE: " + KillAuraModule.getRotationModeName() + "  >"),
                left + 18, top + 326, PURPLE);

        int mobToggleY = top + 344;
        context.fill(left + 18, mobToggleY, left + 32, mobToggleY + 14,
                KillAuraModule.hostileMobs ? 0xFF603C7F : 0xFF29242F);
        context.drawTextWithShadow(textRenderer, Text.literal(KillAuraModule.hostileMobs ? "✓" : "×"),
                left + 20, mobToggleY + 2, TEXT);
        context.drawTextWithShadow(textRenderer, Text.literal("TARGET HOSTILE MOBS"),
                left + 40, mobToggleY + 2, KillAuraModule.hostileMobs ? TEXT : MUTED);

        int wallToggleY = top + 368;
        context.fill(left + 18, wallToggleY, left + 32, wallToggleY + 14,
                KillAuraModule.throughWalls ? 0xFF603C7F : 0xFF29242F);
        context.drawTextWithShadow(textRenderer, Text.literal(KillAuraModule.throughWalls ? "✓" : "×"),
                left + 20, wallToggleY + 2, TEXT);
        context.drawTextWithShadow(textRenderer, Text.literal("ATTACK THROUGH WALLS (SERVER MAY BLOCK IT)"),
                left + 40, wallToggleY + 2, KillAuraModule.throughWalls ? TEXT : MUTED);

        context.drawTextWithShadow(textRenderer, Text.literal("AUTO TRAP BLOCK: " + AutoTrapModule.getBlockModeName() + "  >"),
                left + 18, top + 464, PURPLE);
        context.drawTextWithShadow(textRenderer, Text.literal("AUTO TRAP MODE: " + AutoTrapModule.getBuildModeName() + "  >"),
                left + 18, top + 530, PURPLE);
        int trapSpeedY = top + 556;
        context.drawTextWithShadow(textRenderer, Text.literal("BUILD SPEED"),
                left + 18, trapSpeedY, PURPLE);
        context.drawTextWithShadow(textRenderer,
                Text.literal(AutoTrapModule.buildDelayTicks + " TICK DELAY"),
                left + panelW - 112, trapSpeedY, TEXT);
        drawSlider(context, left + 170, left + panelW - 32, trapSpeedY + 22,
                (10.0F - AutoTrapModule.buildDelayTicks) / 9.0F);

        int strengthY = top + 488;
        context.drawTextWithShadow(textRenderer, Text.literal("AIM ASSIST STRENGTH"),
                left + 18, strengthY, PURPLE);
        context.drawTextWithShadow(textRenderer,
                Text.literal(String.format(java.util.Locale.ROOT, "%.0f%%", CombatAssistModule.aimStrength * 200.0F)),
                left + panelW - 72, strengthY, TEXT);
        drawSlider(context, left + 170, left + panelW - 32, strengthY + 22,
                (CombatAssistModule.aimStrength - 0.05F) / 0.45F);

        if (rotationModeDropdownOpen) {
            String[] modes = {"NONE", "SNAP", "STRAFE / MOVEFIX", "RANDOM / NOISE", "PACKET / BLATANT"};
            int menuX = left + panelW - 206;
            int menuY = top + 350;
            context.fill(menuX, menuY, menuX + 188, menuY + modes.length * 20 + 4, 0xF20D0A18);
            context.fill(menuX, menuY, menuX + 188, menuY + 2, PURPLE);
            for (int i = 0; i < modes.length; i++) {
                boolean selected = i == KillAuraModule.rotationMode.ordinal();
                boolean unavailable = i == KillAuraModule.RotationMode.PACKET_BLATANT.ordinal();
                int rowY = menuY + 4 + i * 20;
                if (selected) context.fill(menuX + 2, rowY, menuX + 186, rowY + 19, 0x775F2445);
                context.drawTextWithShadow(textRenderer, Text.literal(modes[i]),
                        menuX + 8, rowY + 5, unavailable ? MUTED : (selected ? 0xFFFFB8E8 : TEXT));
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
        context.fill(knob - 4, y - 4, knob + 5, y + 8, 0xFFFFB8D8);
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

        int modeY = top + 326;
        int modeMenuX = left + panelWidth() - 206;
        int modeMenuY = top + 350;
        if (rotationModeDropdownOpen) {
            if (mouseX >= modeMenuX && mouseX <= modeMenuX + 188
                    && mouseY >= modeMenuY + 4 && mouseY < modeMenuY + 4 + 5 * 20) {
                int selected = (int) ((mouseY - modeMenuY - 4) / 20);
                if (selected >= 0 && selected < KillAuraModule.RotationMode.PACKET_BLATANT.ordinal()) {
                    KillAuraModule.rotationMode = KillAuraModule.RotationMode.values()[selected];
                    save();
                }
                rotationModeDropdownOpen = false;
                return true;
            }
            rotationModeDropdownOpen = false;
        }
        if (mouseX >= left + 16 && mouseX <= left + panelWidth() - 16
                && mouseY >= modeY - 3 && mouseY <= modeY + 17) {
            rotationModeDropdownOpen = true;
            return true;
        }

        int mobToggleY = top + 344;
        if (mouseX >= left + 16 && mouseX <= left + panelWidth() - 16
                && mouseY >= mobToggleY - 2 && mouseY <= mobToggleY + 18) {
            KillAuraModule.hostileMobs = !KillAuraModule.hostileMobs;
            save();
            return true;
        }
        int wallToggleY = top + 368;
        if (mouseX >= left + 16 && mouseX <= left + panelWidth() - 16
                && mouseY >= wallToggleY - 2 && mouseY <= wallToggleY + 18) {
            KillAuraModule.throughWalls = !KillAuraModule.throughWalls;
            save();
            return true;
        }

        int reachY = top + 392;
        int smoothingY = top + 416;
        int strengthY = top + 488;
        int trapSpeedY = top + 548;
        int spinSpeedY = top + 440;
        int blockModeY = top + 464;
        if (mouseX >= left + 16 && mouseX <= left + panelWidth() - 16
                && mouseY >= blockModeY - 4 && mouseY <= blockModeY + 18) {
            AutoTrapModule.cycleBlockMode();
            save();
            return true;
        }
        int trapModeY = top + 530;
        if (mouseX >= left + 16 && mouseX <= left + panelWidth() - 16
                && mouseY >= trapModeY - 4 && mouseY <= trapModeY + 18) {
            AutoTrapModule.cycleBuildMode();
            save();
            return true;
        }

        int x0 = left + 170;
        int x1 = left + panelW - 32;
        if (mouseY >= reachY + 14 && mouseY <= reachY + 30 && mouseX >= x0 - 8 && mouseX <= x1 + 8) {
            draggingReach = true;
            updateReach(mouseX, x0, x1);
            save();
            return true;
        }
        if (mouseY >= smoothingY + 14 && mouseY <= smoothingY + 30 && mouseX >= x0 - 8 && mouseX <= x1 + 8) {
            draggingSmoothing = true;
            updateSmoothing(mouseX, x0, x1);
            save();
            return true;
        }
        if (mouseY >= spinSpeedY + 14 && mouseY <= spinSpeedY + 30 && mouseX >= x0 - 8 && mouseX <= x1 + 8) {
            draggingSpinSpeed = true;
            updateSpinSpeed(mouseX, x0, x1);
            save();
            return true;
        }
        if (mouseY >= strengthY + 14 && mouseY <= strengthY + 30 && mouseX >= x0 - 8 && mouseX <= x1 + 8) {
            draggingStrength = true;
            updateStrength(mouseX, x0, x1);
            save();
            return true;
        }
        if (mouseY >= trapSpeedY + 14 && mouseY <= trapSpeedY + 30
                && mouseX >= x0 - 8 && mouseX <= x1 + 8) {
            draggingTrapSpeed = true;
            updateTrapSpeed(mouseX, x0, x1);
            save();
            return true;
        }

        for (int i = 0; i < MODULES.length; i++) {
            int y = top + 68 + i * 36;
            if (Cart3rClient.getCombatModuleKey(i) != null && mouseX >= left + panelW - 120 && mouseX <= left + panelW - 12
                    && mouseY >= y - 5 && mouseY <= y + 20) {
                listeningForBind = i;
                return true;
            }
            if (mouseX >= left + 13 && mouseX < left + panelW - (Cart3rClient.getCombatModuleKey(i) == null ? 12 : 124)
                    && mouseY >= y - 5 && mouseY <= y + 31) {
                enabled[i] = !enabled[i];
                applyStates();
                save();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }


    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (listeningForBind >= 0) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                listeningForBind = -1;
                return true;
            }
            InputUtil.Key key = keyCode == GLFW.GLFW_KEY_BACKSPACE
                    ? InputUtil.UNKNOWN_KEY : InputUtil.fromKeyCode(keyCode, scanCode);
            Cart3rClient.setCombatModuleKey(listeningForBind, key);
            listeningForBind = -1;
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void updateReach(double mouseX, int x0, int x1) {
        float amount = (float) ((mouseX - x0) / (double) (x1 - x0));
        KillAuraModule.setReach(3.0F + Math.max(0.0F, Math.min(1.0F, amount)) * 3.0F);
    }

    private void updateSmoothing(double mouseX, int x0, int x1) {
        float amount = (float) ((mouseX - x0) / (double) (x1 - x0));
        KillAuraModule.setRotationSmoothing(0.02F + Math.max(0.0F, Math.min(1.0F, amount)) * 0.98F);
    }

    private void updateSpinSpeed(double mouseX, int x0, int x1) {
        float amount = (float) ((mouseX - x0) / (double) (x1 - x0));
        SpinModule.setSpeed(1.0F + Math.max(0.0F, Math.min(1.0F, amount)) * 44.0F);
    }

    private void updateStrength(double mouseX, int x0, int x1) {
        float amount = (float) ((mouseX - x0) / (double) (x1 - x0));
        CombatAssistModule.setAimStrength(0.05F + Math.max(0.0F, Math.min(1.0F, amount)) * 0.45F);
    }

    private void updateTrapSpeed(double mouseX, int x0, int x1) {
        float amount = (float) ((mouseX - x0) / (double) (x1 - x0));
        amount = Math.max(0.0F, Math.min(1.0F, amount));
        AutoTrapModule.buildDelayTicks = 10 - Math.round(amount * 9.0F);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (button == 0 && (draggingReach || draggingStrength || draggingSmoothing || draggingSpinSpeed || draggingTrapSpeed)) {
            int left = panelLeft();
            int x0 = left + 170;
            int x1 = left + panelWidth() - 32;
            if (draggingReach) updateReach(mouseX, x0, x1);
            if (draggingStrength) updateStrength(mouseX, x0, x1);
            if (draggingSmoothing) updateSmoothing(mouseX, x0, x1);
            if (draggingSpinSpeed) updateSpinSpeed(mouseX, x0, x1);
            if (draggingTrapSpeed) updateTrapSpeed(mouseX, x0, x1);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && (draggingReach || draggingStrength || draggingSmoothing || draggingSpinSpeed || draggingTrapSpeed)) {
            draggingReach = false;
            draggingStrength = false;
            draggingSmoothing = false;
            draggingSpinSpeed = false;
            draggingTrapSpeed = false;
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
