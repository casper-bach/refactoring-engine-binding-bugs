// IDEA-114908, done correctly: the call keeps its qualifier. Moving static foo() and nested class Bar from Foo to Baz
class Foo {
}

class Baz {
    static void foo() {
        System.out.println("Foo.foo");
    }

    static class Bar {
        void foo() {
            Baz.foo();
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
