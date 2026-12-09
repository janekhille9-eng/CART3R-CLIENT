package cart3r.client.gui;

import cart3r.client.Cart3rClient;
import cart3r.client.hud.Cart3rHUD;
import cart3r.client.spotify.SpotifyManager;
import cart3r.client.spotify.SpotifyScreen;
import cart3r.client.theme.ClientTheme;
import cart3r.client.visuals.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;

import java.util.ArrayList;
import java.util.List;

/** Full-screen, translucent CART3R control room with persistent category and Spotify rails. */
public final class CinematicMenuScreen extends Screen {
    private static int WHITE = 0xFFF7F1FF;
    private static int MUTED = 0xFFB7A9C9;
    private static int PURPLE = 0xFFD4B0FF;
    private static final String[] TABS = {"MOVEMENT", "COMBAT", "VISUALS", "HUD", "SKY"};
    private int selectedTab = 0;
    private int skyStyle = 0;
    private int scrollOffset = 0;
    private long openedAt;
    private long tabChangedAt = System.currentTimeMillis();
    private int panelOffsetX = 0, panelOffsetY = 0;
    private boolean draggingPanel = false;
    private double dragStartX, dragStartY;
    private int dragOriginX, dragOriginY;

    public CinematicMenuScreen() {
        super(Text.literal("CART3R // COSMIC GLASS"));
    }

