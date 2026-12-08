// IDEA-114908, after moving static foo() and nested class Bar from Foo to Baz
class Foo {
}

class Baz {
    static void foo() {
        System.out.println("Baz.foo");
    }

    static class Bar {
        void foo() {
            foo();
        }
    }
}

public class Main {
    public static void main(String[] args) {
        try {
            new Baz.Bar().foo();
        } catch (StackOverflowError e) {
            System.out.println("StackOverflowError");
        }
    }
}
