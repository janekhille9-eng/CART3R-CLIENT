package cart3r.client.visuals;

/**
 * Enforces the CART3R always-on cosmetic profile.
 *
 * The menu may expose style and intensity controls, but the core visual
 * effects requested as permanent cosmetics must not be disabled by stale
 * config values or accidental click handlers.
 */
public final class AlwaysOnVisuals {
    private AlwaysOnVisuals() {}

    public static void enforce() {
        PurpleFog.enabled = true;
        ChinaHatRenderer.enabled = true;
        ChinaHatRenderer.wingsEnabled = true;

        VisualEffectsRenderer.trailsEnabled = true;
        VisualEffectsRenderer.speedEnabled = true;
        VisualEffectsRenderer.damageEnabled = true;
        VisualEffectsRenderer.circleEnabled = true;
        VisualEffectsRenderer.jumpEnabled = true;
        VisualEffectsRenderer.landingEnabled = true;

        CombatVisuals.targetRenderEnabled = true;
        CombatVisuals.pearlTrailEnabled = true;
        CombatVisuals.blockHighlightEnabled = true;
        CombatVisuals.targetHighlightEnabled = true;

        HandShader.enabled = true;
        CrosshairVisuals.enabled = true;
        PlayerListVisuals.enabled = true;
    }
}
