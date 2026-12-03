package model.map;

import model.common.OccupancyView;
import model.common.Position;

/**
 * Gate ('G' tertutup, 'g' terbuka), observer dari SecuritySystem.
 *
 * Aturan (Aturan Umum Gate + F07.3.5):
 * - mulai CLOSED;
 * - OPEN: bisa dilewati player/enemy dan Explosion;
 * - CLOSED: menghalangi keduanya;
 * - saat diperintah menutup, Gate masuk CLOSING dan baru benar-benar CLOSED
 *   setelah petaknya tidak ditempati player, enemy, atau bomb.
 *
 * Catatan integrasi: kode pergerakan Player/Enemy sebaiknya mengecek
 * map.isWalkable() dan mengubah posisi di bawah lock yang sama dengan pemanggilan
 * GameMap.update(), supaya tidak ada entity yang "masuk" tepat saat Gate menutup.
 */
public class Gate extends Tile implements SecurityListener, ReactiveTile {

    private volatile GateState state = GateState.CLOSED;

    public Gate(Position position) {
        super(position);
    }

    public GateState getState() {
        return state;
    }

    public boolean isClosed() {
        return state == GateState.CLOSED;
    }

    @Override
    public boolean isWalkable() {
        return state != GateState.CLOSED;
    }

    @Override
    public boolean blocksExplosion() {
        return state == GateState.CLOSED;
    }

    @Override
    public synchronized void onSecurityDisabled() {
        // Termasuk membatalkan CLOSING kalau Switch diinjak lagi sebelum Gate sempat menutup.
        state = GateState.OPEN;
    }

    @Override
    public void onSecurityWarning() {
        // Gate tidak berubah saat peringatan; hanya Laser Trap yang menampilkan '!'.
    }

    @Override
    public synchronized void onSecurityRestored() {
        if (state == GateState.OPEN) {
            state = GateState.CLOSING;
        }
    }

    @Override
    public synchronized void tick(OccupancyView occupancy) {
        if (state == GateState.CLOSING && !occupancy.isOccupied(getPosition())) {
            state = GateState.CLOSED;
        }
    }

    @Override
    public synchronized void resetState() {
        state = GateState.CLOSED;
    }

    @Override
    public MapSymbol getMapSymbol() {
        return state == GateState.CLOSED ? MapSymbol.GATE_CLOSED : MapSymbol.GATE_OPEN;
    }

    @Override
    public String getSpriteKey() {
        return switch (state) {
            case OPEN -> "gate_open";
            case CLOSING -> "gate_closing";
            case CLOSED -> "gate_closed";
        };
    }
}
