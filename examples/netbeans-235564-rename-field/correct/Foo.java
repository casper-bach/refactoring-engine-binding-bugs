// NetBeans bug 235564, renaming y to x done correctly: Foo.this.x keeps the outer field
public class Foo {
    public int x = 10;

    public class Inner {
        public int x;

        public void foo() {
            x = Foo.this.x + 1;
        }
    }

    public static void main(String[] args) {
        Inner in = new Foo().new Inner();
        in.foo();
        System.out.println(in.x);
    }
}
