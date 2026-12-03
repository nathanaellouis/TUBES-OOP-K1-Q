package model.block;

import model.common.Position;
import model.map.MapSymbol;

/** Indestructible Block ('#', F04.2.1): tidak bisa dihancurkan oleh bomb apa pun. */
public class IndestructibleBlock extends Block {

    public IndestructibleBlock(Position position) {
        super(position);
    }

    @Override
    public boolean isDestroyedBy(boolean pumped) {
        return false;
    }

    @Override
    public MapSymbol getMapSymbol() {
        return MapSymbol.INDESTRUCTIBLE_BLOCK;
    }

    @Override
    public String getSpriteKey() {
        return "block_indestructible";
    }
}
