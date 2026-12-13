package jp.japanearth.g5;

import java.util.Objects;
import java.util.function.Predicate;

/** Reuses R3 SurvivalNoiseColumns inspect/adapt policy; wet height is per saved column. */
final class NoiseColumns {
    static final String RECIPE = "vanilla-noise-saved-cut-fill-v1";
    static final String SURFACE_RECIPE = "vanilla-noise-native-surface-saved-v1";
    private NoiseColumns() {}
    interface Column<T> { T get(int y); void set(int y, T value); }
    record Plan(int minY, int maxY, int floor, int waterExclusive, int rawSolidTop,
                int rawContentTop, int soilCells, boolean sealFloor) {}
    record SurfacePlan(int floor, int soilCells) {}

    static <T> Plan inspect(int minY, int maxY, int floor, int waterExclusive, Column<T> column,
                           Predicate<T> solid, Predicate<T> air, Predicate<T> motherRock) {
        require(minY == -64 && maxY > minY + 8 && maxY <= 512
                && floor >= minY + 4 && floor < maxY - 1, "G5_NOISE_VERTICAL_CONTRACT");
        require(waterExclusive == Short.MIN_VALUE || (waterExclusive > floor && waterExclusive <= maxY),
                "G5_NOISE_WATER_CONTRACT");
        int rawSolid = minY - 1, rawContent = minY - 1;
        for (int y = maxY - 1; y >= minY; --y) {
            T value = Objects.requireNonNull(column.get(y), "native noise block");
            if (rawContent < minY && !air.test(value)) rawContent = y;
            if (solid.test(value)) { rawSolid = y; break; }
        }
        require(rawSolid >= minY + 3, "G5_NOISE_MISSING_FOUNDATION");
        int soil = 0;
        for (int y = floor; y >= floor - 2; --y) {
            if (y <= rawSolid && !motherRock.test(Objects.requireNonNull(column.get(y), "native soil"))) break;
            ++soil;
        }
        boolean sealFloor = floor <= rawSolid && !solid.test(Objects.requireNonNull(column.get(floor), "native floor"));
        return new Plan(minY, maxY, floor, waterExclusive, rawSolid, Math.max(rawContent, rawSolid), soil, sealFloor);
    }

    static <T> void apply(Plan p, Column<T> column, T air, T water, T stone, T deepslate, T top, T subsoil) {
        applyTerrain(p,column,air,water,stone,deepslate);
        for (int i = 0; i < p.soilCells; ++i) column.set(p.floor - i, i == 0 ? top : subsoil);
    }

    static <T> void applyTerrain(Plan p, Column<T> column, T air, T water, T stone, T deepslate) {
        int wetTop = p.waterExclusive == Short.MIN_VALUE ? p.floor : p.waterExclusive - 1;
        int upper = Math.min(p.maxY - 1, Math.max(p.rawContentTop, wetTop));
        // Preserve every native state at/below the cut except the admitted surface strip.
        for (int y = p.floor + 1; y <= upper; ++y) {
            T desired = p.waterExclusive != Short.MIN_VALUE && y < p.waterExclusive ? water : air;
            if (!Objects.equals(column.get(y), desired)) column.set(y, desired);
        }
        // Added ground is strictly above the original highest solid, never in a deep cavity.
        for (int y = p.rawSolidTop + 1; y <= p.floor; ++y) column.set(y, y < 0 ? deepslate : stone);
        // A cut can expose a native cave or water at the requested surface.
        // Seal the surface block while leaving the cavity below intact.
        if (p.sealFloor) column.set(p.floor, p.floor < 0 ? deepslate : stone);
    }

    /** R3 soilAtDem: repair only exposed mother rock after native surface, never repaint its soil. */
    static <T> SurfacePlan inspectSurface(int minY,int maxY,int floor,Column<T> column,Predicate<T> motherRock) {
        require(minY == -64 && maxY > minY+8 && maxY <= 512 && floor >= minY+4 && floor < maxY-1,
                "G5_NOISE_VERTICAL_CONTRACT");
        int soil=0;
        for(int y=floor;y>=Math.max(minY+3,floor-2);--y) {
            if(!motherRock.test(Objects.requireNonNull(column.get(y),"native surface block"))) break;
            ++soil;
        }
        return new SurfacePlan(floor,soil);
    }

    static <T> void applySurface(SurfacePlan p,Column<T> column,T top,T subsoil) {
        for(int i=0;i<p.soilCells;++i) column.set(p.floor-i,i==0?top:subsoil);
    }
    private static void require(boolean valid, String reason) {
        if (!valid) throw new IllegalArgumentException(reason);
    }
}
