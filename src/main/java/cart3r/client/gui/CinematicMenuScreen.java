package cart3r.client.gui;

import cart3r.client.Cart3rClient;
import cart3r.client.hud.Cart3rHUD;
import cart3r.client.visuals.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

/** Full-screen CART3R sakura control room with animated vertical navigation. */
public final class CinematicMenuScreen extends Screen {
    private static final int WHITE = 0xFFF7FAFF;
    private static final int MUTED = 0xFFB9C4D2;
    private static final int PURPLE = 0xFFD7C5FF;
    private static final String[] TABS = {"MOVEMENT", "COMBAT", "VISUALS", "HUD", "CHEATS"};
    private int selectedTab = 0;
    private int scrollOffset = 0;
    private long openedAt;
    private long tabChangedAt;

    private static Text menuText(String value) {
        return Text.literal(value).styled(style -> style.withBold(true).withItalic(true).withColor(0xFFFF72B6));
    }

    public CinematicMenuScreen() {
        super(menuText("CART3R // COSMIC GLASS"));
    }

    @Override
    protected void init() {
        openedAt = System.currentTimeMillis();
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        long now = System.currentTimeMillis();
        drawCosmicBackdrop(ctx, now);
        drawSakuraTree(ctx, now);
        drawSakuraPetals(ctx, now);

        int panelW = Math.min(1120, width - 36);
        int panelH = Math.min(690, height - 32);
        int x = (width - panelW) / 2;
        int y = (height - panelH) / 2;
        int railW = 164;
        int contentX = x + railW + 24;
        int contentW = panelW - railW - 48;
        double transition = Math.min(1.0, Math.max(0.0, (now - tabChangedAt) / 220.0));
        double eased = 1.0 - Math.pow(1.0 - transition, 3.0);
        contentX += (int)Math.round((1.0 - eased) * 24.0);

        // Main frosted-glass shell. The low-alpha fill intentionally leaves the world visible.
        glass(ctx, x, y, panelW, panelH, 0x66FFF7FA, 0xCCFFB7D2);
        ctx.fill(x + railW, y + 18, x + railW + 1, y + panelH - 18, 0x33FFFFFF);

        ctx.drawTextWithShadow(textRenderer, menuText("C A R T 3 R"), x + 24, y + 24, PURPLE);
        ctx.drawTextWithShadow(textRenderer, menuText("COSMIC CONTROL  /  " + Cart3rClient.VERSION), x + 24, y + 43, MUTED);
        glass(ctx, x + panelW - 176, y + 16, 150, 34, 0x55FFFFFF, 0xFFFFB7D2);
        ctx.drawCenteredTextWithShadow(textRenderer, menuText("SAVE CONFIG  ✓"), x + panelW - 101, y + 28, WHITE);
        ctx.drawTextWithShadow(textRenderer, menuText("● LIVE CLIENT"), x + 24, y + panelH - 31, 0xFFD4B0FF);
        ctx.drawTextWithShadow(textRenderer, menuText("SAKURA EDITION"), x + 24, y + 62, 0xFFE9AFC8);

        // Category rail.
        ctx.drawTextWithShadow(textRenderer, menuText("CATEGORIES"), x + 22, y + 82, 0xFF9B80BA);
        for (int i = 0; i < TABS.length; i++) {
            int ty = y + 104 + i * 54;
            boolean active = selectedTab == i;
            boolean hover = inside(mouseX, mouseY, x + 10, ty - 7, railW - 20, 43);
            if (active || hover) glass(ctx, x + 10, ty - 7, railW - 20, 43,
                    active ? 0x3ADCE8F5 : 0x25D0DCEB, active ? 0xCCFFFFFF : 0x66FFFFFF);
            ctx.drawTextWithShadow(textRenderer, menuText((active ? "◆  " : "◇  ") + TABS[i]),
                    x + 23, ty + 6, active ? WHITE : MUTED);
        }

        // Sky preset control is visual-only and changes the menu's animated ambience.
        int skyY = y + panelH - 86;
        glass(ctx, x + 14, skyY, railW - 28, 48, 0x30D0DCEB, 0x66FFFFFF);
        ctx.drawTextWithShadow(textRenderer, menuText("SKYSCAPE"), x + 25, skyY + 8, 0xFFBFA2E8);
        ctx.drawTextWithShadow(textRenderer, menuText(skyName()), x + 25, skyY + 25, WHITE);

        // Content heading and subheading.
        ctx.drawTextWithShadow(textRenderer, menuText(TABS[selectedTab]), contentX, y + 28, 0xFFE7D5FF);
        ctx.drawTextWithShadow(textRenderer, menuText(tabSubtitle()), contentX, y + 46, MUTED);
        ctx.fill(contentX, y + 68, contentX + contentW, y + 69, 0x33FFFFFF);

        List<String> modules = modulesForTab();
        int columns = contentW >= 560 ? 2 : 1;
        int gap = 12;
        int cardW = (contentW - gap * (columns - 1)) / columns;
        int cardH = 72;
        int visibleRows = Math.max(1, (panelH - 214) / 82);
        int totalRows = (modules.size() + columns - 1) / columns;
        scrollOffset = Math.max(0, Math.min(scrollOffset, Math.max(0, totalRows - visibleRows)));
        for (int i = 0; i < modules.size(); i++) {
            int col = i % columns;
            int row = i / columns;
            if (row < scrollOffset || row >= scrollOffset + visibleRows) continue;
            int cx = contentX + col * (cardW + gap);
            int cy = y + 88 + (row - scrollOffset) * (cardH + 10);
            drawModule(ctx, cx, cy, cardW, cardH, modules.get(i), mouseX, mouseY);
        }
        if (totalRows > visibleRows) {
            ctx.drawTextWithShadow(textRenderer, menuText("SCROLL  •  " + (scrollOffset + 1) + " / " + totalRows),
                    contentX, y + panelH - 44, MUTED);
        }

        if (selectedTab == 2) {
            int hintY = y + panelH - 72;
            ctx.drawTextWithShadow(textRenderer, menuText("LEFT CLICK  toggle   •   RIGHT CLICK  cycle style"), contentX, hintY, MUTED);
        } else if (selectedTab == 0) {
            int hintY = y + panelH - 72;
            ctx.drawTextWithShadow(textRenderer, menuText("Smooth movement cosmetics • client-side visuals only"), contentX, hintY, MUTED);
        }

        ctx.drawTextWithShadow(textRenderer, menuText("ESC  CLOSE"), x + panelW - 88, y + panelH - 20, 0xFF8F7EA5);
    }

