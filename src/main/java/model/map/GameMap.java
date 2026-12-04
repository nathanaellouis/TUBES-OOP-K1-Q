package model.map;

import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

import model.common.Direction;
import model.common.OccupancyView;
import model.common.Position;
import model.common.Updatable;
import model.block.Block;
import model.block.DestructibleBlock;
import model.block.IndestructibleBlock;

/**
 * Map yang sedang dimainkan (currentMap pada F00.1).
 *
 * Isi: Grid&lt;Tile&gt; untuk terrain statis, titik spawn, Power-Up awal, dan
 * mekanisme lingkungan. Entity bergerak (Player, Enemy, Bomb) TIDAK disimpan
 * di sini; itu milik GameWorld. GameMap hanya menjawab pertanyaan tentang
 * petak: bisa diinjak? menghalangi ledakan? boleh dipasangi bomb?
 *
 * Pemakaian oleh modul lain:
 * <ul>
 *   <li>Player/Enemy: {@link #isWalkable(Position)}, {@link #onPlayerEnter(Position)}</li>
 *   <li>Bomb/Explosion: {@link #canPlaceBomb(Position)}, {@link #traceBlast(Position, int)},
 *       {@link #destroyBlockAt(Position, boolean)}</li>
 *   <li>Boss X-Beam: {@link #blocksExplosion(Position)} untuk berhenti di Block</li>
 *   <li>Respawn (F01.2.4.3): {@link #findNearestWalkable(Position, Predicate)}</li>
 *   <li>Bomb &amp; Map loop: {@link #update(double)}, sekali per tick</li>
 *   <li>Restart: {@link #reset()}</li>
 * </ul>
 */
public class GameMap implements Updatable {

    private static final Logger LOG = System.getLogger(GameMap.class.getName());

    private final MapDefinition definition;
    private final Grid<Tile> tiles;
    private final SecuritySystem securitySystem;
    private final List<EnvironmentMechanism> mechanisms;

    private final Position playerSpawn;
    private final Position bossSpawn;
    private final Position exitPosition;
    private final List<Position> enemySpawns;
    private final Map<Position, MapSymbol> initialPowerUps;

    // Diganti utuh saat reset(), jadi cukup volatile (tidak perlu lock).
    private volatile List<ReactiveTile> reactiveTiles = List.of();
    private volatile OccupancyView occupancy = OccupancyView.EMPTY;

    private GameMap(MapDefinition definition, GameConfig config) {
        this.definition = definition;
        this.tiles = new Grid<>(definition.width(), definition.height());
        this.securitySystem = new SecuritySystem(
                config.getSecurityDisableSeconds(), config.getSecurityWarningSeconds());
        this.mechanisms = List.of(securitySystem);

        this.playerSpawn = single(definition, MapSymbol.PLAYER);
        this.bossSpawn = single(definition, MapSymbol.BOSS);
        this.exitPosition = single(definition, MapSymbol.EXIT);
        this.enemySpawns = List.copyOf(definition.positionsOf(MapSymbol.NORMAL_ENEMY));
        this.initialPowerUps = Collections.unmodifiableMap(new LinkedHashMap<>(definition.placedPowerUps()));

        buildTiles();
    }

    /**
     * Bangun GameMap dari definisi yang SUDAH divalidasi.
     * Gunakan MapLoader.loadMap() agar validasi tidak terlewat.
     */
    public static GameMap fromDefinition(MapDefinition definition, GameConfig config) {
        return new GameMap(definition, config);
    }

    // ------------------------------------------------------------ pembangunan

    private void buildTiles() {
        securitySystem.clearListeners();
        List<ReactiveTile> reactive = new ArrayList<>();

        for (int y = 0; y < definition.height(); y++) {
            for (int x = 0; x < definition.width(); x++) {
                Position p = new Position(x, y);
                Tile tile = createTile(p, definition.charAt(p));
                tiles.set(p, tile);
                if (tile instanceof Gate gate) {
                    securitySystem.addListener(gate);
                    reactive.add(gate);
                } else if (tile instanceof LaserTrap laser) {
                    securitySystem.addListener(laser);
                    reactive.add(laser);
                }
            }
        }
        this.reactiveTiles = List.copyOf(reactive);
    }

