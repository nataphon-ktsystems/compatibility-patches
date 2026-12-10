package cc.ktsystems.compatibility.azar;

import java.util.Locale;

/** Formats feedback without Android dependencies or profile identifiers in output. */
public final class ClientDebugFeedback {
    private String previousId;
    private long started;
    private boolean complete = true;
    private int skips;

    public String message(int mode, int decision, String reason, String matchId, long now, long gap) {
        if (decision == ClientGenderPolicy.DUPLICATE ||
                (matchId != null && matchId.equals(previousId))) return null;
        previousId = matchId;
        if (complete) { started = now; skips = 0; complete = false; }
        if (decision == ClientGenderPolicy.SKIP) skips++;
        if (decision == ClientGenderPolicy.ACCEPT || decision == ClientGenderPolicy.STOP) complete = true;
        if (mode == 0) return null;
        String count = skips + " skipped";
        if (decision == ClientGenderPolicy.ACCEPT) {
            return "Female accepted · " + count + " · " + seconds(now - started) + " s filtering";
        }
        if (decision == ClientGenderPolicy.STOP) {
            if ("HIDDEN_GENDER".equals(reason)) return "Stopped: gender is hidden";
            if ("MISSING_GENDER".equals(reason)) return "Stopped: gender unavailable";
            if ("UNKNOWN_GENDER".equals(reason)) return "Stopped: unrecognized gender metadata";
            return "Stopped: match metadata unavailable";
        }
        if (mode == 1 && skips % 5 != 0) return null;
        if (mode == 1) return "Searching · " + count + " · " + seconds(now - started) + " s filtering";
        return "Skipped male · " + count + (gap < 0 ? "" : " · " + seconds(gap) + " s gap");
    }
    private static String seconds(long milliseconds) {
        return String.format(Locale.ROOT, "%.1f", Math.max(0, milliseconds) / 1000.0);
    }
}
