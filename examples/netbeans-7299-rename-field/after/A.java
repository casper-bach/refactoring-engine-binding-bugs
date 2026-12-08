// NetBeans issue 7299, after renaming field j to i
class A {
    void m() {
        int i = 1;
        class B {
            int i;

            void k() {
                i = i;
            }
        }
        B b = new B();
        b.k();
        System.out.println(b.i);
    }

    public static void main(String[] args) {
        new A().m();
    }
}
