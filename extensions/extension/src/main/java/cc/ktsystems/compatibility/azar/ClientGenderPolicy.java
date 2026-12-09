package cc.ktsystems.compatibility.azar;

/** Bounded experimental policy. No network, billing, profile inference, or automatic start. */
public final class ClientGenderPolicy {
    public static final int ACCEPT = 0, SKIP = 1, STOP = 2, DUPLICATE = 3;
    private int rejected;
    private boolean stopped;
    private String reason = "NOT_STARTED";
    private long started = -1;
    private String previousId;
    private int previousDecision;

    public synchronized int decide(String gender, Boolean hidden, String matchId, long nowMs) {
        if (stopped) return STOP;
        if (matchId == null || matchId.length() == 0) return stop("MISSING_MATCH_ID");
        if (matchId.equals(previousId)) {
            reason = previousDecision == ACCEPT ? "FEMALE" : "DUPLICATE";
            return previousDecision == ACCEPT ? ACCEPT : DUPLICATE;
        }
        previousId = matchId;
        if (started < 0) started = nowMs;
        if (nowMs < started || nowMs - started > 60000) return stop("TIME_WINDOW");
        if (Boolean.TRUE.equals(hidden)) return stop("HIDDEN_GENDER");
        if (gender == null || gender.length() == 0) return stop("MISSING_GENDER");
        if ("f".equalsIgnoreCase(gender) || "female".equalsIgnoreCase(gender)) {
            reason = "FEMALE";
            return previousDecision = ACCEPT;
        }
        if (!("m".equalsIgnoreCase(gender) || "male".equalsIgnoreCase(gender))) {
            return stop("UNKNOWN_GENDER");
        }
        if (rejected >= 3) {
            return stop("SKIP_BUDGET");
        }
        rejected++;
        reason = "MALE";
        return previousDecision = SKIP;
    }

    public synchronized String reason() { return reason; }

    private int stop(String cause) {
        reason = cause;
        stopped = true;
        return previousDecision = STOP;
    }
}
