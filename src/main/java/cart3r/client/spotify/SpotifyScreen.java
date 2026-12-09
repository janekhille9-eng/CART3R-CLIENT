package cart3r.client.spotify;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

/** Compact CART3R Liquid Glass Spotify Connect screen. */
public final class SpotifyScreen extends Screen {
    private static final int PANEL = 0xD90D0A18;
    private static final int PURPLE = 0xFFB98AE8;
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
        int panelTop = Math.max(28, height / 2 - 112);
        clientIdField = new TextFieldWidget(textRenderer, center - 132, panelTop + 72, 264, 20,
                Text.literal("Spotify Client ID"));
        clientIdField.setMaxLength(64);
        clientIdField.setText(SpotifyManager.getClientId());
        addDrawableChild(clientIdField);

        addDrawableChild(ButtonWidget.builder(Text.literal("CONNECT"), button ->
                SpotifyManager.connect(clientIdField.getText()))
                .dimensions(center - 132, panelTop + 101, 128, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("REFRESH"), button ->
                SpotifyManager.refreshPlayback())
                .dimensions(center + 4, panelTop + 101, 128, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("PREVIOUS"), button ->
                SpotifyManager.previous())
                .dimensions(center - 132, panelTop + 135, 82, 20).build());
        playbackButton = ButtonWidget.builder(Text.literal(SpotifyManager.isPlaying() ? "PAUSE" : "PLAY"), button ->
                SpotifyManager.togglePlayback())
                .dimensions(center - 41, panelTop + 135, 82, 20).build();
        addDrawableChild(playbackButton);
        addDrawableChild(ButtonWidget.builder(Text.literal("NEXT"), button ->
                SpotifyManager.next())
                .dimensions(center + 50, panelTop + 135, 82, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("DISCONNECT"), button ->
                SpotifyManager.disconnect())
                .dimensions(center - 132, panelTop + 169, 128, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("DONE"), button -> close())
                .dimensions(center + 4, panelTop + 169, 128, 20).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        if (playbackButton != null) playbackButton.setMessage(Text.literal(SpotifyManager.isPlaying() ? "PAUSE" : "PLAY"));
        int panelWidth = 300;
        int panelHeight = 218;
        int left = (width - panelWidth) / 2;
        int top = (height - panelHeight) / 2;
        context.fill(left + 3, top, left + panelWidth - 3, top + panelHeight, PANEL);
        context.fill(left, top + 4, left + 3, top + panelHeight - 4, PANEL);
        context.fill(left + panelWidth - 3, top + 4, left + panelWidth, top + panelHeight - 4, PANEL);
        context.fill(left + 4, top, left + panelWidth - 4, top + 2, PURPLE);
        context.fill(left + 4, top + panelHeight - 2, left + panelWidth - 4, top + panelHeight, 0xFF49305F);
        context.fill(left + 5, top + 4, left + panelWidth - 5, top + 5, 0x30FFFFFF);

        context.drawCenteredTextWithShadow(textRenderer, Text.literal("CART3R  /  SPOTIFY CONNECT"),
                width / 2, top + 13, 0xFFDCC5FF);
        context.drawCenteredTextWithShadow(textRenderer, Text.literal(SpotifyManager.getTrack()),
                width / 2, top + 38, 0xFFF5F0FF);
        context.drawCenteredTextWithShadow(textRenderer, Text.literal(SpotifyManager.getArtist()),
                width / 2, top + 51, 0xFFB9AFC5);
        context.drawCenteredTextWithShadow(textRenderer, Text.literal("SPOTIFY DEVELOPER APP CLIENT ID"),
                width / 2, top + 62, PURPLE);
        super.render(context, mouseX, mouseY, delta);
        String album = SpotifyManager.getAlbum();
        if (!album.isBlank()) context.drawCenteredTextWithShadow(textRenderer, Text.literal(album),
                width / 2, top + 159, 0xFFB9AFC5);
        context.drawCenteredTextWithShadow(textRenderer, Text.literal(SpotifyManager.getStatus()),
                width / 2, top + 196, 0xFFD4B2FF);
    }

    @Override
    public void close() { MinecraftClient.getInstance().setScreen(parent); }

    @Override
    public boolean shouldPause() { return false; }
}
