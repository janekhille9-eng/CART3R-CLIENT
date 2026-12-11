package cart3r.client.combat;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.block.Blocks;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

import java.util.Comparator;

/** End-crystal helper using ordinary client interactions; no packet spoofing or anti-cheat bypass. */
public final class CrystalAuraModule {
    public static boolean enabled;
    public static double range = 4.5;
    /** Minimum ticks between placement attempts. */
    public static int placeDelay = 4;
    /** Minimum ticks between crystal attacks. */
    public static int breakDelay = 2;
    private static int placeCooldown;
    private static int breakCooldown;

    private CrystalAuraModule() {}

    public static void register() { ClientTickEvents.END_CLIENT_TICK.register(CrystalAuraModule::tick); }

    private static void tick(MinecraftClient client) {
        if (!enabled || client.player == null || client.world == null
                || client.interactionManager == null || client.currentScreen != null) return;
        if (placeCooldown > 0) placeCooldown--;
        if (breakCooldown > 0) breakCooldown--;

        ClientPlayerEntity self = client.player;
        var crystal = client.world.getEntitiesByClass(EndCrystalEntity.class,
                self.getBoundingBox().expand(Math.min(6.0, range)),
                e -> e.isAlive() && self.squaredDistanceTo(e) <= range * range)
                .stream().min(Comparator.comparingDouble(self::squaredDistanceTo)).orElse(null);
        if (crystal != null && breakCooldown <= 0) {
            client.interactionManager.attackEntity(self, crystal);
            self.swingHand(Hand.MAIN_HAND);
            breakCooldown = Math.max(0, breakDelay);
            return;
        }
        if (placeCooldown > 0) return;
        int crystalSlot = -1;
        for (int i = 0; i < 9; i++) {
            if (self.getInventory().getStack(i).isOf(Items.END_CRYSTAL)) { crystalSlot = i; break; }
        }
        if (crystalSlot < 0 && !self.getOffHandStack().isOf(Items.END_CRYSTAL)) return;

        PlayerEntity target = client.world.getPlayers().stream()
                .filter(p -> p != self && p.isAlive() && !p.isSpectator() && !p.isCreative()
                        && !p.isTeammate(self) && self.canSee(p))
                .filter(p -> self.squaredDistanceTo(p) <= range * range)
                .min(Comparator.comparingDouble(self::squaredDistanceTo)).orElse(null);
        if (target == null) return;

        BlockPos base = target.getBlockPos().down();
        BlockPos[] candidates = {base, base.north(), base.south(), base.east(), base.west()};
        for (BlockPos pos : candidates) {
            var state = client.world.getBlockState(pos);
            if (!(state.isOf(Blocks.OBSIDIAN) || state.isOf(Blocks.BEDROCK))) continue;
            if (!client.world.getBlockState(pos.up()).isAir()
                    || !client.world.getBlockState(pos.up(2)).isAir()) continue;
            if (self.squaredDistanceTo(Vec3d.ofCenter(pos)) > range * range) continue;
            Vec3d hit = Vec3d.ofCenter(pos).add(0.0, 0.5, 0.0);
            BlockHitResult result = new BlockHitResult(hit, Direction.UP, pos, false);
            int previousSlot = self.getInventory().selectedSlot;
            boolean offhand = crystalSlot < 0;
            if (!offhand) self.getInventory().selectedSlot = crystalSlot;
            try {
                var response = client.interactionManager.interactBlock(self, offhand ? Hand.OFF_HAND : Hand.MAIN_HAND, result);
                if (response.isAccepted()) {
                    self.swingHand(offhand ? Hand.OFF_HAND : Hand.MAIN_HAND);
                    placeCooldown = Math.max(0, placeDelay);
                    return;
                }
            } finally {
                self.getInventory().selectedSlot = previousSlot;
            }
        }
    }
}
