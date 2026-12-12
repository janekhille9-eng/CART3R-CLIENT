package cart3r.client.gui;

import cart3r.client.hud.Cart3rHUD;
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
        context.fill(0, 0, width, height, 0xA9000000);
        context.fill(18, 18, width - 18, height - 18, 0xA90C0914);
        context.fill(22, 22, width - 22, 24, 0xCCB78AE8);
        context.drawTextWithShadow(textRenderer, Text.literal("CART3R  /  HUD LAYOUT"), 32, 34, 0xFFE6D4FF);
        context.drawTextWithShadow(textRenderer, Text.literal("DRAG WIDGETS TO MOVE  •  RELEASE TO SAVE  •  ESC TO CLOSE"),
                32, 50, 0xFFBBAACF);

        drawWidget(context, Cart3rHUD.mainX, Cart3rHUD.mainY, 176, 112, "MAIN HUD", "FPS  240   •   PING  32 ms", 0xB91C1428);
        if (Cart3rHUD.showKeystrokes) {
            drawWidget(context, Cart3rHUD.keysX, Cart3rHUD.keysY, 64, 54, "W", "A  S  D", 0xB91C1428);
        }
        if (Cart3rHUD.showArmor) {
            int ax = Cart3rHUD.armorX < 0 ? Math.max(4, (width - 140) / 2) : Cart3rHUD.armorX;
            int ay = Cart3rHUD.armorY < 0 ? Math.max(4, height - 84) : Cart3rHUD.armorY;
            drawWidget(context, ax, ay, 140, 50, "ARMOR", "▣   ▣   ▣   ▣", 0xB91C1428);
        }
        if (Cart3rHUD.showKeybinds) {
            drawWidget(context, Cart3rHUD.keybindsX, Cart3rHUD.keybindsY, 112, 100,
                    "KEYBINDS", "KILLAURA  J  •  AUTO TRAP  L", 0xB91C1428);
        }
        if (Cart3rHUD.showPotions) {
            int px = Cart3rHUD.potionsX < 0 ? Math.max(4, width - 150) : Cart3rHUD.potionsX;
            int py = Cart3rHUD.potionsY < 0 ? 10 : Cart3rHUD.potionsY;
            drawWidget(context, px, py, 142, 72, "POTIONS", "SPEED II  1:24", 0xB91C1428);
        }
        if (Cart3rHUD.showActiveModules) {
            int mx = Cart3rHUD.activeModulesX < 0 ? Math.max(4, width - 142) : Cart3rHUD.activeModulesX;
            int my = Cart3rHUD.activeModulesY;
            drawWidget(context, mx, my, 132, 72, "ACTIVE MODULES", "KILL AURA  •  AUTO TRAP", 0xB91C1428);
        }
        context.drawCenteredTextWithShadow(textRenderer, Text.literal("LIQUID GLASS  •  CUSTOM POSITIONS"),
                width / 2, height - 34, 0xFFD6B9FF);
        super.render(context, mouseX, mouseY, delta);
    }

    private void drawWidget(DrawContext context, int x, int y, int w, int h, String title, String preview, int fill) {
        int left = Math.max(0, Math.min(x, width - w));
        int top = Math.max(0, Math.min(y, height - h));
        context.fill(left, top, left + w, top + h, fill);
        context.fill(left + 2, top + 2, left + w - 2, top + 5, 0x38FFFFFF);
        context.fill(left, top, left + w, top + 1, 0xFFB78AE8);
        context.fill(left, top + h - 1, left + w, top + h, 0x557A5AA0);
        context.drawTextWithShadow(textRenderer, Text.literal(title), left + 7, top + 7, 0xFFE6D4FF);
        context.drawTextWithShadow(textRenderer, Text.literal(preview), left + 7, top + 23, 0xFFD4C8E4);
        context.drawTextWithShadow(textRenderer, Text.literal("⋮⋮"), left + w - 17, top + 7, 0xFFB78AE8);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);
        int x = (int) mouseX, y = (int) mouseY;
        if (inside(x, y, Cart3rHUD.mainX, Cart3rHUD.mainY, 176, 112)) dragging = 0;
        else if (Cart3rHUD.showKeystrokes && inside(x, y, Cart3rHUD.keysX, Cart3rHUD.keysY, 64, 54)) dragging = 1;
        else if (Cart3rHUD.showArmor && inside(x, y,
                Cart3rHUD.armorX < 0 ? Math.max(4, (width - 140) / 2) : Cart3rHUD.armorX,
                Cart3rHUD.armorY < 0 ? Math.max(4, height - 84) : Cart3rHUD.armorY, 140, 50)) dragging = 2;
        else if (Cart3rHUD.showKeybinds && inside(x, y, Cart3rHUD.keybindsX, Cart3rHUD.keybindsY, 112, 100)) dragging = 3;
        else if (Cart3rHUD.showPotions && inside(x, y,
                Cart3rHUD.potionsX < 0 ? Math.max(4, width - 150) : Cart3rHUD.potionsX,
                Cart3rHUD.potionsY < 0 ? 10 : Cart3rHUD.potionsY, 142, 72)) dragging = 4;
        else if (Cart3rHUD.showActiveModules && inside(x, y,
                Cart3rHUD.activeModulesX < 0 ? Math.max(4, width - 142) : Cart3rHUD.activeModulesX,
                Cart3rHUD.activeModulesY, 132, 72)) dragging = 5;
        else return super.mouseClicked(mouseX, mouseY, button);
        int wx = switch (dragging) {
            case 0 -> Cart3rHUD.mainX;
            case 1 -> Cart3rHUD.keysX;
            case 2 -> Cart3rHUD.armorX < 0 ? Math.max(4, (width - 140) / 2) : Cart3rHUD.armorX;
            case 3 -> Cart3rHUD.keybindsX;
            case 4 -> Cart3rHUD.potionsX < 0 ? Math.max(4, width - 150) : Cart3rHUD.potionsX;
            default -> Cart3rHUD.activeModulesX < 0 ? Math.max(4, width - 142) : Cart3rHUD.activeModulesX;
        };
        int wy = switch (dragging) {
            case 0 -> Cart3rHUD.mainY;
            case 1 -> Cart3rHUD.keysY;
            case 2 -> Cart3rHUD.armorY < 0 ? Math.max(4, height - 84) : Cart3rHUD.armorY;
            case 3 -> Cart3rHUD.keybindsY;
            case 4 -> Cart3rHUD.potionsY < 0 ? 10 : Cart3rHUD.potionsY;
            default -> Cart3rHUD.activeModulesY;
        };
        dragOffsetX = x - wx; dragOffsetY = y - wy;
        return true;
    }

    private boolean inside(int x, int y, int left, int top, int w, int h) {
        return x >= left && x <= left + w && y >= top && y <= top + h;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (dragging < 0 || button != 0) return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
        int widgetWidth = switch (dragging) { case 0 -> 176; case 1 -> 64; case 2 -> 140; case 3 -> 112; case 4 -> 142; default -> 132; };
        int widgetHeight = switch (dragging) { case 0 -> 112; case 1 -> 54; case 2 -> 50; case 3 -> 100; default -> 72; };
        int x = Math.max(0, Math.min((int) mouseX - dragOffsetX, width - widgetWidth));
        int y = Math.max(0, Math.min((int) mouseY - dragOffsetY, height - widgetHeight));
        if (dragging == 0) { Cart3rHUD.mainX = x; Cart3rHUD.mainY = y; }
        else if (dragging == 1) { Cart3rHUD.keysX = x; Cart3rHUD.keysY = y; }
        else if (dragging == 2) { Cart3rHUD.armorX = x; Cart3rHUD.armorY = y; }
        else if (dragging == 3) { Cart3rHUD.keybindsX = x; Cart3rHUD.keybindsY = y; }
        else if (dragging == 4) { Cart3rHUD.potionsX = x; Cart3rHUD.potionsY = y; }
        else { Cart3rHUD.activeModulesX = x; Cart3rHUD.activeModulesY = y; }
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
