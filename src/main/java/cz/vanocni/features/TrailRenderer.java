package cz.vanocni.features;

import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import java.util.Set;

/**
 * Renders the built-in cosmetic trails.
 *
 * Geometry is intentionally biased behind the player's shoulders/back or around
 * the lower body. This keeps first-person and third-person views readable while
 * still giving VIP effects a distinctive silhouette and layered colour.
 */
final class TrailRenderer {
    private static final Color ICE = Color.fromRGB(205, 244, 255);
    private static final Color BLUE = Color.fromRGB(90, 190, 255);
    private static final Color AURORA = Color.fromRGB(75, 225, 190);
    private static final Color GOLD = Color.fromRGB(255, 220, 135);
    private static final Color VIOLET = Color.fromRGB(160, 115, 255);

    private static final Set<String> SUPPORTED_TRAIL_IDS = Set.of(
            "snow_orbit", "aurora_ribbon", "stardust", "comet_wake",
            "winter_fox", "crystal_heart", "snow_globe",
            "celestial_wings", "void_crown", "frost_phoenix", "prismatic_dragon",
            "celestial_tempest", "eclipse_dragon", "aurora_seraph",
            "astral_guardian", "frost_leviathan"
    );

    static Set<String> supportedTrailIds() {
        return SUPPORTED_TRAIL_IDS;
    }

    void render(Player player, String id, long animationTick, long intervalTicks) {
        if (player == null || !player.isValid() || player.isDead()
                || player.isInvisible() || player.getGameMode() == GameMode.SPECTATOR) {
            return;
        }

        Location base = player.getLocation();
        World world = base.getWorld();
        if (world == null) return;

        Vector direction = base.getDirection().setY(0);
        if (direction.lengthSquared() < 0.001) direction = new Vector(0, 0, 1);
        direction.normalize();
        Vector right = new Vector(direction.getZ(), 0, -direction.getX());
        Vector back = direction.clone().multiply(-1);
        boolean moving = player.getVelocity().clone().setY(0).lengthSquared() > 0.001
                && player.isOnGround();

        switch (id) {
            case "snow_orbit" -> renderSnowOrbit(world, base, animationTick, moving);
            case "aurora_ribbon" -> renderAuroraRibbon(world, base, right, back, animationTick);
            case "stardust" -> renderStardust(world, base, back, animationTick, intervalTicks, moving);
            case "comet_wake" -> renderCometWake(world, base, back, animationTick, intervalTicks, moving);
            case "winter_fox" -> renderWinterFox(world, base, right, back, animationTick);
            case "crystal_heart" -> renderCrystalHeart(world, base, right, back, animationTick, intervalTicks);
            case "snow_globe" -> renderSnowGlobe(world, base, animationTick, intervalTicks);

            case "celestial_wings" -> renderCelestialWings(world, base, right, back, animationTick, intervalTicks);
            case "void_crown" -> renderVoidCrown(world, base, right, back, animationTick, intervalTicks);
            case "frost_phoenix" -> renderFrostPhoenix(world, base, right, back, animationTick, intervalTicks);
            case "prismatic_dragon" -> renderPrismaticDragon(world, base, right, back, animationTick);
            case "celestial_tempest" -> renderCelestialTempest(world, base, right, back, animationTick, intervalTicks);
            case "eclipse_dragon" -> renderEclipseDragon(world, base, right, back, animationTick, intervalTicks);
            case "aurora_seraph" -> renderAuroraSeraph(world, base, right, back, animationTick, intervalTicks);
            case "astral_guardian" -> renderAstralGuardian(world, base, right, back, animationTick, intervalTicks);
            case "frost_leviathan" -> renderFrostLeviathan(world, base, right, back, animationTick, intervalTicks);
            default -> { }
        }
    }

    private void renderSnowOrbit(World world, Location base, long tick, boolean moving) {
        for (int i = 0; i < 4; i++) {
            double angle = tick * 0.095 + i * Math.PI / 2.0;
            Location point = base.clone().add(Math.cos(angle) * 0.38,
                    0.32 + Math.sin(angle * 1.25) * 0.30,
                    Math.sin(angle) * 0.38);
            dust(world, point, i % 2 == 0 ? ICE : BLUE, 0.72f);
            if (i == 0) world.spawnParticle(Particle.SNOWFLAKE, point, 0);
        }
        if (moving) {
            Location wake = base.clone().add(0, 0.16, -0.36);
            world.spawnParticle(Particle.SNOWFLAKE, wake, 2, 0.14, 0.04, 0.14, 0.006);
        }
    }

