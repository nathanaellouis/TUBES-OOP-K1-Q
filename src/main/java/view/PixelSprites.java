package view;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Sprite pixel art 16x16 bawaan bertema mitologi Nordik (pengganti sebelum aset asli ada).
 * Satu karakter = satu piksel, warnanya dari PALETTE; '.' = transparan.
 *
 * Tokoh yang berjalan (player, draugr) punya 4 arah x 3 frame: _down_/_up_/_left_/_right_ + 0 (diam),
 * 1 (langkah kiri), 2 (langkah kanan). Arah kiri = cermin arah kanan.
 * Benda beranimasi (boss, bomb, ledakan) punya frame kedua berakhiran _1.
 */
final class PixelSprites {

    private static final Map<Character, Color> PALETTE = Map.ofEntries(
            Map.entry('K', new Color(20, 18, 22)),      // garis luar
            Map.entry('W', new Color(245, 240, 230)),
            Map.entry('w', new Color(196, 200, 206)),   // besi terang
            Map.entry('g', new Color(128, 132, 140)),   // besi
            Map.entry('G', new Color(80, 84, 92)),      // besi gelap
            Map.entry('D', new Color(38, 40, 46)),      // panel gelap
            Map.entry('s', new Color(158, 152, 140)),   // batu terang
            Map.entry('T', new Color(116, 111, 102)),   // batu
            Map.entry('t', new Color(78, 74, 69)),      // batu gelap
            Map.entry('F', new Color(70, 67, 63)),      // lantai batu
            Map.entry('J', new Color(88, 84, 79)),      // tepi terang lantai
            Map.entry('j', new Color(56, 53, 50)),      // retakan lantai
            Map.entry('f', new Color(42, 40, 38)),      // nat lantai
            Map.entry('z', new Color(92, 112, 58)),     // lumut
            Map.entry('R', new Color(214, 48, 40)),
            Map.entry('r', new Color(122, 26, 26)),
            Map.entry('O', new Color(255, 140, 30)),    // rune menyala / api
            Map.entry('Y', new Color(255, 214, 80)),
            Map.entry('a', new Color(214, 166, 60)),    // emas
            Map.entry('A', new Color(120, 84, 34)),     // ukiran rune redup
            Map.entry('B', new Color(58, 104, 180)),
            Map.entry('b', new Color(32, 58, 112)),
            Map.entry('C', new Color(110, 220, 255)),   // rune es
            Map.entry('v', new Color(170, 235, 255)),
            Map.entry('V', new Color(40, 90, 170)),
            Map.entry('N', new Color(90, 230, 120)),
            Map.entry('n', new Color(28, 110, 60)),
            Map.entry('S', new Color(236, 190, 150)),   // kulit
            Map.entry('h', new Color(72, 46, 28)),      // rambut gelap
            Map.entry('H', new Color(178, 74, 36)),     // janggut merah
            Map.entry('q', new Color(176, 156, 120)),   // bulu
            Map.entry('Q', new Color(112, 96, 72)),     // bulu gelap / kain lusuh
            Map.entry('u', new Color(124, 152, 128)),   // kulit draugr
            Map.entry('U', new Color(70, 94, 78)),
            Map.entry('M', new Color(140, 88, 46)),     // kulit hewan / kayu
            Map.entry('m', new Color(82, 50, 26)),
            Map.entry('L', new Color(190, 130, 72)),
            Map.entry('E', new Color(255, 150, 160)));

    private static final Map<String, String[]> ART = new HashMap<>();

    // Kaki (3 baris terbawah): diam, langkah kiri, langkah kanan.
    private static final String[][] LEGS_FRONT = {
        { "....KMMKKMMK....", "....KmmKKmmK....", "....KKK..KKK...." },
        { "...KMMK.KMMK....", "...KmmK.KKKK....", "...KKKK........." },
        { "....KMMK.KMMK...", "....KKKK.KmmK...", ".........KKKK..." } };
    private static final String[][] LEGS_SIDE = {
        { "...KMMKMMK......", "...KmmKmmK......", "...KKKKKKKK....." },
        { "..KMMK..KMMK....", ".KmmK....KmmK...", ".KKK......KKKK.." },
        { "....KMMMMK......", "....KmmmmK......", "....KKKKKKK....." } };