    /** Layered sakura with a tapered, gently swaying trunk, curved limbs and blossom clusters. */
    private void drawSakuraTree(DrawContext ctx, long now) {
        int rootX = width / 2;
        int rootY = height + 12;
        double wind = Math.sin(now / 2100.0) * 7.0;
        // Tapered trunk with subtle bark highlights.
        for (int i = 0; i < 34; i++) {
            double t = i / 33.0;
            int y = rootY - (int)(t * Math.min(390, height * 0.72));
            int x = rootX + (int)(Math.sin(t * 2.4) * 11 + wind * t);
            int half = Math.max(2, 9 - (int)(t * 6));
            ctx.fill(x - half, y - 5, x + half, y + 5, 0x99745B63);
            ctx.fill(x - half + 2, y - 4, x - half + 4, y + 4, 0x668F747A);
        }
        // Branches split into fine twigs; their endpoints sway independently in the breeze.
        for (int branch = 0; branch < 8; branch++) {
            double side = branch % 2 == 0 ? -1.0 : 1.0;
            double t = 0.26 + (branch / 2) * 0.16;
            int originX = rootX + (int)(Math.sin(t * 2.4) * 11 + wind * t);
            int originY = rootY - (int)(t * Math.min(390, height * 0.72));
            int reach = 44 + (branch % 3) * 17;
            int tipX = originX + (int)(side * reach + wind * 0.65);
            int tipY = originY - 38 - (branch % 4) * 13;
            drawSakuraLimb(ctx, originX, originY, tipX, tipY, branch % 3 == 0 ? 4 : 3, 0x997B6069);
            for (int twig = 0; twig < 3; twig++) {
                int tx = originX + (tipX - originX) * (twig + 1) / 4;
                int ty = originY + (tipY - originY) * (twig + 1) / 4;
                int forkX = tx + (int)(side * (13 + twig * 4));
                int forkY = ty - 16 - twig * 5;
                drawSakuraLimb(ctx, tx, ty, forkX, forkY, 2, 0x887B6069);
                drawBlossomCluster(ctx, forkX, forkY, now, branch * 3 + twig);
            }
            drawBlossomCluster(ctx, tipX, tipY, now, branch + 21);
        }
        // Backlit canopy layers: translucent pink petals with pale centers.
        for (int layer = 0; layer < 3; layer++) {
            for (int i = 0; i < 15; i++) {
                int cx = rootX - 115 + Math.floorMod(i * 37 + layer * 19, 220)
                        + (int)(Math.sin(now / 1700.0 + i) * 4);
                int cy = rootY - 300 + Math.floorMod(i * 23 + layer * 31, 150);
                int alpha = 30 + layer * 9;
                ctx.fill(cx - 13, cy - 5, cx + 14, cy + 7, (alpha << 24) | 0xEFAFC8);
                ctx.fill(cx - 6, cy - 11, cx + 8, cy + 11, ((alpha + 8) << 24) | 0xFFD9E5);
                ctx.fill(cx - 2, cy - 2, cx + 3, cy + 3, 0x66FFF8FA);
            }
        }
    }

