package jp.japanearth.g5;

import java.security.MessageDigest;
import java.util.HexFormat;

public final class IslandSmoke {
    static final long SEED = 2026L;
    static void check(boolean b, String message) { if (!b) throw new AssertionError(message); }

    public static void main(String[] args) throws Exception {
        var buffer = new SyntheticIsland.Tile[384];
        int land=0, water=0, changes=0;
        var sha = MessageDigest.getInstance("SHA-256");
        for (int z=-384; z<=384; z+=8) for (int x=-384; x<=384; x+=8) {
            var p=SyntheticIsland.profile(x,z,SEED);
            check(p.equals(SyntheticIsland.profile(x,z,SEED)), "nondeterministic column");
            if (!p.equals(SyntheticIsland.profile(x,z,SEED+1))) changes++;
            check(p.floor()>=29 && p.floor()<=153,"invalid floor");
            SyntheticIsland.buildColumn(p,-64,320,buffer);
            check(buffer[0]==SyntheticIsland.Tile.BEDROCK,"bedrock");
            check(buffer[1]==SyntheticIsland.Tile.DEEPSLATE,"deep foundation");
            check(buffer[64]==SyntheticIsland.Tile.STONE,"rock foundation");
            int floor=p.floor()+64;
            if(p.land()) {
                land++;
                check(buffer[floor]==(p.floor()<=65 ? SyntheticIsland.Tile.SAND : SyntheticIsland.Tile.GRASS),"land surface");
                check(buffer[floor+1]==SyntheticIsland.Tile.AIR,"land air");
            } else {
                water++;
                check(buffer[floor]==SyntheticIsland.Tile.GRAVEL,"sea floor");
                check(buffer[floor+1]==SyntheticIsland.Tile.WATER,"water on sea floor");
                check(buffer[SyntheticIsland.SEA_LEVEL+64]==SyntheticIsland.Tile.WATER,"sea level");
                check(buffer[SyntheticIsland.SEA_LEVEL+65]==SyntheticIsland.Tile.AIR,"water above sea level");
            }
            var b=SyntheticIsland.biomeKey(x,p.floor(),z,SEED);
            check(b.equals(SyntheticIsland.biomeKey(x+3,p.floor()+100,z+3,SEED)), "quart biome continuity");
            var quart=SyntheticIsland.profile(x+2,z+2,SEED);
            check(b.equals(quart.land() ? "minecraft:forest" : "minecraft:ocean"),"surface policy");
            sha.update((byte) p.floor());
            sha.update((byte) (p.land() ? 1 : 0));
            sha.update((byte) (b.equals("minecraft:forest") ? 1 : 0));
            for (var tile : buffer) sha.update((byte)tile.ordinal());
        }
        check(SyntheticIsland.profile(0,0,SEED).land(),"spawn on land");
        check(!SyntheticIsland.profile(400,400,SEED).land(),"outer sea");
        check(land>100 && water>100 && changes>100,"inadequate fixture variation");
        String digest=HexFormat.of().formatHex(sha.digest());
        if(args.length!=0) check(args[0].equals(digest),"fixture digest changed: "+digest);
        System.out.printf("PASS: %d synthetic columns (%d land, %d ocean), SHA-256 %s%n",land+water,land,water,digest);
    }
}
