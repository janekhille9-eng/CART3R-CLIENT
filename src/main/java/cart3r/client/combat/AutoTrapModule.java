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

/**
 * Places a small enclosure using the first solid block item in the hotbar around the nearest visible player.
 * Intended only for private worlds or servers that explicitly permit automation.
 */
public final class AutoTrapModule {
    public static boolean enabled;
    public static double range = 4.5;
    /** 0 = any solid block, 1 = obsidian, 2 = crying obsidian, 3 = end stone. */
    public static int blockMode = 0;
    /** Number of wall blocks above the target's feet (1-3). */
    public static int wallHeight = 2;
    public static boolean roofEnabled = true;
    /** Delay between successful placements, in client ticks. */
    public static int placementDelay = 3;
    private static int tickDelay;

    private AutoTrapModule() {}

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(AutoTrapModule::tick);
    }

    private static void tick(MinecraftClient client) {
        if (!enabled || client.player == null || client.world == null
                || client.interactionManager == null || client.currentScreen != null) return;
        if (tickDelay > 0) {
            tickDelay--;
            return;
        }

        PlayerEntity self = client.player;
        PlayerEntity target = client.world.getPlayers().stream()
                .filter(player -> player != self && player.isAlive() && !player.isSpectator()
                        && !player.isCreative() && !player.isTeammate(self) && self.canSee(player))
                .filter(player -> self.squaredDistanceTo(player) <= range * range)
                .min(java.util.Comparator.comparingDouble(self::squaredDistanceTo))
                .orElse(null);
        if (target == null) return;

        int blockSlot = findPlaceableBlockSlot(client, self, feetSafeTargetPos(target));
        if (blockSlot < 0) return;

        BlockPos feet = target.getBlockPos();
        java.util.List<BlockPos> placements = new java.util.ArrayList<>();
        // Two full side layers and a 3x3 roof, leaving the target's occupied space clear.
        for (int y = 0; y < Math.max(1, Math.min(3, wallHeight)); y++) {
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    if (Math.abs(x) == 1 || Math.abs(z) == 1) {
                        placements.add(feet.add(x, y, z));
                    }
                }
            }
        }
        if (roofEnabled) {
            int roofY = Math.max(1, Math.min(3, wallHeight));
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) placements.add(feet.add(x, roofY, z));
            }
        }

        for (BlockPos placement : placements) {
            if (!client.world.getBlockState(placement).isReplaceable()) continue;
            if (placeAgainstSupport(client, placement, blockSlot)) {
                tickDelay = Math.max(1, Math.min(8, placementDelay));
                return;
            }
        }
        tickDelay = Math.max(1, Math.min(8, placementDelay - 1));
    }

    private static BlockPos feetSafeTargetPos(PlayerEntity target) { return target.getBlockPos(); }

    /** Uses any solid placeable block item in the hotbar, not only obsidian. */
    private static int findPlaceableBlockSlot(MinecraftClient client, PlayerEntity player, BlockPos anchor) {
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = player.getInventory().getStack(slot);
            if (!(stack.getItem() instanceof BlockItem blockItem)) continue;
            if (!matchesBlockMode(stack)) continue;
            BlockState state = blockItem.getBlock().getDefaultState();
            if (state.isAir() || !state.isSolidBlock(client.world, anchor)) continue;
            return slot;
        }
        return -1;
    }

    private static boolean matchesBlockMode(ItemStack stack) {
        return switch (blockMode) {
            case 1 -> stack.isOf(Items.OBSIDIAN);
            case 2 -> stack.isOf(Items.CRYING_OBSIDIAN);
            case 3 -> stack.isOf(Items.END_STONE);
            default -> true;
        };
    }

    public static String getBlockModeName() {
        return switch (blockMode) {
            case 1 -> "OBSIDIAN";
            case 2 -> "CRYING OBSIDIAN";
            case 3 -> "END STONE";
            default -> "ANY SOLID";
        };
    }

    public static void cycleBlockMode() { blockMode = (blockMode + 1) % 4; }
    public static void cycleWallHeight() { wallHeight = wallHeight % 3 + 1; }
    public static void cyclePlacementDelay() { placementDelay = placementDelay % 8 + 1; }
    public static void toggleRoof() { roofEnabled = !roofEnabled; }

    private static boolean placeAgainstSupport(MinecraftClient client, BlockPos placement, int slot) {
        World world = client.world;
        for (Direction direction : Direction.values()) {
            BlockPos support = placement.offset(direction);
            if (world.getBlockState(support).isReplaceable()
                    || world.getBlockState(support).getCollisionShape(world, support).isEmpty()) continue;

            Direction face = direction.getOpposite();
            Vec3d hit = Vec3d.ofCenter(support).add(
                    face.getOffsetX() * 0.5, face.getOffsetY() * 0.5, face.getOffsetZ() * 0.5);
            BlockHitResult result = new BlockHitResult(hit, face, support, false);

            int previousSlot = client.player.getInventory().selectedSlot;
            client.player.getInventory().selectedSlot = slot;
            try {
                boolean accepted = client.interactionManager.interactBlock(client.player, Hand.MAIN_HAND, result).isAccepted();
                if (accepted) {
                    client.player.swingHand(Hand.MAIN_HAND);
                    return true;
                }
            } finally {
                client.player.getInventory().selectedSlot = previousSlot;
            }
        }
        return false;
    }
}