    @Override
    protected void init() {
        openedAt = System.currentTimeMillis();
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        long now = System.currentTimeMillis();
        ClientTheme.Palette palette = ClientTheme.current();
        WHITE = palette.text; MUTED = palette.muted; PURPLE = palette.accent;
        // The animated celestial layer stays subtle so the live world remains readable.
        drawCosmicBackdrop(ctx, now);

        int panelW = Math.min(1040, width - 36);
        int panelH = Math.min(650, height - 32);
        int x = (width - panelW) / 2 + panelOffsetX;
        int y = (height - panelH) / 2 + panelOffsetY;
        int railW = 164;
        int spotifyW = 204;
        int contentX = x + railW + 22;
        int contentW = panelW - railW - spotifyW - 56;
        int spotifyX = x + panelW - spotifyW - 14;

        // Main frosted-glass shell. The low-alpha fill intentionally leaves the world visible.
        glass(ctx, x, y, panelW, panelH, 0x1CFFFFFF, 0x88FFFFFF);
        ctx.fill(x + railW, y + 18, x + railW + 1, y + panelH - 18, 0x33FFFFFF);
        ctx.fill(spotifyX - 10, y + 18, spotifyX - 9, y + panelH - 18, 0x33FFFFFF);

        ctx.fill(x + 18, y + 9, x + panelW - 18, y + 10, 0x55FFFFFF);
        ctx.fill(x + panelW / 2 - 22, y + 6, x + panelW / 2 + 22, y + 8, 0x88FFFFFF);
        ctx.drawTextWithShadow(textRenderer, Text.literal("C A R T 3 R"), x + 24, y + 24, PURPLE);
        ctx.drawTextWithShadow(textRenderer, Text.literal("COSMIC CONTROL  /  " + Cart3rClient.VERSION), x + 24, y + 43, MUTED);
        ctx.drawTextWithShadow(textRenderer, Text.literal("● LIVE CLIENT"), x + 24, y + panelH - 31, PURPLE);

        // Horizontal Liquid Glass workspace dock. The active tab glides into place.
        int tabY = y + 62;
        int tabGap = 8;
        int tabW = (contentW - tabGap * (TABS.length - 1)) / TABS.length;
        double tabEase = Math.min(1.0, (now - tabChangedAt) / 280.0);
        tabEase = 1.0 - Math.pow(1.0 - tabEase, 3.0);
        for (int i = 0; i < TABS.length; i++) {
            int tx = contentX + i * (tabW + tabGap);
            boolean active = selectedTab == i;
            boolean hover = inside(mouseX, mouseY, tx, tabY, tabW, 34);
            if (active || hover) {
                int alpha = active ? (int)(0x20 + 0x28 * tabEase) : 0x20;
                glass(ctx, tx, tabY, tabW, 34, (alpha << 24) | 0x105D91,
                        active ? 0xCC83EFFF : 0x667ADFFF);
            }
            ctx.drawCenteredTextWithShadow(textRenderer,
                    Text.literal((active ? "◆  " : "◇  ") + TABS[i]),
                    tx + tabW / 2, tabY + 12, active ? WHITE : MUTED);
        }

        // Theme selector: first preset is Diamond Ice, second is Amethyst.
        int themeY = y + 350;
        ctx.drawTextWithShadow(textRenderer, Text.literal("THEME CUSTOMIZER"), x + 20, themeY, MUTED);
        for (int i = 0; i < 2; i++) {
            int by = themeY + 18 + i * 31;
            ClientTheme.Palette option = ClientTheme.Palette.values()[i];
            boolean activeTheme = ClientTheme.index() == i;
            glass(ctx, x + 12, by, railW - 24, 25,
                    activeTheme ? (i == 0 ? 0x403B9BC8 : 0x402D1D58) : 0x20105A88,
                    activeTheme ? option.bright : option.edge);
            ctx.fill(x + 19, by + 8, x + 27, by + 16, 0x99FFFFFF);
            ctx.drawTextWithShadow(textRenderer, Text.literal(option.label), x + 34, by + 8,
                    activeTheme ? option.text : option.muted);
        }

        // Sky preset control is visual-only and changes the menu's animated ambience.
        int skyY = y + panelH - 86;
        glass(ctx, x + 14, skyY, railW - 28, 48, 0x28105A88, 0x776FCBFF);
        ctx.drawTextWithShadow(textRenderer, Text.literal("SKYSCAPE"), x + 25, skyY + 8, 0xFFBFA2E8);
        ctx.drawTextWithShadow(textRenderer, Text.literal(skyName()), x + 25, skyY + 25, WHITE);

        // Content heading and subheading.
        ctx.drawTextWithShadow(textRenderer, Text.literal(TABS[selectedTab]), contentX, y + 28, 0xFFE7D5FF);
        ctx.drawTextWithShadow(textRenderer, Text.literal(tabSubtitle()), contentX, y + 46, MUTED);
        ctx.fill(contentX, y + 68, contentX + contentW, y + 69, 0x33FFFFFF);

        List<String> modules = modulesForTab();
        int columns = contentW >= 360 ? 2 : 1;
        int gap = 12;
        int cardW = (contentW - gap * (columns - 1)) / columns;
        int cardH = 72;
        int visibleRows = Math.max(1, (panelH - 238) / 82);
        int totalRows = (modules.size() + columns - 1) / columns;
        scrollOffset = Math.max(0, Math.min(scrollOffset, Math.max(0, totalRows - visibleRows)));
        for (int i = 0; i < modules.size(); i++) {
            int col = i % columns;
            int row = i / columns;
            if (row < scrollOffset || row >= scrollOffset + visibleRows) continue;
            int cx = contentX + col * (cardW + gap);
            int cy = y + 112 + (row - scrollOffset) * (cardH + 10);
            drawModule(ctx, cx, cy, cardW, cardH, modules.get(i), mouseX, mouseY);
        }
        if (totalRows > visibleRows) {
            ctx.drawTextWithShadow(textRenderer, Text.literal("SCROLL  •  " + (scrollOffset + 1) + " / " + totalRows),
                    contentX, y + panelH - 44, MUTED);
        }

        if (selectedTab == 4) {\n            ctx.drawTextWithShadow(textRenderer, Text.literal("SELECT A CELESTIAL WORLD • CLICK A PRESET"), contentX, y + panelH - 72, MUTED);\n        } else if (selectedTab == 2) {
            int hintY = y + panelH - 72;
            ctx.drawTextWithShadow(textRenderer, Text.literal("LEFT CLICK  toggle   •   RIGHT CLICK  cycle style"), contentX, hintY, MUTED);
        } else if (selectedTab == 0) {
            int hintY = y + panelH - 72;
            ctx.drawTextWithShadow(textRenderer, Text.literal("Smooth movement cosmetics • client-side visuals only"), contentX, hintY, MUTED);
        }

        drawSpotifyRail(ctx, spotifyX, y + 18, spotifyW, panelH - 36, mouseX, mouseY, now);
        ctx.drawTextWithShadow(textRenderer, Text.literal("ESC  CLOSE"), x + panelW - 88, y + panelH - 20, 0xFF8F7EA5);
    }

