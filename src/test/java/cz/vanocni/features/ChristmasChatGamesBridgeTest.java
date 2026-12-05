package cz.vanocni.features;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ChristmasChatGamesBridgeTest {
    @Test
    void acceptsOriginalChristmasAnswerAliases() {
        assertTrue(ChristmasChatGamesBridge.isAcceptedAnswer("zlaté prase", "zlaté prasátko"));
        assertTrue(ChristmasChatGamesBridge.isAcceptedAnswer("hej mistře", "česká mše vánoční"));
        assertTrue(ChristmasChatGamesBridge.isAcceptedAnswer("třebechovice", "třebechovice pod orebem"));
        assertTrue(ChristmasChatGamesBridge.isAcceptedAnswer("26 prosince", "26. prosince"));
    }

    @Test
    void normalizesAccentsPunctuationAndMiniMessageFormatting() {
        assertEquals("svata barbora",
                ChristmasChatGamesBridge.normalizeAnswer("<yellow>SVATÁ, BARBORA!</yellow>"));
        assertEquals("christus mansionem benedicat",
                ChristmasChatGamesBridge.normalizeAnswer("Christus-Mansionem-Benedicat"));
    }

    @Test
    void rejectsUnrelatedAnswers() {
        assertFalse(ChristmasChatGamesBridge.isAcceptedAnswer("vánočka", "zlaté prasátko"));
        assertFalse(ChristmasChatGamesBridge.isAcceptedAnswer("", "advent"));
    }

    @Test
    void createsOnlySafeExcellentCratesCommands() {
        assertEquals("crate key give admiral147 diamond_key 1",
                ChristmasChatGamesBridge.diamondKeyGiveCommand("admiral147", "diamond_key", 1));
        assertThrows(IllegalArgumentException.class,
                () -> ChristmasChatGamesBridge.diamondKeyGiveCommand("not a player", "diamond_key", 1));
        assertThrows(IllegalArgumentException.class,
                () -> ChristmasChatGamesBridge.diamondKeyGiveCommand("player", "diamond key", 1));
    }
}
