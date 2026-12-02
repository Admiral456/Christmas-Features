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
 * Server-side renderer for seasonal Christmas cosmetic trails.
 *
 * Every effect uses a Christmas palette (holly green, festive red, warm gold
 * and snow white). Larger effects are placed behind the player so the camera
 * and the character's front remain readable.
 */
final class TrailRenderer {
    private static final Color SNOW = Color.fromRGB(245, 250, 255);
    private static final Color ICE = Color.fromRGB(195, 235, 250);
    private static final Color RED = Color.fromRGB(220, 42, 55);
    private static final Color GREEN = Color.fromRGB(42, 145, 75);
    private static final Color DARK_GREEN = Color.fromRGB(24, 92, 48);
    private static final Color GOLD = Color.fromRGB(255, 205, 95);
    private static final Color WARM_GOLD = Color.fromRGB(255, 235, 165);

    private static final Set<String> SUPPORTED_TRAIL_IDS = Set.of(
            "snow_orbit", "aurora_ribbon", "stardust", "comet_wake",
            "winter_fox", "crystal_heart", "snow_globe",
            "celestial_wings", "holly_wreath", "frost_phoenix", "prismatic_dragon",
            "celestial_tempest", "eclipse_dragon", "aurora_seraph",
            "astral_guardian", "frost_leviathan", "snowfall_cloak"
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
            case "snow_orbit" -> renderSnowOrbit(world, base, back, animationTick, moving);
            case "aurora_ribbon" -> renderAuroraRibbon(world, base, right, back, animationTick);
            case "stardust" -> renderStardust(world, base, back, animationTick, intervalTicks, moving);
            case "comet_wake" -> renderCometWake(world, base, back, animationTick, intervalTicks, moving);
            case "winter_fox" -> renderWinterFox(world, base, right, back, animationTick);
            case "crystal_heart" -> renderChristmasBow(world, base, right, back, animationTick, intervalTicks);
            case "snow_globe" -> renderSnowGlobe(world, base, animationTick, intervalTicks);

            case "celestial_wings" -> renderChristmasWings(world, base, right, back, animationTick, intervalTicks);
            case "holly_wreath" -> renderChristmasWreath(world, base, right, back, animationTick, intervalTicks);
            case "frost_phoenix" -> renderChristmasTree(world, base, right, back, animationTick, intervalTicks);
            case "prismatic_dragon" -> renderCandyRibbon(world, base, right, back, animationTick);
            case "celestial_tempest" -> renderBellOrbit(world, base, right, back, animationTick, intervalTicks);
            case "eclipse_dragon" -> renderBethlehemStar(world, base, right, back, animationTick, intervalTicks);
            case "aurora_seraph" -> renderSeraphWings(world, base, right, back, animationTick, intervalTicks);
            case "astral_guardian" -> renderChristmasLights(world, base, right, back, animationTick, intervalTicks);
            case "frost_leviathan" -> renderGarlandSerpent(world, base, right, back, animationTick, intervalTicks);
            case "snowfall_cloak" -> renderSnowfallCloak(world, base, right, back, animationTick, intervalTicks);
            default -> { }
        }
    }

    /** White snow with tiny red, green and gold ornaments orbiting the waist. */
    private void renderSnowOrbit(World world, Location base, Vector back, long tick, boolean moving) {
        for (int i = 0; i < 6; i++) {
            double angle = tick * 0.075 + i * Math.PI / 3.0;
            Location point = base.clone().add(Math.cos(angle) * 0.40,
                    0.42 + Math.sin(angle * 1.35) * 0.17,
                    Math.sin(angle) * 0.40);
            dust(world, point, i % 3 == 0 ? GOLD : (i % 2 == 0 ? RED : GREEN), 0.66f);
            if (i % 2 == 0) world.spawnParticle(Particle.SNOWFLAKE, point, 0);
        }
        if (moving && crossed(tick, 4L, 12L)) {
            Location wake = base.clone().add(back.clone().multiply(0.40)).add(0, 0.18, 0);
            world.spawnParticle(Particle.SNOWFLAKE, wake, 2, 0.13, 0.04, 0.13, 0.006);
        }
    }

    /** A pair of candy-cane ribbons flowing behind the shoulders. */
    private void renderAuroraRibbon(World world, Location base, Vector right, Vector back, long tick) {
        for (int side : new int[]{-1, 1}) {
            for (int i = 0; i < 6; i++) {
                double t = i / 5.0;
                double wave = Math.sin(t * Math.PI * 1.8 + tick * 0.065) * 0.10;
                Location point = base.clone().add(back.clone().multiply(0.28 + t * 0.52))
                        .add(right.clone().multiply(side * (0.25 + wave)))
                        .add(0, 0.28 + t * 1.02, 0);
                Color color = i % 3 == 0 ? GOLD : (i % 2 == 0 ? RED : GREEN);
                dust(world, point, color, 0.70f - (float) t * 0.08f);
                if (i == 2 || i == 5) world.spawnParticle(Particle.SNOWFLAKE, point, 0);
            }
        }
    }

    /** Golden bell dust and a few falling snowflakes, only when moving. */
    private void renderStardust(World world, Location base, Vector back, long tick,
                                long intervalTicks, boolean moving) {
        if (!moving && !crossed(tick, intervalTicks, 12L)) return;
        for (int i = 0; i < 4; i++) {
            double t = i / 3.0;
            Location point = base.clone().add(back.clone().multiply(0.34 + t * 0.78))
                    .add(0, 0.22 + Math.sin(tick * 0.075 + i * 0.7) * 0.08, 0);
            dust(world, point, i % 2 == 0 ? GOLD : WARM_GOLD, 0.70f - (float) t * 0.16f);
            if (i == 0 || i == 3) world.spawnParticle(Particle.SNOWFLAKE, point, 0);
        }
        if (crossed(tick, intervalTicks, 18L)) {
            sparkle(world, base.clone().add(back.clone().multiply(0.52)).add(0, 0.56, 0), RED);
        }
    }

    /** Santa's sleigh-like tail: a short red/green/gold stream behind the player. */
    private void renderCometWake(World world, Location base, Vector back, long tick,
                                 long intervalTicks, boolean moving) {
        if (!moving && !crossed(tick, intervalTicks, 8L)) return;
        Location tail = base.clone().add(back.clone().multiply(0.42)).add(0, 0.42, 0);
        Color[] colors = {RED, SNOW, GREEN, GOLD, SNOW};
        for (int i = 0; i < colors.length; i++) {
            double t = i / 4.0;
            Location point = tail.clone().add(back.clone().multiply(t * 0.88))
                    .add(0, Math.sin(tick * 0.075 + i * 0.65) * 0.07, 0);
            dust(world, point, colors[i], 0.76f - (float) t * 0.20f);
            if (i == 0 || i == 2 || i == 4) world.spawnParticle(Particle.SNOWFLAKE, point, 0);
        }
        if (crossed(tick, intervalTicks, 12L)) sparkle(world, tail, GOLD);
    }

    /** Rudolph-inspired trail: red nose and paired golden hoofprint sparks. */
    private void renderWinterFox(World world, Location base, Vector right, Vector back, long tick) {
        for (int i = 0; i < 7; i++) {
            double t = i / 6.0;
            double sway = Math.sin(tick * 0.08 + t * 2.2) * (0.06 + t * 0.08);
            Location point = base.clone().add(back.clone().multiply(0.20 + t * 0.78))
                    .add(right.clone().multiply(sway))
                    .add(0, 0.18 + t * 0.28 + Math.sin(tick * 0.09 + t) * 0.06, 0);
            dust(world, point, i % 3 == 0 ? GOLD : SNOW, 0.70f - (float) t * 0.12f);
            if (i % 2 == 0) world.spawnParticle(Particle.SNOWFLAKE, point, 0);
        }
        Location nose = base.clone().add(back.clone().multiply(0.28)).add(0, 1.66, 0);
        dust(world, nose, RED, 0.88f);
        if (crossed(tick, 12L, 12L)) sparkle(world, nose, GOLD);
    }

    /** A small red-and-gold gift bow placed on the upper back. */
    private void renderChristmasBow(World world, Location base, Vector right, Vector back,
                                    long tick, long intervalTicks) {
        Location center = base.clone().add(back.clone().multiply(0.50)).add(0, 1.18, 0);
        for (int side : new int[]{-1, 1}) {
            for (int i = 0; i < 8; i++) {
                double angle = tick * 0.035 + i * Math.PI * 2.0 / 8.0;
                Location point = center.clone()
                        .add(right.clone().multiply(side * (0.22 + Math.cos(angle) * 0.15)))
                        .add(0, Math.sin(angle) * 0.16, 0);
                dust(world, point, i % 3 == 0 ? GOLD : RED, 0.70f);
            }
        }
        dust(world, center, GOLD, 0.86f);
        if (crossed(tick, intervalTicks, 16L)) {
            world.spawnParticle(Particle.SNOWFLAKE, center.clone().add(0, 0.22, 0), 2, 0.06, 0.05, 0.05, 0.002);
        }
    }

    /** A gentle winter globe with red and green baubles around its edge. */
    private void renderSnowGlobe(World world, Location base, long tick, long intervalTicks) {
        Location center = base.clone().add(0, 0.62, 0);
        for (int ring = 0; ring < 2; ring++) {
            double y = ring == 0 ? -0.18 : 0.16;
            double radius = ring == 0 ? 0.40 : 0.32;
            for (int i = 0; i < 6; i++) {
                double angle = tick * (ring == 0 ? 0.038 : -0.044) + i * Math.PI / 3.0;
                Location point = center.clone().add(Math.cos(angle) * radius, y, Math.sin(angle) * radius);
                dust(world, point, ring == 0 ? SNOW : (i % 2 == 0 ? RED : GREEN), 0.62f);
                if (i == 0 || i == 3) world.spawnParticle(Particle.SNOWFLAKE, point, 0);
            }
        }
        if (crossed(tick, intervalTicks, 12L)) {
            world.spawnParticle(Particle.SNOWFLAKE, center, 2, 0.16, 0.18, 0.16, 0.003);
        }
    }

    /** Golden/red/green wings with subtle snow at the outer tips. */
    private void renderChristmasWings(World world, Location base, Vector right, Vector back,
                                      long tick, long intervalTicks) {
        renderWings(world, base, right, back, tick, GOLD, 0.78, false);
        Location leftFeather = base.clone().add(back.clone().multiply(0.66))
                .add(right.clone().multiply(-0.66)).add(0, 0.92, 0);
        Location rightFeather = base.clone().add(back.clone().multiply(0.66))
                .add(right.clone().multiply(0.66)).add(0, 0.92, 0);
        dust(world, leftFeather, RED, 0.72f);
        dust(world, rightFeather, GREEN, 0.72f);
        if (crossed(tick, intervalTicks, 12L)) {
            sparkle(world, base.clone().add(back.clone().multiply(0.56)).add(0, 1.20, 0), RED);
        }
    }

    /** A holly wreath: green leaves with red berries and a small gold bow. */
    private void renderChristmasWreath(World world, Location base, Vector right, Vector back,
                                       long tick, long intervalTicks) {
        Location center = base.clone().add(back.clone().multiply(0.30)).add(0, 1.91, 0);
        for (int i = 0; i < 12; i++) {
            double angle = tick * 0.026 + i * Math.PI * 2.0 / 12.0;
            Location leaf = center.clone().add(right.clone().multiply(Math.cos(angle) * 0.36))
                    .add(back.clone().multiply(Math.sin(angle) * 0.12))
                    .add(0, Math.sin(angle * 2.0) * 0.035, 0);
            dust(world, leaf, i % 2 == 0 ? GREEN : DARK_GREEN, 0.70f);
            if (i % 3 == 0) {
                dust(world, leaf.clone().add(0, 0.03, 0), RED, 0.58f);
            }
        }
        if (crossed(tick, intervalTicks, 16L)) sparkle(world, center, GOLD);
    }

    /** A compact Christmas tree silhouette that floats just behind the player's back. */
    private void renderChristmasTree(World world, Location base, Vector right, Vector back,
                                     long tick, long intervalTicks) {
        Location center = base.clone().add(back.clone().multiply(0.58));
        for (int tier = 0; tier < 4; tier++) {
            int points = 2 * (tier + 2) + 1;
            double width = 0.12 + tier * 0.15;
            double y = 0.38 + tier * 0.34;
            for (int i = 0; i < points; i++) {
                double t = points == 1 ? 0 : (double) i / (points - 1);
                Location leaf = center.clone().add(right.clone().multiply((t - 0.5) * width * 2.0))
                        .add(0, y + Math.sin(tick * 0.06 + i * 0.4) * 0.018, 0);
                dust(world, leaf, i % 2 == 0 ? GREEN : DARK_GREEN, 0.72f);
                if (i % 3 == 0) {
                    Color bauble = (tier + i) % 3 == 0 ? RED : ((tier + i) % 3 == 1 ? GOLD : SNOW);
                    dust(world, leaf.clone().add(back.clone().multiply(0.025)), bauble, 0.60f);
                }
            }
        }
        Location star = center.clone().add(back.clone().multiply(0.04)).add(0, 1.63, 0);
        dust(world, star, GOLD, 0.92f);
        if (crossed(tick, intervalTicks, 16L)) world.spawnParticle(Particle.END_ROD, star, 0);
    }

    /** Two intertwined red and green ribbons, like wrapped Christmas gift ribbon. */
    private void renderCandyRibbon(World world, Location base, Vector right, Vector back, long tick) {
        Color[] colors = {RED, GREEN, GOLD, SNOW};
        for (int strand = 0; strand < 2; strand++) {
            for (int i = 0; i < 7; i++) {
                double t = i / 6.0;
                double angle = tick * 0.052 + t * Math.PI * 2.0 + strand * Math.PI;
                double radius = 0.32 + 0.04 * Math.sin(t * Math.PI);
                Location point = base.clone().add(back.clone().multiply(0.30 + Math.sin(angle) * radius * 0.38))
                        .add(right.clone().multiply(Math.cos(angle) * radius))
                        .add(0, 0.26 + t * 1.08, 0);
                dust(world, point, colors[(i + strand) % colors.length], 0.70f);
                if (i == 0 || i == 6) world.spawnParticle(Particle.SNOWFLAKE, point, 0);
            }
        }
    }

    /** Two slim holly-coloured orbits with occasional golden bells. */
    private void renderBellOrbit(World world, Location base, Vector right, Vector back,
                                 long tick, long intervalTicks) {
        for (int ring = 0; ring < 2; ring++) {
            double radius = ring == 0 ? 0.40 : 0.59;
            double height = ring == 0 ? 0.38 : 0.82;
            for (int i = 0; i < 6; i++) {
                double angle = tick * (ring == 0 ? 0.042 : -0.046) + i * Math.PI / 3.0;
                Location point = base.clone().add(back.clone().multiply(0.24 + Math.sin(angle) * radius * 0.25))
                        .add(right.clone().multiply(Math.cos(angle) * radius))
                        .add(0, height + Math.sin(angle) * 0.10, 0);
                dust(world, point, ring == 0 ? GOLD : (i % 2 == 0 ? RED : GREEN), 0.66f);
                if (i == 0) world.spawnParticle(Particle.SNOWFLAKE, point, 0);
            }
        }
        if (crossed(tick, intervalTicks, 16L)) {
            sparkle(world, base.clone().add(back.clone().multiply(0.54)).add(0, 1.35, 0), GOLD);
        }
    }

    /** A warm golden star above a quiet drift of snow, behind the shoulders. */
    private void renderBethlehemStar(World world, Location base, Vector right, Vector back,
                                     long tick, long intervalTicks) {
        Location center = base.clone().add(back.clone().multiply(0.58)).add(0, 1.35, 0);
        for (int i = 0; i < 10; i++) {
            double angle = i * Math.PI * 2.0 / 10.0 + tick * 0.012;
            double radius = i % 2 == 0 ? 0.42 : 0.18;
            Location point = center.clone().add(right.clone().multiply(Math.cos(angle) * radius))
                    .add(0, Math.sin(angle) * radius, 0);
            dust(world, point, i % 2 == 0 ? GOLD : WARM_GOLD, 0.72f);
        }
        if (crossed(tick, intervalTicks, 12L)) {
            world.spawnParticle(Particle.SNOWFLAKE, center, 4, 0.22, 0.22, 0.08, 0.003);
        }
    }

    /** Teal is intentionally avoided: these are now red, green and gold holiday wings. */
    private void renderSeraphWings(World world, Location base, Vector right, Vector back,
                                   long tick, long intervalTicks) {
        renderWings(world, base, right, back, tick, GREEN, 0.86, false);
        Location halo = base.clone().add(back.clone().multiply(0.43)).add(0, 1.91, 0);
        for (int i = 0; i < 7; i++) {
            double angle = tick * 0.028 + i * Math.PI * 2.0 / 7.0;
            Location point = halo.clone().add(right.clone().multiply(Math.cos(angle) * 0.32))
                    .add(back.clone().multiply(Math.sin(angle) * 0.10));
            dust(world, point, i % 2 == 0 ? GOLD : RED, 0.66f);
        }
        if (crossed(tick, intervalTicks, 14L)) sparkle(world, halo, SNOW);
    }

    /** A delicate Christmas light chain spiralling around the lower body. */
    private void renderChristmasLights(World world, Location base, Vector right, Vector back,
                                        long tick, long intervalTicks) {
        Color[] bulbs = {RED, GOLD, GREEN, SNOW};
        for (int i = 0; i < 14; i++) {
            double t = i / 13.0;
            double angle = tick * 0.055 + t * Math.PI * 2.6;
            double radius = 0.34 + 0.08 * Math.sin(t * Math.PI);
            Location point = base.clone().add(back.clone().multiply(0.20 + t * 0.22
                            + Math.sin(angle) * radius * 0.24))
                    .add(right.clone().multiply(Math.cos(angle) * radius))
                    .add(0, 0.22 + t * 1.22, 0);
            dust(world, point, bulbs[i % bulbs.length], 0.66f);
        }
        if (crossed(tick, intervalTicks, 18L)) {
            sparkle(world, base.clone().add(back.clone().multiply(0.54)).add(0, 1.38, 0), GOLD);
        }
    }

    /** A green garland serpent with red berries and golden bell accents. */
    private void renderGarlandSerpent(World world, Location base, Vector right, Vector back,
                                      long tick, long intervalTicks) {
        for (int i = 0; i < 10; i++) {
            double t = i / 9.0;
            double angle = tick * 0.042 + t * Math.PI * 2.15;
            double radius = 0.24 + Math.sin(t * Math.PI) * 0.18;
            Location point = base.clone().add(back.clone().multiply(0.20 + t * 0.34 + Math.sin(angle) * 0.10))
                    .add(right.clone().multiply(Math.cos(angle) * radius))
                    .add(0, 0.22 + t * 1.26, 0);
            dust(world, point, i % 2 == 0 ? GREEN : DARK_GREEN, 0.70f);
            if (i % 3 == 0) dust(world, point, i % 2 == 0 ? RED : GOLD, 0.64f);
            if (i == 2 || i == 7) world.spawnParticle(Particle.SNOWFLAKE, point, 0);
        }
        if (crossed(tick, intervalTicks, 18L)) {
            Location tip = base.clone().add(back.clone().multiply(0.58)).add(0, 1.74, 0);
            sparkle(world, tip, GOLD);
        }
    }

    /**
     * A snowflake cape: five staggered rows of snow fall in a broad, tapered
     * sheet behind the shoulders. The front/camera side is deliberately empty.
     * Each row is emitted in a consistent left-to-right sequence so the falling
     * snow reads as a cloth-like mantle instead of an uncontrolled particle cloud.
     */
    private void renderSnowfallCloak(World world, Location base, Vector right, Vector back,
                                     long tick, long intervalTicks) {
        final int rows = 5;
        final int columns = 5;
        long phase = tick / Math.max(1L, intervalTicks);
        for (int row = 0; row < rows; row++) {
            double progress = row / (double) (rows - 1);
            double width = 0.34 + progress * 0.36;
            double height = 1.66 - progress * 1.25;
            double depth = 0.48 + progress * 0.10;
            int firstColumn = (int) Math.floorMod(phase + row, columns);
            for (int step = 0; step < columns; step++) {
                int column = (firstColumn + step) % columns;
                double horizontal = (column / (double) (columns - 1) - 0.5) * 2.0 * width;
                double stagger = Math.floorMod(phase + row * 2L + column, 3L) * 0.014;
                Location flake = base.clone().add(back.clone().multiply(depth))
                        .add(right.clone().multiply(horizontal))
                        .add(0, height - stagger, 0);
                world.spawnParticle(Particle.SNOWFLAKE, flake, 1,
                        0.012, 0.018, 0.012, 0.012);
            }
        }

        // Two small shoulder clasps make the snowy mantle visibly festive.
        Location left = base.clone().add(back.clone().multiply(0.52))
                .add(right.clone().multiply(-0.39)).add(0, 1.60, 0);
        Location rightShoulder = base.clone().add(back.clone().multiply(0.52))
                .add(right.clone().multiply(0.39)).add(0, 1.60, 0);
        dust(world, left, RED, 0.72f);
        dust(world, rightShoulder, GREEN, 0.72f);
        if (crossed(tick, intervalTicks, 16L)) {
            sparkle(world, base.clone().add(back.clone().multiply(0.64)).add(0, 1.76, 0), GOLD);
        }
    }

    private void renderWings(World world, Location base, Vector right, Vector back, long tick,
                             Color color, double scale, boolean icy) {
        for (int side : new int[]{-1, 1}) {
            // Short outer arches and two clear feather lines keep wings behind the shoulders.
            for (int i = 0; i <= 5; i++) {
                double progress = i / 5.0;
                double spread = (0.18 + progress * 0.72) * scale;
                double height = (0.66 + Math.sin(progress * Math.PI) * 0.50) * scale;
                double wave = Math.sin(tick * 0.09 + progress * Math.PI) * 0.035;
                Location point = base.clone().add(back.clone().multiply(0.55))
                        .add(right.clone().multiply(side * spread))
                        .add(0, height + wave, 0);
                dust(world, point, color, 0.72f);
                if (i == 0 || i == 5) world.spawnParticle(icy ? Particle.SNOWFLAKE : Particle.END_ROD, point, 0);
            }
            for (int feather = 0; feather < 2; feather++) {
                double startSpread = (0.22 + feather * 0.18) * scale;
                double endSpread = (0.58 + feather * 0.14) * scale;
                double startHeight = (0.94 - feather * 0.10) * scale;
                double endHeight = (0.48 + feather * 0.08) * scale;
                for (int step = 0; step <= 2; step++) {
                    double t = step / 2.0;
                    Location point = base.clone().add(back.clone().multiply(0.62))
                            .add(right.clone().multiply(side * (startSpread + (endSpread - startSpread) * t)))
                            .add(0, startHeight + (endHeight - startHeight) * t, 0);
                    dust(world, point, feather == 0 ? color : blend(color, SNOW, 0.35), 0.60f);
                }
            }
        }
    }

    private void sparkle(World world, Location point, Color color) {
        dust(world, point, color, 0.84f);
        world.spawnParticle(Particle.SNOWFLAKE, point, 0);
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
