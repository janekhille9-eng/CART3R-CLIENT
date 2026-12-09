package cart3r.client.spotify;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

/** Full-size CART3R purple Liquid Glass Spotify connection and playback surface. */
public final class SpotifyScreen extends Screen {
    private static final int TEXT = 0xFFF7F1FF;
    private static final int MUTED = 0xFFB7A9C9;
    private static final int PURPLE = 0xFFD9B8FF;
    private final Screen parent;
    private TextFieldWidget clientIdField;
    private ButtonWidget playbackButton;

    public SpotifyScreen() { this(null); }

    public SpotifyScreen(Screen parent) {
        super(Text.literal("CART3R SPOTIFY"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int center = width / 2;
        int top = Math.max(18, (height - 340) / 2);
        clientIdField = new TextFieldWidget(textRenderer, center - 230, top + 124, 460, 20,
                Text.literal("Spotify Developer App Client ID"));
        clientIdField.setMaxLength(64);
        clientIdField.setText(SpotifyManager.getClientId());
        addDrawableChild(clientIdField);

        addDrawableChild(ButtonWidget.builder(Text.literal("CONNECT ACCOUNT"), button ->
                SpotifyManager.connect(clientIdField.getText()))
                .dimensions(center - 230, top + 157, 220, 22).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("REFRESH PLAYBACK"), button ->
                SpotifyManager.refreshPlayback())
                .dimensions(center + 10, top + 157, 220, 22).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("PREVIOUS"), button ->
                SpotifyManager.previous())
                .dimensions(center - 230, top + 205, 140, 22).build());
        playbackButton = ButtonWidget.builder(Text.literal(SpotifyManager.isPlaying() ? "PAUSE" : "PLAY"), button ->
                SpotifyManager.togglePlayback())
                .dimensions(center - 80, top + 205, 160, 22).build();
        addDrawableChild(playbackButton);
        addDrawableChild(ButtonWidget.builder(Text.literal("NEXT"), button ->
                SpotifyManager.next())
                .dimensions(center + 90, top + 205, 140, 22).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("DISCONNECT"), button ->
                SpotifyManager.disconnect())
                .dimensions(center - 230, top + 253, 140, 22).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("OPEN SPOTIFY WEB"), button ->
                SpotifyManager.openWebPlayer())
                .dimensions(center - 80, top + 253, 170, 22).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("BACK"), button -> close())
                .dimensions(center + 100, top + 253, 130, 22).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        // Transparent glass: leave the live world visible behind the player UI.\n
        long now = System.currentTimeMillis();\n        if (playbackButton != null)
            playbackButton.setMessage(Text.literal(SpotifyManager.isPlaying() ? "PAUSE" : "PLAY"));

        int panelWidth = Math.min(580, width - 32);
        int panelHeight = Math.min(360, height - 24);
        int left = (width - panelWidth) / 2;
        int top = (height - panelHeight) / 2;
        glass(context, left, top, panelWidth, panelHeight, 0x12FFFFFF, 0x66FFFFFF);
        glass(context, left + 18, top + 58, panelWidth - 36, 54, 0x0CFFFFFF, 0x33FFFFFF);
        context.drawTextWithShadow(textRenderer, Text.literal("C A R T 3 R   /   S P O T I F Y"), left + 24, top + 18, PURPLE);
        context.drawTextWithShadow(textRenderer, Text.literal(SpotifyManager.isConnected() ? "CONNECTED SESSION" : "LIQUID GLASS PLAYER"),
                left + 24, top + 37, MUTED);
        context.drawTextWithShadow(textRenderer, Text.literal(SpotifyManager.getTrack()), left + 32, top + 70, TEXT);
        context.drawTextWithShadow(textRenderer, Text.literal(SpotifyManager.getArtist()), left + 32, top + 88, MUTED);
        String album = SpotifyManager.getAlbum();
        if (!album.isBlank()) context.drawTextWithShadow(textRenderer, Text.literal(album),
                left + 24, top + panelHeight - 48, MUTED);
        context.drawTextWithShadow(textRenderer, Text.literal(SpotifyManager.getStatus()),
                left + 24, top + panelHeight - 29, 0xFFD5B7FF);
        context.drawTextWithShadow(textRenderer, Text.literal("OPTIONAL API LINK  •  PKCE AUTHORIZATION"),
                left + 24, top + 112, 0xFFB99AD9);
        context.drawTextWithShadow(textRenderer, Text.literal("No Client ID? OPEN SPOTIFY WEB works without setup."),
                left + 24, top + 300, 0xFFD4B0FF);
        context.drawTextWithShadow(textRenderer, Text.literal("In-game track controls need a Spotify Developer App ID."),
                left + 24, top + 313, MUTED);
        super.render(context, mouseX, mouseY, delta);
    }

    private void glass(DrawContext ctx, int x, int y, int w, int h, int fill, int edge) {
        int glassFill = (Math.min(28, fill >>> 24) << 24) | 0x00FFFFFF;\n        int glassEdge = (Math.min(90, edge >>> 24) << 24) | 0x00FFFFFF;\n        ctx.fill(x + 3, y, x + w - 3, y + h, glassFill);
        ctx.fill(x, y + 3, x + 3, y + h - 3, glassFill);
        ctx.fill(x + w - 3, y + 3, x + w, y + h - 3, glassFill);
        ctx.fill(x + 6, y + 1, x + w - 6, y + 2, glassEdge);
        ctx.fill(x + 6, y + 3, x + w - 6, y + 4, 0x22FFFFFF);
        ctx.fill(x + 2, y + 5, x + 3, y + h - 5, 0x33FFFFFF);
        ctx.fill(x + w - 3, y + 5, x + w - 2, y + h - 5, 0x33FFFFFF);
        ctx.fill(x + 6, y + h - 2, x + w - 6, y + h - 1, 0x22FFFFFF);
    }

    @Override public void close() { MinecraftClient.getInstance().setScreen(parent); }
    @Override public boolean shouldPause() { return false; }
}
