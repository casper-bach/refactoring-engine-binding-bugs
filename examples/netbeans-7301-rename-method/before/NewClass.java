// NetBeans issue 7301, before renaming m() to k()
public class NewClass {
    public void m() {
        System.out.println("outer method");
    }

    class B {
        void k() {
            m();
        }
    }

    public static void main(String[] args) {
        new NewClass().new B().k();
    }
}