    private void renderAuroraRibbon(World world, Location base, Vector right, Vector back, long tick) {
        for (int side : new int[]{-1, 1}) {
            for (int i = 0; i < 6; i++) {
                double t = i / 5.0;
                double wave = Math.sin(t * Math.PI * 1.8 + tick * 0.075) * 0.10;
                Location point = base.clone().add(back.clone().multiply(0.22 + t * 0.42))
                        .add(right.clone().multiply(side * (0.25 + wave)))
                        .add(0, 0.22 + t * 1.18, 0);
                dust(world, point, blend(AURORA, BLUE, t), 0.68f - (float) t * 0.10f);
                if (i == 2) world.spawnParticle(Particle.END_ROD, point, 0);
            }
        }
    }

    private void renderStardust(World world, Location base, Vector back, long tick,
                                long intervalTicks, boolean moving) {
        if (!moving && !crossed(tick, intervalTicks, 10L)) return;
        for (int i = 0; i < 4; i++) {
            double t = i / 3.0;
            Location point = base.clone().add(back.clone().multiply(0.32 + t * 0.82))
                    .add(0, 0.20 + Math.sin(tick * 0.08 + i * 0.75) * 0.10, 0);
            dust(world, point, i % 2 == 0 ? GOLD : ICE, 0.72f - (float) t * 0.18f);
            if (i == 0 && crossed(tick, intervalTicks, 12L)) {
                world.spawnParticle(Particle.END_ROD, point, 0);
            }
        }
    }

    private void renderCometWake(World world, Location base, Vector back, long tick,
                                 long intervalTicks, boolean moving) {
        Location tail = base.clone().add(back.clone().multiply(0.46)).add(0, 0.36, 0);
        for (int i = 0; i < 5; i++) {
            double t = i / 4.0;
            Location point = tail.clone().add(back.clone().multiply(t * 0.96))
                    .add(0, Math.sin(tick * 0.09 + i * 0.65) * 0.08, 0);
            dust(world, point, i < 2 ? ICE : BLUE, 0.78f - (float) t * 0.22f);
            if (i == 0 || i == 3) world.spawnParticle(Particle.SNOWFLAKE, point, 0);
        }
        if (moving && crossed(tick, intervalTicks, 10L)) {
            world.spawnParticle(Particle.END_ROD, tail, 0);
        }
    }

    private void renderWinterFox(World world, Location base, Vector right, Vector back, long tick) {
        for (int i = 0; i < 7; i++) {
            double t = i / 6.0;
            double sway = Math.sin(tick * 0.09 + t * 2.4) * (0.07 + t * 0.11);
            Location point = base.clone().add(back.clone().multiply(0.18 + t * 0.78))
                    .add(right.clone().multiply(sway))
                    .add(0, 0.18 + t * 0.38 + Math.sin(tick * 0.10 + t * 2.0) * 0.10, 0);
            dust(world, point, blend(BLUE, ICE, t), 0.76f - (float) t * 0.16f);
            if (i % 2 == 0) world.spawnParticle(Particle.SNOWFLAKE, point, 0);
        }
        for (int side : new int[]{-1, 1}) {
            Location ear = base.clone().add(back.clone().multiply(0.26))
                    .add(right.clone().multiply(side * 0.18)).add(0, 1.72, 0);
            dust(world, ear, ICE, 0.78f);
        }
    }

    private void renderCrystalHeart(World world, Location base, Vector right, Vector back,
                                    long tick, long intervalTicks) {
        // A small crystal emblem sits on the upper back rather than in front of the camera.
        Location center = base.clone().add(back.clone().multiply(0.48)).add(0, 1.10, 0);
        for (int i = 0; i < 12; i++) {
            double angle = i * Math.PI * 2.0 / 12.0;
            double sin = Math.sin(angle);
            double x = 16.0 * sin * sin * sin;
            double y = 13.0 * Math.cos(angle) - 5.0 * Math.cos(2.0 * angle)
                    - 2.0 * Math.cos(3.0 * angle) - Math.cos(4.0 * angle);
            Location point = center.clone().add(right.clone().multiply(x * 0.021))
                    .add(0, y * 0.021 + Math.sin(tick * 0.06) * 0.025, 0);
            dust(world, point, i % 3 == 0 ? ICE : BLUE, 0.72f);
        }
        if (crossed(tick, intervalTicks, 16L)) {
            world.spawnParticle(Particle.END_ROD, center, 1, 0.05, 0.06, 0.04, 0.001);
        }
    }

