package cz.vanocni.features;

import org.junit.jupiter.api.Test;

import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TrailRendererTest {
    @Test
    void everyMenuTrailHasAnImplementation() {
        var menuIds = new HashSet<>(CosmeticsManager.registeredTrailIds());
        var rendererIds = TrailRenderer.supportedTrailIds();

        assertEquals(17, menuIds.size(), "The cosmetics menu should expose seven standard and ten VIP Christmas trails.");
        assertEquals(menuIds, rendererIds, "Every menu entry must map to exactly one renderer case.");
    }

    @Test
    void vipCatalogContainsTenDistinctChristmasEffects() {
        var vipIds = java.util.List.of(
                "celestial_wings",
                "void_crown",
                "frost_phoenix",
                "prismatic_dragon",
                "celestial_tempest",
                "eclipse_dragon",
                "aurora_seraph",
                "astral_guardian",
                "frost_leviathan",
                "snowfall_cloak"
        );
        assertEquals(10, new HashSet<>(vipIds).size());
        assertEquals(new HashSet<>(CosmeticsManager.vipTrailIds()), new HashSet<>(vipIds));
        assertTrue(TrailRenderer.supportedTrailIds().containsAll(vipIds));
    }
}
