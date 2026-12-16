package cart3r.client.visuals;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Set;

/** Client-only cosmetic trails, movement, damage, circle and jump effects. */
public final class VisualEffectsRenderer {
    public static boolean trailsEnabled = true;
    public static boolean speedEnabled = true;
    public static boolean damageEnabled = true;
    public static boolean circleEnabled = true;
    public static boolean jumpEnabled = true;
    public static boolean landingEnabled = true;
    public static int particleAmount = 55;
    public static int trailLength = 65;
    public static int circleSize = 50;
    public static int animationSpeed = 55;
    public static int effectIntensity = 70;
    /** Strength of the movement-streak blur cosmetic, 0-100. */
    public static int motionBlurStrength = 55;
    /** 0 = smooth ribbon, 1 = animated pulse, 2 = segmented dash. */
    public static int trailStyle = 0;

    private static final Map<UUID, Track> TRACKS = new HashMap<>();
    private static Object trackedWorld;
    private static final List<Particle> PARTICLES = new ArrayList<>();
    private static final int SEGMENTS = 40;
    private static final int MAX_PARTICLES = 900;
    private static int ambientTick;

    private VisualEffectsRenderer() {}

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> tick(client));
        WorldRenderEvents.AFTER_ENTITIES.register(VisualEffectsRenderer::render);
    }

    private static void tick(MinecraftClient client) {
        if (trackedWorld != client.world) {
            TRACKS.clear();
            PARTICLES.clear();
            trackedWorld = client.world;
        }
        if (client.world == null) {
            TRACKS.clear();
            PARTICLES.clear();
            return;
        }
        Set<UUID> activePlayers = new HashSet<>();
        for (PlayerEntity player : client.world.getPlayers()) {
            UUID playerId = player.getUuid();
            activePlayers.add(playerId);
            Track track = TRACKS.computeIfAbsent(playerId, id -> new Track(player));
            Vec3d pos = player.getPos().add(0, 0.04, 0);
            boolean nearby = client.player == null || player.squaredDistanceTo(client.player) <= 48.0 * 48.0;
            if (trailsEnabled && nearby) {
                if (player.getVelocity().horizontalLengthSquared() > 0.00015) {
                    track.positions.addFirst(pos);
                    int max = 4 + trailLength * 2;
                    while (track.positions.size() > max) track.positions.removeLast();
                } else if (!track.positions.isEmpty()) {
                    // Retire the oldest segment each tick so a stopped player leaves
                    // a short, smoothly fading tail instead of a permanent ribbon.
                    track.positions.removeLast();
                }
            } else {
                // Do not retain trail points for distant entities or disabled trails.
                track.positions.clear();
            }

            float health = player.getHealth();
            if (damageEnabled && nearby && health < track.health - 0.01f) {
                spawnBurst(pos.add(0, player.getHeight() * 0.58, 0), 5 + particleAmount / 5, 0.075);
                track.damageTicks = 9;
            }
            track.health = health;

            boolean grounded = player.isOnGround();
            if (nearby && jumpEnabled && track.wasGrounded && !grounded && player.getVelocity().y > 0.08) {
                track.jumpTicks = 12;
                track.jumpOrigin = pos;
                spawnBurst(pos, 3 + particleAmount / 12, 0.035);
            }
            if (nearby && landingEnabled && !track.wasGrounded && grounded) {
                track.landTicks = 12;
                spawnBurst(pos, 5 + particleAmount / 6, 0.055);
            }
            track.wasGrounded = grounded;
            if (track.jumpTicks > 0) track.jumpTicks--;
            if (track.landTicks > 0) track.landTicks--;
            if (track.damageTicks > 0) track.damageTicks--;
        }
        // Drop departed players immediately; otherwise UUID tracks accumulate
        // across dimension changes and long sessions.
        TRACKS.keySet().removeIf(id -> !activePlayers.contains(id));

        // Soft ambient motes around the local player add a subtle magical
        // atmosphere even when no jump/damage burst is happening.
        if (client.player != null && effectIntensity > 0 && particleAmount > 0
                && (++ambientTick % 4 == 0) && PARTICLES.size() < MAX_PARTICLES - 2) {
            Vec3d center = client.player.getPos().add(0, 0.65 + Math.random() * 1.15, 0);
            for (int n = 0; n < 2; n++) {
                double angle = Math.random() * Math.PI * 2.0;
                // Spread motes across a wider 3D halo instead of clustering at the feet.
                double radius = 0.45 + Math.random() * 2.15;
                double vertical = (Math.random() - 0.35) * 1.35;
                Vec3d pos = center.add(Math.cos(angle) * radius, vertical,
                        Math.sin(angle) * radius);
                Vec3d velocity = new Vec3d(-Math.sin(angle) * 0.0025, 0.004 + Math.random() * 0.006,
                        Math.cos(angle) * 0.0025);
                PARTICLES.add(new Particle(pos, velocity, 48 + (int)(Math.random() * 38)));
            }
        }

        Iterator<Particle> iterator = PARTICLES.iterator();
        while (iterator.hasNext()) {
            Particle p = iterator.next();
            p.position = p.position.add(p.velocity);
            p.velocity = p.velocity.multiply(0.94).add(0, -0.002, 0);
            p.age++;
            if (p.age >= p.life) iterator.remove();
        }
        if (PARTICLES.size() > MAX_PARTICLES) PARTICLES.subList(0, PARTICLES.size() - MAX_PARTICLES).clear();
    }

    private static void spawnBurst(Vec3d origin, int count, double speed) {
        if (particleAmount <= 0 || effectIntensity <= 0) return;
        int remaining = Math.max(0, MAX_PARTICLES - PARTICLES.size());
        int bounded = Math.max(0, Math.min(24, Math.min(count, remaining)));
        if (bounded == 0) return;
        for (int i = 0; i < bounded; i++) {
            double a = Math.PI * 2 * i / bounded;
            double y = ((i % 5) - 2) * 0.45;
            Vec3d velocity = new Vec3d(Math.cos(a) * speed, y * speed, Math.sin(a) * speed);
            PARTICLES.add(new Particle(origin, velocity, 18 + (i % 9)));
        }
    }

    private static void render(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null || client.player == null || context.matrixStack() == null
                || context.consumers() == null || context.camera() == null || effectIntensity <= 0) return;
        if (!trailsEnabled && !speedEnabled && !damageEnabled && !circleEnabled
                && !jumpEnabled && !landingEnabled && PARTICLES.isEmpty()) return;
        Vec3d camera = context.camera().getPos();
        float tickDelta = context.tickCounter().getTickDelta(false);
        MatrixStack matrices = context.matrixStack();
        VertexConsumer out = context.consumers().getBuffer(RenderLayer.getDebugQuads());
        // Drive cosmetic rotations from frame time rather than the 20 TPS world clock.
        double renderSeconds = System.nanoTime() / 1_000_000_000.0;

        for (PlayerEntity player : client.world.getPlayers()) {
            if (player.isInvisible() || player.isSpectator() || player.squaredDistanceTo(camera) > 48 * 48) continue;
            Track track = TRACKS.get(player.getUuid());
            if (track == null) continue;
            Vec3d renderPos = player.getLerpedPos(tickDelta);
            matrices.push();
            matrices.translate(renderPos.x - camera.x, renderPos.y - camera.y, renderPos.z - camera.z);
            Matrix4f matrix = matrices.peek().getPositionMatrix();
            double phase = renderSeconds * (animationSpeed / 55.0) + player.getId() * 0.53;
            double intensity = effectIntensity / 100.0;

            if (trailsEnabled) drawTrail(out, matrix, track.positions, renderPos, player.getHeight(), intensity, trailStyle, phase);
            if (circleEnabled) {
                double radius = 0.42 + circleSize / 100.0 * 0.55;
                // Layered halos give the ground marker depth without filling it as a disc.
                drawRing(out, matrix, radius * 1.10, 0.042, -phase * 0.55,
                        111, 73, 176, (int)(72 * intensity), 1.35);
                drawRing(out, matrix, radius, 0.045, phase,
                        178, 126, 255, (int)(225 * intensity), 1.25);
                drawRing(out, matrix, radius * 0.72, 0.048, -phase * 0.72,
                        218, 183, 255, (int)(95 * intensity), 0.85);
            }
            double speed = player.getVelocity().horizontalLength();
            if (speedEnabled && speed > 0.035) {
                double pulse = 0.85 + Math.sin(phase * 2.2) * 0.12;
                int speedAlpha = (int)(155 * Math.min(1.0, speed * 5.0) * intensity);
                drawRing(out, matrix, 0.48 * pulse, 0.20, -phase, 190, 125, 255,
                        speedAlpha, 0.75);
                drawRing(out, matrix, 0.61 * pulse, 0.13, phase * 0.7,
                        130, 91, 220, speedAlpha / 2, 0.55);
                drawSpeedStreaks(out, matrix, phase, speed, intensity, motionBlurStrength / 100.0);
            }
            if (jumpEnabled && track.jumpTicks > 0) {
                double progress = 1.0 - track.jumpTicks / 12.0;
                Matrix4f jumpMatrix = new Matrix4f(matrix).translate(
                        (float) (track.jumpOrigin.x - renderPos.x),
                        (float) (track.jumpOrigin.y - renderPos.y),
                        (float) (track.jumpOrigin.z - renderPos.z));
                double expansion = 0.28 + progress * 1.15;
                int alpha = (int)(235 * (1.0 - progress) * intensity);
                drawRing(out, jumpMatrix, expansion, 0.12, phase * 0.7,
                        205, 158, 255, alpha, 1.7);
                drawRing(out, jumpMatrix, expansion * 0.72, 0.145, -phase * 0.9,
                        130, 88, 225, alpha * 3 / 4, 1.0);
                drawRing(out, jumpMatrix, expansion * 0.48, 0.17, phase * 1.25,
                        238, 210, 255, alpha / 2, 0.7);
                for (int ray = 0; ray < 8; ray++) {
                    double angle = phase + ray * Math.PI / 4.0;
                    double radius = 0.35 + progress * 0.65;
                    float x0 = (float)(Math.cos(angle) * radius);
                    float z0 = (float)(Math.sin(angle) * radius);
                    float x1 = (float)(Math.cos(angle) * (radius + 0.22));
                    float z1 = (float)(Math.sin(angle) * (radius + 0.22));
                    quad(out, jumpMatrix, x0, 0.04f, z0, x0, 0.075f, z0, x1, 0.075f, z1, x1, 0.04f, z1,
                            225, 190, 255, alpha * 2 / 3);
                }
            }
            if (landingEnabled && track.landTicks > 0) {
                double progress = 1.0 - track.landTicks / 12.0;
                drawRing(out, matrix, 0.35 + progress * 0.95, 0.025, 0,
                        164, 103, 235, (int)(210 * (1.0 - progress) * intensity), 1.0);
            }
            if (damageEnabled && track.damageTicks > 0) {
                double hitFade = track.damageTicks / 9.0;
                double hitY = player.getHeight() * 0.58;
                int hitAlpha = (int)(205 * hitFade * intensity);
                // Layered expanding rings make the damage pulse readable at a glance.
                drawRing(out, matrix, 0.43 + (1.0 - hitFade) * 0.10, hitY, phase,
                        255, 105, 190, hitAlpha, 0.9);
                drawRing(out, matrix, 0.57 + (1.0 - hitFade) * 0.14, hitY + 0.16, -phase * 1.25,
                        255, 190, 235, hitAlpha * 2 / 3, 0.65);
                // Eight short vertical shards orbit the hit point, fading with the pulse.
                for (int shard = 0; shard < 8; shard++) {
                    double angle = phase * 0.8 + shard * (Math.PI * 2.0 / 8.0);
                    double radius = 0.48 + (1.0 - hitFade) * 0.16;
                    double sx = Math.cos(angle) * radius;
                    double sz = Math.sin(angle) * radius;
                    double tx = -Math.sin(angle) * 0.025;
                    double tz = Math.cos(angle) * 0.025;
                    double lift = 0.10 + (shard % 3) * 0.035;
                    quad(out, matrix,
                            (float)(sx - tx), (float)(hitY - lift), (float)(sz - tz),
                            (float)(sx + tx), (float)(hitY - lift), (float)(sz + tz),
                            (float)(sx + tx * 0.35), (float)(hitY + lift), (float)(sz + tz * 0.35),
                            (float)(sx - tx * 0.35), (float)(hitY + lift), (float)(sz - tz * 0.35),
                            255, 135 + shard * 8, 205, hitAlpha);
                }
            }
            matrices.pop();
        }

        for (Particle p : PARTICLES) {
            if (p.position.squaredDistanceTo(camera) > 48 * 48) continue;
            float x = (float)(p.position.x - camera.x);
            float y = (float)(p.position.y - camera.y);
            float z = (float)(p.position.z - camera.z);
            int alpha = (int)(230 * (1.0 - p.age / (double)p.life) * effectIntensity / 100.0);
            float lifeProgress = p.age / (float)p.life;
            float size = 0.020f + 0.024f * (1.0f - lifeProgress);
            // Camera-facing billboards keep motes visible from every viewing angle.
            MatrixStack billboard = context.matrixStack();
            billboard.push();
            billboard.translate(x, y, z);
            billboard.multiply(context.camera().getRotation());
            Matrix4f particleMatrix = billboard.peek().getPositionMatrix();
            // Slowly alternate lavender and pink to tie the ambient field into the client palette.
            double huePulse = 0.5 + 0.5 * Math.sin((p.age + ambientTick) * 0.055);
            int moteRed = (int)(166 + 68 * huePulse);
            int moteGreen = (int)(105 + 24 * huePulse);
            int moteBlue = 255;
            // Three soft layers create a brighter, more legible magical mote.
            quad(out, particleMatrix, -size*3.2f,-size*3.2f,0, size*3.2f,-size*3.2f,0,
                    size*3.2f,size*3.2f,0, -size*3.2f,size*3.2f,0, moteRed, moteGreen, moteBlue,alpha/7);
            quad(out, particleMatrix, -size*1.75f,-size*1.75f,0, size*1.75f,-size*1.75f,0,
                    size*1.75f,size*1.75f,0, -size*1.75f,size*1.75f,0, moteRed, moteGreen, moteBlue,alpha/3);
            quad(out, particleMatrix, -size,-size,0, size,-size,0,
                    size,size,0, -size,size,0, 245,225,255,alpha);
            billboard.pop();
        }
    }

    private static void drawTrail(VertexConsumer out, Matrix4f m, Deque<Vec3d> points, Vec3d origin,
                                  double playerHeight, double intensity, int style, double phase) {
        if (points.size() < 2) return;
        Vec3d previous = null;
        int index = 0;
        int count = points.size();
        for (Vec3d worldPoint : points) {
            Vec3d point = worldPoint.subtract(origin);
            if (previous != null) {
                if (style == 2 && index % 3 == 2) { previous = point; index++; continue; }
                if (style == 3 && index % 5 == 4) { previous = point; index++; continue; }
                Vec3d delta = point.subtract(previous);
                double len = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
                if (len > 0.0001) {
                    double fade = 1.0 - index / (double)count;
                    double pulse = 0.58 + 0.42 * (0.5 + 0.5 * Math.sin(phase * 2.0 - index * 0.42));
                    double width = (0.052 + trailLength / 100.0 * 0.060) * fade;
                    if (style == 1 || style == 3) width *= pulse;
                    if (style == 2) width *= 0.62;
                    if (style == 3) width *= 1.45;
                    double sx = -delta.z / len * width;
                    double sz = delta.x / len * width;
                    int alpha = (int)(215 * fade * intensity * (style == 1 || style == 3 ? pulse : 1.0));
                    int red = style == 2 ? 145 : style == 1 ? 207 : style == 3 ? (int)(125 + 80 * fade) : 180;
                    int green = style == 2 ? 92 : style == 1 ? 157 : style == 3 ? (int)(95 + 130 * (1.0 - fade)) : 115;
                    int blue = 255;
                    // A translucent full-height sheet follows the same path. The
                    // mirrored pair makes the trail readable from either side, not
                    // just as a thin strip glued to the player's feet.
                    // Broad vertical glass panels make the trail read as a reflective
                    // mirror ribbon from the player's feet to the full head height.
                    double sheetWidth = Math.max(0.34, width * 3.8);
                    // Keep the sheet translucent so terrain remains visible through it.
                    double sheetAlpha = Math.max(5, alpha * 0.38);
                    quad(out, m,
                            (float)(previous.x + (-delta.z / len) * sheetWidth), (float)previous.y,
                            (float)(previous.z + (delta.x / len) * sheetWidth),
                            (float)(previous.x - (-delta.z / len) * sheetWidth), (float)previous.y,
                            (float)(previous.z - (delta.x / len) * sheetWidth),
                            (float)(point.x - (-delta.z / len) * sheetWidth), (float)(point.y + playerHeight),
                            (float)(point.z - (delta.x / len) * sheetWidth),
                            (float)(point.x + (-delta.z / len) * sheetWidth), (float)(point.y + playerHeight),
                            (float)(point.z + (delta.x / len) * sheetWidth),
                            red, green, blue, (int)sheetAlpha);
                    quad(out, m,
                            (float)(previous.x - (-delta.z / len) * sheetWidth), (float)(previous.y + playerHeight),
                            (float)(previous.z - (delta.x / len) * sheetWidth),
                            (float)(previous.x + (-delta.z / len) * sheetWidth), (float)(previous.y + playerHeight),
                            (float)(previous.z + (delta.x / len) * sheetWidth),
                            (float)(point.x + (-delta.z / len) * sheetWidth), (float)(point.y),
                            (float)(point.z + (delta.x / len) * sheetWidth),
                            (float)(point.x - (-delta.z / len) * sheetWidth), (float)(point.y),
                            (float)(point.z - (delta.x / len) * sheetWidth),
                            red, green, blue, (int)sheetAlpha);

                    // A narrow pearlescent reflection runs through the centre of
                    // both faces, giving the wide panel a glass/mirror highlight.
                    double reflectionWidth = sheetWidth * 0.22;
                    int reflectionAlpha = Math.max(2, (int)(sheetAlpha * 0.62));
                    quad(out, m,
                            (float)(previous.x + (-delta.z / len) * reflectionWidth), (float)previous.y,
                            (float)(previous.z + (delta.x / len) * reflectionWidth),
                            (float)(previous.x - (-delta.z / len) * reflectionWidth), (float)previous.y,
                            (float)(previous.z - (delta.x / len) * reflectionWidth),
                            (float)(point.x - (-delta.z / len) * reflectionWidth), (float)(point.y + playerHeight),
                            (float)(point.z - (delta.x / len) * reflectionWidth),
                            (float)(point.x + (-delta.z / len) * reflectionWidth), (float)(point.y + playerHeight),
                            (float)(point.z + (delta.x / len) * reflectionWidth),
                            238, 220, 255, reflectionAlpha);

                    // Broad low-alpha underglow plus a sharper colored core:
                    // this gives the ribbon a glass/neon edge without changing its path.
                    double glow = width * 3.4;
                    quad(out,m,(float)(previous.x+(-delta.z/len)*glow),(float)previous.y,
                            (float)(previous.z+(delta.x/len)*glow),
                            (float)(previous.x-(-delta.z/len)*glow),(float)previous.y,
                            (float)(previous.z-(delta.x/len)*glow),
                            (float)(point.x-(-delta.z/len)*glow),(float)point.y,
                            (float)(point.z-(delta.x/len)*glow),
                            (float)(point.x+(-delta.z/len)*glow),(float)point.y,
                            (float)(point.z+(delta.x/len)*glow),red,green,blue,Math.max(1, alpha / 4));
                    quad(out,m,(float)(previous.x+sx),(float)previous.y,(float)(previous.z+sz),
                            (float)(previous.x-sx),(float)previous.y,(float)(previous.z-sz),
                            (float)(point.x-sx),(float)point.y,(float)(point.z-sz),
                            (float)(point.x+sx),(float)point.y,(float)(point.z+sz),
                            Math.min(255, red + 22),Math.min(255, green + 22),blue,alpha);
                }
            }
            previous = point;
            index++;
        }
    }

    private static void drawRing(VertexConsumer out, Matrix4f m, double radius, double y, double rotation,
                                 int r, int g, int b, int alpha, double width) {
        if (alpha <= 0) return;
        for (int i=0;i<SEGMENTS;i++) {
            double a0 = Math.PI*2*i/SEGMENTS+rotation;
            double a1 = Math.PI*2*(i+1)/SEGMENTS+rotation;
            double x0=Math.cos(a0)*radius, z0=Math.sin(a0)*radius;
            double x1=Math.cos(a1)*radius, z1=Math.sin(a1)*radius;
            double w=0.012*width;
            quad(out,m,(float)(x0-Math.sin(a0)*w),(float)y,(float)(z0+Math.cos(a0)*w),
                    (float)(x0+Math.sin(a0)*w),(float)y,(float)(z0-Math.cos(a0)*w),
                    (float)(x1+Math.sin(a1)*w),(float)y,(float)(z1-Math.cos(a1)*w),
                    (float)(x1-Math.sin(a1)*w),(float)y,(float)(z1+Math.cos(a1)*w),r,g,b,alpha);
        }
    }

    private static void drawSpeedStreaks(VertexConsumer out, Matrix4f m, double phase, double speed, double intensity, double blurStrength) {
        if (blurStrength <= 0.001) return;
        int streakCount = 2 + (int)Math.round(6.0 * blurStrength);
        for (int i=0;i<streakCount;i++) {
            double a=phase+i*(Math.PI*2.0/streakCount);
            double inner=0.48, outer=inner+Math.min(0.85,speed*(2.0+blurStrength*5.0));
            float x0=(float)(Math.cos(a)*inner), z0=(float)(Math.sin(a)*inner);
            float x1=(float)(Math.cos(a)*outer), z1=(float)(Math.sin(a)*outer);
            quad(out,m,x0,0.12f,z0,x0,0.145f,z0,x1,0.145f,z1,x1,0.12f,z1,
                    195,145,255,(int)(Math.min(210, 170*blurStrength)*intensity));
        }
    }

    private static void quad(VertexConsumer out, Matrix4f m,
                             float x0,float y0,float z0,float x1,float y1,float z1,
                             float x2,float y2,float z2,float x3,float y3,float z3,
                             int r,int g,int b,int a) {
        if (a <= 0) return;
        vertex(out,m,x0,y0,z0,r,g,b,a); vertex(out,m,x1,y1,z1,r,g,b,a);
        vertex(out,m,x2,y2,z2,r,g,b,a); vertex(out,m,x3,y3,z3,r,g,b,a);
    }
    private static void vertex(VertexConsumer out, Matrix4f m,float x,float y,float z,int r,int g,int b,int a) {
        out.vertex(m,x,y,z).color(r,g,b,a).normal(0,1,0);
    }

    public static String getTrailStyleName() {
        return switch (trailStyle) { case 1 -> "PULSE"; case 2 -> "DASH"; case 3 -> "AURORA"; default -> "RIBBON"; };
    }

    public static void nextTrailStyle() { trailStyle = (trailStyle + 1) % 4; }

    private static final class Track {
        final Deque<Vec3d> positions = new ArrayDeque<>();
        float health;
        boolean wasGrounded;
        int jumpTicks, landTicks, damageTicks;
        Vec3d jumpOrigin = Vec3d.ZERO;
        Track(PlayerEntity player) { health=player.getHealth(); wasGrounded=player.isOnGround(); }
    }
    private static final class Particle {
        Vec3d position, velocity;
        final int life;
        int age;
        Particle(Vec3d position, Vec3d velocity, int life) { this.position=position; this.velocity=velocity; this.life=life; }
    }
}
