package cz.vanocni.features;

import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldGiftManagerIntegrationTest {
    @Test
    void findsTheGiftCreationRoutineFromTheChristmasGiftCommandExecutor() {
        var method = WorldGiftManager.findGiftGrantMethod(FakeChristmasGiftCommand.class);
        assertTrue(method.isPresent());
        assertTrue(method.get().getName().equals("giveGift"));
    }

    static final class FakeChristmasGiftCommand {
        @SuppressWarnings("unused")
        private void giveGift(Player player, int amount) {
            // Signature contract only. The real routine is invoked reflectively
            // from the installed ChristmasGift plugin at server runtime.
        }
    }
}
