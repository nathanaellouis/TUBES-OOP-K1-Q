package model.map;

import model.common.Position;

/**
 * Pintu keluar ('X'). Bisa diinjak kapan saja; syarat menang (semua boss kalah,
 * player berdiri di sini) dicek oleh GameEngine, bukan oleh tile.
 */
public class ExitTile extends Tile {

    public ExitTile(Position position) {
        super(position);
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
    public MapSymbol getMapSymbol() {
        return MapSymbol.EXIT;
    }

    @Override
    public String getSpriteKey() {
        return "tile_exit";
    }
}
