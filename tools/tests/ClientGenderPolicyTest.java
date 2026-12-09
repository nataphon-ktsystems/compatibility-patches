import cc.ktsystems.compatibility.azar.ClientGenderPolicy;

public final class ClientGenderPolicyTest {
    private static void check(boolean condition) {
        if (!condition) throw new AssertionError();
    }
    public static void main(String[] args) {
        ClientGenderPolicy p = new ClientGenderPolicy();
        check(p.decide("f", false, "a") == p.ACCEPT);
        check(p.decide("m", false, "b") == p.SKIP);
        check(p.decide("m", false, "b") == p.DUPLICATE);
        // Pure in-memory test, not network requests: no hidden count cap remains.
        for (int i = 0; i < 1000; i++) {
            check(p.decide("m", false, "male-" + i) == p.SKIP);
        }
        check(p.decide("f", false, "female") == p.ACCEPT);
        check(new ClientGenderPolicy().decide("f", true, "a") == p.STOP);
        check(new ClientGenderPolicy().decide(null, false, "a") == p.STOP);
        check(new ClientGenderPolicy().decide("other", false, "a") == p.STOP);
        check(new ClientGenderPolicy().decide("f", false, null) == p.STOP);
        ClientGenderPolicy stopped = new ClientGenderPolicy();
        check(stopped.decide(null, false, "a") == p.STOP);
        check(stopped.decide("f", false, "b") == p.STOP);
        System.out.println("PASS: female acceptance, 1000 uncapped policy decisions, duplicates, and conservative metadata stops");
    }
}
