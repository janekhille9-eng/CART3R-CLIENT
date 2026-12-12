package cart3r.client.gui;

import cart3r.client.visuals.*;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
import java.util.ArrayList;
import java.util.List;

/** Compact VISUALS module list with settings shown only for the selected module. */
public final class VisualsScreen extends Screen {
    private static final String[] MODULES = {
            "China Hat", "Wings", "Player Trails", "Speed Effect",
            "Damage Effect", "Circle Effect", "Jump Circles", "Landing Effect",
            "Target Info", "Ender Pearl Trail", "Block Highlight", "Hit Sound",
            "Custom Crosshair", "Player List", "Target Highlight", "Hand Shader", "Pink Sky", "Target ESP"
    };
    private static final int PINK = 0xFFFF72B6;
    private static final int TEXT = 0xFFFFEAF3;
    private static final int MUTED = 0xFFE7B7CF;
    private static final int PANEL = 0xE90A0712;
    private int selected = 0;
    private int draggingSlider = -1;
    private String search = "";
    private boolean searchActive;
    private int scrollOffset;
    private long openedAt = System.currentTimeMillis();

    private List<Integer> filteredModules() {
        List<Integer> result = new ArrayList<>();
        for (int i = 0; i < MODULES.length; i++) {
            if (MODULES[i].toLowerCase(java.util.Locale.ROOT).contains(search.toLowerCase(java.util.Locale.ROOT))) result.add(i);
        }
        return result;
    }

    public VisualsScreen() { super(Text.literal("CART3R CLIENT - VISUALS")); }

    private int panelWidth() { return Math.min(620, width - 24); }
    private int panelHeight() { return Math.min(590, height - 24); }
    private int left() { return (width - panelWidth()) / 2; }
    private int top() { return (height - panelHeight()) / 2; }

    private boolean enabled(int i) {
        return switch (i) {
            case 0 -> ChinaHatRenderer.enabled;
            case 1 -> ChinaHatRenderer.wingsEnabled;
            case 2 -> VisualEffectsRenderer.trailsEnabled;
            case 3 -> VisualEffectsRenderer.speedEnabled;
            case 4 -> VisualEffectsRenderer.damageEnabled;
            case 5 -> VisualEffectsRenderer.circleEnabled;
            case 6 -> VisualEffectsRenderer.jumpEnabled;
            case 7 -> VisualEffectsRenderer.landingEnabled;
            case 8 -> CombatVisuals.targetRenderEnabled;
            case 9 -> CombatVisuals.pearlTrailEnabled;
            case 10 -> CombatVisuals.blockHighlightEnabled;
            case 11 -> HitSoundEffects.enabled;
            case 12 -> CrosshairVisuals.enabled;
            case 13 -> PlayerListVisuals.enabled;
            case 14 -> CombatVisuals.targetHighlightEnabled;
            case 15 -> HandShader.enabled;
            case 16 -> PinkSkyEffects.enabled;
            case 17 -> TargetESP.enabled;
            default -> false;
        };
    }

    private void toggle(int i) {
        switch (i) {
            case 0 -> ChinaHatRenderer.enabled = !ChinaHatRenderer.enabled;
            case 1 -> ChinaHatRenderer.wingsEnabled = !ChinaHatRenderer.wingsEnabled;
            case 2 -> VisualEffectsRenderer.trailsEnabled = !VisualEffectsRenderer.trailsEnabled;
            case 3 -> VisualEffectsRenderer.speedEnabled = !VisualEffectsRenderer.speedEnabled;
            case 4 -> VisualEffectsRenderer.damageEnabled = !VisualEffectsRenderer.damageEnabled;
            case 5 -> VisualEffectsRenderer.circleEnabled = !VisualEffectsRenderer.circleEnabled;
            case 6 -> VisualEffectsRenderer.jumpEnabled = !VisualEffectsRenderer.jumpEnabled;
            case 7 -> VisualEffectsRenderer.landingEnabled = !VisualEffectsRenderer.landingEnabled;
            case 8 -> CombatVisuals.targetRenderEnabled = !CombatVisuals.targetRenderEnabled;
            case 9 -> CombatVisuals.pearlTrailEnabled = !CombatVisuals.pearlTrailEnabled;
            case 10 -> CombatVisuals.blockHighlightEnabled = !CombatVisuals.blockHighlightEnabled;
            case 11 -> HitSoundEffects.enabled = !HitSoundEffects.enabled;
            case 12 -> CrosshairVisuals.enabled = !CrosshairVisuals.enabled;
            case 13 -> PlayerListVisuals.enabled = !PlayerListVisuals.enabled;
            case 14 -> CombatVisuals.targetHighlightEnabled = !CombatVisuals.targetHighlightEnabled;
            case 15 -> HandShader.enabled = !HandShader.enabled;
            case 16 -> PinkSkyEffects.enabled = !PinkSkyEffects.enabled;
            case 17 -> TargetESP.enabled = !TargetESP.enabled;
        }
        Cart3rClickScreen.saveSettings();
        PinkVisualSettings.save();
    }

