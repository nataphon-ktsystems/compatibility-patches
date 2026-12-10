import cc.ktsystems.compatibility.azar.ClientDebugFeedback;

public final class ClientDebugFeedbackTest {
    private static void check(boolean condition) { if (!condition) throw new AssertionError(); }
    public static void main(String[] args) {
        ClientDebugFeedback p = new ClientDebugFeedback();
        for (int i = 1; i < 5; i++) check(p.message(1, 1, "MALE", "id" + i, i * 1200, 1200) == null);
        String summary = p.message(1, 1, "MALE", "id5", 6000, 1200);
        check(summary.contains("5 skipped"));
        check(!summary.contains("id5"));
        check(p.message(2, 3, "DUPLICATE", "id5", 6200, 200) == null);
        check(p.message(1, 0, "FEMALE", "accepted", 7200, 1200).contains("Female accepted"));
        check(p.message(2, 1, "MALE", "next", 9000, 1800).contains("1 skipped"));
        check(p.message(0, 1, "MALE", "off", 10000, 1000) == null);
        check(p.message(2, 2, "HIDDEN_GENDER", "hidden", 11000, 1000).contains("gender is hidden"));
        System.out.println("PASS: summary cadence, immediate mode selection, duplicate suppression, session reset, stop feedback and identifier-free text");
    }
}