    private void renderSnowGlobe(World world, Location base, long tick, long intervalTicks) {
        Location center = base.clone().add(0, 0.58, 0);
        for (int ring = 0; ring < 2; ring++) {
            double y = ring == 0 ? -0.20 : 0.20;
            double radius = ring == 0 ? 0.42 : 0.34;
            for (int i = 0; i < 6; i++) {
                double angle = tick * 0.04 + i * Math.PI / 3.0 + ring * 0.30;
                Location point = center.clone().add(Math.cos(angle) * radius, y,
                        Math.sin(angle) * radius);
                dust(world, point, ring == 0 ? BLUE : ICE, 0.62f);
            }
        }
        if (crossed(tick, intervalTicks, 10L)) {
            world.spawnParticle(Particle.SNOWFLAKE, center, 3, 0.18, 0.24, 0.18, 0.004);
        }
    }

    private void renderCelestialWings(World world, Location base, Vector right, Vector back,
                                      long tick, long intervalTicks) {
        renderWings(world, base, right, back, tick, GOLD, 0.82, false);
        if (crossed(tick, intervalTicks, 12L)) {
            sparkle(world, base.clone().add(back.clone().multiply(0.55)).add(0, 1.25, 0), GOLD);
        }
    }

    private void renderVoidCrown(World world, Location base, Vector right, Vector back,
                                 long tick, long intervalTicks) {
        Location halo = base.clone().add(back.clone().multiply(0.24)).add(0, 1.94, 0);
        for (int i = 0; i < 9; i++) {
            double angle = tick * 0.045 + i * Math.PI * 2.0 / 9.0;
            Location point = halo.clone().add(right.clone().multiply(Math.cos(angle) * 0.34))
                    .add(0, Math.sin(angle * 2.0) * 0.055, 0)
                    .add(back.clone().multiply(Math.sin(angle) * 0.15));
            dust(world, point, blend(VIOLET, Color.fromRGB(95, 170, 255), i / 8.0), 0.70f);
            if (i == 0 || i == 5) world.spawnParticle(Particle.REVERSE_PORTAL, point, 0);
        }
        if (crossed(tick, intervalTicks, 16L)) {
            sparkle(world, halo, ICE);
        }
    }

    private void renderFrostPhoenix(World world, Location base, Vector right, Vector back,
                                    long tick, long intervalTicks) {
        renderWings(world, base, right, back, tick, Color.fromRGB(125, 215, 255), 0.86, true);
        for (int side : new int[]{-1, 1}) {
            Location tip = base.clone().add(back.clone().multiply(0.68))
                    .add(right.clone().multiply(side * 0.80))
                    .add(0, 0.82 + Math.sin(tick * 0.09 + side) * 0.06, 0);
            dust(world, tip, ICE, 0.82f);
        }
        if (crossed(tick, intervalTicks, 18L)) {
            world.spawnParticle(Particle.SNOWFLAKE,
                    base.clone().add(back.clone().multiply(0.45)).add(0, 1.1, 0),
                    4, 0.20, 0.22, 0.16, 0.004);
        }
    }

    private void renderPrismaticDragon(World world, Location base, Vector right, Vector back, long tick) {
        Color[] palette = {
                Color.fromRGB(75, 215, 255),
                Color.fromRGB(155, 125, 255),
                Color.fromRGB(255, 145, 210),
                Color.fromRGB(255, 220, 135)
        };
        for (int strand = 0; strand < 2; strand++) {
            for (int i = 0; i < 6; i++) {
                double t = i / 5.0;
                double angle = tick * 0.065 + t * Math.PI * 2.0 + strand * Math.PI;
                double radius = 0.34 + 0.06 * Math.sin(t * Math.PI);
                Location point = base.clone().add(back.clone().multiply(0.28 + Math.sin(angle) * radius * 0.42))
                        .add(right.clone().multiply(Math.cos(angle) * radius))
                        .add(0, 0.28 + t * 1.12, 0);
                dust(world, point, palette[(i + strand * 2) % palette.length], 0.72f);
                if (i == 0 || i == 5) world.spawnParticle(Particle.END_ROD, point, 0);
            }
        }
    }

