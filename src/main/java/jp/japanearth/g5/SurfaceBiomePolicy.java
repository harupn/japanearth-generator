package jp.japanearth.g5;

import java.util.Map;
import java.util.Set;

/** A surface-only geographic correction, never a reimplementation of Multi-noise. */
final class SurfaceBiomePolicy {
    static final String RECIPE = "biome2-vanilla-surface-quart-land-sea-v1";
    enum Reason { UNCHANGED, CORRECTED_LAND, CORRECTED_SEA, NON_SURFACE_QUART,
                  CAVE_PRESERVED, CAVE_EXPOSED, MIXED_GEOGRAPHY, INLAND_UNCLASSIFIED, VERIFIED_RIVER }
    record Decision(String key, Reason reason) {}
    private static final Map<String, String> OCEAN_TO_LAND = Map.ofEntries(
        Map.entry("minecraft:ocean", "minecraft:plains"),
        Map.entry("minecraft:deep_ocean", "minecraft:plains"),
        Map.entry("minecraft:frozen_ocean", "minecraft:snowy_plains"),
        Map.entry("minecraft:deep_frozen_ocean", "minecraft:snowy_plains"),
        Map.entry("minecraft:cold_ocean", "minecraft:taiga"),
        Map.entry("minecraft:deep_cold_ocean", "minecraft:taiga"),
        Map.entry("minecraft:lukewarm_ocean", "minecraft:forest"),
        Map.entry("minecraft:deep_lukewarm_ocean", "minecraft:forest"),
        Map.entry("minecraft:warm_ocean", "minecraft:savanna"));
    private static final Set<String> CAVES = Set.of("minecraft:lush_caves", "minecraft:dripstone_caves", "minecraft:deep_dark");
    private static final Set<String> FROZEN = Set.of("minecraft:snowy_plains", "minecraft:snowy_taiga",
        "minecraft:snowy_slopes", "minecraft:frozen_peaks", "minecraft:jagged_peaks",
        "minecraft:ice_spikes", "minecraft:grove", "minecraft:frozen_river", "minecraft:snowy_beach");

    static Decision choose(String vanilla, int y, int domain, int surfaceQuart, boolean mixed) {
        if (CAVES.contains(vanilla)) return new Decision(vanilla, Reason.CAVE_PRESERVED);
        if (mixed) return new Decision(vanilla, Reason.MIXED_GEOGRAPHY);
        if (Math.floorDiv(y, 4) != surfaceQuart) return new Decision(vanilla, Reason.NON_SURFACE_QUART);
        if (domain == 3) return new Decision(vanilla, Reason.INLAND_UNCLASSIFIED);
        if (domain == 1) {
            String land = OCEAN_TO_LAND.get(vanilla);
            return land == null ? drySlope(vanilla, domain, true) : new Decision(land, Reason.CORRECTED_LAND);
        } else if (!OCEAN_TO_LAND.containsKey(vanilla)) {
            return new Decision(FROZEN.contains(vanilla) ? "minecraft:frozen_ocean" : "minecraft:ocean", Reason.CORRECTED_SEA);
        }
        return new Decision(vanilla, Reason.UNCHANGED);
    }

    static Decision drySlope(String vanilla, int domain, boolean touchesSurface) {
        if (domain == 1 && touchesSurface) {
            if (vanilla.equals("minecraft:river")) return new Decision("minecraft:plains", Reason.CORRECTED_LAND);
            if (vanilla.equals("minecraft:frozen_river")) return new Decision("minecraft:snowy_plains", Reason.CORRECTED_LAND);
        }
        return new Decision(vanilla, Reason.UNCHANGED);
    }

    static Decision exposedCave(String vanilla, int queryQuart, int lowestFloorQuart, int domain) {
        // Keep cave biome decoration out of the two quarts directly under
        // the finished ground as well as the exposed surface and air.
        if (!CAVES.contains(vanilla) || queryQuart < lowestFloorQuart - 2) {
            return new Decision(vanilla, Reason.UNCHANGED);
        }
        if (domain == 2) return new Decision("minecraft:ocean", Reason.CAVE_EXPOSED);
        String land = vanilla.equals("minecraft:lush_caves") ? "minecraft:forest" : "minecraft:plains";
        return new Decision(land, Reason.CAVE_EXPOSED);
    }

    static Decision riverAtSurface(String vanilla, boolean confirmedRiverSurface, boolean openSeaOnly) {
        if (confirmedRiverSurface) return new Decision("minecraft:river", Reason.VERIFIED_RIVER);
        if (openSeaOnly && isRiver(vanilla)) {
            String ocean = vanilla.equals("minecraft:frozen_river") ? "minecraft:frozen_ocean" : "minecraft:ocean";
            return new Decision(ocean, Reason.CORRECTED_SEA);
        }
        return drySlope(vanilla, 1, true);
    }

    private static boolean isRiver(String key) {
        return key.equals("minecraft:river") || key.equals("minecraft:frozen_river");
    }
    private SurfaceBiomePolicy() {}
}
