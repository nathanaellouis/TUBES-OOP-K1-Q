package view;

import core.GameEngine;
import core.state.GameStateType;

import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/** Jendela utama. Berpindah layar (CardLayout) mengikuti state di GameEngine. */
public class GameWindow extends JFrame {
    // Ukuran dan warna dipakai bersama semua panel
    public static final int WIDTH = GamePanel.COLS * GamePanel.TILE_SIZE;            // 672
    public static final int HEIGHT = HudPanel.HEIGHT + GamePanel.ROWS * GamePanel.TILE_SIZE; // 536
    public static final Color BG = new Color(20, 22, 28);
    public static final Color TEXT = new Color(230, 230, 230);
    public static final Color DIM = new Color(140, 145, 155);
    public static final Color ACCENT = new Color(255, 140, 50);
    public static final Color DANGER = new Color(224, 82, 82);

    private static final String CARD_MENU = "MENU";
    private static final String CARD_PLAY = "PLAY";
    private static final String CARD_PAUSE = "PAUSE";
    private static final String CARD_OVER = "OVER";
    private static final String CARD_SELECT = "SELECT";

    private final GameEngine engine;
    private final CardLayout cards = new CardLayout();
    private final JPanel root = new JPanel(cards);
    private final MenuPanel menuPanel;
    private final GamePanel gamePanel;
    private final HudPanel hudPanel;
    private final PausePanel pausePanel;
    private final GameOverPanel gameOverPanel;
    private final CharacterSelectPanel selectPanel;   // [Bonus] pilih karakter
    private final SoundManager sound;                 // [Bonus] lagu dan efek suara
    private final SoundDirector soundDirector;
    private final Timer repaintTimer;   // javax.swing.Timer: jalan di thread GUI (EDT)
    private GameStateType shown;

    public GameWindow(GameEngine engine) {
        super("Nangor Blast - K01-Q");
        this.engine = engine;

        SpriteManager sprites = new SpriteManager();
        sprites.preload();

        MenuArt art = new MenuArt();
        menuPanel = new MenuPanel(engine, sprites, art);
        hudPanel = new HudPanel(engine, sprites);
        gamePanel = new GamePanel(engine, sprites);
        pausePanel = new PausePanel(engine, art);
        gameOverPanel = new GameOverPanel(art);
        selectPanel = new CharacterSelectPanel(engine, sprites, art);
        sound = new SoundManager();
        soundDirector = new SoundDirector(engine, sound);

        JPanel playScreen = new JPanel(new BorderLayout());
        playScreen.add(hudPanel, BorderLayout.NORTH);
        playScreen.add(gamePanel, BorderLayout.CENTER);

        root.add(menuPanel, CARD_MENU);
        root.add(playScreen, CARD_PLAY);
        root.add(pausePanel, CARD_PAUSE);
        root.add(gameOverPanel, CARD_OVER);
        root.add(selectPanel, CARD_SELECT);
        root.setPreferredSize(new Dimension(WIDTH, HEIGHT));

        // Semua panel tidak boleh merebut fokus, supaya tombol keyboard selalu ke jendela
        for (JPanel p : new JPanel[] { root, playScreen, menuPanel, hudPanel, gamePanel, pausePanel, gameOverPanel, selectPanel }) {
            p.setFocusable(false);
        }

        setContentPane(root);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent e) {
                engine.quit();
            }
        });
        setResizable(false);
        pack();
        setLocationRelativeTo(null);
        setFocusable(true);

        repaintTimer = new Timer(16, e -> refresh()); // ~60 FPS, supaya gerakan halus
    }

    /** Tampilkan jendela dan mulai menggambar ulang berkala. */
    public void start() {
        showScreen(engine.getStateType());
        setVisible(true);
        requestFocus();
        repaintTimer.start();
    }

    /** Pindah layar sesuai state. */
    public void showScreen(GameStateType t) {
        String card = switch (t) {
            case MENU -> CARD_MENU;
            case CHARACTER_SELECT -> CARD_SELECT;
            case PLAYING -> CARD_PLAY;
            case PAUSED -> CARD_PAUSE;
            case WIN, LOSE -> CARD_OVER;
        };
        if (t == GameStateType.WIN || t == GameStateType.LOSE) {
            gameOverPanel.showResult(t, engine.getScoreManager().getScore());
        }
        cards.show(root, card);
        shown = t;
    }

    /** Dipanggil repaintTimer: cek state berubah, lalu gambar ulang. */
    public void refresh() {
        if (!engine.isRunning()) {   // pemain memilih Exit
            repaintTimer.stop();
            sound.shutdown();
            dispose();
            return;
        }
        soundDirector.tick();
        GameStateType now = engine.getStateType();
        if (now != shown) {
            showScreen(now);
        }
        root.repaint();
    }

    /** Helper: tulis teks rata tengah. */
    public static void drawCentered(Graphics2D g, String text, int y) {
        FontMetrics fm = g.getFontMetrics();
        g.drawString(text, (WIDTH - fm.stringWidth(text)) / 2, y);
    }

    /** Helper: aktifkan anti-aliasing supaya teks halus. */
    public static void smooth(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    }
}