    private void drawCosmicBackdrop(DrawContext ctx, long now) {
        // Intentionally no full-screen tint, stars or vignette: gameplay must remain clear.
        // Slowly drifting, sub-pixel-like star glints instead of static pixel confetti.
        for (int i = 0; i < 118; i++) {
            double phase = now / (i % 5 == 0 ? 1050.0 : 1850.0) + i * 2.17;
            int sx = Math.floorMod((int)(i * 127 + Math.sin(phase) * 18), Math.max(1, width));
            int sy = Math.floorMod((int)(i * 71 + Math.cos(phase * 0.72) * 13), Math.max(1, height));
            int alpha = 36 + (int)(120 * (0.5 + 0.5 * Math.sin(phase * 1.7)));
            int dx = (int)Math.round(Math.cos(phase) * 7.0);
            int dy = (int)Math.round(Math.sin(phase) * 5.0);
            ctx.fill(sx - dx, sy - dy, sx + 1, sy + 1, (alpha / 2 << 24) | 0x08050D);
            ctx.fill(sx - dx / 2, sy - dy / 2, sx + 1, sy + 1, (alpha / 2 << 24) | 0x000000);
            ctx.fill(sx, sy, sx + 2, sy + 2, (alpha << 24) | 0x08050D);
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
        int cx = width - 112, cy = 88;
        switch (skyStyle) {
            case 1 -> drawEclipse(ctx, cx, cy, now);
            case 2 -> drawAurora(ctx, now, 0xFF35D6A0);
            case 3 -> drawStorm(ctx, now);
            case 4 -> drawSaturn(ctx, cx, cy, now);
            case 5 -> drawPlanet(ctx, cx, cy, now, 0xFFB97843, 0xFF6D382B);
            case 6 -> drawMoon(ctx, cx, cy, now);
            case 7 -> drawAurora(ctx, now, 0xFF7C8CFF);
            default -> drawNebula(ctx, cx, cy, now);
        }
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

    private void drawAurora(DrawContext ctx, long now, int color) {
        int rgb = color & 0xFFFFFF;
        for (int band = 0; band < 7; band++) {
            double phase = now / (1150.0 + band * 170.0) + band * 1.7;
            int y = height / 3 + band * 23 + (int)(Math.sin(phase) * 24);
            int x = (int)(width * (0.12 + 0.1 * Math.sin(phase * 0.7)));
            int alpha = 10 + (int)(12 * (0.5 + 0.5 * Math.sin(phase)));
            ctx.fill(x, y, Math.min(width, x + width / 2), y + 2, (alpha << 24) | rgb);
        }
    }

    private void drawStorm(DrawContext ctx, long now) {
        for (int i = 0; i < 16; i++) {
            int x = Math.floorMod((int)(i * 97 + now / (9 + i % 4)), Math.max(1, width));
            int y = Math.floorMod((int)(i * 61 + now / 31), Math.max(1, height));
            int len = 5 + i % 11;
            ctx.fill(x, y, Math.min(width, x + len), y + 1, 0x668A9CC8);
        }
        drawPlanet(ctx, width - 112, 88, now, 0xFF56677F, 0xFF202A3A);
    }

    private void drawPlanet(DrawContext ctx, int cx, int cy, long now, int light, int dark) {
        int bob = (int)(Math.sin(now / 1700.0) * 3);
        ctx.fill(cx - 23, cy - 23 + bob, cx + 24, cy + 24 + bob, 0x223A5D88);
        ctx.fill(cx - 17, cy - 17 + bob, cx + 18, cy + 18 + bob, dark);
        ctx.fill(cx - 13, cy - 16 + bob, cx + 10, cy + 15 + bob, light);
        ctx.fill(cx - 8, cy - 11 + bob, cx + 5, cy - 7 + bob, 0x66888888);
        ctx.fill(cx - 12, cy + 2 + bob, cx + 12, cy + 5 + bob, 0x55888888);
    }

    private void drawMoon(DrawContext ctx, int cx, int cy, long now) {
        int bob = (int)(Math.sin(now / 1900.0) * 2);
        ctx.fill(cx - 23, cy - 23 + bob, cx + 24, cy + 24 + bob, 0x223F4C70);
        ctx.fill(cx - 17, cy - 17 + bob, cx + 18, cy + 18 + bob, 0xFFE0E4EF);
        ctx.fill(cx - 8, cy - 9 + bob, cx - 2, cy - 3 + bob, 0xFFB9C0D0);
        ctx.fill(cx + 5, cy + 4 + bob, cx + 12, cy + 11 + bob, 0xFFB9C0D0);
        ctx.fill(cx - 11, cy + 8 + bob, cx - 6, cy + 13 + bob, 0xFFB9C0D0);
    }

    private void drawSpotifyRail(DrawContext ctx, int x, int y, int w, int h, int mouseX, int mouseY, long now) {
        glass(ctx, x, y, w, h, 0x16FFFFFF, 0x66FFFFFF);
        glass(ctx, x + 9, y + 8, w - 18, 43, 0x12FFFFFF, 0x44FFFFFF);
        ctx.drawTextWithShadow(textRenderer, Text.literal("♫  SPOTIFY"), x + 17, y + 16, PURPLE);
        ctx.drawTextWithShadow(textRenderer, Text.literal(SpotifyManager.isConnected() ? "CONNECTED" : "NOT CONNECTED"), x + 17, y + 33, MUTED);
        int art = Math.min(w - 30, Math.max(76, h / 4));
        int artX = x + (w - art) / 2, artY = y + 62, cx = artX + art / 2, cy = artY + art / 2;
        glass(ctx, artX, artY, art, art, 0x10FFFFFF, 0x44FFFFFF);
        double phase = now / 620.0;
        for (int ring = 0; ring < 3; ring++) {
            int radius = art / 2 - 12 - ring * 13, alpha = 45 + (int)(35 * (0.5 + 0.5 * Math.sin(phase + ring)));
            for (int line = -1; line <= 1; line++) {
                int half = Math.max(3, (int)(radius * Math.sqrt(Math.max(0.0, 1.0 - (line * 0.42) * (line * 0.42)))));
                int yy = cy + line * 3 + (int)(Math.sin(phase + ring * 0.8) * 2);
                ctx.fill(cx - half, yy, cx + half, yy + 1, (alpha << 24) | 0xFFFFFF);
            }
        }
        int textY = artY + art + 13;
        glass(ctx, x + 10, textY - 5, w - 20, 88, 0x10FFFFFF, 0x33FFFFFF);
        ctx.drawTextWithShadow(textRenderer, Text.literal("NOW PLAYING"), x + 17, textY + 2, MUTED);
        drawWrapped(ctx, SpotifyManager.getTrack(), x + 17, textY + 17, w - 34, 2, WHITE);
        drawWrapped(ctx, SpotifyManager.getArtist().isBlank() ? "Connect Spotify to show playback" : SpotifyManager.getArtist(), x + 17, textY + 41, w - 34, 2, MUTED);
        drawWrapped(ctx, SpotifyManager.getStatus(), x + 17, textY + 62, w - 34, 2, PURPLE);
        int barsY = Math.min(y + h - 143, textY + 91), barsW = w - 34;
        for (int i = 0; i < 22; i++) {
            double wave = 0.5 + 0.5 * Math.sin(i * 0.39 + phase * (SpotifyManager.isPlaying() ? 1.6 : 0.25));
            int barH = 3 + (int)(wave * (SpotifyManager.isPlaying() ? 17 : 4)), bx = x + 17 + i * barsW / 22;
            ctx.fill(bx, barsY + 18 - barH, bx + 3, barsY + 18, ((55 + (int)(55 * wave)) << 24) | 0xFFFFFF);
        }
        ctx.drawTextWithShadow(textRenderer, Text.literal(SpotifyManager.isPlaying() ? "PLAYING" : "STANDBY"), x + 15, barsY + 23, MUTED);
        int controlsY = y + h - 116, smallW = (w - 36) / 3;
        spotifyButton(ctx, x + 14, controlsY, w - 28, 25, "CONNECT / SETTINGS", mouseX, mouseY);
        spotifyButton(ctx, x + 14, controlsY + 34, smallW, 25, "PREV", mouseX, mouseY);
        spotifyButton(ctx, x + 18 + smallW, controlsY + 34, smallW, 25, SpotifyManager.isPlaying() ? "PAUSE" : "PLAY", mouseX, mouseY);
        spotifyButton(ctx, x + 22 + smallW * 2, controlsY + 34, smallW, 25, "NEXT", mouseX, mouseY);
        spotifyButton(ctx, x + 14, controlsY + 68, w - 28, 25, "REFRESH", mouseX, mouseY);
    }

    private void drawWrapped(DrawContext ctx, String value, int x, int y, int maxWidth, int maxLines, int color) {
        String text = value == null ? "" : value;
        if (text.isBlank()) return;
        StringBuilder line = new StringBuilder();
        int lineNo = 0;
        for (String word : text.split(" ")) {
            String candidate = line.isEmpty() ? word : line + " " + word;
            if (textRenderer.getWidth(candidate) > maxWidth && !line.isEmpty()) {
                ctx.drawTextWithShadow(textRenderer, Text.literal(line.toString()), x, y + lineNo * 11, color);
                line.setLength(0);
                line.append(word);
                if (++lineNo >= maxLines) return;
            } else {
                if (!line.isEmpty()) line.append(' ');
                line.append(word);
            }
        }
        if (!line.isEmpty() && lineNo < maxLines)
            ctx.drawTextWithShadow(textRenderer, Text.literal(line.toString()), x, y + lineNo * 11, color);
    }

    private void drawModule(DrawContext ctx, int x, int y, int w, int h, String id, int mouseX, int mouseY) {
        boolean enabled = moduleEnabled(id);
        boolean hover = inside(mouseX, mouseY, x, y, w, h);
        int pulse = (int)(12 + 9 * (0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 190.0)));
        glass(ctx, x, y, w, h, hover ? 0x26FFFFFF : 0x12FFFFFF, hover ? 0xAAFFFFFF : 0x55FFFFFF);
        ctx.drawTextWithShadow(textRenderer, Text.literal(moduleName(id)), x + 13, y + 12, enabled ? WHITE : MUTED);
        ctx.drawTextWithShadow(textRenderer, Text.literal(textRenderer.trimToWidth(moduleDescription(id), Math.max(40, w - 26))), x + 13, y + 31, 0xFFAA9DBB);
        int pillX = x + w - 48;
        ctx.fill(pillX, y + 46, pillX + 36, y + 65, enabled ? 0x30000000 : 0x18000000);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(enabled ? "ON" : "OFF"), pillX + 18, y + 51,
                enabled ? 0xFFE9D9FF : 0xFFB7A9C9);
        String style = moduleStyle(id);
        if (!style.isBlank()) ctx.drawTextWithShadow(textRenderer, Text.literal(textRenderer.trimToWidth(style, Math.max(30, w - 82))), x + 13, y + 51, 0xFFD6B7FF);
    }