    private int sliderValue(int i) {
        return switch (i) {
            case 0 -> VisualEffectsRenderer.trailLength;
            case 1 -> VisualEffectsRenderer.circleSize;
            case 2 -> VisualEffectsRenderer.animationSpeed;
            case 3 -> VisualEffectsRenderer.effectIntensity;
            case 4 -> VisualEffectsRenderer.particleAmount;
            case 5 -> PinkSkyEffects.intensity;
            default -> 0;
        };
    }

    private void setSlider(int i, int value) {
        int v = Math.max(0, Math.min(100, value));
        switch (i) {
            case 0 -> VisualEffectsRenderer.trailLength = v;
            case 1 -> VisualEffectsRenderer.circleSize = v;
            case 2 -> VisualEffectsRenderer.animationSpeed = v;
            case 3 -> VisualEffectsRenderer.effectIntensity = v;
            case 4 -> VisualEffectsRenderer.particleAmount = v;
            case 5 -> PinkSkyEffects.intensity = v;
        }
    }

    private void drawSlider(DrawContext ctx, int x, int y, int w, int value) {
        ctx.fill(x, y, x + w, y + 4, 0xFF302638);
        int knob = x + w * value / 100;
        ctx.fill(x, y, knob, y + 4, PINK);
        ctx.fill(knob - 4, y - 4, knob + 5, y + 8, 0xFFFFC5DF);
    }

