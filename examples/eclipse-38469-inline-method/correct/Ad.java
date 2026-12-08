// Eclipse bug 38469, Inline Method done correctly: Ad.super keeps the outer object
public class Ad {
    public int fred() {
        return super.hashCode();
    }

    void f(int p) {
        new Ad() {
            void f() {
                int u = Ad.super.hashCode();
                System.out.println(u == System.identityHashCode(Ad.this) ? "outer object" : "anonymous object");
            }
        }.f();
    }

    public static void main(String[] args) {
        new Ad().f(0);
    }
}