    private void spotifyButton(DrawContext ctx, int x, int y, int w, int h, String label, int mx, int my) {
        boolean hover = inside(mx, my, x, y, w, h);
        glass(ctx, x, y, w, h, hover ? 0x2AFFFFFF : 0x14FFFFFF, 0x77FFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(label), x + w / 2, y + 8, WHITE);
    }

    private void glass(DrawContext ctx, int x, int y, int w, int h, int fill, int edge) {
        int glassFill = (Math.min(34, fill >>> 24) << 24) | 0x00FFFFFF;
        int glassEdge = (Math.min(105, edge >>> 24) << 24) | 0x00FFFFFF;
        ctx.fill(x + 3, y, x + w - 3, y + h, glassFill);
        ctx.fill(x + 8, y + 5, x + w - 8, y + 6, 0x12FFFFFF);
        ctx.fill(x, y + 3, x + 3, y + h - 3, glassFill);
        ctx.fill(x + w - 3, y + 3, x + w, y + h - 3, glassFill);
        ctx.fill(x + 6, y + 1, x + w - 6, y + 2, glassEdge);
        ctx.fill(x + 6, y + 3, x + w - 6, y + 4, 0x18FFFFFF);
        ctx.fill(x + 2, y + 5, x + 3, y + h - 5, 0x44FFFFFF);
        ctx.fill(x + w - 3, y + 5, x + w - 2, y + h - 5, 0x44FFFFFF);
        ctx.fill(x + 6, y + h - 2, x + w - 6, y + h - 1, 0x22FFFFFF);
    }