    private void renderCelestialTempest(World world, Location base, Vector right, Vector back,
                                        long tick, long intervalTicks) {
        for (int ring = 0; ring < 2; ring++) {
            double radius = ring == 0 ? 0.43 : 0.62;
            double height = ring == 0 ? 0.48 : 0.88;
            for (int i = 0; i < 6; i++) {
                double angle = tick * (ring == 0 ? 0.045 : -0.052) + i * Math.PI / 3.0;
                Location point = base.clone().add(back.clone().multiply(0.25 + ring * 0.12
                                + Math.sin(angle) * radius * 0.32))
                        .add(right.clone().multiply(Math.cos(angle) * radius))
                        .add(0, height + Math.sin(angle) * 0.11, 0);
                dust(world, point, ring == 0 ? GOLD : BLUE, 0.68f);
                if (i == 0 && ring == 0) world.spawnParticle(Particle.END_ROD, point, 0);
            }
        }
        if (crossed(tick, intervalTicks, 16L)) {
            sparkle(world, base.clone().add(back.clone().multiply(0.52)).add(0, 1.42, 0), GOLD);
        }
    }

    private void renderEclipseDragon(World world, Location base, Vector right, Vector back,
                                     long tick, long intervalTicks) {
        // A crescent stays behind the shoulders; the camera-facing chest remains clear.
        Location center = base.clone().add(back.clone().multiply(0.52)).add(0, 1.16, 0);
        for (int i = 0; i < 10; i++) {
            double angle = Math.PI * 0.20 + i * Math.PI * 1.55 / 9.0;
            double animated = angle + tick * 0.018;
            Location point = center.clone().add(right.clone().multiply(Math.cos(animated) * 0.72))
                    .add(0, Math.sin(animated) * 0.48, 0)
                    .add(back.clone().multiply(0.08));
            dust(world, point, i % 3 == 0 ? Color.fromRGB(175, 130, 255)
                    : Color.fromRGB(90, 100, 220), 0.76f);
            if (i == 2 || i == 7) world.spawnParticle(Particle.REVERSE_PORTAL, point, 0);
        }
        if (crossed(tick, intervalTicks, 18L)) {
            sparkle(world, center, ICE);
        }
    }

    private void renderAuroraSeraph(World world, Location base, Vector right, Vector back,
                                    long tick, long intervalTicks) {
        renderWings(world, base, right, back, tick, AURORA, 0.92, false);
        Location halo = base.clone().add(back.clone().multiply(0.42)).add(0, 1.92, 0);
        for (int i = 0; i < 7; i++) {
            double angle = tick * 0.035 + i * Math.PI * 2.0 / 7.0;
            Location point = halo.clone().add(right.clone().multiply(Math.cos(angle) * 0.34))
                    .add(back.clone().multiply(Math.sin(angle) * 0.12));
            dust(world, point, i % 2 == 0 ? GOLD : ICE, 0.72f);
        }
        if (crossed(tick, intervalTicks, 14L)) {
            sparkle(world, halo, GOLD);
        }
    }

    private void renderAstralGuardian(World world, Location base, Vector right, Vector back,
                                      long tick, long intervalTicks) {
        // Two fine orbital paths frame the lower body instead of obscuring the torso.
        for (int ring = 0; ring < 2; ring++) {
            double radius = ring == 0 ? 0.48 : 0.66;
            double height = ring == 0 ? 0.34 : 0.78;
            for (int i = 0; i < 7; i++) {
                double angle = tick * (ring == 0 ? 0.048 : -0.042)
                        + i * Math.PI * 2.0 / 7.0 + ring * 0.4;
                Location point = base.clone().add(back.clone().multiply(0.22 + Math.sin(angle) * radius * 0.28))
                        .add(right.clone().multiply(Math.cos(angle) * radius))
                        .add(0, height + Math.sin(angle) * 0.12, 0);
                dust(world, point, ring == 0 ? BLUE : VIOLET, 0.68f);
                if (i == 1 || i == 5) world.spawnParticle(Particle.END_ROD, point, 0);
            }
        }
        if (crossed(tick, intervalTicks, 18L)) {
            Location star = base.clone().add(back.clone().multiply(0.60)).add(0, 1.48, 0);
            sparkle(world, star, GOLD);
        }
    }

