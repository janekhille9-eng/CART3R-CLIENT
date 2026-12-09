package cart3r.client.theme;

/** Shared color palettes for CART3R's menu and HUD. */
public final class ClientTheme {
    public enum Palette {
        DIAMOND_ICE("DIAMOND ICE", 0xFFEAFBFF, 0xFF9EDCF4, 0xFFBDEEFF, 0xFF6CB8D8, 0x50105B88, 0xAA6FCBFF),
        AMETHYST("AMETHYST", 0xFFF7F0FF, 0xFFD4B0FF, 0xFFE7CFFF, 0xFFAD83DC, 0x502E1C58, 0xAAAD83DC);
        public final String label;
        public final int text, accent, bright, muted, panel, edge;
        Palette(String label, int text, int accent, int bright, int muted, int panel, int edge) {
            this.label = label; this.text = text; this.accent = accent;
            this.bright = bright; this.muted = muted; this.panel = panel; this.edge = edge;
        }
    }
    private static int selected = 0;
    private ClientTheme() {}
    public static Palette current() { return Palette.values()[selected]; }
    public static int index() { return selected; }
    public static void select(int index) { selected = Math.floorMod(index, Palette.values().length); }
}
