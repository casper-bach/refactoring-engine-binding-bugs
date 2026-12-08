// NetBeans issue 7301, after renaming m() to k()
public class NewClass {
    public void k() {
        System.out.println("outer method");
    }

    class B {
        void k() {
            k();
        }
    }

    public static void main(String[] args) {
        try {
            new NewClass().new B().k();
        } catch (StackOverflowError e) {
            System.out.println("StackOverflowError");
        }
    }
}
