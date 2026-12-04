package view;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;

public class SpriteExport {

    public static void main(String[] args) throws Exception {
        PixelSprites.check();
        for (String key : SpriteManager.KNOWN_KEYS) {
            if (!PixelSprites.has(key)) {
                throw new IllegalStateException("Pixel art untuk '" + key + "' belum ada");
            }
        }
        Path dir = Path.of(args.length > 0 ? args[0] : "assets");
        Files.createDirectories(dir);
        SpriteManager sprites = new SpriteManager(dir);
        int written = 0;
        for (String key : SpriteManager.KNOWN_KEYS) {
            File out = dir.resolve(key + ".png").toFile();
            if (!out.exists()) {
                ImageIO.write(sprites.createFallback(key), "png", out);
                written++;
            }
        }
        System.out.println(written + " sprite pengganti ditulis ke " + dir + " (" + SpriteManager.KNOWN_KEYS.size() + " key)");
    }
}