    static {
        // ---------------------------------------------------------- P1: pejuang Nordik (helm besi, janggut merah, kapak)
        walker("player_1", new String[] {
            "......KKKK......",
            "....KKgwwgKK....",
            "...KgwwwwwwgK...",
            "...KGGGggGGGK...",
            "...KSKSggSKSK...",
            "...KSSSSSSSSK...",
            "...KHHSSSSHHK...",
            "..KqKHHHHHHKqK..",
            ".KqqKHHHHHHKqqK.",
            ".KSKMMHHHHMMKSK.",
            ".KSKMMMHHMMMKgK.",
            "..KKMMMaaMMMKgwK",
            "...KmmmmmmmmKgwK" }, new String[] {
            "......KKKK......",
            "....KKgwwgKK....",
            "...KgwwwwwwgK...",
            "...KGGGGGGGGK...",
            "...KhhhhhhhhK...",
            "...KhhhhhhhhK...",
            "...KKhhhhhhKK...",
            "..KqKqqqqqqKqK..",
            ".KqqqqqqqqqqqqK.",
            ".KSKqqqqqqqqKSK.",
            ".KgKQqqqqqqQKSK.",
            "KwgKQQQQQQQQKK..",
            "KwgKmmmmmmmmK..." }, new String[] {
            ".....KKKK.......",
            "...KKgwwgK......",
            "..KgwwwwwwK.....",
            "..KGGGGGgGK.....",
            "..KhhSSSKSK.....",
            "..KhhSSSSSSK....",
            "..KhhSHHHHK.....",
            "..KqqKHHHHK.....",
            ".KqqqqKHHK......",
            ".KqqMMMMSSK.....",
            ".KqMMMMMKSKg....",
            "..KMMaaMMK.gwK..",
            "..KmmmmmmK.gwwK." }, "", "");

        // ---------------------------------------------------------- P2: shieldmaiden (kepang pirang, perisai bundar)
        walker("player_2", new String[] {
            "......KKKK......",
            "....KKaYYaKK....",
            "...KaYYYYYYaK...",
            "...KYYYYYYYYK...",
            "...KYSKSSKSYK...",
            "...KaSSSSSSaK...",
            "...KaSSrrSSaK...",
            "..KaKKSSSSKKaK..",
            ".KaKBBBBBBBBKaK.",
            "KMMKBBBaaBBBKSK.",
            "KMwMKBBBBBBKKSK.",
            "KMMKKbbaabbK....",
            ".KKKbbbbbbbbK..." }, new String[] {
            "......KKKK......",
            "....KKaYYaKK....",
            "...KaYYYYYYaK...",
            "...KYYYYYYYYK...",
            "...KYYYYYYYYK...",
            "...KaYYYYYYaK...",
            "...KYaYYYYaYK...",
            "..KaKYaYYaYKaK..",
            ".KaKBBBaaBBBKaK.",
            ".KSKBBBaaBBBKMMK",
            ".KSKBBBBBBBKMwMK",
            "....KbbaabbKKMMK",
            "...KbbbbbbbbKKK." }, new String[] {
            ".....KKKK.......",
            "...KKaYYaK......",
            "..KaYYYYYYK.....",
            "..KYYYYYYYK.....",
            "..KYYSSSKSK.....",
            "..KaYSSSSSSK....",
            "..KaYSSrrSK.....",
            "..KaKKSSKK......",
            ".KaKBBBBBK......",
            ".KaKBBBBMMMK....",
            "..KBBBBMMwMMK...",
            "..KbbaabMMMK....",
            "..KbbbbbbK......" }, "", "");

        // ---------------------------------------------------------- Normal Enemy: draugr (mayat hidup bermata biru)
        walker("enemy_normal", new String[] {
            "................",
            ".....KKKKKK.....",
            "....KuuuuuuK....",
            "...KuUuuuuUuK...",
            "...KuUvuuvUuK...",
            "...KuuuKKuuuK...",
            "...KuKWKWKWuK...",
            "....KuuuuuuK....",
            "..KKQQKuuKQQKK..",
            ".KuKQQQQQQQQKuK.",
            ".KuKQUQQQQUQKuK.",
            ".KUKQQQQQQQQKUK.",
            "....KQQKKQQK...." }, new String[] {
            "................",
            ".....KKKKKK.....",
            "....KuuuuuuK....",
            "...KuUuuuuUuK...",
            "...KuuUuuUuuK...",
            "...KuuuuuuuuK...",
            "...KUuUuuUuUK...",
            "....KuuuuuuK....",
            "..KKQQQQQQQQKK..",
            ".KuKQQQQQQQQKuK.",
            ".KuKQUQQQQUQKuK.",
            ".KUKQQQQQQQQKUK.",
            "....KQQKKQQK...." }, new String[] {
            "................",
            "....KKKKKK......",
            "...KuuuuuuK.....",
            "..KuUuuuuuuK....",
            "..KuuuuuvKuK....",
            "..KuuuuuuuuK....",
            "..KUuuuKWKWK....",
            "...KuuuuuuK.....",
            "...KQQKuK.......",
            "..KQQQQQuuuK....",
            "..KQUQQQKuUK....",
            "..KQQQQQK.......",
            "...KQQQQK......." }, "Mm", "Uu");

        // ---------------------------------------------------------- Cerberus: raksasa api (2 frame, api berkedip)
        ART.put("boss_cerberus", new String[] {
            "....O.ROOR.O....",
            "...KROYOOYORK...",
            "..KrRRRRRRRRrK..",
            "..KRRYKRRKYRRK..",
            "..KRRRRRRRRRRK..",
            "..KrRKWKKWKRrK..",
            ".KrKrRRRRRRrKrK.",
            "KrRRKrRYYRrKRRrK",
            "KRRrKRRRRRRKrRRK",
            "KRrKMMMMMMMMKrRK",
            "KrKKMmmMMmmMKKrK",
            ".K.KrRRmmRRrK.K.",
            "...KrRRKKRRrK...",
            "...KRRK..KRRK...",
            "..KrRRK..KRRrK..",
            "..KKKKK..KKKKK.."});
        variant("boss_cerberus_1", "boss_cerberus", "OY", "YO");

        // ---------------------------------------------------------- Altair: Valkyrie bersayap (2 frame, sayap mengepak)
        ART.put("boss_altair", new String[] {
            "......KaaK......",
            "..W..KaYYaK..W..",
            ".WwW.KYYYYK.WwW.",
            "WwwwWKaSSaKWwwwW",
            "WwwwKSKSSKSKwwwW",
            ".WwwKaSSSSaKwwW.",
            "..WwKaYYYYaKwW..",
            "...WKaYYYYaKW...",
            "...KSKaYYaKSK...",
            "..KwKKaaaaKKSK..",
            "..KwK.KVVVVK....",
            "..KwK.KVVVVK....",
            "..KWK.KVbbVK....",
            "...K..KSKKSK....",
            "......KaKKaK....",
            "......KKKKKK...."});
        ART.put("boss_altair_1", new String[] {
            "W.....KaaK.....W",
            "WW...KaYYaK...WW",
            "WwW..KYYYYK..WwW",
            ".WwwWKaSSaKWwwW.",
            "..WwKSKSSKSKwW..",
            "...WKaSSSSaKW...",
            "....KaYYYYaK....",
            "....KaYYYYaK....",
            "...KSKaYYaKSK...",
            "..KwKKaaaaKKSK..",
            "..KwK.KVVVVK....",
            "..KwK.KVVVVK....",
            "..KWK.KVbbVK....",
            "...K..KSKKSK....",
            "......KaKKaK....",
            "......KKKKKK...."});

        // ---------------------------------------------------------- Bomb rune: besi bertali kulit (frame _1 = sumbu berkedip)
        ART.put("bomb_normal", new String[] {
            "..........Y.....",
            ".........YOY....",
            "..........M.....",
            ".........M......",
            "......KKKK......",
            "....KKGGGGKK....",
            "...KMGwwGGGMK...",
            "...KGMwGGGMGK...",
            "..KGGwMGGGMGGK..",
            "..KGGGGMaMGGGK..",
            "..KGGGGMaMGGDK..",
            "..KGGGMGGGMGDK..",
            "...KGMGGGGMDK...",
            "...KMGGGGDDMK...",
            "....KKDDDDKK....",
            "......KKKK......"});
        variant("bomb_normal_1", "bomb_normal", "YO", "OY");
        variant("bomb_pumped", "bomb_normal", "GDwMa", "rmROY");   // rune api
        variant("bomb_pumped_1", "bomb_pumped", "YO", "OY");
        variant("bomb_remote", "bomb_normal", "GDwMaYO", "VbvCWCv"); // rune es
        variant("bomb_remote_1", "bomb_remote", "Cv", "vC");

        ART.put("explosion", new String[] {
            "...O..OOOO..O...",
            "..OOO.OYYO.OOO..",
            ".OOYOOOYYOOOYOO.",
            "..OYYOYYYYOYYO..",
            "OOOOYYYWWYYYOOOO",
            "OYYYYYWWWWYYYYYO",
            ".OYYYWWWWWWYYYO.",
            "OOYYWWWWWWWWYYOO",
            "OOYYWWWWWWWWYYOO",
            ".OYYYWWWWWWYYYO.",
            "OYYYYYWWWWYYYYYO",
            "OOOOYYYWWYYYOOOO",
            "..OYYOYYYYOYYO..",
            ".OOYOOOYYOOOYOO.",
            "..OOO.OYYO.OOO..",
            "...O..OOOO..O..."});
        variant("explosion_1", "explosion", "OYW", "ROY");

        // ---------------------------------------------------------- Power-Up: panel batu gelap dengan ikon
        panel("powerup_bombup", new String[] {
            "xxxxxxxxYxxx",
            "xxxxxxxOxxxx",
            "xxxxxxMxxxxx",
            "xxxKKKKKKxxx",
            "xxKMLLLLMKxx",
            "xxKGGGGGGKxx",
            "xKMLLLLLLMKx",
            "xKMLMLLMLMKx",
            "xKMLLLLLLMKx",
            "xxKGGGGGGKxx",
            "xxKMLLLLMKxx",
            "xxxKKKKKKxxx"});
        panel("powerup_fireup", new String[] {
            "xxxxxxxxxxxx",
            "xxxxxRxxxxxx",
            "xxxxRRxxxxxx",
            "xxxRRORxxxxx",
            "xxxRROORxRxx",
            "xxRROOORRRxx",
            "xxRROYYORRxx",
            "xRROOYYOORRx",
            "xRROYYYYORRx",
            "xRROYWWYORRx",
            "xxRROYYORRxx",
            "xxxRRRRRRxxx"});
        panel("powerup_speedup", new String[] {
            "xxxxxxxxxxxx",
            "xxxxxxxWWxxx",
            "xxxxxxWWwWxx",
            "xxxKKKWwWWWx",
            "xxxKMMKwWWxx",
            "xxxKMMKWWxxx",
            "xxxKMMKxxxxx",
            "xxxKMMMKxxxx",
            "xxKMMMMMKKxx",
            "xKMMMMMMMMKx",
            "xKmmmmmmmmKx",
            "xxKKKKKKKKxx"});
        panel("powerup_remote", new String[] {
            "xxxxxxxxxxxx",
            "xxxCCCCCxxxx",
            "xxxCxxxxCxxx",
            "xvxCxxxxCxxx",
            "xxxCxxxCxxxx",
            "xxxCCCCxxxxx",
            "xxxCxxCxxxxx",
            "xvxCxxxCxxxx",
            "xxxCxxxxCxxx",
            "xxxCxxxxxCxx",
            "xxxxxxxxxxxx",
            "xxxxxxxxxxxx"});
        panel("powerup_heart", new String[] {
            "xxxxxxxxxxxx",
            "xxKKKxxKKKxx",
            "xKRRRKKRRRKx",
            "KRWWRRRRRRRK",
            "KRWRRRRRRRRK",
            "KRRRRRRRRRRK",
            "xKRRRRRRRRKx",
            "xxKRRRRRRKxx",
            "xxxKRRRRKxxx",
            "xxxxKRRKxxxx",
            "xxxxxKKxxxxx",
            "xxxxxxxxxxxx"});

        // ---------------------------------------------------------- Map: lantai batu, batu rune, peti kayu
        ART.put("tile_floor", new String[] {
            "JJJJJJJfJJJJJJJf",
            "JFFFFFFfJFFFFFFf",
            "JFFjFFFfJFFFFFFf",
            "JFFFjFFfJFFFjFFf",
            "JFFFFFFfJFFjFFFf",
            "JFFFFFFfJFFFFFFf",
            "JFFFFFFfJFFFFFFf",
            "ffffffffffffffff",
            "JJJJJJJfJJJJJJJf",
            "JFFFFFFfJFFFFFFf",
            "JFjFFFFfJFFFFFFf",
            "JFFjjFFfJFFFFjFf",
            "JFFFFFFfJFFFjFFf",
            "JFFFFFFfJFFFFFFf",
            "JFFFFFFfJFFFFFFf",
            "ffffffffffffffff"});

        ART.put("block_indestructible", new String[] {
            "KKKKKKKKKKKKKKKK",
            "KssssssssssssstK",
            "KsTTTTTTTTTTTTtK",
            "KsTAATTTTTTAATtK",
            "KsTTTTKKKKTTTTtK",
            "KsTTTKATTAKTTTtK",
            "KsTTTKTAATKTTTtK",
            "KsTTTKTAATKTTTtK",
            "KsTTTKATTAKTTTtK",
            "KsTTTKTATTKTTTtK",
            "KsTTTTKKKKTTTTtK",
            "KsTAATTTTTTAATtK",
            "KsTTTTTTTTTTTTtK",
            "KsttttttttttttTK",
            "KtttttttttttttTK",
            "KKKKKKKKKKKKKKKK"});

        ART.put("block_destructible", new String[] {
            "KKKKKKKKKKKKKKKK",
            "KGGGGGGGGGGGGGGK",
            "KgaGGGGGGGGGGagK",
            "KLLLLmLLLLLmLLLK",
            "KLMMMmLMMMMmLMMK",
            "KLMzMmLMMMMmLMMK",
            "KLMMMmLMMMMmLMzK",
            "KLMMMmLMMMMmLMMK",
            "KGGGGGGGGGGGGGGK",
            "KgaGGGGGGGGGGagK",
            "KLLLLmLLLLLmLLLK",
            "KLMMMmLMMzMmLMMK",
            "KLMMMmLMMMMmLMMK",
            "KLzMMmLMMMMmLMMK",
            "KmmmmmmmmmmmmmmK",
            "KKKKKKKKKKKKKKKK"});

        // Pintu exit: pintu kayu bergembok di lengkung batu; terbuka = portal hijau dengan panah.
        ART.put("exit_locked", new String[] {
            "....KKKKKKKK....",
            "..KKsssRRsssKK..",
            ".KssKKKKKKKKssK.",
            ".KsKmMMmmMMmKsK.",
            "KssKMLMmmMLMKssK",
            "KsKmMLMmmMLMmKsK",
            "KsKmMLMmmMLMmKsK",
            "KsKGGGGGGGGGGKsK",
            "KsKmMLMYYMLMmKsK",
            "KsKmMLYKKYLMmKsK",
            "KsKmMLYYYYLMmKsK",
            "KsKmMLMmmMLMmKsK",
            "KsKGGGGGGGGGGKsK",
            "KsKmMLMmmMLMmKsK",
            "KtKmMLMmmMLMmKtK",
            "KKKKKKKKKKKKKKKK"});
        ART.put("exit_open", new String[] {
            "....KKKKKKKK....",
            "..KKsssNNsssKK..",
            ".KssKKKKKKKKssK.",
            ".KsKnnnnnnnnKsK.",
            "KssKnnnNNnnnKssK",
            "KsKnnnNNNNnnnKsK",
            "KsKnnNNNNNNnnKsK",
            "KsKnnnnNNnnnnKsK",
            "KsKnnnnNNnnnnKsK",
            "KsKnnnnNNnnnnKsK",
            "KsKnnnnNNnnnnKsK",
            "KsKnnnnNNnnnnKsK",
            "KsKnnnnnnnnnnKsK",
            "KsKnnnnnnnnnnKsK",
            "KtKnnnnnnnnnnKtK",
            "KKKKKKKKKKKKKKKK"});

        // Switch: pelat batu berukir rune; saat diinjak rune menyala.
        ART.put("switch_idle", new String[] {
            "................",
            "................",
            "..KKKKKKKKKKKK..",
            "..KssssssssssK..",
            "..KsTTTTTTTTtK..",
            "..KsTATTTATTtK..",
            "..KsTATTATTTtK..",
            "..KsTAATTTTTtK..",
            "..KsTATTTTTTtK..",
            "..KsTATTAATTtK..",
            "..KsTATTTTATtK..",
            "..KsTTTTTTTTtK..",
            "..KttttttttttK..",
            "..KKKKKKKKKKKK..",
            "................",
            "................"});
        variant("switch_pressed", "switch_idle", "ATt", "YOm");

        // Gate: jeruji kayu berbingkai besi dengan ujung runcing.
        ART.put("gate_closed", new String[] {
            "KKKKKKKKKKKKKKKK",
            "KgggggggggggggGK",
            "KGGGGGGGGGGGGGGK",
            "KMmKMmKMmKMmKMmK",
            "KMmKMmKMmKMmKMmK",
            "KMmKMmKMmKMmKMmK",
            "KMmKMmKMmKMmKMmK",
            "KggggggRRgggggGK",
            "KGGGGGGGGGGGGGGK",
            "KMmKMmKMmKMmKMmK",
            "KMmKMmKMmKMmKMmK",
            "KMmKMmKMmKMmKMmK",
            "KMmKMmKMmKMmKMmK",
            "KMmKMmKMmKMmKMmK",
            "KgKKgKKgKKgKKgKK",
            ".g..g..g..g..g.."});
        ART.put("gate_closing", new String[] {
            "KKKKKKKKKKKKKKKK",
            "KgggggggggggggGK",
            "KGGGGGGGGGGGGGGK",
            "KMmKMmKMmKMmKMmK",
            "KMmKMmKMmKMmKMmK",
            "KMmKMmKMmKMmKMmK",
            "KMmKMmKMmKMmKMmK",
            "KggggggYYgggggGK",
            "KGGGGGGGGGGGGGGK",
            "KgKKgKKgKKgKKgKK",
            ".g..g..g..g..g..",
            "................",
            "................",
            "................",
            "................",
            "................"});
        ART.put("gate_open", new String[] {
            "KKKKKKKKKKKKKKKK",
            "KggggggNNgggggGK",
            "KGGGGGGGGGGGGGGK",
            "KgKKgKKgKKgKKgKK",
            ".g..g..g..g..g..",
            "................",
            "................",
            "................",
            "................",
            "................",
            "................",
            "................",
            "................",
            "................",
            "................",
            "................"});

        // Laser Trap: sinar rune di antara dua tiang batu.
        ART.put("laser_active", new String[] {
            "................",
            "................",
            "................",
            "................",
            "................",
            "KK............KK",
            "sKrrrrrrrrrrrrKs",
            "sRRRRRRRRRRRRRRs",
            "sEEEEEEEEEEEEEEs",
            "sRRRRRRRRRRRRRRs",
            "sKrrrrrrrrrrrrKs",
            "KK............KK",
            "................",
            "................",
            "................",
            "................"});
        variant("laser_warning", "laser_active", "RrE", "OAY");
        variant("laser_inactive", "laser_active", "RrE", "...");

        // ---------------------------------------------------------- Efek
        // Tombak api Cerberus (jatuh, mata tombak di bawah) dan panah penunjuk pintu exit.
        ART.put("fx_missile", new String[] {
            ".......YO.......",
            "......OYYO......",
            ".......OO.......",
            ".......MM.......",
            ".......Mm.......",
            ".......Mm.......",
            ".......Mm.......",
            ".......Mm.......",
            ".......Mm.......",
            "......aMma......",
            ".....KwggwK.....",
            ".....KwwgwK.....",
            "......KwgK......",
            "......KwwK......",
            ".......KK.......",
            "................"});
        ART.put("fx_arrow", new String[] {
            "................",
            "....KKKKKKKK....",
            "....KNNNNNNK....",
            "....KNNNNNNK....",
            "....KNNNNNNK....",
            "KKKKKNNNNNNKKKKK",
            "KnNNNNNNNNNNNNnK",
            ".KnNNNNNNNNNNnK.",
            "..KnNNNNNNNNnK..",
            "...KnNNNNNNnK...",
            "....KnNNNNnK....",
            ".....KnNNnK.....",
            "......KnnK......",
            ".......KK.......",
            "................",
            "................"});
    }

