// IDEA-125934, before renaming field a of class A to b
class A {
    protected final int a = 1;
}

public class B {
    void main() {
        final int b = 2;
        new A() {
            void m() {
                System.out.println(b);
            }
        }.m();
    }

    public static void main(String[] args) {
        new B().main();
    }
}
