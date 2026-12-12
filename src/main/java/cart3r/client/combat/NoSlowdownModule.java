package cart3r.client.combat;

/** Toggles the vanilla client-side slowdown while actively using an item. */
public final class NoSlowdownModule {
    public static boolean enabled = false;

    private NoSlowdownModule() {}

    public static void register() {
        // The behavior is applied by NoSlowdownMixin to ClientPlayerEntity.shouldSlowDown().
    }
}
