package cc.ktsystems.compatibility.azar;

/** Experimental client-side policy. No network, billing, profile inference, or automatic start. */
public final class ClientGenderPolicy {
    public static final int ACCEPT = 0, SKIP = 1, STOP = 2, DUPLICATE = 3;
    private boolean stopped;
    private String reason = "NOT_STARTED";
    private String previousId;
    private int previousDecision;

    public synchronized int decide(String gender, Boolean hidden, String matchId) {
        if (stopped) return STOP;
        if (matchId == null || matchId.length() == 0) return stop("MISSING_MATCH_ID");
        if (matchId.equals(previousId)) {
            reason = previousDecision == ACCEPT ? "FEMALE" : "DUPLICATE";
            return previousDecision == ACCEPT ? ACCEPT : DUPLICATE;
        }
        previousId = matchId;
        if (Boolean.TRUE.equals(hidden)) return stop("HIDDEN_GENDER");
        if (gender == null || gender.length() == 0) return stop("MISSING_GENDER");
        if ("f".equalsIgnoreCase(gender) || "female".equalsIgnoreCase(gender)) {
            reason = "FEMALE";
            return previousDecision = ACCEPT;
        }
        if (!("m".equalsIgnoreCase(gender) || "male".equalsIgnoreCase(gender))) {
            return stop("UNKNOWN_GENDER");
        }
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
