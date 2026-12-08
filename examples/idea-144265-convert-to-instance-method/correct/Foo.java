// IDEA-144265, Convert to Instance Method done correctly: this.bar keeps the field
public class Foo {
    public String bar;

    public void setBar(String bar) {
        this.bar = bar;
    }

    public static void main(String[] args) {
        Foo f = new Foo();
        f.setBar("x");
        System.out.println(f.bar);
    }
}
