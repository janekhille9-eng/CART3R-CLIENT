package cart3r.client.gui;

import cart3r.client.hud.Cart3rHUD;
import cart3r.client.hud.GlassHud;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/** Drag-and-drop layout editor for the independently positioned HUD widgets. */
public final class HudEditorScreen extends Screen {
    private int dragging = -1;
    private int dragOffsetX, dragOffsetY;

    public HudEditorScreen() { super(Text.literal("CART3R HUD LAYOUT")); }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        GlassUi.backdrop(context, width, height, System.currentTimeMillis());
        GlassUi.glass(context, 18, 18, width - 36, height - 36, 8);
        context.drawTextWithShadow(textRenderer, Text.literal("CART3R  /  HUD LAYOUT"), 32, 34, 0xFFE6D4FF);
        context.drawTextWithShadow(textRenderer, Text.literal("DRAG WIDGETS TO MOVE  •  RELEASE TO SAVE  •  ESC TO CLOSE"),
                32, 50, 0xFFBBAACF);

        if (!GlassHud.enabled) {
            drawWidget(context, Cart3rHUD.mainX, Cart3rHUD.mainY, 176, 112, "MAIN HUD", "FPS  240   •   PING  32 ms", 0xB91C1428);
        }
        if (Cart3rHUD.showKeystrokes) {
            drawWidget(context, Cart3rHUD.keysX, Cart3rHUD.keysY, 64, 54, "W", "A  S  D", 0xB91C1428);
        }
        if (Cart3rHUD.showArmor) {
            int ax = Cart3rHUD.armorX < 0 ? armorDefaultX() : Cart3rHUD.armorX;
            int ay = Cart3rHUD.armorY < 0 ? armorDefaultY() : Cart3rHUD.armorY;
            drawWidget(context, ax, ay, 140, 50, "ARMOR", "▣   ▣   ▣   ▣", 0xB91C1428);
        }
        context.drawCenteredTextWithShadow(textRenderer, Text.literal("LIQUID GLASS  •  CUSTOM POSITIONS"),
                width / 2, height - 34, 0xFFD6B9FF);
        super.render(context, mouseX, mouseY, delta);
    }

    private void drawWidget(DrawContext context, int x, int y, int w, int h, String title, String preview, int fill) {
        int left = Math.max(0, Math.min(x, width - w));
        int top = Math.max(0, Math.min(y, height - h));
        GlassUi.glass(context, left, top, w, h, 5);
        context.drawTextWithShadow(textRenderer, Text.literal(title), left + 7, top + 7, 0xFFE6D4FF);
        context.drawTextWithShadow(textRenderer, Text.literal(preview), left + 7, top + 23, 0xFFD4C8E4);
        context.drawTextWithShadow(textRenderer, Text.literal("⋮⋮"), left + w - 17, top + 7, 0xFFB78AE8);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);
        int x = (int) mouseX, y = (int) mouseY;
        if (!GlassHud.enabled && inside(x, y, Cart3rHUD.mainX, Cart3rHUD.mainY, 176, 112)) dragging = 0;
        else if (Cart3rHUD.showKeystrokes && inside(x, y, Cart3rHUD.keysX, Cart3rHUD.keysY, 64, 54)) dragging = 1;
        else if (Cart3rHUD.showArmor && inside(x, y,
                Cart3rHUD.armorX < 0 ? armorDefaultX() : Cart3rHUD.armorX,
                Cart3rHUD.armorY < 0 ? armorDefaultY() : Cart3rHUD.armorY, 140, 50)) dragging = 2;
        else return super.mouseClicked(mouseX, mouseY, button);
        int wx = dragging == 0 ? Cart3rHUD.mainX : dragging == 1 ? Cart3rHUD.keysX
                : Cart3rHUD.armorX < 0 ? armorDefaultX() : Cart3rHUD.armorX;
        int wy = dragging == 0 ? Cart3rHUD.mainY : dragging == 1 ? Cart3rHUD.keysY
                : Cart3rHUD.armorY < 0 ? armorDefaultY() : Cart3rHUD.armorY;
        dragOffsetX = x - wx; dragOffsetY = y - wy;
        return true;
    }

    private int armorDefaultX() {
        return GlassHud.enabled ? Math.max(4, width - 134) : Math.max(4, (width - 140) / 2);
    }

    private int armorDefaultY() {
        return GlassHud.enabled ? Math.max(4, height - 78) : Math.max(4, height - 84);
    }

    private boolean inside(int x, int y, int left, int top, int w, int h) {
        return x >= left && x <= left + w && y >= top && y <= top + h;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (dragging < 0 || button != 0) return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
        int x = Math.max(0, Math.min((int) mouseX - dragOffsetX, width - (dragging == 0 ? 176 : dragging == 1 ? 64 : 140)));
        int y = Math.max(0, Math.min((int) mouseY - dragOffsetY, height - (dragging == 0 ? 112 : dragging == 1 ? 54 : 50)));
        if (dragging == 0) { Cart3rHUD.mainX = x; Cart3rHUD.mainY = y; }
        else if (dragging == 1) { Cart3rHUD.keysX = x; Cart3rHUD.keysY = y; }
        else { Cart3rHUD.armorX = x; Cart3rHUD.armorY = y; }
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && dragging >= 0) {
            dragging = -1;
            Cart3rClickScreen.saveSettings();
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override public boolean shouldPause() { return false; }
}
