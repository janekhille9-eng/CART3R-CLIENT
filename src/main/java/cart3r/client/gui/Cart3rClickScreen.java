package cart3r.client.gui;

import cart3r.client.hud.Cart3rHUD;
import cart3r.client.visuals.ChinaHatRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public final class Cart3rClickScreen extends Screen {
    private static final int PURPLE = 0xFF9B62D5;
    private static final int TEXT = 0xFFF5F0FF;
    private static final int MUTED = 0xFFB9AFC5;
    private static final int PANEL = 0xF00A0910;
    private static final int EDGE = 0xFF49305F;

    public Cart3rClickScreen() {
        super(Text.literal("CART3R CLIENT"));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0xB9000000);

        for (int i = 0; i < 72; i++) {
            int sx = Math.floorMod(i * 97 + 31, Math.max(1, width));
            int sy = Math.floorMod(i * 53 + 17, Math.max(1, height));
            int size = (i % 9 == 0) ? 2 : 1;
            context.fill(sx, sy, sx + size, sy + size, i % 4 == 0 ? 0x887D58A8 : 0x557F6A99);
        }

        // Scale the complete menu around the screen center on small GUI
        // resolutions so every control remains visible and clickable.
        float uiScale = Math.min(1.0f, Math.min(width / 380.0f, height / 362.0f));
        float offsetX = width * 0.5f * (1.0f - uiScale);
        float offsetY = height * 0.5f * (1.0f - uiScale);
        context.getMatrices().push();
        context.getMatrices().translate(offsetX, offsetY, 0.0f);
        context.getMatrices().scale(uiScale, uiScale, 1.0f);

        int panelW = 360;
        int panelH = 342;
        int left = (width - panelW) / 2;
        int top = (height - panelH) / 2;

        context.fill(left + 4, top, left + panelW - 4, top + panelH, PANEL);
        context.fill(left, top + 5, left + 4, top + panelH - 5, PANEL);
        context.fill(left + panelW - 4, top + 5, left + panelW, top + panelH - 5, PANEL);
        context.fill(left + 4, top, left + panelW - 4, top + 2, PURPLE);
        context.fill(left + 4, top + panelH - 2, left + panelW - 4, top + panelH, EDGE);
        context.fill(left, top + 5, left + 1, top + panelH - 5, EDGE);
        context.fill(left + panelW - 1, top + 5, left + panelW, top + panelH - 5, EDGE);

        context.drawTextWithShadow(textRenderer, Text.literal("CART3R CLIENT"), left + 18, top + 17, 0xFFD4B2FF);
        context.drawTextWithShadow(textRenderer, Text.literal("COSMIC GLASS  •  1.21.4"), left + 18, top + 32, MUTED);
        context.fill(left + 18, top + 51, left + panelW - 18, top + 52, EDGE);

        context.drawTextWithShadow(textRenderer, Text.literal("HUD MODULES"), left + 18, top + 66, PURPLE);
        drawOption(context, left + 18, top + 88, "Main HUD", Cart3rHUD.enabled);
        drawOption(context, left + 18, top + 116, "Coordinates", Cart3rHUD.showCoordinates);
        drawOption(context, left + 18, top + 144, "Keystrokes", Cart3rHUD.showKeystrokes);
        drawOption(context, left + 18, top + 172, "Ping", Cart3rHUD.showPing);
        drawOption(context, left + 18, top + 200, "CPS Counter", Cart3rHUD.showCPS);
        drawOption(context, left + 18, top + 228, "Armor HUD", Cart3rHUD.showArmor);

        context.drawTextWithShadow(textRenderer, Text.literal("VISUALS"), left + 18, top + 256, PURPLE);
        drawOption(context, left + 18, top + 276, "China Hat", ChinaHatRenderer.enabled);

        context.drawTextWithShadow(textRenderer, Text.literal("CLICK TO TOGGLE  •  ESC TO CLOSE"), left + 18, top + 314, MUTED);
        context.drawTextWithShadow(textRenderer, Text.literal("BUILD 1.2.0"), left + panelW - 100, top + 314, 0xFF806B94);
        context.getMatrices().pop();
        super.render(context, mouseX, mouseY, delta);
    }

    private void drawOption(DrawContext context, int x, int y, String label, boolean enabled) {
        int color = enabled ? 0xFFB98AE8 : 0xFF756D80;
        context.fill(x, y, x + 12, y + 12, enabled ? 0xFF603C7F : 0xFF29242F);
        context.drawTextWithShadow(textRenderer, Text.literal(enabled ? "✓" : "×"), x + 2, y + 2, TEXT);
        context.drawTextWithShadow(textRenderer, Text.literal(label), x + 22, y + 2, enabled ? TEXT : MUTED);
        context.drawTextWithShadow(textRenderer, Text.literal(enabled ? "ON" : "OFF"), x + 285, y + 2, color);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);

        float uiScale = Math.min(1.0f, Math.min(width / 380.0f, height / 362.0f));
        float offsetX = width * 0.5f * (1.0f - uiScale);
        float offsetY = height * 0.5f * (1.0f - uiScale);
        double scaledMouseX = (mouseX - offsetX) / uiScale;
        double scaledMouseY = (mouseY - offsetY) / uiScale;
        int left = (width - 360) / 2;
        int top = (height - 342) / 2;
        if (scaledMouseX < left + 18 || scaledMouseX > left + 335)
            return super.mouseClicked(mouseX, mouseY, button);

        if (scaledMouseY >= top + 84 && scaledMouseY <= top + 106) {
            Cart3rHUD.enabled = !Cart3rHUD.enabled;
            return true;
        }
        if (scaledMouseY >= top + 112 && scaledMouseY <= top + 134) {
            Cart3rHUD.showCoordinates = !Cart3rHUD.showCoordinates;
            return true;
        }
        if (scaledMouseY >= top + 140 && scaledMouseY <= top + 162) {
            Cart3rHUD.showKeystrokes = !Cart3rHUD.showKeystrokes;
            return true;
        }
        if (scaledMouseY >= top + 168 && scaledMouseY <= top + 190) {
            Cart3rHUD.showPing = !Cart3rHUD.showPing;
            return true;
        }
        if (scaledMouseY >= top + 196 && scaledMouseY <= top + 218) {
            Cart3rHUD.showCPS = !Cart3rHUD.showCPS;
            return true;
        }
        if (scaledMouseY >= top + 224 && scaledMouseY <= top + 246) {
            Cart3rHUD.showArmor = !Cart3rHUD.showArmor;
            return true;
        }
        if (scaledMouseY >= top + 272 && scaledMouseY <= top + 294) {
            ChinaHatRenderer.enabled = !ChinaHatRenderer.enabled;
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
