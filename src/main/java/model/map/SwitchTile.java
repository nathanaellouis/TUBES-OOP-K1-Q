package model.map;

import model.common.Position;

/**
 * Switch ('S'). Bisa diinjak; saat player masuk, memicu SecuritySystem.
 * Switch tidak tahu Gate dan Laser Trap mana yang terpengaruh: itu urusan
 * SecuritySystem dan para listener-nya.
 */
public class SwitchTile extends Tile {

    private final SecuritySystem securitySystem;

    public SwitchTile(Position position, SecuritySystem securitySystem) {
        super(position);
        if (securitySystem == null) {
            throw new IllegalArgumentException("SwitchTile butuh SecuritySystem");
        }
        this.securitySystem = securitySystem;
    }

    @Override
    public boolean isWalkable() {
        return true;
    }

    @Override
    public boolean blocksExplosion() {
        return false;
    }

    @Override
    public void onPlayerEnter() {
        securitySystem.trigger();
    }

    @Override
    public MapSymbol getMapSymbol() {
        return MapSymbol.SWITCH;
    }

    @Override
    public String getSpriteKey() {
        return securitySystem.getPhase() == SecuritySystem.Phase.ARMED ? "switch_idle" : "switch_pressed";
    }
}
