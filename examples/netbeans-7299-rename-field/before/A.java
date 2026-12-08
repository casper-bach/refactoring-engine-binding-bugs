// NetBeans issue 7299, before renaming field j to i
class A {
    void m() {
        int i = 1;
        class B {
            int j;

            void k() {
                j = i;
            }
        }
        B b = new B();
        b.k();
        System.out.println(b.j);
    }

    public static void main(String[] args) {
        new A().m();
    }
}