    /**
     * Factory kecil dari simbol ke objek Tile. Simbol spawn dan Power-Up
     * menjadi FloorTile karena entity-nya dibuat oleh WorldFactory.
     */
    private Tile createTile(Position p, char c) {
        MapSymbol symbol = MapSymbol.fromChar(c)
                .orElseThrow(() -> new IllegalStateException("Simbol tak dikenal '" + c + "' di " + p));
        return switch (symbol) {
            case INDESTRUCTIBLE_BLOCK -> new IndestructibleBlock(p);
            case DESTRUCTIBLE_BLOCK -> new DestructibleBlock(p, definition.guaranteedDrops().get(p));
            case EXIT -> new ExitTile(p);
            case SWITCH -> new SwitchTile(p, securitySystem);
            case GATE_CLOSED, GATE_OPEN -> new Gate(p);
            case LASER_TRAP -> new LaserTrap(p);
            case WALKABLE, PLAYER, NORMAL_ENEMY, BOSS,
                 POWERUP_BOMB_UP, POWERUP_FIRE_UP, POWERUP_SPEED_UP, POWERUP_REMOTE, POWERUP_HEART ->
                    new FloorTile(p);
            case REINFORCED_BLOCK, WATER, LAVA, ICE ->
                    throw new UnsupportedOperationException(
                            symbol.getDescription() + " bukan bagian dari map Black Fortress");
            case EXPLOSION, WARNING ->
                    throw new IllegalStateException("Simbol runtime '" + c + "' tidak boleh ada di layout");
        };
    }

    private static Position single(MapDefinition def, MapSymbol symbol) {
        List<Position> found = def.positionsOf(symbol);
        if (found.size() != 1) {
            throw new IllegalStateException("Map belum divalidasi: " + symbol + " ada " + found.size());
        }
        return found.get(0);
    }

    // ------------------------------------------------------------ query petak

    public String getName() {
        return definition.name();
    }

    public int getWidth() {
        return tiles.getWidth();
    }

    public int getHeight() {
        return tiles.getHeight();
    }

    public boolean inBounds(Position p) {
        return tiles.inBounds(p);
    }

    /** Tile pada posisi; melempar IndexOutOfBoundsException di luar map. */
    public Tile getTile(Position p) {
        return tiles.get(p);
    }

    public Optional<Tile> findTile(Position p) {
        return tiles.find(p);
    }

    /** Di dalam map dan tile-nya bisa diinjak. Entity lain (bomb, enemy) dicek oleh GameWorld. */
    public boolean isWalkable(Position p) {
        return tiles.find(p).map(Tile::isWalkable).orElse(false);
    }

    /** Petak di luar map dianggap menghalangi ledakan. */
    public boolean blocksExplosion(Position p) {
        return tiles.find(p).map(Tile::blocksExplosion).orElse(true);
    }

    /** F02.3.5 bagian terrain: tile bisa ditempati bomb. Cek "sudah ada bomb lain" di modul Bomb. */
    public boolean canPlaceBomb(Position p) {
        return tiles.find(p).map(Tile::canHoldBomb).orElse(false);
    }

    public boolean isExit(Position p) {
        return exitPosition.equals(p);
    }

    // ---------------------------------------------------------------- Explosion

    /**
     * Telusuri area Explosion dari pusat ke empat arah sesuai F03.2.
     * Tidak mengubah map; penghancuran block dilakukan lewat destroyBlockAt().
     *
     * Per arah, langkah 1..range:
     * <ul>
     *   <li>di luar map: berhenti;</li>
     *   <li>Block (apa pun jenisnya): dicatat di blocksHit, bukan bagian area, berhenti;</li>
     *   <li>tile lain yang blocksExplosion() (Gate CLOSED): bukan bagian area, berhenti;</li>
     *   <li>selain itu: masuk area, lanjut.</li>
     * </ul>
     */
    public BlastTrace traceBlast(Position center, int range) {
        if (!inBounds(center)) {
            throw new IllegalArgumentException("Pusat ledakan di luar map: " + center);
        }
        if (range < 0) {
            throw new IllegalArgumentException("Jangkauan ledakan negatif: " + range);
        }
        List<Position> affected = new ArrayList<>();
        List<Block> blocksHit = new ArrayList<>();
        affected.add(center);

        for (Direction dir : Direction.values()) {
            for (int step = 1; step <= range; step++) {
                Position p = center.translate(dir, step);
                if (!inBounds(p)) {
                    break;
                }
                Tile tile = tiles.get(p);
                if (tile instanceof Block block) {
                    blocksHit.add(block);
                    break;
                }
                if (tile.blocksExplosion()) {
                    break;
                }
                affected.add(p);
            }
        }
        return new BlastTrace(center, affected, blocksHit);
    }

    /**
     * Hancurkan block di posisi ini kalau bomb tersebut mampu menghancurkannya.
     * Sel grid diganti FloorTile secara atomik, jadi aman kalau dua Explosion
     * mengenai block yang sama pada saat bersamaan: hanya satu yang mendapat hasil.
     *
     * @param pumped true kalau Explosion berasal dari Pumped Bomb
     * @return laporan block yang hancur, atau kosong kalau tidak ada yang hancur
     */
    public Optional<BlockDestroyed> destroyBlockAt(Position p, boolean pumped) {
        if (!inBounds(p) || !(tiles.get(p) instanceof Block block)) {
            return Optional.empty();
        }
        if (!block.isDestroyedBy(pumped) || !block.markDestroyed()) {
            return Optional.empty();
        }
        tiles.replace(p, block, new FloorTile(p));
        MapSymbol drop = block instanceof DestructibleBlock d ? d.getGuaranteedDrop().orElse(null) : null;
        LOG.log(Level.DEBUG, "Block hancur di {0}{1}", p, drop == null ? "" : ", drop jaminan " + drop);
        return Optional.of(new BlockDestroyed(p, drop));
    }