    private void drawSettings(DrawContext ctx, int x, int y, int w) {
        ctx.drawTextWithShadow(textRenderer, Text.literal(MODULES[selected].toUpperCase(java.util.Locale.ROOT)), x + 16, y + 14, PINK);
        ctx.fill(x + 14, y + 34, x + w - 14, y + 35, 0x66FF72B6);
        ctx.drawTextWithShadow(textRenderer, Text.literal(enabled(selected) ? "ENABLED" : "DISABLED"), x + 16, y + 48, enabled(selected) ? TEXT : MUTED);
        ctx.drawTextWithShadow(textRenderer, Text.literal("[ CLICK TO TOGGLE ]"), x + 16, y + 66, MUTED);
        String[] presetNames = {"SOFT", "PINK NEON", "PERFORMANCE"};
        ctx.drawTextWithShadow(textRenderer, Text.literal("VISUAL PRESET: " + presetNames[VisualEffectsRenderer.visualPreset] + "  >"),
                x + 16, y + 84, 0xFFFFB8D9);
        switch (selected) {
            case 0 -> {
                ctx.drawTextWithShadow(textRenderer, Text.literal("HAT STYLE: " + ChinaHatRenderer.getStyleName() + "  >"), x + 16, y + 104, TEXT);
                ctx.drawTextWithShadow(textRenderer, Text.literal("HEAD ACCESSORY: " + (ChinaHatRenderer.style >= 6 ? ChinaHatRenderer.getStyleName() : "OFF") + "  >"), x + 16, y + 128, TEXT);
            }
            case 1 -> ctx.drawTextWithShadow(textRenderer, Text.literal("WING STYLE: " + ChinaHatRenderer.getWingStyleName() + "  >"), x + 16, y + 104, TEXT);
            case 2 -> {
                ctx.drawTextWithShadow(textRenderer, Text.literal("TRAIL STYLE: " + VisualEffectsRenderer.getTrailStyleName() + "  >"), x + 16, y + 104, TEXT);
                if (VisualEffectsRenderer.trailStyle == 4) {
                    ctx.drawTextWithShadow(textRenderer, Text.literal("GLSL: BLOOM • BLUR • EDGE OUTLINE • PINK GRADE"), x + 16, y + 120, MUTED);
                }
                drawSlider(ctx, x + 16, y + 150, w - 32, VisualEffectsRenderer.trailLength);
                ctx.drawTextWithShadow(textRenderer, Text.literal("TRAIL LENGTH: " + VisualEffectsRenderer.trailLength), x + 16, y + 132, MUTED);
                drawSlider(ctx, x + 16, y + 198, w - 32, VisualEffectsRenderer.effectIntensity);
                ctx.drawTextWithShadow(textRenderer, Text.literal("INTENSITY: " + VisualEffectsRenderer.effectIntensity), x + 16, y + 180, MUTED);
            }
            case 5 -> {
                ctx.drawTextWithShadow(textRenderer, Text.literal("CIRCLE SIZE: " + VisualEffectsRenderer.circleSize), x + 16, y + 104, MUTED);
                drawSlider(ctx, x + 16, y + 126, w - 32, VisualEffectsRenderer.circleSize);
            }
            case 6 -> {
                ctx.drawTextWithShadow(textRenderer, Text.literal("ANIMATION SPEED: " + VisualEffectsRenderer.animationSpeed), x + 16, y + 104, MUTED);
                drawSlider(ctx, x + 16, y + 126, w - 32, VisualEffectsRenderer.animationSpeed);
                ctx.drawTextWithShadow(textRenderer, Text.literal("EFFECT INTENSITY: " + VisualEffectsRenderer.effectIntensity), x + 16, y + 164, MUTED);
                drawSlider(ctx, x + 16, y + 186, w - 32, VisualEffectsRenderer.effectIntensity);
            }
            case 11 -> ctx.drawTextWithShadow(textRenderer, Text.literal("SOUND STYLE: " + HitSoundEffects.getStyleName() + "  >"), x + 16, y + 104, TEXT);
            case 12 -> ctx.drawTextWithShadow(textRenderer, Text.literal("CROSSHAIR STYLE: " + CrosshairVisuals.getStyleName() + "  >"), x + 16, y + 104, TEXT);
            case 16 -> {
                ctx.drawTextWithShadow(textRenderer, Text.literal("QUALITY: " + new String[]{"LOW", "HIGH", "ULTRA"}[PinkSkyEffects.quality] + "  >"), x + 16, y + 104, TEXT);
                ctx.drawTextWithShadow(textRenderer, Text.literal("VOLUMETRIC FOG: " + (PinkSkyEffects.volumetricFog ? "ON" : "OFF")), x + 16, y + 130, MUTED);
                ctx.drawTextWithShadow(textRenderer, Text.literal("GOD RAYS: " + (PinkSkyEffects.godRays ? "ON" : "OFF")), x + 16, y + 150, MUTED);
                ctx.drawTextWithShadow(textRenderer, Text.literal("NEBULA PARTICLES: " + (PinkSkyEffects.nebulaParticles ? "ON" : "OFF")), x + 16, y + 170, MUTED);
                ctx.drawTextWithShadow(textRenderer, Text.literal("LIQUID FOG: " + (PinkSkyEffects.liquidFog ? "ON" : "OFF")), x + 16, y + 190, MUTED);
                ctx.drawTextWithShadow(textRenderer, Text.literal("PINK BLOOM: " + (PinkSkyEffects.pinkBloom ? "ON" : "OFF")), x + 16, y + 210, MUTED);
                ctx.drawTextWithShadow(textRenderer, Text.literal("INTENSITY: " + PinkSkyEffects.intensity + "%"), x + 16, y + 246, MUTED);
                drawSlider(ctx, x + 16, y + 270, w - 32, PinkSkyEffects.intensity);
                ctx.drawTextWithShadow(textRenderer, Text.literal("Depth-tested layers preserve player silhouettes."), x + 16, y + 294, MUTED);
            }
            case 17 -> {
                ctx.drawTextWithShadow(textRenderer, Text.literal("VISIBLE PLAYER OUTLINES • 64 BLOCK RANGE"), x + 16, y + 104, MUTED);
                ctx.drawTextWithShadow(textRenderer, Text.literal("Invisible and spectator players are excluded."), x + 16, y + 124, MUTED);
                ctx.drawTextWithShadow(textRenderer, Text.literal("No through-wall rendering."), x + 16, y + 144, MUTED);
                ctx.drawTextWithShadow(textRenderer, Text.literal("HEALTH BAR: " + (TargetESP.showHealth ? "ON" : "OFF")), x + 16, y + 168, MUTED);
            }
            default -> ctx.drawTextWithShadow(textRenderer, Text.literal("NO EXTRA SETTINGS"), x + 16, y + 104, MUTED);
        }
    }