    private String skyName() { return switch (skyStyle) {
        case 1 -> "VOID BLACK"; case 2 -> "EMERALD AURORA"; case 3 -> "STORM FRONT";
        case 4 -> "SATURN"; case 5 -> "JUPITER"; case 6 -> "MOONLIGHT";
        case 7 -> "DEEP SPACE"; default -> "VIOLET NEBULA";
    }; }
    private String tabSubtitle() {
        return switch (selectedTab) {
            case 0 -> "Movement cosmetics, trails and landing choreography";
            case 1 -> "Target visuals, combat feedback and weapon feel";
            case 2 -> "Player cosmetics, world accents and visual styles";
            case 3 -> "HUD widgets and on-screen layout";\n            default -> "Celestial presets • violet, emerald, storm, Saturn, Jupiter and Moon";
        };
    }

    private List<String> modulesForTab() {
        return switch (selectedTab) {
            case 0 -> List.of("trails", "speed", "jump", "landing", "circle", "jumpStyle", "wings", "trailStyle", "wingStyle");
            case 1 -> List.of("targetAura", "targetHighlight", "pearl", "block", "hitSound", "soundStyle", "sword", "swordStyle");
            case 2 -> List.of("hat", "hatStyle", "hatColor", "aura", "crosshair", "playerList", "handShader", "wingStyle");
            case 3 -> List.of("hud", "coordinates", "keystrokes", "ping", "cps", "armor", "hudEditor");
            default -> List.of("sky0", "sky1", "sky2", "sky3", "sky4", "sky5", "sky6", "sky7");
        };
    }