    private void renderFrostLeviathan(World world, Location base, Vector right, Vector back,
                                      long tick, long intervalTicks) {
        // The ice serpent coils along the player's back with a compact head above one shoulder.
        for (int i = 0; i < 9; i++) {
            double t = i / 8.0;
            double angle = tick * 0.048 + t * Math.PI * 2.25;
            double radius = 0.28 + Math.sin(t * Math.PI) * 0.22;
            Location point = base.clone().add(back.clone().multiply(0.18 + t * 0.32 + Math.sin(angle) * 0.12))
                    .add(right.clone().multiply(Math.cos(angle) * radius))
                    .add(0, 0.22 + t * 1.34, 0);
            dust(world, point, i % 3 == 0 ? ICE : BLUE, 0.74f - (float) t * 0.10f);
            if (i == 2 || i == 6) world.spawnParticle(Particle.SNOWFLAKE, point, 0);
        }
        Location head = base.clone().add(back.clone().multiply(0.56))
                .add(right.clone().multiply(0.22)).add(0, 1.78, 0);
        dust(world, head, ICE, 0.90f);
        dust(world, head.clone().add(right.clone().multiply(0.12)).add(0, 0.12, 0), GOLD, 0.60f);
        if (crossed(tick, intervalTicks, 18L)) {
            world.spawnParticle(Particle.SNOWFLAKE, head, 2, 0.08, 0.08, 0.08, 0.002);
        }
    }

    private void renderWings(World world, Location base, Vector right, Vector back, long tick,
                             Color color, double scale, boolean icy) {
        for (int side : new int[]{-1, 1}) {
            // Short outer arches and two clear feather lines make a readable wing silhouette.
            for (int i = 0; i <= 5; i++) {
                double progress = i / 5.0;
                double spread = (0.18 + progress * 0.78) * scale;
                double height = (0.68 + Math.sin(progress * Math.PI) * 0.56) * scale;
                double wave = Math.sin(tick * 0.11 + progress * Math.PI) * 0.045;
                Location point = base.clone().add(back.clone().multiply(0.54))
                        .add(right.clone().multiply(side * spread))
                        .add(0, height + wave, 0);
                dust(world, point, color, 0.76f);
                if (i == 0 || i == 5) world.spawnParticle(icy ? Particle.SNOWFLAKE : Particle.END_ROD, point, 0);
            }

            for (int feather = 0; feather < 2; feather++) {
                double startSpread = (0.22 + feather * 0.20) * scale;
                double endSpread = (0.62 + feather * 0.16) * scale;
                double startHeight = (0.98 - feather * 0.10) * scale;
                double endHeight = (0.48 + feather * 0.08) * scale;
                for (int step = 0; step <= 2; step++) {
                    double t = step / 2.0;
                    Location point = base.clone().add(back.clone().multiply(0.62))
                            .add(right.clone().multiply(side * (startSpread + (endSpread - startSpread) * t)))
                            .add(0, startHeight + (endHeight - startHeight) * t, 0);
                    dust(world, point, feather == 0 ? color : blend(color, ICE, 0.45), 0.62f);
                }
            }
        }
    }

    private void sparkle(World world, Location point, Color color) {
        dust(world, point, color, 0.88f);
        world.spawnParticle(Particle.END_ROD, point, 0);
    }

    private void dust(World world, Location point, Color color, float size) {
        world.spawnParticle(Particle.DUST, point.getX(), point.getY(), point.getZ(),
                0, 0, 0, 0, 0, new Particle.DustOptions(color, size));
    }

    private Color blend(Color first, Color second, double amount) {
        double t = Math.max(0.0, Math.min(1.0, amount));
        int red = (int) Math.round(first.getRed() + (second.getRed() - first.getRed()) * t);
        int green = (int) Math.round(first.getGreen() + (second.getGreen() - first.getGreen()) * t);
        int blue = (int) Math.round(first.getBlue() + (second.getBlue() - first.getBlue()) * t);
        return Color.fromRGB(red, green, blue);
    }

    private boolean crossed(long tick, long intervalTicks, long boundary) {
        long interval = Math.max(1L, intervalTicks);
        long previous = tick - interval;
        return previous / boundary < tick / boundary;
    }
}
