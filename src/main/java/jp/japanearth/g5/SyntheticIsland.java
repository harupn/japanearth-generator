package jp.japanearth.g5;

/** Invented heightmap. It does not represent any real place or use external data. */
public final class SyntheticIsland {
    public static final int SEA_LEVEL = 62; // inclusive
    static final int REFERENCE_FLOOR = 42;
    static final int DRY = Short.MIN_VALUE;
    enum Tile { AIR, WATER, STONE, DEEPSLATE, GRASS, DIRT, SAND, GRAVEL, BEDROCK }
    public record Profile(int floor, boolean land) {
        int waterExclusive() { return land ? DRY : SEA_LEVEL + 1; }
        int domain() { return land ? 1 : 2; }
    }
    private SyntheticIsland() {}

    public static Profile profile(int x, int z, long seed) {
        double xx = x / 236.0, zz = z / 179.0;
        double shore = Math.hypot(xx, zz);
        double broad = smoothNoise(x, z, seed, 72);
        double rough = smoothNoise(x, z, seed ^ 997, 24);
        double ridge = Math.max(0, 1 - 1.8 * shore) * (0.5 + 0.5 * broad);
        int floor = (int) Math.round(69 + 43 * (1 - shore) + 28 * ridge + 19 * broad + 6 * rough);
        floor = Math.clamp(floor, 29, 153);
        return new Profile(floor, floor >= SEA_LEVEL);
    }

    private static double smoothNoise(int x, int z, long seed, int spacing) {
        int ix = Math.floorDiv(x, spacing), iz = Math.floorDiv(z, spacing);
        double fx = Math.floorMod(x, spacing) / (double) spacing;
        double fz = Math.floorMod(z, spacing) / (double) spacing;
        fx = fx * fx * (3 - 2 * fx);
        fz = fz * fz * (3 - 2 * fz);
        double south = mix(value(ix, iz, seed), value(ix + 1, iz, seed), fx);
        double north = mix(value(ix, iz + 1, seed), value(ix + 1, iz + 1, seed), fx);
        return mix(south, north, fz);
    }
    private static double mix(double a, double b, double t) { return a + (b - a) * t; }
    private static double value(int x, int z, long seed) {
        long n = seed ^ (0x632be59bd9b4e019L * x) ^ (0x9e3779b97f4a7c15L * z);
        n = (n ^ (n >>> 30)) * 0xbf58476d1ce4e5b9L;
        n = (n ^ (n >>> 27)) * 0x94d049bb133111ebL;
        n ^= n >>> 31;
        return (n >>> 11) * 0x1.0p-52 - 1;
    }

    private record Blocks(Tile[] tiles, int min) implements NoiseColumns.Column<Tile> {
        @Override public Tile get(int y) { return tiles[y-min]; }
        @Override public void set(int y, Tile t) { tiles[y-min]=t; }
    }
    private static boolean rock(Tile t) { return t==Tile.STONE || t==Tile.DEEPSLATE; }
    static void buildColumn(Profile p, int min, int max, Tile[] buffer) {
        if (min!=-64 || max<160 || max>512 || buffer.length!=max-min) {
            throw new IllegalArgumentException("SyntheticIsland requires normal Overworld build height");
        }
        // Provide a small synthetic baseline to the unchanged R210 column adapter.
        var c=new Blocks(buffer,min);
        for(int y=min; y<max; y++)
            c.set(y,y==min ? Tile.BEDROCK : y<0 ? Tile.DEEPSLATE : y<=REFERENCE_FLOOR ? Tile.STONE : Tile.AIR);
        var plan=NoiseColumns.inspect(min,max,p.floor,p.waterExclusive(),c,t->t!=Tile.AIR && t!=Tile.WATER,t->t==Tile.AIR,SyntheticIsland::rock);
        NoiseColumns.applyTerrain(plan,c,Tile.AIR,Tile.WATER,Tile.STONE,Tile.DEEPSLATE);
        var surface=NoiseColumns.inspectSurface(min,max,p.floor,c,SyntheticIsland::rock);
        Tile top=p.land ? (p.floor<=SEA_LEVEL+3 ? Tile.SAND : Tile.GRASS) : Tile.GRAVEL;
        NoiseColumns.applySurface(surface,c,top,top==Tile.GRASS ? Tile.DIRT : Tile.SAND);
    }

    public static String biomeKey(int x,int y,int z,long seed) {
        int qx=Math.floorDiv(x,4)*4 + 2, qz=Math.floorDiv(z,4)*4 + 2;
        Profile q=profile(qx,qz,seed);
        int surface=Math.floorDiv(q.land ? q.floor : SEA_LEVEL,4);
        // Use invented baseline proposals to exercise sea-to-land and land-to-sea corrections.
        int shiftedY = Math.floorDiv(y,4)==surface ? y : surface*4;
        var proposal=q.land ? "minecraft:lukewarm_ocean" : "minecraft:plains";
        return SurfaceBiomePolicy.choose(proposal,shiftedY,q.domain(),surface,false).key();
    }
}
