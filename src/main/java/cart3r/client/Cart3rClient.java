package cart3r.client;

import cart3r.client.gui.Cart3rClickScreen;
import cart3r.client.gui.HudEditorScreen;
import cart3r.client.combat.KillAuraModule;
import cart3r.client.combat.AutoTrapModule;
import cart3r.client.combat.CombatAssistModule;
import cart3r.client.hud.Cart3rHUD;
import cart3r.client.hud.CPSCounter;
import cart3r.client.visuals.ChinaHatRenderer;
import cart3r.client.visuals.CombatVisuals;
import cart3r.client.visuals.CrosshairVisuals;
import cart3r.client.visuals.HitSoundEffects;
import cart3r.client.visuals.VisualEffectsRenderer;
import cart3r.client.spotify.SpotifyManager;
import cart3r.client.spotify.SpotifyScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class Cart3rClient implements ClientModInitializer {
    public static final String NAME = "CART3R CLIENT";
    public static final String VERSION = "2.5.0";

    private static KeyBinding openMenuKey;
    private static KeyBinding toggleHudKey;
    private static KeyBinding toggleChinaHatKey;
    private static KeyBinding toggleKeystrokesKey;
    private static KeyBinding openHudEditorKey;
    private static KeyBinding toggleWingsKey;
    private static KeyBinding openSpotifyKey;

    @Override
    public void onInitializeClient() {
        Cart3rClickScreen.loadSettings();
        KillAuraModule.register();
        AutoTrapModule.register();
        CombatAssistModule.register();
        SpotifyManager.load();
        Cart3rHUD.register();
        CPSCounter.register();
        ChinaHatRenderer.register();
        HitSoundEffects.register();
        VisualEffectsRenderer.register();
        CombatVisuals.register();
        CrosshairVisuals.register();

        openMenuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.cart3r.open_menu",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_P,
                "category.cart3r"
        ));
        toggleHudKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.cart3r.toggle_hud",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_H,
                "category.cart3r"
        ));
        toggleChinaHatKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.cart3r.toggle_china_hat",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_V,
                "category.cart3r"
        ));
        openHudEditorKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.cart3r.hud_editor", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_F6, "category.cart3r"));
        toggleWingsKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.cart3r.toggle_wings", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_B, "category.cart3r"));
        openSpotifyKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.cart3r.spotify", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_F8, "category.cart3r"));
        toggleKeystrokesKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.cart3r.toggle_keystrokes",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_K,
                "category.cart3r"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            SpotifyManager.tick();
            while (openMenuKey.wasPressed()) {
                if (client.currentScreen == null) {
                    client.setScreen(new Cart3rClickScreen());
                } else if (client.currentScreen instanceof Cart3rClickScreen) {
                    client.setScreen(null);
                }
            }
            while (openHudEditorKey.wasPressed()) {
                if (client.currentScreen == null) client.setScreen(new HudEditorScreen());
            }
            while (openSpotifyKey.wasPressed()) {
                if (client.currentScreen == null) client.setScreen(new SpotifyScreen());
            }
            while (toggleHudKey.wasPressed()) {
                Cart3rHUD.enabled = !Cart3rHUD.enabled;
                Cart3rClickScreen.saveSettings();
            }
            while (toggleChinaHatKey.wasPressed()) {
                ChinaHatRenderer.enabled = !ChinaHatRenderer.enabled;
                Cart3rClickScreen.saveSettings();
            }
            while (toggleWingsKey.wasPressed()) {
                ChinaHatRenderer.wingsEnabled = !ChinaHatRenderer.wingsEnabled;
                Cart3rClickScreen.saveSettings();
            }
            while (toggleKeystrokesKey.wasPressed()) {
                Cart3rHUD.showKeystrokes = !Cart3rHUD.showKeystrokes;
                Cart3rClickScreen.saveSettings();
            }
        });

        System.out.println("================================");
        System.out.println("       CART3R CLIENT");
        System.out.println("       COSMIC GLASS " + VERSION);
        System.out.println("       Minecraft 1.21.4");
        System.out.println("       P: MENU");
        System.out.println("       H: HUD ON/OFF");
        System.out.println("       V: CHINA HAT ON/OFF");
        System.out.println("       K: KEYSTROKES ON/OFF");
        System.out.println("       F6: HUD EDITOR");
        System.out.println("       B: WINGS ON/OFF");
        System.out.println("       F8: SPOTIFY PLAYER");
        System.out.println("================================");
    }
}
