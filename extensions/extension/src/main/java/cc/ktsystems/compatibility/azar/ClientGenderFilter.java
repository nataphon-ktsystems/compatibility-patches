package cc.ktsystems.compatibility.azar;

import android.os.SystemClock;
import android.util.Log;

public final class ClientGenderFilter {
    private static final ClientGenderPolicy POLICY = new ClientGenderPolicy();
    private static long lastCandidate;
    private static final ClientDebugFeedback FEEDBACK = new ClientDebugFeedback();

    public static synchronized int decide(String gender, Boolean hidden, String matchId) {
        long now = SystemClock.elapsedRealtime();
        int decision = POLICY.decide(gender, hidden, matchId);
        long gap = lastCandidate == 0 ? -1 : now - lastCandidate;
        lastCandidate = now;
        // Never log identifiers or complete profiles.
        Log.i("AzarClientFilter", "decision=" + decision + " reason=" + POLICY.reason() +
                " gender_present=" + (gender != null && gender.length() > 0) +
                " gender_hidden=" + Boolean.TRUE.equals(hidden) +
                " match_id_present=" + (matchId != null && matchId.length() > 0) +
                " candidate_gap_ms=" + gap);
        String message = FEEDBACK.message(ClientFilterSettings.mode(), decision, POLICY.reason(),
                matchId, now, gap);
        if (message != null) ClientFilterSettings.feedback(message, decision != ClientGenderPolicy.SKIP);
        return decision;
    }
}
