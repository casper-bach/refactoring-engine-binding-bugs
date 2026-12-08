// NetBeans bug 235564, after NetBeans renamed y to x: the right-hand x now reads Inner.x, not Foo.this.x
public class Foo {
    public int x = 10;

    public class Inner {
        public int x;

        public void foo() {
            x = x + 1;
        }
    }

    public static void main(String[] args) {
        Inner in = new Foo().new Inner();
        in.foo();
        System.out.println(in.x);
    }
}
