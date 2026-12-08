// IDEA-144265, after Convert to Instance Method on setBar
public class Foo {
    public String bar;

    public void setBar(String bar) {
        bar = bar;
    }

    public static void main(String[] args) {
        Foo f = new Foo();
        f.setBar("x");
        System.out.println(f.bar);
    }
}
