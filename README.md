# JapanEarth Generator · Synthetic Demo

A small Paper plugin that builds an **invented island**, with an open sea, hills, a sandy shoreline, and a grass-covered interior. The shapes come from seeded math and are not a map of Japan or of any real place.

The unchanged `NoiseColumns` and `SurfaceBiomePolicy` classes come from JapanEarth Generator R210. The standalone demo builds a synthetic baseline, cuts or fills columns to a synthetic heightmap, adjusts water and surface blocks, and uses the original surface policy to classify land and sea biome proposals for each horizontal biome quart. It intentionally extends that surface result across each vertical column: there are no cave or underground biomes in this demo.

## Verify and build

Use JDK 21. For the offline tests, also install Python 3.10+. These tests require no Maven, Paper server, geodata, or repository credentials. Give the verifier a fresh output folder.

PowerShell:
```powershell
python -B verify.py --jdk "$env:JAVA_HOME" --out verify-out
```
macOS/Linux:
```sh
python3 -B verify.py --jdk "$JAVA_HOME" --out verify-out
```

Expect 155 terrain cases and 9,409 terrain columns (fixed seed 2026). The checks include raised/lowered ground, sea-level boundaries, cave preservation in the isolated terrain kernel, surface replacement, negative coordinates, determinism, and consistent biome selection within a quart. This verifies the synthetic core, not a Minecraft server launch.

Build the plugin with `mvn clean package` (JDK 21, Maven, network to obtain dependencies). The output is `target/JapanEarthGeneratorDemo-0.1.0.jar`. Paper API is a provided dependency, not bundled. If you have the Paper API and its resolved dependency JARs locally, the verified offline build path is:

```powershell
python -B verify.py --jdk "$env:JAVA_HOME" --out plugin-out --paper-api-libs "$env:PAPER_API_LIBS"
```

This builds `plugin-out/JapanEarthGeneratorDemo-0.1.0.jar`. `PAPER_API_LIBS` is a folder with Paper API 1.21.11 and its dependency JARs; it is **not** a path to a Paper server JAR or to world files. The tests run as part of either `verify.py` invocation. The Maven command packages but does not run these standalone test mains.

## Try the island

Use a **new test directory and a new world** under Paper 1.21.11. Do not install on an existing server or generate into an existing world. The demo overworld assumes vanilla build height. Place the plugin JAR in `plugins/`, then configure:

`bukkit.yml`
```yaml
worlds:
  synthetic_demo:
    generator: JapanEarthGeneratorDemo:synthetic
```

`server.properties`
```properties
level-name=synthetic_demo
level-seed=2026
generate-structures=false
allow-nether=false
view-distance=3
simulation-distance=3
```

Review and accept the Minecraft server EULA yourself before starting Paper. The spawn is dry land near `(0,0)`. At `(400,400)`, the ocean is water at height 62 and air at 63. World generation is the only plugin behavior. The plugin has no account or network features.

- [Paper setup and compatibility](https://docs.papermc.io/paper/getting-started/)
- [Paper's API build setup](https://docs.papermc.io/paper/dev/project-setup/)
- [Generator entry in bukkit.yml](https://docs.papermc.io/paper/reference/bukkit-configuration/#generator)

## Scope

This is not the full JapanEarth production generator. Inputs, routing, vanilla noise, structures, caves, batch processing, terrain datasets and processed tiles, server automation, and recovery/audit state are not included. This demo uses no Minecraft internals. Its spatial/numeric constants describe only the invented example; no survey or geodata files or extra assets are required. This demo is available under the [MIT License](LICENSE).
