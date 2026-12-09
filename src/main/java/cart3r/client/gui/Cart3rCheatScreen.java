package cart3r.client.gui;

import net.fabricmc.loader.api.FabricLoader;
import cart3r.client.combat.KillAuraModule;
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
 * Combat-module configuration page. The switches are persisted as user
 * preferences; Kill Aura is connected to its client tick handler.
 */
public final class Cart3rCheatScreen extends Screen {
    private static final int PURPLE = 0xFF9B62D5;
    private static final int TEXT = 0xFFF5F0FF;
    private static final int MUTED = 0xFFB9AFC5;
    private static final String[] MODULES = {
            "Kill Aura", "Trigger Bot", "Aim Assist", "Auto Totem", "Hover Totem",
            "Velocity", "Criticals", "Back Track", "Fake Lag", "Silent Hitboxes",
            "Shield Drainer", "Knockback Delay", "Trident Boost", "Auto Crystal",
            "Air Anchor", "Crystal Optimizer"
    };
    private final boolean[] enabled = new boolean[MODULES.length];
    private boolean draggingReach;

    public Cart3rCheatScreen() {
        super(Text.literal("CART3R CLIENT - CHEAT"));
        load();
    }

    private Path configPath() {
        return FabricLoader.getInstance().getConfigDir().resolve("cart3r-cheat.properties");
    }

    private void load() {
        Path path = configPath();
        if (!Files.isRegularFile(path)) return;
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(path)) {
            p.load(in);
            for (int i = 0; i < MODULES.length; i++) {
                enabled[i] = Boolean.parseBoolean(p.getProperty("module." + key(MODULES[i]), "false"));
            }
            KillAuraModule.enabled = enabled[0];
            KillAuraModule.setReach(parseReach(p.getProperty("killaura.reach"), 3.0F));
        } catch (IOException ex) {
            System.err.println("[CART3R CLIENT] Could not load CHEAT settings: " + ex.getMessage());
        }
    }

    private void save() {
        Properties p = new Properties();
        for (int i = 0; i < MODULES.length; i++) {
            p.setProperty("module." + key(MODULES[i]), Boolean.toString(enabled[i]));
        }
        p.setProperty("killaura.reach", Float.toString(KillAuraModule.reach));
        try {
            Files.createDirectories(configPath().getParent());
            try (OutputStream out = Files.newOutputStream(configPath())) {
                p.store(out, "CART3R CLIENT combat module preferences");
            }
        } catch (IOException ex) {
            System.err.println("[CART3R CLIENT] Could not save CHEAT settings: " + ex.getMessage());
        }
    }

    private static float parseReach(String value, float fallback) {
        try {
            float parsed = Float.parseFloat(value);
            return Float.isFinite(parsed) ? Math.max(3.0F, Math.min(6.0F, parsed)) : fallback;
        } catch (RuntimeException ignored) {
            return fallback;
        }
    }

    private static String key(String label) {
        return label.toLowerCase(java.util.Locale.ROOT).replace(' ', '_');
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.fill(0, 0, width, height, 0xB9000000);
        int panelW = Math.min(560, width - 24);
        int panelH = Math.min(480, height - 24);
        int left = (width - panelW) / 2;
        int top = (height - panelH) / 2;

        context.fill(left, top, left + panelW, top + panelH, 0xF20D0A18);
        context.fill(left + 3, top + 2, left + panelW - 3, top + 4, PURPLE);
        context.drawTextWithShadow(textRenderer, Text.literal("CART3R CLIENT  /  CHEAT"), left + 18, top + 14, 0xFFD4B2FF);
        context.drawTextWithShadow(textRenderer, Text.literal("MODULES"), left + 18, top + 42, PURPLE);

        int colW = (panelW - 48) / 2;
        for (int i = 0; i < MODULES.length; i++) {
            int col = i / 8;
            int row = i % 8;
            int x = left + 18 + col * (colW + 12);
            int y = top + 66 + row * 34;
            boolean hover = mouseX >= x && mouseX <= x + colW && mouseY >= y - 5 && mouseY <= y + 22;
            if (hover) context.fill(x - 5, y - 5, x + colW, y + 22, 0x559B62D5);
            context.fill(x, y, x + 13, y + 13, enabled[i] ? 0xFF603C7F : 0xFF29242F);
            context.drawTextWithShadow(textRenderer, Text.literal(enabled[i] ? "✓" : "×"), x + 2, y + 2, TEXT);
            context.drawTextWithShadow(textRenderer, Text.literal(MODULES[i]), x + 22, y + 2,
                    enabled[i] ? TEXT : MUTED);
            context.drawTextWithShadow(textRenderer, Text.literal(enabled[i] ? "ON" : "OFF"),
                    x + colW - 28, y + 2, enabled[i] ? 0xFFB98AE8 : MUTED);
        }

        int sliderY = top + 350;
        context.drawTextWithShadow(textRenderer, Text.literal("KILL AURA REACH"), left + 18, sliderY, PURPLE);
        context.drawTextWithShadow(textRenderer, Text.literal(String.format(java.util.Locale.ROOT, "%.1f blocks", KillAuraModule.reach)), left + panelW - 112, sliderY, TEXT);
        int sx0 = left + 170, sx1 = left + panelW - 32, sy = sliderY + 19;
        int sknob = sx0 + Math.round((sx1 - sx0) * (KillAuraModule.reach - 3.0F) / 3.0F);
        context.fill(sx0, sy, sx1, sy + 4, 0xFF302638);
        context.fill(sx0, sy, sknob, sy + 4, PURPLE);
        context.fill(sknob - 4, sy - 4, sknob + 5, sy + 8, 0xFFD8B8FF);
        context.drawTextWithShadow(textRenderer, Text.literal("3.0"), sx0, sy + 10, MUTED);
        context.drawTextWithShadow(textRenderer, Text.literal("6.0"), sx1 - 16, sy + 10, MUTED);
        int buttonY = top + panelH - 34;
        context.fill(left + 18, buttonY - 5, left + 112, buttonY + 17, 0xFF392747);
        context.drawCenteredTextWithShadow(textRenderer, Text.literal("BACK"), left + 65, buttonY + 1, TEXT);
        context.drawTextWithShadow(textRenderer,
                Text.literal("Kill Aura works when enabled; other switches are preferences only."),
                left + 126, buttonY + 1, MUTED);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);
        int panelW = Math.min(560, width - 24);
        int panelH = Math.min(480, height - 24);
        int left = (width - panelW) / 2;
        int top = (height - panelH) / 2;
        int buttonY = top + panelH - 34;
        if (mouseX >= left + 18 && mouseX <= left + 112
                && mouseY >= buttonY - 5 && mouseY <= buttonY + 17) {
            client.setScreen(new Cart3rClickScreen());
            return true;
        }

