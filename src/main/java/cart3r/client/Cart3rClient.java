package cart3r.client;

import cart3r.client.gui.Cart3rClickScreen;
import cart3r.client.gui.Cart3rCheatScreen;
import cart3r.client.gui.HudEditorScreen;
import cart3r.client.combat.KillAuraModule;
import cart3r.client.combat.SpinModule;
import cart3r.client.combat.AutoTrapModule;
import cart3r.client.combat.AutoWebModule;
import cart3r.client.combat.AutoTotemModule;
import cart3r.client.combat.CombatAssistModule;
import cart3r.client.hud.Cart3rHUD;
import cart3r.client.hud.CPSCounter;
import cart3r.client.visuals.ChinaHatRenderer;
import cart3r.client.visuals.CombatVisuals;
import cart3r.client.visuals.CrosshairVisuals;
import cart3r.client.visuals.HitSoundEffects;
import cart3r.client.visuals.VisualEffectsRenderer;
import cart3r.client.visuals.PinkSkyEffects;
import cart3r.client.visuals.TargetESP;
import cart3r.client.visuals.PinkVisualSettings;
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
    public static final String VERSION = "2.5.2";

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
    private static KeyBinding autoSpinKey;

    private static void safeInit(String feature, Runnable initializer) {
        try {
            initializer.run();
            System.out.println("[CART3R CLIENT] Initialized: " + feature);
        } catch (Throwable error) {
            System.err.println("[CART3R CLIENT] Disabled after initialization error: " + feature);
            error.printStackTrace();
        }
    }

    @Override
    public void onInitializeClient() {
        // Keep optional client features from aborting the whole Minecraft startup.
        // Each stage reports its own failure to latest.log instead of leaving the
        // Mojang loading screen stuck because one optional renderer failed.
        safeInit("client settings", Cart3rClickScreen::loadSettings);
        safeInit("pink visual settings", PinkVisualSettings::load);
        safeInit("Kill Aura", KillAuraModule::register);
        safeInit("Auto Spin", SpinModule::register);
        safeInit("Auto Trap", AutoTrapModule::register);
        safeInit("Auto Web", AutoWebModule::register);
        safeInit("Auto Totem", AutoTotemModule::register);
        safeInit("Combat Assist", CombatAssistModule::register);
        safeInit("Spotify", SpotifyManager::load);
        safeInit("HUD", Cart3rHUD::register);
        safeInit("CPS counter", CPSCounter::register);
        safeInit("China Hat", ChinaHatRenderer::register);
        safeInit("hit sounds", HitSoundEffects::register);
        safeInit("visual effects and SILVER MIRROR shader", VisualEffectsRenderer::register);
        safeInit("combat visuals", CombatVisuals::register);
        safeInit("Pink Edition atmosphere", PinkSkyEffects::register);
        safeInit("Target ESP", TargetESP::register);
        safeInit("crosshair visuals", CrosshairVisuals::register);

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
        autoSpinKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.cart3r.auto_spin", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_O, "category.cart3r"));
        fakeLagSimKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.cart3r.fake_lag_sim", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_F7, "category.cart3r"));
        cart3r.client.visuals.FakeLagSimulator.register();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            SpotifyManager.tick();
            boolean combatKeyToggled = false;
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
            while (killAuraKey.wasPressed()) { KillAuraModule.enabled = !KillAuraModule.enabled; combatKeyToggled = true; }
            while (autoTrapKey.wasPressed()) { AutoTrapModule.enabled = !AutoTrapModule.enabled; combatKeyToggled = true; }
            while (autoWebKey.wasPressed()) { AutoWebModule.enabled = !AutoWebModule.enabled; combatKeyToggled = true; }
            while (aimAssistKey.wasPressed()) { CombatAssistModule.aimAssistEnabled = !CombatAssistModule.aimAssistEnabled; combatKeyToggled = true; }
            while (triggerBotKey.wasPressed()) { CombatAssistModule.triggerBotEnabled = !CombatAssistModule.triggerBotEnabled; combatKeyToggled = true; }
            while (autoTotemKey.wasPressed()) { AutoTotemModule.enabled = !AutoTotemModule.enabled; combatKeyToggled = true; }
            while (autoSpinKey.wasPressed()) { SpinModule.enabled = !SpinModule.enabled; combatKeyToggled = true; }
            while (fakeLagSimKey.wasPressed()) cart3r.client.visuals.FakeLagSimulator.enabled = !cart3r.client.visuals.FakeLagSimulator.enabled;
            if (combatKeyToggled) Cart3rCheatScreen.saveRuntimeModuleStates();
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
