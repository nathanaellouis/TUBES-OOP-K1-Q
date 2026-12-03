package model.map;

import model.common.Position;

/** Walkable space ('.'). Juga menjadi tile pengganti setelah block hancur. */
public class FloorTile extends Tile {

    public FloorTile(Position position) {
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
        return MapSymbol.WALKABLE;
    }

    @Override
    public String getSpriteKey() {
        return "tile_floor";
    }
}
