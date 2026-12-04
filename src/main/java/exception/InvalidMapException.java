package exception;

import java.util.List;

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
