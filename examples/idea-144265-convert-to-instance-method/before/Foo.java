// IDEA-144265, before Convert to Instance Method on setBar
public class Foo {
    public String bar;

    public static void setBar(Foo foo, String bar) {
        foo.bar = bar;
    }

    public static void main(String[] args) {
        Foo f = new Foo();
        setBar(f, "x");
        System.out.println(f.bar);
    }
}
