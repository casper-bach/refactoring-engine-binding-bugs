// Eclipse bug 38469, after Inline Method on fred()
public class Ad {
    public int fred() {
        return super.hashCode();
    }

    void f(int p) {
        new Ad() {
            void f() {
                int u = super.hashCode();
                System.out.println(u == System.identityHashCode(Ad.this) ? "outer object" : "anonymous object");
            }
        }.f();
    }

    public static void main(String[] args) {
        new Ad().f(0);
    }
}
