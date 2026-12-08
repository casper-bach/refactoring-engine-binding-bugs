// NetBeans bug 235564, before renaming the inner class's field y to x
public class Foo {
    public int x = 10;

    public class Inner {
        public int y;

        public void foo() {
            y = x + 1;
        }
    }

    public static void main(String[] args) {
        Inner in = new Foo().new Inner();
        in.foo();
        System.out.println(in.y);
    }
}
