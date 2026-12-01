package model.powerup;

import java.util.Optional;
import java.util.Random;
import model.common.Position;
import model.map.MapSymbol;

public class PowerUpFactory {
    public static final double DROP_CHANCE = 0.3;

    public static PowerUp create(PowerUpType type, Position position) {
        switch (type) {
            case BOMB_UP:
                return new BombUp(position);
            case FIRE_UP:
                return new FireUp(position);
            case SPEED_UP:
                return new SpeedUp(position);
            case REMOTE_DETONATOR:
                return new RemoteDetonator(position);
            case HEART:
                return new Heart(position);
            default:
                throw new IllegalArgumentException("Tipe power-up tidak dikenal: " + type);
        }
    }

    public static PowerUp fromMapSymbol(MapSymbol symbol, Position position) {
        switch (symbol) {
            case POWERUP_BOMB_UP:
                return new BombUp(position);
            case POWERUP_FIRE_UP:
                return new FireUp(position);
            case POWERUP_SPEED_UP:
                return new SpeedUp(position);
            case POWERUP_REMOTE:
                return new RemoteDetonator(position);
            case POWERUP_HEART:
                return new Heart(position);
            default:
                throw new IllegalArgumentException("Simbol bukan power-up: " + symbol);
        }
    }

    public static Optional<PowerUp> rollDrop(Position position, Random rng) {
        if (rng.nextDouble() >= DROP_CHANCE) {
            return Optional.empty();
        }
        PowerUpType[] allTypes = PowerUpType.values();
        PowerUpType chosen = allTypes[rng.nextInt(allTypes.length)];
        return Optional.of(create(chosen, position));
    }
}