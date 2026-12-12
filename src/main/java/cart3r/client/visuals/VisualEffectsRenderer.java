package cart3r.client.visuals;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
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
    /** 0 = soft, 1 = pink neon, 2 = performance. */
    public static int visualPreset = 1;
    /** 0 = smooth ribbon, 1 = animated pulse, 2 = segmented dash. */
    public static int trailStyle = 0;

    private static final Map<UUID, Track> TRACKS = new HashMap<>();
    private static Object trackedWorld;
    private static final List<Particle> PARTICLES = new ArrayList<>();
    private static final int SEGMENTS = 40;
    private static final int MAX_PARTICLES = 900;

    private VisualEffectsRenderer() {}

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> tick(client));
        MirrorTrailShader.register();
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
                track.jumpTicks = 20;
                track.jumpOriginY = player.getY();
                spawnBurst(pos.add(0, 0.035, 0), 8 + particleAmount / 5, 0.065);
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
        boolean mirrorReady = trailsEnabled && trailStyle == 4 && MirrorTrailShader.capture(client);
        BufferBuilder mirrorBuffer = mirrorReady
                ? Tessellator.getInstance().begin(net.minecraft.client.render.VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR)
                : null;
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

            if (trailsEnabled) {
                if (mirrorBuffer != null) drawTrail(mirrorBuffer, matrix, track.positions, renderPos, intensity, trailStyle, phase);
                else drawTrail(out, matrix, track.positions, renderPos, intensity, trailStyle, phase);
                if (trailStyle == 4) drawFullBodyMirrorTrail(out, matrix, track.positions, renderPos,
                        player.getHeight(), intensity, phase);
            }
            if (circleEnabled) {
                double radius = 0.42 + circleSize / 100.0 * 0.55;
                // Layered halos give the ground marker depth without filling it as a disc.
                drawRing(out, matrix, radius * 1.10, 0.042, -phase * 0.55,
                        255, 72, 170, (int)(72 * intensity), 1.35);
                drawRing(out, matrix, radius, 0.045, phase,
                        255, 105, 180, (int)(225 * intensity), 1.25);
                drawRing(out, matrix, radius * 0.72, 0.048, -phase * 0.72,
                        255, 190, 225, (int)(95 * intensity), 0.85);
            }
            double speed = player.getVelocity().horizontalLength();
            if (speedEnabled && speed > 0.035) {
                double pulse = 0.85 + Math.sin(phase * 2.2) * 0.12;
                int speedAlpha = (int)(155 * Math.min(1.0, speed * 5.0) * intensity);
                drawRing(out, matrix, 0.48 * pulse, 0.20, -phase, 255, 82, 170,
                        speedAlpha, 0.75);
                drawRing(out, matrix, 0.61 * pulse, 0.13, phase * 0.7,
                        210, 55, 140, speedAlpha / 2, 0.55);
                drawSpeedStreaks(out, matrix, phase, speed, intensity);
            }
            if (jumpEnabled && track.jumpTicks > 0) {
                // Anchor the jump halo to the take-off point so it remains visible
                // beneath the player while they rise, rather than following their feet.
                double groundY = track.jumpOriginY - renderPos.y + 0.055;
                double progress = 1.0 - track.jumpTicks / 20.0;
                double fade = Math.min(1.0, track.jumpTicks / 5.0);
                double pulse = 0.5 + 0.5 * Math.sin(phase * 3.2);
                double expansion = 0.48 + progress * 0.82 + pulse * 0.08;
                int alpha = (int)(245 * fade * intensity);
                drawRing(out, matrix, expansion, groundY, phase * 0.7,
                        255, 105, 185, alpha, 2.8);
                drawRing(out, matrix, expansion * 0.82, groundY + 0.012, -phase * 0.9,
                        255, 190, 225, (int)(alpha * 0.82), 1.65);
                drawRing(out, matrix, expansion * 0.56, groundY + 0.024, phase * 1.25,
                        255, 235, 248, (int)(alpha * 0.65), 1.0);
                // Bright radial ticks make the jump trigger readable at a glance.
                for (int ray = 0; ray < 12; ray++) {
                    double angle = phase * 0.65 + ray * Math.PI / 6.0;
                    double radius = expansion * 0.78;
                    float x0 = (float)(Math.cos(angle) * radius);
                    float z0 = (float)(Math.sin(angle) * radius);
                    float x1 = (float)(Math.cos(angle) * (radius + 0.19));
                    float z1 = (float)(Math.sin(angle) * (radius + 0.19));
                    quad(out, matrix, x0, (float)groundY, z0, x0, (float)(groundY + 0.035), z0,
                            x1, (float)(groundY + 0.035), z1, x1, (float)groundY, z1,
                            255, 205, 235, (int)(alpha * 0.8));
                }
            }
            if (landingEnabled && track.landTicks > 0) {
                double progress = 1.0 - track.landTicks / 12.0;
                drawRing(out, matrix, 0.35 + progress * 0.95, 0.025, 0,
                        235, 75, 160, (int)(210 * (1.0 - progress) * intensity), 1.0);
            }
            if (damageEnabled && track.damageTicks > 0) {
                drawRing(out, matrix, 0.43, player.getHeight() * 0.58, phase,
                        255, 105, 190, (int)(120 * track.damageTicks / 9.0 * intensity), 0.55);
            }
            matrices.pop();
        }

        if (mirrorBuffer != null) MirrorTrailShader.draw(mirrorBuffer, client);

        for (Particle p : PARTICLES) {
            if (p.position.squaredDistanceTo(camera) > 48 * 48) continue;
            float x = (float)(p.position.x - camera.x);
            float y = (float)(p.position.y - camera.y);
            float z = (float)(p.position.z - camera.z);
            int alpha = (int)(230 * (1.0 - p.age / (double)p.life) * effectIntensity / 100.0);
            float size = 0.018f + 0.018f * (1.0f - p.age / (float)p.life);
            quad(out, context.matrixStack().peek().getPositionMatrix(), x-size,y-size,z, x+size,y-size,z,
                    x+size,y+size,z, x-size,y+size,z, 255,115,190,alpha);
        }
    }

    private static void drawTrail(VertexConsumer out, Matrix4f m, Deque<Vec3d> points, Vec3d origin,
                                  double intensity, int style, double phase) {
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
                    // SILVER MIRROR: the dedicated render path samples a captured
                    // world-color framebuffer; these bands add graphite/chrome depth.
                    double shimmer = 0.5 + 0.5 * Math.sin(phase * 2.8 - index * 0.34);
                    double mirrorBand = 0.5 + 0.5 * Math.sin(phase * 1.65 + index * 0.19);
                    int chrome = style == 4 ? (int)(112 + 125 * shimmer) : (int)(150 + 55 * shimmer);
                    int red = Math.min(255, chrome + (style == 4 ? 12 : 28));
                    int green = Math.min(255, chrome + (style == 4 ? 17 : 31));
                    int blue = Math.min(255, chrome + (style == 4 ? 24 : 38));
                    if (style == 5) {
                        // Pink Neon: saturated rose core with a brighter travelling pulse.
                        red = 255;
                        green = (int)(48 + 62 * pulse);
                        blue = (int)(166 + 78 * shimmer);
                    } else if (style == 6) {
                        // Galaxy: cycle between violet, electric blue and magenta along the trail.
                        double hue = phase * 0.42 - index * 0.085;
                        red = (int)(145 + 105 * (0.5 + 0.5 * Math.sin(hue)));
                        green = (int)(72 + 115 * (0.5 + 0.5 * Math.sin(hue + 2.1)));
                        blue = (int)(185 + 70 * (0.5 + 0.5 * Math.sin(hue + 4.2)));
                    }
                    // Broad low-alpha underglow plus a sharper colored core:
                    // this gives the ribbon a glass/neon edge without changing its path.
                    double glow = width * (style == 5 ? 4.8 : style == 6 ? 4.1 : 3.4);
                    quad(out,m,(float)(previous.x+(-delta.z/len)*glow),(float)previous.y,
                            (float)(previous.z+(delta.x/len)*glow),
                            (float)(previous.x-(-delta.z/len)*glow),(float)previous.y,
                            (float)(previous.z-(delta.x/len)*glow),
                            (float)(point.x-(-delta.z/len)*glow),(float)point.y,
                            (float)(point.z-(delta.x/len)*glow),
                            (float)(point.x+(-delta.z/len)*glow),(float)point.y,
                            (float)(point.z+(delta.x/len)*glow),red,green,blue,Math.max(1, alpha / 4));
                    if (style == 4) {
                        // Dark graphite backing makes the chrome highlights read as metal.
                        double back = width * 0.92;
                        double nx = -delta.z / len, nz = delta.x / len;
                        quad(out,m,(float)(previous.x+nx*back),(float)previous.y,(float)(previous.z+nz*back),
                                (float)(previous.x-nx*back),(float)previous.y,(float)(previous.z-nz*back),
                                (float)(point.x-nx*back),(float)point.y,(float)(point.z-nz*back),
                                (float)(point.x+nx*back),(float)point.y,(float)(point.z+nz*back),
                                38,43,52,(int)(alpha * 0.82));
                    }
                    quad(out,m,(float)(previous.x+sx),(float)previous.y,(float)(previous.z+sz),
                            (float)(previous.x-sx),(float)previous.y,(float)(previous.z-sz),
                            (float)(point.x-sx),(float)point.y,(float)(point.z-sz),
                            (float)(point.x+sx),(float)point.y,(float)(point.z+sz),
                            Math.min(255, red + 22),Math.min(255, green + 22),blue,alpha);
                    if (style == 4) {
                        // Thin animated white reflection band travelling over the ribbon.
                        double highlight = width * (0.10 + mirrorBand * 0.24);
                        double offset = (mirrorBand - 0.5) * width * 0.72;
                        double nx = -delta.z / len, nz = delta.x / len;
                        double ox = nx * offset, oz = nz * offset;
                        quad(out,m,
                                (float)(previous.x+ox+nx*highlight),(float)(previous.y+0.006),(float)(previous.z+oz+nz*highlight),
                                (float)(previous.x+ox-nx*highlight),(float)(previous.y+0.006),(float)(previous.z+oz-nz*highlight),
                                (float)(point.x+ox-nx*highlight),(float)(point.y+0.006),(float)(point.z+oz-nz*highlight),
                                (float)(point.x+ox+nx*highlight),(float)(point.y+0.006),(float)(point.z+oz+nz*highlight),
                                250,253,255,(int)(alpha * (0.34 + shimmer * 0.42)));
                    }
                }
            }
            previous = point;
            index++;
        }
    }

    /** Broad vertical mirror ribbon spanning the player's full height, not just the ground line. */
    private static void drawFullBodyMirrorTrail(VertexConsumer out, Matrix4f m, Deque<Vec3d> points,
                                                 Vec3d origin, float playerHeight, double intensity, double phase) {
        if (points.size() < 2) return;
        Vec3d previous = null;
        int index = 0;
        int count = points.size();
        double height = Math.max(1.0, Math.min(2.5, playerHeight));
        for (Vec3d worldPoint : points) {
            Vec3d point = worldPoint.subtract(origin);
            if (previous != null) {
                Vec3d delta = point.subtract(previous);
                double len = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
                if (len > 0.0001) {
                    double fade = 1.0 - index / (double) count;
                    double width = (0.18 + trailLength / 100.0 * 0.13) * fade;
                    double nx = -delta.z / len, nz = delta.x / len;
                    double bottom = -height * 0.48, top = height * 0.52;
                    int alpha = (int)(150 * fade * intensity);
                    // Translucent wide glass body, extending from ankle level to above the head.
                    quad(out, m,
                            (float)(previous.x + nx * width), (float)(previous.y + bottom), (float)(previous.z + nz * width),
                            (float)(previous.x - nx * width), (float)(previous.y + bottom), (float)(previous.z - nz * width),
                            (float)(point.x - nx * width), (float)(point.y + top), (float)(point.z - nz * width),
                            (float)(point.x + nx * width), (float)(point.y + top), (float)(point.z + nz * width),
                            118, 130, 151, Math.max(1, alpha / 3));
                    // Two vertical chrome reflections make the whole ribbon read as a mirror.
                    for (int band = 0; band < 2; band++) {
                        double offset = (band == 0 ? -0.42 : 0.42) * width;
                        double bx = nx * offset, bz = nz * offset;
                        double shimmer = 0.5 + 0.5 * Math.sin(phase * 2.2 - index * 0.31 + band);
                        double bw = width * (0.035 + shimmer * 0.055);
                        double lx = nx * bw, lz = nz * bw;
                        quad(out, m,
                                (float)(previous.x + bx + lx), (float)(previous.y + bottom), (float)(previous.z + bz + lz),
                                (float)(previous.x + bx - lx), (float)(previous.y + bottom), (float)(previous.z + bz - lz),
                                (float)(point.x + bx - lx), (float)(point.y + top), (float)(point.z + bz - lz),
                                (float)(point.x + bx + lx), (float)(point.y + top), (float)(point.z + bz + lz),
                                245, 249, 255, (int)(alpha * (0.42 + shimmer * 0.5)));
                    }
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

    private static void drawSpeedStreaks(VertexConsumer out, Matrix4f m, double phase, double speed, double intensity) {
        for (int i=0;i<8;i++) {
            double a=phase+i*Math.PI/4;
            double inner=0.55, outer=inner+Math.min(0.55,speed*3.0);
            float x0=(float)(Math.cos(a)*inner), z0=(float)(Math.sin(a)*inner);
            float x1=(float)(Math.cos(a)*outer), z1=(float)(Math.sin(a)*outer);
            quad(out,m,x0,0.12f,z0,x0,0.145f,z0,x1,0.145f,z1,x1,0.12f,z1,
                    255,125,190,(int)(130*intensity));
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
        return switch (trailStyle) {
            case 1 -> "PULSE"; case 2 -> "DASH"; case 3 -> "AURORA";
            case 4 -> "SILVER MIRROR"; case 5 -> "PINK NEON";
            case 6 -> "GALAXY"; default -> "RIBBON";
        };
    }

    public static void nextTrailStyle() { trailStyle = (trailStyle + 1) % 7; }

    private static final class Track {
        final Deque<Vec3d> positions = new ArrayDeque<>();
        float health;
        boolean wasGrounded;
        int jumpTicks, landTicks, damageTicks;
        double jumpOriginY;
        Track(PlayerEntity player) { health=player.getHealth(); wasGrounded=player.isOnGround(); }
    }
    private static final class Particle {
        Vec3d position, velocity;
        final int life;
        int age;
        Particle(Vec3d position, Vec3d velocity, int life) { this.position=position; this.velocity=velocity; this.life=life; }
    }
}
