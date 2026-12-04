package core;

import core.state.GameMode;
import java.util.List;
import java.util.Random;
import model.common.Position;
import model.enemy.BossEncounter;
import model.enemy.ChaseMovement;
import model.enemy.NormalEnemy;
import model.enemy.PatrolMovement;
import model.map.GameMap;
import model.player.Player;
import model.powerup.PowerUpFactory;

/** F00.2: membuat seluruh entity dari GameMap yang sudah divalidasi. */
public final class WorldFactory {

    private WorldFactory() {
    }

    public static GameWorld create(GameMap map, GameMode mode) {
        GameWorld w = new GameWorld();
        w.setCurrentMap(map);

        Position spawn = map.getPlayerSpawn();
        w.addPlayer(new Player(1, spawn));
        if (mode == GameMode.LOCAL_COOP) {
            Position second = map.findNearestWalkable(spawn, p -> !p.equals(spawn)).orElse(spawn);
            w.addPlayer(new Player(2, second));
        }

        // F05.2: 3 Chase Enemy (spawn ke-1, 3, 5) dan 2 Patrol Enemy.
        List<Position> enemySpawns = map.getEnemySpawns();
        for (int i = 0; i < enemySpawns.size(); i++) {
            Position p = enemySpawns.get(i);
            w.getEnemies().add(new NormalEnemy(p, NormalEnemy.straightRoute(p, map),
                    i % 2 == 0 ? new ChaseMovement() : new PatrolMovement()));
        }

        BossEncounter encounter = new BossEncounter(map.getBossSpawn(), new Random());
        w.setBossEncounter(encounter);
        w.getEnemies().add(encounter.getCurrent());

        map.getInitialPowerUps().forEach((p, symbol) -> w.addPowerUp(PowerUpFactory.fromMapSymbol(symbol, p)));
        return w;
    }
}
