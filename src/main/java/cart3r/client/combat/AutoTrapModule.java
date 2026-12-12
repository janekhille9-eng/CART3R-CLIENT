package cart3r.client.combat;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.block.BlockState;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Places a configurable player enclosure using ordinary client block interactions. */
public final class AutoTrapModule {
    public static boolean enabled;
    public static double range = 4.5;
    /** 0 = any solid block, 1 = obsidian, 2 = crying obsidian, 3 = end stone. */
    public static int blockMode;
    /** 0 = full cage, 1 = two side layers, 2 = head-level cage. */
    public static int trapStyle;
    /** Client ticks between successful placement attempts. */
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
                .min(Comparator.comparingDouble(self::squaredDistanceTo))
                .orElse(null);
        if (target == null) return;

        BlockPos feet = target.getBlockPos();
        int blockSlot = findPlaceableBlockSlot(client, self, feet);
        if (blockSlot < 0) return;

        for (BlockPos placement : getPlacements(feet)) {
            if (!client.world.getBlockState(placement).isReplaceable()) continue;
            if (placeAgainstSupport(client, placement, blockSlot)) {
                tickDelay = Math.max(1, Math.min(10, placementDelay));
                return;
            }
        }
        tickDelay = 2;
    }

    private static List<BlockPos> getPlacements(BlockPos feet) {
        List<BlockPos> positions = new ArrayList<>();
        int firstLayer = trapStyle == 2 ? 1 : 0;
        int lastLayer = trapStyle == 2 ? 1 : 1;
        for (int y = firstLayer; y <= lastLayer; y++) {
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    if (Math.abs(x) == 1 || Math.abs(z) == 1) positions.add(feet.add(x, y, z));
                }
            }
        }
        if (trapStyle == 0 || trapStyle == 2) {
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) positions.add(feet.add(x, 2, z));
            }
        }
        return positions;
    }

    private static int findPlaceableBlockSlot(MinecraftClient client, PlayerEntity player, BlockPos anchor) {
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = player.getInventory().getStack(slot);
            if (!(stack.getItem() instanceof BlockItem blockItem) || !matchesBlockMode(stack)) continue;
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

    public static String getTrapStyleName() {
        return switch (trapStyle) {
            case 1 -> "SIDE WALLS";
            case 2 -> "HEAD CAGE";
            default -> "FULL CAGE";
        };
    }

    public static void cycleBlockMode() { blockMode = (blockMode + 1) % 4; }
    public static void cycleTrapStyle() { trapStyle = (trapStyle + 1) % 3; }

    public static void setRange(double value) {
        if (Double.isFinite(value)) range = Math.max(2.0, Math.min(6.0, value));
    }

    public static void setPlacementDelay(int value) {
        placementDelay = Math.max(1, Math.min(10, value));
    }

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
                if (client.interactionManager.interactBlock(client.player, Hand.MAIN_HAND, result).isAccepted()) {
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
