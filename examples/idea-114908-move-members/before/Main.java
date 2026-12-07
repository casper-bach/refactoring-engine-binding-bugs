class Foo { static void foo(){ System.out.println("Foo.foo"); } static class Bar { void foo(){ Foo.foo(); } } }
public class Main { public static void main(String[] a){ new Foo.Bar().foo(); } }
