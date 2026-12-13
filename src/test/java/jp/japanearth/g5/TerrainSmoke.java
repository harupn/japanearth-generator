package jp.japanearth.g5;

/** In-memory tests of the real cut/fill and surface kernels. No game or maps. */
public final class TerrainSmoke implements NoiseColumns.Column<Character> {
    static final int LOW = -64, HIGH = 512, DRY = Short.MIN_VALUE;
    private final Character[] blocks = new Character[HIGH-LOW];
    private int writes;

    TerrainSmoke(int top) {
        for (int y = LOW; y < HIGH; y++) blocks[y-LOW] = y>top ? ' ' : y<0 ? 'D' : 'R';
    }
    public Character get(int y) { return blocks[y-LOW]; }
    public void set(int y, Character value) { blocks[y-LOW] = value; writes++; }
    static boolean rock(char c) { return c=='D' || c=='R'; }
    static void check(boolean ok, String message) { if(!ok) throw new AssertionError(message); }
    void adapt(int floor, int water) {
        var plan = NoiseColumns.inspect(LOW,HIGH,floor,water,this,
                c -> c!=' ' && c!='W', c -> c==' ', TerrainSmoke::rock);
        NoiseColumns.applyTerrain(plan,this,' ','W','R','D');
    }
    void rejected(int floor, int water, String reason) {
        int before = writes;
        try { adapt(floor, water); throw new AssertionError(reason); }
        catch(IllegalArgumentException ex) { check(reason.equals(ex.getMessage()), "wrong reason"); }
        check(before==writes,"invalid input mutated column");
    }
    public static void main(String[] args) {
        int tested=0;
        for (int top : new int[]{-61,-34,-1,0,12,45,511}) {
            for (int floor : new int[]{-60,-9,-1,0,1,30,510}) {
                for (int wet : new int[]{DRY, floor+2, HIGH}) {
                    var c=new TerrainSmoke(top);
                    c.adapt(floor,wet);
                    for(int y=LOW; y<HIGH; y++) {
                        char expected = y<=floor ? y<0 ? 'D' : 'R' : y<wet ? 'W' : ' ';
                        check(c.get(y)==expected,"unexpected block at "+y);
                    }
                    tested++;
                }
            }
        }
        var cave=new TerrainSmoke(8);
        cave.set(-4,' '); cave.set(-5,' ');
        cave.adapt(-4,DRY);
        check(cave.get(-4)=='D' && cave.get(-5)==' ',"cave under cut"); tested++;
        var water=new TerrainSmoke(2);
        water.set(3,'W');water.set(4,'W');water.adapt(1,DRY);
        check(water.get(1)=='R' && water.get(2)==' ' && water.get(3)==' ' && water.get(4)==' ',"remove water"); tested++;
        var soil=new TerrainSmoke(10);
        soil.set(8,'S');
        var surface=NoiseColumns.inspectSurface(LOW,HIGH,10,soil,TerrainSmoke::rock);
        NoiseColumns.applySurface(surface,soil,'T','B');
        check(surface.soilCells()==2 && soil.get(10)=='T' && soil.get(9)=='B' && soil.get(8)=='S',"soil preservation"); tested++;
        soil.rejected(-61,DRY,"G5_NOISE_VERTICAL_CONTRACT"); tested++;
        soil.rejected(511,DRY,"G5_NOISE_VERTICAL_CONTRACT"); tested++;
        soil.rejected(3,3,"G5_NOISE_WATER_CONTRACT"); tested++;
        soil.rejected(3,513,"G5_NOISE_WATER_CONTRACT"); tested++;
        new TerrainSmoke(-64).rejected(8,DRY,"G5_NOISE_MISSING_FOUNDATION"); tested++;
        System.out.println("PASS: "+tested+" synthetic terrain cases");
    }
}