    @Override public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.fill(0, 0, width, height, 0xB9000000);
        int l = left(), t = top(), pw = panelWidth(), ph = panelHeight();
        float pulse = 0.5f + 0.5f * (float)Math.sin((System.currentTimeMillis() - openedAt) / 520.0);
        int glow = 0x66 + (int)(0x55 * pulse);
        ctx.fill(l + 3, t, l + pw - 3, t + ph, PANEL);
        ctx.fill(l, t + 3, l + 3, t + ph - 3, PANEL);
        ctx.fill(l + pw - 3, t + 3, l + pw, t + ph - 3, PANEL);
        ctx.fill(l + 4, t, l + pw - 4, t + 2, (glow << 24) | 0x00FF72B6);
        ctx.drawTextWithShadow(textRenderer, Text.literal("CART3R CLIENT  /  VISUALS"), l + 18, t + 14, TEXT);
        ctx.drawTextWithShadow(textRenderer, Text.literal("PINK NEON  •  LIVE VISUAL CONFIG"), l + pw - 210, t + 14, MUTED);
        int listX = l + 12, listY = t + 42, listW = Math.min(190, pw / 3), rowH = Math.max(19, Math.min(25, (ph - 94) / MODULES.length));
        ctx.fill(listX, listY, listX + listW, t + ph - 42, 0xA50D0913);
        ctx.fill(listX + 5, listY + 5, listX + listW - 5, listY + 25, 0xCC211323);
        String searchLabel = search.isEmpty() ? "SEARCH  /" : "FIND: " + search.toUpperCase(java.util.Locale.ROOT);
        ctx.drawTextWithShadow(textRenderer, Text.literal(searchLabel + (searchActive ? "  |" : "")), listX + 11, listY + 11, searchActive ? TEXT : MUTED);
        List<Integer> visible = filteredModules();
        int listContentY = listY + 31, visibleRows = Math.max(1, (ph - 94 - 36) / rowH);
        scrollOffset = Math.max(0, Math.min(scrollOffset, Math.max(0, visible.size() - visibleRows)));
        ctx.drawTextWithShadow(textRenderer, Text.literal("MODULES  " + visible.size() + "/" + MODULES.length), listX + 9, listY + 29, MUTED);
        for (int row = 0; row < visibleRows && row + scrollOffset < visible.size(); row++) {
            int moduleIndex = visible.get(row + scrollOffset), yy = listContentY + row * rowH;
            if (moduleIndex == selected) {
                int alpha = 0x42 + (int)(0x28 * pulse);
                ctx.fill(listX + 3, yy, listX + listW - 3, yy + rowH - 1, (alpha << 24) | 0x00FF72B6);
                ctx.fill(listX + 3, yy + 2, listX + 5, yy + rowH - 3, PINK);
            }
            ctx.fill(listX + listW - 15, yy + rowH / 2 - 2, listX + listW - 11, yy + rowH / 2 + 2,
                    enabled(moduleIndex) ? 0xFFFF72B6 : 0xFF574454);
            ctx.drawTextWithShadow(textRenderer, Text.literal(MODULES[moduleIndex]), listX + 10, yy + (rowH - 8) / 2,
                    moduleIndex == selected ? TEXT : MUTED);
        }
        if (visible.isEmpty()) ctx.drawTextWithShadow(textRenderer, Text.literal("NO MODULES FOUND"), listX + 10, listContentY + 8, MUTED);
        int detailX = listX + listW + 10, detailY = listY, detailW = l + pw - 12 - detailX;
        ctx.fill(detailX, detailY, detailX + detailW, t + ph - 42, 0xA50D0913);
        int sweepX = detailX + 8 + (int)((System.currentTimeMillis() / 18) % Math.max(1, detailW - 24));
        ctx.fill(sweepX, detailY + 2, Math.min(detailX + detailW - 8, sweepX + 22), detailY + 3, 0x99FF9ACB);
        drawSettings(ctx, detailX, detailY, detailW);
        ctx.fill(l + 16, t + ph - 32, l + 110, t + ph - 10, 0xFF392747);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("BACK"), l + 63, t + ph - 25, TEXT);
    }

    private void applyNextPreset() {
        VisualEffectsRenderer.visualPreset = (VisualEffectsRenderer.visualPreset + 1) % 3;
        switch (VisualEffectsRenderer.visualPreset) {
            case 0 -> {
                VisualEffectsRenderer.trailLength = 35;
                VisualEffectsRenderer.circleSize = 42;
                VisualEffectsRenderer.animationSpeed = 40;
                VisualEffectsRenderer.effectIntensity = 48;
                VisualEffectsRenderer.particleAmount = 28;
                PinkSkyEffects.intensity = 35;
                PinkSkyEffects.quality = 0;
                PinkSkyEffects.volumetricFog = true;
                PinkSkyEffects.godRays = false;
                PinkSkyEffects.nebulaParticles = false;
                PinkSkyEffects.liquidFog = false;
                PinkSkyEffects.pinkBloom = true;
            }
            case 1 -> {
                VisualEffectsRenderer.trailLength = 80;
                VisualEffectsRenderer.circleSize = 72;
                VisualEffectsRenderer.animationSpeed = 80;
                VisualEffectsRenderer.effectIntensity = 85;
                VisualEffectsRenderer.particleAmount = 80;
                PinkSkyEffects.intensity = 80;
                PinkSkyEffects.quality = 2;
                PinkSkyEffects.volumetricFog = true;
                PinkSkyEffects.godRays = true;
                PinkSkyEffects.nebulaParticles = true;
                PinkSkyEffects.liquidFog = true;
                PinkSkyEffects.pinkBloom = true;
            }
            case 2 -> {
                VisualEffectsRenderer.trailLength = 25;
                VisualEffectsRenderer.circleSize = 35;
                VisualEffectsRenderer.animationSpeed = 45;
                VisualEffectsRenderer.effectIntensity = 38;
                VisualEffectsRenderer.particleAmount = 12;
                PinkSkyEffects.intensity = 20;
                PinkSkyEffects.quality = 0;
                PinkSkyEffects.volumetricFog = false;
                PinkSkyEffects.godRays = false;
                PinkSkyEffects.nebulaParticles = false;
                PinkSkyEffects.liquidFog = false;
                PinkSkyEffects.pinkBloom = false;
            }
        }
        Cart3rClickScreen.saveSettings();
        PinkVisualSettings.save();
    }

    private void cycleSetting() {
        switch (selected) {
            case 0 -> ChinaHatRenderer.nextStyle();
            case 1 -> ChinaHatRenderer.nextWingStyle();
            case 2 -> VisualEffectsRenderer.nextTrailStyle();
            case 11 -> HitSoundEffects.nextStyle();
            case 12 -> CrosshairVisuals.nextStyle();
            case 16 -> PinkSkyEffects.quality = (PinkSkyEffects.quality + 1) % 3;
        }
        Cart3rClickScreen.saveSettings();
        PinkVisualSettings.save();
    }

    private void changeSlider(int slider, double mouseX) {
        int l = left(), t = top(), pw = panelWidth();
        int listW = Math.min(190, pw / 3);
        int x0 = l + 12 + listW + 26, x1 = l + pw - 28;
        int value = (int)Math.round((mouseX - x0) * 100.0 / Math.max(1, x1 - x0));
        setSlider(slider, value);
        Cart3rClickScreen.saveSettings();
        PinkVisualSettings.save();
    }

    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);
        int l = left(), t = top(), pw = panelWidth(), ph = panelHeight();
        int listX = l + 12, listY = t + 42, listW = Math.min(190, pw / 3), rowH = Math.max(19, Math.min(25, (ph - 94) / MODULES.length));
        if (mouseX >= l + 16 && mouseX <= l + 110 && mouseY >= t + ph - 32 && mouseY <= t + ph - 10) {
            client.setScreen(new Cart3rClickScreen()); return true;
        }
        if (mouseX >= listX + 5 && mouseX <= listX + listW - 5 && mouseY >= listY + 5 && mouseY <= listY + 25) {
            searchActive = true; return true;
        }
        if (mouseX >= listX && mouseX <= listX + listW && mouseY >= listY + 31 && mouseY < t + ph - 42) {
            List<Integer> visible = filteredModules();
            int row = (int)((mouseY - (listY + 31)) / rowH) + scrollOffset;
            if (row >= 0 && row < visible.size()) selected = visible.get(row);
            searchActive = false;
            return true;
        }
        int detailX = listX + listW + 10, detailY = listY, detailW = l + pw - 12 - detailX;
        if (mouseX >= detailX && mouseX <= detailX + detailW) {
            if (mouseY >= detailY + 78 && mouseY <= detailY + 94) { applyNextPreset(); return true; }
            if (mouseY >= detailY + 44 && mouseY <= detailY + 76) { toggle(selected); return true; }
            if ((selected == 0 || selected == 1 || selected == 2 || selected == 11 || selected == 12 || selected == 16)
                    && mouseY >= detailY + 96 && mouseY <= detailY + 126) { cycleSetting(); return true; }
            if (selected == 0 && mouseY > detailY + 126 && mouseY <= detailY + 150) {
                ChinaHatRenderer.nextAccessoryStyle();
                Cart3rClickScreen.saveSettings();
                PinkVisualSettings.save();
                return true;
            }
            if (selected == 17 && mouseY >= detailY + 156 && mouseY <= detailY + 184) {
                TargetESP.showHealth = !TargetESP.showHealth;
                PinkVisualSettings.save();
                return true;
            }
            if (selected == 16 && mouseY >= detailY + 130 && mouseY <= detailY + 222) {
                int row = (int)((mouseY - (detailY + 130)) / 20);
                switch (row) {
                    case 0 -> PinkSkyEffects.volumetricFog = !PinkSkyEffects.volumetricFog;
                    case 1 -> PinkSkyEffects.godRays = !PinkSkyEffects.godRays;
                    case 2 -> PinkSkyEffects.nebulaParticles = !PinkSkyEffects.nebulaParticles;
                    case 3 -> PinkSkyEffects.liquidFog = !PinkSkyEffects.liquidFog;
                    case 4 -> PinkSkyEffects.pinkBloom = !PinkSkyEffects.pinkBloom;
                }
                PinkVisualSettings.save();
                return true;
            }
            if (selected == 2 && mouseY >= detailY + 132 && mouseY <= detailY + 164) { draggingSlider = 0; changeSlider(0, mouseX); return true; }
            if ((selected == 2 || selected == 6) && mouseY >= detailY + 180 && mouseY <= detailY + 210) {
                draggingSlider = 3; changeSlider(draggingSlider, mouseX); return true;
            }
            if (selected == 5 && mouseY >= detailY + 112 && mouseY <= detailY + 140) { draggingSlider = 1; changeSlider(1, mouseX); return true; }
            if (selected == 6 && mouseY >= detailY + 112 && mouseY <= detailY + 140) { draggingSlider = 2; changeSlider(2, mouseX); return true; }
            if (selected == 16 && mouseY >= detailY + 260 && mouseY <= detailY + 286) { draggingSlider = 5; changeSlider(5, mouseX); return true; }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override public boolean charTyped(char chr, int modifiers) {
        if (searchActive && !Character.isISOControl(chr) && search.length() < 18) {
            search += chr; scrollOffset = 0; return true;
        }
        return super.charTyped(chr, modifiers);
    }

    @Override public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (searchActive) {
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE && !search.isEmpty()) {
                search = search.substring(0, search.length() - 1); scrollOffset = 0; return true;
            }
            if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_ENTER) {
                searchActive = false; return true;
            }
        }
        if (keyCode == GLFW.GLFW_KEY_SLASH) { searchActive = true; return true; }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        int l = left(), listX = l + 12, listW = Math.min(190, panelWidth() / 3);
        if (mouseX >= listX && mouseX <= listX + listW) {
            scrollOffset = Math.max(0, Math.min(Math.max(0, filteredModules().size() - 1), scrollOffset - (int)Math.signum(verticalAmount)));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        if (button == 0 && draggingSlider >= 0) { changeSlider(draggingSlider, mouseX); return true; }
        return super.mouseDragged(mouseX, mouseY, button, dx, dy);
    }

    @Override public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && draggingSlider >= 0) { draggingSlider = -1; Cart3rClickScreen.saveSettings(); return true; }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override public boolean shouldPause() { return false; }
}
