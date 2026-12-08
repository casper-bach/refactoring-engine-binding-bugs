// IDEA-114908, before moving static foo() and nested class Bar from Foo to Baz
class Foo {
    static void foo() {
        System.out.println("Foo.foo");
    }

    static class Bar {
        void foo() {
            Foo.foo();
        }
    }
}

public class Main {
    public static void main(String[] args) {
        new Foo.Bar().foo();
    }
}
