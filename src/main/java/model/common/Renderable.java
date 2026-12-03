package model.common;

/**
 * Kontrak tampilan untuk View (CLI maupun GUI). Model hanya memberi tahu
 * "aku harus digambar sebagai apa", View yang memutuskan cara menggambarnya.
 */
public interface Renderable {

    /** Kunci sprite untuk SpriteManager di GUI, misalnya "gate_closed". */
    String getSpriteKey();

    /** Simbol satu karakter untuk tampilan CLI, sesuai legenda F07.2. */
    char getSymbol();
}
