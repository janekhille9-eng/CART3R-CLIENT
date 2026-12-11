package cart3r.client.combat;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Items;
import net.minecraft.block.BlockState;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;
import java.util.Comparator;

/** Configurable Auto Trap using normal block interactions. Use only where automation is allowed. */
public final class AutoTrapModule {
    public enum BuildMode { INSTANT, STRICT }
    public static boolean enabled;
    public static double range = 4.5;
    /** 0 any solid, 1 obsidian, 2 crying obsidian, 3 end stone, 4 netherite block. */
    public static int blockMode = 0;
    public static BuildMode buildMode = BuildMode.STRICT;
    /** Ticks between successful placements. 0 is as fast as the client/server interaction permits. */
    public static int delayTicks = 1;
    private static int tickDelay;
    private static int lastTargetY = Integer.MIN_VALUE;

    private AutoTrapModule() {}

    public static void register() { ClientTickEvents.END_CLIENT_TICK.register(AutoTrapModule::tick); }

    private static void tick(MinecraftClient client) {
        if (!enabled || client.player == null || client.world == null
                || client.interactionManager == null || client.currentScreen != null) return;
        if (tickDelay > 0) { tickDelay--; return; }

        PlayerEntity self = client.player;
        PlayerEntity target = client.world.getPlayers().stream()
                .filter(p -> p != self && p.isAlive() && !p.isSpectator() && !p.isCreative()
                        && !p.isTeammate(self) && self.canSee(p))
                .filter(p -> self.squaredDistanceTo(p) <= range * range)
                .min(Comparator.comparingDouble(self::squaredDistanceTo)).orElse(null);
        if (target == null) { lastTargetY = Integer.MIN_VALUE; return; }

        BlockPos feet = target.getBlockPos();
        int slot = findPlaceableBlockSlot(client, self, feet);
        if (slot < 0) return;

        boolean jumping = target.getVelocity().y > 0.08 || (lastTargetY != Integer.MIN_VALUE && feet.getY() > lastTargetY);
        lastTargetY = feet.getY();
        List<BlockPos> placements = new ArrayList<>();
        // Enclose the occupied body first. STRICT adds a roof only after the target jumps;
        // INSTANT always attempts the roof immediately.
        for (int y = 0; y <= 1; y++) {
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++)
                if (Math.abs(x) == 1 || Math.abs(z) == 1) placements.add(feet.add(x, y, z));
        }
        if (buildMode == BuildMode.INSTANT || jumping) {
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++)
                placements.add(feet.add(x, 2, z));
        }

        for (BlockPos pos : placements) {
            if (!client.world.getBlockState(pos).isReplaceable()) continue;
            if (placeAgainstSupport(client, pos, slot)) {
                tickDelay = delayTicks;
                return;
            }
        }
        tickDelay = Math.max(1, delayTicks);
    }

    private static int findPlaceableBlockSlot(MinecraftClient client, PlayerEntity player, BlockPos anchor) {
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = player.getInventory().getStack(slot);
            if (!(stack.getItem() instanceof BlockItem item) || !matchesBlockMode(stack)) continue;
            BlockState state = item.getBlock().getDefaultState();
            if (!state.isAir() && state.isSolidBlock(client.world, anchor)) return slot;
        }
        return -1;
    }

    private static boolean matchesBlockMode(ItemStack stack) {
        return switch (blockMode) {
            case 1 -> stack.isOf(Items.OBSIDIAN);
            case 2 -> stack.isOf(Items.CRYING_OBSIDIAN);
            case 3 -> stack.isOf(Items.END_STONE);
            case 4 -> stack.isOf(Items.NETHERITE_BLOCK);
            default -> true;
        };
    }

    public static String getBlockModeName() {
        return switch (blockMode) {
            case 1 -> "OBSIDIAN"; case 2 -> "CRYING OBSIDIAN"; case 3 -> "END STONE";
            case 4 -> "NETHERITE"; default -> "ANY SOLID";
        };
    }
    public static void cycleBlockMode() { blockMode = (blockMode + 1) % 5; }
    public static void cycleBuildMode() { buildMode = BuildMode.values()[(buildMode.ordinal() + 1) % BuildMode.values().length]; }

    private static boolean placeAgainstSupport(MinecraftClient client, BlockPos placement, int slot) {
        World world = client.world;
        for (Direction direction : Direction.values()) {
            BlockPos support = placement.offset(direction);
            if (world.getBlockState(support).isReplaceable()
                    || world.getBlockState(support).getCollisionShape(world, support).isEmpty()) continue;
            Direction face = direction.getOpposite();
            Vec3d hit = Vec3d.ofCenter(support).add(face.getOffsetX() * 0.5,
                    face.getOffsetY() * 0.5, face.getOffsetZ() * 0.5);
            BlockHitResult result = new BlockHitResult(hit, face, support, false);
            int previousSlot = client.player.getInventory().selectedSlot;
            client.player.getInventory().selectedSlot = slot;
            try {
                var response = client.interactionManager.interactBlock(client.player, Hand.MAIN_HAND, result);
                if (response.isAccepted()) {
                    client.player.swingHand(Hand.MAIN_HAND);
                    return true;
                }
            } finally { client.player.getInventory().selectedSlot = previousSlot; }
        }
        return false;
    }
}