    private String moduleName(String id) {
        return switch (id) {
            case "trails" -> "Player Trails"; case "speed" -> "Velocity Aura"; case "jump" -> "Jump Rings";
            case "landing" -> "Landing Burst"; case "circle" -> "Ground Circles"; case "wings" -> "Animated Wings"; case "aura" -> "Mob-style Aura";
            case "trailStyle" -> "Trail Style"; case "jumpStyle" -> "Jump Ring Style"; case "wingStyle" -> "Wing Style";
            case "targetAura" -> "Target Aura"; case "targetHighlight" -> "Target Outline";
            case "pearl" -> "Pearl Trail"; case "block" -> "Block ESP"; case "hitSound" -> "Hit Sounds";
            case "soundStyle" -> "Sound Profile"; case "sword" -> "Sword Animations"; case "swordStyle" -> "Sword Style";
            case "hat" -> "China Hat"; case "hatStyle" -> "Hat Shape"; case "hatColor" -> "Cosmetic Palette";
            case "crosshair" -> "Custom Crosshair"; case "playerList" -> "Player List"; case "handShader" -> "Hand Shader";
            case "sky0" -> "Violet Nebula"; case "sky1" -> "Void Black";
            case "sky2" -> "Emerald Aurora"; case "sky3" -> "Thunderstorm";
            case "sky4" -> "Saturn"; case "sky5" -> "Jupiter";
            case "sky6" -> "Moonlight"; case "sky7" -> "Deep Space";
            case "sky" -> "Menu Sky"; case "hud" -> "Main HUD"; case "coordinates" -> "Coordinates";
            case "keystrokes" -> "Keystrokes"; case "ping" -> "Ping"; case "cps" -> "CPS Counter";
            case "armor" -> "Armor HUD"; default -> "HUD Editor";
        };
    }

    private String moduleDescription(String id) {
        return switch (id) {
            case "targetAura" -> "Smooth orbit around your current target";
            case "sword" -> "Custom first-person sword swing curves";
            case "hat" -> "Hide local hat in first-person view";
            case "sky" -> "Animated menu-only celestial backdrop";
            case "hudEditor" -> "Drag widgets to reposition them";
            case "trailStyle" -> "Ribbon, pulse, dash or aurora";
            case "jumpStyle" -> "Triple halo, orbit, shockwave or starburst";
            case "wingStyle" -> "Angel, ethereal or cyber wings";
            case "hatStyle" -> "Cycle six silhouette presets";
            case "hatColor" -> "Violet, ice, rose, gold and more";
            case "swordStyle" -> "Smooth, snap, heavy, arc or vanilla";
            case "soundStyle" -> "Cycle hit sound profiles";
            default -> "Client-side visual setting";
        };
    }

    private String moduleStyle(String id) {
        return switch (id) {
            case "trailStyle" -> VisualEffectsRenderer.getTrailStyleName();
            case "jumpStyle" -> VisualEffectsRenderer.getJumpStyleName();
            case "wingStyle" -> ChinaHatRenderer.getWingStyleName();
            case "hatStyle" -> ChinaHatRenderer.getStyleName();
            case "hatColor" -> ChinaHatRenderer.getColorStyleName();
            case "swordStyle" -> SwordAnimations.getStyleName();
            case "soundStyle" -> HitSoundEffects.getStyleName();
            case "sky" -> skyName();
            default -> "";
        };
    }

    private boolean moduleEnabled(String id) {
        return switch (id) {
            case "trails" -> VisualEffectsRenderer.trailsEnabled;
            case "speed" -> VisualEffectsRenderer.speedEnabled;
            case "jump" -> VisualEffectsRenderer.jumpEnabled;
            case "landing" -> VisualEffectsRenderer.landingEnabled;
            case "circle" -> VisualEffectsRenderer.circleEnabled;
            case "wings" -> ChinaHatRenderer.wingsEnabled;
            case "aura" -> ChinaHatRenderer.auraEnabled;
            case "targetAura" -> CombatVisuals.targetRenderEnabled;
            case "targetHighlight" -> CombatVisuals.targetHighlightEnabled;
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
            case "sky0" -> skyStyle == 0; case "sky1" -> skyStyle == 1;\n            case "sky2" -> skyStyle == 2; case "sky3" -> skyStyle == 3;\n            case "sky4" -> skyStyle == 4; case "sky5" -> skyStyle == 5;\n            case "sky6" -> skyStyle == 6; case "sky7" -> skyStyle == 7;\n            case "sky" -> skyStyle != 0;
            default -> false;
        };
    }

