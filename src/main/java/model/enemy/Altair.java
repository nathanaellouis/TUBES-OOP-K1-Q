package model.enemy;

import java.util.List;
import java.util.Random;
import model.common.Position;

/** Boss kedua Black Fortress (F05.3.6): 4 health, 250 skor. Fase 2 (health 2): Vega Beam digantikan X-Beam. */
public class Altair extends BossEnemy {

    public static final int HEALTH = 4;
    public static final int SCORE = 250;

    private final AttackPattern vegaBeam = new VegaBeam();
    private final AttackPattern xBeam = new XBeam();

    public Altair(Position spawn, Random rng) {
        super(spawn, HEALTH, SCORE, rng);
    }

    @Override
    protected List<AttackPattern> getAvailablePatterns() {
        return currentPhase >= 2 ? List.of(xBeam) : List.of(vegaBeam, xBeam);
    }

    @Override
    public String getSpriteKey() {
        return "boss_altair";
    }
}
