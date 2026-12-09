import cc.ktsystems.compatibility.azar.ClientGenderPolicy;

public final class ClientGenderPolicyTest {
    private static void check(boolean condition) {
        if (!condition) throw new AssertionError();
    }
    public static void main(String[] args) {
        ClientGenderPolicy p = new ClientGenderPolicy();
        check(p.decide("f", false, "a", 0) == p.ACCEPT);
        check(p.decide("m", false, "b", 1) == p.SKIP);
        check(p.decide("m", false, "b", 2) == p.DUPLICATE);
        check(p.decide("m", false, "c", 3) == p.SKIP);
        check(p.decide("m", false, "d", 4) == p.SKIP);
        check(p.decide("m", false, "e", 5) == p.STOP);
        check(p.decide("f", false, "f", 6) == p.STOP);
        check(new ClientGenderPolicy().decide("f", true, "a", 0) == p.STOP);
        check(new ClientGenderPolicy().decide(null, false, "a", 0) == p.STOP);
        check(new ClientGenderPolicy().decide("other", false, "a", 0) == p.STOP);
        check(new ClientGenderPolicy().decide("f", false, null, 0) == p.STOP);
        ClientGenderPolicy timed = new ClientGenderPolicy();
        check(timed.decide("m", false, "a", 0) == p.SKIP);
        check(timed.decide("m", false, "b", 60001) == p.STOP);
        System.out.println("PASS: female selection, conservative unknown/hidden handling, duplicate suppression, three-skip and time bounds");
    }
}
