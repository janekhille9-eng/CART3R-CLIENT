package cart3r.client.visuals;

import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import java.util.List;
import net.minecraft.util.ActionResult;
import cart3r.client.visuals.VisualEffectsRenderer;

/**
 * Client-only hit feedback. This reacts to an entity attack input and never
 * changes damage, cooldowns, reach, or any server-side combat behavior.
 */
public final class HitSoundEffects {
    public static final String[] STYLES = {"POP", "PLING", "CHIME", "SLIME", "CLICK"};
    public static boolean enabled = true;
    public static int soundStyle = 0;

    private static final List<SoundEvent> SOUNDS = List.of(
            sound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP),
            sound(SoundEvents.BLOCK_NOTE_BLOCK_PLING),
            sound(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME),
            sound(SoundEvents.BLOCK_SLIME_BLOCK_HIT),
            sound(SoundEvents.BLOCK_WOODEN_BUTTON_CLICK_ON)
    );

    private static SoundEvent sound(SoundEvent event) {
        return event;
    }

    private static SoundEvent sound(net.minecraft.registry.entry.RegistryEntry<SoundEvent> entry) {
        return entry.value();
    }

    private HitSoundEffects() {}

    public static void register() {
        AttackEntityCallback.EVENT.register((player, world, hand, target, hitResult) -> {
            MinecraftClient client = MinecraftClient.getInstance();
            if (world.isClient && player == client.player && client.world != null) {
                VisualEffectsRenderer.spawnHitParticles(target.getBoundingBox().getCenter());
                if (!enabled) return ActionResult.PASS;
                int style = Math.max(0, Math.min(SOUNDS.size() - 1, soundStyle));
                float pitch = style == 0 ? 1.65f : style == 1 ? 1.25f : style == 2 ? 1.0f : style == 3 ? 0.9f : 1.45f;
                client.world.playSound(player, player.getX(), player.getY(), player.getZ(),
                        SOUNDS.get(style), SoundCategory.PLAYERS, 0.8f, pitch);
            }
            return ActionResult.PASS;
        });
    }

    public static void nextStyle() {
        soundStyle = (soundStyle + 1) % STYLES.length;
    }

    public static String getStyleName() {
        return STYLES[Math.max(0, Math.min(STYLES.length - 1, soundStyle))];
    }
}
