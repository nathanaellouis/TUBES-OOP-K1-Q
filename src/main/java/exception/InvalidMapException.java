package exception;

import java.util.List;

/**
 * Map berhasil dibaca tapi melanggar aturan F00.3 / F07.1.
 * Menyimpan SEMUA pelanggaran sekaligus, bukan hanya yang pertama, supaya
 * pembuat map bisa memperbaiki semuanya dalam satu kali jalan.
 *
 * Turunan MapLoadException, sehingga pemanggil cukup menangkap satu jenis
 * exception kalau tidak perlu membedakan.
 */
public class InvalidMapException extends MapLoadException {

    private final List<String> violations;

    public InvalidMapException(List<String> violations) {
        super(buildMessage(violations));
        this.violations = List.copyOf(violations);
    }

    public List<String> getViolations() {
        return violations;
    }

    private static String buildMessage(List<String> violations) {
        StringBuilder sb = new StringBuilder("Map tidak valid (" + violations.size() + " pelanggaran):");
        for (String v : violations) {
            sb.append(System.lineSeparator()).append("  - ").append(v);
        }
        return sb.toString();
    }
}
