// NetBeans issue 7301, renaming m() to k() done correctly: NewClass.this keeps the outer method
public class NewClass {
    public void k() {
        System.out.println("outer method");
    }

    class B {
        void k() {
            NewClass.this.k();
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
