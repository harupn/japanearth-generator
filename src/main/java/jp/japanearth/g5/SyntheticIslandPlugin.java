package jp.japanearth.g5;

import java.util.List;
import java.util.Random;
import org.bukkit.HeightMap;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.WorldInfo;
import org.bukkit.plugin.java.JavaPlugin;

/** A deliberately separate, API-only Paper adapter for a disposable demo world. */
public final class SyntheticIslandPlugin extends JavaPlugin {
    @Override public ChunkGenerator getDefaultWorldGenerator(String worldName, String id) {
        if (!"synthetic".equals(id)) {
            throw new IllegalArgumentException("Select JapanEarthGeneratorDemo:synthetic explicitly");
        }
        return new IslandGenerator();
    }

    private static final class IslandGenerator extends ChunkGenerator {
        @Override public void generateNoise(WorldInfo world,Random ignored,int chunkX,int chunkZ,ChunkData chunk) {
            int min=chunk.getMinHeight(),max=chunk.getMaxHeight();
            var buffer=new SyntheticIsland.Tile[max-min];
            for(int z=0;z<16;z++) for(int x=0;x<16;x++) {
                var p=SyntheticIsland.profile(chunkX*16+x,chunkZ*16+z,world.getSeed());
                SyntheticIsland.buildColumn(p,min,max,buffer);
                int from=min;
                for(int y=min+1;y<=max;y++) if(y==max || buffer[y-min]!=buffer[from-min]) {
                    var material=material(buffer[from-min]);
                    if(material!=Material.AIR) chunk.setRegion(x,from,z,x+1,y,z+1,material);
                    from=y;
                }
            }
        }

        @Override public int getBaseHeight(WorldInfo world,Random r,int x,int z,HeightMap kind) {
            var p=SyntheticIsland.profile(x,z,world.getSeed());
            return (kind==HeightMap.OCEAN_FLOOR || kind==HeightMap.OCEAN_FLOOR_WG)
                    ? p.floor()+1 : Math.max(SyntheticIsland.SEA_LEVEL,p.floor())+1;
        }

        @Override public BiomeProvider getDefaultBiomeProvider(WorldInfo world) {
            return new BiomeProvider() {
                @Override public Biome getBiome(WorldInfo world,int x,int y,int z) {
                    return switch(SyntheticIsland.biomeKey(x,y,z,world.getSeed())) {
                        case "minecraft:forest" -> Biome.FOREST;
                        case "minecraft:ocean" -> Biome.OCEAN;
                        default -> throw new IllegalStateException("Unexpected synthetic biome");
                    };
                }
                @Override public List<Biome> getBiomes(WorldInfo world) {
                    return List.of(Biome.FOREST,Biome.OCEAN);
                }
            };
        }

        @Override public Location getFixedSpawnLocation(World world, Random ignored) {
            var p=SyntheticIsland.profile(0,0,world.getSeed());
            return new Location(world,0.5,p.floor()+1,0.5);
        }

        @Override public boolean canSpawn(World world, int x, int z) {
            return SyntheticIsland.profile(x,z,world.getSeed()).land();
        }

        private static Material material(SyntheticIsland.Tile t) {
            return switch(t) {
                case AIR -> Material.AIR;
                case WATER -> Material.WATER;
                case STONE -> Material.STONE;
                case DEEPSLATE -> Material.DEEPSLATE;
                case GRASS -> Material.GRASS_BLOCK;
                case DIRT -> Material.DIRT;
                case SAND -> Material.SAND;
                case GRAVEL -> Material.GRAVEL;
                case BEDROCK -> Material.BEDROCK;
            };
        }
    }
}
