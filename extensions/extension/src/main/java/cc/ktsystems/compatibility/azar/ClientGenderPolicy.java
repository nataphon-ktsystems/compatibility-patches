package cc.ktsystems.compatibility.azar;

/** Bounded experimental policy. No network, billing, profile inference, or automatic start. */
public final class ClientGenderPolicy {
    public static final int ACCEPT = 0, SKIP = 1, STOP = 2, DUPLICATE = 3;
    private int rejected;
    private boolean stopped;
    private long started = -1;
    private String previousId;
    private int previousDecision;

    public synchronized int decide(String gender, Boolean hidden, String matchId, long nowMs) {
        if (stopped) return STOP;
        if (matchId == null || matchId.length() == 0) return stop();
        if (matchId.equals(previousId)) {
            return previousDecision == ACCEPT ? ACCEPT : DUPLICATE;
        }
        previousId = matchId;
        if (started < 0) started = nowMs;
        if (nowMs < started || nowMs - started > 60000) return stop();
        if (Boolean.TRUE.equals(hidden) || gender == null || gender.length() == 0) {
            return stop();
        }
        if ("f".equalsIgnoreCase(gender) || "female".equalsIgnoreCase(gender)) {
            return previousDecision = ACCEPT;
        }
        if (!("m".equalsIgnoreCase(gender) || "male".equalsIgnoreCase(gender))) {
            return stop();
        }
        if (rejected >= 3) {
            return stop();
        }
        rejected++;
        return previousDecision = SKIP;
    }

    private int stop() {
        stopped = true;
        return previousDecision = STOP;
    }
}