    // ------------------------------------------------------------ mekanisme

    /**
     * Daftarkan sumber data okupansi (biasanya GameWorld). Wajib dipanggil
     * sebelum loop berjalan; tanpa ini Gate selalu menganggap petaknya kosong
     * dan Laser Trap tidak melihat player.
     */
    public void bindOccupancy(OccupancyView view) {
        this.occupancy = view == null ? OccupancyView.EMPTY : view;
    }

    /**
     * Dipanggil oleh kode pergerakan Player setiap kali player BERPINDAH ke petak baru.
     * Jangan dipanggil setiap tick saat player diam, karena Switch akan terus mereset timer.
     */
    public void onPlayerEnter(Position p) {
        tiles.find(p).ifPresent(Tile::onPlayerEnter);
    }

    /** Satu tick Bomb &amp; Map loop: majukan timer mekanisme, lalu cek Gate dan Laser Trap. */
    @Override
    public void update(double deltaSeconds) {
        for (EnvironmentMechanism mechanism : mechanisms) {
            mechanism.update(deltaSeconds);
        }
        OccupancyView view = occupancy;
        for (ReactiveTile tile : reactiveTiles) {
            tile.tick(view);
        }
    }

    /**
     * Restart (F00.4): bangun ulang semua tile dari definisi (block yang hancur
     * kembali), kembalikan mekanisme ke kondisi awal. Panggil saat loop sedang
     * berhenti (state PAUSED/WIN/LOSE), bukan di tengah tick.
     */
    public void reset() {
        for (EnvironmentMechanism mechanism : mechanisms) {
            mechanism.reset();
        }
        buildTiles();
        LOG.log(Level.INFO, "Map {0} di-reset ke kondisi awal", getName());
    }

    // ---------------------------------------------------------------- koleksi

    public SecuritySystem getSecuritySystem() {
        return securitySystem;
    }

    public List<EnvironmentMechanism> getMechanisms() {
        return mechanisms;
    }

    /** Block yang masih ada di map (atribut blocks pada F00.1). */
    public List<Block> getBlocks() {
        return tilesOfType(Block.class);
    }

    public List<Gate> getGates() {
        return tilesOfType(Gate.class);
    }

    public List<LaserTrap> getLaserTraps() {
        return tilesOfType(LaserTrap.class);
    }

    public List<SwitchTile> getSwitches() {
        return tilesOfType(SwitchTile.class);
    }

    /** Semua tile bertipe tertentu, urut baris lalu kolom. */
    public <T extends Tile> List<T> tilesOfType(Class<T> type) {
        List<T> result = new ArrayList<>();
        tiles.forEach((p, tile) -> {
            if (type.isInstance(tile)) {
                result.add(type.cast(tile));
            }
        });
        return result;
    }

    public Position getPlayerSpawn() {
        return playerSpawn;
    }

    public Position getBossSpawn() {
        return bossSpawn;
    }

    public Position getExitPosition() {
        return exitPosition;
    }

    public List<Position> getEnemySpawns() {
        return enemySpawns;
    }

    /** Power-Up yang diletakkan langsung di lantai oleh file map (bukan drop block). */
    public Map<Position, MapSymbol> getInitialPowerUps() {
        return initialPowerUps;
    }

    public MapDefinition getDefinition() {
        return definition;
    }

    // ------------------------------------------------------------ utilitas

    /**
     * BFS dari 'from' untuk mencari petak walkable terdekat yang memenuhi syarat
     * 'free' (misalnya tidak ada entity). Dipakai untuk respawn F01.2.4.3.
     * Pencarian hanya melewati petak walkable.
     */
    public Optional<Position> findNearestWalkable(Position from, Predicate<Position> free) {
        if (!inBounds(from)) {
            return Optional.empty();
        }
        Deque<Position> queue = new ArrayDeque<>();
        Set<Position> seen = new HashSet<>();
        queue.add(from);
        seen.add(from);
        while (!queue.isEmpty()) {
            Position cur = queue.poll();
            if (isWalkable(cur) && free.test(cur)) {
                return Optional.of(cur);
            }
            for (Position next : tiles.neighborsInBounds(cur)) {
                if (seen.add(next) && isWalkable(next)) {
                    queue.add(next);
                }
            }
        }
        return Optional.empty();
    }

    /** Tampilan terrain saja (tanpa entity) untuk debugging/log. */
    public String renderTerrain() {
        StringBuilder sb = new StringBuilder();
        for (int y = 0; y < getHeight(); y++) {
            for (int x = 0; x < getWidth(); x++) {
                sb.append(tiles.get(new Position(x, y)).getSymbol());
            }
            sb.append(System.lineSeparator());
        }
        return sb.toString();
    }
}
