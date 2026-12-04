package model.block;

import java.util.Optional;

import model.common.Position;
import model.map.MapSymbol;

/**
 * Destructible Block ('D', F04.2.2): hancur oleh Explosion dari bomb jenis apa pun.
 *
 * Bisa menyimpan Power-Up "jaminan" (guaranteed drop) yang ditentukan di file map,
 * untuk memenuhi F06.3.9: setiap map wajib punya minimal satu Remote Detonator
 * yang pasti bisa diperoleh. Drop acak 30% (F06.3.7) tetap urusan PowerUpFactory.
 */
public class DestructibleBlock extends Block {

    private final MapSymbol guaranteedDrop;

    public DestructibleBlock(Position position) {
        this(position, null);
    }

    public DestructibleBlock(Position position, MapSymbol guaranteedDrop) {
        super(position);
        if (guaranteedDrop != null && !guaranteedDrop.isPowerUp()) {
            throw new IllegalArgumentException("Guaranteed drop harus simbol Power-Up, bukan " + guaranteedDrop);
        }
        this.guaranteedDrop = guaranteedDrop;
    }

    @Override
    public boolean isDestroyedBy(boolean pumped) {
        return true;
    }

    public Optional<MapSymbol> getGuaranteedDrop() {
        return Optional.ofNullable(guaranteedDrop);
    }

    @Override
    public MapSymbol getMapSymbol() {
        return MapSymbol.DESTRUCTIBLE_BLOCK;
    }

    @Override
    public String getSpriteKey() {
        return "block_destructible";
    }
}
