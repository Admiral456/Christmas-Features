package cz.vanocni.features;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RewardCommandsColorTest {
    @Test
    void convertsBirdflopHexFormatToMinecraftLegacyHex() {
        assertEquals("§x§F§2§1§4§2§BVánoce §8•",
                RewardCommands.color("&#F2142BVánoce &8•"));
    }

    @Test
    void convertsMiniMessageHexFormatToMinecraftLegacyHex() {
        assertEquals("§x§F§2§1§4§2§BVánoce §8•",
                RewardCommands.color("<#F2142B>Vánoce &8•"));
    }

    @Test
    void convertsChristmasRgbGradientWithoutLosingCzechCharacters() {
        assertEquals("§x§F§2§1§4§2§BV§x§E§7§A§6§3§Dá§x§B§3§9§F§4§2n"
                        + "§x§2§B§9§6§5§0o§x§D§7§A§1§3§Bc§x§F§2§1§4§2§Be",
                RewardCommands.color("&#F2142BV&#E7A63Dá&#B39F42n&#2B9650o&#D7A13Bc&#F2142Be"));
    }
}