    private void toggle(String id, int button) {
        if (button == 1) {
            switch (id) {
                case "trailStyle" -> VisualEffectsRenderer.nextTrailStyle();
                case "jumpStyle" -> VisualEffectsRenderer.nextJumpStyle();
                case "wingStyle" -> ChinaHatRenderer.nextWingStyle();
                case "hatStyle" -> ChinaHatRenderer.nextStyle();
                case "hatColor" -> ChinaHatRenderer.nextColorStyle();
                case "swordStyle" -> SwordAnimations.nextStyle();
                case "soundStyle" -> HitSoundEffects.nextStyle();
                case "sky" -> skyStyle = (skyStyle + 1) % 8;
                default -> { return; }
            }
        } else {
            switch (id) {
                case "trails" -> VisualEffectsRenderer.trailsEnabled = !VisualEffectsRenderer.trailsEnabled;
                case "speed" -> VisualEffectsRenderer.speedEnabled = !VisualEffectsRenderer.speedEnabled;
                case "jump" -> VisualEffectsRenderer.jumpEnabled = !VisualEffectsRenderer.jumpEnabled;
                case "landing" -> VisualEffectsRenderer.landingEnabled = !VisualEffectsRenderer.landingEnabled;
                case "circle" -> VisualEffectsRenderer.circleEnabled = !VisualEffectsRenderer.circleEnabled;
                case "wings" -> ChinaHatRenderer.wingsEnabled = !ChinaHatRenderer.wingsEnabled;
                case "aura" -> ChinaHatRenderer.auraEnabled = !ChinaHatRenderer.auraEnabled;
                case "targetAura" -> CombatVisuals.targetRenderEnabled = !CombatVisuals.targetRenderEnabled;
                case "targetHighlight" -> CombatVisuals.targetHighlightEnabled = !CombatVisuals.targetHighlightEnabled;
                case "pearl" -> CombatVisuals.pearlTrailEnabled = !CombatVisuals.pearlTrailEnabled;
                case "block" -> CombatVisuals.blockHighlightEnabled = !CombatVisuals.blockHighlightEnabled;
                case "hitSound" -> HitSoundEffects.enabled = !HitSoundEffects.enabled;
                case "sword" -> SwordAnimations.enabled = !SwordAnimations.enabled;
                case "hat" -> ChinaHatRenderer.enabled = !ChinaHatRenderer.enabled;
                case "crosshair" -> CrosshairVisuals.enabled = !CrosshairVisuals.enabled;
                case "playerList" -> PlayerListVisuals.enabled = !PlayerListVisuals.enabled;
                case "handShader" -> HandShader.enabled = !HandShader.enabled;
                case "hud" -> Cart3rHUD.enabled = !Cart3rHUD.enabled;
                case "coordinates" -> Cart3rHUD.showCoordinates = !Cart3rHUD.showCoordinates;
                case "keystrokes" -> Cart3rHUD.showKeystrokes = !Cart3rHUD.showKeystrokes;
                case "ping" -> Cart3rHUD.showPing = !Cart3rHUD.showPing;
                case "cps" -> Cart3rHUD.showCPS = !Cart3rHUD.showCPS;
                case "armor" -> Cart3rHUD.showArmor = !Cart3rHUD.showArmor;
                case "sky0" -> skyStyle = 0; case "sky1" -> skyStyle = 1;
                case "sky2" -> skyStyle = 2; case "sky3" -> skyStyle = 3;
                case "sky4" -> skyStyle = 4; case "sky5" -> skyStyle = 5;
                case "sky6" -> skyStyle = 6; case "sky7" -> skyStyle = 7;
                case "hudEditor" -> MinecraftClient.getInstance().setScreen(new HudEditorScreen());
                default -> { return; }
            }
        }
        Cart3rClickScreen.saveSettings();
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int panelW = Math.min(1040, width - 36);
        int panelH = Math.min(650, height - 32);
        int x = (width - panelW) / 2 + panelOffsetX, y = (height - panelH) / 2 + panelOffsetY;
        int railW = 164, spotifyW = 204;
        int contentX = x + railW + 22;
        int contentW = panelW - railW - spotifyW - 56;
        int spotifyX = x + panelW - spotifyW - 14;

        if (button == 0 && inside((int)mx, (int)my, x + 8, y + 4, panelW - 16, 54)) {
            draggingPanel = true; dragStartX = mx; dragStartY = my;
            dragOriginX = panelOffsetX; dragOriginY = panelOffsetY; return true;
        }

        int tabY = y + 62;
        int tabGap = 8;
        int tabW = (contentW - tabGap * (TABS.length - 1)) / TABS.length;
        for (int i = 0; i < TABS.length; i++) {
            int tx = contentX + i * (tabW + tabGap);
            if (inside((int)mx, (int)my, tx, tabY, tabW, 34)) {
                selectedTab = i;
                tabChangedAt = System.currentTimeMillis();
                scrollOffset = 0;
                playGlassClick();
                return true;
            }
        }
        int themeY = y + 350;
        if (inside((int)mx, (int)my, x + 12, themeY + 18, railW - 24, 25)) {
            ClientTheme.select(0); playGlassClick(); return true;
        }
        if (inside((int)mx, (int)my, x + 12, themeY + 49, railW - 24, 25)) {
            ClientTheme.select(1); playGlassClick(); return true;
        }
        int skyY = y + panelH - 86;
        if (inside((int)mx, (int)my, x + 14, skyY, railW - 28, 48)) {
            skyStyle = (skyStyle + 1) % 8;
            playGlassClick();
            return true;
        }

        int controlsY = y + 18 + (panelH - 36) - 116;
        int smallW = (spotifyW - 36) / 3;
        if (inside((int)mx, (int)my, spotifyX + 14, controlsY, spotifyW - 28, 25)) {
            playGlassClick();
            MinecraftClient.getInstance().setScreen(new SpotifyScreen(this));
            return true;
        }
        if (inside((int)mx, (int)my, spotifyX + 14, controlsY + 34, smallW, 25)) {
            SpotifyManager.previous(); playGlassClick(); return true;
        }
        if (inside((int)mx, (int)my, spotifyX + 18 + smallW, controlsY + 34, smallW, 25)) {
            SpotifyManager.togglePlayback(); playGlassClick(); return true;
        }
        if (inside((int)mx, (int)my, spotifyX + 22 + smallW * 2, controlsY + 34, smallW, 25)) {
            SpotifyManager.next(); playGlassClick(); return true;
        }
        if (inside((int)mx, (int)my, spotifyX + 14, controlsY + 68, spotifyW - 28, 25)) {
            SpotifyManager.refreshPlayback(); playGlassClick(); return true;
        }

        List<String> modules = modulesForTab();
        int columns = contentW >= 360 ? 2 : 1;
        int gap = 12;
        int cardW = (contentW - gap * (columns - 1)) / columns;
        int visibleRows = Math.max(1, (panelH - 238) / 82);
        for (int i = 0; i < modules.size(); i++) {
            int col = i % columns, row = i / columns;
            if (row < scrollOffset || row >= scrollOffset + visibleRows) continue;
            int cx = contentX + col * (cardW + gap), cy = y + 112 + (row - scrollOffset) * 82;
            if (inside((int)mx, (int)my, cx, cy, cardW, 72)) {
                toggle(modules.get(i), button);
                playGlassClick();
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (draggingPanel && button == 0) {
            int panelW = Math.min(1040, width - 36), panelH = Math.min(650, height - 32);
            int maxX = Math.max(0, (width - panelW) / 2), maxY = Math.max(0, (height - panelH) / 2);
            panelOffsetX = Math.max(-maxX, Math.min(maxX, dragOriginX + (int)(mouseX - dragStartX)));
            panelOffsetY = Math.max(-maxY, Math.min(maxY, dragOriginY + (int)(mouseY - dragStartY)));
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && draggingPanel) { draggingPanel = false; return true; }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        int panelH = Math.min(650, height - 32);
        int contentW = Math.min(1040, width - 36) - 164 - 204 - 56;
        int columns = contentW >= 360 ? 2 : 1;
        int totalRows = (modulesForTab().size() + columns - 1) / columns;
        int visibleRows = Math.max(1, (panelH - 238) / 82);
        int maxOffset = Math.max(0, totalRows - visibleRows);
        scrollOffset = Math.max(0, Math.min(maxOffset, scrollOffset - (int)Math.signum(verticalAmount)));
        return true;
    }

    private void playGlassClick() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player != null && client.world != null) {
            client.world.playSound(client.player, client.player.getBlockPos(), SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME,
                    SoundCategory.MASTER, 0.22f, 1.55f + (float)(Math.random() * 0.12));
        }
    }

    private boolean inside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    @Override public boolean shouldPause() { return false; }
}
