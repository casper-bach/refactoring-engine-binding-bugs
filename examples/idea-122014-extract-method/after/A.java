// IDEA-122014, after Extract Method on the body of f(), accepting the offer
// to replace the identical body of g() as a duplicate
import java.awt.Color;
import javax.swing.JComponent;

public class A extends JComponent {
    private void f() {
        extracted();
    }

    private void extracted() {
        Color c = Color.RED;
        setBackground(c);
    }

    private class B extends JComponent {
        void g() {
            extracted();
        }
    }

    public static void main(String[] args) {
        A a = new A();
        B b = a.new B();
        b.g();
        System.out.println(Color.RED.equals(b.getBackground()) ? "B turned red" : "A turned red");
    }
}