    private PixelSprites() {
    }

    /** Gambar sprite dengan ukuran size x size piksel, atau kosong kalau key tidak punya gambar. */
    static Optional<BufferedImage> render(String key, int size) {
        String[] art = ART.get(key);
        if (art == null) {
            return Optional.empty();
        }
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        int px = size / 16;
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                Color c = PALETTE.get(art[y].charAt(x));
                if (c != null) {
                    g.setColor(c);
                    g.fillRect(x * px, y * px, px, px);
                }
            }
        }
        g.dispose();
        return Optional.of(img);
    }

    /**
     * Tokoh berjalan 4 arah x 3 frame dari badan 13 baris per arah ditambah kaki (diam/langkah kiri/langkah kanan).
     * legFrom/legTo mengganti warna kaki bawaan (kulit coklat) bila perlu.
     */
    private static void walker(String name, String[] front, String[] back, String[] side, String legFrom, String legTo) {
        for (int f = 0; f < 3; f++) {
            String[] legsFront = recolor(LEGS_FRONT[f], legFrom, legTo);
            String[] legsSide = recolor(LEGS_SIDE[f], legFrom, legTo);
            ART.put(name + "_down_" + f, join(front, legsFront));
            ART.put(name + "_up_" + f, join(back, legsFront));
            String[] right = join(side, legsSide);
            ART.put(name + "_right_" + f, right);
            ART.put(name + "_left_" + f, mirror(right));
        }
        ART.put(name, ART.get(name + "_down_0")); // key bawaan model, mis. untuk HUD
    }

    private static String[] join(String[] body, String[] legs) {
        String[] out = new String[body.length + legs.length];
        System.arraycopy(body, 0, out, 0, body.length);
        System.arraycopy(legs, 0, out, body.length, legs.length);
        return out;
    }

    private static String[] mirror(String[] rows) {
        String[] out = new String[rows.length];
        for (int i = 0; i < rows.length; i++) {
            out[i] = new StringBuilder(rows[i]).reverse().toString();
        }
        return out;
    }

    /** Salinan baris dengan warna from[i] diganti to[i]. */
    private static String[] recolor(String[] rows, String from, String to) {
        String[] out = new String[rows.length];
        for (int y = 0; y < rows.length; y++) {
            char[] row = rows[y].toCharArray();
            for (int x = 0; x < row.length; x++) {
                int i = from.indexOf(row[x]);
                if (i >= 0) {
                    row[x] = to.charAt(i);
                }
            }
            out[y] = new String(row);
        }
        return out;
    }

    private static void variant(String key, String baseKey, String from, String to) {
        ART.put(key, recolor(ART.get(baseKey), from, to));
    }

    /** Panel Power-Up: bingkai batu + ikon 12x12 di atas latar gelap ('x' pada ikon = latar). */
    private static void panel(String key, String[] icon) {
        String[] out = new String[16];
        out[0] = ".KKKKKKKKKKKKKK.";
        out[1] = "KssssssssssssstK";
        for (int y = 0; y < 12; y++) {
            out[y + 2] = "Ks" + icon[y].replace('x', 'D') + "tK";
        }
        out[14] = "KsttttttttttttTK";
        out[15] = ".KKKKKKKKKKKKKK.";
        ART.put(key, out);
    }

    /** Untuk self-test: semua sprite 16 baris x 16 kolom dan semua warna ada di palet. */
    static void check() {
        ART.forEach((key, art) -> {
            if (art.length != 16) {
                throw new IllegalStateException(key + ": " + art.length + " baris");
            }
            for (String row : art) {
                if (row.length() != 16) {
                    throw new IllegalStateException(key + ": baris '" + row + "' panjangnya " + row.length());
                }
                for (char c : row.toCharArray()) {
                    if (c != '.' && !PALETTE.containsKey(c)) {
                        throw new IllegalStateException(key + ": warna '" + c + "' tidak ada di palet");
                    }
                }
            }
        });
    }

    static boolean has(String key) {
        return ART.containsKey(key);
    }
}