    private void drawSakuraLimb(DrawContext ctx, int x0, int y0, int x1, int y1, int thickness, int color) {
        int steps = Math.max(1, Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0)));
        for (int i = 0; i <= steps; i++) {
            double t = i / (double)steps;
            int x = (int)Math.round(x0 + (x1 - x0) * t);
            int y = (int)Math.round(y0 + (y1 - y0) * t);
            ctx.fill(x - thickness / 2, y - thickness / 2, x + (thickness + 1) / 2, y + (thickness + 1) / 2, color);
        }
    }

    private void drawBlossomCluster(DrawContext ctx, int cx, int cy, long now, int seed) {
        double sway = Math.sin(now / 720.0 + seed * 0.83) * 3.0;
        int x = cx + (int)sway;
        for (int petal = 0; petal < 5; petal++) {
            double angle = petal * Math.PI * 2.0 / 5.0 + seed * 0.13;
            int px = x + (int)(Math.cos(angle) * 7);
            int py = cy + (int)(Math.sin(angle) * 5);
            ctx.fill(px - 4, py - 3, px + 5, py + 4, 0x99EAA3C1);
            ctx.fill(px - 2, py - 4, px + 3, py + 5, 0x88FFDCE8);
        }
        ctx.fill(x - 2, cy - 2, x + 3, cy + 3, 0x99FFF4F8);
    }

    /** Animated sakura branches and drifting cherry-blossom petals around the white glass UI. */
    private void drawSakuraPetals(DrawContext ctx, long now) {
        for (int side : new int[]{-1, 1}) {
            int baseX = side < 0 ? 8 : width - 18;
            int baseY = height - 12;
            for (int branch = 0; branch < 5; branch++) {
                int bx = baseX + side * branch * 9;
                int by = baseY - branch * 72;
                ctx.fill(bx, by - 2, bx + 3, by + 3, 0xCC927786);
                for (int petal = 0; petal < 7; petal++) {
                    double sway = Math.sin(now / 650.0 + branch + petal * 0.7) * 5.0;
                    int px = bx + side * (12 + petal * 7) + (int)sway;
                    int py = by - 12 - (petal % 3) * 8;
                    ctx.fill(px, py, px + 6, py + 4, 0xBFF0AFC5);
                    ctx.fill(px + 2, py - 2, px + 5, py + 6, 0x99FFD5E2);
                }
            }
        }
        for (int i = 0; i < 36; i++) {
            int x = Math.floorMod(i * 83 + (int)(now / (18 + i % 7)), Math.max(1, width));
            int y = Math.floorMod(i * 47 + (int)(now / (24 + i % 5)), Math.max(1, height));
            int drift = (int)Math.round(Math.sin(now / 500.0 + i) * 5.0);
            ctx.fill(x + drift, y, x + drift + 4, y + 3, 0xBFE8A1B9);
            ctx.fill(x + drift + 1, y - 1, x + drift + 3, y + 4, 0x88FFE2EA);
        }
    }

    private void drawCosmicBackdrop(DrawContext ctx, long now) {
        ctx.fill(0, 0, width, height, 0x16FFF7FA);
        // Slowly drifting, sub-pixel-like star glints instead of static pixel confetti.
        for (int i = 0; i < 54; i++) {
            double phase = now / (i % 5 == 0 ? 1050.0 : 1850.0) + i * 2.17;
            int sx = Math.floorMod((int)(i * 127 + Math.sin(phase) * 18), Math.max(1, width));
            int sy = Math.floorMod((int)(i * 71 + Math.cos(phase * 0.72) * 13), Math.max(1, height));
            int alpha = 36 + (int)(120 * (0.5 + 0.5 * Math.sin(phase * 1.7)));
            int dx = (int)Math.round(Math.cos(phase) * 7.0);
            int dy = (int)Math.round(Math.sin(phase) * 5.0);
            ctx.fill(sx - dx, sy - dy, sx + 1, sy + 1, (alpha / 2 << 24) | 0x000000);
            ctx.fill(sx - dx / 2, sy - dy / 2, sx + 1, sy + 1, (alpha / 2 << 24) | 0x000000);
            ctx.fill(sx, sy, sx + 2, sy + 2, (alpha << 24) | 0x000000);
            ctx.fill(sx, sy, sx + 1, sy + 1, (Math.min(220, alpha + 35) << 24) | 0x000000);
            if (i % 13 == 0) {
                ctx.fill(sx - 3, sy + 1, sx + 4, sy + 2, (alpha / 2 << 24) | 0x000000);
                ctx.fill(sx, sy - 2, sx + 1, sy + 5, (alpha / 3 << 24) | 0xB99BEE);
            }
        }
        // Soft moving nebula ribbons.
        for (int i = 0; i < 5; i++) {
            int bandY = Math.floorMod((int)(now / (70 + i * 19) + i * 163), Math.max(1, height));
            ctx.fill(0, bandY, width, bandY + 1, 0x08000000);
        }
        if (Cart3rSkyRenderer.style == 3) drawSaturn(ctx, width - 105, 78, now);
        else if (Cart3rSkyRenderer.style == 4) drawEclipse(ctx, width - 105, 78, now);
        else drawNebula(ctx, width - 110, 82, now);
    }

    private void drawNebula(DrawContext ctx, int cx, int cy, long now) {
        int pulse = (int)(12 + 8 * (0.5 + 0.5 * Math.sin(now / 900.0)));
        ctx.fill(cx - 36, cy - 18, cx + 36, cy + 18, (pulse << 24) | 0x000000);
        ctx.fill(cx - 24, cy - 12, cx + 24, cy + 12, 0x10000000);
    }

    private void drawSaturn(DrawContext ctx, int cx, int cy, long now) {
        int wobble = (int)(Math.sin(now / 2200.0) * 3);
        ctx.fill(cx - 16, cy - 16 + wobble, cx + 17, cy + 17 + wobble, 0xAA888888);
        ctx.fill(cx - 12, cy - 12 + wobble, cx + 13, cy + 13 + wobble, 0xFF777777);
        ctx.fill(cx - 9, cy - 9 + wobble, cx + 10, cy + 10 + wobble, 0xFFAAAAAA);
        for (int i = 0; i < 5; i++) {
            int yy = cy - 8 + i * 4 + wobble;
            ctx.fill(cx - 31 - i * 2, yy, cx + 32 + i * 2, yy + 2, 0x55888888);
        }
        ctx.fill(cx - 48, cy + 1, cx + 48, cy + 3, 0x66888888);
    }

    private void drawEclipse(DrawContext ctx, int cx, int cy, long now) {
        int pulse = (int)(55 + 35 * (0.5 + 0.5 * Math.sin(now / 700.0)));
        ctx.fill(cx - 25, cy - 25, cx + 25, cy + 25, (pulse << 24) | 0x000000);
        ctx.fill(cx - 18, cy - 18, cx + 18, cy + 18, 0xFF080808);
        ctx.fill(cx + 7, cy - 16, cx + 25, cy + 16, 0xFF171021);
    }

    private void drawWrapped(DrawContext ctx, String value, int x, int y, int maxWidth, int maxLines, int color) {
        String text = value == null ? "" : value;
        if (text.isBlank()) return;
        StringBuilder line = new StringBuilder();
        int lineNo = 0;
        for (String word : text.split(" ")) {
            String candidate = line.isEmpty() ? word : line + " " + word;
            if (textRenderer.getWidth(candidate) > maxWidth && !line.isEmpty()) {
                ctx.drawTextWithShadow(textRenderer, menuText(line.toString()), x, y + lineNo * 11, color);
                line.setLength(0);
                line.append(word);
                if (++lineNo >= maxLines) return;
            } else {
                if (!line.isEmpty()) line.append(' ');
                line.append(word);
            }
        }
        if (!line.isEmpty() && lineNo < maxLines)
            ctx.drawTextWithShadow(textRenderer, menuText(line.toString()), x, y + lineNo * 11, color);
    }

    private void drawModule(DrawContext ctx, int x, int y, int w, int h, String id, int mouseX, int mouseY) {
        boolean enabled = moduleEnabled(id);
        boolean hover = inside(mouseX, mouseY, x, y, w, h);
        int pulse = (int)(12 + 9 * (0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 190.0)));
        glass(ctx, x, y, w, h, hover ? ((0x38 + pulse) << 24) | 0xFFF0F5 : 0x30FFF7FA,
                hover ? 0xFFFFB7D2 : 0x88FFD7E5);
        ctx.drawTextWithShadow(textRenderer, menuText(moduleName(id)), x + 13, y + 12, enabled ? WHITE : MUTED);
        ctx.drawTextWithShadow(textRenderer, menuText(textRenderer.trimToWidth(moduleDescription(id), Math.max(40, w - 26))), x + 13, y + 31, 0xFFAA9DBB);
        int pillX = x + w - 48;
        ctx.fill(pillX, y + 46, pillX + 36, y + 65, enabled ? 0x30000000 : 0x30FFF7FA);
        ctx.drawCenteredTextWithShadow(textRenderer, menuText(enabled ? "ON" : "OFF"), pillX + 18, y + 51,
                enabled ? 0xFFE9D9FF : 0xFFB7A9C9);
        String style = moduleStyle(id);
        if (!style.isBlank()) ctx.drawTextWithShadow(textRenderer, menuText(textRenderer.trimToWidth(style, Math.max(30, w - 82))), x + 13, y + 51, 0xFFD6B7FF);
        int sliderValue = switch (id) {
            case "aimAssist" -> CombatVisuals.aimAssistStrength;
            case "triggerBot" -> CombatVisuals.triggerReach * 100 / 6;
            case "autoCrystal" -> (21 - CombatVisuals.crystalDelay) * 5;
            default -> -1;
        };
        if (sliderValue >= 0) {
            int sx = x + 13, sy = y + 67, sw = w - 26;
            ctx.fill(sx, sy, sx + sw, sy + 2, 0x55FFFFFF);
            ctx.fill(sx, sy, sx + sw * Math.max(0, Math.min(100, sliderValue)) / 100, sy + 2, 0xFFFF72B6);
        }
    }

    private void glass(DrawContext ctx, int x, int y, int w, int h, int fill, int edge) {
        ctx.fill(x + 3, y, x + w - 3, y + h, fill);
        ctx.fill(x, y + 3, x + 3, y + h - 3, fill);
        ctx.fill(x + w - 3, y + 3, x + w, y + h - 3, fill);
        ctx.fill(x + 6, y + 1, x + w - 6, y + 2, edge);
        ctx.fill(x + 6, y + 3, x + w - 6, y + 4, 0x22FFFFFF);
        ctx.fill(x + 2, y + 5, x + 3, y + h - 5, edge & 0x55FFFFFF);
        ctx.fill(x + w - 3, y + 5, x + w - 2, y + h - 5, edge & 0x44FFFFFF);
        ctx.fill(x + 6, y + h - 2, x + w - 6, y + h - 1, 0x33FFFFFF);
    }

    private String skyName() { return Cart3rSkyRenderer.getStyleName(); }
    private String tabSubtitle() {
        return switch (selectedTab) {
            case 0 -> "Movement cosmetics, trails and landing choreography";
            case 1 -> "Target visuals, combat feedback and weapon feel";
            case 2 -> "Player cosmetics, world accents and visual styles";
            default -> "HUD widgets and on-screen layout";
        };
    }

    private List<String> modulesForTab() {
        return switch (selectedTab) {
            case 0 -> List.of("trails", "speed", "jump", "landing", "circle", "ambient", "jumpStyle", "jumpBright", "wings", "trailStyle", "wingStyle");
            case 1 -> List.of("targetAura", "mobAura", "aimAssist", "triggerBot", "autoTotem", "autoCrystal", "autoArmor", "targetHighlight", "friendTarget", "betterGlow", "killEffect", "pearl", "block", "hitSound", "soundStyle", "sword", "swordStyle");
            case 2 -> List.of("hat", "hatStyle", "hatColor", "crosshair", "playerList", "handShader", "wingStyle", "sky");
            case 3 -> List.of("hud", "coordinates", "keystrokes", "ping", "cps", "armor", "mainScale", "keysScale", "armorScale", "hudEditor");
            default -> List.of("targetAura", "mobAura", "aimAssist", "triggerBot", "autoTotem", "autoCrystal", "autoArmor", "targetHighlight", "betterGlow", "pearl", "block", "friendTarget", "killEffect", "sword", "wings", "trails", "speed");
        };
    }

    private String moduleName(String id) {
        return switch (id) {
            case "trails" -> "Player Trails"; case "speed" -> "Velocity Aura"; case "jump" -> "Jump Rings";
            case "landing" -> "Landing Burst"; case "circle" -> "Ground Circles"; case "ambient" -> "Ambient Particles"; case "wings" -> "Animated Wings";
            case "trailStyle" -> "Trail Style"; case "jumpStyle" -> "Jump Ring Style"; case "jumpBright" -> "Jump Brightness"; case "wingStyle" -> "Wing Style";
            case "targetAura" -> "Target Aura"; case "mobAura" -> "Hostile Mob KillAura";
            case "aimAssist" -> "Aim Assist"; case "triggerBot" -> "Trigger Bot"; case "autoTotem" -> "Automatic Totem"; case "autoCrystal" -> "Auto Crystal"; case "autoArmor" -> "Auto Armor"; case "targetHighlight" -> "Target Outline"; case "friendTarget" -> "Friend Target"; case "betterGlow" -> "Better Glow"; case "killEffect" -> "Kill Effect";
            case "pearl" -> "Pearl Trail"; case "block" -> "Block ESP"; case "hitSound" -> "Hit Sounds";
            case "soundStyle" -> "Sound Profile"; case "sword" -> "Sword Animations"; case "swordStyle" -> "Sword Style";
            case "hat" -> "China Hat"; case "hatStyle" -> "Hat Shape"; case "hatColor" -> "Cosmetic Palette";
            case "crosshair" -> "Custom Crosshair"; case "playerList" -> "Player List"; case "handShader" -> "Hand Shader";
            case "sky" -> "World Sky"; case "hud" -> "Main HUD"; case "coordinates" -> "Coordinates";
            case "keystrokes" -> "Keystrokes"; case "ping" -> "Ping"; case "cps" -> "CPS Counter";
            case "armor" -> "Armor HUD"; case "mainScale" -> "Main HUD Scale"; case "keysScale" -> "Keystrokes Scale"; case "armorScale" -> "Armor HUD Scale"; default -> "HUD Editor";
        };
    }

    private String moduleDescription(String id) {
        return switch (id) {
            case "targetAura" -> "Orbit aura or floating Crystalis shards around target";
            case "mobAura" -> "Automatically attacks hostile mobs only within 4.25 blocks";
            case "aimAssist" -> "Smooth camera assistance; right-click cycles strength";
            case "triggerBot" -> "Attacks the living entity under your crosshair";
            case "autoTotem" -> "Moves a totem into the offhand when available";
            case "autoCrystal" -> "Places crystals on targeted obsidian or bedrock; right-click adjusts delay";
            case "autoArmor" -> "Quick-equips armor from the main inventory when available";
            case "killEffect" -> "Totem-like particle burst when your tracked target dies";
            case "friendTarget" -> "Mark the player under your crosshair as a local friend";
            case "betterGlow" -> "Bright double outline for glowing entities";
            case "sword" -> "Custom first-person sword swing curves";
            case "hat" -> "Hide local hat in first-person view";
            case "sky" -> "Replace the Overworld sky with CART3R 3D celestial scene";
            case "hudEditor" -> "Drag widgets to reposition them";
            case "mainScale", "keysScale", "armorScale" -> "Right-click to resize in 5% steps; left-click resets to 100%";
            case "trailStyle" -> "Ribbon, pulse, dash or aurora";
            case "jumpStyle" -> "Triple halo, orbit, shockwave or starburst";
            case "jumpBright" -> "Adjust the brightness of jump circles independently";
            case "ambient" -> "Slow floating motes around the local player";
            case "wingStyle" -> "Angel, ethereal or cyber wings";
            case "hatStyle" -> "Cycle six silhouette presets";
            case "hatColor" -> "Violet, ice, rose, gold and more";
            case "swordStyle" -> "Smooth, snap, heavy, arc or vanilla";
            case "soundStyle" -> "Cycle hit sound profiles";
            case "handShader" -> "Lavender, glass or inverted first-person arm tint";
            default -> "Client-side setting • visual only";
        };
    }

    private String moduleStyle(String id) {
        return switch (id) {
            case "trailStyle" -> VisualEffectsRenderer.getTrailStyleName();
            case "targetAura" -> CombatVisuals.getTargetStyleName();
            case "aimAssist" -> CombatVisuals.aimAssistStrength + "% power";
            case "triggerBot" -> CombatVisuals.triggerReach + " block reach";
            case "autoCrystal" -> "speed " + (21 - CombatVisuals.crystalDelay) + "/20";
            case "jumpStyle" -> VisualEffectsRenderer.getJumpStyleName();
            case "jumpBright" -> VisualEffectsRenderer.jumpBrightness + "%";
            case "wingStyle" -> ChinaHatRenderer.getWingStyleName();
            case "hatStyle" -> ChinaHatRenderer.getStyleName();
            case "hatColor" -> ChinaHatRenderer.getColorStyleName();
            case "swordStyle" -> SwordAnimations.getStyleName();
            case "soundStyle" -> HitSoundEffects.getStyleName();
            case "sky" -> skyName();
            case "handShader" -> HandShader.getStyleName();
            case "mainScale" -> Cart3rHUD.mainScale + "%";
            case "keysScale" -> Cart3rHUD.keysScale + "%";
            case "armorScale" -> Cart3rHUD.armorScale + "%";
            default -> "";
        };
    }

    private boolean moduleEnabled(String id) {
        return switch (id) {
            case "trails" -> VisualEffectsRenderer.trailsEnabled;
            case "speed" -> VisualEffectsRenderer.speedEnabled;
            case "jump" -> VisualEffectsRenderer.jumpEnabled;
            case "jumpBright" -> VisualEffectsRenderer.jumpBrightness > 0;
            case "landing" -> VisualEffectsRenderer.landingEnabled;
            case "ambient" -> VisualEffectsRenderer.ambientEnabled;
            case "circle" -> VisualEffectsRenderer.circleEnabled;
            case "wings" -> ChinaHatRenderer.wingsEnabled;
            case "targetAura" -> CombatVisuals.targetRenderEnabled;
            case "mobAura" -> CombatVisuals.hostileMobAuraEnabled;
            case "aimAssist" -> CombatVisuals.aimAssistEnabled; case "triggerBot" -> CombatVisuals.triggerBotEnabled;
            case "autoTotem" -> CombatVisuals.autoTotemEnabled; case "autoCrystal" -> CombatVisuals.autoCrystalEnabled; case "autoArmor" -> CombatVisuals.autoArmorEnabled;
            case "targetHighlight" -> CombatVisuals.targetHighlightEnabled;
            case "killEffect" -> CombatVisuals.killEffectEnabled;
            case "friendTarget" -> FriendsManager.isCurrentTargetFriend();
            case "betterGlow" -> CombatVisuals.betterGlowEnabled;
            case "pearl" -> CombatVisuals.pearlTrailEnabled;
            case "block" -> CombatVisuals.blockHighlightEnabled;
            case "hitSound" -> HitSoundEffects.enabled;
            case "sword" -> SwordAnimations.enabled;
            case "hat" -> ChinaHatRenderer.enabled;
            case "crosshair" -> CrosshairVisuals.enabled;
            case "playerList" -> PlayerListVisuals.enabled;
            case "handShader" -> HandShader.enabled;
            case "hud" -> Cart3rHUD.enabled;
            case "coordinates" -> Cart3rHUD.showCoordinates;
            case "keystrokes" -> Cart3rHUD.showKeystrokes;
            case "ping" -> Cart3rHUD.showPing;
            case "cps" -> Cart3rHUD.showCPS;
            case "armor" -> Cart3rHUD.showArmor;
            case "mainScale" -> Cart3rHUD.mainScale != 100;
            case "keysScale" -> Cart3rHUD.keysScale != 100;
            case "armorScale" -> Cart3rHUD.armorScale != 100;
            case "sky" -> Cart3rSkyRenderer.enabled;
            default -> false;
        };
    }

    private void toggle(String id, int button) {
        if (button == 1) {
            switch (id) {
                case "trailStyle" -> VisualEffectsRenderer.nextTrailStyle();
                case "targetAura" -> CombatVisuals.nextTargetStyle();
                case "aimAssist" -> CombatVisuals.aimAssistStrength = CombatVisuals.aimAssistStrength >= 100 ? 10 : CombatVisuals.aimAssistStrength + 10;
                case "triggerBot" -> CombatVisuals.triggerReach = CombatVisuals.triggerReach >= 6 ? 2 : CombatVisuals.triggerReach + 1;
                case "autoCrystal" -> CombatVisuals.crystalDelay = CombatVisuals.crystalDelay >= 20 ? 1 : CombatVisuals.crystalDelay + 1;
                case "jumpStyle" -> VisualEffectsRenderer.nextJumpStyle();
                case "jumpBright" -> VisualEffectsRenderer.nextJumpBrightness();
                case "wingStyle" -> ChinaHatRenderer.nextWingStyle();
                case "hatStyle" -> ChinaHatRenderer.nextStyle();
                case "hatColor" -> ChinaHatRenderer.nextColorStyle();
                case "swordStyle" -> SwordAnimations.nextStyle();
                case "soundStyle" -> HitSoundEffects.nextStyle();
                case "handShader" -> HandShader.nextStyle();
                case "mainScale" -> Cart3rHUD.nextMainScale();
                case "keysScale" -> Cart3rHUD.nextKeysScale();
                case "armorScale" -> Cart3rHUD.nextArmorScale();
                case "sky" -> Cart3rSkyRenderer.nextStyle();
                default -> { return; }
            }
        } else {
            switch (id) {
                case "trails" -> VisualEffectsRenderer.trailsEnabled = !VisualEffectsRenderer.trailsEnabled;
                case "speed" -> VisualEffectsRenderer.speedEnabled = !VisualEffectsRenderer.speedEnabled;
                case "jump" -> VisualEffectsRenderer.jumpEnabled = !VisualEffectsRenderer.jumpEnabled;
                case "jumpBright" -> VisualEffectsRenderer.jumpBrightness = VisualEffectsRenderer.jumpBrightness > 0 ? 0 : 85;
                case "landing" -> VisualEffectsRenderer.landingEnabled = !VisualEffectsRenderer.landingEnabled;
                case "ambient" -> VisualEffectsRenderer.ambientEnabled = !VisualEffectsRenderer.ambientEnabled;
                case "circle" -> VisualEffectsRenderer.circleEnabled = !VisualEffectsRenderer.circleEnabled;
                case "wings" -> ChinaHatRenderer.wingsEnabled = !ChinaHatRenderer.wingsEnabled;
                case "targetAura" -> CombatVisuals.targetRenderEnabled = !CombatVisuals.targetRenderEnabled;
                case "mobAura" -> CombatVisuals.hostileMobAuraEnabled = !CombatVisuals.hostileMobAuraEnabled;
                case "aimAssist" -> CombatVisuals.aimAssistEnabled = !CombatVisuals.aimAssistEnabled;
                case "triggerBot" -> CombatVisuals.triggerBotEnabled = !CombatVisuals.triggerBotEnabled;
                case "autoTotem" -> CombatVisuals.autoTotemEnabled = !CombatVisuals.autoTotemEnabled;
                case "autoCrystal" -> CombatVisuals.autoCrystalEnabled = !CombatVisuals.autoCrystalEnabled;
                case "autoArmor" -> CombatVisuals.autoArmorEnabled = !CombatVisuals.autoArmorEnabled;
                case "targetHighlight" -> CombatVisuals.targetHighlightEnabled = !CombatVisuals.targetHighlightEnabled;
                case "killEffect" -> CombatVisuals.killEffectEnabled = !CombatVisuals.killEffectEnabled;
                case "friendTarget" -> FriendsManager.toggleCurrentTarget();
                case "betterGlow" -> CombatVisuals.betterGlowEnabled = !CombatVisuals.betterGlowEnabled;
                case "pearl" -> CombatVisuals.pearlTrailEnabled = !CombatVisuals.pearlTrailEnabled;
                case "block" -> CombatVisuals.blockHighlightEnabled = !CombatVisuals.blockHighlightEnabled;
                case "hitSound" -> HitSoundEffects.enabled = !HitSoundEffects.enabled;
                case "sword" -> SwordAnimations.enabled = !SwordAnimations.enabled;
                case "hat" -> ChinaHatRenderer.enabled = !ChinaHatRenderer.enabled;
                case "crosshair" -> CrosshairVisuals.enabled = !CrosshairVisuals.enabled;
                case "playerList" -> PlayerListVisuals.enabled = !PlayerListVisuals.enabled;
                case "handShader" -> HandShader.enabled = !HandShader.enabled;
                case "sky" -> Cart3rSkyRenderer.enabled = !Cart3rSkyRenderer.enabled;
                case "hud" -> Cart3rHUD.enabled = !Cart3rHUD.enabled;
                case "coordinates" -> Cart3rHUD.showCoordinates = !Cart3rHUD.showCoordinates;
                case "keystrokes" -> Cart3rHUD.showKeystrokes = !Cart3rHUD.showKeystrokes;
                case "ping" -> Cart3rHUD.showPing = !Cart3rHUD.showPing;
                case "cps" -> Cart3rHUD.showCPS = !Cart3rHUD.showCPS;
                case "armor" -> Cart3rHUD.showArmor = !Cart3rHUD.showArmor;
                case "mainScale" -> Cart3rHUD.mainScale = 100;
                case "keysScale" -> Cart3rHUD.keysScale = 100;
                case "armorScale" -> Cart3rHUD.armorScale = 100;
                case "hudEditor" -> MinecraftClient.getInstance().setScreen(new HudEditorScreen());
                default -> { return; }
            }
        }
        Cart3rClickScreen.saveSettings();
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int panelW = Math.min(1120, width - 36);
        int panelH = Math.min(690, height - 32);
        int x = (width - panelW) / 2, y = (height - panelH) / 2;
        int railW = 164;
        if (inside((int)mx, (int)my, x + panelW - 176, y + 16, 150, 34)) {
            Cart3rClickScreen.saveSettings();
            return true;
        }
        int contentX = x + railW + 24;
        int contentW = panelW - railW - 48;

        for (int i = 0; i < TABS.length; i++) {
            int ty = y + 104 + i * 54;
            if (inside((int)mx, (int)my, x + 10, ty - 7, railW - 20, 43)) {
                selectedTab = i;
                tabChangedAt = System.currentTimeMillis();
                scrollOffset = 0;
                return true;
            }
        }
        int skyY = y + panelH - 86;
        if (inside((int)mx, (int)my, x + 14, skyY, railW - 28, 48)) {
            Cart3rSkyRenderer.nextStyle();
            return true;
        }


        List<String> modules = modulesForTab();
        int columns = contentW >= 560 ? 2 : 1;
        int gap = 12;
        int cardW = (contentW - gap * (columns - 1)) / columns;
        int visibleRows = Math.max(1, (panelH - 214) / 82);
        for (int i = 0; i < modules.size(); i++) {
            int col = i % columns, row = i / columns;
            if (row < scrollOffset || row >= scrollOffset + visibleRows) continue;
            int cx = contentX + col * (cardW + gap), cy = y + 88 + (row - scrollOffset) * 82;
            if (inside((int)mx, (int)my, cx, cy, cardW, 72)) {
                toggle(modules.get(i), button);
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        int panelH = Math.min(690, height - 32);
        int contentW = Math.min(1120, width - 36) - 164 - 48;
        int columns = contentW >= 560 ? 2 : 1;
        int totalRows = (modulesForTab().size() + columns - 1) / columns;
        int visibleRows = Math.max(1, (panelH - 214) / 82);
        int maxOffset = Math.max(0, totalRows - visibleRows);
        scrollOffset = Math.max(0, Math.min(maxOffset, scrollOffset - (int)Math.signum(verticalAmount)));
        return true;
    }

    private boolean inside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    @Override public boolean shouldPause() { return false; }
}
