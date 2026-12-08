class A {
    public void foo(int n) {

    }

    public void bar(int n) {
        foo(n); // OK
    }
}

class B extends A {
    public void foo(int n) {

    }

    public void bar(int n) {
        foo(1); // n is not passed to `foo`, default value is used instead. Expected `foo(n)`
        super.foo(n); // OK
    }
}