package cart3r.client.gui;

import net.fabricmc.loader.api.FabricLoader;
import cart3r.client.combat.KillAuraModule;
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
 * Combat-module configuration page. The switches are persisted as user
 * preferences; gameplay handlers are intentionally separate from this UI.
 */
public final class Cart3rCheatScreen extends Screen {
    private static final int PURPLE = 0xFF9B62D5;
    private static final int TEXT = 0xFFF5F0FF;
    private static final int MUTED = 0xFFB9AFC5;
    private static final String[] MODULES = {
            "Kill Aura", "Trigger Bot", "Aim Assist", "Auto Totem", "Hover Totem",
            "Velocity", "Criticals", "Back Track", "Fake Lag", "Silent Hitboxes",
            "Shield Drainer", "Knockback Delay", "Trident Boost", "Auto Crystal",
            "Air Anchor", "Crystal Optimizer"
    };
    private final boolean[] enabled = new boolean[MODULES.length];
    private boolean draggingReach;

    public Cart3rCheatScreen() {
        super(Text.literal("CART3R CLIENT - CHEAT"));
        load();
    }

    private Path configPath() {
        return FabricLoader.getInstance().getConfigDir().resolve("cart3r-cheat.properties");
    }

    private void load() {
        Path path = configPath();
        if (!Files.isRegularFile(path)) return;
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(path)) {
            p.load(in);
            for (int i = 0; i < MODULES.length; i++) {
                enabled[i] = Boolean.parseBoolean(p.getProperty("module." + key(MODULES[i]), "false"));
            }
            KillAuraModule.enabled = enabled[0];
            KillAuraModule.setReach(parseReach(p.getProperty("killaura.reach"), 3.0F));
        } catch (IOException ex) {
            System.err.println("[CART3R CLIENT] Could not load CHEAT settings: " + ex.getMessage());
        }
    }

    private void save() {
        Properties p = new Properties();
        for (int i = 0; i < MODULES.length; i++) {
            p.setProperty("module." + key(MODULES[i]), Boolean.toString(enabled[i]));
        }
        p.setProperty("killaura.reach", Float.toString(KillAuraModule.reach));
        try {
            Files.createDirectories(configPath().getParent());
            try (OutputStream out = Files.newOutputStream(configPath())) {
                p.store(out, "CART3R CLIENT combat module preferences");
            }
        } catch (IOException ex) {
            System.err.println("[CART3R CLIENT] Could not save CHEAT settings: " + ex.getMessage());
        }
    }

    private static float parseReach(String value, float fallback) {
        try { return Float.parseFloat(value); } catch (RuntimeException ignored) { return fallback; }
    }

    private static String key(String label) {
        return label.toLowerCase(java.util.Locale.ROOT).replace(' ', '_');
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.fill(0, 0, width, height, 0xB9000000);
        int panelW = Math.min(560, width - 24);
        int panelH = Math.min(480, height - 24);
        int left = (width - panelW) / 2;
        int top = (height - panelH) / 2;

        context.fill(left, top, left + panelW, top + panelH, 0xF20D0A18);
        context.fill(left + 3, top + 2, left + panelW - 3, top + 4, PURPLE);
        context.drawTextWithShadow(textRenderer, Text.literal("CART3R CLIENT  /  CHEAT"), left + 18, top + 14, 0xFFD4B2FF);
        context.drawTextWithShadow(textRenderer, Text.literal("MODULES"), left + 18, top + 42, PURPLE);

        int colW = (panelW - 48) / 2;
        for (int i = 0; i < MODULES.length; i++) {
            int col = i / 8;
            int row = i % 8;
            int x = left + 18 + col * (colW + 12);
            int y = top + 66 + row * 34;
            boolean hover = mouseX >= x && mouseX <= x + colW && mouseY >= y - 5 && mouseY <= y + 22;
            if (hover) context.fill(x - 5, y - 5, x + colW, y + 22, 0x559B62D5);
            context.fill(x, y, x + 13, y + 13, enabled[i] ? 0xFF603C7F : 0xFF29242F);
            context.drawTextWithShadow(textRenderer, Text.literal(enabled[i] ? "✓" : "×"), x + 2, y + 2, TEXT);
            context.drawTextWithShadow(textRenderer, Text.literal(MODULES[i]), x + 22, y + 2,
                    enabled[i] ? TEXT : MUTED);
            context.drawTextWithShadow(textRenderer, Text.literal(enabled[i] ? "ON" : "OFF"),
                    x + colW - 28, y + 2, enabled[i] ? 0xFFB98AE8 : MUTED);
        }

        int sliderY = top + 350;
        context.drawTextWithShadow(textRenderer, Text.literal("KILL AURA REACH"), left + 18, sliderY, PURPLE);
        context.drawTextWithShadow(textRenderer, Text.literal(String.format(java.util.Locale.ROOT, "%.1f blocks", KillAuraModule.reach)), left + panelW - 112, sliderY, TEXT);
        int sx0 = left + 170, sx1 = left + panelW - 32, sy = sliderY + 19;
        int sknob = sx0 + Math.round((sx1 - sx0) * (KillAuraModule.reach - 3.0F) / 3.0F);
        context.fill(sx0, sy, sx1, sy + 4, 0xFF302638);
        context.fill(sx0, sy, sknob, sy + 4, PURPLE);
        context.fill(sknob - 4, sy - 4, sknob + 5, sy + 8, 0xFFD8B8FF);
        context.drawTextWithShadow(textRenderer, Text.literal("3.0"), sx0, sy + 10, MUTED);
        context.drawTextWithShadow(textRenderer, Text.literal("6.0"), sx1 - 16, sy + 10, MUTED);
        int buttonY = top + panelH - 34;
        context.fill(left + 18, buttonY - 5, left + 112, buttonY + 17, 0xFF392747);
        context.drawCenteredTextWithShadow(textRenderer, Text.literal("BACK"), left + 65, buttonY + 1, TEXT);
        context.drawTextWithShadow(textRenderer,
                Text.literal("Kill Aura works when enabled; other switches are preferences only."),
                left + 126, buttonY + 1, MUTED);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);
        int panelW = Math.min(560, width - 24);
        int panelH = Math.min(480, height - 24);
        int left = (width - panelW) / 2;
        int top = (height - panelH) / 2;
        int buttonY = top + panelH - 34;
        if (mouseX >= left + 18 && mouseX <= left + 112
                && mouseY >= buttonY - 5 && mouseY <= buttonY + 17) {
            client.setScreen(new Cart3rClickScreen());
            return true;
        }

        int sliderY = top + 350;
        int sx0 = left + 170, sx1 = left + panelW - 32;
        if (mouseY >= sliderY + 12 && mouseY <= sliderY + 36
                && mouseX >= sx0 - 8 && mouseX <= sx1 + 8) {
            draggingReach = true;
            updateReach(mouseX, sx0, sx1);
            save();
            return true;
        }

        int colW = (panelW - 48) / 2;
        for (int i = 0; i < MODULES.length; i++) {
            int col = i / 8;
            int row = i % 8;
            int x = left + 18 + col * (colW + 12);
            int y = top + 66 + row * 34;
            if (mouseX >= x - 5 && mouseX <= x + colW
                    && mouseY >= y - 5 && mouseY <= y + 22) {
                enabled[i] = !enabled[i];
                if (i == 0) KillAuraModule.enabled = enabled[i];
                save();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void updateReach(double mouseX, int sx0, int sx1) {
        float amount = (float) ((mouseX - sx0) / (double) (sx1 - sx0));
        KillAuraModule.setReach(3.0F + Math.max(0.0F, Math.min(1.0F, amount)) * 3.0F);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (draggingReach && button == 0) {
            int panelW = Math.min(560, width - 24);
            int left = (width - panelW) / 2;
            updateReach(mouseX, left + 170, left + panelW - 32);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && draggingReach) {
            draggingReach = false;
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
