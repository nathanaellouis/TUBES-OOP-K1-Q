package model.map;

import java.nio.file.Path;
import java.util.List;

import model.common.Position;
import exception.MapLoadException;
import exception.InvalidMapException;

/**
 * Alat bantu developer untuk modul Map &amp; Infra (bukan Main game).
 * Memuat dan memvalidasi map, mencetak layout, lalu mensimulasikan satu
 * siklus Switch Black Fortress. Berguna saat demo/asistensi bagian Map.
 *
 * Jalankan: make preview   atau   make preview MAP=path/ke/map.txt
 */
public final class MapPreview {

    private MapPreview() {
    }

    public static void main(String[] args) {
        Path configPath = Path.of("config/game.properties");
        try {
            GameConfig config = GameConfig.load(configPath);
            Path mapPath = args.length > 0 ? Path.of(args[0]) : config.getMapPath();
            GameMap map = new MapLoader().loadMap(mapPath, config);

            System.out.println("Map valid: " + map.getName() + " (" + map.getWidth() + "x" + map.getHeight() + ")");
            System.out.println(map.renderTerrain());
            System.out.println("Spawn Player : " + map.getPlayerSpawn().toDisplayString());
            System.out.println("Spawn Boss   : " + map.getBossSpawn().toDisplayString());
            System.out.println("Exit         : " + map.getExitPosition().toDisplayString());
            System.out.println("Spawn Enemy  : " + map.getEnemySpawns().stream().map(Position::toDisplayString).toList());
            System.out.println("Gate         : " + map.getGates().size() + ", Laser Trap: " + map.getLaserTraps().size()
                    + ", Switch: " + map.getSwitches().size() + ", Block: " + map.getBlocks().size());
            System.out.println();

            simulateSwitch(map);
        } catch (InvalidMapException e) {
            System.err.println(e.getMessage());
            System.exit(2);
        } catch (MapLoadException e) {
            System.err.println("Gagal memuat map: " + e.getMessage());
            System.exit(1);
        }
    }

    private static void simulateSwitch(GameMap map) {
        System.out.println("Simulasi: player menginjak Switch " + map.getSwitches().get(0).getPosition().toDisplayString());
        map.onPlayerEnter(map.getSwitches().get(0).getPosition());
        double step = 0.5;
        String warningSnapshot = null;
        for (double t = 0; t <= 6.5 + 1e-9; t += step) {
            if (t > 0) {
                map.update(step);
            }
            if (warningSnapshot == null && map.getSecuritySystem().getPhase() == SecuritySystem.Phase.WARNING) {
                warningSnapshot = map.renderTerrain();
            }
            System.out.printf("t=%.1fs  fase=%-8s sisa=%.1fs  gate=%s  laser=%s%n",
                    t, map.getSecuritySystem().getPhase(), map.getSecuritySystem().getRemainingSeconds(),
                    states(map.getGates().stream().map(Gate::getState).toList()),
                    states(map.getLaserTraps().stream().map(LaserTrap::getState).toList()));
        }
        System.out.println();
        System.out.println("Tampilan saat WARNING (Gate 'g' terbuka, Laser '!'):");
        System.out.println(warningSnapshot);
        System.out.println("Tampilan setelah keamanan aktif kembali:");
        System.out.println(map.renderTerrain());
    }

    private static String states(List<? extends Enum<?>> values) {
        return values.stream().map(Enum::name).distinct().toList().toString();
    }
}
