package model.player;

/**
 * [Bonus kreativitas] Karakter yang bisa dipilih pemain. Hanya mengubah tampilan (sprite),
 * kemampuan semua karakter sama supaya aturan permainan di spesifikasi tidak berubah.
 */
public enum PlayerCharacter {
    KRATOS("Kratos", "Hantu dari Sparta", "player_1"),
    ATREUS("Atreus", "Pemanah muda", "player_2"),
    LAUFEY("Laufey", "Raksasa dari Jotunheim", "char_laufey"),
    ODIN("Odin", "Bapa Semesta", "char_odin"),
    THOR("Thor", "Dewa Petir", "char_thor"),
    TYR("Tyr", "Dewa Keadilan", "char_tyr"),
    BALDUR("Baldur", "Dewa yang tak bisa terluka", "char_baldur");

    private final String displayName;
    private final String title;
    private final String spriteKey;

    PlayerCharacter(String displayName, String title, String spriteKey) {
        this.displayName = displayName;
        this.title = title;
        this.spriteKey = spriteKey;
    }

    public String getDisplayName() { return displayName; }
    public String getTitle()       { return title; }
    /** Awalan nama file sprite: <spriteKey>_<arah>_<frame>.png di folder assets. */
    public String getSpriteKey()   { return spriteKey; }
}
