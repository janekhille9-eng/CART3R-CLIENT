package cart3r.client;

import cart3r.client.gui.Cart3rClickScreen;
import cart3r.client.gui.HudEditorScreen;
import cart3r.client.combat.KillAuraModule;
import cart3r.client.combat.AutoTrapModule;
import cart3r.client.combat.AutoWebModule;
import cart3r.client.combat.AutoTotemModule;
import cart3r.client.combat.CombatAssistModule;
import cart3r.client.combat.SpinModule;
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
    public static final String VERSION = "2.5.1";

    private static KeyBinding openMenuKey;
    private static KeyBinding toggleHudKey;
    private static KeyBinding toggleChinaHatKey;
    private static KeyBinding toggleKeystrokesKey;
    private static KeyBinding openHudEditorKey;
    private static KeyBinding toggleWingsKey;
    private static KeyBinding openSpotifyKey;
    private static KeyBinding killAuraKey;
    private static KeyBinding autoTrapKey;
    private static KeyBinding autoWebKey;
    private static KeyBinding aimAssistKey;
    private static KeyBinding triggerBotKey;
    private static KeyBinding fakeLagSimKey;
    private static KeyBinding autoTotemKey;
    private static KeyBinding spinKey;

    /** Returns the combat toggle binding in the same order as Cart3rCheatScreen. */
    public static KeyBinding getCombatKeyBinding(int moduleIndex) {
        return switch (moduleIndex) {
            case 0 -> killAuraKey;
            case 1 -> aimAssistKey;
            case 2 -> triggerBotKey;
            case 3 -> autoTrapKey;
            case 4 -> autoWebKey;
            case 5 -> autoTotemKey;
            case 6 -> spinKey;
            default -> null;
        };
    }

    @Override
    public void onInitializeClient() {
        Cart3rClickScreen.loadSettings();
        KillAuraModule.register();
        AutoTrapModule.register();
        AutoWebModule.register();
        AutoTotemModule.register();
        CombatAssistModule.register();
        SpinModule.register();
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

        // Module binds also appear in Minecraft Options > Controls and can be reassigned there.
        killAuraKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.cart3r.kill_aura", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_J, "category.cart3r"));
        autoTrapKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.cart3r.auto_trap", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_L, "category.cart3r"));
        autoWebKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.cart3r.auto_web", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_N, "category.cart3r"));
        aimAssistKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.cart3r.aim_assist", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_U, "category.cart3r"));
        triggerBotKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.cart3r.trigger_bot", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_M, "category.cart3r"));
        autoTotemKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.cart3r.auto_totem", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_F9, "category.cart3r"));
        spinKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.cart3r.spin", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_O, "category.cart3r"));
        fakeLagSimKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.cart3r.fake_lag_sim", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_F7, "category.cart3r"));
        cart3r.client.visuals.FakeLagSimulator.register();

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
            // GUI key capture has priority over all feature toggles.
            if (client.currentScreen == null) {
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
            }
            // Do not process combat hotkeys while a screen is open. In particular,
            // this prevents the key being captured by CHEATS from also toggling a module.
            if (client.currentScreen == null) {
                while (killAuraKey.wasPressed()) KillAuraModule.enabled = !KillAuraModule.enabled;
                while (autoTrapKey.wasPressed()) AutoTrapModule.enabled = !AutoTrapModule.enabled;
                while (autoWebKey.wasPressed()) AutoWebModule.enabled = !AutoWebModule.enabled;
                while (aimAssistKey.wasPressed()) CombatAssistModule.aimAssistEnabled = !CombatAssistModule.aimAssistEnabled;
                while (triggerBotKey.wasPressed()) CombatAssistModule.triggerBotEnabled = !CombatAssistModule.triggerBotEnabled;
                while (autoTotemKey.wasPressed()) AutoTotemModule.enabled = !AutoTotemModule.enabled;
                while (spinKey.wasPressed()) SpinModule.enabled = !SpinModule.enabled;
            }
            while (fakeLagSimKey.wasPressed()) cart3r.client.visuals.FakeLagSimulator.enabled = !cart3r.client.visuals.FakeLagSimulator.enabled;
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
